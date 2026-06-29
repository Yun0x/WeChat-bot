-- 微信机器人新后端重建脚本
-- 目标：备份旧聊天记录，删除旧 bot_% 配置表，创建新表，并尝试迁移旧聊天记录。

SET NAMES utf8mb4;

SET @old_chat_exists := (
    SELECT COUNT(*)
    FROM information_schema.tables
    WHERE table_schema = DATABASE()
      AND table_name = 'bot_chat_message'
);
SET @backup_sql := IF(
    @old_chat_exists > 0,
    'CREATE TABLE IF NOT EXISTS bot_chat_message_legacy_backup AS SELECT * FROM bot_chat_message',
    'SELECT 1 AS no_legacy_chat_message'
);
PREPARE stmt FROM @backup_sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SELECT GROUP_CONCAT(CONCAT('`', table_name, '`') ORDER BY table_name SEPARATOR ',') INTO @drop_tables
FROM information_schema.tables
WHERE table_schema = DATABASE()
  AND table_name LIKE 'bot\_%'
  AND table_name <> 'bot_chat_message_legacy_backup';

SET @drop_sql := IF(@drop_tables IS NULL, 'SELECT 1 AS no_old_bot_tables', CONCAT('DROP TABLE IF EXISTS ', @drop_tables));
PREPARE stmt FROM @drop_sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TABLE bot_config_version (
    id BIGINT PRIMARY KEY COMMENT '固定为1',
    version_no BIGINT NOT NULL DEFAULT 1 COMMENT '配置版本号，每次配置变更递增',
    last_change_type VARCHAR(100) DEFAULT NULL COMMENT '最近变更类型',
    last_change_desc VARCHAR(255) DEFAULT NULL COMMENT '最近变更说明',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='机器人配置版本表';

CREATE TABLE bot_global_config (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    config_key VARCHAR(100) NOT NULL UNIQUE COMMENT '配置项key',
    config_value TEXT DEFAULT NULL COMMENT '配置项值',
    value_type VARCHAR(32) NOT NULL DEFAULT 'string' COMMENT '值类型：string/number/boolean/json',
    description VARCHAR(255) DEFAULT NULL COMMENT '配置说明',
    enabled TINYINT NOT NULL DEFAULT 1 COMMENT '是否启用',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='机器人全局配置表';

CREATE TABLE bot_room (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    room_name VARCHAR(255) NOT NULL COMMENT '标准群名，用于长期识别',
    room_key VARCHAR(300) NOT NULL UNIQUE COMMENT '群稳定key，例如 room:啊这',
    alias_names VARCHAR(1000) DEFAULT NULL COMMENT '群别名，逗号分隔，例如 阿这,啊这',
    last_seen_room_id VARCHAR(255) DEFAULT NULL COMMENT '最近一次看到的微信群ID，仅辅助',
    enabled TINYINT NOT NULL DEFAULT 1 COMMENT '是否启用该群配置',
    ai_enabled TINYINT NOT NULL DEFAULT 0 COMMENT '是否允许AI在该群回复，陌生群默认0',
    reply_policy VARCHAR(32) NOT NULL DEFAULT 'SMART' COMMENT '回复策略：MENTION_ONLY/SMART/ALWAYS',
    allow_no_mention TINYINT NOT NULL DEFAULT 1 COMMENT '是否允许非@场景回复',
    cooldown_seconds INT NOT NULL DEFAULT 8 COMMENT '群级回复冷却秒数',
    member_cooldown_seconds INT NOT NULL DEFAULT 5 COMMENT '成员级回复冷却秒数',
    max_reply_per_hour INT NOT NULL DEFAULT 30 COMMENT '每小时最多回复次数',
    reply_probability DECIMAL(5,2) NOT NULL DEFAULT 1.00 COMMENT '回复概率，0到1',
    context_limit INT NOT NULL DEFAULT 30 COMMENT '群上下文条数',
    member_context_limit INT NOT NULL DEFAULT 20 COMMENT '当前成员个人上下文条数',
    summary_enabled TINYINT NOT NULL DEFAULT 1 COMMENT '是否开启总结',
    sticker_enabled TINYINT NOT NULL DEFAULT 1 COMMENT '是否开启表情包',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    KEY idx_room_name (room_name),
    KEY idx_enabled (enabled, ai_enabled)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='群聊配置表';

CREATE TABLE bot_contact (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    contact_name VARCHAR(255) NOT NULL COMMENT '联系人标准昵称',
    contact_key VARCHAR(300) NOT NULL UNIQUE COMMENT '联系人稳定key，例如 private:张三',
    alias_name VARCHAR(255) DEFAULT NULL COMMENT '备注名',
    last_seen_contact_id VARCHAR(255) DEFAULT NULL COMMENT '最近一次看到的微信ID，仅辅助',
    enabled TINYINT NOT NULL DEFAULT 1 COMMENT '是否启用',
    ai_enabled TINYINT NOT NULL DEFAULT 1 COMMENT '是否允许AI回复',
    context_limit INT NOT NULL DEFAULT 50 COMMENT '私聊上下文条数',
    summary_enabled TINYINT NOT NULL DEFAULT 1 COMMENT '是否开启总结',
    sticker_enabled TINYINT NOT NULL DEFAULT 1 COMMENT '是否开启表情包',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    KEY idx_contact_name (contact_name),
    KEY idx_enabled (enabled, ai_enabled)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='私聊联系人配置表';

CREATE TABLE bot_identity (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    identity_type VARCHAR(32) NOT NULL COMMENT '身份类型：PRIVATE_CONTACT/ROOM_MEMBER/BOT',
    identity_key VARCHAR(500) NOT NULL UNIQUE COMMENT '稳定身份key',
    display_name VARCHAR(255) NOT NULL COMMENT '显示昵称',
    alias_name VARCHAR(255) DEFAULT NULL COMMENT '备注名或群昵称',
    room_id BIGINT DEFAULT NULL COMMENT '所属群ID，仅群成员有值',
    room_name VARCHAR(255) DEFAULT NULL COMMENT '所属群名，仅群成员有值',
    last_seen_wx_id VARCHAR(255) DEFAULT NULL COMMENT '最近一次看到的微信ID，仅辅助',
    name_source VARCHAR(50) DEFAULT NULL COMMENT '昵称来源：room_alias/contact_name/member_cache/manual_admin/fallback_id等',
    unresolved TINYINT NOT NULL DEFAULT 0 COMMENT '是否未知身份',
    observed_count INT NOT NULL DEFAULT 0 COMMENT '观察到的发言次数',
    first_seen_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '首次出现时间',
    last_seen_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '最后出现时间',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    KEY idx_type_name (identity_type, display_name),
    KEY idx_room_name (room_name, display_name),
    KEY idx_last_seen_wx_id (last_seen_wx_id),
    KEY idx_unresolved (unresolved)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='统一身份档案表';

CREATE TABLE bot_persona (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    persona_code VARCHAR(100) NOT NULL UNIQUE COMMENT '后端生成的人设编码',
    persona_name VARCHAR(100) NOT NULL COMMENT '人设名称',
    persona_type INT NOT NULL COMMENT '人设类型：1群聊，2私聊',
    persona_scope VARCHAR(50) NOT NULL COMMENT '作用范围：ROOM_DEFAULT/ROOM_SPECIFIC/ROOM_MEMBER/PRIVATE_DEFAULT/PRIVATE_CONTACT',
    target_id BIGINT DEFAULT NULL COMMENT '绑定对象ID，例如群ID、联系人ID、身份ID',
    target_name VARCHAR(255) DEFAULT NULL COMMENT '绑定对象名称，便于展示',
    content MEDIUMTEXT NOT NULL COMMENT '人设内容',
    enabled TINYINT NOT NULL DEFAULT 1 COMMENT '是否启用',
    priority INT NOT NULL DEFAULT 100 COMMENT '优先级，数字越小越优先',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    KEY idx_type_scope (persona_type, persona_scope),
    KEY idx_target (target_id),
    KEY idx_enabled_priority (enabled, priority)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='人设配置表';

CREATE TABLE bot_persona_edit_session (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    session_key VARCHAR(500) NOT NULL UNIQUE COMMENT '编辑会话key',
    chat_type VARCHAR(32) NOT NULL COMMENT 'room/private',
    room_name VARCHAR(255) DEFAULT NULL COMMENT '群名',
    contact_name VARCHAR(255) DEFAULT NULL COMMENT '私聊联系人',
    operator_identity_id BIGINT DEFAULT NULL COMMENT '操作者身份ID',
    target_persona_id BIGINT DEFAULT NULL COMMENT '目标人设ID',
    target_desc VARCHAR(255) DEFAULT NULL COMMENT '目标说明',
    old_content MEDIUMTEXT DEFAULT NULL COMMENT '旧人设内容',
    status VARCHAR(32) NOT NULL DEFAULT 'WAITING_NEXT_MESSAGE' COMMENT '状态',
    expire_time DATETIME NOT NULL COMMENT '过期时间',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    KEY idx_session_key (session_key),
    KEY idx_expire_time (expire_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='微信内人设编辑会话表';

CREATE TABLE bot_message (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    trace_id VARCHAR(100) DEFAULT NULL COMMENT '请求追踪ID',
    wx_message_id VARCHAR(255) DEFAULT NULL COMMENT '微信消息ID',
    chat_type VARCHAR(32) NOT NULL COMMENT '聊天类型：room/private',
    direction VARCHAR(32) NOT NULL COMMENT '方向：in/out',
    role VARCHAR(32) NOT NULL COMMENT '角色：user/assistant/system',
    message_type VARCHAR(32) NOT NULL DEFAULT 'text' COMMENT '消息类型',
    room_id BIGINT DEFAULT NULL COMMENT '群配置ID',
    room_name VARCHAR(255) DEFAULT NULL COMMENT '标准群名',
    raw_room_name VARCHAR(255) DEFAULT NULL COMMENT '微信传入的原始群名',
    room_key VARCHAR(300) DEFAULT NULL COMMENT '群稳定key',
    room_wx_id_last_seen VARCHAR(255) DEFAULT NULL COMMENT '最近微信群ID',
    contact_id BIGINT DEFAULT NULL COMMENT '私聊联系人ID',
    contact_name VARCHAR(255) DEFAULT NULL COMMENT '私聊联系人名称',
    contact_key VARCHAR(300) DEFAULT NULL COMMENT '私聊联系人key',
    contact_wx_id_last_seen VARCHAR(255) DEFAULT NULL COMMENT '最近联系人微信ID',
    sender_identity_id BIGINT DEFAULT NULL COMMENT '发送人身份ID',
    sender_name VARCHAR(255) DEFAULT NULL COMMENT '发送人昵称',
    sender_key VARCHAR(500) DEFAULT NULL COMMENT '发送人身份key',
    sender_wx_id_last_seen VARCHAR(255) DEFAULT NULL COMMENT '发送人最近微信ID',
    sender_name_source VARCHAR(50) DEFAULT NULL COMMENT '发送人昵称来源',
    trigger_identity_id BIGINT DEFAULT NULL COMMENT '触发机器人回复的身份ID',
    trigger_sender_name VARCHAR(255) DEFAULT NULL COMMENT '触发人昵称',
    trigger_sender_key VARCHAR(500) DEFAULT NULL COMMENT '触发人key',
    trigger_sender_wx_id VARCHAR(255) DEFAULT NULL COMMENT '触发人微信ID',
    content MEDIUMTEXT DEFAULT NULL COMMENT '消息内容',
    raw_content MEDIUMTEXT DEFAULT NULL COMMENT '原始消息内容',
    content_length INT NOT NULL DEFAULT 0 COMMENT '内容长度',
    need_reply TINYINT DEFAULT NULL COMMENT '是否需要回复',
    reply_reason VARCHAR(100) DEFAULT NULL COMMENT '回复原因',
    command_name VARCHAR(100) DEFAULT NULL COMMENT '命令名称',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    KEY idx_room_time (chat_type, room_name, create_time),
    KEY idx_private_time (chat_type, contact_name, create_time),
    KEY idx_sender_time (chat_type, room_name, sender_name, create_time),
    KEY idx_sender_identity_time (sender_identity_id, create_time),
    KEY idx_trace_id (trace_id),
    KEY idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='聊天消息记录表';

CREATE TABLE bot_command_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    trace_id VARCHAR(100) DEFAULT NULL COMMENT '请求追踪ID',
    chat_type VARCHAR(32) NOT NULL COMMENT '聊天类型',
    room_name VARCHAR(255) DEFAULT NULL COMMENT '群名',
    contact_name VARCHAR(255) DEFAULT NULL COMMENT '联系人名',
    sender_identity_id BIGINT DEFAULT NULL COMMENT '发送人身份ID',
    sender_name VARCHAR(255) DEFAULT NULL COMMENT '发送人昵称',
    command_text VARCHAR(255) NOT NULL COMMENT '命令原文',
    command_name VARCHAR(100) DEFAULT NULL COMMENT '命令名称',
    matched TINYINT NOT NULL DEFAULT 0 COMMENT '是否命中',
    executed TINYINT NOT NULL DEFAULT 0 COMMENT '是否执行',
    result_message VARCHAR(500) DEFAULT NULL COMMENT '执行结果',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    KEY idx_command_time (command_name, create_time),
    KEY idx_sender_time (sender_name, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='命令执行日志表';

CREATE TABLE bot_summary_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    trace_id VARCHAR(100) DEFAULT NULL COMMENT '请求追踪ID',
    chat_type VARCHAR(32) NOT NULL COMMENT '聊天类型',
    room_name VARCHAR(255) DEFAULT NULL COMMENT '群名',
    contact_name VARCHAR(255) DEFAULT NULL COMMENT '联系人名',
    requester_identity_id BIGINT DEFAULT NULL COMMENT '请求人身份ID',
    requester_name VARCHAR(255) DEFAULT NULL COMMENT '请求人昵称',
    range_type VARCHAR(50) NOT NULL COMMENT '总结范围：recent/today/all/since_last/current_person',
    message_count INT NOT NULL DEFAULT 0 COMMENT '参与总结的消息数',
    start_message_id BIGINT DEFAULT NULL COMMENT '起始消息ID',
    end_message_id BIGINT DEFAULT NULL COMMENT '结束消息ID',
    summary MEDIUMTEXT DEFAULT NULL COMMENT '总结内容',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    KEY idx_chat_time (chat_type, room_name, contact_name, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='聊天总结记录表';

CREATE TABLE bot_llm_call_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    chat_message_id BIGINT DEFAULT NULL COMMENT '关联入站消息ID',
    trace_id VARCHAR(100) DEFAULT NULL COMMENT '请求追踪ID',
    chat_type VARCHAR(32) DEFAULT NULL COMMENT '聊天类型',
    room_name VARCHAR(255) DEFAULT NULL COMMENT '群名',
    contact_name VARCHAR(255) DEFAULT NULL COMMENT '联系人名',
    sender_name VARCHAR(255) DEFAULT NULL COMMENT '发送人昵称',
    provider_key VARCHAR(50) NOT NULL DEFAULT 'deepseek' COMMENT '模型供应商，固定 deepseek',
    model_key VARCHAR(100) DEFAULT NULL COMMENT '模型配置key',
    model_name VARCHAR(100) DEFAULT NULL COMMENT '实际模型名',
    request_chars INT NOT NULL DEFAULT 0 COMMENT '请求字符数',
    response_chars INT NOT NULL DEFAULT 0 COMMENT '响应字符数',
    status VARCHAR(32) NOT NULL DEFAULT 'success' COMMENT '调用状态',
    error_message VARCHAR(500) DEFAULT NULL COMMENT '错误摘要，不包含密钥',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    KEY idx_trace_id (trace_id),
    KEY idx_status_time (status, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='LLM调用日志表';

CREATE TABLE bot_media_asset (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    asset_key VARCHAR(100) NOT NULL UNIQUE COMMENT '媒体资源key',
    asset_type VARCHAR(32) NOT NULL DEFAULT 'sticker' COMMENT '资源类型：sticker/image/file',
    label VARCHAR(100) NOT NULL COMMENT '展示名称',
    file_path VARCHAR(500) NOT NULL COMMENT '相对文件路径',
    trigger_words VARCHAR(1000) DEFAULT NULL COMMENT '触发词，逗号分隔',
    enabled TINYINT NOT NULL DEFAULT 1 COMMENT '是否启用',
    weight INT NOT NULL DEFAULT 10 COMMENT '选择权重',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    KEY idx_asset_type (asset_type, enabled)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='媒体资源表';

CREATE TABLE bot_generated_file (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    trace_id VARCHAR(100) DEFAULT NULL COMMENT '请求追踪ID',
    file_key VARCHAR(100) NOT NULL COMMENT '文件key',
    file_name VARCHAR(255) NOT NULL COMMENT '文件名',
    file_ext VARCHAR(32) DEFAULT NULL COMMENT '文件扩展名',
    mime_type VARCHAR(100) DEFAULT NULL COMMENT 'MIME类型',
    relative_path VARCHAR(500) NOT NULL COMMENT '相对路径，供Node安全发送',
    absolute_path VARCHAR(1000) DEFAULT NULL COMMENT '后端本地绝对路径，仅内部使用',
    file_size BIGINT DEFAULT NULL COMMENT '文件大小',
    file_sha256 VARCHAR(128) DEFAULT NULL COMMENT '文件SHA256',
    chat_type VARCHAR(32) DEFAULT NULL COMMENT '聊天类型',
    room_name VARCHAR(255) DEFAULT NULL COMMENT '群名',
    contact_name VARCHAR(255) DEFAULT NULL COMMENT '联系人名',
    sender_name VARCHAR(255) DEFAULT NULL COMMENT '触发人昵称',
    source_type VARCHAR(50) DEFAULT NULL COMMENT '生成来源：command/summary等',
    enabled TINYINT NOT NULL DEFAULT 1 COMMENT '是否可发送',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    KEY idx_session_file (chat_type, room_name, contact_name, file_name),
    KEY idx_trace_id (trace_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='机器人生成文件表';

CREATE TABLE bot_realtime_event (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    trace_id VARCHAR(100) DEFAULT NULL COMMENT '请求追踪ID',
    event_type VARCHAR(50) NOT NULL COMMENT '事件类型：INBOUND/OUTBOUND/COMMAND/SUMMARY/FILE/STICKER/ERROR',
    chat_type VARCHAR(32) DEFAULT NULL COMMENT '聊天类型：room/private',
    room_name VARCHAR(255) DEFAULT NULL COMMENT '群名',
    contact_name VARCHAR(255) DEFAULT NULL COMMENT '联系人名',
    sender_name VARCHAR(255) DEFAULT NULL COMMENT '发送人昵称',
    direction VARCHAR(32) DEFAULT NULL COMMENT '方向：in/out',
    title VARCHAR(255) NOT NULL COMMENT '人类可读标题',
    summary VARCHAR(500) DEFAULT NULL COMMENT '人类可读摘要',
    content_preview VARCHAR(500) DEFAULT NULL COMMENT '内容预览，最多保存500字',
    reply_preview VARCHAR(500) DEFAULT NULL COMMENT '回复预览，最多保存500字',
    need_reply TINYINT DEFAULT NULL COMMENT '是否回复',
    reply_type VARCHAR(50) DEFAULT NULL COMMENT '回复类型',
    reply_reason VARCHAR(100) DEFAULT NULL COMMENT '回复原因',
    command_name VARCHAR(100) DEFAULT NULL COMMENT '命令名称',
    ai_called TINYINT NOT NULL DEFAULT 0 COMMENT '是否调用AI',
    file_count INT NOT NULL DEFAULT 0 COMMENT '文件数量',
    status VARCHAR(32) NOT NULL DEFAULT 'SUCCESS' COMMENT '状态：SUCCESS/FAILED/SKIPPED',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    KEY idx_create_time (create_time),
    KEY idx_event_type_time (event_type, create_time),
    KEY idx_chat_time (chat_type, room_name, contact_name, create_time),
    KEY idx_trace_id (trace_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='后台实时动态事件表';

CREATE TABLE bot_admin_user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    username VARCHAR(100) NOT NULL UNIQUE COMMENT '后台用户名',
    password_hash VARCHAR(128) NOT NULL COMMENT '后台密码哈希',
    display_name VARCHAR(100) DEFAULT NULL COMMENT '展示名称',
    enabled TINYINT NOT NULL DEFAULT 1 COMMENT '是否启用',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='后台管理员用户表';

CREATE TABLE bot_admin_identity (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    scope_type VARCHAR(32) NOT NULL DEFAULT 'global' COMMENT '权限范围：global/room',
    room_name VARCHAR(255) DEFAULT NULL COMMENT '群名',
    display_name VARCHAR(255) NOT NULL COMMENT '微信昵称',
    alias_name VARCHAR(255) DEFAULT NULL COMMENT '备注名',
    stable_key VARCHAR(500) NOT NULL UNIQUE COMMENT '管理员身份key',
    last_seen_wx_id VARCHAR(255) DEFAULT NULL COMMENT '最近微信ID',
    admin_level INT NOT NULL DEFAULT 1 COMMENT '管理员等级',
    enabled TINYINT NOT NULL DEFAULT 1 COMMENT '是否启用',
    remark VARCHAR(255) DEFAULT NULL COMMENT '备注',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    KEY idx_scope (scope_type, room_name),
    KEY idx_enabled (enabled)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='微信侧管理员身份表';

INSERT INTO bot_identity (identity_type, identity_key, display_name, name_source, unresolved, observed_count, first_seen_time, last_seen_time)
VALUES ('BOT', 'bot:self', '机器人', 'bot_self', 0, 0, NOW(), NOW())
ON DUPLICATE KEY UPDATE display_name = VALUES(display_name), unresolved = 0;

SET @legacy_backup_exists := (
    SELECT COUNT(*)
    FROM information_schema.tables
    WHERE table_schema = DATABASE()
      AND table_name = 'bot_chat_message_legacy_backup'
);

SET @migrate_identity_sql := IF(@legacy_backup_exists > 0,
'INSERT INTO bot_identity (identity_type, identity_key, display_name, room_name, last_seen_wx_id, name_source, unresolved, observed_count, first_seen_time, last_seen_time)
 SELECT
   CASE WHEN chat_type = ''private'' THEN ''PRIVATE_CONTACT'' ELSE ''ROOM_MEMBER'' END,
   IF(sender_stable_key IS NULL OR TRIM(sender_stable_key) = '''',
      CASE WHEN chat_type = ''private'' THEN CONCAT(''private:'', IFNULL(sender_name, ''未知联系人'')) ELSE CONCAT(''room_member:'', IFNULL(room_name, ''未知群''), '':'', IFNULL(sender_name, ''未知成员'')) END,
      sender_stable_key) AS migrated_identity_key,
   IFNULL(NULLIF(sender_name, ''''), IF(chat_type = ''private'', ''未知联系人_legacy'', ''未知成员_legacy'')) AS migrated_display_name,
   room_name,
   sender_wx_id_last_seen,
   IFNULL(sender_name_source, ''legacy_migrate'') AS migrated_name_source,
   IF(sender_name LIKE ''未知成员_%'' OR sender_name LIKE ''未知联系人_%'', 1, 0) AS migrated_unresolved,
   COUNT(*),
   MIN(create_time),
   MAX(create_time)
 FROM bot_chat_message_legacy_backup
 WHERE direction = ''in''
 GROUP BY migrated_identity_key, migrated_display_name, room_name, sender_wx_id_last_seen, migrated_name_source, migrated_unresolved
 ON DUPLICATE KEY UPDATE observed_count = observed_count + VALUES(observed_count), last_seen_time = GREATEST(last_seen_time, VALUES(last_seen_time))',
'SELECT 1 AS no_legacy_identity_migration');
PREPARE stmt FROM @migrate_identity_sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @migrate_message_sql := IF(@legacy_backup_exists > 0,
'INSERT INTO bot_message (
   trace_id, wx_message_id, chat_type, direction, role, message_type,
   room_name, raw_room_name, room_key, room_wx_id_last_seen,
   contact_name, contact_key, contact_wx_id_last_seen,
   sender_identity_id, sender_name, sender_key, sender_wx_id_last_seen, sender_name_source,
   trigger_sender_name, trigger_sender_key, trigger_sender_wx_id,
   content, raw_content, content_length, need_reply, reply_reason, command_name, create_time
 )
 SELECT
   m.trace_id, m.message_uid, m.chat_type, m.direction, m.role, IFNULL(m.message_type, ''text''),
   m.room_name, m.room_name, m.room_stable_key, m.room_wx_id_last_seen,
   m.contact_name, m.contact_stable_key, m.contact_wx_id_last_seen,
   i.id, IFNULL(m.sender_name, IF(m.role = ''assistant'', ''机器人'', ''未知发送人'')),
   IF(m.role = ''assistant'', ''bot:self'', m.sender_stable_key),
   m.sender_wx_id_last_seen, m.sender_name_source,
   m.trigger_sender_name, m.trigger_sender_stable_key, m.trigger_sender_wx_id,
   m.content, m.raw_content, IFNULL(m.content_length, CHAR_LENGTH(IFNULL(m.content, ''''))), m.need_reply, m.reply_reason, m.command_name, IFNULL(m.create_time, NOW())
 FROM bot_chat_message_legacy_backup m
 LEFT JOIN bot_identity i ON i.identity_key = IF(m.role = ''assistant'', ''bot:self'', m.sender_stable_key)',
'SELECT 1 AS no_legacy_message_migration');
PREPARE stmt FROM @migrate_message_sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
