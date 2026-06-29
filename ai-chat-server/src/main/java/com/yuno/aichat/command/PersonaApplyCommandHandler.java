package com.yuno.aichat.command;

import com.yuno.aichat.persona.PersonaCommandSessionService;
import org.springframework.stereotype.Component;

@Component
public class PersonaApplyCommandHandler {
    private final PersonaCommandSessionService sessionService;

    public PersonaApplyCommandHandler(PersonaCommandSessionService sessionService) {
        this.sessionService = sessionService;
    }

    public CommandResult applyIfWaiting(CommandContext context) {
        return sessionService.consumeNextMessage(context.getConversationContext());
    }
}
