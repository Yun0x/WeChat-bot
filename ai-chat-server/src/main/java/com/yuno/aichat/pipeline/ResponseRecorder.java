package com.yuno.aichat.pipeline;

import com.yuno.aichat.common.StringUtil;
import com.yuno.aichat.conversation.ConversationContext;
import com.yuno.aichat.domain.ChatMessageRecord;
import com.yuno.aichat.realtime.RealtimeEventPublisher;
import com.yuno.aichat.repository.ChatMessageRepository;
import com.yuno.aichat.repository.IdentityProfileRepository;
import org.springframework.stereotype.Component;

@Component
public class ResponseRecorder {
    private final ChatMessageRepository chatMessageRepository;
    private final IdentityProfileRepository identityProfileRepository;
    private final RealtimeEventPublisher realtimeEventPublisher;

    public ResponseRecorder(ChatMessageRepository chatMessageRepository,
                            IdentityProfileRepository identityProfileRepository,
                            RealtimeEventPublisher realtimeEventPublisher) {
        this.chatMessageRepository = chatMessageRepository;
        this.identityProfileRepository = identityProfileRepository;
        this.realtimeEventPublisher = realtimeEventPublisher;
    }

    public Long recordOutbound(ConversationContext context, String reply, String reason, String commandName) {
        return recordOutbound(context, reply, reason, commandName, false, "text", 0);
    }

    public Long recordOutbound(ConversationContext context, String reply, String reason, String commandName,
                               boolean aiCalled, String replyType, int fileCount) {
        ChatMessageRecord record = new ChatMessageRecord();
        record.setMessageUid(null);
        record.setTraceId(context.getTraceId());
        record.setChatType(context.getChatType());
        record.setDirection("out");
        record.setRole("assistant");
        record.setMessageType("text");
        record.setRoomId(context.getRoomConfig() == null ? null : context.getRoomConfig().getId());
        record.setRoomName(context.getRoomName());
        record.setRawRoomName(context.getRawRoomName());
        record.setRoomStableKey(context.getRoomStableKey());
        record.setRoomWxIdLastSeen(context.getRequest().getRoomId());
        record.setContactId(context.getContactConfig() == null ? null : context.getContactConfig().getId());
        record.setContactName(context.getContactName());
        record.setContactStableKey(context.getContactStableKey());
        record.setContactWxIdLastSeen(context.getRequest().getContactId());
        record.setSenderIdentityId(identityProfileRepository.ensureBotIdentity());
        record.setSenderName("机器人");
        record.setSenderStableKey("bot:self");
        record.setSenderWxIdLastSeen(null);
        record.setSenderNameSource("bot_self");
        record.setTriggerIdentityId(context.getSenderIdentityId());
        record.setTriggerSenderName(context.getSenderName());
        record.setTriggerSenderStableKey(context.getSenderStableKey());
        record.setTriggerSenderWxId(context.getRequest().getSenderId());
        record.setContent(reply);
        record.setRawContent(reply);
        record.setContentLength(StringUtil.length(reply));
        record.setNeedReply(true);
        record.setReplyReason(reason);
        record.setCommandName(commandName);
        Long id = chatMessageRepository.insert(record);
        System.out.println("出站回复已记录：traceId=" + context.getTraceId()
                + ", chatType=" + context.getChatType()
                + ", roomName=" + context.getRoomName()
                + ", contactName=" + context.getContactName()
                + ", triggerSenderName=" + context.getSenderName()
                + ", replyLength=" + StringUtil.length(reply));
        realtimeEventPublisher.publishOutbound(context, reply, reason, commandName, aiCalled, replyType, fileCount);
        return id;
    }
}
