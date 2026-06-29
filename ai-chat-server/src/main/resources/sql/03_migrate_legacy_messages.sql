-- 可重复执行的旧聊天记录迁移补充脚本
-- 先执行 00_rebuild_database.sql 和 01_seed_data.sql，再执行本文件，可利用 bot_room.alias_names 标准化群名。
SET NAMES utf8mb4;

SET @legacy_backup_exists := (
    SELECT COUNT(*)
    FROM information_schema.tables
    WHERE table_schema = DATABASE()
      AND table_name = 'bot_chat_message_legacy_backup'
);

SET @standardize_room_sql := IF(@legacy_backup_exists > 0,
'UPDATE bot_message m
 LEFT JOIN bot_room r
   ON m.raw_room_name = r.room_name
   OR FIND_IN_SET(m.raw_room_name, r.alias_names) > 0
 SET m.room_id = r.id,
     m.room_name = IFNULL(r.room_name, m.room_name),
     m.room_key = IFNULL(r.room_key, m.room_key)
 WHERE m.chat_type = ''room''',
'SELECT 1 AS no_legacy_room_standardize');
PREPARE stmt FROM @standardize_room_sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

INSERT INTO bot_identity (identity_type, identity_key, display_name, room_name, last_seen_wx_id, name_source, unresolved, observed_count, first_seen_time, last_seen_time)
SELECT 'ROOM_MEMBER',
       IF(sender_key IS NULL OR sender_key = '', CONCAT('room_member:', room_name, ':', IFNULL(sender_name, '未知成员')), sender_key) AS migrated_identity_key,
       IFNULL(NULLIF(sender_name, ''), '未知成员_legacy') AS migrated_display_name,
       room_name,
       sender_wx_id_last_seen,
       IFNULL(sender_name_source, 'legacy_migrate') AS migrated_name_source,
       IF(sender_name LIKE '未知成员_%', 1, 0) AS migrated_unresolved,
       COUNT(*),
       MIN(create_time),
       MAX(create_time)
FROM bot_message
WHERE chat_type = 'room'
  AND direction = 'in'
GROUP BY migrated_identity_key, migrated_display_name, room_name, sender_wx_id_last_seen, migrated_name_source, migrated_unresolved
ON DUPLICATE KEY UPDATE observed_count = observed_count + VALUES(observed_count), last_seen_time = GREATEST(last_seen_time, VALUES(last_seen_time));

UPDATE bot_message m
JOIN bot_identity i ON i.identity_key = m.sender_key
SET m.sender_identity_id = i.id
WHERE m.direction = 'in'
  AND m.sender_identity_id IS NULL;

UPDATE bot_message m
JOIN bot_identity i ON i.identity_key = 'bot:self'
SET m.sender_identity_id = i.id,
    m.sender_name = '机器人',
    m.sender_key = 'bot:self'
WHERE m.direction = 'out'
  AND m.role = 'assistant';
