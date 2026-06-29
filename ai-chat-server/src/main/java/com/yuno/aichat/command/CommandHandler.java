package com.yuno.aichat.command;

public interface CommandHandler {
    boolean supports(String commandText);
    CommandResult handle(CommandContext context);
    String commandName();
}
