-- 微信机器人新后端示例数据
SET NAMES utf8mb4;

INSERT INTO bot_config_version (id, version_no, last_change_type, last_change_desc)
VALUES (1, 1, 'seed', '初始化配置')
ON DUPLICATE KEY UPDATE last_change_type = VALUES(last_change_type), last_change_desc = VALUES(last_change_desc);

INSERT INTO bot_global_config (config_key, config_value, value_type, description, enabled) VALUES
('default_model_key', 'deepseek-v4-flash', 'string', '默认DeepSeek模型key', 1),
('bot_names', '机器人,lachesism,小拉,小爱', 'string', '群聊SMART模式识别的机器人名称', 1)
ON DUPLICATE KEY UPDATE config_value = VALUES(config_value), enabled = VALUES(enabled);

INSERT INTO bot_room (
    room_name, room_key, alias_names, last_seen_room_id, enabled, ai_enabled, reply_policy, allow_no_mention,
    cooldown_seconds, member_cooldown_seconds, max_reply_per_hour, reply_probability, context_limit, member_context_limit, summary_enabled, sticker_enabled
) VALUES (
    '啊这', 'room:啊这', '阿这,啊这', NULL, 1, 1, 'SMART', 1, 8, 5, 30, 1.00, 30, 20, 1, 1
) ON DUPLICATE KEY UPDATE alias_names = VALUES(alias_names), ai_enabled = VALUES(ai_enabled), reply_policy = VALUES(reply_policy);

INSERT INTO bot_contact (
    contact_name, contact_key, alias_name, enabled, ai_enabled, context_limit, summary_enabled, sticker_enabled
) VALUES (
    '测试联系人', 'private:测试联系人', '测试联系人', 1, 1, 50, 1, 1
) ON DUPLICATE KEY UPDATE alias_name = VALUES(alias_name), ai_enabled = VALUES(ai_enabled);

INSERT INTO bot_identity (identity_type, identity_key, display_name, alias_name, room_name, last_seen_wx_id, name_source, unresolved, observed_count, first_seen_time, last_seen_time)
VALUES
('BOT', 'bot:self', '机器人', NULL, NULL, NULL, 'bot_self', 0, 0, NOW(), NOW()),
('ROOM_MEMBER', 'room_member:啊这:lachesism', 'lachesism', 'lachesism', '啊这', NULL, 'manual_admin', 0, 1, NOW(), NOW()),
('ROOM_MEMBER', 'room_member:啊这:专注倾听者', '专注倾听者', '专注倾听者', '啊这', NULL, 'manual_admin', 0, 1, NOW(), NOW()),
('PRIVATE_CONTACT', 'private:测试联系人', '测试联系人', '测试联系人', NULL, NULL, 'manual_admin', 0, 1, NOW(), NOW())
ON DUPLICATE KEY UPDATE display_name = VALUES(display_name), unresolved = 0;

INSERT INTO bot_persona (persona_code, persona_name, persona_type, persona_scope, target_id, target_name, content, enabled, priority)
VALUES
('persona_room_default', '默认群聊人设', 1, 'ROOM_DEFAULT', NULL, NULL, '你是一个自然参与群聊的微信助手。回复要像正常微信聊天，简洁、有分寸，不要小作文。', 1, 100),
('persona_private_default', '默认私聊人设', 2, 'PRIVATE_DEFAULT', NULL, NULL, '你是一个自然参与私聊的微信助手。回复真诚、简洁、有分寸。', 1, 100)
ON DUPLICATE KEY UPDATE content = VALUES(content), enabled = VALUES(enabled), priority = VALUES(priority);

INSERT INTO bot_persona (persona_code, persona_name, persona_type, persona_scope, target_id, target_name, content, enabled, priority)
SELECT 'persona_member_azhe_lachesism', '示例群成员人设 - lachesism', 1, 'ROOM_MEMBER', id, '啊这 / lachesism',
       '你正在和啊这群里的 lachesism 聊天。语气自然，少解释配置细节。', 1, 10
FROM bot_identity
WHERE identity_key = 'room_member:啊这:lachesism'
ON DUPLICATE KEY UPDATE target_id = VALUES(target_id), target_name = VALUES(target_name), content = VALUES(content), enabled = VALUES(enabled);

INSERT INTO bot_persona (persona_code, persona_name, persona_type, persona_scope, target_id, target_name, content, enabled, priority)
SELECT 'persona_contact_test', '示例联系人私聊人设', 2, 'PRIVATE_CONTACT', id, '测试联系人',
       '你正在和测试联系人私聊。优先简洁回答，必要时给清晰步骤。', 1, 10
FROM bot_contact
WHERE contact_key = 'private:测试联系人'
ON DUPLICATE KEY UPDATE target_id = VALUES(target_id), target_name = VALUES(target_name), content = VALUES(content), enabled = VALUES(enabled);

INSERT INTO bot_media_asset (asset_key, asset_type, label, file_path, trigger_words, enabled, weight)
VALUES
('hug', 'sticker', '抱抱', 'assets/stickers/抱抱.jpg', '抱抱,贴贴,安慰,难过', 1, 20),
('stare', 'sticker', '盯着你', 'assets/stickers/盯着你.jpg', '盯,看看,盯着你', 1, 12),
('unhappy', 'sticker', '不开心', 'assets/stickers/不开心.jpg', '不开心,委屈,难受', 1, 10)
ON DUPLICATE KEY UPDATE label = VALUES(label), trigger_words = VALUES(trigger_words), enabled = VALUES(enabled), weight = VALUES(weight);

UPDATE bot_config_version
SET version_no = version_no + 1,
    last_change_type = 'seed',
    last_change_desc = '示例数据已写入';
