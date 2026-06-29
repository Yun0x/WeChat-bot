package com.yuno.aichat.persona;

public class ResolvedPersona {
    private String content;
    private String source;
    private String personaCode;
    private String modelKey;
    private Integer contextLimit;

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public String getPersonaCode() { return personaCode; }
    public void setPersonaCode(String personaCode) { this.personaCode = personaCode; }
    public String getModelKey() { return modelKey; }
    public void setModelKey(String modelKey) { this.modelKey = modelKey; }
    public Integer getContextLimit() { return contextLimit; }
    public void setContextLimit(Integer contextLimit) { this.contextLimit = contextLimit; }
}
