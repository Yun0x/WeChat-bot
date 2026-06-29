package com.yuno.aichat.conversation;

import com.yuno.aichat.common.StringUtil;
import com.yuno.aichat.configcenter.BotConfigCenter;
import com.yuno.aichat.configcenter.BotConfigSnapshot;
import com.yuno.aichat.domain.ContactConfig;
import com.yuno.aichat.domain.RoomConfig;
import com.yuno.aichat.domain.RoomMemberConfig;
import com.yuno.aichat.dto.ChatEntranceRequest;
import com.yuno.aichat.identity.IdentityKeyBuilder;
import com.yuno.aichat.identity.IdentityProfileService;
import com.yuno.aichat.repository.BotConfigRepository;
import org.springframework.stereotype.Component;

@Component
public class ConversationResolver {
    private final IdentityKeyBuilder keyBuilder;
    private final IdentityProfileService identityProfileService;
    private final BotConfigCenter configCenter;
    private final BotConfigRepository repository;

    public ConversationResolver(IdentityKeyBuilder keyBuilder, IdentityProfileService identityProfileService, BotConfigCenter configCenter, BotConfigRepository repository) {
        this.keyBuilder = keyBuilder;
        this.identityProfileService = identityProfileService;
        this.configCenter = configCenter;
        this.repository = repository;
    }

    public ConversationContext resolve(ChatEntranceRequest request, String traceId) {
        ConversationContext context = new ConversationContext();
        context.setTraceId(traceId);
        context.setRequest(request);
        context.setChatType("private".equals(request.getChatType()) ? "private" : "room");
        context.setContent(StringUtil.trimToEmpty(request.getContent()));

        BotConfigSnapshot snapshot = configCenter.getSnapshot();
        if ("private".equals(context.getChatType())) {
            resolvePrivate(request, context, snapshot);
        } else {
            resolveRoom(request, context, snapshot);
        }
        identityProfileService.observe(context);
        return context;
    }

    private void resolvePrivate(ChatEntranceRequest request, ConversationContext context, BotConfigSnapshot snapshot) {
        String stableKey = keyBuilder.contactStableKey(request);
        String contactName = keyBuilder.contactDisplayName(request);
        String source = keyBuilder.contactNameSource(request);
        context.setContactStableKey(stableKey);
        context.setContactName(contactName);
        context.setSenderName(contactName);
        context.setSenderStableKey(stableKey);
        context.setSenderNameSource(source);

        ContactConfig config = snapshot.contact(stableKey);
        if (config == null) {
            repository.autoCreatePrivate(stableKey, contactName, request.getContactAlias(), request.getContactId());
            config = repository.findContactByStableKey(stableKey);
            System.out.println("自动创建私聊配置：contactName=" + contactName + ", stableKey=" + stableKey);
        }
        context.setContactConfig(config);
    }

    private void resolveRoom(ChatEntranceRequest request, ConversationContext context, BotConfigSnapshot snapshot) {
        String observedRoomName = StringUtil.firstNotBlank(request.getRoomName(), "未知群_" + keyBuilder.shortHash(request.getRoomId()));
        context.setRawRoomName(observedRoomName);
        request.setRoomName(observedRoomName);
        String observedRoomStableKey = keyBuilder.roomStableKey(request);
        RoomConfig roomConfig = snapshot.roomByStableKeyOrAlias(observedRoomStableKey, observedRoomName);

        String roomName = roomConfig == null ? observedRoomName : roomConfig.getRoomName();
        request.setRoomName(roomName);
        String roomStableKey = roomConfig == null ? keyBuilder.roomStableKey(request) : roomConfig.getStableKey();
        String senderName = keyBuilder.senderDisplayName(request);
        String memberStableKey = keyBuilder.roomMemberStableKey(request);
        String source = keyBuilder.senderNameSource(request);

        context.setRoomName(roomName);
        context.setRoomStableKey(roomStableKey);
        context.setSenderName(senderName);
        context.setSenderStableKey(memberStableKey);
        context.setSenderNameSource(source);

        if ("fallback_id".equals(source)) {
            System.out.println("群成员身份解析：roomName=" + roomName
                    + ", senderId=" + request.getSenderId()
                    + ", displayName=" + senderName
                    + ", source=" + source
                    + ", stableKey=" + memberStableKey
                    + ", unresolved=true");
        } else {
            System.out.println("群成员身份解析：roomName=" + roomName
                    + ", senderId=" + request.getSenderId()
                    + ", displayName=" + senderName
                    + ", source=" + source
                    + ", stableKey=" + memberStableKey);
        }

        if (roomConfig == null) {
            repository.autoCreateRoom(roomStableKey, roomName, request.getRoomId());
            roomConfig = repository.findRoomByStableKey(roomStableKey);
            System.out.println("自动创建群配置：roomName=" + roomName + ", aiEnabled=0");
        } else if (!observedRoomName.equals(roomName)) {
            System.out.println("群名别名命中：observedRoomName=" + observedRoomName
                    + ", canonicalRoomName=" + roomName
                    + ", stableKey=" + roomStableKey);
        }
        context.setRoomConfig(roomConfig);

        RoomMemberConfig memberConfig = snapshot.roomMember(memberStableKey);
        if (memberConfig == null) {
            repository.autoCreateRoomMember(memberStableKey, roomName, senderName,
                    StringUtil.firstNotBlank(request.getRoomAlias(), request.getSenderAlias()), request.getSenderId());
            memberConfig = repository.findRoomMemberByStableKey(memberStableKey);
        }
        context.setRoomMemberConfig(memberConfig);
    }
}
