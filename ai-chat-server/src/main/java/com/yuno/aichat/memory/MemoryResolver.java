package com.yuno.aichat.memory;

import com.yuno.aichat.common.StringUtil;
import com.yuno.aichat.conversation.ConversationContext;
import com.yuno.aichat.domain.ChatMessageRecord;
import com.yuno.aichat.repository.ChatMessageRepository;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class MemoryResolver {
    private final ChatMessageRepository chatMessageRepository;

    public MemoryResolver(ChatMessageRepository chatMessageRepository) {
        this.chatMessageRepository = chatMessageRepository;
    }

    public MemoryContext resolve(ConversationContext context, int limit) {
        MemoryContext memory = new MemoryContext();
        if ("private".equals(context.getChatType())) {
            List<ChatMessageRecord> privateMessages = chatMessageRepository.recentPrivate(context.getContactStableKey(), context.getContactName(), safeLimit(limit, 50));
            memory.setPersonalContext(formatPrivate(privateMessages));
            memory.setPersonalCount(privateMessages.size());
            memory.setGroupContext("");
            memory.setGroupCount(0);
            System.out.println("上下文选择：chatType=private, contactName=" + context.getContactName()
                    + ", personalCount=" + privateMessages.size());
            return memory;
        }

        List<ChatMessageRecord> roomMessages = chatMessageRepository.recentRoom(context.getRoomStableKey(), context.getRoomName(), 16);
        List<ChatMessageRecord> memberMessages = chatMessageRepository.recentRoomMember(context.getRoomName(), context.getSenderName(),
                context.getRequest().getSenderId(), safeLimit(limit, 50));
        memory.setGroupContext(formatRoom(roomMessages));
        memory.setPersonalContext(formatMember(memberMessages, context.getSenderName()));
        memory.setGroupCount(roomMessages.size());
        memory.setPersonalCount(memberMessages.size());
        System.out.println("上下文选择：chatType=room, roomName=" + context.getRoomName()
                + ", senderName=" + context.getSenderName()
                + ", senderId=" + context.getRequest().getSenderId()
                + ", groupCount=" + roomMessages.size()
                + ", memberCount=" + memberMessages.size());
        return memory;
    }

    private int safeLimit(Integer limit, int defaultLimit) {
        if (limit == null || limit <= 0) {
            return defaultLimit;
        }
        return Math.min(limit, 80);
    }

    private String formatPrivate(List<ChatMessageRecord> records) {
        StringBuilder sb = new StringBuilder();
        for (ChatMessageRecord record : records) {
            String label = "assistant".equals(record.getRole()) ? "我" : "对方";
            appendLine(sb, label + "：" + StringUtil.limit(record.getContent(), 500), 9000);
        }
        return sb.toString();
    }

    private String formatRoom(List<ChatMessageRecord> records) {
        StringBuilder sb = new StringBuilder();
        for (ChatMessageRecord record : records) {
            String name = "assistant".equals(record.getRole())
                    ? "机器人"
                    : StringUtil.firstNotBlank(record.getSenderName(), "未知群友");
            appendLine(sb, name + "：" + StringUtil.limit(record.getContent(), 500), 4000);
        }
        return sb.toString();
    }

    private String formatMember(List<ChatMessageRecord> records, String currentSenderName) {
        StringBuilder sb = new StringBuilder();
        for (ChatMessageRecord record : records) {
            String label = "assistant".equals(record.getRole())
                    ? "机器人"
                    : StringUtil.firstNotBlank(record.getSenderName(), currentSenderName, "当前说话人");
            appendLine(sb, label + "：" + StringUtil.limit(record.getContent(), 500), 6000);
        }
        return sb.toString();
    }

    private void appendLine(StringBuilder sb, String line, int maxChars) {
        if (sb.length() >= maxChars) {
            return;
        }
        if (sb.length() + line.length() + 1 > maxChars) {
            line = StringUtil.limit(line, maxChars - sb.length() - 1);
        }
        sb.append(line).append('\n');
    }
}
