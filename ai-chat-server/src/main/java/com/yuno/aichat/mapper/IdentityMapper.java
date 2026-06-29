package com.yuno.aichat.mapper;

import com.yuno.aichat.entity.BotIdentity;
import org.apache.ibatis.annotations.Param;

public interface IdentityMapper {

    Long selectIdByIdentityKey(@Param("identityKey") String identityKey);

    BotIdentity selectByIdentityKey(@Param("identityKey") String identityKey);

    BotIdentity selectResolvedByRoomAndWxId(
            @Param("roomName") String roomName,
            @Param("wxId") String wxId
    );

    BotIdentity selectByRoomAndDisplayName(
            @Param("roomName") String roomName,
            @Param("displayName") String displayName
    );

    String selectLastKnownNameByWxId(
            @Param("identityType") String identityType,
            @Param("wxId") String wxId
    );

    String selectLastKnownNameByRoomAndWxId(
            @Param("roomName") String roomName,
            @Param("wxId") String wxId
    );

    int insertIdentity(BotIdentity identity);

    int updateIdentityObserved(BotIdentity identity);

    Long selectBotIdentityId();

    int insertBotIdentity();

    int updateBotIdentityObserved();

    int updateIdentityManualResolved(
            @Param("id") Long id,
            @Param("displayName") String displayName,
            @Param("identityKey") String identityKey,
            @Param("nameSource") String nameSource
    );

    int updateIdentityResolvedByWxId(
            @Param("identityType") String identityType,
            @Param("wxId") String wxId,
            @Param("displayName") String displayName,
            @Param("aliasName") String aliasName,
            @Param("nameSource") String nameSource,
            @Param("identityKey") String identityKey,
            @Param("roomName") String roomName
    );

    int updateIdentityResolvedByWxIdNoKey(
            @Param("identityType") String identityType,
            @Param("wxId") String wxId,
            @Param("displayName") String displayName,
            @Param("aliasName") String aliasName,
            @Param("nameSource") String nameSource,
            @Param("roomName") String roomName
    );

    int updateFallbackMessagesByWxId(
            @Param("roomName") String roomName,
            @Param("wxId") String wxId,
            @Param("displayName") String displayName,
            @Param("identityKey") String identityKey,
            @Param("identityId") Long identityId
    );

    int updateFallbackTriggerByWxId(
            @Param("roomName") String roomName,
            @Param("wxId") String wxId,
            @Param("displayName") String displayName,
            @Param("identityKey") String identityKey
    );

    boolean roomDisplayNameUsedByOtherWxId(
            @Param("roomName") String roomName,
            @Param("displayName") String displayName,
            @Param("wxId") String wxId
    );

    java.util.List<java.util.Map<String, Object>> listIdentityProfiles(
            @Param("roomName") String roomName,
            @Param("unresolvedOnly") Boolean unresolvedOnly
    );

    java.util.Map<String, Object> findById(@Param("id") Long id);

    int insertAutoCreateRoomMember(BotIdentity identity);
}
