-- 微信机器人新后端验收检查 SQL
SET NAMES utf8mb4;

SELECT COUNT(*) AS unknown_identity_count
FROM bot_identity
WHERE unresolved = 1;

SELECT COUNT(*) AS empty_sender_count
FROM bot_message
WHERE chat_type = 'room'
  AND direction = 'in'
  AND (sender_name IS NULL OR sender_name = '');

SELECT COUNT(*) AS empty_sender_key_count
FROM bot_message
WHERE direction = 'in'
  AND (sender_key IS NULL OR sender_key = '');

SELECT room_name, raw_room_name, COUNT(*) AS cnt
FROM bot_message
WHERE chat_type = 'room'
GROUP BY room_name, raw_room_name
ORDER BY cnt DESC;

SELECT persona_type, persona_scope, target_id, target_name, enabled, priority, COUNT(*) AS cnt
FROM bot_persona
GROUP BY persona_type, persona_scope, target_id, target_name, enabled, priority
ORDER BY persona_type, persona_scope, priority;

SET @legacy_backup_exists := (
    SELECT COUNT(*)
    FROM information_schema.tables
    WHERE table_schema = DATABASE()
      AND table_name = 'bot_chat_message_legacy_backup'
);
SET @legacy_count_sql := IF(
    @legacy_backup_exists > 0,
    'SELECT (SELECT COUNT(*) FROM bot_chat_message_legacy_backup) AS legacy_backup_count, (SELECT COUNT(*) FROM bot_message) AS new_message_count',
    'SELECT 0 AS legacy_backup_count, (SELECT COUNT(*) FROM bot_message) AS new_message_count'
);
PREPARE stmt FROM @legacy_count_sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SELECT COUNT(*) AS message_without_identity_count
FROM bot_message
WHERE direction = 'in'
  AND sender_identity_id IS NULL;

SELECT COUNT(*) AS realtime_event_count
FROM bot_realtime_event;

SELECT display_name, room_name, last_seen_wx_id, unresolved, observed_count, name_source, last_seen_time
FROM bot_identity
WHERE unresolved = 1
ORDER BY last_seen_time DESC;

SELECT reply_policy, COUNT(*) AS room_count
FROM bot_room
GROUP BY reply_policy;
