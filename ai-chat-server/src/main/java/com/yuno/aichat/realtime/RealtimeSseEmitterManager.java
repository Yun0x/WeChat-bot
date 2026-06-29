package com.yuno.aichat.realtime;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

@Component
public class RealtimeSseEmitterManager {
    private static final long TIMEOUT_MILLIS = 30L * 60L * 1000L;
    private final List<SseEmitter> emitters = new CopyOnWriteArrayList<SseEmitter>();
    private final SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

    public SseEmitter connect(String token) {
        SseEmitter emitter = new SseEmitter(TIMEOUT_MILLIS);
        emitters.add(emitter);
        emitter.onCompletion(() -> emitters.remove(emitter));
        emitter.onTimeout(() -> emitters.remove(emitter));
        emitter.onError(error -> emitters.remove(emitter));
        send(emitter, "connected", connectedPayload());
        return emitter;
    }

    public void publish(RealtimeEventDTO event) {
        for (SseEmitter emitter : emitters) {
            send(emitter, "bot_event", event);
        }
    }

    @Scheduled(fixedDelay = 15000)
    public void heartbeat() {
        Map<String, Object> payload = new HashMap<String, Object>();
        payload.put("type", "heartbeat");
        payload.put("serverTime", now());
        for (SseEmitter emitter : emitters) {
            send(emitter, "heartbeat", payload);
        }
    }

    private Map<String, Object> connectedPayload() {
        Map<String, Object> payload = new HashMap<String, Object>();
        payload.put("type", "connected");
        payload.put("message", "实时记录已连接");
        payload.put("serverTime", now());
        return payload;
    }

    private String now() {
        return format.format(new java.util.Date());
    }

    private void send(SseEmitter emitter, String eventName, Object data) {
        try {
            emitter.send(SseEmitter.event().name(eventName).data(data));
        } catch (IOException | IllegalStateException e) {
            emitters.remove(emitter);
        }
    }
}
