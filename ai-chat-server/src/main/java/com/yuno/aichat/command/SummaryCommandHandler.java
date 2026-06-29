package com.yuno.aichat.command;

import com.yuno.aichat.common.StringUtil;
import com.yuno.aichat.llm.DeepSeekClient;
import com.yuno.aichat.llm.LlmMessage;
import com.yuno.aichat.llm.LlmResult;
import com.yuno.aichat.memory.SummaryContextResolver;
import com.yuno.aichat.memory.SummaryContextResolver.SummaryContext;
import com.yuno.aichat.realtime.RealtimeEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.Collections;

@Component
public class SummaryCommandHandler implements CommandHandler {
    private final SummaryContextResolver summaryContextResolver;
    private final DeepSeekClient deepSeekClient;
    private final JdbcTemplate jdbcTemplate;
    private final RealtimeEventPublisher realtimeEventPublisher;

    public SummaryCommandHandler(SummaryContextResolver summaryContextResolver,
                                 DeepSeekClient deepSeekClient,
                                 JdbcTemplate jdbcTemplate,
                                 RealtimeEventPublisher realtimeEventPublisher) {
        this.summaryContextResolver = summaryContextResolver;
        this.deepSeekClient = deepSeekClient;
        this.jdbcTemplate = jdbcTemplate;
        this.realtimeEventPublisher = realtimeEventPublisher;
    }

    public boolean supports(String commandText) {
        return commandText != null
                && commandText.startsWith("/总结")
                && !commandText.startsWith("/总结内容");
    }

    public CommandResult handle(CommandContext context) {
        SummaryContext summaryContext = summaryContextResolver.resolve(context.getConversationContext(), context.getCommandText());
        if (summaryContext.getMessageCount() == 0 || StringUtil.isBlank(summaryContext.getPrompt())) {
            return result("当前会话还没有可总结的聊天记录。");
        }
        LlmResult llmResult = deepSeekClient.chat(null, Collections.singletonList(new LlmMessage("user", summaryContext.getPrompt())));
        String reply = StringUtil.firstNotBlank(llmResult.getReply(), "总结失败，请稍后再试。");
        insertSummaryLog(context, summaryContext, reply);
        realtimeEventPublisher.publishSummary(context.getConversationContext(), summaryContext.getMessageCount(), reply);
        return result(reply);
    }

    public String commandName() {
        return "summary";
    }

    private CommandResult result(String reply) {
        CommandResult result = CommandResult.handled(commandName(), reply);
        result.setReplyReason("summary");
        return result;
    }

    private void insertSummaryLog(CommandContext commandContext, SummaryContext summaryContext, String summary) {
        try {
            jdbcTemplate.update("INSERT INTO bot_summary_log (trace_id, chat_type, room_name, contact_name, requester_identity_id, requester_name, range_type, message_count, start_message_id, end_message_id, summary) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    commandContext.getConversationContext().getTraceId(),
                    commandContext.getConversationContext().getChatType(),
                    commandContext.getConversationContext().getRoomName(),
                    commandContext.getConversationContext().getContactName(),
                    commandContext.getConversationContext().getSenderIdentityId(),
                    commandContext.getConversationContext().getSenderName(),
                    summaryContext.getRangeType(),
                    summaryContext.getMessageCount(),
                    summaryContext.getStartMessageId(),
                    summaryContext.getEndMessageId(),
                    summary);
        } catch (Exception e) {
            System.err.println("总结日志写入失败：" + e.getMessage());
        }
    }
}
