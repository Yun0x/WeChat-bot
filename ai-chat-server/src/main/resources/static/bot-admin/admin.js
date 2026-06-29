let token = localStorage.getItem('botAdminToken') || ''
let eventSource = null
let realtimeRenderTimer = null
let searchRenderTimers = {}
const TABLE_RENDER_LIMIT = 240

const loginPanel = document.getElementById('loginPanel')
const appPanel = document.getElementById('appPanel')
const loginMsg = document.getElementById('loginMsg')
const toastWrap = document.getElementById('toastWrap')
const globalLoading = document.getElementById('globalLoading')
const sideNav = document.getElementById('sideNav')
const content = document.getElementById('content')
const pageTitle = document.getElementById('pageTitle')
const pageDesc = document.getElementById('pageDesc')
const versionBadge = document.getElementById('versionBadge')

const navItems = [
  ['dashboard', '首页仪表盘', '配置版本、身份状态和今日消息概览'],
  ['rooms', '群聊配置', '回复策略、冷却、概率、别名和开关'],
  ['contacts', '私聊配置', '联系人开关、上下文和个性化人设'],
  ['personas', '人设管理', '按类型和作用范围管理人设'],
  ['identities', '身份档案', '查看所有说过话的人并手动绑定'],
  ['realtime', '实时记录', '机器人当前正在发生什么'],
  ['commands', '命令设置', '微信内命令和回复策略选项'],
  ['media', '表情包/媒体', '表情包触发词和资源开关'],
  ['summary', '总结设置', '总结命令与上下文范围'],
  ['system', '系统配置', '配置快照、全局参数和热更新']
]

const state = {
  active: 'dashboard',
  dashboard: {},
  rooms: [],
  contacts: [],
  personas: [],
  identities: [],
  media: [],
  commands: [],
  realtimeEvents: [],
  realtimeStats: {},
  realtimeStatus: '已断开',
  realtimeLastServerTime: '',
  realtimeFilter: 'ALL',
  realtimeExpanded: {},
  replyPolicies: [],
  personaScopes: [],
  roomOptions: [],
  contactOptions: [],
  identityOptions: [],
  personaOptions: [],
  pending: 0,
  tags: []
}

function api(url, options) {
  options = options || {}
  options.headers = options.headers || {}
  options.headers['Content-Type'] = 'application/json'
  if (token) options.headers['X-Admin-Token'] = token
  setBusy(true)
  return fetch(url, options).then(function (res) {
    return res.json().catch(function () { return {} })
  }).then(function (body) {
    if (!body || body.code !== 200) {
      if (body && body.code === 401) logout(false)
      throw new Error(body && body.message ? body.message : '请求失败')
    }
    return body.data
  }).finally(function () {
    setBusy(false)
  })
}

function setBusy(loading) {
  state.pending += loading ? 1 : -1
  if (state.pending < 0) state.pending = 0
  globalLoading.classList.toggle('hidden', state.pending === 0)
}

function showLogin() {
  appPanel.classList.add('hidden')
  loginPanel.classList.remove('hidden')
}

function showApp() {
  loginPanel.classList.add('hidden')
  appPanel.classList.remove('hidden')
  renderNav()
  loadReferenceData()
    .catch(function (error) {
      toast('基础配置选项加载失败，页面已进入降级模式：' + error.message, 'error')
    })
    .then(function () { navigate(state.active || 'dashboard') })
}

function logout(showMessage) {
  token = ''
  localStorage.removeItem('botAdminToken')
  closeRealtimeEvents()
  showLogin()
  if (showMessage !== false) toast('已退出登录', 'info')
}

document.getElementById('loginBtn').onclick = function () {
  loginMsg.classList.add('hidden')
  api('/api/admin/login', {
    method: 'POST',
    body: JSON.stringify({
      username: document.getElementById('username').value,
      password: document.getElementById('password').value
    })
  }).then(function (data) {
    token = data.token
    localStorage.setItem('botAdminToken', token)
    showApp()
  }).catch(function (error) {
    loginMsg.textContent = error.message
    loginMsg.classList.remove('hidden')
  })
}

document.getElementById('password').addEventListener('keydown', function (event) {
  if (event.key === 'Enter') document.getElementById('loginBtn').click()
})

document.getElementById('logoutBtn').onclick = function () { logout(true) }
document.getElementById('reloadBtn').onclick = function () {
  api('/api/admin/config/reload', { method: 'POST', body: '{}' }).then(function () {
    toast('配置已重载，下一条消息生效', 'success')
    return loadDashboard()
  }).then(renderDashboard).catch(showError)
}

function renderNav() {
  sideNav.innerHTML = navItems.map(function (item) {
    return '<button class="nav-button' + (item[0] === state.active ? ' active' : '') + '" data-page="' + item[0] + '" type="button">'
      + '<span class="nav-dot"></span><span>' + item[1] + '</span></button>'
  }).join('')
  document.querySelectorAll('.nav-button').forEach(function (button) {
    button.onclick = function () { navigate(button.getAttribute('data-page')) }
  })
}

function navigate(page) {
  if (!navItems.some(function (item) { return item[0] === page })) {
    page = 'dashboard'
  }
  state.active = page
  renderNav()
  const meta = navItems.find(function (item) { return item[0] === page })
  pageTitle.textContent = meta[1]
  pageDesc.textContent = meta[2]
  content.innerHTML = '<div class="empty">正在加载...</div>'
  const loaders = {
    dashboard: function () { return loadDashboard().then(renderDashboard) },
    rooms: function () { return loadRooms().then(renderRooms) },
    contacts: function () { return loadContacts().then(renderContacts) },
    personas: function () { return loadPersonas().then(renderPersonas) },
    identities: function () { return loadIdentities().then(renderIdentities) },
    realtime: function () { return loadRealtime().then(renderRealtime) },
    commands: function () { return loadCommands().then(renderCommands) },
    media: function () { return loadMedia().then(renderMedia) },
    summary: function () { renderSummary() },
    system: function () { renderSystem() }
  }
  Promise.resolve(loaders[page]()).catch(function (error) {
    showPageError(page, error)
  })
}

function loadReferenceData() {
  return Promise.all([
    api('/api/admin/options/reply-policies').then(function (data) { state.replyPolicies = data || [] }).catch(function () { state.replyPolicies = defaultReplyPolicies() }),
    api('/api/admin/options/persona-scopes').then(function (data) { state.personaScopes = data || [] }).catch(function () { state.personaScopes = defaultPersonaScopes() }),
    api('/api/admin/rooms/options').then(function (data) { state.roomOptions = data || [] }).catch(function () {}),
    api('/api/admin/contacts/options').then(function (data) { state.contactOptions = data || [] }).catch(function () {}),
    api('/api/admin/identities/options').then(function (data) { state.identityOptions = data || [] }).catch(function () {}),
    api('/api/admin/personas/options').then(function (data) { state.personaOptions = data || [] }).catch(function () {})
  ])
}

function defaultReplyPolicies() {
  return [
    { value: 'MENTION_ONLY', label: '只在 @ 时回复' },
    { value: 'SMART', label: '智能判断' },
    { value: 'ALWAYS', label: '总是回复' }
  ]
}

function defaultPersonaScopes() {
  return [
    { type: 1, value: 'ROOM_DEFAULT', label: '群聊默认' },
    { type: 1, value: 'ROOM_SPECIFIC', label: '指定群聊' },
    { type: 1, value: 'ROOM_MEMBER', label: '指定群成员' },
    { type: 2, value: 'PRIVATE_DEFAULT', label: '私聊默认' },
    { type: 2, value: 'PRIVATE_CONTACT', label: '指定联系人' }
  ]
}

function showPageError(page, error) {
  const current = navItems.find(function (item) { return item[0] === page }) || navItems[0]
  content.innerHTML = '<div class="card error-card">'
    + '<h2>' + esc(current[1]) + '加载失败</h2>'
    + '<p>' + esc(error && error.message ? error.message : String(error)) + '</p>'
    + '<div class="grid three">'
    + actionCard('回到首页', '打开仪表盘继续检查后台连接状态。', '打开', 'dashboard')
    + actionCard('实时记录', '查看机器人当前是否仍有事件进入。', '打开', 'realtime')
    + actionCard('系统配置', '查看配置快照或重载配置。', '打开', 'system')
    + '</div></div>'
  bindActionCards()
}

function loadDashboard() {
  return api('/api/admin/dashboard').then(function (data) {
    state.dashboard = data || {}
    versionBadge.textContent = 'version ' + (state.dashboard.configVersion || '-')
  })
}

function loadRooms() {
  return api('/api/admin/rooms').then(function (data) { state.rooms = data || [] })
}

function loadContacts() {
  return api('/api/admin/contacts').then(function (data) { state.contacts = data || [] })
}

function loadPersonas() {
  return api('/api/admin/personas').then(function (data) { state.personas = data || [] })
}

function loadIdentities() {
  return api('/api/admin/identities').then(function (data) { state.identities = data || [] })
}

function loadMedia() {
  return api('/api/admin/media').then(function (data) { state.media = data || [] })
}

function loadCommands() {
  return api('/api/admin/commands').then(function (data) { state.commands = data || [] })
}

function loadRealtime() {
  return Promise.all([
    api('/api/admin/events/recent?limit=100').then(function (data) { state.realtimeEvents = data || [] }).catch(function () { state.realtimeEvents = [] }),
    api('/api/admin/events/stats').then(function (data) { state.realtimeStats = data || {} }).catch(function () { state.realtimeStats = { todayInboundCount: 0, todayReplyCount: 0, todayCommandCount: 0, todayErrorCount: 0, lastEventTime: null } })
  ])
}

function renderDashboard() {
  const d = state.dashboard
  content.innerHTML = '<div class="grid four">'
    + metric('配置版本', d.configVersion)
    + metric('群聊配置', d.roomCount)
    + metric('身份档案', d.identityCount)
    + metric('未知身份', d.unknownIdentityCount, d.unknownIdentityCount > 0 ? 'warn' : 'good')
    + metric('私聊联系人', d.contactCount)
    + metric('人设数量', d.personaCount)
    + metric('今日消息', d.todayMessageCount)
    + metric('热更新', '2 秒内', 'good')
    + '</div>'
    + '<div class="card"><div class="card-head"><div><h2>当前重点</h2><p>优先处理未知身份和群名别名，避免长期出现未知成员。</p></div></div>'
    + '<div class="grid three">'
    + actionCard('身份档案', '把未知成员手动绑定为真实昵称。', '去处理', 'identities')
    + actionCard('群聊配置', '用选择器设置 MENTION_ONLY / SMART / ALWAYS。', '去配置', 'rooms')
    + actionCard('人设管理', '按 type 和 scope 绑定群、联系人或身份。', '去管理', 'personas')
    + '</div></div>'
  bindActionCards()
}

function renderRooms() {
  content.innerHTML = '<div class="card"><div class="card-head"><div><h2>群聊配置</h2><p>回复策略使用选择器，群别名使用标签，不需要手写 code。</p></div><button class="button primary" id="newRoom">新增群配置</button></div>'
    + toolbar('roomSearch', '搜索群名、别名或回复策略')
    + table(['群名', '别名', 'AI', '回复策略', '概率', '冷却', '总结', '表情包', '操作'], filterRows(state.rooms, 'roomSearch').map(roomRow))
    + '</div>'
  document.getElementById('newRoom').onclick = function () { openRoomDrawer({ enabled: 1, aiEnabled: 0, replyPolicy: 'SMART', allowNoMention: 1, replyProbability: 1, cooldownSeconds: 8, memberCooldownSeconds: 5, maxReplyPerHour: 30, contextLimit: 30, memberContextLimit: 20, summaryEnabled: 1, stickerEnabled: 1 }) }
  bindSearch('roomSearch', renderRooms)
  bindRowButtons('edit-room', state.rooms, openRoomDrawer)
}

function roomRow(row, index) {
  return [
    esc(row.roomName),
    tagsText(row.aliasNames),
    badge(row.aiEnabled, '允许', '关闭'),
    policyLabel(row.replyPolicy || row.replyMode),
    esc(row.replyProbability == null ? '-' : row.replyProbability),
    esc((row.cooldownSeconds || 0) + 's / ' + (row.memberCooldownSeconds || row.userCooldownSeconds || 0) + 's'),
    badge(row.summaryEnabled, '开', '关'),
    badge(row.stickerEnabled, '开', '关'),
    '<button class="button secondary edit-room" data-index="' + rowIndex(row, index) + '">编辑</button>'
  ]
}

function openRoomDrawer(row) {
  state.tags = splitTags(row.aliasNames)
  openDrawer('编辑群聊配置', '<div class="grid two">'
    + field('群名称', input('roomName', row.roomName || '', '例如：啊这'))
    + field('群稳定 key', input('roomKey', row.roomKey || row.stableKey || '', '留空自动生成'))
    + '</div>'
    + '<div class="grid two">'
    + switchField('enabled', '启用群配置', '关闭后仅记录消息', on(row.enabled))
    + switchField('aiEnabled', '允许 AI 回复', '陌生群建议先关闭', on(row.aiEnabled))
    + switchField('allowNoMention', '允许非 @ 回复', 'SMART 模式下生效', on(row.allowNoMention || row.noMentionReplyEnabled))
    + switchField('summaryEnabled', '总结功能', '允许 /总结', on(row.summaryEnabled))
    + switchField('stickerEnabled', '表情包', '允许发送表情资源', on(row.stickerEnabled))
    + '</div>'
    + '<div class="grid two">'
    + field('回复策略', select('replyPolicy', state.replyPolicies, row.replyPolicy || row.replyMode || 'SMART'))
    + field('回复概率', input('replyProbability', row.replyProbability == null ? 1 : row.replyProbability, '0 到 1', 'number', '0', '1', '0.05'))
    + field('群冷却秒数', input('cooldownSeconds', row.cooldownSeconds || 8, '', 'number'))
    + field('成员冷却秒数', input('memberCooldownSeconds', row.memberCooldownSeconds || row.userCooldownSeconds || 5, '', 'number'))
    + field('每小时最多回复', input('maxReplyPerHour', row.maxReplyPerHour || 30, '', 'number'))
    + field('群上下文条数', input('contextLimit', row.contextLimit || 30, '', 'number'))
    + '</div>'
    + field('群别名', tagInput())
    + '<input id="roomId" type="hidden" value="' + esc(row.id || '') + '">',
    function () {
      const body = {
        id: numberValue('roomId'),
        roomName: value('roomName'),
        roomKey: value('roomKey') || ('room:' + value('roomName')),
        aliasNames: state.tags.join(','),
        enabled: checked('enabled') ? 1 : 0,
        aiEnabled: checked('aiEnabled') ? 1 : 0,
        replyPolicy: value('replyPolicy'),
        allowNoMention: checked('allowNoMention') ? 1 : 0,
        cooldownSeconds: numberValue('cooldownSeconds'),
        memberCooldownSeconds: numberValue('memberCooldownSeconds'),
        maxReplyPerHour: numberValue('maxReplyPerHour'),
        replyProbability: Number(value('replyProbability') || 1),
        contextLimit: numberValue('contextLimit'),
        memberContextLimit: row.memberContextLimit || 20,
        summaryEnabled: checked('summaryEnabled') ? 1 : 0,
        stickerEnabled: checked('stickerEnabled') ? 1 : 0
      }
      return api('/api/admin/rooms/save', { method: 'POST', body: JSON.stringify(body) }).then(function () {
        toast('群聊配置已保存', 'success')
        closeDrawer()
        return loadReferenceData().then(function () { return loadRooms().then(renderRooms) })
      })
    })
  bindTagInput()
}

function renderContacts() {
  content.innerHTML = '<div class="card"><div class="card-head"><div><h2>私聊配置</h2><p>联系人配置只保留开关、上下文和展示信息，人设绑定在人设管理中完成。</p></div><button class="button primary" id="newContact">新增联系人</button></div>'
    + toolbar('contactSearch', '搜索联系人或备注')
    + table(['联系人', '备注', 'AI', '上下文', '总结', '表情包', '操作'], filterRows(state.contacts, 'contactSearch').map(contactRow))
    + '</div>'
  document.getElementById('newContact').onclick = function () { openContactDrawer({ enabled: 1, aiEnabled: 1, contextLimit: 50, summaryEnabled: 1, stickerEnabled: 1 }) }
  bindSearch('contactSearch', renderContacts)
  bindRowButtons('edit-contact', state.contacts, openContactDrawer)
}

function contactRow(row, index) {
  return [
    esc(row.contactName || row.displayName),
    esc(row.aliasName || '-'),
    badge(row.aiEnabled, '允许', '关闭'),
    esc(row.contextLimit || 50),
    badge(row.summaryEnabled, '开', '关'),
    badge(row.stickerEnabled, '开', '关'),
    '<button class="button secondary edit-contact" data-index="' + rowIndex(row, index) + '">编辑</button>'
  ]
}

function openContactDrawer(row) {
  openDrawer('编辑私聊配置', '<div class="grid two">'
    + field('联系人昵称', input('contactName', row.contactName || row.displayName || '', '例如：测试联系人'))
    + field('联系人 key', input('contactKey', row.contactKey || row.stableKey || '', '留空自动生成'))
    + field('备注名', input('aliasName', row.aliasName || '', '可选'))
    + field('上下文条数', input('contextLimit', row.contextLimit || 50, '', 'number'))
    + '</div><div class="grid two">'
    + switchField('enabled', '启用联系人', '关闭后只记录消息', on(row.enabled))
    + switchField('aiEnabled', '允许 AI 回复', '私聊默认开启', on(row.aiEnabled))
    + switchField('summaryEnabled', '总结功能', '允许 /总结', on(row.summaryEnabled))
    + switchField('stickerEnabled', '表情包', '允许发送表情资源', on(row.stickerEnabled))
    + '</div><input id="contactId" type="hidden" value="' + esc(row.id || '') + '">',
    function () {
      const body = {
        id: numberValue('contactId'),
        contactName: value('contactName'),
        contactKey: value('contactKey') || ('private:' + value('contactName')),
        aliasName: value('aliasName'),
        contextLimit: numberValue('contextLimit'),
        enabled: checked('enabled') ? 1 : 0,
        aiEnabled: checked('aiEnabled') ? 1 : 0,
        summaryEnabled: checked('summaryEnabled') ? 1 : 0,
        stickerEnabled: checked('stickerEnabled') ? 1 : 0
      }
      return api('/api/admin/contacts/save', { method: 'POST', body: JSON.stringify(body) }).then(function () {
        toast('私聊配置已保存', 'success')
        closeDrawer()
        return loadReferenceData().then(function () { return loadContacts().then(renderContacts) })
      })
    })
}

function renderPersonas() {
  content.innerHTML = '<div class="grid two">'
    + '<div class="card"><div class="card-head"><div><h2>人设管理</h2><p>先选类型，再选作用范围；绑定对象通过选择器完成。</p></div></div>'
    + personaForm()
    + '</div>'
    + '<div class="card"><div class="card-head"><div><h2>已有 人设</h2><p>不会显示完整内容，只展示长度和绑定对象。</p></div><button class="button secondary" id="refreshPersonas">刷新</button></div>'
    + toolbar('personaSearch', '搜索人设名称、范围或对象')
    + table(['名称', '类型', '范围', '绑定对象', '启用', '优先级', '内容长度', '操作'], filterRows(state.personas, 'personaSearch').map(personaRow))
    + '</div></div>'
  bindPersonaForm()
  bindSearch('personaSearch', renderPersonas)
  bindRowButtons('edit-persona', state.personas, function (row) {
    setPersonaForm(row)
    window.scrollTo({ top: 0, behavior: 'smooth' })
  })
  document.getElementById('refreshPersonas').onclick = function () { loadPersonas().then(renderPersonas) }
}

function personaForm() {
  return '<div class="grid">'
    + '<div><div class="field-label">1. 人设类型</div><div class="segmented" id="personaTypeSegments">'
    + '<button class="segment active" data-type="1" type="button">群聊人设</button>'
    + '<button class="segment" data-type="2" type="button">私聊人设</button></div></div>'
    + field('2. 作用范围', '<select id="personaScope"></select>')
    + field('3. 绑定对象', '<select id="personaTarget"></select>')
    + field('4. 人设名称', input('personaName', '', '留空将自动命名'))
    + field('5. 人设内容', '<textarea id="personaContent" placeholder="这里写人设内容。后台会自动生成人设编码。"></textarea>')
    + '<div class="grid two">'
    + switchField('personaEnabled', '启用人设', '关闭后不会被解析', true)
    + field('优先级', input('personaPriority', '100', '数字越小越优先', 'number'))
    + '</div>'
    + '<input id="personaId" type="hidden">'
    + '<div><button class="button primary" id="savePersona" type="button">保存人设</button> <button class="button secondary" id="previewPersona" type="button">预览</button> <button class="button ghost" id="resetPersona" type="button">清空</button></div>'
    + '</div>'
}

function bindPersonaForm() {
  document.querySelectorAll('#personaTypeSegments .segment').forEach(function (btn) {
    btn.onclick = function () {
      document.querySelectorAll('#personaTypeSegments .segment').forEach(function (item) { item.classList.remove('active') })
      btn.classList.add('active')
      refreshPersonaScopes()
    }
  })
  document.getElementById('personaScope').onchange = refreshPersonaTargets
  document.getElementById('savePersona').onclick = savePersona
  document.getElementById('previewPersona').onclick = function () {
    api('/api/admin/personas/preview', { method: 'POST', body: JSON.stringify({ content: value('personaContent') }) })
      .then(function (data) { toast('内容长度 ' + data.contentLength + '，' + data.tips, 'info') })
      .catch(showError)
  }
  document.getElementById('resetPersona').onclick = function () { setPersonaForm({}) }
  refreshPersonaScopes()
}

function refreshPersonaScopes() {
  const type = Number(document.querySelector('#personaTypeSegments .segment.active').getAttribute('data-type'))
  const scopes = state.personaScopes.filter(function (item) { return Number(item.type) === type })
  const selectEl = document.getElementById('personaScope')
  selectEl.innerHTML = scopes.map(function (item) { return '<option value="' + item.value + '">' + item.label + '</option>' }).join('')
  refreshPersonaTargets()
}

function refreshPersonaTargets(selected) {
  const scope = value('personaScope')
  const target = document.getElementById('personaTarget')
  let options = []
  if (scope === 'ROOM_SPECIFIC') options = state.roomOptions
  if (scope === 'ROOM_MEMBER') options = state.identityOptions.filter(function (item) { return item.identityType === 'ROOM_MEMBER' || item.identity_type === 'ROOM_MEMBER' })
  if (scope === 'PRIVATE_CONTACT') options = state.contactOptions
  if (!options.length) {
    target.innerHTML = '<option value="">默认人设，无需绑定对象</option>'
    target.disabled = true
    return
  }
  target.disabled = false
  target.innerHTML = '<option value="">请选择绑定对象</option>' + options.map(function (item) {
    const label = item.label || item.room_name || item.contact_name || item.display_name || item.value
    return '<option value="' + item.value + '"' + (String(selected || '') === String(item.value) ? ' selected' : '') + '>' + esc(label) + '</option>'
  }).join('')
}

function setPersonaForm(row) {
  row = row || {}
  document.getElementById('personaId').value = row.id || ''
  const type = Number(row.personaType || row.type || 1)
  document.querySelectorAll('#personaTypeSegments .segment').forEach(function (btn) {
    btn.classList.toggle('active', Number(btn.getAttribute('data-type')) === type)
  })
  refreshPersonaScopes()
  if (row.personaScope) document.getElementById('personaScope').value = row.personaScope
  refreshPersonaTargets(row.targetId)
  document.getElementById('personaName').value = row.personaName || ''
  document.getElementById('personaContent').value = row.content || ''
  document.getElementById('personaPriority').value = row.priority || 100
  document.getElementById('personaEnabled').checked = on(row.enabled == null ? 1 : row.enabled)
}

function savePersona() {
  const type = Number(document.querySelector('#personaTypeSegments .segment.active').getAttribute('data-type'))
  const targetSelect = document.getElementById('personaTarget')
  const body = {
    id: numberValue('personaId'),
    type: type,
    scope: value('personaScope'),
    targetId: targetSelect.disabled || !targetSelect.value ? null : Number(targetSelect.value),
    targetName: targetSelect.disabled ? null : targetSelect.options[targetSelect.selectedIndex].text,
    personaName: value('personaName'),
    content: value('personaContent'),
    enabled: checked('personaEnabled'),
    priority: numberValue('personaPriority') || 100
  }
  api('/api/admin/personas/save', { method: 'POST', body: JSON.stringify(body) }).then(function () {
    toast('人设已保存，配置版本已更新', 'success')
    return loadReferenceData().then(function () { return loadPersonas().then(renderPersonas) })
  }).catch(showError)
}

function personaRow(row, index) {
  return [
    esc(row.personaName),
    row.personaType === 2 ? '私聊' : '群聊',
    scopeLabel(row.personaScope),
    esc(row.targetName || '默认'),
    badge(row.enabled, '启用', '停用'),
    esc(row.priority),
    esc((row.content || '').length),
    '<button class="button secondary edit-persona" data-index="' + rowIndex(row, index) + '">编辑</button>'
  ]
}

function renderIdentities() {
  content.innerHTML = '<div class="card"><div class="card-head"><div><h2>身份档案</h2><p>所有说过话的人都会进入这里；未知成员可手动改名。</p></div><button class="button secondary" id="unknownOnly">只看未知</button></div>'
    + toolbar('identitySearch', '搜索群名、昵称、微信ID或来源')
    + table(['类型', '群名', '昵称', '备注', '最近微信ID', '状态', '来源', '次数', '最后发言', '操作'], filterRows(state.identities, 'identitySearch').map(identityRow))
    + '</div>'
  document.getElementById('unknownOnly').onclick = function () {
    api('/api/admin/identities?unresolved=true').then(function (data) { state.identities = data || []; renderIdentities() })
  }
  bindSearch('identitySearch', renderIdentities)
  bindRowButtons('resolve-identity', state.identities, openIdentityDrawer)
}

function identityRow(row, index) {
  const unresolved = Number(row.unresolved) === 1 || row.unresolved === true
  return [
    row.identity_type === 'PRIVATE_CONTACT' || row.identityType === 'PRIVATE_CONTACT' ? '私聊联系人' : (row.identity_type === 'BOT' ? '机器人' : '群成员'),
    esc(row.room_name || row.roomName || '-'),
    unresolved ? '<span class="badge bad">' + esc(row.display_name || row.displayName) + '</span>' : esc(row.display_name || row.displayName),
    esc(row.alias_name || row.aliasName || '-'),
    esc(row.last_seen_wx_id || row.lastSeenWxId || '-'),
    unresolved ? '<span class="badge bad">未知</span>' : '<span class="badge good">已识别</span>',
    esc(row.name_source || row.nameSource || '-'),
    esc(row.observed_count || row.observedCount || 0),
    esc(row.last_seen_time || row.lastSeenTime || '-'),
    '<button class="button secondary resolve-identity" data-index="' + rowIndex(row, index) + '">绑定/改名</button>'
  ]
}

function openIdentityDrawer(row) {
  openDrawer('绑定或改名', '<p>如果当前是未知成员，填入真实昵称后，后续同一微信ID会优先使用该昵称，并同步升级历史 fallback 消息。</p>'
    + field('当前群名', input('identityRoom', row.room_name || row.roomName || '', '', 'text', '', '', '', true))
    + field('真实昵称', input('identityName', row.display_name || row.displayName || '', '请输入真实昵称'))
    + '<input id="identityId" type="hidden" value="' + esc(row.id || '') + '">',
    function () {
      return api('/api/admin/identities/resolve', { method: 'POST', body: JSON.stringify({ id: numberValue('identityId'), displayName: value('identityName') }) })
        .then(function () {
          toast('身份已更新', 'success')
          closeDrawer()
          return loadReferenceData().then(function () { return loadIdentities().then(renderIdentities) })
        })
    })
}

function renderRealtime() {
  content.innerHTML = '<div class="grid four realtime-stats">'
    + metric('SSE 连接状态', state.realtimeStatus, state.realtimeStatus === '已连接' ? 'good' : (state.realtimeStatus === '重连中' ? 'warn' : 'bad'))
    + metric('今日消息数', state.realtimeStats.todayInboundCount || 0)
    + metric('今日回复数', state.realtimeStats.todayReplyCount || 0)
    + metric('今日命令数', state.realtimeStats.todayCommandCount || 0)
    + metric('最近一次事件', state.realtimeStats.lastEventTime || '-')
    + '</div>'
    + '<div class="card realtime-panel"><div class="card-head"><div><h2>实时动态</h2><p>展示给人看的机器人动态，不显示原始控制台日志。</p></div>'
    + '<div class="topbar-actions"><span class="badge">最近一次：' + esc(state.realtimeStats.lastEventTime || '-') + '</span><span class="badge bad">错误：' + esc(state.realtimeStats.todayErrorCount || 0) + '</span><button class="button secondary" id="clearRealtime" type="button">清空当前显示</button></div></div>'
    + '<div class="realtime-controls">'
    + '<div class="realtime-filters" id="realtimeFilters">'
    + filterButton('ALL', '全部')
    + filterButton('INBOUND', '入站消息')
    + filterButton('OUTBOUND', '机器人回复')
    + filterButton('COMMAND', '命令')
    + filterButton('SUMMARY', '总结')
    + filterButton('MEDIA', '文件/表情')
    + filterButton('ERROR', '错误')
    + '</div>'
    + '<input id="realtimeSearch" placeholder="按群名、联系人、发送人昵称或内容关键词搜索">'
    + '<select id="realtimeCurrentRoom"><option value="">选择当前群</option>' + state.roomOptions.map(function (room) { return '<option value="' + esc(room.roomName || room.label || room.value) + '">' + esc(room.roomName || room.label || room.value) + '</option>' }).join('') + '</select>'
    + '</div>'
    + '<div class="realtime-switches">'
    + switchInline('realtimeAutoScroll', '自动滚动到底部', true)
    + switchInline('realtimeOnlyCurrent', '只看当前群', false)
    + switchInline('realtimeHideReplies', '隐藏机器人回复', false)
    + switchInline('realtimeHideNoReply', '隐藏 cache_only / 不回复记录', true)
    + '</div>'
    + '<div class="timeline" id="realtimeList"></div></div>'
  bindRealtimeControls()
  renderRealtimeList()
  connectRealtimeEvents()
}

function renderCommands() {
  content.innerHTML = '<div class="card"><div class="card-head"><div><h2>微信内命令</h2><p>命令定义由后端统一注册，当前页面只读展示。</p></div><span class="badge">共 ' + esc(state.commands.length) + ' 条</span></div>'
    + table(['命令', '别名', '分类', '描述', '用法', '管理员', '调用 AI', '启用'], state.commands.map(commandRow))
    + '</div>'
    + '<div class="card"><h2>回复策略选项</h2><p>群聊页面使用这些枚举保存。</p>'
    + state.replyPolicies.map(function (p) { return '<div class="switch-row"><strong>' + p.label + '</strong><span>' + p.value + '</span></div>' }).join('')
    + '</div>'
}

function commandRow(row) {
  return [
    '<code>' + esc(row.command) + '</code>',
    esc((row.aliases || []).join('，') || '-'),
    '<span class="badge">' + esc(row.category || '-') + '</span>',
    esc(row.description || '-'),
    '<pre class="inline-pre">' + esc(row.usage || '-') + '</pre>',
    row.adminRequired ? '<span class="badge warn">需要</span>' : '<span class="badge good">不需要</span>',
    row.aiCalled ? '<span class="badge warn">会调用</span>' : '<span class="badge good">不调用</span>',
    row.enabled ? '<span class="badge good">启用</span>' : '<span class="badge bad">停用</span>'
  ]
}

function filterButton(value, label) {
  return '<button class="segment realtime-filter' + (state.realtimeFilter === value ? ' active' : '') + '" data-filter="' + value + '" type="button">' + label + '</button>'
}

function switchInline(id, title, active) {
  return '<label class="inline-switch"><input id="' + id + '" type="checkbox" ' + (active ? 'checked' : '') + '><span>' + title + '</span></label>'
}

function bindRealtimeControls() {
  document.querySelectorAll('.realtime-filter').forEach(function (button) {
    button.onclick = function () {
      state.realtimeFilter = button.getAttribute('data-filter')
      document.querySelectorAll('.realtime-filter').forEach(function (item) { item.classList.remove('active') })
      button.classList.add('active')
      renderRealtimeList()
    }
  })
  const search = document.getElementById('realtimeSearch')
  const room = document.getElementById('realtimeCurrentRoom')
  const autoScroll = document.getElementById('realtimeAutoScroll')
  const onlyCurrent = document.getElementById('realtimeOnlyCurrent')
  const hideReplies = document.getElementById('realtimeHideReplies')
  const hideNoReply = document.getElementById('realtimeHideNoReply')
  if (search) search.oninput = renderRealtimeList
  if (room) room.onchange = renderRealtimeList
  if (autoScroll) autoScroll.onchange = renderRealtimeList
  if (onlyCurrent) onlyCurrent.onchange = renderRealtimeList
  if (hideReplies) hideReplies.onchange = renderRealtimeList
  if (hideNoReply) hideNoReply.onchange = renderRealtimeList
  const clear = document.getElementById('clearRealtime')
  if (clear) clear.onclick = function () {
    state.realtimeEvents = []
    state.realtimeExpanded = {}
    renderRealtimeList()
  }
}

function connectRealtimeEvents() {
  if (!token || typeof EventSource === 'undefined') return
  if (eventSource && eventSource.readyState !== EventSource.CLOSED) return
  setRealtimeStatus('重连中')
  eventSource = new EventSource('/api/admin/events/stream?token=' + encodeURIComponent(token))
  eventSource.addEventListener('connected', function (event) {
    const data = parseEventData(event)
    state.realtimeLastServerTime = data.serverTime || ''
    setRealtimeStatus('已连接')
  })
  eventSource.addEventListener('heartbeat', function (event) {
    const data = parseEventData(event)
    state.realtimeLastServerTime = data.serverTime || ''
    setRealtimeStatus('已连接')
  })
  eventSource.addEventListener('bot_event', function (event) {
    addRealtimeEvent(parseEventData(event))
  })
  eventSource.onerror = function () {
    setRealtimeStatus('重连中')
    if (eventSource && eventSource.readyState === EventSource.CLOSED) {
      closeRealtimeEvents()
      setTimeout(connectRealtimeEvents, 2000)
    }
  }
}

function closeRealtimeEvents() {
  if (eventSource) {
    eventSource.close()
    eventSource = null
  }
  state.realtimeStatus = '已断开'
}

function parseEventData(event) {
  try {
    return event && event.data ? JSON.parse(event.data) : {}
  } catch (error) {
    return {}
  }
}

function setRealtimeStatus(status) {
  state.realtimeStatus = status
  refreshRealtimeStatsCards()
}

function refreshRealtimeStatsCards() {
  if (state.active === 'realtime') {
    const cards = document.querySelector('.realtime-stats')
    if (cards) {
      cards.innerHTML = metric('SSE 连接状态', state.realtimeStatus, state.realtimeStatus === '已连接' ? 'good' : (state.realtimeStatus === '重连中' ? 'warn' : 'bad'))
        + metric('今日消息数', state.realtimeStats.todayInboundCount || 0)
        + metric('今日回复数', state.realtimeStats.todayReplyCount || 0)
        + metric('今日命令数', state.realtimeStats.todayCommandCount || 0)
        + metric('最近一次事件', state.realtimeStats.lastEventTime || '-')
    }
  }
}

function addRealtimeEvent(event) {
  if (!event || !event.eventType) return
  state.realtimeEvents.push(event)
  if (state.realtimeEvents.length > 300) {
    state.realtimeEvents.splice(0, state.realtimeEvents.length - 300)
  }
  state.realtimeStats.lastEventTime = event.createTime || state.realtimeStats.lastEventTime
  if (event.eventType === 'INBOUND') state.realtimeStats.todayInboundCount = Number(state.realtimeStats.todayInboundCount || 0) + 1
  if (event.eventType === 'OUTBOUND') state.realtimeStats.todayReplyCount = Number(state.realtimeStats.todayReplyCount || 0) + 1
  if (event.eventType === 'COMMAND') state.realtimeStats.todayCommandCount = Number(state.realtimeStats.todayCommandCount || 0) + 1
  if (event.eventType === 'ERROR') state.realtimeStats.todayErrorCount = Number(state.realtimeStats.todayErrorCount || 0) + 1
  if (state.active === 'realtime') {
    refreshRealtimeStatsCards()
    scheduleRealtimeRender()
  }
}

function scheduleRealtimeRender() {
  if (realtimeRenderTimer) return
  realtimeRenderTimer = setTimeout(function () {
    realtimeRenderTimer = null
    renderRealtimeList()
  }, 80)
}

function renderRealtimeList() {
  const list = document.getElementById('realtimeList')
  if (!list) return
  const events = filteredRealtimeEvents().slice(-180)
  if (!events.length) {
    list.innerHTML = '<div class="empty">暂无匹配动态</div>'
    return
  }
  list.innerHTML = events.map(realtimeEventCard).join('')
  list.querySelectorAll('.expand-event').forEach(function (button) {
    button.onclick = function () {
      const id = button.getAttribute('data-id')
      state.realtimeExpanded[id] = !state.realtimeExpanded[id]
      renderRealtimeList()
    }
  })
  list.querySelectorAll('.bind-identity-btn').forEach(function (button) {
    button.onclick = function () {
      openIdentityBindDialog({
        eventId: Number(button.getAttribute('data-event-id')) || null,
        traceId: button.getAttribute('data-trace-id') || '',
        senderName: button.getAttribute('data-sender-name') || '',
        roomName: button.getAttribute('data-room-name') || '',
        contactName: button.getAttribute('data-contact-name') || '',
        contentPreview: button.getAttribute('data-content-preview') || ''
      })
    }
  })
  if (checked('realtimeAutoScroll')) {
    list.scrollTop = list.scrollHeight
  }
}

function filteredRealtimeEvents() {
  const keyword = (value('realtimeSearch') || '').toLowerCase()
  const onlyCurrent = checked('realtimeOnlyCurrent')
  const currentRoom = value('realtimeCurrentRoom')
  const hideReplies = checked('realtimeHideReplies')
  const hideNoReply = checked('realtimeHideNoReply')
  return (state.realtimeEvents || []).filter(function (event) {
    if (state.realtimeFilter !== 'ALL') {
      if (state.realtimeFilter === 'MEDIA') {
        if (event.eventType !== 'FILE' && event.eventType !== 'STICKER' && event.eventType !== 'SEND_RESULT') return false
      } else if (event.eventType !== state.realtimeFilter) {
        return false
      }
    }
    if (onlyCurrent && currentRoom && event.roomName !== currentRoom) return false
    if (hideReplies && event.eventType === 'OUTBOUND') return false
    if (hideNoReply && (event.needReply === false || event.replyReason === 'cache_only')) return false
    if (!keyword) return true
    const haystack = [event.roomName, event.contactName, event.senderName, event.title, event.summary, event.contentPreview, event.replyPreview].join(' ').toLowerCase()
    return haystack.indexOf(keyword) !== -1
  })
}

function realtimeEventCard(event) {
  const id = event.id || event.shortTraceId || Math.random()
  const expanded = !!state.realtimeExpanded[id]
  const text = event.summary || event.contentPreview || event.replyPreview || '-'
  const long = text.length > 120
  const shown = long && !expanded ? text.slice(0, 120) + '...' : text
  return '<article class="timeline-card ' + realtimeTypeClass(event.eventType) + '">'
    + '<div class="timeline-time">' + esc(timeOnly(event.createTime)) + '</div>'
    + '<div class="timeline-body"><div class="timeline-head">'
    + '<span class="badge ' + realtimeTypeClass(event.eventType) + '">' + esc(realtimeTypeLabel(event.eventType)) + '</span>'
    + '<strong>' + esc(event.title || '-') + '</strong>'
    + '<span class="badge">' + esc(chatScopeLabel(event)) + '</span>'
    + bindIdentityButton(event)
    + '</div>'
    + '<div class="timeline-summary">' + esc(shown) + (long ? ' <button class="link-button expand-event" data-id="' + esc(id) + '" type="button">' + (expanded ? '收起' : '展开') + '</button>' : '') + '</div>'
    + '<div class="timeline-meta">'
    + '<span>发送人：' + esc(event.senderName || '-') + '</span>'
    + '<span>回复：' + esc(event.needReply == null ? '-' : (event.needReply ? '是' : '否')) + '</span>'
    + '<span>原因：' + esc(event.replyReason || '-') + '</span>'
    + '<span>AI：' + esc(event.aiCalled ? '调用' : '未调用') + '</span>'
    + '<span>文件/表情：' + esc(event.fileCount || 0) + '</span>'
    + '<span>ID：' + esc(event.shortTraceId || '-') + '</span>'
    + '</div></div></article>'
}

function realtimeTypeLabel(type) {
  return ({
    INBOUND: '入站',
    OUTBOUND: '回复',
    COMMAND: '命令',
    SUMMARY: '总结',
    FILE: '文件',
    STICKER: '表情',
    ERROR: '错误',
    SEND_RESULT: '发送结果'
  })[type] || type || '-'
}

function realtimeTypeClass(type) {
  return ({
    INBOUND: 'type-inbound',
    OUTBOUND: 'type-outbound',
    COMMAND: 'type-command',
    SUMMARY: 'type-summary',
    FILE: 'type-file',
    STICKER: 'type-file',
    ERROR: 'type-error',
    SEND_RESULT: 'type-file'
  })[type] || 'type-default'
}

function chatScopeLabel(event) {
  if (event.chatType === 'room') return '群聊：' + (event.roomName || '-')
  if (event.chatType === 'private') return '私聊：' + (event.contactName || event.senderName || '-')
  return '-'
}

function timeOnly(value) {
  if (!value) return '--:--:--'
  return String(value).slice(-8)
}

function shouldShowBindButton(event) {
  if (!event || !event.eventType) return false
  var showTypes = ['INBOUND', 'COMMAND', 'SUMMARY']
  if (showTypes.indexOf(event.eventType) === -1) return false
  if (!event.senderName || event.senderName === '机器人') return false
  return true
}

function bindIdentityButton(event) {
  if (!shouldShowBindButton(event)) return ''
  var isFallback = (event.senderName || '').indexOf('未知成员_') === 0
  var cls = isFallback ? 'button primary small bind-identity-btn' : 'button secondary small bind-identity-btn'
  return '<button class="' + cls + '" data-event-id="' + esc(event.id) + '" '
    + 'data-trace-id="' + esc(event.traceId || '') + '" '
    + 'data-sender-name="' + esc(event.senderName || '') + '" '
    + 'data-room-name="' + esc(event.roomName || '') + '" '
    + 'data-contact-name="' + esc(event.contactName || '') + '" '
    + 'data-content-preview="' + esc((event.contentPreview || event.summary || '').slice(0, 100)) + '" '
    + 'type="button">绑定身份</button>'
}

function openIdentityBindDialog(eventData) {
  closeIdentityModal()
  var html = '<div class="identity-modal-backdrop" id="identityModalBackdrop">'
    + '<section class="identity-modal">'
    + '<div class="drawer-head"><h3>绑定身份</h3><button class="button ghost close-identity-modal" type="button">关闭</button></div>'
    + '<div class="drawer-body">'
    + '<p>群聊：<strong>' + esc(eventData.roomName || '私聊') + '</strong></p>'
    + '<p>当前识别：<strong>' + esc(eventData.senderName || '-') + '</strong></p>'
    + '<p><small>内容摘要：' + esc((eventData.contentPreview || '').slice(0, 100) || '-') + '</small></p>'
    + '<div class="form-group"><label>真实昵称</label>'
    + '<input class="input full" id="bindIdentityName" value="' + esc(eventData.senderName && eventData.senderName.indexOf('未知成员_') === 0 ? '' : eventData.senderName) + '" placeholder="输入真实昵称" maxlength="30">'
    + '</div>'
    + '</div>'
    + '<div class="drawer-actions">'
    + '<button class="button secondary close-identity-modal" type="button">取消</button>'
    + '<button class="button primary" id="saveBindIdentity" type="button">保存绑定</button>'
    + '</div>'
    + '</section></div>'
  var wrapper = document.createElement('div')
  wrapper.innerHTML = html
  document.body.appendChild(wrapper)
  wrapper.querySelector('.identity-modal-backdrop').onclick = function (e) {
    if (e.target.classList.contains('identity-modal-backdrop')) closeIdentityModal()
  }
  wrapper.querySelectorAll('.close-identity-modal').forEach(function (btn) {
    btn.onclick = closeIdentityModal
  })
  document.getElementById('saveBindIdentity').onclick = function () {
    var nickname = document.getElementById('bindIdentityName').value.trim()
    if (!nickname) {
      toast('请输入真实昵称', 'warn')
      return
    }
    bindIdentityFromEvent(eventData.eventId, eventData.traceId, nickname)
  }
}

function closeIdentityModal() {
  var el = document.getElementById('identityModalBackdrop')
  if (el) el.remove()
}

function bindIdentityFromEvent(eventId, traceId, displayName) {
  setBusy(true)
  api('/api/admin/identities/resolve-from-event', {
    method: 'POST',
    body: JSON.stringify({
      eventId: eventId,
      traceId: traceId,
      displayName: displayName
    })
  }).then(function (result) {
    closeIdentityModal()
    if (result && result.success) {
      toast(result.message || '绑定成功', 'success')
      for (var i = 0; i < state.realtimeEvents.length; i++) {
        var evt = state.realtimeEvents[i]
        if ((eventId && evt.id === eventId) || (traceId && evt.traceId === traceId)) {
          evt.senderName = displayName
          break
        }
      }
      loadIdentities().catch(function () {})
      renderRealtime()
    } else {
      toast(result && result.message ? result.message : '绑定失败', 'error')
    }
  }).catch(function (error) {
    toast('绑定失败：' + error.message, 'error')
  }).finally(function () {
    setBusy(false)
  })
}

function renderMedia() {
  content.innerHTML = '<div class="card"><div class="card-head"><div><h2>表情包/媒体</h2><p>配置资源路径和触发词。文件仍由 Node 侧做路径校验后发送。</p></div><button class="button primary" id="newMedia">新增资源</button></div>'
    + toolbar('mediaSearch', '搜索资源、标签或触发词')
    + table(['Key', '名称', '类型', '路径', '触发词', '启用', '权重', '操作'], filterRows(state.media, 'mediaSearch').map(mediaRow))
    + '</div>'
  document.getElementById('newMedia').onclick = function () { openMediaDrawer({ assetType: 'sticker', enabled: 1, weight: 10 }) }
  bindSearch('mediaSearch', renderMedia)
  bindRowButtons('edit-media', state.media, openMediaDrawer)
}

function mediaRow(row, index) {
  return [
    esc(row.assetKey),
    esc(row.label),
    esc(row.assetType),
    esc(row.filePath),
    esc(row.triggerWords || '-'),
    badge(row.enabled, '启用', '停用'),
    esc(row.weight),
    '<button class="button secondary edit-media" data-index="' + rowIndex(row, index) + '">编辑</button>'
  ]
}

function openMediaDrawer(row) {
  openDrawer('编辑媒体资源', '<div class="grid two">'
    + field('资源 Key', input('assetKey', row.assetKey || '', '例如：hug'))
    + field('名称', input('label', row.label || '', '例如：抱抱'))
    + field('类型', select('assetType', [{ value: 'sticker', label: '表情包' }, { value: 'file', label: '文件' }], row.assetType || 'sticker'))
    + field('权重', input('weight', row.weight || 10, '', 'number'))
    + '</div>'
    + field('文件路径', input('filePath', row.filePath || '', 'assets/stickers/抱抱.jpg'))
    + field('触发词', input('triggerWords', row.triggerWords || '', '抱抱,贴贴,难过'))
    + switchField('mediaEnabled', '启用资源', '关闭后不会发送', on(row.enabled)),
    function () {
      const body = {
        assetKey: value('assetKey'),
        label: value('label'),
        assetType: value('assetType'),
        filePath: value('filePath'),
        triggerWords: value('triggerWords'),
        weight: numberValue('weight') || 10,
        enabled: checked('mediaEnabled') ? 1 : 0
      }
      return api('/api/admin/media/save', { method: 'POST', body: JSON.stringify(body) }).then(function () {
        toast('媒体资源已保存', 'success')
        closeDrawer()
        return loadMedia().then(renderMedia)
      })
    })
}

function renderSummary() {
  content.innerHTML = '<div class="grid two">'
    + '<div class="card"><h2>总结范围</h2><p>总结命令只读取当前群或当前私聊，不跨会话。</p>'
    + commandItem('/总结', '当前群或当前私聊最近 300 条')
    + commandItem('/总结今天', '当前会话今天范围，第一版仍基于最近记录')
    + commandItem('/总结这个人', '当前群里当前发言人的历史')
    + commandItem('/总结内容', '当前群或当前私聊全部聊天记录，分段分析并发送 TXT')
    + '</div>'
    + '<div class="card"><h2>Prompt 规则</h2><p>每条消息带时间和发送人昵称；机器人回复标记为“机器人”。</p>'
    + '<div class="empty">不要跨群，不要编造没出现的内容。输出主要话题、参与者、待办或结论、简短总结。</div></div>'
    + '</div>'
}

function renderSystem() {
  content.innerHTML = '<div class="grid two">'
    + '<div class="card"><h2>全局参数</h2><p>保存单个系统配置项。</p>'
    + field('配置 Key', input('configKey', 'bot_names', '例如：bot_names'))
    + field('配置值', input('configValue', '机器人,lachesism,小拉,小爱', '配置值'))
    + field('值类型', select('valueType', [{ value: 'string', label: 'string' }, { value: 'number', label: 'number' }, { value: 'boolean', label: 'boolean' }, { value: 'json', label: 'json' }], 'string'))
    + field('说明', input('description', '群聊SMART模式识别的机器人名称', '说明'))
    + '<button class="button primary" id="saveGlobal">保存全局参数</button></div>'
    + '<div class="card"><h2>配置快照</h2><p>用于排查当前热更新状态，不作为日常编辑入口。</p><button class="button secondary" id="loadSnapshot">查看快照</button><pre id="snapshotBox" class="empty"></pre></div>'
    + '</div>'
  document.getElementById('saveGlobal').onclick = function () {
    api('/api/admin/global-config/save', { method: 'POST', body: JSON.stringify({ configKey: value('configKey'), configValue: value('configValue'), valueType: value('valueType'), description: value('description') }) })
      .then(function () { toast('全局参数已保存', 'success') }).catch(showError)
  }
  document.getElementById('loadSnapshot').onclick = function () {
    api('/api/admin/config/snapshot').then(function (data) { document.getElementById('snapshotBox').textContent = JSON.stringify(data, null, 2) }).catch(showError)
  }
}

function metric(label, value, tone) {
  return '<div class="card metric"><span class="badge ' + (tone || '') + '">' + label + '</span><strong>' + esc(value == null ? '-' : value) + '</strong></div>'
}

function actionCard(title, desc, label, page) {
  return '<div class="card"><h3>' + title + '</h3><p>' + desc + '</p><button class="button secondary action-card" data-page="' + page + '" type="button">' + label + '</button></div>'
}

function bindActionCards() {
  document.querySelectorAll('.action-card').forEach(function (btn) { btn.onclick = function () { navigate(btn.getAttribute('data-page')) } })
}

function commandItem(command, desc) {
  return '<div class="switch-row"><strong><code>' + esc(command) + '</code></strong><span>' + esc(desc) + '</span></div>'
}

function field(label, html) {
  return '<label class="field"><span>' + label + '</span>' + html + '</label>'
}

function input(id, val, placeholder, type, min, max, step, readonly) {
  return '<input id="' + id + '" value="' + esc(val == null ? '' : val) + '" placeholder="' + esc(placeholder || '') + '" type="' + (type || 'text') + '"'
    + (min !== undefined && min !== '' ? ' min="' + min + '"' : '')
    + (max !== undefined && max !== '' ? ' max="' + max + '"' : '')
    + (step !== undefined && step !== '' ? ' step="' + step + '"' : '')
    + (readonly ? ' readonly' : '') + '>'
}

function select(id, options, selected) {
  return '<select id="' + id + '">' + (options || []).map(function (item) {
    return '<option value="' + esc(item.value) + '"' + (String(item.value) === String(selected) ? ' selected' : '') + '>' + esc(item.label || item.value) + '</option>'
  }).join('') + '</select>'
}

function switchField(id, title, desc, active) {
  return '<div class="switch-row"><div><strong>' + title + '</strong><span>' + desc + '</span></div>'
    + '<label class="switch"><input id="' + id + '" type="checkbox" ' + (active ? 'checked' : '') + '><span class="slider"></span></label></div>'
}

function tagInput() {
  return '<div class="tag-input" id="tagInput"><span id="tagList"></span><input id="tagText" placeholder="输入别名后回车"></div>'
}

function bindTagInput() {
  renderTags()
  document.getElementById('tagText').addEventListener('keydown', function (event) {
    if (event.key === 'Enter') {
      event.preventDefault()
      const text = event.target.value.trim()
      if (text && state.tags.indexOf(text) === -1) state.tags.push(text)
      event.target.value = ''
      renderTags()
    }
  })
}

function renderTags() {
  const list = document.getElementById('tagList')
  if (!list) return
  list.innerHTML = state.tags.map(function (tag, index) {
    return '<span class="tag">' + esc(tag) + '<button type="button" data-index="' + index + '">×</button></span>'
  }).join('')
  list.querySelectorAll('button').forEach(function (btn) {
    btn.onclick = function () {
      state.tags.splice(Number(btn.getAttribute('data-index')), 1)
      renderTags()
    }
  })
}

function table(headers, rows) {
  if (!rows.length) return '<div class="empty">没有匹配记录</div>'
  const limited = rows.__limitedNote || ''
  return (limited ? '<div class="empty" style="margin-bottom:10px;padding:10px">' + esc(limited) + '</div>' : '')
    + '<div class="table-wrap"><table><thead><tr>' + headers.map(function (h) { return '<th>' + h + '</th>' }).join('') + '</tr></thead><tbody>'
    + rows.map(function (cols) { return '<tr>' + cols.map(function (c) { return '<td>' + c + '</td>' }).join('') + '</tr>' }).join('')
    + '</tbody></table></div>'
}

function toolbar(id, placeholder) {
  return '<div class="toolbar"><input id="' + id + '" placeholder="' + placeholder + '"><span class="badge">搜索当前列表</span></div>'
}

function bindSearch(id, rerender) {
  const old = sessionStorage.getItem(id) || ''
  const inputEl = document.getElementById(id)
  inputEl.value = old
  inputEl.oninput = function () {
    sessionStorage.setItem(id, inputEl.value)
    clearTimeout(searchRenderTimers[id])
    searchRenderTimers[id] = setTimeout(rerender, 120)
  }
}

function filterRows(rows, searchId) {
  const keyword = (sessionStorage.getItem(searchId) || '').toLowerCase()
  const source = rows || []
  const result = []
  for (let i = 0; i < source.length; i++) {
    const row = source[i]
    if (!keyword || JSON.stringify(row).toLowerCase().indexOf(keyword) !== -1) {
      const cloned = Object.assign({}, row)
      cloned.__sourceIndex = i
      result.push(cloned)
      if (result.length >= TABLE_RENDER_LIMIT) break
    }
  }
  const totalMatched = keyword ? source.filter(function (row) { return JSON.stringify(row).toLowerCase().indexOf(keyword) !== -1 }).length : source.length
  if (totalMatched > result.length) {
    result.__limitedNote = '为保证页面流畅，当前仅展示前 ' + result.length + ' 条；请使用搜索缩小范围。'
  }
  return result
}

function rowIndex(row, fallback) {
  return row && row.__sourceIndex != null ? row.__sourceIndex : fallback
}

function bindRowButtons(className, rows, handler) {
  document.querySelectorAll('.' + className).forEach(function (btn) {
    btn.onclick = function () { handler(rows[Number(btn.getAttribute('data-index'))]) }
  })
}

function openDrawer(title, bodyHtml, onSave) {
  closeDrawer()
  const wrap = document.createElement('div')
  wrap.className = 'drawer-backdrop'
  wrap.id = 'drawerBackdrop'
  wrap.innerHTML = '<section class="drawer"><div class="drawer-head"><div><h2>' + esc(title) + '</h2></div><button class="button ghost" id="closeDrawer" type="button">关闭</button></div>'
    + bodyHtml
    + '<div class="drawer-actions"><button class="button secondary" id="cancelDrawer" type="button">取消</button><button class="button primary" id="saveDrawer" type="button">保存</button></div></section>'
  document.body.appendChild(wrap)
  document.getElementById('closeDrawer').onclick = closeDrawer
  document.getElementById('cancelDrawer').onclick = closeDrawer
  document.getElementById('saveDrawer').onclick = function () { Promise.resolve(onSave()).catch(showError) }
}

function closeDrawer() {
  const old = document.getElementById('drawerBackdrop')
  if (old) old.remove()
}

function value(id) {
  const el = document.getElementById(id)
  return el ? el.value.trim() : ''
}

function numberValue(id) {
  const val = value(id)
  return val === '' ? null : Number(val)
}

function checked(id) {
  const el = document.getElementById(id)
  return !!(el && el.checked)
}

function on(value) {
  return Number(value) === 1 || value === true || value === '1'
}

function badge(value, yes, no) {
  return on(value) ? '<span class="badge good">' + yes + '</span>' : '<span class="badge bad">' + no + '</span>'
}

function policyLabel(value) {
  const found = state.replyPolicies.find(function (item) { return item.value === value })
  return found ? '<span class="badge">' + found.label + '</span>' : esc(value || '-')
}

function scopeLabel(value) {
  const found = state.personaScopes.find(function (item) { return item.value === value })
  return found ? found.label : value
}

function splitTags(text) {
  return (text || '').split(',').map(function (item) { return item.trim() }).filter(Boolean)
}

function tagsText(text) {
  const tags = splitTags(text)
  return tags.length ? tags.map(function (tag) { return '<span class="tag">' + esc(tag) + '</span>' }).join(' ') : '<span class="badge">无</span>'
}

function toast(message, type) {
  const item = document.createElement('div')
  item.className = 'toast toast-' + (type || 'info')
  item.textContent = message
  toastWrap.appendChild(item)
  setTimeout(function () { item.remove() }, 3200)
}

function showError(error) {
  toast(error.message || String(error), 'error')
}

function esc(text) {
  return String(text == null ? '' : text).replace(/[&<>"']/g, function (ch) {
    return ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[ch]
  })
}

if (token) showApp()
else showLogin()
