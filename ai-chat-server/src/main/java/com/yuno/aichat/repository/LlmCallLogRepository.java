package com.yuno.aichat.repository;

import com.yuno.aichat.common.StringUtil;
import com.yuno.aichat.conversation.ConversationContext;
import com.yuno.aichat.llm.LlmResult;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class LlmCallLogRepository {
    private final JdbcTemplate jdbcTemplate;

    public LlmCallLogRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void insert(Long chatMessageId, ConversationContext context, LlmResult result) {
        if (result == null || context == null) {
            return;
        }
        jdbcTemplate.update("INSERT INTO bot_llm_call_log (chat_message_id, trace_id, chat_type, room_name, contact_name, sender_name, provider_key, model_key, model_name, request_chars, response_chars, status, error_message) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                chatMessageId, context.getTraceId(), context.getChatType(), context.getRoomName(), context.getContactName(), context.getSenderName(),
                result.getProviderKey(), result.getModelKey(), result.getModelName(), value(result.getRequestChars()), value(result.getResponseChars()),
                result.getStatus(), StringUtil.limit(result.getErrorMessage(), 500));
    }

    private Integer value(Integer value) {
        return value == null ? 0 : value;
    }
}
