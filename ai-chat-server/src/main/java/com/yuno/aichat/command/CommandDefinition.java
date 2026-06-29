package com.yuno.aichat.command;

import java.util.List;

public class CommandDefinition {
    private String command;
    private List<String> aliases;
    private String category;
    private String title;
    private String description;
    private String usage;
    private boolean adminRequired;
    private boolean aiCalled;
    private boolean enabled;

    public CommandDefinition() {
    }

    public CommandDefinition(String command, List<String> aliases, String category, String title,
                             String description, String usage, boolean adminRequired,
                             boolean aiCalled, boolean enabled) {
        this.command = command;
        this.aliases = aliases;
        this.category = category;
        this.title = title;
        this.description = description;
        this.usage = usage;
        this.adminRequired = adminRequired;
        this.aiCalled = aiCalled;
        this.enabled = enabled;
    }

    public String getCommand() { return command; }
    public void setCommand(String command) { this.command = command; }
    public List<String> getAliases() { return aliases; }
    public void setAliases(List<String> aliases) { this.aliases = aliases; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getUsage() { return usage; }
    public void setUsage(String usage) { this.usage = usage; }
    public boolean isAdminRequired() { return adminRequired; }
    public void setAdminRequired(boolean adminRequired) { this.adminRequired = adminRequired; }
    public boolean isAiCalled() { return aiCalled; }
    public void setAiCalled(boolean aiCalled) { this.aiCalled = aiCalled; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
}
