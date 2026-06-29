package com.yuno.aichat.common;

import java.util.UUID;

public final class StringUtil {
    private StringUtil() {
    }

    public static boolean isBlank(String value) {
        return value == null || value.trim().length() == 0;
    }

    public static boolean isNotBlank(String value) {
        return !isBlank(value);
    }

    public static String trimToEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    public static String firstNotBlank(String... values) {
        if (values == null) {
            return "";
        }
        for (String value : values) {
            if (isNotBlank(value)) {
                return value.trim();
            }
        }
        return "";
    }

    public static int length(String value) {
        return value == null ? 0 : value.length();
    }

    public static String limit(String value, int max) {
        if (value == null) {
            return "";
        }
        if (max <= 0 || value.length() <= max) {
            return value;
        }
        return value.substring(0, max);
    }

    public static String traceId() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    public static String lower(String value) {
        return value == null ? "" : value.toLowerCase();
    }
}
