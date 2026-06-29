package com.yuno.aichat.dto;

public class ChatEntranceRequest {
    private String wxMessageId;
    private String chatType;
    private String roomId;
    private String roomName;
    private String contactId;
    private String contactName;
    private String contactAlias;
    private String senderId;
    private String senderName;
    private String senderAlias;
    private String roomMemberName;
    private String roomAlias;
    private String senderNameSource;
    private String userName;
    private String messageType;
    private String content;
    private String rawContent;
    private Boolean atBot;
    private Boolean fromSelf;
    private String createTime;

    public String getWxMessageId() {
        return wxMessageId;
    }

    public void setWxMessageId(String wxMessageId) {
        this.wxMessageId = wxMessageId;
    }

    public String getChatType() {
        return chatType;
    }

    public void setChatType(String chatType) {
        this.chatType = chatType;
    }

    public String getRoomId() {
        return roomId;
    }

    public void setRoomId(String roomId) {
        this.roomId = roomId;
    }

    public String getRoomName() {
        return roomName;
    }

    public void setRoomName(String roomName) {
        this.roomName = roomName;
    }

    public String getContactId() {
        return contactId;
    }

    public void setContactId(String contactId) {
        this.contactId = contactId;
    }

    public String getContactName() {
        return contactName;
    }

    public void setContactName(String contactName) {
        this.contactName = contactName;
    }

    public String getContactAlias() {
        return contactAlias;
    }

    public void setContactAlias(String contactAlias) {
        this.contactAlias = contactAlias;
    }

    public String getSenderId() {
        return senderId;
    }

    public void setSenderId(String senderId) {
        this.senderId = senderId;
    }

    public String getSenderName() {
        return senderName;
    }

    public void setSenderName(String senderName) {
        this.senderName = senderName;
    }

    public String getSenderAlias() {
        return senderAlias;
    }

    public void setSenderAlias(String senderAlias) {
        this.senderAlias = senderAlias;
    }

    public String getRoomMemberName() {
        return roomMemberName;
    }

    public void setRoomMemberName(String roomMemberName) {
        this.roomMemberName = roomMemberName;
    }

    public String getRoomAlias() {
        return roomAlias;
    }

    public void setRoomAlias(String roomAlias) {
        this.roomAlias = roomAlias;
    }

    public String getSenderNameSource() {
        return senderNameSource;
    }

    public void setSenderNameSource(String senderNameSource) {
        this.senderNameSource = senderNameSource;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public String getMessageType() {
        return messageType;
    }

    public void setMessageType(String messageType) {
        this.messageType = messageType;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getRawContent() {
        return rawContent;
    }

    public void setRawContent(String rawContent) {
        this.rawContent = rawContent;
    }

    public Boolean getAtBot() {
        return atBot;
    }

    public void setAtBot(Boolean atBot) {
        this.atBot = atBot;
    }

    public Boolean getFromSelf() {
        return fromSelf;
    }

    public void setFromSelf(Boolean fromSelf) {
        this.fromSelf = fromSelf;
    }

    public String getCreateTime() {
        return createTime;
    }

    public void setCreateTime(String createTime) {
        this.createTime = createTime;
    }
}
