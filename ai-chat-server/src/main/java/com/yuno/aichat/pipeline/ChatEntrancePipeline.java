package com.yuno.aichat.pipeline;

import com.yuno.aichat.command.CommandResult;
import com.yuno.aichat.command.CommandRouter;
import com.yuno.aichat.common.StringUtil;
import com.yuno.aichat.conversation.ConversationContext;
import com.yuno.aichat.conversation.ConversationResolver;
import com.yuno.aichat.dto.ChatEntranceRequest;
import com.yuno.aichat.dto.ChatEntranceResponse;
import com.yuno.aichat.llm.DeepSeekClient;
import com.yuno.aichat.llm.LlmMessage;
import com.yuno.aichat.llm.LlmResult;
import com.yuno.aichat.memory.MemoryContext;
import com.yuno.aichat.memory.MemoryResolver;
import com.yuno.aichat.persona.PersonaCommandSessionService;
import com.yuno.aichat.persona.PersonaResolver;
import com.yuno.aichat.persona.ResolvedPersona;
import com.yuno.aichat.realtime.RealtimeEventPublisher;
import com.yuno.aichat.reply.PromptBuilder;
import com.yuno.aichat.reply.ReplyDecision;
import com.yuno.aichat.reply.ReplyDecisionEngine;
import com.yuno.aichat.reply.ReplyPostProcessor;
import com.yuno.aichat.repository.ChatMessageRepository;
import com.yuno.aichat.repository.LlmCallLogRepository;
import com.yuno.aichat.sticker.MediaResolver;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ChatEntrancePipeline {
    private final MessageNormalizer normalizer;
    private final ConversationResolver conversationResolver;
    private final MessageRecorder messageRecorder;
    private final ResponseRecorder responseRecorder;
    private final PersonaCommandSessionService personaCommandSessionService;
    private final CommandRouter commandRouter;
    private final ReplyDecisionEngine replyDecisionEngine;
    private final PersonaResolver personaResolver;
    private final MemoryResolver memoryResolver;
    private final PromptBuilder promptBuilder;
    private final DeepSeekClient deepSeekClient;
    private final ReplyPostProcessor replyPostProcessor;
    private final MediaResolver mediaResolver;
    private final ChatMessageRepository chatMessageRepository;
    private final LlmCallLogRepository llmCallLogRepository;
    private final RealtimeEventPublisher realtimeEventPublisher;

    public ChatEntrancePipeline(MessageNormalizer normalizer,
                                ConversationResolver conversationResolver,
                                MessageRecorder messageRecorder,
                                ResponseRecorder responseRecorder,
                                PersonaCommandSessionService personaCommandSessionService,
                                CommandRouter commandRouter,
                                ReplyDecisionEngine replyDecisionEngine,
                                PersonaResolver personaResolver,
                                MemoryResolver memoryResolver,
                                PromptBuilder promptBuilder,
                                DeepSeekClient deepSeekClient,
                                ReplyPostProcessor replyPostProcessor,
                                MediaResolver mediaResolver,
                                ChatMessageRepository chatMessageRepository,
                                LlmCallLogRepository llmCallLogRepository,
                                RealtimeEventPublisher realtimeEventPublisher) {
        this.normalizer = normalizer;
        this.conversationResolver = conversationResolver;
        this.messageRecorder = messageRecorder;
        this.responseRecorder = responseRecorder;
        this.personaCommandSessionService = personaCommandSessionService;
        this.commandRouter = commandRouter;
        this.replyDecisionEngine = replyDecisionEngine;
        this.personaResolver = personaResolver;
        this.memoryResolver = memoryResolver;
        this.promptBuilder = promptBuilder;
        this.deepSeekClient = deepSeekClient;
        this.replyPostProcessor = replyPostProcessor;
        this.mediaResolver = mediaResolver;
        this.chatMessageRepository = chatMessageRepository;
        this.llmCallLogRepository = llmCallLogRepository;
        this.realtimeEventPublisher = realtimeEventPublisher;
    }

    public ChatEntranceResponse handle(ChatEntranceRequest rawRequest) {
        String traceId = StringUtil.traceId();
        ChatEntranceRequest request = normalizer.normalize(rawRequest);
        ConversationContext context = conversationResolver.resolve(request, traceId);
        Long inboundId = messageRecorder.recordInbound(context);

        if (Boolean.TRUE.equals(request.getFromSelf())) {
            chatMessageRepository.updateDecision(inboundId, false, "from_self", null);
            ChatEntranceResponse response = ChatEntranceResponse.none("from_self");
            response.setTraceId(traceId);
            return response;
        }

        CommandResult personaApplyResult = personaCommandSessionService.consumeNextMessage(context);
        if (personaApplyResult != null && personaApplyResult.isHandled()) {
            chatMessageRepository.updateDecision(inboundId, true, personaApplyResult.getReplyReason(), personaApplyResult.getCommandName());
            String reply = replyPostProcessor.clean(personaApplyResult.getReply());
            responseRecorder.recordOutbound(context, reply, personaApplyResult.getReplyReason(), personaApplyResult.getCommandName(), false, "text", 0);
            ChatEntranceResponse response = ChatEntranceResponse.text(reply, personaApplyResult.getReplyReason());
            response.setTraceId(traceId);
            return response;
        }

        CommandResult commandResult = commandRouter.route(context);
        if (commandResult.isHandled()) {
            chatMessageRepository.updateDecision(inboundId, true, commandResult.getReplyReason(), commandResult.getCommandName());
            String reply = replyPostProcessor.clean(commandResult.getReply());
            ChatEntranceResponse response = new ChatEntranceResponse();
            response.setNeedReply(true);
            response.setReplyType(StringUtil.isBlank(commandResult.getReplyType()) ? "text" : commandResult.getReplyType());
            response.setReply(reply.length() == 0 ? null : reply);
            response.setFiles(commandResult.getFiles());
            response.setReplyReason(commandResult.getReplyReason());
            response.setTraceId(traceId);
            responseRecorder.recordOutbound(context, outboundRecordText(reply, commandResult), commandResult.getReplyReason(), commandResult.getCommandName(), false, response.getReplyType(), fileCount(response));
            realtimeEventPublisher.publishFiles(context, response);
            return response;
        }

        ReplyDecision decision = replyDecisionEngine.decide(context);
        chatMessageRepository.updateDecision(inboundId, decision.isNeedReply(), decision.getReason(), null);
        if (!decision.isNeedReply()) {
            ChatEntranceResponse response = ChatEntranceResponse.none(decision.getReason());
            response.setTraceId(traceId);
            return response;
        }

        ResolvedPersona persona = personaResolver.resolve(context);
        MemoryContext memory = memoryResolver.resolve(context, persona.getContextLimit());
        List<LlmMessage> messages = promptBuilder.build(context, persona, memory);
        LlmResult llmResult = deepSeekClient.chat(persona.getModelKey(), messages);
        llmCallLogRepository.insert(inboundId, context, llmResult);
        if (!"success".equalsIgnoreCase(StringUtil.trimToEmpty(llmResult.getStatus()))) {
            realtimeEventPublisher.publishError(context, "DeepSeek 调用失败", StringUtil.firstNotBlank(llmResult.getErrorMessage(), "模型调用返回失败状态"));
        }

        String cleanedReply = replyPostProcessor.clean(llmResult.getReply());
        ChatEntranceResponse response = mediaResolver.buildResponse(context, cleanedReply, decision.getReason());
        response.setTraceId(traceId);
        responseRecorder.recordOutbound(context, response.getReply() == null ? "" : response.getReply(), decision.getReason(), null, true, response.getReplyType(), fileCount(response));
        realtimeEventPublisher.publishFiles(context, response);
        System.out.println("入口处理完成：traceId=" + traceId
                + ", needReply=true, replyType=" + response.getReplyType()
                + ", replyLength=" + StringUtil.length(response.getReply())
                + ", reason=" + decision.getReason());
        return response;
    }

    private String outboundRecordText(String reply, CommandResult commandResult) {
        if (StringUtil.isNotBlank(reply)) {
            return reply;
        }
        if (commandResult.getFiles() == null || commandResult.getFiles().isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder("发送文件：");
        for (int i = 0; i < commandResult.getFiles().size(); i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(commandResult.getFiles().get(i).getFileName());
        }
        return sb.toString();
    }

    private int fileCount(ChatEntranceResponse response) {
        return response.getFiles() == null ? 0 : response.getFiles().size();
    }
}
