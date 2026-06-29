package com.yuno.aichat.reply;

import com.yuno.aichat.common.StringUtil;
import com.yuno.aichat.configcenter.BotConfigCenter;
import com.yuno.aichat.conversation.ConversationContext;
import com.yuno.aichat.domain.RoomConfig;
import com.yuno.aichat.repository.ChatMessageRepository;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Random;

@Component
public class ReplyDecisionEngine {
    private final ChatMessageRepository chatMessageRepository;
    private final BotConfigCenter configCenter;
    private final Random random = new Random();

    public ReplyDecisionEngine(ChatMessageRepository chatMessageRepository, BotConfigCenter configCenter) {
        this.chatMessageRepository = chatMessageRepository;
        this.configCenter = configCenter;
    }

    public ReplyDecision decide(ConversationContext context) {
        if (!"text".equals(context.getRequest().getMessageType())) {
            return ReplyDecision.no("non_text");
        }
        if ("private".equals(context.getChatType())) {
            return ReplyDecision.yes("private_always_reply");
        }

        RoomConfig room = context.getRoomConfig();
        if (room == null || room.getEnabled() == null || room.getEnabled() != 1 || room.getAiEnabled() == null || room.getAiEnabled() != 1) {
            return ReplyDecision.no("room_disabled");
        }
        if (room.getMaxReplyPerHour() != null && chatMessageRepository.replyCountLastHour(context.getRoomStableKey(), context.getRoomName()) >= room.getMaxReplyPerHour()) {
            return ReplyDecision.no("room_hour_limit");
        }
        if (room.getCooldownSeconds() != null && room.getCooldownSeconds() > 0
                && chatMessageRepository.hasRecentRoomReply(context.getRoomStableKey(), context.getRoomName(), room.getCooldownSeconds())) {
            return ReplyDecision.no("room_cooldown");
        }
        if (room.getUserCooldownSeconds() != null && room.getUserCooldownSeconds() > 0
                && chatMessageRepository.hasRecentSenderReply(context.getRoomStableKey(), context.getRoomName(), context.getSenderStableKey(), context.getSenderName(), room.getUserCooldownSeconds())) {
            return ReplyDecision.no("user_cooldown");
        }

        String mode = StringUtil.isBlank(room.getReplyPolicy()) ? "SMART" : room.getReplyPolicy().toUpperCase();
        if ("MENTION_ONLY".equals(mode)) {
            return Boolean.TRUE.equals(context.getRequest().getAtBot()) ? ReplyDecision.yes("mention") : ReplyDecision.no("mention_only");
        }
        if ("ALWAYS".equals(mode)) {
            return probability(room, ReplyDecision.yes("always"));
        }

        if (Boolean.TRUE.equals(context.getRequest().getAtBot())) {
            return ReplyDecision.yes("mention");
        }
        if (room.getAllowNoMention() != null && room.getAllowNoMention() != 1) {
            return ReplyDecision.no("no_mention_disabled");
        }
        String content = context.getContent();
        if (containsBotName(content)) {
            return probability(room, ReplyDecision.yes("bot_name"));
        }
        if (looksLikeQuestion(content)) {
            return probability(room, ReplyDecision.yes("question"));
        }
        if (chatMessageRepository.hasRecentRoomReply(context.getRoomStableKey(), context.getRoomName(), 300) && looksLikeContinuation(content)) {
            return probability(room, ReplyDecision.yes("continuation"));
        }
        return ReplyDecision.no("cache_only");
    }

    private boolean containsBotName(String content) {
        String names = configCenter.getSnapshot().getGlobalConfig().getOrDefault("bot_names", "机器人,lachesism,小拉,小爱");
        String[] parts = names.split(",");
        for (String part : parts) {
            if (StringUtil.isNotBlank(part) && content.contains(part.trim())) {
                return true;
            }
        }
        return false;
    }

    private boolean looksLikeQuestion(String content) {
        String text = StringUtil.trimToEmpty(content);
        return text.contains("?") || text.contains("？") || text.contains("吗") || text.contains("么")
                || text.contains("怎么") || text.contains("为什么") || text.contains("谁") || text.contains("啥");
    }

    private boolean looksLikeContinuation(String content) {
        String text = StringUtil.trimToEmpty(content);
        return text.length() <= 80 || looksLikeQuestion(text);
    }

    private ReplyDecision probability(RoomConfig room, ReplyDecision decision) {
        BigDecimal probability = room.getReplyProbability();
        if (probability == null || probability.compareTo(BigDecimal.ONE) >= 0) {
            return decision;
        }
        return random.nextDouble() <= probability.doubleValue() ? decision : ReplyDecision.no("probability_skip");
    }
}
