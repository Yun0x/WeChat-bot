package com.yuno.aichat.identity;

import com.yuno.aichat.common.StringUtil;
import com.yuno.aichat.dto.ChatEntranceRequest;
import com.yuno.aichat.repository.IdentityProfileRepository;
import org.springframework.stereotype.Component;

@Component
public class IdentityKeyBuilder {
    private final IdentityProfileRepository identityProfileRepository;

    public IdentityKeyBuilder(IdentityProfileRepository identityProfileRepository) {
        this.identityProfileRepository = identityProfileRepository;
    }

    public String contactDisplayName(ChatEntranceRequest request) {
        String id = StringUtil.firstNotBlank(request.getContactId(), request.getSenderId());
        String known = identityProfileRepository.findLastKnownNameByWxId("PRIVATE_CONTACT", id);
        String real = firstRealName(
                request.getContactAlias(),
                request.getContactName(),
                request.getSenderAlias(),
                request.getSenderName(),
                request.getUserName());
        return StringUtil.firstNotBlank(real, known, "未知联系人_" + shortHash(id));
    }

    public String contactNameSource(ChatEntranceRequest request) {
        if (isRealName(request.getContactAlias())) return "contact_name";
        if (isRealName(request.getContactName())) return "contact_name";
        if (isRealName(request.getSenderAlias())) return "contact_name";
        if (isRealName(request.getSenderName())) return "contact_name";
        if (isRealName(request.getUserName())) return "contact_name";
        return "fallback_id";
    }

    public String contactStableKey(ChatEntranceRequest request) {
        return "private:" + contactDisplayName(request);
    }

    public String roomStableKey(ChatEntranceRequest request) {
        String roomName = StringUtil.firstNotBlank(request.getRoomName(), "未知群_" + shortHash(request.getRoomId()));
        return "room:" + roomName;
    }

    public String senderDisplayName(ChatEntranceRequest request) {
        String known = StringUtil.firstNotBlank(
                identityProfileRepository.findLastKnownNameByRoomAndWxId(request.getRoomName(), request.getSenderId()),
                identityProfileRepository.findLastKnownNameByWxId("ROOM_MEMBER", request.getSenderId()));
        String real = firstRealName(
                request.getRoomMemberName(),
                request.getRoomAlias(),
                request.getSenderAlias(),
                request.getSenderName(),
                request.getUserName());
        return StringUtil.firstNotBlank(real, known, "未知成员_" + shortHash(request.getSenderId()));
    }

    public String senderNameSource(ChatEntranceRequest request) {
        if (isRealName(request.getRoomMemberName())) return StringUtil.firstNotBlank(request.getSenderNameSource(), "room_alias");
        if (isRealName(request.getRoomAlias())) return "room_alias";
        if (isRealName(request.getSenderAlias())) return "contact_name";
        if (isRealName(request.getSenderName())) return "contact_name";
        if (isRealName(request.getUserName())) return "contact_name";
        if (StringUtil.isNotBlank(identityProfileRepository.findLastKnownNameByRoomAndWxId(request.getRoomName(), request.getSenderId()))
                || StringUtil.isNotBlank(identityProfileRepository.findLastKnownNameByWxId("ROOM_MEMBER", request.getSenderId()))) {
            return "db_history";
        }
        return "fallback_id";
    }

    public String roomMemberStableKey(ChatEntranceRequest request) {
        String roomName = StringUtil.firstNotBlank(request.getRoomName(), "未知群_" + shortHash(request.getRoomId()));
        return "room_member:" + roomName + ":" + senderDisplayName(request);
    }

    public String shortHash(String value) {
        String text = StringUtil.trimToEmpty(value);
        if (text.length() == 0) {
            return "unknown";
        }
        String cleaned = text.replaceAll("[^A-Za-z0-9]", "");
        if (cleaned.length() >= 8) {
            return cleaned.substring(cleaned.length() - 8);
        }
        String hash = Integer.toHexString(text.hashCode()).replace("-", "");
        return hash.length() > 8 ? hash.substring(hash.length() - 8) : hash;
    }

    private String firstRealName(String... values) {
        if (values == null) {
            return "";
        }
        for (String value : values) {
            if (isRealName(value)) {
                return value.trim();
            }
        }
        return "";
    }

    private boolean isRealName(String value) {
        String text = StringUtil.trimToEmpty(value);
        if (text.length() == 0) {
            return false;
        }
        if ("null".equalsIgnoreCase(text) || "undefined".equalsIgnoreCase(text)) {
            return false;
        }
        return !text.startsWith("未知成员_") && !text.startsWith("未知联系人_");
    }
}
