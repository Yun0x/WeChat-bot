package com.yuno.aichat.mapper;

import com.yuno.aichat.realtime.RealtimeEventDTO;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

public interface RealtimeEventMapper {

    int insert(RealtimeEventDTO event);

    List<RealtimeEventDTO> recent(@Param("limit") int limit);

    Map<String, Object> stats();

    RealtimeEventDTO selectById(@Param("id") Long id);

    RealtimeEventDTO selectByTraceId(@Param("traceId") String traceId);

    int deleteOld(@Param("days") int days);

    int deleteExcess(@Param("keepCount") int keepCount);
}
