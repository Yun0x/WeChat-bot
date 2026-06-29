package com.yuno.aichat.pipeline;

import com.yuno.aichat.common.StringUtil;
import com.yuno.aichat.conversation.ConversationContext;
import com.yuno.aichat.domain.ChatMessageRecord;
import com.yuno.aichat.dto.ChatEntranceRequest;
import com.yuno.aichat.realtime.RealtimeEventPublisher;
import com.yuno.aichat.repository.ChatMessageRepository;
import org.springframework.stereotype.Component;

@Component
public class MessageRecorder {
    private final ChatMessageRepository chatMessageRepository;
    private final RealtimeEventPublisher realtimeEventPublisher;

    public MessageRecorder(ChatMessageRepository chatMessageRepository, RealtimeEventPublisher realtimeEventPublisher) {
        this.chatMessageRepository = chatMessageRepository;
        this.realtimeEventPublisher = realtimeEventPublisher;
    }

    public Long recordInbound(ConversationContext context) {
        ChatEntranceRequest request = context.getRequest();
        ChatMessageRecord record = new ChatMessageRecord();
        record.setMessageUid(request.getWxMessageId());
        record.setTraceId(context.getTraceId());
        record.setChatType(context.getChatType());
        record.setDirection("in");
        record.setRole("user");
        record.setMessageType(request.getMessageType());
        record.setRoomId(context.getRoomConfig() == null ? null : context.getRoomConfig().getId());
        record.setRoomName(context.getRoomName());
        record.setRawRoomName(context.getRawRoomName());
        record.setRoomStableKey(context.getRoomStableKey());
        record.setRoomWxIdLastSeen(request.getRoomId());
        record.setContactId(context.getContactConfig() == null ? null : context.getContactConfig().getId());
        record.setContactName(context.getContactName());
        record.setContactStableKey(context.getContactStableKey());
        record.setContactWxIdLastSeen(request.getContactId());
        record.setSenderIdentityId(context.getSenderIdentityId());
        record.setSenderName(context.getSenderName());
        record.setSenderStableKey(context.getSenderStableKey());
        record.setSenderWxIdLastSeen(request.getSenderId());
        record.setSenderNameSource(context.getSenderNameSource());
        record.setContent(context.getContent());
        record.setRawContent(request.getRawContent());
        record.setContentLength(StringUtil.length(context.getContent()));
        Long id = chatMessageRepository.insert(record);
        context.setInboundMessageId(id);
        System.out.println("入站消息已记录：traceId=" + context.getTraceId()
                + ", chatType=" + context.getChatType()
                + ", roomName=" + context.getRoomName()
                + ", contactName=" + context.getContactName()
                + ", senderName=" + context.getSenderName()
                + ", senderNameSource=" + context.getSenderNameSource()
                + ", contentLength=" + StringUtil.length(context.getContent()));
        realtimeEventPublisher.publishInbound(context);
        return id;
    }
}
