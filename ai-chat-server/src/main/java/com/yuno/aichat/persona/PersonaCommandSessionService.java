package com.yuno.aichat.persona;

import com.yuno.aichat.command.CommandResult;
import com.yuno.aichat.common.StringUtil;
import com.yuno.aichat.configcenter.BotConfigCenter;
import com.yuno.aichat.conversation.ConversationContext;
import com.yuno.aichat.domain.PersonaRecord;
import com.yuno.aichat.repository.BotConfigRepository;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class PersonaCommandSessionService {
    private final JdbcTemplate jdbcTemplate;
    private final BotConfigRepository configRepository;
    private final BotConfigCenter configCenter;
    private final PersonaService personaService;

    public PersonaCommandSessionService(JdbcTemplate jdbcTemplate,
                                        BotConfigRepository configRepository,
                                        BotConfigCenter configCenter,
                                        PersonaService personaService) {
        this.jdbcTemplate = jdbcTemplate;
        this.configRepository = configRepository;
        this.configCenter = configCenter;
        this.personaService = personaService;
    }

    public CommandResult startEdit(ConversationContext context) {
        PersonaRecord persona = targetPersona(context);
        if (persona == null) {
            return CommandResult.handled("persona_edit", "当前上下文无法定位人设，请稍后再试。");
        }
        String sessionKey = sessionKey(context);

        List<Map<String, Object>> existing = jdbcTemplate.queryForList(
                "SELECT id FROM bot_persona_edit_session WHERE session_key = ?", sessionKey);
        if (existing.isEmpty()) {
            try {
                jdbcTemplate.update(
                        "INSERT INTO bot_persona_edit_session (session_key, chat_type, room_name, contact_name, operator_identity_id, target_persona_id, target_desc, old_content, status, expire_time) "
                                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'WAITING_NEXT_MESSAGE', DATE_ADD(NOW(), INTERVAL 5 MINUTE))",
                        sessionKey, context.getChatType(), context.getRoomName(), context.getContactName(),
                        context.getSenderIdentityId(), persona.getId(), persona.getPersonaName(), persona.getContent());
            } catch (DuplicateKeyException e) {
                jdbcTemplate.update(
                        "UPDATE bot_persona_edit_session SET target_persona_id = ?, target_desc = ?, old_content = ?, status = 'WAITING_NEXT_MESSAGE', expire_time = DATE_ADD(NOW(), INTERVAL 5 MINUTE) WHERE session_key = ?",
                        persona.getId(), persona.getPersonaName(), persona.getContent(), sessionKey);
            }
        } else {
            jdbcTemplate.update(
                    "UPDATE bot_persona_edit_session SET target_persona_id = ?, target_desc = ?, old_content = ?, status = 'WAITING_NEXT_MESSAGE', expire_time = DATE_ADD(NOW(), INTERVAL 5 MINUTE) WHERE session_key = ?",
                    persona.getId(), persona.getPersonaName(), persona.getContent(), sessionKey);
        }

        String reply = "当前人设如下：\n\n"
                + StringUtil.trimToEmpty(persona.getContent())
                + "\n\n请直接发送下一条消息作为新的人设内容。\n发送 /取消 可取消本次修改。";
        return CommandResult.handled("persona_edit", reply);
    }

    public CommandResult consumeNextMessage(ConversationContext context) {
        String content = StringUtil.trimToEmpty(context.getContent());
        if (content.startsWith("/")) {
            return null;
        }
        Map<String, Object> session = activeSession(context);
        if (session == null) {
            return null;
        }
        Long personaId = longValue(session.get("target_persona_id"));
        if (personaId == null) {
            return CommandResult.handled("persona_apply", "人设编辑会话缺少目标，已取消。");
        }
        jdbcTemplate.update("UPDATE bot_persona SET content = ?, update_time = NOW() WHERE id = ?", content, personaId);
        jdbcTemplate.update("UPDATE bot_persona_edit_session SET status = 'APPLIED', update_time = NOW() WHERE id = ?", session.get("id"));
        configRepository.touchVersion("persona_command", "wechat persona updated " + personaId);
        configCenter.reload("persona_command");
        return CommandResult.handled("persona_apply", "已更新当前人设，下一条消息开始生效。");
    }

    public CommandResult cancel(ConversationContext context) {
        Map<String, Object> session = activeSession(context);
        if (session == null) {
            return CommandResult.handled("persona_cancel", "当前没有正在编辑的人设。");
        }
        jdbcTemplate.update("UPDATE bot_persona_edit_session SET status = 'CANCELLED', update_time = NOW() WHERE id = ?", session.get("id"));
        return CommandResult.handled("persona_cancel", "已取消本次人设修改。");
    }

    private PersonaRecord targetPersona(ConversationContext context) {
        if ("private".equals(context.getChatType())) {
            Long contactId = context.getContactConfig() == null ? null : context.getContactConfig().getId();
            String targetName = context.getContactName();
            return personaService.ensureScopedPersona(2, "PRIVATE_CONTACT", contactId, targetName, defaultPrivateContent());
        }
        Long identityId = context.getSenderIdentityId();
        String targetName = context.getRoomName() + " / " + context.getSenderName();
        return personaService.ensureScopedPersona(1, "ROOM_MEMBER", identityId, targetName, defaultRoomContent());
    }

    private Map<String, Object> activeSession(ConversationContext context) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT * FROM bot_persona_edit_session WHERE session_key = ? AND status = 'WAITING_NEXT_MESSAGE' AND expire_time > NOW() ORDER BY id DESC LIMIT 1",
                sessionKey(context));
        return rows.isEmpty() ? null : rows.get(0);
    }

    private String sessionKey(ConversationContext context) {
        return context.getChatType() + ":"
                + StringUtil.firstNotBlank(context.getRoomName(), context.getContactName(), "unknown")
                + ":"
                + StringUtil.firstNotBlank(context.getSenderIdentityId() == null ? "" : String.valueOf(context.getSenderIdentityId()), context.getSenderStableKey());
    }

    private String defaultRoomContent() {
        PersonaRecord defaultPersona = configRepository.findPersonaByScopeTarget("ROOM_DEFAULT", null);
        return defaultPersona == null ? "你是一个自然参与群聊的助手，回复要像微信聊天，简洁、有分寸。" : defaultPersona.getContent();
    }

    private String defaultPrivateContent() {
        PersonaRecord defaultPersona = configRepository.findPersonaByScopeTarget("PRIVATE_DEFAULT", null);
        return defaultPersona == null ? "你是一个自然参与私聊的助手，回复真诚、简洁、有分寸。" : defaultPersona.getContent();
    }

    private Long longValue(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return Long.valueOf(String.valueOf(value));
        } catch (Exception e) {
            return null;
        }
    }
}
