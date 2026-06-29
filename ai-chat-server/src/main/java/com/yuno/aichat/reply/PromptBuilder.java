package com.yuno.aichat.reply;

import com.yuno.aichat.conversation.ConversationContext;
import com.yuno.aichat.llm.LlmMessage;
import com.yuno.aichat.memory.MemoryContext;
import com.yuno.aichat.persona.ResolvedPersona;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class PromptBuilder {
    public List<LlmMessage> build(ConversationContext context, ResolvedPersona persona, MemoryContext memory) {
        List<LlmMessage> messages = new ArrayList<LlmMessage>();
        messages.add(new LlmMessage("system", buildSystem(persona)));

        StringBuilder user = new StringBuilder();
        if ("room".equals(context.getChatType())) {
            user.append("当前群：").append(context.getRoomName()).append('\n');
            user.append("当前说话人：").append(context.getSenderName()).append('\n');
            if (memory.getGroupContext() != null && memory.getGroupContext().length() > 0) {
                user.append("\n[当前群最近聊天]\n").append(memory.getGroupContext());
            }
            if (memory.getPersonalContext() != null && memory.getPersonalContext().length() > 0) {
                user.append("\n[当前说话人的最近记录]\n").append(memory.getPersonalContext());
            }
        } else {
            user.append("当前私聊联系人：").append(context.getContactName()).append('\n');
            if (memory.getPersonalContext() != null && memory.getPersonalContext().length() > 0) {
                user.append("\n[私聊最近记忆]\n").append(memory.getPersonalContext());
            }
        }
        user.append("\n[本轮消息]\n").append(context.getContent());
        messages.add(new LlmMessage("user", user.toString()));
        return messages;
    }

    private String buildSystem(ResolvedPersona persona) {
        StringBuilder sb = new StringBuilder();
        sb.append(persona.getContent()).append("\n\n");
        sb.append("身份问答规则：如果用户问“你是谁”“你是什么”“你是谁做的”“你是什么模型”“你是不是 AI”“你是不是机器人”，优先按角色身份回答。你是 lachesism 创造的微信聊天助手，可以承认自己有 AI 能力，但不要主动报具体模型名。\n\n");
        sb.append("安全边界：世界观、契约、真实伤害、汲取生命力、治疗残片等表达只作为游戏化设定和群聊玩梗。不要提供现实攻击、违法、威胁、骚扰、武器、伤害他人或规避执法的具体建议。\n\n");
        sb.append("回复自然度规则：你要像正常微信聊天，不要像小作文。普通闲聊尽量 5 到 30 个字。不要频繁使用颜文字、波浪号、重复语气词、动作描写或括号心理描写。技术问题可以稍微详细，但先给结论。\n\n");
        sb.append("表情包规则：你可以在特别适合的时候，在回复末尾附加一个表情标记，例如 [sticker:hug]、[sticker:stare]、[sticker:unhappy]。不要频繁使用。普通闲聊可以偶尔使用；技术解释、总结、严肃问题不要使用。如果不确定，就不要加。");
        return sb.toString();
    }
}
