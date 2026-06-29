package com.yuno.aichat.memory;

import com.yuno.aichat.common.StringUtil;
import com.yuno.aichat.conversation.ConversationContext;
import com.yuno.aichat.domain.ChatMessageRecord;
import com.yuno.aichat.repository.ChatMessageRepository;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class SummaryContextResolver {
    private final ChatMessageRepository chatMessageRepository;
    private final ContextFormatter formatter;

    public SummaryContextResolver(ChatMessageRepository chatMessageRepository, ContextFormatter formatter) {
        this.chatMessageRepository = chatMessageRepository;
        this.formatter = formatter;
    }

    public SummaryContext resolve(ConversationContext context, String commandText) {
        boolean currentPersonOnly = "room".equals(context.getChatType()) && StringUtil.trimToEmpty(commandText).contains("这个人");
        List<ChatMessageRecord> records;
        String title;
        String rangeType = "recent";
        if ("private".equals(context.getChatType())) {
            records = chatMessageRepository.recentPrivate(context.getContactStableKey(), context.getContactName(), 300);
            title = "私聊【" + context.getContactName() + "】的最近聊天记录";
        } else if (currentPersonOnly) {
            records = chatMessageRepository.recentRoomMemberByIdentity(context.getRoomName(), context.getSenderIdentityId(), context.getSenderName(), 300);
            title = "群聊【" + context.getRoomName() + "】里【" + context.getSenderName() + "】的最近发言记录";
            rangeType = "current_person";
        } else {
            records = chatMessageRepository.recentRoom(context.getRoomStableKey(), context.getRoomName(), 300);
            title = "群聊【" + context.getRoomName() + "】的最近聊天记录";
        }
        if (StringUtil.trimToEmpty(commandText).contains("今天")) {
            rangeType = "today";
        }
        String formatted = formatter.formatForSummary(records, 24000);
        SummaryContext summaryContext = new SummaryContext();
        summaryContext.setRangeType(rangeType);
        summaryContext.setMessageCount(records == null ? 0 : records.size());
        summaryContext.setPrompt(buildPrompt(title, formatted));
        if (records != null && !records.isEmpty()) {
            summaryContext.setStartMessageId(records.get(0).getId());
            summaryContext.setEndMessageId(records.get(records.size() - 1).getId());
        }
        return summaryContext;
    }

    private String buildPrompt(String title, String formatted) {
        return "你要总结的是" + title + "。\n"
                + "不要跨群，不要编造没出现的内容。下面是按时间顺序排列的聊天记录：\n\n"
                + formatted
                + "\n请输出：\n"
                + "1. 主要话题\n"
                + "2. 参与者分别说了什么\n"
                + "3. 有哪些待办或结论\n"
                + "4. 简短总结";
    }

    public static class SummaryContext {
        private String prompt;
        private String rangeType;
        private int messageCount;
        private Long startMessageId;
        private Long endMessageId;

        public String getPrompt() { return prompt; }
        public void setPrompt(String prompt) { this.prompt = prompt; }
        public String getRangeType() { return rangeType; }
        public void setRangeType(String rangeType) { this.rangeType = rangeType; }
        public int getMessageCount() { return messageCount; }
        public void setMessageCount(int messageCount) { this.messageCount = messageCount; }
        public Long getStartMessageId() { return startMessageId; }
        public void setStartMessageId(Long startMessageId) { this.startMessageId = startMessageId; }
        public Long getEndMessageId() { return endMessageId; }
        public void setEndMessageId(Long endMessageId) { this.endMessageId = endMessageId; }
    }
}
