package com.yuno.aichat.repository;

import com.yuno.aichat.conversation.ConversationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class CommandLogRepository {
    private final JdbcTemplate jdbcTemplate;

    public CommandLogRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void insert(ConversationContext context, String commandText, String commandName, boolean matched, boolean executed, boolean adminRequired, Boolean adminPassed, String resultMessage) {
        jdbcTemplate.update("INSERT INTO bot_command_log (trace_id, chat_type, room_name, contact_name, sender_identity_id, sender_name, command_text, command_name, matched, executed, result_message) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                context.getTraceId(), context.getChatType(), context.getRoomName(), context.getContactName(), context.getSenderIdentityId(), context.getSenderName(),
                commandText, commandName, matched ? 1 : 0, executed ? 1 : 0, resultMessage);
    }
}
