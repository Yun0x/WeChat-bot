# 微信机器人新后端

## 1. 项目结构

```text
wechat-bot-adapter   Node/Wechaty 适配层
ai-chat-server       Java/Spring Boot 后端
```

Node 负责微信登录、接收群聊/私聊消息、尽量解析群成员昵称、调用 Java、发送 Java 返回的文字、表情包和文件。

Java 负责群、联系人、身份识别、命令判断、人设解析、上下文读取、总结、回复策略、DeepSeek 调用、表情包和文件返回。

## 2. 当前核心链路

```text
微信文本消息
-> Node/Wechaty
-> POST /wechat-bot/entrance
-> Java 业务决策
-> DeepSeek
-> Java 返回响应
-> Node 发送消息
```

简化后端链路：

```text
ChatEntranceController
-> ChatEntrancePipeline
-> MessageNormalizer
-> IdentityResolver
-> MessageRecorder
-> PersonaCommandSessionService
-> CommandRouter
-> ReplyDecisionEngine
-> PersonaResolver
-> ContextResolver
-> PromptBuilder
-> DeepSeekClient
-> ReplyPostProcessor
-> ResponseRecorder
-> RealtimeEventPublisher
```

Node 不做人设、群配置、私聊配置、命令配置等业务逻辑。Java 后端是唯一业务决策层。不恢复多模型中转站，只保留 DeepSeek 单模型。

## 3. 启动方式

Java：

```powershell
cd ai-chat-server
mvn spring-boot:run
```

Node：

```powershell
cd wechat-bot-adapter
npm install
npm start
```

后台页面：

```text
http://127.0.0.1:8080/bot-admin/index.html
```

## 4. 数据库初始化

创建数据库：

```sql
CREATE DATABASE IF NOT EXISTS wechat_bot DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

标准初始化顺序：

```sql
source ai-chat-server/src/main/resources/sql/00_rebuild_database.sql;
source ai-chat-server/src/main/resources/sql/01_seed_data.sql;
source ai-chat-server/src/main/resources/sql/02_check.sql;
```

如果需要按群别名再次标准化旧消息：

```sql
source ai-chat-server/src/main/resources/sql/03_migrate_legacy_messages.sql;
```

`00_rebuild_database.sql` 会备份旧 `bot_chat_message` 到 `bot_chat_message_legacy_backup`，并删除除备份表外的旧 `bot_%` 表。不要在生产环境随便执行，执行前先备份数据库。`03_migrate_legacy_messages.sql` 是可选二次迁移脚本。

## 5. 唯一消息入口

唯一入口：

```text
POST /wechat-bot/entrance
```

请求示例：

```json
{
  "wxMessageId": "xxx",
  "chatType": "room",
  "roomId": "@@xxx",
  "roomName": "啊这",
  "senderId": "@xxx",
  "senderName": "伤感菠萝",
  "roomAlias": "伤感菠萝",
  "roomMemberName": "伤感菠萝",
  "senderNameSource": "room_alias",
  "messageType": "text",
  "content": "你好",
  "rawContent": "你好",
  "atBot": false,
  "fromSelf": false
}
```

响应示例：

```json
{
  "needReply": true,
  "replyType": "text",
  "reply": "你好",
  "files": [],
  "replyReason": "smart_question",
  "traceId": "xxx"
}
```

正式支持的 `replyType`：

```text
none
text
file
mixed_file
```

Node 兼容历史 sticker/mixed 返回，但新后端统一推荐通过 files 返回表情和文件。

旧接口 `/wechat-bot/inbound`、`/wechat-bot/chat`、`/wechat-bot/models`、`/wechat-bot/models/sync` 已移除。

## 6. 后台配置页

后台登录后接口需要 `X-Admin-Token`，登录接口除外。

页面模块：

```text
首页仪表盘
群聊配置
私聊配置
人设管理
身份档案
实时记录
命令设置
表情包/媒体
总结设置
系统配置
```

保存配置会更新 `bot_config_version` 并热更新。群回复策略使用选择器：`MENTION_ONLY`、`SMART`、`ALWAYS`。人设绑定使用选择器，不手填 personaCode。身份档案可以手动修正未知成员。

实时记录页通过 SSE 展示人类可读动态，不展示原始控制台日志。页面先读取最近事件，再连接实时流；事件内容会截断摘要，不保存完整 prompt、人设或上下文。

管理接口组：

```text
POST /api/admin/login

GET  /api/admin/dashboard

GET  /api/admin/rooms
POST /api/admin/rooms/save
GET  /api/admin/rooms/options

GET  /api/admin/contacts
POST /api/admin/contacts/save
GET  /api/admin/contacts/options

GET  /api/admin/identities
POST /api/admin/identities/save
POST /api/admin/identities/resolve
GET  /api/admin/identities/options

GET  /api/admin/events/stream
GET  /api/admin/events/recent
GET  /api/admin/events/stats

GET  /api/admin/personas
GET  /api/admin/personas/options
GET  /api/admin/personas/detail/{id}
POST /api/admin/personas/save
POST /api/admin/personas/delete
POST /api/admin/personas/preview

GET  /api/admin/media
POST /api/admin/media/save
POST /api/admin/media/delete

GET  /api/admin/commands

GET  /api/admin/options/reply-policies
GET  /api/admin/options/persona-scopes

GET  /api/admin/config/snapshot
POST /api/admin/global-config/save
POST /api/admin/config/reload
```

后台接口都需要 `X-Admin-Token`，登录接口除外。SSE 因浏览器 `EventSource` 不能设置自定义 Header，当前使用 `/api/admin/events/stream?token=xxx`，后端必须校验 token，日志中不要打印 token。

## 7. 核心数据表

```text
bot_config_version        配置版本
bot_global_config         全局配置
bot_room                  群配置
bot_contact               私聊联系人
bot_identity              统一身份档案
bot_persona               人设
bot_persona_edit_session  微信内人设编辑会话
bot_message               聊天消息
bot_command_log           命令日志
bot_summary_log           总结日志
bot_llm_call_log          DeepSeek 调用日志
bot_media_asset           表情包/媒体资源
bot_generated_file        生成文件记录
bot_realtime_event        后台实时动态事件
bot_admin_user            后台用户
bot_admin_identity        微信侧管理员身份
```

完整字段以 SQL 文件为准。

## 8. 身份识别规则

Node 群聊昵称解析顺序：

```text
room.alias(talker)
talker.alias()
talker.name()
talker.payload.name
memberAll 快照缓存
fallback 未知成员_xxxxxxxx
```

Java 兜底规则：

```text
请求中的真实昵称，且 source 不是 fallback_id
bot_identity 中同群同 wxId 的真实昵称
bot_identity 中同群同 displayName 的身份
请求中的 fallback 昵称
生成未知成员_xxxxxxxx
```

所有入站消息都会写入身份档案。后台可把未知成员手动绑定为真实昵称；群内也可使用 `/我是 昵称` 自助绑定。群名差异通过 `bot_room.alias_names` 合并，`bot_message` 同时保留标准 `room_name` 和原始 `raw_room_name`。

## 9. 人设规则

人设解析不依赖用户手填 code，而是使用：

```text
persona_type + persona_scope + target_id
```

优先级：

```text
群聊：ROOM_MEMBER -> ROOM_SPECIFIC -> ROOM_DEFAULT
私聊：PRIVATE_CONTACT -> PRIVATE_DEFAULT
```

`/修改人设` 会创建 5 分钟编辑会话，下一条非命令消息保存为新人设并跳过普通聊天。

## 10. 命令列表

```text
/命令 或 /命令列表
/修改人设
/取消
/我是 昵称
/总结
/总结内容
/总结这个人
/写文件 文件名.md
/发文件 文件名.md
/生成文件 文件名.扩展名
```

命令定义由 `CommandRegistry` 统一注册，`HelpCommandHandler` 从注册表生成命令说明，后台 `GET /api/admin/commands` 只读展示同一份命令列表。

`/命令` 和 `/命令列表` 都会秒回当前支持的命令、描述和用法，不调用 DeepSeek。`/取消`、`/我是 昵称`、`/修改人设`、`/写文件`、`/发文件` 也不调用 AI。`/生成文件` 会根据要求调用 AI 生成内容，再写成文件并发送。`/总结` 会读取当前群或当前私聊上下文并调用 DeepSeek，`/总结这个人` 只总结当前群里当前发言人的历史。`/总结内容` 会读取当前群聊或当前私聊全部聊天记录，分段汇总后发送长文本分析和 TXT 分析结果。

`/总结内容` 示例：

```text
/总结内容
```

说明：该命令属于长任务，Node 调 Java 的长任务超时默认 600 秒，Java 调 DeepSeek 的长任务读取超时也默认 600 秒。

## 11. 文件和表情包

Java 生成文件写入：

```text
ai-chat-server/data/bot-files
```

`/生成文件 文件名.扩展名` 会根据要求调用 AI 生成内容，再写成文件并发送。

支持格式：

```text
txt、md、log、json、csv、html、xml、pdf、docx、xlsx
```

示例：

```text
/生成文件 海龟汤剧本.docx 写一篇暴雪山庄海龟汤游戏剧本，十个人，黑暗人性，有反转。
```

说明：PDF / DOCX / XLSX 如果生成失败，会自动降级为 TXT 或 CSV，并在回复中说明。

Node 发送前校验相对路径和允许后缀。表情包配置在 `bot_media_asset`，真实文件放在：

```text
wechat-bot-adapter/assets/stickers
```

新后端推荐通过 `files` 返回表情包和生成文件。

## 12. 常用校验命令

```powershell
cd ai-chat-server
mvn -q clean compile

cd ..
node --check wechat-bot-adapter/src/index.js
node --check wechat-bot-adapter/src/javaApi.js
node --check wechat-bot-adapter/src/config.js
node --check ai-chat-server/src/main/resources/static/bot-admin/admin.js
```

## 13. 安全注意事项

不要提交或截图泄露：

- DeepSeek API Key
- 数据库密码
- Redis 密码
- 后台 token
- 完整人设
- 完整上下文

## 14. 当前验证状态

身份链路修复已完成，已于 2026-06-21 在本地环境完成编译、启动和端到端验证：

- Java 业务代码已移除 `GeneratedKeyHolder` / `KeyHolder` / `getKey()` 身份取 ID 逻辑。
- 身份写入改为 `select -> insert/update -> select id`，并发用 `DuplicateKeyException` 兜底。
- `bot:self` 独立处理，不走普通群成员 observe。
- 所有 `ON DUPLICATE KEY UPDATE` 已从 Java 代码移除，SQL 统一迁入 MyBatis XML。
- Node 群成员快照失败已做指数退避（10/30/60 分钟）和日志抑制。
- 后台实时记录支持直接绑定身份（`POST /api/admin/identities/resolve-from-event`），绑定后同步升级历史消息。
- `mvn -q clean compile` 通过，4 个 Node 文件语法检查通过，mock 测试、并发测试、API 测试均返回 HTTP 200，今日错误数 0。
