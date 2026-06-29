package com.yuno.aichat.persona;

import com.yuno.aichat.common.StringUtil;
import com.yuno.aichat.configcenter.BotConfigCenter;
import com.yuno.aichat.configcenter.BotConfigSnapshot;
import com.yuno.aichat.conversation.ConversationContext;
import com.yuno.aichat.domain.ContactConfig;
import com.yuno.aichat.domain.PersonaRecord;
import com.yuno.aichat.domain.RoomConfig;
import org.springframework.stereotype.Component;

@Component
public class PersonaResolver {
    private final BotConfigCenter configCenter;

    public PersonaResolver(BotConfigCenter configCenter) {
        this.configCenter = configCenter;
    }

    public ResolvedPersona resolve(ConversationContext context) {
        BotConfigSnapshot snapshot = configCenter.getSnapshot();
        if ("private".equals(context.getChatType())) {
            return resolvePrivate(context, snapshot);
        }
        return resolveRoom(context, snapshot);
    }

    private ResolvedPersona resolvePrivate(ConversationContext context, BotConfigSnapshot snapshot) {
        ContactConfig contact = context.getContactConfig();
        PersonaRecord persona = null;
        String source = "PRIVATE_DEFAULT";
        if (contact != null && contact.getId() != null) {
            persona = snapshot.personaByScopeTarget("PRIVATE_CONTACT", String.valueOf(contact.getId()));
            if (persona != null) {
                source = "PRIVATE_CONTACT";
            }
        }
        if (persona == null) {
            persona = snapshot.personaByScopeTarget("PRIVATE_DEFAULT", "DEFAULT");
        }
        ResolvedPersona resolved = build(persona, source);
        resolved.setContextLimit(contact != null && contact.getContextLimit() != null ? contact.getContextLimit() : 50);
        logSelected(context, resolved, persona);
        return resolved;
    }

    private ResolvedPersona resolveRoom(ConversationContext context, BotConfigSnapshot snapshot) {
        PersonaRecord persona = null;
        String source = "ROOM_DEFAULT";
        if (context.getSenderIdentityId() != null) {
            persona = snapshot.personaByScopeTarget("ROOM_MEMBER", String.valueOf(context.getSenderIdentityId()));
            if (persona != null) {
                source = "ROOM_MEMBER";
            }
        }
        RoomConfig room = context.getRoomConfig();
        if (persona == null && room != null && room.getId() != null) {
            persona = snapshot.personaByScopeTarget("ROOM_SPECIFIC", String.valueOf(room.getId()));
            if (persona != null) {
                source = "ROOM_SPECIFIC";
            }
        }
        if (persona == null) {
            persona = snapshot.personaByScopeTarget("ROOM_DEFAULT", "DEFAULT");
        }
        ResolvedPersona resolved = build(persona, source);
        Integer roomLimit = room == null ? null : room.getContextLimit();
        resolved.setContextLimit(roomLimit != null ? roomLimit : 30);
        logSelected(context, resolved, persona);
        return resolved;
    }

    private ResolvedPersona build(PersonaRecord persona, String source) {
        ResolvedPersona resolved = new ResolvedPersona();
        if (persona == null) {
            resolved.setContent("你是 lachesism 创造的微信聊天助手。回答要自然、简洁、有分寸。");
            resolved.setSource("fallback");
        } else {
            resolved.setContent(persona.getContent());
            resolved.setPersonaCode(persona.getPersonaCode());
            resolved.setSource(source);
        }
        resolved.setModelKey(configCenter.getSnapshot().getGlobalConfig().getOrDefault("default_model_key", "deepseek-v4-flash"));
        return resolved;
    }

    private void logSelected(ConversationContext context, ResolvedPersona resolved, PersonaRecord persona) {
        System.out.println("人设选择：chatType=" + context.getChatType()
                + ", roomName=" + context.getRoomName()
                + ", contactName=" + context.getContactName()
                + ", senderIdentityId=" + context.getSenderIdentityId()
                + ", personaId=" + (persona == null ? null : persona.getId())
                + ", personaName=" + (persona == null ? null : persona.getPersonaName())
                + ", personaType=" + (persona == null ? null : persona.getPersonaType())
                + ", personaScope=" + (persona == null ? null : persona.getPersonaScope())
                + ", targetName=" + (persona == null ? null : persona.getTargetName())
                + ", source=" + resolved.getSource()
                + ", contentLength=" + StringUtil.length(resolved.getContent()));
    }
}
