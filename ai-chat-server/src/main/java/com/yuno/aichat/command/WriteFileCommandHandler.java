package com.yuno.aichat.command;

import com.yuno.aichat.common.StringUtil;
import com.yuno.aichat.file.GeneratedFileResult;
import com.yuno.aichat.file.GeneratedFileService;
import org.springframework.stereotype.Component;

import java.util.Collections;

@Component
public class WriteFileCommandHandler implements CommandHandler {
    private final GeneratedFileService generatedFileService;

    public WriteFileCommandHandler(GeneratedFileService generatedFileService) {
        this.generatedFileService = generatedFileService;
    }

    public boolean supports(String commandText) {
        return commandText != null && commandText.startsWith("/写文件");
    }

    public CommandResult handle(CommandContext context) {
        String text = context.getCommandText() == null ? "" : context.getCommandText();
        String[] parts = text.split("\\r?\\n", 2);
        String header = parts.length > 0 ? parts[0].trim() : "";
        String body = parts.length > 1 ? parts[1] : "";
        String fileName = header.replaceFirst("^/写文件\\s*", "").trim();
        if (StringUtil.isBlank(fileName)) {
            return CommandResult.handled(commandName(), "格式是：/写文件 文件名.md\\n文件内容");
        }
        if (StringUtil.isBlank(body)) {
            return CommandResult.handled(commandName(), "文件内容是空的，先在下一行写点内容。");
        }
        String ext = extensionOf(fileName);
        GeneratedFileResult file = generatedFileService.writeTextFile(fileName, body, ext, context.getConversationContext());
        return CommandResult.handledFiles(commandName(),
                "文件生成好了：" + file.getFileName(),
                "mixed_file",
                Collections.singletonList(file.toOutboundFile()));
    }

    public String commandName() {
        return "write_file";
    }

    private String extensionOf(String fileName) {
        String name = StringUtil.trimToEmpty(fileName);
        int index = name.lastIndexOf('.');
        if (index < 0 || index == name.length() - 1) {
            return "md";
        }
        return name.substring(index + 1);
    }
}
