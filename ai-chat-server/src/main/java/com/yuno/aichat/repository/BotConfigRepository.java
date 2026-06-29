package com.yuno.aichat.repository;

import com.yuno.aichat.common.StringUtil;
import com.yuno.aichat.domain.ContactConfig;
import com.yuno.aichat.domain.GlobalBotConfig;
import com.yuno.aichat.domain.MediaAsset;
import com.yuno.aichat.domain.PersonaRecord;
import com.yuno.aichat.domain.RoomConfig;
import com.yuno.aichat.domain.RoomMemberConfig;
import com.yuno.aichat.mapper.ConfigMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class BotConfigRepository {
    private final ConfigMapper configMapper;

    public BotConfigRepository(ConfigMapper configMapper) {
        this.configMapper = configMapper;
    }

    // === Version ===

    public long currentVersion() {
        try {
            Long value = configMapper.selectVersionNo();
            return value == null ? 0L : value.longValue();
        } catch (Exception e) {
            return 0L;
        }
    }

    public void touchVersion(String type, String desc) {
        String safeDesc = StringUtil.limit(desc, 255);
        try {
            configMapper.insertVersion(type, safeDesc);
        } catch (DuplicateKeyException e) {
            configMapper.incrementVersion(type, safeDesc);
        }
    }

    // === Global Config ===

    public Map<String, String> loadGlobalValues() {
        Map<String, String> result = new HashMap<String, String>();
        try {
            List<Map<String, Object>> rows = configMapper.loadGlobalValues();
            for (Map<String, Object> row : rows) {
                result.put(String.valueOf(row.get("config_key")),
                        row.get("config_value") == null ? "" : String.valueOf(row.get("config_value")));
            }
        } catch (Exception ignored) {
            // table may not exist yet during startup
        }
        return result;
    }

    public void upsertGlobal(String key, String value, String valueType, String description) {
        String safeType = StringUtil.isBlank(valueType) ? "string" : valueType;
        Map<String, Object> existing = configMapper.selectGlobalByKey(key);
        if (existing != null && !existing.isEmpty()) {
            configMapper.updateGlobal(key, value, safeType, description);
        } else {
            try {
                configMapper.insertGlobal(key, value, safeType, description);
            } catch (DuplicateKeyException e) {
                configMapper.updateGlobal(key, value, safeType, description);
            }
        }
    }

    // === Persona ===

    public List<PersonaRecord> loadPersonas() {
        return configMapper.loadPersonas();
    }

    public List<PersonaRecord> listPersonas() {
        return configMapper.listPersonas();
    }

    public void savePersona(PersonaRecord persona) {
        if (persona.getId() != null && persona.getId() > 0) {
            configMapper.updatePersona(persona);
            return;
        }
        try {
            configMapper.insertPersona(persona);
        } catch (DuplicateKeyException e) {
            configMapper.updatePersona(persona);
        }
    }

    public void deletePersona(Long id, String personaCode) {
        if (id != null && id > 0) {
            configMapper.disablePersonaById(id);
            return;
        }
        configMapper.disablePersonaByCode(personaCode);
    }

    public PersonaRecord findPersonaByScopeTarget(String scope, Long targetId) {
        return configMapper.selectPersonaByScopeTarget(scope, targetId);
    }

    public PersonaRecord findPersonaById(Long id) {
        if (id == null) {
            return null;
        }
        return configMapper.selectPersonaById(id);
    }

    // === Contact ===

    public List<ContactConfig> loadContacts() {
        return configMapper.loadContacts();
    }

    public void saveContact(ContactConfig config) {
        ContactConfig existing = configMapper.selectContactByKey(config.getContactKey());
        if (existing != null) {
            configMapper.updateContact(config);
        } else {
            try {
                configMapper.insertContact(config);
            } catch (DuplicateKeyException e) {
                configMapper.updateContact(config);
            }
        }
    }

    public void autoCreatePrivate(String stableKey, String displayName, String aliasName, String lastSeenWxId) {
        ContactConfig existing = configMapper.selectContactByKey(stableKey);
        if (existing != null) {
            return;
        }
        ContactConfig config = new ContactConfig();
        config.setContactName(displayName);
        config.setContactKey(stableKey);
        config.setAliasName(aliasName);
        config.setLastSeenWxId(lastSeenWxId);
        config.setEnabled(1);
        config.setAiEnabled(1);
        config.setContextLimit(50);
        config.setSummaryEnabled(1);
        config.setStickerEnabled(1);
        try {
            configMapper.insertContact(config);
        } catch (DuplicateKeyException e) {
            // already exists, fine
        }
    }

    public ContactConfig findContactByStableKey(String stableKey) {
        return configMapper.selectContactByKey(stableKey);
    }

    // === Room ===

    public List<RoomConfig> loadRooms() {
        return configMapper.loadRooms();
    }

    public void saveRoom(RoomConfig config) {
        RoomConfig existing = configMapper.selectRoomByKey(config.getRoomKey());
        if (existing != null) {
            configMapper.updateRoom(config);
        } else {
            try {
                configMapper.insertRoom(config);
            } catch (DuplicateKeyException e) {
                configMapper.updateRoom(config);
            }
        }
    }

    public void autoCreateRoom(String stableKey, String roomName, String lastSeenRoomId) {
        RoomConfig existing = configMapper.selectRoomByKey(stableKey);
        if (existing != null) {
            return;
        }
        RoomConfig config = new RoomConfig();
        config.setRoomName(roomName);
        config.setRoomKey(stableKey);
        config.setLastSeenRoomId(lastSeenRoomId);
        config.setEnabled(1);
        config.setAiEnabled(0);
        config.setReplyPolicy("SMART");
        config.setAllowNoMention(1);
        config.setCooldownSeconds(8);
        config.setMemberCooldownSeconds(5);
        config.setMaxReplyPerHour(30);
        config.setReplyProbability(BigDecimal.ONE);
        config.setContextLimit(30);
        config.setMemberContextLimit(20);
        config.setSummaryEnabled(1);
        config.setStickerEnabled(1);
        try {
            configMapper.insertRoom(config);
        } catch (DuplicateKeyException e) {
            // already exists, fine
        }
    }

    public RoomConfig findRoomByStableKey(String stableKey) {
        return configMapper.selectRoomByKey(stableKey);
    }

    // === Room Member ===

    public List<RoomMemberConfig> loadRoomMembers() {
        return configMapper.loadRoomMembers();
    }

    public RoomMemberConfig findRoomMemberByStableKey(String stableKey) {
        return configMapper.selectRoomMemberByKey(stableKey);
    }

    // This is now handled by IdentityProfileRepository.autoCreateRoomMember
    // Keeping stub for backward compatibility
    public void autoCreateRoomMember(String stableKey, String roomName, String memberName,
                                      String memberAlias, String lastSeenMemberId) {
        // delegated to IdentityProfileRepository
    }

    // === Media Asset ===

    public List<MediaAsset> loadMediaAssets() {
        return configMapper.loadMediaAssets();
    }

    public List<MediaAsset> listMediaAssets() {
        return configMapper.listMediaAssets();
    }

    public void saveMediaAsset(MediaAsset asset) {
        try {
            configMapper.insertMediaAsset(asset);
        } catch (DuplicateKeyException e) {
            configMapper.updateMediaAsset(asset);
        }
    }

    public void deleteMediaAsset(String assetKey) {
        configMapper.disableMediaAsset(assetKey);
    }

    // === Options ===

    public List<Map<String, Object>> options(String tableName) {
        if ("rooms".equals(tableName)) return configMapper.roomOptions();
        if ("contacts".equals(tableName)) return configMapper.contactOptions();
        if ("identities".equals(tableName)) return configMapper.identityOptions();
        if ("personas".equals(tableName)) return configMapper.personaOptions();
        return new java.util.ArrayList<Map<String, Object>>();
    }

    // === Dashboard ===

    public Map<String, Object> dashboard() {
        return configMapper.dashboard();
    }
}
