package com.yuno.aichat.identity;

import com.yuno.aichat.common.StringUtil;
import com.yuno.aichat.conversation.ConversationContext;
import com.yuno.aichat.domain.ChatMessageRecord;
import com.yuno.aichat.dto.ChatEntranceRequest;
import com.yuno.aichat.entity.BotIdentity;
import com.yuno.aichat.realtime.RealtimeEventDTO;
import com.yuno.aichat.realtime.RealtimeEventRepository;
import com.yuno.aichat.repository.ChatMessageRepository;
import com.yuno.aichat.repository.IdentityProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;

@Service
public class IdentityProfileService {
    private final IdentityProfileRepository repository;
    private final ChatMessageRepository chatMessageRepository;
    private final RealtimeEventRepository realtimeEventRepository;

    public IdentityProfileService(IdentityProfileRepository repository,
                                   ChatMessageRepository chatMessageRepository,
                                   RealtimeEventRepository realtimeEventRepository) {
        this.repository = repository;
        this.chatMessageRepository = chatMessageRepository;
        this.realtimeEventRepository = realtimeEventRepository;
    }

    @Transactional
    public Long observe(ConversationContext context) {
        try {
            ChatEntranceRequest request = context.getRequest();
            if ("room".equals(context.getChatType())) {
                return observeRoomMember(context, request);
            }
            return observePrivateContact(context, request);
        } catch (Exception e) {
            System.err.println("身份档案更新失败：" + e.getMessage());
            return null;
        }
    }

    private Long observeRoomMember(ConversationContext context, ChatEntranceRequest request) {
        boolean isBot = "bot:self".equals(context.getSenderStableKey());
        if (isBot) {
            return repository.ensureBotIdentity();
        }

        String alias = StringUtil.firstNotBlank(request.getRoomAlias(), request.getSenderAlias());
        boolean isFallback = "fallback_id".equals(context.getSenderNameSource());
        boolean unresolved = context.getSenderName() != null && context.getSenderName().startsWith("未知成员_");

        String effectiveStableKey = context.getSenderStableKey();
        String effectiveDisplayName = context.getSenderName();
        String effectiveSource = context.getSenderNameSource();

        // Rule: if current is fallback, check if DB has real identity for same room+wxId
        if (isFallback) {
            BotIdentity realIdentity = repository.selectResolvedByRoomAndWxId(
                    context.getRoomName(), request.getSenderId());
            if (realIdentity != null && StringUtil.isNotBlank(realIdentity.getDisplayName())
                    && !realIdentity.getDisplayName().startsWith("未知成员_")) {
                effectiveStableKey = realIdentity.getIdentityKey();
                effectiveDisplayName = realIdentity.getDisplayName();
                effectiveSource = realIdentity.getNameSource() != null ? realIdentity.getNameSource() : "db_history";
                context.setSenderStableKey(effectiveStableKey);
                context.setSenderName(effectiveDisplayName);
                context.setSenderNameSource(effectiveSource);
                unresolved = false;
            }
        }

        // Rule: if current request has real name, resolve existing unknown entries
        if (!unresolved && !isFallback) {
            repository.resolveByWxId("ROOM_MEMBER", context.getRoomName(), request.getSenderId(),
                    context.getSenderName(), alias, context.getSenderNameSource(), context.getSenderStableKey());
        }

        // Rule: fallback cannot overwrite real names in identity
        if (isFallback) {
            BotIdentity existingByIdentityKey = repository.findIdByKey(effectiveStableKey) != null
                    ? new BotIdentity() : null;
            if (existingByIdentityKey == null) {
                BotIdentity byRoomAndWx = repository.selectResolvedByRoomAndWxId(
                        context.getRoomName(), request.getSenderId());
                if (byRoomAndWx != null && StringUtil.isNotBlank(byRoomAndWx.getDisplayName())
                        && !byRoomAndWx.getDisplayName().startsWith("未知成员_")) {
                    // Don't overwrite real identity with fallback
                    Long id = byRoomAndWx.getId();
                    context.setSenderIdentityId(id);
                    return id;
                }
            }
        }

        Long id = repository.observe("ROOM_MEMBER",
                context.getRoomStableKey(),
                effectiveStableKey,
                effectiveDisplayName,
                alias,
                context.getRoomName(),
                request.getSenderId(),
                effectiveSource,
                isFallback && unresolved);

        context.setSenderIdentityId(id);

        // Rule: once a real name is observed, upgrade this member's old fallback messages
        if (!unresolved && !isFallback && id != null) {
            int upgraded = repository.upgradeFallbackMessages(
                    context.getRoomName(), request.getSenderId(),
                    effectiveDisplayName, effectiveStableKey, id);
            if (upgraded > 0) {
                System.out.println("未知群成员历史消息已升级：roomName=" + context.getRoomName()
                        + ", senderId=" + request.getSenderId()
                        + ", displayName=" + effectiveDisplayName
                        + ", updated=" + upgraded);
            }
        }
        return id;
    }

    private Long observePrivateContact(ConversationContext context, ChatEntranceRequest request) {
        String alias = StringUtil.firstNotBlank(request.getContactAlias(), request.getSenderAlias());
        boolean unresolved = context.getContactName() != null && context.getContactName().startsWith("未知联系人_");
        String wxId = StringUtil.firstNotBlank(request.getContactId(), request.getSenderId());
        if (!unresolved) {
            repository.resolveByWxId("PRIVATE_CONTACT", null, wxId, context.getContactName(), alias,
                    context.getSenderNameSource(), context.getContactStableKey());
        }
        Long id = repository.observe("PRIVATE_CONTACT",
                "private",
                context.getContactStableKey(),
                context.getContactName(),
                alias,
                null,
                wxId,
                context.getSenderNameSource(),
                unresolved);
        context.setSenderIdentityId(id);
        return id;
    }

    public String resolveIdentityByAdmin(Long id, String displayName) {
        String nickname = sanitizeNickname(displayName);
        if (StringUtil.isBlank(nickname)) {
            return "昵称不能为空，长度 1 到 30，且不能包含换行、冒号或斜杠。";
        }
        Map<String, Object> row = repository.findById(id);
        if (row == null) {
            return "没有找到这条身份档案。";
        }
        String identityType = text(row.get("identity_type"));
        String roomName = text(row.get("room_name"));
        String wxId = text(row.get("last_seen_wx_id"));
        if (isRoomMember(identityType) && repository.roomDisplayNameUsedByOtherWxId(roomName, nickname, wxId)) {
            return "这个昵称已经有人用了，换一个更具体的名字吧。";
        }
        String stableKey = isRoomMember(identityType)
                ? "room_member:" + roomName + ":" + nickname
                : "private:" + nickname;
        repository.resolveIdentity(id, nickname, stableKey, "manual_admin");
        if (isRoomMember(identityType)) {
            Long identityId = repository.findIdByKey(stableKey);
            int upgraded = repository.upgradeFallbackMessages(roomName, wxId, nickname, stableKey, identityId);
            System.out.println("后台手动绑定身份：roomName=" + roomName
                    + ", wxId=" + wxId
                    + ", displayName=" + nickname
                    + ", updatedMessages=" + upgraded);
        }
        return "";
    }

    @Transactional
    public Map<String, Object> resolveIdentityFromEvent(Long eventId, String traceId, String displayName) {
        String nickname = sanitizeNickname(displayName);
        if (StringUtil.isBlank(nickname)) {
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("message", "昵称不能为空，长度 1 到 30，且不能包含换行、冒号或斜杠。");
            return result;
        }

        // Find the realtime event
        RealtimeEventDTO event = null;
        if (eventId != null && eventId > 0) {
            event = realtimeEventRepository.selectById(eventId);
        }
        if (event == null && StringUtil.isNotBlank(traceId)) {
            event = realtimeEventRepository.selectByTraceId(traceId);
        }
        if (event == null) {
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("message", "没有找到这条实时事件。");
            return result;
        }

        String effectiveTraceId = StringUtil.firstNotBlank(event.getTraceId(), traceId);
        String roomName = event.getRoomName();
        String senderName = event.getSenderName();

        // Find the corresponding inbound message
        Long identityId = null;
        String wxId = null;
        if (StringUtil.isNotBlank(effectiveTraceId)) {
            ChatMessageRecord msg = chatMessageRepository.findInboundByTraceId(effectiveTraceId);
            if (msg != null) {
                identityId = msg.getSenderIdentityId();
                wxId = msg.getSenderWxIdLastSeen();
                roomName = StringUtil.firstNotBlank(msg.getRoomName(), roomName);
                senderName = StringUtil.firstNotBlank(msg.getSenderName(), senderName);
            }
        }

        // Resolve identity
        if (identityId != null && identityId > 0) {
            repository.resolveIdentity(identityId, nickname,
                    "room_member:" + StringUtil.trimToEmpty(roomName) + ":" + nickname,
                    "manual_admin");
        } else if (StringUtil.isNotBlank(roomName) && StringUtil.isNotBlank(wxId)) {
            repository.resolveByWxId("ROOM_MEMBER", roomName, wxId, nickname, null,
                    "manual_admin",
                    "room_member:" + roomName + ":" + nickname);
            Long id = repository.findIdByKey("room_member:" + roomName + ":" + nickname);
            if (id == null) {
                id = repository.observe("ROOM_MEMBER", "room:" + roomName,
                        "room_member:" + roomName + ":" + nickname,
                        nickname, null, roomName, wxId, "manual_admin", false);
            }
            identityId = id;
        } else if (StringUtil.isNotBlank(roomName) && StringUtil.isNotBlank(senderName)) {
            BotIdentity existing = repository.selectByRoomAndDisplayName(roomName, senderName);
            if (existing != null) {
                identityId = existing.getId();
                wxId = existing.getLastSeenWxId();
                repository.resolveIdentity(identityId, nickname,
                        "room_member:" + roomName + ":" + nickname,
                        "manual_admin");
            }
        }

        // Upgrade fallback messages
        int updated = 0;
        if (StringUtil.isNotBlank(roomName) && StringUtil.isNotBlank(wxId)) {
            String stableKey = "room_member:" + roomName + ":" + nickname;
            updated = repository.upgradeFallbackMessages(roomName, wxId, nickname, stableKey, identityId);
        }

        System.out.println("实时事件身份绑定：eventId=" + eventId
                + ", traceId=" + effectiveTraceId
                + ", displayName=" + nickname
                + ", identityId=" + identityId
                + ", updatedMessages=" + updated);

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("identityId", identityId);
        result.put("displayName", nickname);
        result.put("updatedMessageCount", updated);
        result.put("message", "身份已绑定，历史记录已同步更新");
        return result;
    }

    public String selfIdentify(ConversationContext context, String displayName) {
        if (!"room".equals(context.getChatType())) {
            return "这个命令只在群聊里用。";
        }
        String nickname = sanitizeNickname(displayName);
        if (StringUtil.isBlank(nickname)) {
            return "昵称长度 1 到 30，不能包含换行、冒号或斜杠。";
        }
        String wxId = context.getRequest().getSenderId();
        if (repository.roomDisplayNameUsedByOtherWxId(context.getRoomName(), nickname, wxId)) {
            return "这个昵称已经有人用了，换一个更具体的名字吧。";
        }
        String stableKey = "room_member:" + context.getRoomName() + ":" + nickname;
        repository.resolveByWxId("ROOM_MEMBER", context.getRoomName(), wxId, nickname,
                StringUtil.firstNotBlank(context.getRequest().getRoomAlias(), context.getRequest().getSenderAlias()),
                "self_identify", stableKey);
        Long id = repository.observe("ROOM_MEMBER", context.getRoomStableKey(), stableKey, nickname,
                StringUtil.firstNotBlank(context.getRequest().getRoomAlias(), context.getRequest().getSenderAlias()),
                context.getRoomName(), wxId, "self_identify", false);
        int upgraded = repository.upgradeFallbackMessages(context.getRoomName(), wxId, nickname, stableKey, id);
        context.setSenderName(nickname);
        context.setSenderStableKey(stableKey);
        context.setSenderNameSource("self_identify");
        context.setSenderIdentityId(id);
        System.out.println("群成员自助绑定身份：roomName=" + context.getRoomName()
                + ", senderId=" + wxId
                + ", displayName=" + nickname
                + ", updatedMessages=" + upgraded);
        return "";
    }

    private String sanitizeNickname(String value) {
        String text = StringUtil.trimToEmpty(value);
        if (text.length() == 0 || text.length() > 30) {
            return "";
        }
        if (text.contains("\n") || text.contains("\r") || text.contains(":") || text.contains("/") || text.contains("\\")) {
            return "";
        }
        if ("null".equalsIgnoreCase(text) || "undefined".equalsIgnoreCase(text)) {
            return "";
        }
        return text;
    }

    private String text(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private boolean isRoomMember(String identityType) {
        return "ROOM_MEMBER".equalsIgnoreCase(identityType) || "room_member".equals(identityType);
    }
}
