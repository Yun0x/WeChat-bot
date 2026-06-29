package com.yuno.aichat.realtime;

import com.yuno.aichat.mapper.RealtimeEventMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public class RealtimeEventRepository {
    private final RealtimeEventMapper mapper;

    public RealtimeEventRepository(RealtimeEventMapper mapper) {
        this.mapper = mapper;
    }

    public RealtimeEventDTO insert(RealtimeEventDTO event) {
        mapper.insert(event);
        return event;
    }

    public List<RealtimeEventDTO> recent(int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 300));
        return mapper.recent(safeLimit);
    }

    public Map<String, Object> stats() {
        return mapper.stats();
    }

    public RealtimeEventDTO selectById(Long id) {
        return mapper.selectById(id);
    }

    public RealtimeEventDTO selectByTraceId(String traceId) {
        return mapper.selectByTraceId(traceId);
    }

    public void cleanup() {
        mapper.deleteOld(7);
        mapper.deleteExcess(5000);
    }
}
