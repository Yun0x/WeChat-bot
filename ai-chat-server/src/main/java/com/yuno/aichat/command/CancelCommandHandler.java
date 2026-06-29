package com.yuno.aichat.command;

import com.yuno.aichat.persona.PersonaCommandSessionService;
import org.springframework.stereotype.Component;

@Component
public class CancelCommandHandler implements CommandHandler {
    private final PersonaCommandSessionService sessionService;

    public CancelCommandHandler(PersonaCommandSessionService sessionService) {
        this.sessionService = sessionService;
    }

    public boolean supports(String commandText) {
        return "/取消".equals(commandText);
    }

    public CommandResult handle(CommandContext context) {
        return sessionService.cancel(context.getConversationContext());
    }

    public String commandName() {
        return "persona_cancel";
    }
}
