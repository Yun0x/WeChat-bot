package com.yuno.aichat.controller;

import com.yuno.aichat.admin.AdminAuthService;
import com.yuno.aichat.common.ApiResult;
import com.yuno.aichat.realtime.RealtimeEventDTO;
import com.yuno.aichat.realtime.RealtimeEventService;
import com.yuno.aichat.realtime.RealtimeSseEmitterManager;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;

@RestController
public class RealtimeEventController {
    private final AdminAuthService authService;
    private final RealtimeEventService eventService;
    private final RealtimeSseEmitterManager emitterManager;

    public RealtimeEventController(AdminAuthService authService,
                                   RealtimeEventService eventService,
                                   RealtimeSseEmitterManager emitterManager) {
        this.authService = authService;
        this.eventService = eventService;
        this.emitterManager = emitterManager;
    }

    @GetMapping(value = "/api/admin/events/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@RequestParam(value = "token", required = false) String queryToken,
                             @RequestHeader(value = "X-Admin-Token", required = false) String headerToken) {
        String token = headerToken == null || headerToken.trim().length() == 0 ? queryToken : headerToken;
        if (!authService.valid(token)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return emitterManager.connect(token);
    }

    @GetMapping("/api/admin/events/recent")
    public ApiResult<List<RealtimeEventDTO>> recent(@RequestHeader(value = "X-Admin-Token", required = false) String token,
                                                    @RequestParam(value = "limit", required = false, defaultValue = "100") Integer limit) {
        if (!authService.valid(token)) return ApiResult.error(401, "未登录");
        int safeLimit = limit == null ? 100 : limit;
        return ApiResult.success(eventService.recent(safeLimit));
    }

    @GetMapping("/api/admin/events/stats")
    public ApiResult<Map<String, Object>> stats(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        if (!authService.valid(token)) return ApiResult.error(401, "未登录");
        return ApiResult.success(eventService.stats());
    }
}
