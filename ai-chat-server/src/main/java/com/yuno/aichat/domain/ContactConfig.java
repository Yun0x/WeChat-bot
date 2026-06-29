package com.yuno.aichat.domain;

public class ContactConfig {
    private Long id;
    private String displayName;
    private String contactName;
    private String aliasName;
    private String stableKey;
    private String contactKey;
    private String lastSeenWxId;
    private Integer enabled;
    private Integer aiEnabled;
    private String personaCode;
    private Integer contextLimit;
    private Integer summaryEnabled;
    private Integer stickerEnabled;
    private String remark;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getDisplayName() { return displayName == null ? contactName : displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; this.contactName = displayName; }
    public String getContactName() { return contactName == null ? displayName : contactName; }
    public void setContactName(String contactName) { this.contactName = contactName; this.displayName = contactName; }
    public String getAliasName() { return aliasName; }
    public void setAliasName(String aliasName) { this.aliasName = aliasName; }
    public String getStableKey() { return stableKey == null ? contactKey : stableKey; }
    public void setStableKey(String stableKey) { this.stableKey = stableKey; this.contactKey = stableKey; }
    public String getContactKey() { return contactKey == null ? stableKey : contactKey; }
    public void setContactKey(String contactKey) { this.contactKey = contactKey; this.stableKey = contactKey; }
    public String getLastSeenWxId() { return lastSeenWxId; }
    public void setLastSeenWxId(String lastSeenWxId) { this.lastSeenWxId = lastSeenWxId; }
    public Integer getEnabled() { return enabled; }
    public void setEnabled(Integer enabled) { this.enabled = enabled; }
    public Integer getAiEnabled() { return aiEnabled; }
    public void setAiEnabled(Integer aiEnabled) { this.aiEnabled = aiEnabled; }
    public String getPersonaCode() { return personaCode; }
    public void setPersonaCode(String personaCode) { this.personaCode = personaCode; }
    public Integer getContextLimit() { return contextLimit; }
    public void setContextLimit(Integer contextLimit) { this.contextLimit = contextLimit; }
    public Integer getSummaryEnabled() { return summaryEnabled; }
    public void setSummaryEnabled(Integer summaryEnabled) { this.summaryEnabled = summaryEnabled; }
    public Integer getStickerEnabled() { return stickerEnabled; }
    public void setStickerEnabled(Integer stickerEnabled) { this.stickerEnabled = stickerEnabled; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
