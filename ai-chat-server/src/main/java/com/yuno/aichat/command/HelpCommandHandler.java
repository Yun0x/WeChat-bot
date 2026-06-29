package com.yuno.aichat.command;

import org.springframework.stereotype.Component;

@Component
public class HelpCommandHandler implements CommandHandler {
    private final CommandRegistry commandRegistry;

    public HelpCommandHandler(CommandRegistry commandRegistry) {
        this.commandRegistry = commandRegistry;
    }

    public boolean supports(String commandText) {
        return "/命令".equals(commandText) || "/命令列表".equals(commandText) || "/help".equalsIgnoreCase(commandText);
    }

    public CommandResult handle(CommandContext context) {
        return CommandResult.handled(commandName(), commandRegistry.formatHelpText());
    }

    public String commandName() {
        return "help";
    }
}
