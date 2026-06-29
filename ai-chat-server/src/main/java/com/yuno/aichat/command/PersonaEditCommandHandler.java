package com.yuno.aichat.command;

import com.yuno.aichat.persona.PersonaCommandSessionService;
import org.springframework.stereotype.Component;

@Component
public class PersonaEditCommandHandler implements CommandHandler {
    private final PersonaCommandSessionService sessionService;

    public PersonaEditCommandHandler(PersonaCommandSessionService sessionService) {
        this.sessionService = sessionService;
    }

    public boolean supports(String commandText) {
        return "/修改人设".equals(commandText);
    }

    public CommandResult handle(CommandContext context) {
        return sessionService.startEdit(context.getConversationContext());
    }

    public String commandName() {
        return "persona_edit";
    }
}
