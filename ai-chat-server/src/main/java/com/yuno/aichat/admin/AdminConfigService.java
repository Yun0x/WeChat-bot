package com.yuno.aichat.admin;

import com.yuno.aichat.common.StringUtil;
import com.yuno.aichat.configcenter.BotConfigCenter;
import com.yuno.aichat.domain.ContactConfig;
import com.yuno.aichat.domain.MediaAsset;
import com.yuno.aichat.domain.PersonaRecord;
import com.yuno.aichat.domain.RoomConfig;
import com.yuno.aichat.identity.IdentityProfileService;
import com.yuno.aichat.persona.PersonaPreviewService;
import com.yuno.aichat.persona.PersonaService;
import com.yuno.aichat.repository.AdminRepository;
import com.yuno.aichat.repository.BotConfigRepository;
import com.yuno.aichat.repository.IdentityProfileRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AdminConfigService {
    private final BotConfigRepository configRepository;
    private final AdminRepository adminRepository;
    private final IdentityProfileRepository identityProfileRepository;
    private final IdentityProfileService identityProfileService;
    private final BotConfigCenter configCenter;
    private final PersonaService personaService;
    private final PersonaPreviewService personaPreviewService;

    public AdminConfigService(BotConfigRepository configRepository,
                              AdminRepository adminRepository,
                              IdentityProfileRepository identityProfileRepository,
                              IdentityProfileService identityProfileService,
                              BotConfigCenter configCenter,
                              PersonaService personaService,
                              PersonaPreviewService personaPreviewService) {
        this.configRepository = configRepository;
        this.adminRepository = adminRepository;
        this.identityProfileRepository = identityProfileRepository;
        this.identityProfileService = identityProfileService;
        this.configCenter = configCenter;
        this.personaService = personaService;
        this.personaPreviewService = personaPreviewService;
    }

    public Object snapshot() {
        return configCenter.getSnapshot();
    }

    public Map<String, Object> dashboard() {
        return configRepository.dashboard();
    }

    public List<PersonaRecord> listPersonas() {
        return configRepository.listPersonas();
    }

    public List<ContactConfig> listContacts() {
        return configRepository.loadContacts();
    }

    public List<RoomConfig> listRooms() {
        return configRepository.loadRooms();
    }

    public List<Map<String, Object>> listAdminIdentities() {
        return adminRepository.listAdminIdentity();
    }

    public List<MediaAsset> listMediaAssets() {
        return configRepository.listMediaAssets();
    }

    public List<Map<String, Object>> listIdentityProfiles(String roomName, Boolean unresolvedOnly) {
        return identityProfileRepository.listIdentityProfiles(roomName, unresolvedOnly);
    }

    public Object options(String name) {
        return configRepository.options(name);
    }

    public List<Map<String, String>> replyPolicies() {
        List<Map<String, String>> list = new ArrayList<Map<String, String>>();
        list.add(option("MENTION_ONLY", "仅 @ 回复"));
        list.add(option("SMART", "智能回复"));
        list.add(option("ALWAYS", "总是回复"));
        return list;
    }

    public List<Map<String, Object>> personaScopes() {
        List<Map<String, Object>> list = new ArrayList<Map<String, Object>>();
        list.add(scope(1, "ROOM_DEFAULT", "默认群聊人设", false));
        list.add(scope(1, "ROOM_SPECIFIC", "指定群聊人设", true));
        list.add(scope(1, "ROOM_MEMBER", "指定群成员人设", true));
        list.add(scope(2, "PRIVATE_DEFAULT", "默认私聊人设", false));
        list.add(scope(2, "PRIVATE_CONTACT", "指定联系人私聊人设", true));
        return list;
    }

    public void saveGlobal(Map<String, Object> body) {
        configRepository.upsertGlobal(text(body, "configKey", ""), text(body, "configValue", ""), text(body, "valueType", "string"), text(body, "description", ""));
        changed("global_config", "save " + text(body, "configKey", ""));
    }

    public PersonaRecord savePersona(Map<String, Object> body) {
        PersonaRecord persona = personaService.saveFromAdmin(body);
        changed("persona", "save " + persona.getPersonaCode());
        return persona;
    }

    public void deletePersona(Map<String, Object> body) {
        configRepository.deletePersona(longValue(body.get("id")), text(body, "personaCode", text(body, "persona_code", "")));
        changed("persona", "delete");
    }

    public Object previewPersona(Map<String, Object> body) {
        return personaPreviewService.preview(text(body, "content", ""));
    }

    public void saveContact(ContactConfig config) {
        if (StringUtil.isBlank(config.getContactKey())) {
            config.setContactKey("private:" + StringUtil.firstNotBlank(config.getAliasName(), config.getContactName()));
        }
        configRepository.saveContact(config);
        changed("contact", "save " + config.getContactKey());
    }

    public void saveRoom(RoomConfig config) {
        if (StringUtil.isBlank(config.getRoomKey())) {
            config.setRoomKey("room:" + config.getRoomName());
        }
        if (config.getReplyProbability() == null) {
            config.setReplyProbability(BigDecimal.ONE);
        }
        config.setReplyPolicy(normalizeReplyPolicy(config.getReplyPolicy()));
        configRepository.saveRoom(config);
        changed("room", "save " + config.getRoomKey());
    }

    public void saveAdminIdentity(Map<String, Object> body) {
        adminRepository.saveAdminIdentity(body);
        changed("admin_identity", "save");
    }

    public void saveMediaAsset(MediaAsset asset) {
        configRepository.saveMediaAsset(asset);
        changed("media_asset", "save " + asset.getAssetKey());
    }

    public void deleteMediaAsset(Map<String, Object> body) {
        configRepository.deleteMediaAsset(text(body, "assetKey", ""));
        changed("media_asset", "delete " + text(body, "assetKey", ""));
    }

    public String resolveIdentity(Map<String, Object> body) {
        Long id = longValue(body.get("id"));
        String error = identityProfileService.resolveIdentityByAdmin(id == null ? 0L : id, text(body, "displayName", text(body, "display_name", "")));
        if (StringUtil.isBlank(error)) {
            changed("identity_profile", "resolve " + id);
        }
        return error;
    }

    public Map<String, Object> resolveIdentityFromEvent(Map<String, Object> body) {
        Long eventId = longValue(body.get("eventId"));
        String traceId = text(body, "traceId", "");
        String displayName = text(body, "displayName", "");
        return identityProfileService.resolveIdentityFromEvent(eventId, traceId, displayName);
    }

    public void reload() {
        configCenter.reload("manual");
    }

    private void changed(String type, String desc) {
        configRepository.touchVersion(type, desc);
        configCenter.reload(type);
    }

    private String normalizeReplyPolicy(String value) {
        String text = StringUtil.trimToEmpty(value).toUpperCase();
        if ("MENTION_ONLY".equals(text) || "SMART".equals(text) || "ALWAYS".equals(text)) {
            return text;
        }
        if ("mention_only".equals(value)) {
            return "MENTION_ONLY";
        }
        if ("always".equals(value)) {
            return "ALWAYS";
        }
        return "SMART";
    }

    private Map<String, String> option(String value, String label) {
        Map<String, String> map = new HashMap<String, String>();
        map.put("value", value);
        map.put("label", label);
        return map;
    }

    private Map<String, Object> scope(Integer type, String value, String label, boolean targetRequired) {
        Map<String, Object> map = new HashMap<String, Object>();
        map.put("type", type);
        map.put("value", value);
        map.put("label", label);
        map.put("targetRequired", targetRequired);
        return map;
    }

    private String text(Map<String, Object> body, String key, String defaultValue) {
        Object value = body.get(key);
        return value == null ? defaultValue : String.valueOf(value);
    }

    private Long longValue(Object value) {
        if (value == null || StringUtil.isBlank(String.valueOf(value))) {
            return null;
        }
        try {
            return Long.valueOf(String.valueOf(value));
        } catch (Exception e) {
            return null;
        }
    }

}
