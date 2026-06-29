package com.yuno.aichat.command;

import com.yuno.aichat.dto.ChatEntranceResponse;

import java.util.List;

public class CommandResult {
    private boolean handled;
    private boolean executed;
    private String commandName;
    private String reply;
    private String replyType;
    private String replyReason;
    private List<ChatEntranceResponse.OutboundFile> files;

    public static CommandResult notHandled() {
        CommandResult result = new CommandResult();
        result.setHandled(false);
        result.setExecuted(false);
        result.setReplyType("none");
        return result;
    }

    public static CommandResult handled(String commandName, String reply) {
        CommandResult result = new CommandResult();
        result.setHandled(true);
        result.setExecuted(true);
        result.setCommandName(commandName);
        result.setReply(reply);
        result.setReplyType("text");
        result.setReplyReason("command");
        return result;
    }

    public static CommandResult handledFiles(String commandName, String reply, String replyType, List<ChatEntranceResponse.OutboundFile> files) {
        CommandResult result = handled(commandName, reply);
        result.setReplyType(replyType);
        result.setFiles(files);
        return result;
    }

    public boolean isHandled() { return handled; }
    public void setHandled(boolean handled) { this.handled = handled; }
    public boolean isExecuted() { return executed; }
    public void setExecuted(boolean executed) { this.executed = executed; }
    public String getCommandName() { return commandName; }
    public void setCommandName(String commandName) { this.commandName = commandName; }
    public String getReply() { return reply; }
    public void setReply(String reply) { this.reply = reply; }
    public String getReplyType() { return replyType; }
    public void setReplyType(String replyType) { this.replyType = replyType; }
    public String getReplyReason() { return replyReason; }
    public void setReplyReason(String replyReason) { this.replyReason = replyReason; }
    public List<ChatEntranceResponse.OutboundFile> getFiles() { return files; }
    public void setFiles(List<ChatEntranceResponse.OutboundFile> files) { this.files = files; }
}
