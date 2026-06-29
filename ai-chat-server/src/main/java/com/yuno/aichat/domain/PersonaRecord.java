package com.yuno.aichat.domain;

public class PersonaRecord {
    private Long id;
    private String personaCode;
    private String personaName;
    private Integer personaType;
    private String personaScope;
    private Long targetId;
    private String targetName;
    private String scopeType;
    private String targetKey;
    private String content;
    private Integer enabled;
    private Integer priority;
    private String remark;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getPersonaCode() {
        return personaCode;
    }

    public void setPersonaCode(String personaCode) {
        this.personaCode = personaCode;
    }

    public String getPersonaName() {
        return personaName;
    }

    public void setPersonaName(String personaName) {
        this.personaName = personaName;
    }

    public Integer getPersonaType() {
        return personaType;
    }

    public void setPersonaType(Integer personaType) {
        this.personaType = personaType;
    }

    public String getPersonaScope() {
        return personaScope;
    }

    public void setPersonaScope(String personaScope) {
        this.personaScope = personaScope;
        this.scopeType = personaScope;
    }

    public Long getTargetId() {
        return targetId;
    }

    public void setTargetId(Long targetId) {
        this.targetId = targetId;
        this.targetKey = targetId == null ? null : String.valueOf(targetId);
    }

    public String getTargetName() {
        return targetName;
    }

    public void setTargetName(String targetName) {
        this.targetName = targetName;
    }

    public String getScopeType() {
        return scopeType == null ? personaScope : scopeType;
    }

    public void setScopeType(String scopeType) {
        this.scopeType = scopeType;
        this.personaScope = scopeType;
    }

    public String getTargetKey() {
        return targetKey == null && targetId != null ? String.valueOf(targetId) : targetKey;
    }

    public void setTargetKey(String targetKey) {
        this.targetKey = targetKey;
        if (targetKey != null) {
            try {
                this.targetId = Long.valueOf(targetKey);
            } catch (Exception ignored) {
                // Old configs used string target keys. Keep them for compatibility.
            }
        }
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Integer getEnabled() {
        return enabled;
    }

    public void setEnabled(Integer enabled) {
        this.enabled = enabled;
    }

    public Integer getPriority() {
        return priority;
    }

    public void setPriority(Integer priority) {
        this.priority = priority;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }
}
