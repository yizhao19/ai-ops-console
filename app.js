// AI Ops Console：把五个开源项目的核心机制整合为一个可交互的完整应用演示。
// 生产形态对应：Spring Boot 后端 + Vue 前端 + Kafka/Flink 实时链路 + 向量检索服务。

// ---------- 页签 ----------
document.querySelectorAll('nav button').forEach((btn) => {
  btn.addEventListener('click', () => {
    document.querySelectorAll('nav button').forEach((b) => b.classList.remove('active'))
    document.querySelectorAll('.tab').forEach((t) => t.classList.remove('active'))
    btn.classList.add('active')
    document.getElementById('tab-' + btn.dataset.tab).classList.add('active')
  })
})

// ---------- 运营大屏（data-viz-kit） ----------
const metrics = [
  { label: '今日访问量', value: '12.85万', delta: 14.5 },
  { label: '活跃用户', value: '8,632', delta: -5.1 },
  { label: '转化率', value: '4.6%', delta: 12.2 },
  { label: 'Agent 调用量', value: '3,204', delta: 28.7 }
]
document.getElementById('metricCards').innerHTML = metrics.map((m) => `
  <div class="card"><span>${m.label}</span><strong>${m.value}</strong>
  <em class="${m.delta >= 0 ? 'up' : 'down'}">较上期 ${m.delta >= 0 ? '↑' : '↓'} ${Math.abs(m.delta)}%</em></div>`).join('')

const ranks = [['首页', 100], ['项目列表', 70], ['文档', 58], ['博客', 42], ['关于', 16]]
document.getElementById('rankList').innerHTML = ranks.map(([name, v]) => `
  <div class="rank"><span class="name">${name}</span><div class="bar" style="width:${v * 4}px"></div><span>${v}%</span></div>`).join('')

function drawLine(canvasId, seriesList, labels) {
  const canvas = document.getElementById(canvasId)
  const dpr = window.devicePixelRatio || 1
  const width = canvas.clientWidth, height = canvas.height
  canvas.width = width * dpr; canvas.height = height * dpr
  const ctx = canvas.getContext('2d'); ctx.scale(dpr, dpr)
  const all = seriesList.flatMap((s) => s.data)
  const max = Math.max(...all) * 1.15, min = Math.min(...all) * 0.8
  const x = (i) => 40 + (width - 70) * (i / (labels.length - 1 || 1))
  const y = (v) => height - 30 - (height - 60) * ((v - min) / (max - min || 1))
  ctx.strokeStyle = '#1e2a44'
  for (let i = 0; i < 4; i++) { const gy = 20 + i * (height - 50) / 3; ctx.beginPath(); ctx.moveTo(40, gy); ctx.lineTo(width - 20, gy); ctx.stroke() }
  seriesList.forEach((s) => {
    ctx.beginPath(); ctx.strokeStyle = s.color; ctx.lineWidth = 2.5
    s.data.forEach((v, i) => i === 0 ? ctx.moveTo(x(i), y(v)) : ctx.lineTo(x(i), y(v)))
    ctx.stroke()
    ctx.lineTo(x(s.data.length - 1), height - 30); ctx.lineTo(x(0), height - 30); ctx.closePath()
    ctx.fillStyle = s.color + '22'; ctx.fill()
  })
  ctx.fillStyle = '#94a3b8'; ctx.font = '12px sans-serif'
  labels.forEach((label, i) => ctx.fillText(label, x(i) - 12, height - 8))
}
drawLine('trendChart', [
  { color: '#38bdf8', data: [8200, 9100, 8800, 9600, 12400, 13100, 12850] },
  { color: '#818cf8', data: [6100, 6600, 6400, 7000, 8600, 9000, 8632] }
], ['周一', '周二', '周三', '周四', '周五', '周六', '周日'])

// ---------- 知识库问答（rag-playbook：BM25 风格召回 + 引用溯源） ----------
const KB = [
  { id: 'agent-permission', text: 'Agent 工具调用前必须校验调用方权限，敏感工具需要单独授权，越权调用直接拒绝并记录审计日志。' },
  { id: 'agent-ratelimit', text: '令牌桶限流按调用方独立计数，桶容量决定突发上限，补充速率决定长期配额，超限调用被拒绝。' },
  { id: 'rag-hybrid', text: '混合召回结合 BM25 关键词检索与向量语义检索，用 RRF 融合两路排名，兼顾精确匹配与语义相似。' },
  { id: 'rag-citation', text: '引用溯源给每个片段编号，回答中标注来源编号，用户可以核查结论出处，避免编造。' },
  { id: 'sse-streaming', text: 'SSE 是服务器向浏览器单向推送的流式协议，适合大模型逐字输出，前端用 EventSource 接收。' },
  { id: 'kafka-stream', text: 'Kafka 作为实时数据管道承接高吞吐事件流，Flink 消费后按事件时间窗口聚合计算指标，水位线处理乱序与迟到。' },
  { id: 'docker-deploy', text: 'Docker Compose 用一个配置文件编排前后端与数据库服务，一条命令完成整套系统部署。' },
  { id: 'jwt-auth', text: 'JWT 无状态鉴权把用户信息与角色签进令牌，服务端验签即可识别身份与权限，不需要保存会话。' }
]
function tokenize(text) {
  const tokens = []
  const chars = text.replace(/[^\u4e00-\u9fa5a-zA-Z0-9]/g, '')
  for (let i = 0; i < chars.length - 1; i++) tokens.push(chars.slice(i, i + 2))
  return tokens
}
function ask(question) {
  const qTokens = new Set(tokenize(question))
  const scored = KB.map((doc) => {
    const dTokens = tokenize(doc.text)
    const hit = dTokens.filter((t) => qTokens.has(t)).length
    return { doc, score: hit / Math.sqrt(dTokens.length) }
  }).filter((s) => s.score > 0).sort((a, b) => b.score - a.score).slice(0, 3)
  const box = document.getElementById('answer')
  if (!scored.length) { box.textContent = '知识库中没有找到相关资料，无法回答（不编造）。'; return }
  box.innerHTML = scored.map((s, i) => `${s.doc.text}<sup>[${i + 1}]</sup>`).join(' ') +
    '<ol>' + scored.map((s) => `<li><code>${s.doc.id}</code> 相关度 ${s.score.toFixed(2)}</li>`).join('') + '</ol>'
}
document.getElementById('askBtn').addEventListener('click', () => ask(document.getElementById('question').value))
document.querySelectorAll('.examples button').forEach((b) => b.addEventListener('click', () => {
  document.getElementById('question').value = b.textContent; ask(b.textContent)
}))

// ---------- Agent 工具治理（agent-toolkit-java：权限 → 限流 → 审计） ----------
const PERMISSIONS = { admin: ['order:read', 'order:write', 'notify:send'], guest: ['order:read'] }
const TOOL_PERM = { 'order.refund': 'order:write', 'order.query': 'order:read', 'notify.send': 'notify:send' }
let tokens = 5
setInterval(() => { tokens = Math.min(5, tokens + 1) }, 2000)
function audit(caller, result, detail, cls) {
  const row = document.createElement('tr')
  row.innerHTML = `<td>${new Date().toLocaleTimeString()}</td><td>${caller}</td><td>${document.getElementById('toolSelect').value}</td><td class="${cls}">${result}</td><td>${detail}</td>`
  document.querySelector('#auditTable tbody').prepend(row)
}
function callTool() {
  const caller = document.getElementById('caller').value
  const need = TOOL_PERM[document.getElementById('toolSelect').value]
  if (!PERMISSIONS[caller].includes(need)) return audit(caller, '拒绝', `无 ${need} 权限，执行前拦截`, 'deny')
  if (tokens <= 0) return audit(caller, '限流', '令牌桶已空，超频调用被拒绝', 'limit')
  tokens--
  audit(caller, '成功', '退款已执行，审计落盘', 'ok')
}
document.getElementById('callTool').addEventListener('click', callTool)
document.getElementById('spamTool').addEventListener('click', () => { for (let i = 0; i < 8; i++) callTool() })

// ---------- 实时指标（stream-metrics-pipeline：窗口 + 水位线） ----------
const WINDOW = 10, LATENESS = 3
let clock = 0, maxSeen = 0, dropped = 0, fired = 0
const buckets = new Map(), firedSeries = [], firedLabels = []
setInterval(() => {
  clock++
  const late = Math.random() < 0.15 ? Math.floor(Math.random() * 6) : 0
  const eventTime = clock - late
  maxSeen = Math.max(maxSeen, eventTime)
  const watermark = maxSeen - LATENESS
  const start = Math.floor(eventTime / WINDOW) * WINDOW
  if (start + WINDOW <= watermark) dropped++
  else buckets.set(start, (buckets.get(start) || 0) + Math.floor(Math.random() * 4) + 1)
  for (const [s, count] of [...buckets.entries()]) {
    if (s + WINDOW <= watermark) {
      buckets.delete(s); fired++
      firedSeries.push(count); firedLabels.push(s + 's')
      if (firedSeries.length > 12) { firedSeries.shift(); firedLabels.shift() }
    }
  }
  const currentStart = Math.floor(clock / WINDOW) * WINDOW
  document.getElementById('windowPv').textContent = buckets.get(currentStart) || 0
  document.getElementById('windowRange').textContent = `窗口 [${currentStart}s, ${currentStart + WINDOW}s)`
  document.getElementById('firedWindows').textContent = fired
  document.getElementById('droppedLate').textContent = dropped
  if (firedSeries.length > 1) drawLine('streamChart', [{ color: '#34d399', data: firedSeries }], firedLabels)
}, 1000)

// ---------- 登录与后端 API（有后端时走 API，GitHub Pages 静态版自动降级本地模式） ----------
const API_BASE = location.hostname.endsWith('github.io') ? null : ''
let authToken = localStorage.getItem('console-token') || ''
async function api(path, options = {}) {
  if (API_BASE === null) throw new Error('static')
  const res = await fetch(API_BASE + path, {
    ...options,
    headers: { 'Content-Type': 'application/json', ...(authToken ? { Authorization: 'Bearer ' + authToken } : {}) }
  })
  if (!res.ok) throw new Error(res.status)
  return (await res.json()).data
}
document.getElementById('loginBtn').addEventListener('click', async () => {
  const username = document.getElementById('loginUser').value.trim()
  const password = document.getElementById('loginPass').value
  try {
    const data = await api('/api/auth/login', { method: 'POST', body: JSON.stringify({ username, password }) })
    authToken = data.token; localStorage.setItem('console-token', authToken)
    document.getElementById('userInfo').textContent = `${data.username} · ${data.roles.join(',')}`
    document.getElementById('caller').value = data.username === 'admin' ? 'admin' : 'guest'
  } catch {
    const ok = (username === 'admin' && password === 'admin123') || (username === 'guest' && password === 'guest123')
    document.getElementById('userInfo').textContent = ok
      ? `${username} · ${username === 'admin' ? 'ADMIN' : 'USER'}（本地模式）` : '登录失败：用户名或密码错误'
    if (ok) document.getElementById('caller').value = username
  }
})

// ---------- 知识库文档管理 ----------
function renderDocs() {
  document.getElementById('docList').innerHTML = KB.map((d, i) =>
    `<li><code>${d.id}</code> ${d.text.slice(0, 42)}…<button data-del="${i}">删除</button></li>`).join('')
  document.querySelectorAll('[data-del]').forEach((b) => b.addEventListener('click', () => {
    KB.splice(Number(b.dataset.del), 1); renderDocs()
  }))
}
renderDocs()
document.getElementById('addDoc').addEventListener('click', async () => {
  const title = document.getElementById('docTitle').value.trim()
  const content = document.getElementById('docContent').value.trim()
  if (!title || !content) return
  try { await api('/api/knowledge/docs', { method: 'POST', body: JSON.stringify({ title, content }) }) } catch {}
  KB.push({ id: 'doc-' + Date.now(), text: content })
  renderDocs()
})

// ---------- 审计导出 ----------
document.getElementById('exportAudit').addEventListener('click', () => {
  const rows = [...document.querySelectorAll('#auditTable tbody tr')]
    .map((tr) => [...tr.children].map((td) => td.textContent).join(','))
  const blob = new Blob(['时间,调用方,工具,结果,说明\n' + rows.join('\n')], { type: 'text/csv' })
  const a = document.createElement('a')
  a.href = URL.createObjectURL(blob); a.download = 'audit-log.csv'; a.click()
})
