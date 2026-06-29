package com.yuno.aichat.realtime;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class RealtimeEventService {
    private final RealtimeEventRepository repository;
    private final RealtimeSseEmitterManager emitterManager;

    public RealtimeEventService(RealtimeEventRepository repository, RealtimeSseEmitterManager emitterManager) {
        this.repository = repository;
        this.emitterManager = emitterManager;
    }

    public RealtimeEventDTO publish(RealtimeEventDTO event) {
        try {
            RealtimeEventDTO saved = repository.insert(event);
            emitterManager.publish(saved);
            return saved;
        } catch (Exception e) {
            System.err.println("实时事件写入失败：" + e.getMessage());
            return event;
        }
    }

    public List<RealtimeEventDTO> recent(int limit) {
        return repository.recent(limit);
    }

    public Map<String, Object> stats() {
        return repository.stats();
    }

    @Scheduled(fixedDelay = 3600000)
    public void cleanup() {
        try {
            repository.cleanup();
        } catch (Exception e) {
            System.err.println("实时事件清理失败：" + e.getMessage());
        }
    }
}
