package com.yuno.aichat.command;

import com.yuno.aichat.common.StringUtil;
import com.yuno.aichat.conversation.ConversationContext;
import com.yuno.aichat.realtime.RealtimeEventPublisher;
import com.yuno.aichat.repository.CommandLogRepository;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CommandRouter {
    private final List<CommandHandler> handlers;
    private final CommandLogRepository commandLogRepository;
    private final RealtimeEventPublisher realtimeEventPublisher;

    public CommandRouter(List<CommandHandler> handlers,
                         CommandLogRepository commandLogRepository,
                         RealtimeEventPublisher realtimeEventPublisher) {
        this.handlers = handlers;
        this.commandLogRepository = commandLogRepository;
        this.realtimeEventPublisher = realtimeEventPublisher;
    }

    public CommandResult route(ConversationContext context) {
        String text = StringUtil.trimToEmpty(context.getContent());
        if (!text.startsWith("/")) {
            return CommandResult.notHandled();
        }

        CommandContext commandContext = new CommandContext();
        commandContext.setConversationContext(context);
        commandContext.setCommandText(text);

        for (CommandHandler handler : handlers) {
            if (handler.supports(text)) {
                realtimeEventPublisher.publishCommand(context, text, handler.commandName());
                CommandResult result = handler.handle(commandContext);
                commandLogRepository.insert(context, text, handler.commandName(), true, result.isExecuted(), false, null, StringUtil.limit(result.getReply(), 500));
                System.out.println("命令执行：command=" + handler.commandName() + ", chatType=" + context.getChatType());
                return result;
            }
        }

        commandLogRepository.insert(context, text, "unknown", false, false, false, null, "未匹配命令");
        return CommandResult.notHandled();
    }
}
