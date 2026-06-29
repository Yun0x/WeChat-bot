package com.yuno.aichat.command;

import com.yuno.aichat.common.StringUtil;
import com.yuno.aichat.file.GeneratedFilePromptBuilder;
import com.yuno.aichat.file.GeneratedFileResult;
import com.yuno.aichat.file.GeneratedFileService;
import com.yuno.aichat.llm.DeepSeekClient;
import com.yuno.aichat.llm.LlmMessage;
import com.yuno.aichat.llm.LlmResult;
import com.yuno.aichat.repository.LlmCallLogRepository;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

@Component
public class GenerateFileCommandHandler implements CommandHandler {
    private static final int FILE_GEN_MAX_TOKENS = 8192;
    private static final int MAX_CONTINUATION_ROUNDS = 3;

    private final GeneratedFileService generatedFileService;
    private final GeneratedFilePromptBuilder promptBuilder;
    private final DeepSeekClient deepSeekClient;
    private final LlmCallLogRepository llmCallLogRepository;

    public GenerateFileCommandHandler(GeneratedFileService generatedFileService,
                                       GeneratedFilePromptBuilder promptBuilder,
                                       DeepSeekClient deepSeekClient,
                                       LlmCallLogRepository llmCallLogRepository) {
        this.generatedFileService = generatedFileService;
        this.promptBuilder = promptBuilder;
        this.deepSeekClient = deepSeekClient;
        this.llmCallLogRepository = llmCallLogRepository;
    }

    public boolean supports(String commandText) {
        return commandText != null
                && (commandText.startsWith("/生成文件")
                    || commandText.startsWith("/AI生成文件")
                    || commandText.startsWith("/生成文档"));
    }

    public CommandResult handle(CommandContext context) {
        String text = context.getCommandText() == null ? "" : context.getCommandText().trim();
        String prefix = matchPrefix(text);
        if (prefix == null) return CommandResult.handled(commandName(), "未识别的文件命令。");

        String body = text.substring(prefix.length()).trim();
        if (body.isEmpty()) return errorNoFileName();

        ParseResult parseResult = parse(body, text, prefix);
        if (StringUtil.isBlank(parseResult.fileName)) return errorNoFileName();
        if (StringUtil.isBlank(parseResult.requirement)) return errorNoRequirement();

        return doGenerate(parseResult.fileName, parseResult.requirement, context);
    }

    // === parsing ===

    private ParseResult parse(String body, String fullText, String prefix) {
        String[] lines = fullText.split("\\r?\\n");
        String firstLineBody = lines[0].substring(prefix.length()).trim();

        String fileName;
        String requirement;

        if (lines.length >= 2) {
            if (looksLikeFileNameOnly(firstLineBody)) {
                fileName = firstLineBody;
                StringBuilder sb = new StringBuilder();
                for (int i = 1; i < lines.length; i++) {
                    if (sb.length() > 0) sb.append('\n');
                    sb.append(lines[i]);
                }
                requirement = sb.toString().trim();
            } else {
                String[] parsed = splitFileNameAndRequirement(firstLineBody);
                fileName = parsed[0];
                requirement = parsed[1];
                if (StringUtil.isBlank(requirement)) {
                    StringBuilder sb = new StringBuilder();
                    for (int i = 1; i < lines.length; i++) {
                        if (sb.length() > 0) sb.append('\n');
                        sb.append(lines[i]);
                    }
                    requirement = sb.toString().trim();
                }
            }
        } else {
            String[] parsed = splitFileNameAndRequirement(firstLineBody);
            fileName = parsed[0];
            requirement = parsed[1];
        }

        return new ParseResult(fileName, requirement);
    }

    private static class ParseResult {
        final String fileName, requirement;
        ParseResult(String f, String r) { fileName = f; requirement = r; }
    }

    // === generation with continuation ===

    private CommandResult doGenerate(String fileName, String requirement, CommandContext context) {
        String ext = generatedFileService.extensionOf(fileName);
        if (StringUtil.isBlank(ext)) ext = "txt";
        if (!GeneratedFileService.SUPPORTED_FORMATS.contains(ext)) {
            return unsupportedFormat();
        }

        // Build prompt and call DeepSeek with file-gen settings
        String prompt = promptBuilder.build(fileName, requirement, ext);
        List<LlmMessage> messages = Collections.singletonList(new LlmMessage("user", prompt));
        LlmResult llmResult = deepSeekClient.chatForFileGeneration(
                "deepseek-file-gen", messages, FILE_GEN_MAX_TOKENS);
        llmCallLogRepository.insert(null, context.getConversationContext(), llmResult);

        if (!"success".equalsIgnoreCase(StringUtil.trimToEmpty(llmResult.getStatus()))) {
            return aiFail(llmResult);
        }

        StringBuilder fullContent = new StringBuilder(StringUtil.trimToEmpty(llmResult.getReply()));
        if (fullContent.length() == 0) {
            return CommandResult.handled(commandName(), "AI 返回了空内容，请换个描述再试一次。");
        }

        // Continuation loop if truncated
        int continuationRounds = 0;
        boolean wasTruncated = false;
        while (shouldContinue(llmResult, fullContent.toString()) && continuationRounds < MAX_CONTINUATION_ROUNDS) {
            wasTruncated = true;
            continuationRounds++;

            String contPrompt = "你刚才的内容被截断了。请从断点继续写，不要重复前面已经写过的内容。"
                    + "保持同样格式，继续直到内容完整结束。下面是最后一段上下文：\n"
                    + tail(fullContent.toString(), 1200);

            List<LlmMessage> contMessages = Collections.singletonList(new LlmMessage("user", contPrompt));
            llmResult = deepSeekClient.chatForFileGeneration(
                    "deepseek-file-gen", contMessages, FILE_GEN_MAX_TOKENS);
            llmCallLogRepository.insert(null, context.getConversationContext(), llmResult);

            if (!"success".equalsIgnoreCase(StringUtil.trimToEmpty(llmResult.getStatus()))) {
                break;
            }
            String next = StringUtil.trimToEmpty(llmResult.getReply());
            if (next.length() == 0) break;
            String deduped = removeRepeatedPrefix(fullContent.toString(), next);
            if (deduped.length() > 0) {
                fullContent.append('\n').append(deduped);
            }
        }

        // Write file
        GeneratedFileResult file;
        try {
            file = generatedFileService.writeGeneratedFile(
                    fileName, fullContent.toString(), ext, context.getConversationContext());
        } catch (Exception e) {
            System.err.println("文件写入失败：" + e.getMessage());
            return CommandResult.handled(commandName(), "文件生成失败：" + e.getMessage());
        }

        String downgradeMsg = downgradeMessage(ext, file);
        StringBuilder reply = new StringBuilder();
        if (StringUtil.isNotBlank(downgradeMsg)) {
            reply.append(downgradeMsg);
        } else {
            reply.append("文件已生成：").append(file.getFileName());
        }
        reply.append("\n内容长度：").append(fullContent.length()).append(" 字");
        if (wasTruncated && continuationRounds >= MAX_CONTINUATION_ROUNDS) {
            reply.append("\n提示：内容较长，已尽量续写补全；如果还不够完整，可以让我继续扩写。");
        }

        System.out.println("AI 生成文件完成：traceId=" + context.getConversationContext().getTraceId()
                + ", fileName=" + file.getFileName()
                + ", ext=" + ext
                + ", contentLength=" + fullContent.length()
                + ", fileSize=" + file.getFileSize()
                + ", continuationRounds=" + continuationRounds
                + ", finishReason=" + llmResult.getFinishReason());

        return CommandResult.handledFiles(commandName(), reply.toString(),
                "mixed_file", Collections.singletonList(file.toOutboundFile()));
    }

    // === continuation helpers ===

    private boolean shouldContinue(LlmResult result, String currentContent) {
        if (result == null) return false;
        // finish_reason=length means truncated by token limit
        if ("length".equalsIgnoreCase(result.getFinishReason())) return true;
        // Check if content ends with an incomplete indicator
        String tail = tail(currentContent, 60).trim();
        if (tail.endsWith("，") || tail.endsWith("：") || tail.endsWith("、")
                || tail.endsWith("（") || tail.endsWith("[") || tail.endsWith("{")
                || tail.endsWith("“")) return true; // left double quote
        if (tail.contains("未完") || tail.contains("继续") || tail.contains("待续")) return true;
        return false;
    }

    static String tail(String text, int chars) {
        if (text == null || text.length() <= chars) return text == null ? "" : text;
        return text.substring(text.length() - chars);
    }

    static String removeRepeatedPrefix(String full, String next) {
        if (full == null || next == null) return next;
        // Remove overlapping prefix from continuation
        String fullTail = tail(full, 300);
        int bestOverlap = 0;
        for (int i = Math.min(fullTail.length(), next.length()); i >= 3; i--) {
            String suffix = fullTail.substring(fullTail.length() - i);
            if (next.startsWith(suffix)) {
                bestOverlap = i;
                break;
            }
        }
        // Also strip repeated title/heading
        String result = next.substring(bestOverlap).trim();
        // Remove leading "好的" "继续" filler
        result = result.replaceFirst("^(好的[，,]?|没问题[，,]?|继续[：:]?)\\s*", "");
        return result;
    }

    private String downgradeMessage(String requestedExt, GeneratedFileResult file) {
        if (file == null) return "";
        String requested = StringUtil.trimToEmpty(requestedExt).toLowerCase();
        String actual = StringUtil.trimToEmpty(file.getFileType()).toLowerCase();
        if (requested.length() == 0 || requested.equals(actual)) {
            return "";
        }
        if ("pdf".equals(requested) && "txt".equals(actual)) {
            return "PDF 生成失败，已为你生成 TXT 文件：" + file.getFileName();
        }
        if ("docx".equals(requested) && "txt".equals(actual)) {
            return "Word 生成失败，已为你生成 TXT 文件：" + file.getFileName();
        }
        if ("xlsx".equals(requested) && "csv".equals(actual)) {
            return "Excel 生成失败，已为你生成 CSV 文件：" + file.getFileName();
        }
        if ("xlsx".equals(requested) && "txt".equals(actual)) {
            return "Excel 生成失败，已为你生成 TXT 文件：" + file.getFileName();
        }
        return "目标格式生成失败，已为你生成 " + actual.toUpperCase() + " 文件：" + file.getFileName();
    }

    // === parsing helpers ===

    private String matchPrefix(String text) {
        if (text.startsWith("/生成文件")) return "/生成文件";
        if (text.startsWith("/AI生成文件")) return "/AI生成文件";
        if (text.startsWith("/生成文档")) return "/生成文档";
        return null;
    }

    private String[] splitFileNameAndRequirement(String body) {
        String[] words = body.split("\\s+");
        if (words.length == 0) return new String[]{"", ""};
        for (int i = 0; i < words.length; i++) {
            String ext = generatedFileService.extensionOf(words[i]);
            if (StringUtil.isNotBlank(ext) && GeneratedFileService.SUPPORTED_FORMATS.contains(ext)) {
                String fileName = words[i];
                StringBuilder reqBuilder = new StringBuilder();
                for (int j = i + 1; j < words.length; j++) {
                    if (reqBuilder.length() > 0) reqBuilder.append(' ');
                    reqBuilder.append(words[j]);
                }
                return new String[]{fileName, reqBuilder.toString().trim()};
            }
        }
        String fileName = words[0];
        if (words.length > 1) {
            StringBuilder reqBuilder = new StringBuilder();
            for (int i = 1; i < words.length; i++) {
                if (i > 1) reqBuilder.append(' ');
                reqBuilder.append(words[i]);
            }
            return new String[]{fileName, reqBuilder.toString().trim()};
        }
        return new String[]{fileName, ""};
    }

    private boolean looksLikeFileNameOnly(String body) {
        if (StringUtil.isBlank(body)) return false;
        String[] words = body.split("\\s+");
        if (words.length == 1) return true;
        if (words.length >= 2) {
            String ext1 = generatedFileService.extensionOf(words[0]);
            String ext2 = generatedFileService.extensionOf(words[1]);
            if (StringUtil.isNotBlank(ext1) && GeneratedFileService.SUPPORTED_FORMATS.contains(ext1)
                    && !GeneratedFileService.SUPPORTED_FORMATS.contains(ext2)) {
                return false;
            }
        }
        return words.length <= 1;
    }

    // === error messages ===

    private CommandResult errorNoFileName() {
        return CommandResult.handled("generate_file",
                "请提供文件名。\n\n"
                + "你可以这样发：\n/生成文件 海龟汤剧本.pdf 生成一篇暴雪山庄海龟汤游戏剧本。\n\n"
                + "也可以换行发：\n/生成文件 海龟汤剧本.pdf\n生成一篇暴雪山庄海龟汤游戏剧本。");
    }

    private CommandResult errorNoRequirement() {
        return CommandResult.handled("generate_file",
                "请写清楚你想生成什么内容。\n\n"
                + "你可以同一行发：\n/生成文件 海龟汤剧本.pdf 生成一篇暴雪山庄海龟汤游戏剧本。\n\n"
                + "也可以换行发：\n/生成文件 海龟汤剧本.pdf\n生成一篇暴雪山庄海龟汤游戏剧本。");
    }

    private CommandResult unsupportedFormat() {
        return CommandResult.handled("generate_file",
                "暂不支持该格式。当前支持：" + String.join("、", GeneratedFileService.SUPPORTED_FORMATS));
    }

    private CommandResult aiFail(LlmResult llmResult) {
        return CommandResult.handled("generate_file",
                "AI 生成失败：" + StringUtil.firstNotBlank(llmResult.getErrorMessage(), "模型调用未成功，请稍后再试。"));
    }

    public String commandName() {
        return "generate_file";
    }
}
