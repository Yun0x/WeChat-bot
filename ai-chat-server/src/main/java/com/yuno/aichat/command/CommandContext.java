package com.yuno.aichat.command;

import com.yuno.aichat.conversation.ConversationContext;

public class CommandContext {
    private ConversationContext conversationContext;
    private String commandText;

    public ConversationContext getConversationContext() {
        return conversationContext;
    }

    public void setConversationContext(ConversationContext conversationContext) {
        this.conversationContext = conversationContext;
    }

    public String getCommandText() {
        return commandText;
    }

    public void setCommandText(String commandText) {
        this.commandText = commandText;
    }
}
