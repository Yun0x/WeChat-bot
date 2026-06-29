package com.yuno.aichat.repository;

import com.yuno.aichat.common.StringUtil;
import com.yuno.aichat.entity.BotIdentity;
import com.yuno.aichat.mapper.IdentityMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Repository
public class IdentityProfileRepository {
    private final IdentityMapper identityMapper;

    public IdentityProfileRepository(IdentityMapper identityMapper) {
        this.identityMapper = identityMapper;
    }

    public String findLastKnownNameByWxId(String identityType, String wxId) {
        if (StringUtil.isBlank(wxId)) {
            return "";
        }
        try {
            String name = identityMapper.selectLastKnownNameByWxId(normalizeType(identityType), wxId);
            return name == null ? "" : name;
        } catch (Exception e) {
            return "";
        }
    }

    public String findLastKnownNameByRoomAndWxId(String roomName, String wxId) {
        if (StringUtil.isBlank(roomName) || StringUtil.isBlank(wxId)) {
            return "";
        }
        try {
            String name = identityMapper.selectLastKnownNameByRoomAndWxId(roomName, wxId);
            return name == null ? "" : name;
        } catch (Exception e) {
            return "";
        }
    }

    @Transactional
    public Long observe(String identityType,
                        String scopeKey,
                        String stableKey,
                        String displayName,
                        String aliasName,
                        String roomName,
                        String wxId,
                        String nameSource,
                        boolean unresolved) {
        if (StringUtil.isBlank(stableKey) || StringUtil.isBlank(displayName)) {
            return null;
        }

        BotIdentity existing = identityMapper.selectByIdentityKey(stableKey);
        if (existing != null) {
            updateObserved(existing, aliasName, roomName, wxId, nameSource, unresolved);
            identityMapper.updateIdentityObserved(existing);
            return existing.getId();
        }

        BotIdentity identity = new BotIdentity();
        identity.setIdentityType(normalizeType(identityType));
        identity.setIdentityKey(stableKey);
        identity.setDisplayName(displayName);
        identity.setAliasName(aliasName);
        identity.setRoomName(roomName);
        identity.setLastSeenWxId(wxId);
        identity.setNameSource(nameSource);
        identity.setUnresolved(unresolved ? 1 : 0);

        try {
            identityMapper.insertIdentity(identity);
        } catch (DuplicateKeyException e) {
            BotIdentity concurrent = identityMapper.selectByIdentityKey(stableKey);
            if (concurrent != null) {
                updateObserved(concurrent, aliasName, roomName, wxId, nameSource, unresolved);
                identityMapper.updateIdentityObserved(concurrent);
                return concurrent.getId();
            }
        }

        Long id = identityMapper.selectIdByIdentityKey(stableKey);
        if (id == null) {
            BotIdentity retry = identityMapper.selectByIdentityKey(stableKey);
            if (retry != null) {
                return retry.getId();
            }
            return null;
        }
        return id;
    }

    public void resolveByWxId(String identityType, String roomName, String wxId,
                               String displayName, String aliasName, String nameSource, String stableKey) {
        if (StringUtil.isBlank(wxId) || StringUtil.isBlank(displayName)
                || displayName.startsWith("未知成员_") || displayName.startsWith("未知联系人_")) {
            return;
        }
        String type = normalizeType(identityType);
        try {
            identityMapper.updateIdentityResolvedByWxId(type, wxId, displayName, aliasName, nameSource, stableKey, roomName);
        } catch (DuplicateKeyException duplicateStableKey) {
            identityMapper.updateIdentityResolvedByWxIdNoKey(type, wxId, displayName, aliasName, nameSource, roomName);
        }
    }

    public List<Map<String, Object>> listIdentityProfiles(String roomName, Boolean unresolvedOnly) {
        return identityMapper.listIdentityProfiles(roomName, unresolvedOnly);
    }

    public Map<String, Object> findById(Long id) {
        return identityMapper.findById(id);
    }

    public Long findIdByKey(String stableKey) {
        if (StringUtil.isBlank(stableKey)) {
            return null;
        }
        return identityMapper.selectIdByIdentityKey(stableKey);
    }

    public boolean roomDisplayNameUsedByOtherWxId(String roomName, String displayName, String wxId) {
        return identityMapper.roomDisplayNameUsedByOtherWxId(roomName, displayName, wxId);
    }

    public void resolveIdentity(Long id, String displayName, String stableKey, String nameSource) {
        identityMapper.updateIdentityManualResolved(id, displayName, stableKey, nameSource);
    }

    @Transactional
    public Long ensureBotIdentity() {
        Long id = identityMapper.selectBotIdentityId();
        if (id != null) {
            identityMapper.updateBotIdentityObserved();
            return id;
        }

        try {
            identityMapper.insertBotIdentity();
        } catch (DuplicateKeyException e) {
            // concurrent insert, ignore
        }

        id = identityMapper.selectBotIdentityId();
        if (id == null) {
            throw new IllegalStateException("bot:self identity create failed");
        }
        return id;
    }

    public void autoCreateRoomMember(String stableKey, String roomName, String memberName,
                                      String memberAlias, String lastSeenMemberId) {
        BotIdentity identity = new BotIdentity();
        identity.setIdentityKey(stableKey);
        identity.setDisplayName(memberName);
        identity.setAliasName(memberAlias);
        identity.setRoomName(roomName);
        identity.setLastSeenWxId(lastSeenMemberId);
        identity.setUnresolved(memberName != null && memberName.startsWith("未知成员_") ? 1 : 0);
        try {
            identityMapper.insertAutoCreateRoomMember(identity);
        } catch (DuplicateKeyException e) {
            // already exists, fine
        }
    }

    public BotIdentity selectResolvedByRoomAndWxId(String roomName, String wxId) {
        return identityMapper.selectResolvedByRoomAndWxId(roomName, wxId);
    }

    public BotIdentity selectByRoomAndDisplayName(String roomName, String displayName) {
        return identityMapper.selectByRoomAndDisplayName(roomName, displayName);
    }

    private void updateObserved(BotIdentity identity, String aliasName, String roomName,
                                 String wxId, String nameSource, boolean unresolved) {
        if (StringUtil.isNotBlank(aliasName)) {
            identity.setAliasName(aliasName);
        }
        if (StringUtil.isNotBlank(roomName)) {
            identity.setRoomName(roomName);
        }
        if (StringUtil.isNotBlank(wxId)) {
            identity.setLastSeenWxId(wxId);
        }
        if (StringUtil.isNotBlank(nameSource) && !"manual_admin".equals(identity.getNameSource())) {
            identity.setNameSource(nameSource);
        }
        if (!unresolved && identity.getUnresolved() != null && identity.getUnresolved() == 1) {
            identity.setUnresolved(0);
        }
        identity.setUnresolved(unresolved ? 1 : identity.getUnresolved());
    }

    public int upgradeFallbackMessages(String roomName, String wxId, String displayName, String stableKey, Long identityId) {
        int updated = identityMapper.updateFallbackMessagesByWxId(roomName, wxId, displayName, stableKey, identityId);
        updated += identityMapper.updateFallbackTriggerByWxId(roomName, wxId, displayName, stableKey);
        return updated;
    }

    private String normalizeType(String identityType) {
        String text = StringUtil.trimToEmpty(identityType).toUpperCase();
        if ("ROOM_MEMBER".equals(text) || "ROOM-MEMBER".equals(text)) {
            return "ROOM_MEMBER";
        }
        if ("PRIVATE_CONTACT".equals(text) || "PRIVATE-CONTACT".equals(text)) {
            return "PRIVATE_CONTACT";
        }
        if ("BOT".equals(text)) {
            return "BOT";
        }
        if ("room_member".equals(identityType)) {
            return "ROOM_MEMBER";
        }
        if ("private_contact".equals(identityType)) {
            return "PRIVATE_CONTACT";
        }
        return text.length() == 0 ? "PRIVATE_CONTACT" : text;
    }
}
