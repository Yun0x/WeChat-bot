package com.yuno.aichat.entity;

public class BotIdentity {
    private Long id;
    private String identityType;
    private String identityKey;
    private String displayName;
    private String aliasName;
    private Long roomId;
    private String roomName;
    private String lastSeenWxId;
    private String nameSource;
    private Integer unresolved;
    private Integer observedCount;
    private String firstSeenTime;
    private String lastSeenTime;
    private String createTime;
    private String updateTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getIdentityType() { return identityType; }
    public void setIdentityType(String identityType) { this.identityType = identityType; }
    public String getIdentityKey() { return identityKey; }
    public void setIdentityKey(String identityKey) { this.identityKey = identityKey; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public String getAliasName() { return aliasName; }
    public void setAliasName(String aliasName) { this.aliasName = aliasName; }
    public Long getRoomId() { return roomId; }
    public void setRoomId(Long roomId) { this.roomId = roomId; }
    public String getRoomName() { return roomName; }
    public void setRoomName(String roomName) { this.roomName = roomName; }
    public String getLastSeenWxId() { return lastSeenWxId; }
    public void setLastSeenWxId(String lastSeenWxId) { this.lastSeenWxId = lastSeenWxId; }
    public String getNameSource() { return nameSource; }
    public void setNameSource(String nameSource) { this.nameSource = nameSource; }
    public Integer getUnresolved() { return unresolved; }
    public void setUnresolved(Integer unresolved) { this.unresolved = unresolved; }
    public Integer getObservedCount() { return observedCount; }
    public void setObservedCount(Integer observedCount) { this.observedCount = observedCount; }
    public String getFirstSeenTime() { return firstSeenTime; }
    public void setFirstSeenTime(String firstSeenTime) { this.firstSeenTime = firstSeenTime; }
    public String getLastSeenTime() { return lastSeenTime; }
    public void setLastSeenTime(String lastSeenTime) { this.lastSeenTime = lastSeenTime; }
    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }
    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }
}
