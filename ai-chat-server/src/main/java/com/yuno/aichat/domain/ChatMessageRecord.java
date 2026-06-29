package com.yuno.aichat.domain;

import java.util.Date;

public class ChatMessageRecord {
    private Long id;
    private String messageUid;
    private String traceId;
    private String chatType;
    private String direction;
    private String role;
    private String messageType;
    private Long roomId;
    private String roomName;
    private String rawRoomName;
    private String roomStableKey;
    private String roomWxIdLastSeen;
    private Long contactId;
    private String contactName;
    private String contactStableKey;
    private String contactWxIdLastSeen;
    private Long senderIdentityId;
    private String senderName;
    private String senderStableKey;
    private String senderWxIdLastSeen;
    private String senderNameSource;
    private Long triggerIdentityId;
    private String triggerSenderName;
    private String triggerSenderStableKey;
    private String triggerSenderWxId;
    private String content;
    private String rawContent;
    private Integer contentLength;
    private Boolean needReply;
    private String replyReason;
    private String commandName;
    private Date createTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getMessageUid() { return messageUid; }
    public void setMessageUid(String messageUid) { this.messageUid = messageUid; }
    public String getTraceId() { return traceId; }
    public void setTraceId(String traceId) { this.traceId = traceId; }
    public String getChatType() { return chatType; }
    public void setChatType(String chatType) { this.chatType = chatType; }
    public String getDirection() { return direction; }
    public void setDirection(String direction) { this.direction = direction; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getMessageType() { return messageType; }
    public void setMessageType(String messageType) { this.messageType = messageType; }
    public Long getRoomId() { return roomId; }
    public void setRoomId(Long roomId) { this.roomId = roomId; }
    public String getRoomName() { return roomName; }
    public void setRoomName(String roomName) { this.roomName = roomName; }
    public String getRawRoomName() { return rawRoomName; }
    public void setRawRoomName(String rawRoomName) { this.rawRoomName = rawRoomName; }
    public String getRoomStableKey() { return roomStableKey; }
    public void setRoomStableKey(String roomStableKey) { this.roomStableKey = roomStableKey; }
    public String getRoomWxIdLastSeen() { return roomWxIdLastSeen; }
    public void setRoomWxIdLastSeen(String roomWxIdLastSeen) { this.roomWxIdLastSeen = roomWxIdLastSeen; }
    public Long getContactId() { return contactId; }
    public void setContactId(Long contactId) { this.contactId = contactId; }
    public String getContactName() { return contactName; }
    public void setContactName(String contactName) { this.contactName = contactName; }
    public String getContactStableKey() { return contactStableKey; }
    public void setContactStableKey(String contactStableKey) { this.contactStableKey = contactStableKey; }
    public String getContactWxIdLastSeen() { return contactWxIdLastSeen; }
    public void setContactWxIdLastSeen(String contactWxIdLastSeen) { this.contactWxIdLastSeen = contactWxIdLastSeen; }
    public Long getSenderIdentityId() { return senderIdentityId; }
    public void setSenderIdentityId(Long senderIdentityId) { this.senderIdentityId = senderIdentityId; }
    public String getSenderName() { return senderName; }
    public void setSenderName(String senderName) { this.senderName = senderName; }
    public String getSenderStableKey() { return senderStableKey; }
    public void setSenderStableKey(String senderStableKey) { this.senderStableKey = senderStableKey; }
    public String getSenderWxIdLastSeen() { return senderWxIdLastSeen; }
    public void setSenderWxIdLastSeen(String senderWxIdLastSeen) { this.senderWxIdLastSeen = senderWxIdLastSeen; }
    public String getSenderNameSource() { return senderNameSource; }
    public void setSenderNameSource(String senderNameSource) { this.senderNameSource = senderNameSource; }
    public Long getTriggerIdentityId() { return triggerIdentityId; }
    public void setTriggerIdentityId(Long triggerIdentityId) { this.triggerIdentityId = triggerIdentityId; }
    public String getTriggerSenderName() { return triggerSenderName; }
    public void setTriggerSenderName(String triggerSenderName) { this.triggerSenderName = triggerSenderName; }
    public String getTriggerSenderStableKey() { return triggerSenderStableKey; }
    public void setTriggerSenderStableKey(String triggerSenderStableKey) { this.triggerSenderStableKey = triggerSenderStableKey; }
    public String getTriggerSenderWxId() { return triggerSenderWxId; }
    public void setTriggerSenderWxId(String triggerSenderWxId) { this.triggerSenderWxId = triggerSenderWxId; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getRawContent() { return rawContent; }
    public void setRawContent(String rawContent) { this.rawContent = rawContent; }
    public Integer getContentLength() { return contentLength; }
    public void setContentLength(Integer contentLength) { this.contentLength = contentLength; }
    public Boolean getNeedReply() { return needReply; }
    public void setNeedReply(Boolean needReply) { this.needReply = needReply; }
    public String getReplyReason() { return replyReason; }
    public void setReplyReason(String replyReason) { this.replyReason = replyReason; }
    public String getCommandName() { return commandName; }
    public void setCommandName(String commandName) { this.commandName = commandName; }
    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
}
