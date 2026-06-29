package com.yuno.aichat.command;

import com.yuno.aichat.common.StringUtil;
import com.yuno.aichat.conversation.ConversationContext;
import com.yuno.aichat.domain.ChatMessageRecord;
import com.yuno.aichat.file.GeneratedFileResult;
import com.yuno.aichat.file.GeneratedFileService;
import com.yuno.aichat.llm.DeepSeekClient;
import com.yuno.aichat.llm.LlmMessage;
import com.yuno.aichat.llm.LlmResult;
import com.yuno.aichat.realtime.RealtimeEventPublisher;
import com.yuno.aichat.repository.ChatMessageRepository;
import com.yuno.aichat.repository.LlmCallLogRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;

@Component
public class ContentSummaryCommandHandler implements CommandHandler {
    private static final String COMMAND = "/总结内容";
    private static final int CHUNK_MAX_CHARS = 28000;
    private static final int CHUNK_SUMMARY_MAX_TOKENS = 4096;
    private static final int FINAL_SUMMARY_MAX_TOKENS = 8192;
    private static final int TEXT_REPLY_MAX_CHARS = 7000;

    private final ChatMessageRepository chatMessageRepository;
    private final DeepSeekClient deepSeekClient;
    private final GeneratedFileService generatedFileService;
    private final LlmCallLogRepository llmCallLogRepository;
    private final JdbcTemplate jdbcTemplate;
    private final RealtimeEventPublisher realtimeEventPublisher;

    public ContentSummaryCommandHandler(ChatMessageRepository chatMessageRepository,
                                        DeepSeekClient deepSeekClient,
                                        GeneratedFileService generatedFileService,
                                        LlmCallLogRepository llmCallLogRepository,
                                        JdbcTemplate jdbcTemplate,
                                        RealtimeEventPublisher realtimeEventPublisher) {
        this.chatMessageRepository = chatMessageRepository;
        this.deepSeekClient = deepSeekClient;
        this.generatedFileService = generatedFileService;
        this.llmCallLogRepository = llmCallLogRepository;
        this.jdbcTemplate = jdbcTemplate;
        this.realtimeEventPublisher = realtimeEventPublisher;
    }

    public boolean supports(String commandText) {
        return commandText != null && commandText.trim().startsWith(COMMAND);
    }

    public CommandResult handle(CommandContext context) {
        ConversationContext conversation = context.getConversationContext();
        List<ChatMessageRecord> records = loadRecords(conversation);
        if (records == null || records.isEmpty()) {
            return result("当前会话还没有可总结的聊天记录。");
        }

        String sessionTitle = sessionTitle(conversation);
        List<String> chunks = formatChunks(records, CHUNK_MAX_CHARS);
        String report;
        if (chunks.size() <= 1) {
            LlmResult llmResult = callDeepSeek(context, buildSinglePrompt(sessionTitle, records.size(), chunks.get(0)), FINAL_SUMMARY_MAX_TOKENS);
            if (!isSuccess(llmResult)) {
                return aiFail(llmResult);
            }
            report = StringUtil.trimToEmpty(llmResult.getReply());
        } else {
            List<String> chunkSummaries = new ArrayList<String>();
            for (int i = 0; i < chunks.size(); i++) {
                LlmResult chunkResult = callDeepSeek(context, buildChunkPrompt(sessionTitle, i + 1, chunks.size(), chunks.get(i)), CHUNK_SUMMARY_MAX_TOKENS);
                if (!isSuccess(chunkResult)) {
                    return aiFail(chunkResult);
                }
                chunkSummaries.add(StringUtil.trimToEmpty(chunkResult.getReply()));
            }
            LlmResult finalResult = callDeepSeek(context, buildFinalPrompt(sessionTitle, records.size(), chunks.size(), chunkSummaries), FINAL_SUMMARY_MAX_TOKENS);
            if (!isSuccess(finalResult)) {
                return aiFail(finalResult);
            }
            report = StringUtil.trimToEmpty(finalResult.getReply());
        }

        if (StringUtil.isBlank(report)) {
            return result("总结失败：AI 返回了空内容，请稍后再试。");
        }

        GeneratedFileResult file;
        try {
            file = generatedFileService.writeTextFile(fileName(conversation), report, "txt", conversation);
        } catch (Exception e) {
            System.err.println("总结内容 TXT 写入失败：" + e.getMessage());
            return result("总结已生成，但 TXT 文件写入失败：" + StringUtil.limit(e.getMessage(), 120) + "\n\n" + textPreview(report));
        }

        insertSummaryLog(context, records, report);
        realtimeEventPublisher.publishSummary(conversation, records.size(), report);

        CommandResult result = CommandResult.handledFiles(commandName(),
                buildReply(report, file, records.size(), chunks.size()),
                "mixed_file",
                Collections.singletonList(file.toOutboundFile()));
        result.setReplyReason("summary");
        return result;
    }

    public String commandName() {
        return "content_summary";
    }

    private List<ChatMessageRecord> loadRecords(ConversationContext context) {
        Long beforeId = context.getInboundMessageId();
        if ("private".equals(context.getChatType())) {
            return chatMessageRepository.allPrivateBefore(context.getContactStableKey(), context.getContactName(), beforeId);
        }
        return chatMessageRepository.allRoomBefore(context.getRoomStableKey(), context.getRoomName(), beforeId);
    }

    private LlmResult callDeepSeek(CommandContext context, String prompt, int maxTokens) {
        LlmResult result = deepSeekClient.chatForFileGeneration(
                "deepseek-file-gen",
                Collections.singletonList(new LlmMessage("user", prompt)),
                maxTokens);
        llmCallLogRepository.insert(context.getConversationContext().getInboundMessageId(), context.getConversationContext(), result);
        return result;
    }

    private boolean isSuccess(LlmResult result) {
        return result != null && "success".equalsIgnoreCase(StringUtil.trimToEmpty(result.getStatus()));
    }

    private CommandResult aiFail(LlmResult result) {
        String error = result == null ? "" : StringUtil.limit(result.getErrorMessage(), 180);
        return result("总结失败：AI 调用没有成功。" + (StringUtil.isBlank(error) ? "" : "\n原因：" + error));
    }

    private CommandResult result(String reply) {
        CommandResult result = CommandResult.handled(commandName(), reply);
        result.setReplyReason("summary");
        return result;
    }

    private List<String> formatChunks(List<ChatMessageRecord> records, int maxChars) {
        List<String> chunks = new ArrayList<String>();
        StringBuilder current = new StringBuilder();
        for (ChatMessageRecord record : records) {
            String line = formatRecord(record);
            if (line.length() > maxChars) {
                line = StringUtil.limit(line, maxChars);
            }
            if (current.length() > 0 && current.length() + line.length() + 1 > maxChars) {
                chunks.add(current.toString());
                current.setLength(0);
            }
            current.append(line).append('\n');
        }
        if (current.length() > 0) {
            chunks.add(current.toString());
        }
        return chunks;
    }

    private String formatRecord(ChatMessageRecord record) {
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:mm");
        String time = record.getCreateTime() == null ? "" : format.format(record.getCreateTime());
        String sender = "assistant".equals(record.getRole())
                ? "机器人"
                : StringUtil.firstNotBlank(record.getSenderName(), record.getContactName(), "未知发送人");
        String direction = "out".equals(record.getDirection()) ? "出站" : "入站";
        return "[" + time + "] [" + direction + "] " + sender + "：" + StringUtil.limit(record.getContent(), 1600);
    }

    private String buildSinglePrompt(String sessionTitle, int messageCount, String formattedRecords) {
        return "你要整理分析的是" + sessionTitle + "的全部聊天记录，共 " + messageCount + " 条。\n"
                + "请严格基于聊天记录，不要编造没有出现的信息。下面是按时间顺序排列的记录：\n\n"
                + formattedRecords
                + "\n请输出一份结构化长文分析，包含：\n"
                + "1. 总体摘要\n"
                + "2. 时间线梳理\n"
                + "3. 主要话题和关键观点\n"
                + "4. 参与者表现与互动关系\n"
                + "5. 明确的待办、结论、风险或分歧\n"
                + "6. 可复盘的重点原话或事件，不要过度引用\n"
                + "7. 最终分析结论";
    }

    private String buildChunkPrompt(String sessionTitle, int index, int total, String formattedRecords) {
        return "你正在整理" + sessionTitle + "的全部聊天记录。这是第 " + index + "/" + total + " 个分段。\n"
                + "请只总结这个分段，保留后续合并需要的信息。不要编造，按时间顺序提炼。\n\n"
                + formattedRecords
                + "\n请输出：主要话题、关键人物发言、待办/结论/分歧、重要时间线。";
    }

    private String buildFinalPrompt(String sessionTitle, int messageCount, int chunkCount, List<String> chunkSummaries) {
        StringBuilder sb = new StringBuilder();
        sb.append("你要把多个分段摘要合并成一份完整的聊天内容分析报告。\n");
        sb.append("会话：").append(sessionTitle).append("\n");
        sb.append("原始聊天记录总数：").append(messageCount).append(" 条，分段数：").append(chunkCount).append("。\n");
        sb.append("请严格基于分段摘要，不要编造没有出现的信息。\n\n");
        for (int i = 0; i < chunkSummaries.size(); i++) {
            sb.append("【分段 ").append(i + 1).append("】\n");
            sb.append(chunkSummaries.get(i)).append("\n\n");
        }
        sb.append("请输出一份结构化长文分析，包含：\n");
        sb.append("1. 总体摘要\n");
        sb.append("2. 时间线梳理\n");
        sb.append("3. 主要话题和关键观点\n");
        sb.append("4. 参与者表现与互动关系\n");
        sb.append("5. 明确的待办、结论、风险或分歧\n");
        sb.append("6. 可复盘的重点事件\n");
        sb.append("7. 最终分析结论");
        return sb.toString();
    }

    private String buildReply(String report, GeneratedFileResult file, int messageCount, int chunkCount) {
        StringBuilder sb = new StringBuilder();
        sb.append("总结内容已生成：").append(file.getFileName()).append("\n");
        sb.append("统计：").append(messageCount).append(" 条聊天记录，").append(chunkCount).append(" 个分段。\n\n");
        sb.append(textPreview(report));
        return sb.toString();
    }

    private String textPreview(String report) {
        if (report == null || report.length() <= TEXT_REPLY_MAX_CHARS) {
            return StringUtil.trimToEmpty(report);
        }
        return report.substring(0, TEXT_REPLY_MAX_CHARS)
                + "\n\n（文字预览已截断，完整分析见 TXT 文件。）";
    }

    private String sessionTitle(ConversationContext context) {
        if ("private".equals(context.getChatType())) {
            return "私聊【" + StringUtil.firstNotBlank(context.getContactName(), "未知联系人") + "】";
        }
        return "群聊【" + StringUtil.firstNotBlank(context.getRoomName(), "未知群聊") + "】";
    }

    private String fileName(ConversationContext context) {
        String base = StringUtil.firstNotBlank(context.getRoomName(), context.getContactName(), "当前会话");
        String safe = base.replaceAll("[\\\\/:*?\"<>|\\r\\n\\t]+", "_").trim();
        if (safe.length() == 0) {
            safe = "当前会话";
        }
        String timestamp = new SimpleDateFormat("yyyyMMddHHmmss").format(new Date());
        return "聊天内容总结-" + StringUtil.limit(safe, 40) + "-" + timestamp + ".txt";
    }

    private void insertSummaryLog(CommandContext commandContext, List<ChatMessageRecord> records, String summary) {
        try {
            Long startId = records.isEmpty() ? null : records.get(0).getId();
            Long endId = records.isEmpty() ? null : records.get(records.size() - 1).getId();
            ConversationContext context = commandContext.getConversationContext();
            jdbcTemplate.update("INSERT INTO bot_summary_log (trace_id, chat_type, room_name, contact_name, requester_identity_id, requester_name, range_type, message_count, start_message_id, end_message_id, summary) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    context.getTraceId(),
                    context.getChatType(),
                    context.getRoomName(),
                    context.getContactName(),
                    context.getSenderIdentityId(),
                    context.getSenderName(),
                    "content_all",
                    records.size(),
                    startId,
                    endId,
                    summary);
        } catch (Exception e) {
            System.err.println("总结内容日志写入失败：" + e.getMessage());
        }
    }
}
