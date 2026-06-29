package com.yuno.aichat.realtime;

import com.yuno.aichat.common.StringUtil;
import com.yuno.aichat.conversation.ConversationContext;
import com.yuno.aichat.dto.ChatEntranceResponse;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class RealtimeEventPublisher {
    private final RealtimeEventService eventService;

    public RealtimeEventPublisher(RealtimeEventService eventService) {
        this.eventService = eventService;
    }

    public void publishInbound(ConversationContext context) {
        try {
            RealtimeEventDTO event = base(context, "INBOUND", "in");
            event.setTitle(inboundTitle(context));
            event.setSummary(StringUtil.limit(displaySender(context) + "：" + StringUtil.trimToEmpty(context.getContent()), 500));
            event.setContentPreview(StringUtil.limit(context.getContent(), 500));
            event.setNeedReply(null);
            event.setAiCalled(false);
            event.setFileCount(0);
            eventService.publish(event);
        } catch (Exception e) {
            System.err.println("实时入站事件发布失败：" + e.getMessage());
        }
    }

    public void publishCommand(ConversationContext context, String commandText, String commandName) {
        try {
            String command = firstLine(commandText);
            RealtimeEventDTO event = base(context, "COMMAND", "in");
            event.setTitle("命令命中：" + command);
            event.setSummary(commandSummary(context, command));
            event.setContentPreview(StringUtil.limit(commandText, 500));
            event.setCommandName(commandName);
            event.setAiCalled(false);
            event.setFileCount(0);
            eventService.publish(event);
        } catch (Exception e) {
            System.err.println("实时命令事件发布失败：" + e.getMessage());
        }
    }

    public void publishSummary(ConversationContext context, int messageCount, String summary) {
        try {
            RealtimeEventDTO event = base(context, "SUMMARY", "out");
            event.setTitle("总结完成");
            event.setSummary("总结完成，参与消息 " + messageCount + " 条");
            event.setReplyPreview(StringUtil.limit(summary, 500));
            event.setNeedReply(true);
            event.setReplyType("text");
            event.setReplyReason("summary");
            event.setCommandName("summary");
            event.setAiCalled(true);
            event.setFileCount(0);
            eventService.publish(event);
        } catch (Exception e) {
            System.err.println("实时总结事件发布失败：" + e.getMessage());
        }
    }

    public void publishOutbound(ConversationContext context, String reply, String reason, String commandName,
                                boolean aiCalled, String replyType, int fileCount) {
        try {
            RealtimeEventDTO event = base(context, "OUTBOUND", "out");
            event.setTitle("机器人回复了 " + displaySender(context));
            event.setSummary(StringUtil.limit("机器人：" + StringUtil.trimToEmpty(reply), 500));
            event.setReplyPreview(StringUtil.limit(reply, 500));
            event.setNeedReply(true);
            event.setReplyType(replyType);
            event.setReplyReason(reason);
            event.setCommandName(commandName);
            event.setAiCalled(aiCalled);
            event.setFileCount(fileCount);
            eventService.publish(event);
        } catch (Exception e) {
            System.err.println("实时出站事件发布失败：" + e.getMessage());
        }
    }

    public void publishFiles(ConversationContext context, ChatEntranceResponse response) {
        try {
            if (response == null || response.getFiles() == null || response.getFiles().isEmpty()) {
                return;
            }
            List<String> names = new ArrayList<String>();
            boolean allSticker = true;
            for (ChatEntranceResponse.OutboundFile file : response.getFiles()) {
                names.add(StringUtil.firstNotBlank(file.getFileName(), file.getFileKey(), "未命名文件"));
                if (!"sticker".equalsIgnoreCase(file.getFileType())) {
                    allSticker = false;
                }
            }
            RealtimeEventDTO event = base(context, allSticker ? "STICKER" : "FILE", "out");
            event.setTitle(allSticker ? "机器人准备发送表情包" : "机器人准备发送文件");
            event.setSummary(StringUtil.limit(join(names, "，"), 500));
            event.setReplyType(response.getReplyType());
            event.setReplyReason(response.getReplyReason());
            event.setAiCalled(false);
            event.setFileCount(response.getFiles().size());
            eventService.publish(event);
        } catch (Exception e) {
            System.err.println("实时文件事件发布失败：" + e.getMessage());
        }
    }

    public void publishError(ConversationContext context, String title, String message) {
        try {
            RealtimeEventDTO event = base(context, "ERROR", null);
            event.setTitle(StringUtil.firstNotBlank(title, "机器人处理异常"));
            event.setSummary(StringUtil.limit(message, 500));
            event.setStatus("FAILED");
            event.setAiCalled(false);
            event.setFileCount(0);
            eventService.publish(event);
        } catch (Exception e) {
            System.err.println("实时错误事件发布失败：" + e.getMessage());
        }
    }

    private RealtimeEventDTO base(ConversationContext context, String type, String direction) {
        RealtimeEventDTO event = new RealtimeEventDTO();
        event.setTraceId(context.getTraceId());
        event.setEventType(type);
        event.setChatType(context.getChatType());
        event.setRoomName(context.getRoomName());
        event.setContactName(context.getContactName());
        event.setSenderName(displaySender(context));
        event.setDirection(direction);
        event.setStatus("SUCCESS");
        return event;
    }

    private String inboundTitle(ConversationContext context) {
        if ("room".equalsIgnoreCase(context.getChatType())) {
            return "群聊【" + displayRoom(context) + "】里，" + displaySender(context) + " 发来消息";
        }
        return "私聊【" + displayContact(context) + "】发来消息";
    }

    private String commandSummary(ConversationContext context, String command) {
        String tail = command.startsWith("/总结") ? "，进入总结流程，开始读取当前上下文" : "，不调用 AI";
        if ("room".equalsIgnoreCase(context.getChatType())) {
            return displaySender(context) + " 在群聊【" + displayRoom(context) + "】使用了 " + command + tail;
        }
        return displaySender(context) + " 在私聊【" + displayContact(context) + "】使用了 " + command + tail;
    }

    private String displaySender(ConversationContext context) {
        return StringUtil.firstNotBlank(context.getSenderName(), "未知成员");
    }

    private String displayRoom(ConversationContext context) {
        return StringUtil.firstNotBlank(context.getRoomName(), context.getRawRoomName(), "未知群聊");
    }

    private String displayContact(ConversationContext context) {
        return StringUtil.firstNotBlank(context.getContactName(), context.getSenderName(), "未知联系人");
    }

    private String firstLine(String text) {
        String value = StringUtil.trimToEmpty(text);
        int index = value.indexOf('\n');
        if (index >= 0) {
            return value.substring(0, index).trim();
        }
        return value;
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
