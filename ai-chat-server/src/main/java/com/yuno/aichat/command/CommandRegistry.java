package com.yuno.aichat.command;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class CommandRegistry {
    private final List<CommandDefinition> commands;

    public CommandRegistry() {
        List<CommandDefinition> items = new ArrayList<CommandDefinition>();
        items.add(new CommandDefinition(
                "/命令",
                Collections.singletonList("/命令列表"),
                "基础",
                "查看命令列表",
                "查看当前支持的命令，不调用 AI，直接返回。",
                "/命令 或 /命令列表",
                false,
                false,
                true));
        items.add(new CommandDefinition(
                "/我是",
                Collections.<String>emptyList(),
                "身份",
                "修正当前身份",
                "用于在群聊中告诉我你是谁，适合昵称识别失败时使用。",
                "/我是 伤感菠萝",
                false,
                false,
                true));
        items.add(new CommandDefinition(
                "/修改人设",
                Collections.<String>emptyList(),
                "人设",
                "修改当前人设",
                "查看并准备修改当前生效人设。发送后，下一条非命令消息会保存为新人设。",
                "/修改人设",
                false,
                false,
                true));
        items.add(new CommandDefinition(
                "/取消",
                Collections.<String>emptyList(),
                "人设",
                "取消等待中的操作",
                "取消当前等待中的人设修改。",
                "/取消",
                false,
                false,
                true));
        items.add(new CommandDefinition(
                "/总结",
                Collections.<String>emptyList(),
                "总结",
                "总结当前会话",
                "总结当前群聊或当前私聊最近内容。总结会读取当前上下文并调用 DeepSeek。",
                "/总结",
                false,
                true,
                true));
        items.add(new CommandDefinition(
                "/总结内容",
                Collections.<String>emptyList(),
                "总结",
                "整理分析全部聊天记录",
                "读取当前群聊或当前私聊全部聊天记录，分段汇总后输出长文本分析，并发送 TXT 分析结果。",
                "/总结内容",
                false,
                true,
                true));
        items.add(new CommandDefinition(
                "/总结这个人",
                Collections.<String>emptyList(),
                "总结",
                "总结当前发言人",
                "只总结当前群里当前发言人的历史内容。",
                "/总结这个人",
                false,
                true,
                true));
        items.add(new CommandDefinition(
                "/写文件",
                Collections.<String>emptyList(),
                "文件",
                "把内容直接写成文件",
                "把后续内容直接写成文件并发送，不调用 AI。",
                "/写文件 今日总结.md\n今天主要聊了机器人配置。",
                false,
                false,
                true));
        items.add(new CommandDefinition(
                "/生成文件",
                java.util.Arrays.asList("/AI生成文件", "/生成文档"),
                "文件",
                "AI 生成文件内容",
                "根据你的要求调用 AI 生成内容，再写成文件并发送。",
                "/生成文件 海龟汤剧本.pdf\n生成一篇暴雪山庄海龟汤游戏剧本，十个人，有反转。",
                false,
                true,
                true));
        items.add(new CommandDefinition(
                "/发文件",
                Collections.<String>emptyList(),
                "文件",
                "发送生成过的文件",
                "发送最近生成过的指定文件，不调用 AI。",
                "/发文件 今日总结.md",
                false,
                false,
                true));
        commands = Collections.unmodifiableList(items);
    }

    public List<CommandDefinition> all() {
        return commands;
    }

    public List<CommandDefinition> allEnabled() {
        List<CommandDefinition> enabled = new ArrayList<CommandDefinition>();
        for (CommandDefinition command : commands) {
            if (command.isEnabled()) {
                enabled.add(command);
            }
        }
        return enabled;
    }

    public String formatHelpText() {
        StringBuilder sb = new StringBuilder();
        sb.append("当前支持的命令：\n\n");
        Map<String, List<CommandDefinition>> groups = new LinkedHashMap<String, List<CommandDefinition>>();
        for (CommandDefinition command : allEnabled()) {
            List<CommandDefinition> group = groups.get(command.getCategory());
            if (group == null) {
                group = new ArrayList<CommandDefinition>();
                groups.put(command.getCategory(), group);
            }
            group.add(command);
        }
        for (Map.Entry<String, List<CommandDefinition>> entry : groups.entrySet()) {
            sb.append("【").append(entry.getKey()).append("】\n");
            for (CommandDefinition command : entry.getValue()) {
                sb.append(commandLabel(command)).append("\n");
                sb.append(command.getDescription()).append("\n");
                if (command.getUsage() != null && command.getUsage().length() > 0) {
                    sb.append("用法：\n").append(command.getUsage()).append("\n");
                }
                sb.append("\n");
            }
        }
        sb.append("提示：\n");
        sb.append("除 /总结、/总结内容、/总结这个人 和 /生成文件 外，命令不会调用 AI，响应会更快。\n");
        sb.append("\n文件命令支持格式：txt、md、log、json、csv、html、xml、pdf、docx、xlsx\n");
        sb.append("/写文件 和 /发文件 不调用 AI，/生成文件 调用 AI 生成内容后写文件，/总结内容 会额外发送 TXT 分析结果。");
        return sb.toString();
    }

    private String commandLabel(CommandDefinition command) {
        if (command.getAliases() == null || command.getAliases().isEmpty()) {
            return command.getCommand();
        }
        List<String> labels = new ArrayList<String>();
        labels.add(command.getCommand());
        labels.addAll(command.getAliases());
        return join(labels, " 或 ");
    }

    private String join(List<String> values, String separator) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) {
                sb.append(separator);
            }
            sb.append(values.get(i));
        }
        return sb.toString();
    }
}
