package com.yuno.aichat.conversation;

import com.yuno.aichat.domain.ContactConfig;
import com.yuno.aichat.domain.RoomConfig;
import com.yuno.aichat.domain.RoomMemberConfig;
import com.yuno.aichat.dto.ChatEntranceRequest;

public class ConversationContext {
    private String traceId;
    private ChatEntranceRequest request;
    private String chatType;
    private String content;
    private String roomName;
    private String rawRoomName;
    private String roomStableKey;
    private String contactName;
    private String contactStableKey;
    private String senderName;
    private String senderStableKey;
    private String senderNameSource;
    private Long senderIdentityId;
    private ContactConfig contactConfig;
    private RoomConfig roomConfig;
    private RoomMemberConfig roomMemberConfig;
    private Long inboundMessageId;

    public String getTraceId() { return traceId; }
    public void setTraceId(String traceId) { this.traceId = traceId; }
    public ChatEntranceRequest getRequest() { return request; }
    public void setRequest(ChatEntranceRequest request) { this.request = request; }
    public String getChatType() { return chatType; }
    public void setChatType(String chatType) { this.chatType = chatType; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getRoomName() { return roomName; }
    public void setRoomName(String roomName) { this.roomName = roomName; }
    public String getRawRoomName() { return rawRoomName; }
    public void setRawRoomName(String rawRoomName) { this.rawRoomName = rawRoomName; }
    public String getRoomStableKey() { return roomStableKey; }
    public void setRoomStableKey(String roomStableKey) { this.roomStableKey = roomStableKey; }
    public String getContactName() { return contactName; }
    public void setContactName(String contactName) { this.contactName = contactName; }
    public String getContactStableKey() { return contactStableKey; }
    public void setContactStableKey(String contactStableKey) { this.contactStableKey = contactStableKey; }
    public String getSenderName() { return senderName; }
    public void setSenderName(String senderName) { this.senderName = senderName; }
    public String getSenderStableKey() { return senderStableKey; }
    public void setSenderStableKey(String senderStableKey) { this.senderStableKey = senderStableKey; }
    public String getSenderNameSource() { return senderNameSource; }
    public void setSenderNameSource(String senderNameSource) { this.senderNameSource = senderNameSource; }
    public Long getSenderIdentityId() { return senderIdentityId; }
    public void setSenderIdentityId(Long senderIdentityId) { this.senderIdentityId = senderIdentityId; }
    public ContactConfig getContactConfig() { return contactConfig; }
    public void setContactConfig(ContactConfig contactConfig) { this.contactConfig = contactConfig; }
    public RoomConfig getRoomConfig() { return roomConfig; }
    public void setRoomConfig(RoomConfig roomConfig) { this.roomConfig = roomConfig; }
    public RoomMemberConfig getRoomMemberConfig() { return roomMemberConfig; }
    public void setRoomMemberConfig(RoomMemberConfig roomMemberConfig) { this.roomMemberConfig = roomMemberConfig; }
    public Long getInboundMessageId() { return inboundMessageId; }
    public void setInboundMessageId(Long inboundMessageId) { this.inboundMessageId = inboundMessageId; }
}
