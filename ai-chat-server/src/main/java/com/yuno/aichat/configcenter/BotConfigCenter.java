package com.yuno.aichat.configcenter;

import com.yuno.aichat.domain.ContactConfig;
import com.yuno.aichat.domain.GlobalBotConfig;
import com.yuno.aichat.domain.MediaAsset;
import com.yuno.aichat.domain.PersonaRecord;
import com.yuno.aichat.domain.RoomConfig;
import com.yuno.aichat.domain.RoomMemberConfig;
import com.yuno.aichat.repository.BotConfigRepository;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class BotConfigCenter {
    private final BotConfigRepository repository;
    private volatile BotConfigSnapshot snapshot = new BotConfigSnapshot();

    public BotConfigCenter(BotConfigRepository repository) {
        this.repository = repository;
    }

    @PostConstruct
    public void init() {
        reload("startup");
    }

    public BotConfigSnapshot getSnapshot() {
        return snapshot;
    }

    public synchronized void reload(String reason) {
        BotConfigSnapshot next = new BotConfigSnapshot();
        long version = repository.currentVersion();
        next.setVersionNo(version);

        GlobalBotConfig global = new GlobalBotConfig();
        global.setValues(repository.loadGlobalValues());
        next.setGlobalConfig(global);

        List<PersonaRecord> personas = repository.loadPersonas();
        Map<String, PersonaRecord> byCode = new HashMap<String, PersonaRecord>();
        Map<String, PersonaRecord> byScopeTarget = new HashMap<String, PersonaRecord>();
        for (PersonaRecord persona : personas) {
            byCode.put(persona.getPersonaCode(), persona);
            if (persona.getPersonaScope() != null) {
                String target = persona.getTargetId() == null ? "DEFAULT" : String.valueOf(persona.getTargetId());
                byScopeTarget.put(persona.getPersonaScope() + "|" + target, persona);
            }
        }
        next.setPersonasByCode(byCode);
        next.setPersonasByScopeTarget(byScopeTarget);

        Map<String, ContactConfig> contacts = new HashMap<String, ContactConfig>();
        for (ContactConfig contact : repository.loadContacts()) {
            contacts.put(contact.getStableKey(), contact);
        }
        next.setContactsByStableKey(contacts);

        Map<String, RoomConfig> rooms = new HashMap<String, RoomConfig>();
        for (RoomConfig room : repository.loadRooms()) {
            rooms.put(room.getStableKey(), room);
        }
        next.setRoomsByStableKey(rooms);

        Map<String, RoomMemberConfig> members = new HashMap<String, RoomMemberConfig>();
        for (RoomMemberConfig member : repository.loadRoomMembers()) {
            members.put(member.getStableKey(), member);
        }
        next.setRoomMembersByStableKey(members);

        List<MediaAsset> mediaAssets = repository.loadMediaAssets();
        next.setMediaAssets(mediaAssets);

        this.snapshot = next;
        int stickerCount = 0;
        for (MediaAsset asset : mediaAssets) {
            if ("sticker".equals(asset.getAssetType())) {
                stickerCount++;
            }
        }
        System.out.println("配置中心加载完成：reason=" + reason
                + ", version=" + version
                + ", personas=" + byCode.size()
                + ", contacts=" + contacts.size()
                + ", rooms=" + rooms.size()
                + ", roomMembers=" + members.size()
                + ", mediaAssets=" + mediaAssets.size());
        System.out.println("表情包配置加载完成：enabled=" + stickerCount);
    }
}
