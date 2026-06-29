const axios = require('axios')
const config = require('./config')

const longTaskPrefixes = ['/总结内容', '/生成文件', '/AI生成文件', '/生成文档']

function timeoutForPayload(payload) {
  const content = payload && payload.content ? String(payload.content).trim() : ''
  const isLongTask = longTaskPrefixes.some(function (prefix) {
    return content.startsWith(prefix)
  })
  if (isLongTask) {
    return config.javaApiLongTaskTimeoutMs || config.javaApiTimeoutMs || 600000
  }
  return config.javaApiTimeoutMs || 180000
}

async function callJavaApi(payload) {
  const timeoutMs = timeoutForPayload(payload)
  const traceId = payload && (payload.traceId || payload.wxMessageId) ? (payload.traceId || payload.wxMessageId) : 'unknown'
  const messageType = payload && payload.messageType ? payload.messageType : 'unknown'
  try {
    const response = await axios.post(config.javaApiUrl, payload, {
      timeout: timeoutMs,
      headers: {
        'Content-Type': 'application/json'
      }
    })

    const body = response.data
    if (!body || typeof body.needReply !== 'boolean') {
      throw new Error('Java 返回结构异常，缺少 needReply')
    }

    return body
  } catch (error) {
    if (error.response) {
      throw new Error('调用 Java 入口失败：HTTP ' + error.response.status + '，返回：' + JSON.stringify(error.response.data))
    }

    if (error.code === 'ECONNABORTED') {
      throw new Error('调用 Java 超时：timeout=' + timeoutMs + 'ms, traceId=' + traceId + ', messageType=' + messageType)
    }

    throw new Error('调用 Java 入口失败：' + error.message)
  }
}

module.exports = {
  callJavaApi
}
