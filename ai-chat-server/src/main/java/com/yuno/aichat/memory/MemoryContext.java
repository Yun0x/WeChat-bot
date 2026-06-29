package com.yuno.aichat.memory;

public class MemoryContext {
    private String groupContext;
    private String personalContext;
    private Integer groupCount;
    private Integer personalCount;

    public String getGroupContext() { return groupContext; }
    public void setGroupContext(String groupContext) { this.groupContext = groupContext; }
    public String getPersonalContext() { return personalContext; }
    public void setPersonalContext(String personalContext) { this.personalContext = personalContext; }
    public Integer getGroupCount() { return groupCount; }
    public void setGroupCount(Integer groupCount) { this.groupCount = groupCount; }
    public Integer getPersonalCount() { return personalCount; }
    public void setPersonalCount(Integer personalCount) { this.personalCount = personalCount; }
}
