package com.yuno.aichat.domain;

import java.util.HashMap;
import java.util.Map;

public class GlobalBotConfig {
    private Map<String, String> values = new HashMap<String, String>();

    public String get(String key) {
        return values.get(key);
    }

    public String getOrDefault(String key, String defaultValue) {
        String value = values.get(key);
        return value == null || value.trim().length() == 0 ? defaultValue : value;
    }

    public Integer getInt(String key, Integer defaultValue) {
        String value = values.get(key);
        if (value == null) {
            return defaultValue;
        }
        try {
            return Integer.valueOf(value.trim());
        } catch (Exception e) {
            return defaultValue;
        }
    }

    public Map<String, String> getValues() {
        return values;
    }

    public void setValues(Map<String, String> values) {
        this.values = values;
    }
}
