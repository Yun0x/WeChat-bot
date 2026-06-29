package com.yuno.aichat.domain;

public class RoomMemberConfig {
    private Long id;
    private String roomName;
    private String memberDisplayName;
    private String memberAliasName;
    private String stableKey;
    private String lastSeenMemberId;
    private Integer enabled;
    private String personaCode;
    private Integer contextLimit;
    private String remark;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getRoomName() { return roomName; }
    public void setRoomName(String roomName) { this.roomName = roomName; }
    public String getMemberDisplayName() { return memberDisplayName; }
    public void setMemberDisplayName(String memberDisplayName) { this.memberDisplayName = memberDisplayName; }
    public String getMemberAliasName() { return memberAliasName; }
    public void setMemberAliasName(String memberAliasName) { this.memberAliasName = memberAliasName; }
    public String getStableKey() { return stableKey; }
    public void setStableKey(String stableKey) { this.stableKey = stableKey; }
    public String getLastSeenMemberId() { return lastSeenMemberId; }
    public void setLastSeenMemberId(String lastSeenMemberId) { this.lastSeenMemberId = lastSeenMemberId; }
    public Integer getEnabled() { return enabled; }
    public void setEnabled(Integer enabled) { this.enabled = enabled; }
    public String getPersonaCode() { return personaCode; }
    public void setPersonaCode(String personaCode) { this.personaCode = personaCode; }
    public Integer getContextLimit() { return contextLimit; }
    public void setContextLimit(Integer contextLimit) { this.contextLimit = contextLimit; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
