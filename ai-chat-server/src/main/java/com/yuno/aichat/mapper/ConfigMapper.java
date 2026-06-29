package com.yuno.aichat.mapper;

import com.yuno.aichat.domain.ContactConfig;
import com.yuno.aichat.domain.MediaAsset;
import com.yuno.aichat.domain.PersonaRecord;
import com.yuno.aichat.domain.RoomConfig;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

public interface ConfigMapper {

    // version
    Long selectVersionNo();
    int insertVersion(@Param("type") String type, @Param("desc") String desc);
    int incrementVersion(@Param("type") String type, @Param("desc") String desc);

    // global config
    List<Map<String, Object>> loadGlobalValues();
    Map<String, Object> selectGlobalByKey(@Param("configKey") String configKey);
    int insertGlobal(@Param("configKey") String configKey, @Param("configValue") String configValue,
                     @Param("valueType") String valueType, @Param("description") String description);
    int updateGlobal(@Param("configKey") String configKey, @Param("configValue") String configValue,
                     @Param("valueType") String valueType, @Param("description") String description);

    // persona
    List<PersonaRecord> loadPersonas();
    List<PersonaRecord> listPersonas();
    PersonaRecord selectPersonaByScopeTarget(@Param("scope") String scope, @Param("targetId") Long targetId);
    PersonaRecord selectPersonaById(@Param("id") Long id);
    int insertPersona(PersonaRecord persona);
    int updatePersona(PersonaRecord persona);
    int disablePersonaById(@Param("id") Long id);
    int disablePersonaByCode(@Param("personaCode") String personaCode);

    // contact
    List<ContactConfig> loadContacts();
    ContactConfig selectContactByKey(@Param("contactKey") String contactKey);
    int insertContact(ContactConfig config);
    int updateContact(ContactConfig config);

    // room
    List<RoomConfig> loadRooms();
    RoomConfig selectRoomByKey(@Param("roomKey") String roomKey);
    int insertRoom(RoomConfig config);
    int updateRoom(RoomConfig config);

    // media asset
    List<MediaAsset> loadMediaAssets();
    List<MediaAsset> listMediaAssets();
    int insertMediaAsset(MediaAsset asset);
    int updateMediaAsset(MediaAsset asset);
    int disableMediaAsset(@Param("assetKey") String assetKey);

    // options
    List<Map<String, Object>> roomOptions();
    List<Map<String, Object>> contactOptions();
    List<Map<String, Object>> identityOptions();
    List<Map<String, Object>> personaOptions();

    // dashboard
    Map<String, Object> dashboard();

    // room member config (read)
    List<com.yuno.aichat.domain.RoomMemberConfig> loadRoomMembers();
    com.yuno.aichat.domain.RoomMemberConfig selectRoomMemberByKey(@Param("identityKey") String identityKey);
}
