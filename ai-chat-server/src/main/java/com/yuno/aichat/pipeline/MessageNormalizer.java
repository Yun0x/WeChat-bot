package com.yuno.aichat.pipeline;

import com.yuno.aichat.common.StringUtil;
import com.yuno.aichat.dto.ChatEntranceRequest;
import org.springframework.stereotype.Component;

@Component
public class MessageNormalizer {
    public ChatEntranceRequest normalize(ChatEntranceRequest request) {
        if (request == null) {
            request = new ChatEntranceRequest();
        }
        request.setChatType("private".equals(request.getChatType()) ? "private" : "room");
        request.setMessageType(StringUtil.isBlank(request.getMessageType()) ? "text" : request.getMessageType());
        request.setContent(StringUtil.trimToEmpty(request.getContent()));
        request.setRawContent(StringUtil.isBlank(request.getRawContent()) ? request.getContent() : request.getRawContent());
        request.setAtBot(Boolean.TRUE.equals(request.getAtBot()));
        request.setFromSelf(Boolean.TRUE.equals(request.getFromSelf()));
        return request;
    }
}
