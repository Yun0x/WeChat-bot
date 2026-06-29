package com.yuno.aichat.repository;

import com.yuno.aichat.common.StringUtil;
import com.yuno.aichat.domain.ChatMessageRecord;
import com.yuno.aichat.mapper.ChatMessageMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class ChatMessageRepository {
    private final ChatMessageMapper mapper;

    public ChatMessageRepository(ChatMessageMapper mapper) {
        this.mapper = mapper;
    }

    public Long insert(ChatMessageRecord record) {
        mapper.insert(record);
        return record.getId();
    }

    public void updateDecision(Long id, boolean needReply, String replyReason, String commandName) {
        if (id == null) {
            return;
        }
        mapper.updateDecision(id, needReply ? 1 : 0, replyReason, commandName);
    }

    public List<ChatMessageRecord> recentPrivate(String contactStableKey, String contactName, int limit) {
        return mapper.recentPrivate(contactStableKey, contactName, limit);
    }

    public List<ChatMessageRecord> allPrivateBefore(String contactStableKey, String contactName, Long beforeId) {
        return mapper.allPrivateBefore(contactStableKey, contactName, beforeId);
    }

    public List<ChatMessageRecord> recentRoom(String roomStableKey, String roomName, int limit) {
        return mapper.recentRoom(roomStableKey, roomName, limit);
    }

    public List<ChatMessageRecord> allRoomBefore(String roomStableKey, String roomName, Long beforeId) {
        return mapper.allRoomBefore(roomStableKey, roomName, beforeId);
    }

    public List<ChatMessageRecord> recentRoomMember(String roomName, String senderName, String senderWxId, int limit) {
        if (StringUtil.isNotBlank(senderName) && !senderName.startsWith("未知成员_")) {
            List<ChatMessageRecord> byName = mapper.recentRoomMember(roomName, senderName, null, limit);
            if (!byName.isEmpty() || StringUtil.isBlank(senderWxId)) {
                return byName;
            }
        }
        return mapper.recentRoomMemberByWxId(roomName, senderWxId, limit);
    }

    public List<ChatMessageRecord> recentRoomMemberByIdentity(String roomName, Long senderIdentityId, String senderName, int limit) {
        if (senderIdentityId != null) {
            List<ChatMessageRecord> byIdentity = mapper.recentRoomMemberByIdentity(roomName, senderIdentityId, limit);
            if (!byIdentity.isEmpty()) {
                return byIdentity;
            }
        }
        return recentRoomMember(roomName, senderName, null, limit);
    }

    public boolean hasRecentRoomReply(String roomStableKey, String roomName, int seconds) {
        return mapper.hasRecentRoomReply(roomStableKey, roomName, seconds);
    }

    public boolean hasRecentSenderReply(String roomStableKey, String roomName, String senderStableKey, String senderName, int seconds) {
        return mapper.hasRecentSenderReply(roomStableKey, roomName, senderStableKey, senderName, seconds);
    }

    public int replyCountLastHour(String roomStableKey, String roomName) {
        return mapper.replyCountLastHour(roomStableKey, roomName);
    }

    public ChatMessageRecord findInboundByTraceId(String traceId) {
        return mapper.selectInboundByTraceId(traceId);
    }
}
