package com.yuno.aichat.domain;

import java.math.BigDecimal;

public class RoomConfig {
    private Long id;
    private String roomName;
    private String stableKey;
    private String roomKey;
    private String aliasNames;
    private String lastSeenRoomId;
    private Integer enabled;
    private Integer aiEnabled;
    private String replyMode;
    private String replyPolicy;
    private Integer noMentionReplyEnabled;
    private Integer allowNoMention;
    private String personaCode;
    private Integer contextLimit;
    private Integer memberContextLimit;
    private Integer summaryEnabled;
    private Integer stickerEnabled;
    private Integer cooldownSeconds;
    private Integer userCooldownSeconds;
    private Integer memberCooldownSeconds;
    private Integer maxReplyPerHour;
    private BigDecimal replyProbability;
    private String remark;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getRoomName() { return roomName; }
    public void setRoomName(String roomName) { this.roomName = roomName; }
    public String getStableKey() { return stableKey == null ? roomKey : stableKey; }
    public void setStableKey(String stableKey) { this.stableKey = stableKey; this.roomKey = stableKey; }
    public String getRoomKey() { return roomKey == null ? stableKey : roomKey; }
    public void setRoomKey(String roomKey) { this.roomKey = roomKey; this.stableKey = roomKey; }
    public String getAliasNames() { return aliasNames; }
    public void setAliasNames(String aliasNames) { this.aliasNames = aliasNames; }
    public String getLastSeenRoomId() { return lastSeenRoomId; }
    public void setLastSeenRoomId(String lastSeenRoomId) { this.lastSeenRoomId = lastSeenRoomId; }
    public Integer getEnabled() { return enabled; }
    public void setEnabled(Integer enabled) { this.enabled = enabled; }
    public Integer getAiEnabled() { return aiEnabled; }
    public void setAiEnabled(Integer aiEnabled) { this.aiEnabled = aiEnabled; }
    public String getReplyMode() { return replyMode == null ? replyPolicy : replyMode; }
    public void setReplyMode(String replyMode) { this.replyMode = replyMode; this.replyPolicy = replyMode; }
    public String getReplyPolicy() { return replyPolicy == null ? replyMode : replyPolicy; }
    public void setReplyPolicy(String replyPolicy) { this.replyPolicy = replyPolicy; this.replyMode = replyPolicy; }
    public Integer getNoMentionReplyEnabled() { return noMentionReplyEnabled == null ? allowNoMention : noMentionReplyEnabled; }
    public void setNoMentionReplyEnabled(Integer noMentionReplyEnabled) { this.noMentionReplyEnabled = noMentionReplyEnabled; this.allowNoMention = noMentionReplyEnabled; }
    public Integer getAllowNoMention() { return allowNoMention == null ? noMentionReplyEnabled : allowNoMention; }
    public void setAllowNoMention(Integer allowNoMention) { this.allowNoMention = allowNoMention; this.noMentionReplyEnabled = allowNoMention; }
    public String getPersonaCode() { return personaCode; }
    public void setPersonaCode(String personaCode) { this.personaCode = personaCode; }
    public Integer getContextLimit() { return contextLimit; }
    public void setContextLimit(Integer contextLimit) { this.contextLimit = contextLimit; }
    public Integer getMemberContextLimit() { return memberContextLimit; }
    public void setMemberContextLimit(Integer memberContextLimit) { this.memberContextLimit = memberContextLimit; }
    public Integer getSummaryEnabled() { return summaryEnabled; }
    public void setSummaryEnabled(Integer summaryEnabled) { this.summaryEnabled = summaryEnabled; }
    public Integer getStickerEnabled() { return stickerEnabled; }
    public void setStickerEnabled(Integer stickerEnabled) { this.stickerEnabled = stickerEnabled; }
    public Integer getCooldownSeconds() { return cooldownSeconds; }
    public void setCooldownSeconds(Integer cooldownSeconds) { this.cooldownSeconds = cooldownSeconds; }
    public Integer getUserCooldownSeconds() { return userCooldownSeconds == null ? memberCooldownSeconds : userCooldownSeconds; }
    public void setUserCooldownSeconds(Integer userCooldownSeconds) { this.userCooldownSeconds = userCooldownSeconds; this.memberCooldownSeconds = userCooldownSeconds; }
    public Integer getMemberCooldownSeconds() { return memberCooldownSeconds == null ? userCooldownSeconds : memberCooldownSeconds; }
    public void setMemberCooldownSeconds(Integer memberCooldownSeconds) { this.memberCooldownSeconds = memberCooldownSeconds; this.userCooldownSeconds = memberCooldownSeconds; }
    public Integer getMaxReplyPerHour() { return maxReplyPerHour; }
    public void setMaxReplyPerHour(Integer maxReplyPerHour) { this.maxReplyPerHour = maxReplyPerHour; }
    public BigDecimal getReplyProbability() { return replyProbability; }
    public void setReplyProbability(BigDecimal replyProbability) { this.replyProbability = replyProbability; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
