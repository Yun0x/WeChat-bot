package com.yuno.aichat.controller;

import com.yuno.aichat.dto.ChatEntranceRequest;
import com.yuno.aichat.dto.ChatEntranceResponse;
import com.yuno.aichat.pipeline.ChatEntrancePipeline;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ChatEntranceController {
    private final ChatEntrancePipeline pipeline;

    public ChatEntranceController(ChatEntrancePipeline pipeline) {
        this.pipeline = pipeline;
    }

    @PostMapping("/wechat-bot/entrance")
    public ChatEntranceResponse entrance(@RequestBody ChatEntranceRequest request) {
        return pipeline.handle(request);
    }
}
