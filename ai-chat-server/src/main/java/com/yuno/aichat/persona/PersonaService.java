package com.yuno.aichat.persona;

import com.yuno.aichat.common.StringUtil;
import com.yuno.aichat.domain.PersonaRecord;
import com.yuno.aichat.repository.BotConfigRepository;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class PersonaService {
    private final BotConfigRepository repository;

    public PersonaService(BotConfigRepository repository) {
        this.repository = repository;
    }

    public PersonaRecord saveFromAdmin(Map<String, Object> body) {
        PersonaRecord persona = fromAdmin(body);
        repository.savePersona(persona);
        return persona;
    }

    public PersonaRecord ensureScopedPersona(Integer type, String scope, Long targetId, String targetName, String defaultContent) {
        PersonaRecord existing = repository.findPersonaByScopeTarget(scope, targetId);
        if (existing != null) {
            return existing;
        }
        PersonaRecord persona = new PersonaRecord();
        persona.setPersonaType(type);
        persona.setPersonaScope(scope);
        persona.setTargetId(targetId);
        persona.setTargetName(targetName);
        persona.setPersonaName(defaultName(scope, targetName));
        persona.setContent(StringUtil.firstNotBlank(defaultContent, "你是一个自然参与微信聊天的助手，回复简洁、有分寸。"));
        persona.setEnabled(1);
        persona.setPriority(defaultPriority(scope));
        persona.setPersonaCode(generateCode(scope, targetName, targetId));
        repository.savePersona(persona);
        return repository.findPersonaByScopeTarget(scope, targetId);
    }

    public PersonaRecord fromAdmin(Map<String, Object> body) {
        PersonaRecord persona = new PersonaRecord();
        persona.setId(longValue(body.get("id")));
        Integer type = intValue(first(body, "type", "personaType"), null);
        String scope = normalizeScope(text(first(body, "scope", "personaScope", "scopeType")));
        if (type == null) {
            type = scope.startsWith("PRIVATE") ? 2 : 1;
        }
        Long targetId = longValue(first(body, "targetId", "target_id"));
        String targetName = text(first(body, "targetName", "target_name"));
        String content = text(first(body, "content"));
        persona.setPersonaType(type);
        persona.setPersonaScope(scope);
        persona.setTargetId(targetId);
        persona.setTargetName(targetName);
        persona.setPersonaName(StringUtil.firstNotBlank(text(first(body, "personaName", "persona_name")), defaultName(scope, targetName)));
        persona.setContent(StringUtil.firstNotBlank(content, "请补充人设内容。"));
        persona.setEnabled(boolInt(first(body, "enabled"), 1));
        persona.setPriority(intValue(first(body, "priority"), defaultPriority(scope)));
        String code = text(first(body, "personaCode", "persona_code"));
        persona.setPersonaCode(StringUtil.firstNotBlank(code, generateCode(scope, targetName, targetId)));
        return persona;
    }

    public String normalizeScope(String scope) {
        String value = StringUtil.trimToEmpty(scope);
        if ("room_default".equalsIgnoreCase(value) || "default_room".equalsIgnoreCase(value)) return "ROOM_DEFAULT";
        if ("room_specific".equalsIgnoreCase(value) || "room".equalsIgnoreCase(value)) return "ROOM_SPECIFIC";
        if ("room_member".equalsIgnoreCase(value)) return "ROOM_MEMBER";
        if ("private_default".equalsIgnoreCase(value) || "default_private".equalsIgnoreCase(value)) return "PRIVATE_DEFAULT";
        if ("private_contact".equalsIgnoreCase(value)) return "PRIVATE_CONTACT";
        value = value.toUpperCase();
        if ("ROOM_DEFAULT".equals(value) || "ROOM_SPECIFIC".equals(value) || "ROOM_MEMBER".equals(value)
                || "PRIVATE_DEFAULT".equals(value) || "PRIVATE_CONTACT".equals(value)) {
            return value;
        }
        return "ROOM_DEFAULT";
    }

    public String generateCode(String scope, String targetName, Long targetId) {
        String normalizedScope = normalizeScope(scope).toLowerCase();
        if ("room_default".equals(normalizedScope)) return "persona_room_default";
        if ("private_default".equals(normalizedScope)) return "persona_private_default";
        String seed = StringUtil.firstNotBlank(targetName, targetId == null ? "" : String.valueOf(targetId), normalizedScope);
        String clean = seed.replaceAll("[^A-Za-z0-9\\u4e00-\\u9fa5]", "_");
        if (clean.length() > 24) {
            clean = clean.substring(0, 24);
        }
        String hash = Integer.toHexString((normalizedScope + ":" + seed + ":" + targetId).hashCode()).replace("-", "");
        if (hash.length() > 8) {
            hash = hash.substring(hash.length() - 8);
        }
        if ("room_specific".equals(normalizedScope)) return "persona_room_" + clean + "_" + hash;
        if ("room_member".equals(normalizedScope)) return "persona_member_" + clean + "_" + hash;
        if ("private_contact".equals(normalizedScope)) return "persona_contact_" + clean + "_" + hash;
        return "persona_" + normalizedScope + "_" + hash;
    }

    private String defaultName(String scope, String targetName) {
        String target = StringUtil.isBlank(targetName) ? "" : " - " + targetName;
        if ("ROOM_DEFAULT".equals(scope)) return "默认群聊人设";
        if ("ROOM_SPECIFIC".equals(scope)) return "指定群聊人设" + target;
        if ("ROOM_MEMBER".equals(scope)) return "群成员人设" + target;
        if ("PRIVATE_DEFAULT".equals(scope)) return "默认私聊人设";
        if ("PRIVATE_CONTACT".equals(scope)) return "联系人私聊人设" + target;
        return "微信机器人人设" + target;
    }

    private Integer defaultPriority(String scope) {
        if ("ROOM_MEMBER".equals(scope) || "PRIVATE_CONTACT".equals(scope)) return 10;
        if ("ROOM_SPECIFIC".equals(scope)) return 50;
        return 100;
    }

    private Object first(Map<String, Object> body, String... keys) {
        if (body == null || keys == null) {
            return null;
        }
        for (String key : keys) {
            if (body.containsKey(key)) {
                return body.get(key);
            }
        }
        return null;
    }

    private String text(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }

    private Long longValue(Object value) {
        if (value == null || StringUtil.isBlank(String.valueOf(value))) {
            return null;
        }
        try {
            return Long.valueOf(String.valueOf(value));
        } catch (Exception e) {
            return null;
        }
    }

    private Integer intValue(Object value, Integer defaultValue) {
        if (value == null || StringUtil.isBlank(String.valueOf(value))) {
            return defaultValue;
        }
        try {
            return Integer.valueOf(String.valueOf(value));
        } catch (Exception e) {
            return defaultValue;
        }
    }

    private Integer boolInt(Object value, Integer defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Boolean) {
            return ((Boolean) value) ? 1 : 0;
        }
        String text = String.valueOf(value);
        if ("true".equalsIgnoreCase(text) || "1".equals(text) || "yes".equalsIgnoreCase(text)) {
            return 1;
        }
        if ("false".equalsIgnoreCase(text) || "0".equals(text) || "no".equalsIgnoreCase(text)) {
            return 0;
        }
        return defaultValue;
    }
}
