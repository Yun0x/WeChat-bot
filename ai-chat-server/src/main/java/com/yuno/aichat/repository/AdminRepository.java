package com.yuno.aichat.repository;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class AdminRepository {
    private final JdbcTemplate jdbcTemplate;

    public AdminRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Map<String, Object> findUser(String username) {
        try {
            return jdbcTemplate.queryForMap("SELECT * FROM bot_admin_user WHERE username = ? AND enabled = 1", username);
        } catch (EmptyResultDataAccessException e) {
            return new HashMap<String, Object>();
        }
    }

    public void upsertUser(String username, String passwordHash, String displayName) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM bot_admin_user WHERE username = ?", Integer.class, username);
        if (count != null && count > 0) {
            jdbcTemplate.update(
                    "UPDATE bot_admin_user SET password_hash = ?, display_name = ?, enabled = 1 WHERE username = ?",
                    passwordHash, displayName, username);
        } else {
            try {
                jdbcTemplate.update(
                        "INSERT INTO bot_admin_user (username, password_hash, display_name, enabled) VALUES (?, ?, ?, 1)",
                        username, passwordHash, displayName);
            } catch (DuplicateKeyException e) {
                jdbcTemplate.update(
                        "UPDATE bot_admin_user SET password_hash = ?, display_name = ?, enabled = 1 WHERE username = ?",
                        passwordHash, displayName, username);
            }
        }
    }

    public List<Map<String, Object>> listAdminIdentity() {
        return jdbcTemplate.queryForList("SELECT * FROM bot_admin_identity ORDER BY enabled DESC, admin_level DESC, id ASC");
    }

    public void saveAdminIdentity(Map<String, Object> body) {
        String stableKey = text(body, "stableKey", text(body, "displayName", ""));
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM bot_admin_identity WHERE stable_key = ?", Integer.class, stableKey);
        if (count != null && count > 0) {
            jdbcTemplate.update(
                    "UPDATE bot_admin_identity SET scope_type = ?, room_name = ?, display_name = ?, alias_name = ?, "
                            + "last_seen_wx_id = ?, admin_level = ?, enabled = ?, remark = ? WHERE stable_key = ?",
                    text(body, "scopeType", "global"), text(body, "roomName", null),
                    text(body, "displayName", ""), text(body, "aliasName", ""),
                    text(body, "lastSeenWxId", ""), number(body, "adminLevel", 1),
                    number(body, "enabled", 1), text(body, "remark", ""), stableKey);
        } else {
            try {
                jdbcTemplate.update(
                        "INSERT INTO bot_admin_identity (scope_type, room_name, display_name, alias_name, stable_key, last_seen_wx_id, admin_level, enabled, remark) "
                                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                        text(body, "scopeType", "global"), text(body, "roomName", null),
                        text(body, "displayName", ""), text(body, "aliasName", ""),
                        stableKey, text(body, "lastSeenWxId", ""),
                        number(body, "adminLevel", 1), number(body, "enabled", 1),
                        text(body, "remark", ""));
            } catch (DuplicateKeyException e) {
                jdbcTemplate.update(
                        "UPDATE bot_admin_identity SET scope_type = ?, room_name = ?, display_name = ?, alias_name = ?, "
                                + "last_seen_wx_id = ?, admin_level = ?, enabled = ?, remark = ? WHERE stable_key = ?",
                        text(body, "scopeType", "global"), text(body, "roomName", null),
                        text(body, "displayName", ""), text(body, "aliasName", ""),
                        text(body, "lastSeenWxId", ""), number(body, "adminLevel", 1),
                        number(body, "enabled", 1), text(body, "remark", ""), stableKey);
            }
        }
    }

    private String text(Map<String, Object> body, String key, String defaultValue) {
        Object value = body.get(key);
        return value == null ? defaultValue : String.valueOf(value);
    }

    private Integer number(Map<String, Object> body, String key, Integer defaultValue) {
        Object value = body.get(key);
        if (value == null) {
            return defaultValue;
        }
        try {
            return Integer.valueOf(String.valueOf(value));
        } catch (Exception e) {
            return defaultValue;
        }
    }
}
