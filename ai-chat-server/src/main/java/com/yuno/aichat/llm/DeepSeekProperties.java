package com.yuno.aichat.llm;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.HashMap;
import java.util.Map;

@ConfigurationProperties(prefix = "deepseek")
public class DeepSeekProperties {
    private String apiKey;
    private String baseUrl;
    private String chatPath;
    private String defaultModel;
    private Integer timeoutMs;
    private Integer longTimeoutMs;
    private Map<String, ModelConfig> models = new HashMap<String, ModelConfig>();

    public ModelConfig findModel(String modelKey) {
        if (modelKey != null && models != null && models.containsKey(modelKey)) {
            return models.get(modelKey);
        }
        if (defaultModel != null && models != null && models.containsKey(defaultModel)) {
            return models.get(defaultModel);
        }
        ModelConfig fallback = new ModelConfig();
        fallback.setModel(defaultModel == null || defaultModel.trim().length() == 0 ? "deepseek-v4-flash" : defaultModel);
        fallback.setLabel("DeepSeek");
        fallback.setMaxTokens(800);
        fallback.setTemperature(0.75D);
        return fallback;
    }

    public String getApiKey() { return apiKey; }
    public void setApiKey(String apiKey) { this.apiKey = apiKey; }
    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
    public String getChatPath() { return chatPath; }
    public void setChatPath(String chatPath) { this.chatPath = chatPath; }
    public String getDefaultModel() { return defaultModel; }
    public void setDefaultModel(String defaultModel) { this.defaultModel = defaultModel; }
    public Integer getTimeoutMs() { return timeoutMs; }
    public void setTimeoutMs(Integer timeoutMs) { this.timeoutMs = timeoutMs; }
    public Integer getLongTimeoutMs() { return longTimeoutMs; }
    public void setLongTimeoutMs(Integer longTimeoutMs) { this.longTimeoutMs = longTimeoutMs; }
    public Map<String, ModelConfig> getModels() { return models; }
    public void setModels(Map<String, ModelConfig> models) { this.models = models; }

    public static class ModelConfig {
        private String model;
        private String label;
        private Integer maxTokens;
        private Double temperature;

        public String getModel() { return model; }
        public void setModel(String model) { this.model = model; }
        public String getLabel() { return label; }
        public void setLabel(String label) { this.label = label; }
        public Integer getMaxTokens() { return maxTokens; }
        public void setMaxTokens(Integer maxTokens) { this.maxTokens = maxTokens; }
        public Double getTemperature() { return temperature; }
        public void setTemperature(Double temperature) { this.temperature = temperature; }
    }
}
