const { WechatyBuilder, ScanStatus, Message } = require('wechaty')
const qrcodeTerminal = require('qrcode-terminal')
const { FileBox } = require('file-box')
const path = require('path')
const fs = require('fs')

const config = require('./config')
const { callJavaApi } = require('./javaApi')

const bot = WechatyBuilder.build({
  name: 'wechat-bot-adapter'
})

const roomMemberCache = new Map()
const roomMemberSnapshotState = {}
let snapshotRunning = false
let lastSuppressedWechat4uErrorAt = 0

function isTextMessage(msg) {
  const messageType = Message && Message.Type
    ? Message.Type
    : (bot.Message && bot.Message.Type ? bot.Message.Type : null)

  if (!messageType) {
    console.warn('无法识别 Wechaty 文本消息类型，已忽略这条消息')
    return false
  }

  return msg.type() === messageType.Text
}

function getTalker(msg) {
  if (typeof msg.talker === 'function') {
    return msg.talker()
  }
  if (typeof msg.from === 'function') {
    return msg.from()
  }
  return null
}

async function getContactInfo(contact) {
  let alias = ''
  let payloadName = ''
  try {
    if (contact && typeof contact.ready === 'function') {
      await contact.ready()
    }
  } catch (error) {
    // ignore ready failures; Wechaty can still expose partial payload.
  }
  try {
    if (contact && typeof contact.alias === 'function') {
      alias = await contact.alias()
    }
  } catch (error) {
    alias = ''
  }
  try {
    payloadName = contact && contact.payload && contact.payload.name ? contact.payload.name : ''
  } catch (error) {
    payloadName = ''
  }

  return {
    id: contact && contact.id ? contact.id : '',
    name: contact && typeof contact.name === 'function' ? contact.name() : '',
    alias: alias || '',
    payloadName: payloadName || ''
  }
}

async function getRoomAlias(room, contact) {
  try {
    if (room && typeof room.alias === 'function' && contact) {
      const alias = await room.alias(contact)
      return alias || ''
    }
  } catch (error) {
    return ''
  }
  return ''
}

function normalizeText(text) {
  return (text || '')
    .replace(/\u2005/g, ' ')
    .replace(/\s+/g, ' ')
    .trim()
}

function randomInt(min, max) {
  return Math.floor(Math.random() * (max - min + 1)) + min
}

function sleep(ms) {
  return new Promise(function (resolve) {
    setTimeout(resolve, ms)
  })
}

function getReplyDelayRange() {
  const replyDelay = config.replyDelay || {}
  const minMs = typeof replyDelay.minMs === 'number' ? replyDelay.minMs : 1000
  const maxMs = typeof replyDelay.maxMs === 'number' ? replyDelay.maxMs : 2500
  return {
    minMs: Math.min(minMs, maxMs),
    maxMs: Math.max(minMs, maxMs)
  }
}

async function sleepRandom() {
  const range = getReplyDelayRange()
  const delayMs = randomInt(range.minMs, range.maxMs)
  console.log('随机延迟回复：' + delayMs + 'ms')
  await sleep(delayMs)
}

function shortId(id) {
  const text = (id || '').replace(/[^A-Za-z0-9]/g, '')
  if (text.length >= 8) {
    return text.slice(-8)
  }
  return text || 'unknown'
}

function roomCacheKey(roomId, roomName) {
  return roomId || roomName || 'unknown-room'
}

function roomMemberCacheKey(roomName, memberId) {
  return (roomName || 'unknown-room') + '::' + (memberId || '')
}

function roomMemberSnapshotConfig() {
  return config.roomMemberSnapshot || {}
}

function shouldRefreshRoomMemberSnapshot(trigger) {
  const snapshot = roomMemberSnapshotConfig()
  if (snapshot.enabled !== true) {
    return false
  }
  if (trigger === 'startup' && snapshot.startupRefresh !== true) {
    return false
  }
  if (trigger === 'message' && snapshot.refreshOnMessage !== true) {
    return false
  }
  return true
}

function getSnapshotFailureBackoff(failureCount) {
  if (failureCount >= 3) return 60 * 60 * 1000
  if (failureCount >= 2) return 30 * 60 * 1000
  return 10 * 60 * 1000
}

function markRoomSnapshotFailed(roomKey) {
  const state = roomMemberSnapshotState[roomKey] || {}
  const failureCount = (state.failureCount || 0) + 1
  const backoffMs = getSnapshotFailureBackoff(failureCount)
  roomMemberSnapshotState[roomKey] = {
    running: false,
    lastRefreshTime: state.lastRefreshTime || 0,
    lastSuccessTime: state.lastSuccessTime || 0,
    failedUntil: Date.now() + backoffMs,
    failureCount: failureCount
  }
  return { failureCount: failureCount, backoffMs: backoffMs }
}

function markRoomSnapshotSuccess(roomKey) {
  roomMemberSnapshotState[roomKey] = {
    running: false,
    lastRefreshTime: Date.now(),
    lastSuccessTime: Date.now(),
    failedUntil: 0,
    failureCount: 0
  }
}

function isWechat4uTransientContactError(error) {
  const text = [
    error && error.message,
    error && error.stack,
    error && error.details,
    error && error.tips
  ].filter(Boolean).join('\n')
  const batchContactFailure = text.indexOf('core.js:326') >= 0
    || text.indexOf('批量获取联系人失败') >= 0
  return text.indexOf('-1 == 0') >= 0
    && text.indexOf('wechat4u') >= 0
    && batchContactFailure
}

function logSuppressedWechat4uError(roomName, nextRetryMinutes) {
  const now = Date.now()
  if (now - lastSuppressedWechat4uErrorAt < 60000) {
    return
  }
  lastSuppressedWechat4uErrorAt = now
  console.warn('群成员快照刷新跳过：roomName=' + roomName
    + ', reason=微信接口临时拒绝, nextRetry=' + nextRetryMinutes + '分钟后')
}

function isFallbackName(name) {
  return (name || '').indexOf('未知成员_') === 0
}

function nowText() {
  const date = new Date()
  const pad = function (value) {
    return String(value).padStart(2, '0')
  }
  return date.getFullYear() + '-' + pad(date.getMonth() + 1) + '-' + pad(date.getDate())
    + ' ' + pad(date.getHours()) + ':' + pad(date.getMinutes()) + ':' + pad(date.getSeconds())
}

function updateRoomMemberCache(roomName, profile) {
  if (!profile || !profile.senderId) {
    return
  }
  const cacheKey = roomMemberCacheKey(roomName || profile.roomName || '', profile.senderId)
  const previous = roomMemberCache.get(cacheKey)
  if (previous && previous.displayName && !isFallbackName(previous.displayName) && isFallbackName(profile.displayName)) {
    return
  }
  roomMemberCache.set(cacheKey, {
    roomName: profile.roomName || '',
    roomId: profile.roomId || '',
    memberId: profile.senderId,
    displayName: profile.displayName || '',
    roomAlias: profile.roomAlias || '',
    contactName: profile.contactName || '',
    contactAlias: profile.contactAlias || '',
    source: profile.source || profile.stableNameSource || '',
    updateTime: Date.now()
  })
}

function getRoomMemberCache(roomName, memberId) {
  if (!roomName || !memberId) {
    return null
  }
  return roomMemberCache.get(roomMemberCacheKey(roomName, memberId)) || null
}

async function resolveRoomSenderProfile(room, talker, message) {
  const roomName = await room.topic()
  const roomId = room.id || ''
  const contactInfo = await getContactInfo(talker)
  const roomAlias = await getRoomAlias(room, talker)

  let displayName = ''
  let stableNameSource = ''

  if (roomAlias) {
    displayName = roomAlias
    stableNameSource = 'room_alias'
  } else if (contactInfo.alias) {
    displayName = contactInfo.alias
    stableNameSource = 'contact_name'
  } else if (contactInfo.name) {
    displayName = contactInfo.name
    stableNameSource = 'contact_name'
  } else if (contactInfo.payloadName) {
    displayName = contactInfo.payloadName
    stableNameSource = 'contact_name'
  }

  if (!displayName) {
    const cached = getRoomMemberCache(roomName, contactInfo.id)
    if (cached && cached.displayName) {
      displayName = cached.displayName
      stableNameSource = 'member_cache'
    }
  }

  if (!displayName) {
    displayName = '未知成员_' + shortId(contactInfo.id)
    stableNameSource = 'fallback_id'
  }

  const profile = {
    senderId: contactInfo.id,
    senderName: displayName,
    senderAlias: contactInfo.alias || roomAlias || '',
    roomAlias: roomAlias,
    roomMemberName: displayName,
    displayName: displayName,
    contactName: contactInfo.name || contactInfo.payloadName,
    contactAlias: contactInfo.alias,
    source: stableNameSource,
    stableNameSource: stableNameSource,
    senderNameSource: stableNameSource,
    roomName: roomName,
    roomId: roomId
  }

  updateRoomMemberCache(roomName, profile)
  if (stableNameSource === 'fallback_id') {
    console.warn('群成员昵称解析失败，使用 fallback：roomName=' + roomName
      + ', memberId=' + contactInfo.id
      + ', displayName=' + displayName)
  } else {
    console.log('群成员昵称解析：roomName=' + roomName
      + ', memberId=' + contactInfo.id
      + ', displayName=' + displayName
      + ', source=' + stableNameSource)
  }
  return profile
}

async function refreshRoomMemberSnapshot(room, roomName, roomId, trigger) {
  if (!shouldRefreshRoomMemberSnapshot(trigger || 'manual')) {
    return
  }
  const roomKey = roomCacheKey(roomId, roomName)
  const state = roomMemberSnapshotState[roomKey] || {}

  // Check backoff
  if (state.failedUntil && Date.now() < state.failedUntil) {
    return
  }

  // Minimum 30 min between successful refreshes
  const minSuccessInterval = 30 * 60 * 1000
  if (state.lastSuccessTime && Date.now() - state.lastSuccessTime < minSuccessInterval) {
    return
  }

  // Only 1 room refreshing at a time (global gate)
  if (snapshotRunning || state.running) {
    return
  }

  const interval = roomMemberSnapshotConfig().refreshIntervalMs || 30 * 60 * 1000
  if (state.lastRefreshTime && Date.now() - state.lastRefreshTime < interval) {
    return
  }

  snapshotRunning = true
  roomMemberSnapshotState[roomKey] = {
    running: true,
    lastRefreshTime: state.lastRefreshTime || 0,
    lastSuccessTime: state.lastSuccessTime || 0,
    failedUntil: state.failedUntil || 0,
    failureCount: state.failureCount || 0
  }

  try {
    if (!room || typeof room.memberAll !== 'function') {
      return
    }
    const members = await room.memberAll()
    let cachedCount = 0
    for (const member of members) {
      const info = await getContactInfo(member)
      const roomAlias = await getRoomAlias(room, member)
      const displayName = roomAlias || info.alias || info.name || info.payloadName || ''
      if (!info.id || !displayName) {
        continue
      }
      const source = roomAlias ? 'room_alias' : 'contact_name'
      updateRoomMemberCache(roomName, {
        roomName: roomName,
        roomId: roomId,
        senderId: info.id,
        displayName: displayName,
        roomAlias: roomAlias,
        contactName: info.name || info.payloadName,
        contactAlias: info.alias,
        source: source,
        stableNameSource: source
      })
      cachedCount++
    }
    markRoomSnapshotSuccess(roomKey)
    console.log('群成员快照刷新完成：roomName=' + roomName + ', memberCount=' + members.length + ', cached=' + cachedCount)
  } catch (error) {
    if (isWechat4uTransientContactError(error)) {
      const result = markRoomSnapshotFailed(roomKey)
      logSuppressedWechat4uError(roomName, Math.round(result.backoffMs / 60000))
    } else {
      roomMemberSnapshotState[roomKey] = {
        running: false,
        lastRefreshTime: Date.now(),
        lastSuccessTime: state.lastSuccessTime || 0,
        failedUntil: 0,
        failureCount: 0
      }
      console.warn('群成员快照刷新失败：roomName=' + roomName + ', error=' + (error.message || 'unknown'))
    }
  } finally {
    snapshotRunning = false
  }
}

function resolveAdapterPath(rootConfig, defaultRoot) {
  const adapterRoot = path.resolve(__dirname, '..')
  const root = rootConfig || defaultRoot
  return path.isAbsolute(root) ? path.resolve(root) : path.resolve(adapterRoot, root)
}

async function sendSticker(target, stickerPath) {
  if (!stickerPath) {
    return false
  }

  const fullPath = resolveMediaPath(stickerPath, config.mediaRoot || 'assets/stickers', ['.gif', '.png', '.jpg', '.jpeg', '.webp'])
  if (!fullPath) {
    return false
  }

  try {
    const fileBox = FileBox.fromFile(fullPath)
    await target.say(fileBox)
    return true
  } catch (error) {
    console.error('发送表情包失败：' + error.message)
    return false
  }
}

function resolveMediaPath(relativePath, rootConfig, allowedExts) {
  if (!relativePath) {
    return null
  }
  if (path.isAbsolute(relativePath)) {
    console.error('非法文件路径，不能使用绝对路径：' + relativePath)
    return null
  }
  const parts = relativePath.split(/[\\/]+/)
  if (parts.indexOf('..') !== -1) {
    console.error('非法文件路径，不能包含上级目录：' + relativePath)
    return null
  }
  const ext = path.extname(relativePath).toLowerCase()
  if (allowedExts.indexOf(ext) === -1) {
    console.error('非法文件类型：' + relativePath)
    return null
  }
  const baseRoot = resolveAdapterPath(rootConfig, 'assets/stickers')
  const normalizedRelative = normalizeRelativeForRoot(relativePath, baseRoot)
  const fullPath = path.resolve(baseRoot, normalizedRelative)
  if (!(fullPath === baseRoot || fullPath.startsWith(baseRoot + path.sep))) {
    console.error('非法文件路径：' + relativePath)
    return null
  }
  if (!fs.existsSync(fullPath)) {
    console.error('文件不存在：' + fullPath)
    return null
  }
  return fullPath
}

function resolveBotFilePath(filePath) {
  const allowedExts = ['.txt', '.md', '.log', '.json', '.csv', '.html', '.xml', '.pdf', '.docx', '.xlsx', '.png', '.jpg', '.jpeg', '.webp', '.gif']
  return resolveMediaPath(filePath, config.botFileRoot || '../ai-chat-server/data/bot-files', allowedExts)
}

function normalizeRelativeForRoot(relativePath, baseRoot) {
  const adapterRoot = path.resolve(__dirname, '..')
  const stickerRoot = config.botFileRoots && config.botFileRoots.stickers
    ? path.resolve(config.botFileRoots.stickers)
    : path.resolve(adapterRoot, 'assets/stickers')
  if (path.resolve(baseRoot) === stickerRoot && relativePath.replace(/\\/g, '/').startsWith('assets/stickers/')) {
    return relativePath.replace(/\\/g, '/').substring('assets/stickers/'.length)
  }
  return relativePath
}

function resolveOutboundFilePath(file) {
  const allowedExts = ['.txt', '.md', '.log', '.json', '.csv', '.html', '.xml', '.pdf', '.docx', '.xlsx', '.png', '.jpg', '.jpeg', '.webp', '.gif']
  const adapterRoot = path.resolve(__dirname, '..')
  const roots = config.botFileRoots || {}
  const stickerRoot = roots.stickers || path.resolve(adapterRoot, 'assets/stickers')
  const generatedRoot = roots.generated || path.resolve(adapterRoot, '../ai-chat-server/data/bot-files')
  const fileType = file && file.fileType ? file.fileType : ''
  if (fileType === 'sticker') {
    return resolveMediaPath(file.filePath, stickerRoot, ['.gif', '.png', '.jpg', '.jpeg', '.webp'])
  }
  return resolveMediaPath(file.filePath, generatedRoot, allowedExts)
}

async function sendOutboundFile(target, file) {
  if (!file || !file.filePath) {
    return false
  }
  const fullPath = resolveOutboundFilePath(file)
  if (!fullPath) {
    return false
  }
  try {
    const fileBox = FileBox.fromFile(fullPath, file.fileName || path.basename(fullPath))
    await target.say(fileBox)
    return true
  } catch (error) {
    console.error('发送文件失败：fileName=' + (file.fileName || '') + ', error=' + error.message)
    return false
  }
}

async function sendOutboundFiles(target, files) {
  if (!Array.isArray(files)) {
    return
  }
  for (const file of files) {
    await sendOutboundFile(target, file)
    await sleep(randomInt(300, 800))
  }
}

async function sendResponse(target, data) {
  if (!data || data.needReply !== true) {
    return
  }

  const replyType = data.replyType || 'text'
  if (replyType === 'text') {
    await sleepRandom()
    if (data.reply) {
      await target.say(data.reply)
    }
    return
  }

  if (replyType === 'sticker') {
    await sleepRandom()
    await sendSticker(target, data.stickerPath)
    return
  }

  if (replyType === 'mixed') {
    await sleepRandom()
    if (data.reply) {
      await target.say(data.reply)
    }
    await sleep(randomInt(300, 800))
    await sendSticker(target, data.stickerPath)
    return
  }

  if (replyType === 'file') {
    await sleepRandom()
    await sendOutboundFiles(target, data.files)
    return
  }

  if (replyType === 'mixed_file') {
    await sleepRandom()
    if (data.reply) {
      await target.say(data.reply)
    }
    await sleep(randomInt(300, 800))
    await sendOutboundFiles(target, data.files)
    return
  }

  await sleepRandom()
  if (data.reply) {
    await target.say(data.reply)
  }
}

async function printStartupDebugInfo() {
  if (config.debug && config.debug.printContactInfo === true) {
    try {
      if (bot.Contact && typeof bot.Contact.findAll === 'function') {
        const contacts = await bot.Contact.findAll()
        console.log('启动联系人信息列表，共 ' + contacts.length + ' 个')
        for (const contact of contacts) {
          const info = await getContactInfo(contact)
          console.log('联系人ID：' + info.id + '，联系人昵称：' + info.name + '，联系人备注：' + info.alias)
        }
      }
    } catch (error) {
      console.warn('启动时打印联系人信息失败：' + error.message)
    }
  }

  if (config.debug && config.debug.printRoomInfo === true) {
    try {
      if (bot.Room && typeof bot.Room.findAll === 'function') {
        const rooms = await bot.Room.findAll()
        console.log('启动群聊信息列表，共 ' + rooms.length + ' 个')
        for (const room of rooms) {
          const roomName = await room.topic()
          const roomId = room.id || ''
          console.log('群ID：' + roomId + '，群名：' + roomName)
          refreshRoomMemberSnapshot(room, roomName, roomId, 'startup').catch(function (error) {
            console.warn('启动时刷新群成员快照失败：' + error.message)
          })
        }
      }
    } catch (error) {
      console.warn('启动时打印群聊信息失败：' + error.message)
    }
  }
}

async function onMessage(msg) {
  try {
    if (msg.self()) {
      return
    }

    if (!isTextMessage(msg)) {
      return
    }

    const room = msg.room()
    if (room) {
      await handleRoomMessage(msg, room)
    } else {
      await handlePrivateMessage(msg)
    }
  } catch (error) {
    console.error('处理消息失败：', error)
  }
}

async function handleRoomMessage(msg, room) {
  try {
    const roomName = await room.topic()
    const roomId = room.id || ''
    const talker = getTalker(msg)
    if (!talker) {
      return
    }

    refreshRoomMemberSnapshot(room, roomName, roomId, 'message').catch(function (error) {
      console.warn('刷新群成员快照失败：' + error.message)
    })

    const senderProfile = await resolveRoomSenderProfile(room, talker, msg)
    const rawText = msg.text() || ''
    const content = normalizeText(rawText)
    let isMentionMe = false
    if (typeof msg.mentionSelf === 'function') {
      try {
        isMentionMe = await msg.mentionSelf()
      } catch (error) {
        isMentionMe = false
      }
    }

    console.log('收到群聊文本：roomName=' + roomName
      + ', roomId=' + roomId
      + ', senderId=' + senderProfile.senderId
      + ', senderName=' + senderProfile.senderName
      + ', roomAlias=' + senderProfile.roomAlias
      + ', senderNameSource=' + senderProfile.senderNameSource
      + ', contentLength=' + content.length
      + ', atBot=' + isMentionMe)

    const data = await callJavaApi({
      wxMessageId: msg.id || '',
      chatType: 'room',
      roomId: roomId,
      roomName: roomName,
      contactId: null,
      contactName: senderProfile.contactName || null,
      contactAlias: senderProfile.contactAlias || null,
      senderId: senderProfile.senderId,
      senderName: senderProfile.senderName,
      senderAlias: senderProfile.senderAlias,
      roomMemberName: senderProfile.roomMemberName,
      roomAlias: senderProfile.roomAlias,
      senderNameSource: senderProfile.senderNameSource,
      userName: senderProfile.senderName,
      messageType: 'text',
      content: content,
      rawContent: rawText,
      atBot: isMentionMe,
      fromSelf: false,
      createTime: nowText()
    })

    await sendResponse(room, data)
  } catch (error) {
    console.error('处理群消息异常：', error)
  }
}

async function handlePrivateMessage(msg) {
  try {
    const talker = getTalker(msg)
    if (!talker) {
      return
    }

    const contactInfo = await getContactInfo(talker)
    const text = normalizeText(msg.text())
    const displayName = contactInfo.alias || contactInfo.name || ('未知联系人_' + shortId(contactInfo.id))
    const source = contactInfo.alias ? 'contact_alias' : (contactInfo.name ? 'contact_name' : 'fallback_id')

    console.log('收到私聊文本：contactId=' + contactInfo.id
      + ', contactName=' + displayName
      + ', contactAlias=' + contactInfo.alias
      + ', senderNameSource=' + source
      + ', contentLength=' + text.length)

    const data = await callJavaApi({
      wxMessageId: msg.id || '',
      chatType: 'private',
      contactId: contactInfo.id,
      contactName: displayName,
      contactAlias: contactInfo.alias,
      senderId: contactInfo.id,
      senderName: displayName,
      senderAlias: contactInfo.alias,
      senderNameSource: source,
      userName: displayName,
      messageType: 'text',
      content: text,
      rawContent: text,
      atBot: false,
      fromSelf: false,
      createTime: nowText()
    })

    await sendResponse(talker, data)
  } catch (error) {
    console.error('处理私聊消息异常：', error)
  }
}

bot
  .on('scan', function onScan(qrcode, status) {
    if (status === ScanStatus.Waiting || status === ScanStatus.Timeout) {
      console.log('请使用微信小号扫码登录：')
      qrcodeTerminal.generate(qrcode, { small: true })
    }
    console.log('扫码状态：' + ScanStatus[status] + '，status=' + status)
  })
  .on('login', async function onLogin(user) {
    console.log('登录成功：' + user.name())
    await printStartupDebugInfo()
  })
  .on('logout', function onLogout(user) {
    console.log('已退出登录：' + user.name())
  })
  .on('error', function onError(error) {
    if (isWechat4uTransientContactError(error)) {
      logSuppressedWechat4uError('未知群', 30)
      return
    }
    console.error('机器人异常：', error)
  })
  .on('message', onMessage)

bot.start()
  .then(function onStart() {
    console.log('Node 微信机器人已启动，等待扫码登录')
  })
  .catch(function onStartError(error) {
    console.error('机器人启动失败：', error)
  })
