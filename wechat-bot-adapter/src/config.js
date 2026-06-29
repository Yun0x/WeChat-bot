const path = require('path')

function positiveNumber(value, fallback) {
  const parsed = Number(value)
  return Number.isFinite(parsed) && parsed > 0 ? parsed : fallback
}

const javaApiTimeoutMs = positiveNumber(process.env.JAVA_API_TIMEOUT_MS, 180000)
const javaApiLongTaskTimeoutMs = positiveNumber(process.env.JAVA_API_LONG_TASK_TIMEOUT_MS, 600000)

module.exports = {
  javaApiUrl: process.env.JAVA_API_URL || 'http://127.0.0.1:8080/wechat-bot/entrance',
  javaApiTimeoutMs: javaApiTimeoutMs,
  javaApiLongTaskTimeoutMs: javaApiLongTaskTimeoutMs,

  replyDelay: {
    minMs: 800,
    maxMs: 1900
  },

  mediaRoot: 'assets/stickers',

  botFileRoot: '../ai-chat-server/data/bot-files',

  botFileRoots: {
    stickers: path.resolve(__dirname, '../assets/stickers'),
    generated: path.resolve(__dirname, '../../ai-chat-server/data/bot-files')
  },

  roomMemberSnapshot: {
    enabled: false,
    startupRefresh: false,
    refreshOnMessage: false,
    refreshIntervalMs: 10 * 60 * 1000,
    failureBackoffMs: 30 * 60 * 1000
  },

  debug: {
    printContactInfo: true,
    printRoomInfo: true
  }
}
