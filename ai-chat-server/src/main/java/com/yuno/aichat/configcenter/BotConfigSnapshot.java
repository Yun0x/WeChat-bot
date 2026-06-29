package com.yuno.aichat.configcenter;

import com.yuno.aichat.domain.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BotConfigSnapshot {
    private long versionNo;
    private GlobalBotConfig globalConfig;
    private Map<String, PersonaRecord> personasByCode = new HashMap<String, PersonaRecord>();
    private Map<String, PersonaRecord> personasByScopeTarget = new HashMap<String, PersonaRecord>();
    private Map<String, ContactConfig> contactsByStableKey = new HashMap<String, ContactConfig>();
    private Map<String, RoomConfig> roomsByStableKey = new HashMap<String, RoomConfig>();
    private Map<String, RoomMemberConfig> roomMembersByStableKey = new HashMap<String, RoomMemberConfig>();
    private List<MediaAsset> mediaAssets = new ArrayList<MediaAsset>();

    public PersonaRecord personaByCode(String code) {
        return personasByCode.get(code);
    }

    public PersonaRecord personaByScopeTarget(String scopeType, String targetKey) {
        return personasByScopeTarget.get(scopeType + "|" + targetKey);
    }

    public ContactConfig contact(String stableKey) {
        return contactsByStableKey.get(stableKey);
    }

    public RoomConfig room(String stableKey) {
        return roomsByStableKey.get(stableKey);
    }

    public RoomConfig roomByStableKeyOrAlias(String stableKey, String observedRoomName) {
        RoomConfig direct = roomsByStableKey.get(stableKey);
        if (direct != null) {
            return direct;
        }
        if (observedRoomName == null || observedRoomName.trim().length() == 0) {
            return null;
        }
        String observed = observedRoomName.trim();
        for (RoomConfig room : roomsByStableKey.values()) {
            if (room == null) {
                continue;
            }
            if (observed.equals(room.getRoomName())) {
                return room;
            }
            String aliases = room.getAliasNames();
            if (aliases == null || aliases.trim().length() == 0) {
                continue;
            }
            String[] parts = aliases.split(",");
            for (String part : parts) {
                if (observed.equals(part == null ? "" : part.trim())) {
                    return room;
                }
            }
        }
        return null;
    }

    public RoomMemberConfig roomMember(String stableKey) {
        return roomMembersByStableKey.get(stableKey);
    }

    public long getVersionNo() { return versionNo; }
    public void setVersionNo(long versionNo) { this.versionNo = versionNo; }
    public GlobalBotConfig getGlobalConfig() { return globalConfig; }
    public void setGlobalConfig(GlobalBotConfig globalConfig) { this.globalConfig = globalConfig; }
    public Map<String, PersonaRecord> getPersonasByCode() { return personasByCode; }
    public void setPersonasByCode(Map<String, PersonaRecord> personasByCode) { this.personasByCode = personasByCode; }
    public Map<String, PersonaRecord> getPersonasByScopeTarget() { return personasByScopeTarget; }
    public void setPersonasByScopeTarget(Map<String, PersonaRecord> personasByScopeTarget) { this.personasByScopeTarget = personasByScopeTarget; }
    public Map<String, ContactConfig> getContactsByStableKey() { return contactsByStableKey; }
    public void setContactsByStableKey(Map<String, ContactConfig> contactsByStableKey) { this.contactsByStableKey = contactsByStableKey; }
    public Map<String, RoomConfig> getRoomsByStableKey() { return roomsByStableKey; }
    public void setRoomsByStableKey(Map<String, RoomConfig> roomsByStableKey) { this.roomsByStableKey = roomsByStableKey; }
    public Map<String, RoomMemberConfig> getRoomMembersByStableKey() { return roomMembersByStableKey; }
    public void setRoomMembersByStableKey(Map<String, RoomMemberConfig> roomMembersByStableKey) { this.roomMembersByStableKey = roomMembersByStableKey; }
    public List<MediaAsset> getMediaAssets() { return mediaAssets; }
    public void setMediaAssets(List<MediaAsset> mediaAssets) { this.mediaAssets = mediaAssets; }
}
