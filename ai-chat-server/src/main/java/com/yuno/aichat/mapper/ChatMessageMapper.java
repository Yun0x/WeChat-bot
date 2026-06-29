package com.yuno.aichat.mapper;

import com.yuno.aichat.domain.ChatMessageRecord;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface ChatMessageMapper {

    int insert(ChatMessageRecord record);

    int updateDecision(@Param("id") Long id, @Param("needReply") Integer needReply,
                       @Param("replyReason") String replyReason, @Param("commandName") String commandName);

    List<ChatMessageRecord> recentPrivate(@Param("contactStableKey") String contactStableKey,
                                          @Param("contactName") String contactName,
                                          @Param("limit") int limit);

    List<ChatMessageRecord> allPrivateBefore(@Param("contactStableKey") String contactStableKey,
                                             @Param("contactName") String contactName,
                                             @Param("beforeId") Long beforeId);

    List<ChatMessageRecord> recentRoom(@Param("roomStableKey") String roomStableKey,
                                       @Param("roomName") String roomName,
                                       @Param("limit") int limit);

    List<ChatMessageRecord> allRoomBefore(@Param("roomStableKey") String roomStableKey,
                                          @Param("roomName") String roomName,
                                          @Param("beforeId") Long beforeId);

    List<ChatMessageRecord> recentRoomMember(@Param("roomName") String roomName,
                                             @Param("senderName") String senderName,
                                             @Param("senderWxId") String senderWxId,
                                             @Param("limit") int limit);

    List<ChatMessageRecord> recentRoomMemberByWxId(@Param("roomName") String roomName,
                                                   @Param("senderWxId") String senderWxId,
                                                   @Param("limit") int limit);

    List<ChatMessageRecord> recentRoomMemberByIdentity(@Param("roomName") String roomName,
                                                       @Param("senderIdentityId") Long senderIdentityId,
                                                       @Param("limit") int limit);

    boolean hasRecentRoomReply(@Param("roomStableKey") String roomStableKey,
                               @Param("roomName") String roomName,
                               @Param("seconds") int seconds);

    boolean hasRecentSenderReply(@Param("roomStableKey") String roomStableKey,
                                 @Param("roomName") String roomName,
                                 @Param("senderStableKey") String senderStableKey,
                                 @Param("senderName") String senderName,
                                 @Param("seconds") int seconds);

    int replyCountLastHour(@Param("roomStableKey") String roomStableKey,
                           @Param("roomName") String roomName);

    ChatMessageRecord selectInboundByTraceId(@Param("traceId") String traceId);
}
