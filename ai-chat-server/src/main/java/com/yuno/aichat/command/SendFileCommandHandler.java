package com.yuno.aichat.command;

import com.yuno.aichat.common.StringUtil;
import com.yuno.aichat.file.GeneratedFileResult;
import com.yuno.aichat.file.GeneratedFileService;
import org.springframework.stereotype.Component;

import java.util.Collections;

@Component
public class SendFileCommandHandler implements CommandHandler {
    private final GeneratedFileService generatedFileService;

    public SendFileCommandHandler(GeneratedFileService generatedFileService) {
        this.generatedFileService = generatedFileService;
    }

    public boolean supports(String commandText) {
        return commandText != null && commandText.startsWith("/发文件");
    }

    public CommandResult handle(CommandContext context) {
        String fileName = context.getCommandText().replaceFirst("^/发文件\\s*", "").trim();
        if (StringUtil.isBlank(fileName)) {
            return CommandResult.handled(commandName(), "格式是：/发文件 文件名.md");
        }
        GeneratedFileResult file = generatedFileService.findLatestByFileName(context.getConversationContext(), fileName);
        if (file == null) {
            return CommandResult.handled(commandName(), "没找到这个文件。");
        }
        return CommandResult.handledFiles(commandName(), null, "file", Collections.singletonList(file.toOutboundFile()));
    }

    public String commandName() {
        return "send_file";
    }
}
