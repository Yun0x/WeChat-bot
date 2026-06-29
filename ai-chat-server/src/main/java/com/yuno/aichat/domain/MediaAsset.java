package com.yuno.aichat.domain;

public class MediaAsset {
    private Long id;
    private String assetKey;
    private String assetType;
    private String label;
    private String filePath;
    private String triggerWords;
    private Integer enabled;
    private Integer weight;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getAssetKey() { return assetKey; }
    public void setAssetKey(String assetKey) { this.assetKey = assetKey; }
    public String getAssetType() { return assetType; }
    public void setAssetType(String assetType) { this.assetType = assetType; }
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }
    public String getTriggerWords() { return triggerWords; }
    public void setTriggerWords(String triggerWords) { this.triggerWords = triggerWords; }
    public Integer getEnabled() { return enabled; }
    public void setEnabled(Integer enabled) { this.enabled = enabled; }
    public Integer getWeight() { return weight; }
    public void setWeight(Integer weight) { this.weight = weight; }
}
