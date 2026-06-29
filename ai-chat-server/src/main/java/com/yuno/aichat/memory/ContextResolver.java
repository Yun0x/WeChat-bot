package com.yuno.aichat.memory;

import com.yuno.aichat.conversation.ConversationContext;
import org.springframework.stereotype.Component;

@Component
public class ContextResolver {
    private final MemoryResolver memoryResolver;

    public ContextResolver(MemoryResolver memoryResolver) {
        this.memoryResolver = memoryResolver;
    }

    public MemoryContext recentChatContext(ConversationContext context, int limit) {
        return memoryResolver.resolve(context, limit);
    }
}
