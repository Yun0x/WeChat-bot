package com.yuno.aichat.realtime;

import com.fasterxml.jackson.annotation.JsonIgnore;

public class RealtimeEventDTO {
    private Long id;
    private String traceId;
    private String eventType;
    private String chatType;
    private String roomName;
    private String contactName;
    private String senderName;
    private String direction;
    private String title;
    private String summary;
    private String contentPreview;
    private String replyPreview;
    private Boolean needReply;
    private String replyType;
    private String replyReason;
    private String commandName;
    private Boolean aiCalled;
    private Integer fileCount;
    private String status;
    private String createTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    @JsonIgnore
    public String getTraceId() { return traceId; }
    public void setTraceId(String traceId) { this.traceId = traceId; }
    public String getShortTraceId() {
        if (traceId == null || traceId.length() == 0) {
            return "";
        }
        return traceId.length() <= 8 ? traceId : traceId.substring(0, 8);
    }
    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }
    public String getChatType() { return chatType; }
    public void setChatType(String chatType) { this.chatType = chatType; }
    public String getRoomName() { return roomName; }
    public void setRoomName(String roomName) { this.roomName = roomName; }
    public String getContactName() { return contactName; }
    public void setContactName(String contactName) { this.contactName = contactName; }
    public String getSenderName() { return senderName; }
    public void setSenderName(String senderName) { this.senderName = senderName; }
    public String getDirection() { return direction; }
    public void setDirection(String direction) { this.direction = direction; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public String getContentPreview() { return contentPreview; }
    public void setContentPreview(String contentPreview) { this.contentPreview = contentPreview; }
    public String getReplyPreview() { return replyPreview; }
    public void setReplyPreview(String replyPreview) { this.replyPreview = replyPreview; }
    public Boolean getNeedReply() { return needReply; }
    public void setNeedReply(Boolean needReply) { this.needReply = needReply; }
    public String getReplyType() { return replyType; }
    public void setReplyType(String replyType) { this.replyType = replyType; }
    public String getReplyReason() { return replyReason; }
    public void setReplyReason(String replyReason) { this.replyReason = replyReason; }
    public String getCommandName() { return commandName; }
    public void setCommandName(String commandName) { this.commandName = commandName; }
    public Boolean getAiCalled() { return aiCalled; }
    public void setAiCalled(Boolean aiCalled) { this.aiCalled = aiCalled; }
    public Integer getFileCount() { return fileCount; }
    public void setFileCount(Integer fileCount) { this.fileCount = fileCount; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }
}
