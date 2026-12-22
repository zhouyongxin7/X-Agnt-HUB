'use strict';
/* X Agnt HUB — Windows renderer. Plain HTML/CSS/JS, no build step.
   All network calls and key encryption live in the main process;
   this file only holds UI state and calls window.hub (preload bridge). */

const $ = (sel, root) => (root || document).querySelector(sel);
const $$ = (sel, root) => Array.from((root || document).querySelectorAll(sel));
const esc = (s) => String(s == null ? '' : s)
  .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
  .replace(/"/g, '&quot;').replace(/'/g, '&#39;');
const uid = () => Date.now().toString(36) + Math.random().toString(36).slice(2, 8);
const fmtTime = (ts) => ts ? new Date(ts).toLocaleString('zh-CN', { hour12: false }) : '—';

const SECTIONS = [
  { id: 'home', label: '首页', icon: '<path d="M4 11.5 12 4l8 7.5"/><path d="M6.5 9.5V20h11V9.5"/>' },
  { id: 'chat', label: 'AI 对话', icon: '<path d="M21 12a8 8 0 0 1-8 8H4l2.3-2.9A8 8 0 1 1 21 12Z"/>' },
  { id: 'agents', label: 'Agent 管理', icon: '<circle cx="9" cy="8" r="3.2"/><path d="M3.5 20c.6-3.2 2.8-5 5.5-5s4.9 1.8 5.5 5"/><circle cx="17.5" cy="9" r="2.6"/><path d="M16 15.2c2.4.2 4 1.8 4.5 4.8"/>' },
  { id: 'automation', label: '自动化', icon: '<path d="M13 2 4.5 13.5H11L9.5 22 19 10h-6.5L13 2Z"/>' },
  { id: 'profile', label: '个人中心', icon: '<circle cx="12" cy="8" r="3.6"/><path d="M5 20.5c.8-3.8 3.6-6 7-6s6.2 2.2 7 6"/>' }
];
const TIER_LABEL = { free: '免费', freemium: '有免费额度', paid: '付费' };
const PERMISSIONS = ['仅对话', '可执行自动化', '敏感操作需确认'];
const INTERVALS = [
  { hours: 0, label: '不定时（手动运行）' },
  { hours: 1, label: '每小时' },
  { hours: 6, label: '每 6 小时' },
  { hours: 12, label: '每 12 小时' },
  { hours: 24, label: '每天' }
];

let state = null;
let encryptionAvailable = true;
const ui = {
  section: 'home',
  convId: null,
  chatModelId: '',
  chatAgentId: '',
  mode: 'chat', // 'chat' | 'controller'
  generating: false,
  stopRequested: false,
  activeCallId: null
};
const streamWaiters = new Map(); // id -> {onChunk, resolve}
const automationTimers = new Map();
const runningTasks = new Set();

/* ---------------- state seed / persistence ---------------- */

function seedState() {
  return {
    version: 1,
    models: window.PROVIDER_PRESETS.map((p) => ({
      id: p.provider,
      provider: p.provider,
      name: p.displayName,
      baseUrl: p.baseUrl,
      modelId: p.modelId,
      needsKey: p.needsKey,
      note: p.note,
      keyUrl: p.keyUrl,
      brandColor: p.brandColor,
      mark: p.mark,
      tier: p.tier,
      apiKey: '',
      enabled: false,
      temperature: 0.7,
      callCount: 0,
      lastTestOk: 0, // 0 = 未验证, 1 = 已连接, -1 = 上次测试失败
      lastTestAt: 0,
      custom: false
    })),
    agents: window.DEPARTMENT_SEEDS.map((d, i) => ({
      id: 'agent-' + (i + 1),
      name: d.name,
      role: d.role,
      prompt: d.prompt,
      modelId: '',
      permission: i === 7 ? '敏感操作需确认' : '仅对话',
      enabled: true
    })),
    conversations: [],
    automation: [],
    logs: []
  };
}

// Top up any missing presets on existing installs, preserving saved
// configs and keys (same approach as Android seeding).
function topUpPresets(s) {
  const have = new Set(s.models.map((m) => m.provider));
  for (const fresh of seedState().models) {
    if (!have.has(fresh.provider)) s.models.push(fresh);
  }
  return s;
}

let saveTimer = null;
function save() {
  clearTimeout(saveTimer);
  saveTimer = setTimeout(() => {
    window.hub.saveState(state).catch((err) => toast('保存失败：' + err.message));
  }, 150);
}

/* ---------------- model helpers ---------------- */

const modelById = (id) => state.models.find((m) => m.id === id) || null;
const agentById = (id) => state.agents.find((a) => a.id === id) || null;

function hasCredential(m) {
  return !m.needsKey || Boolean((m.apiKey || '').trim());
}
// Usable for a real call: enabled + address + model + credential.
// A passed connection test is NOT required to try, but status stays
// honest about whether it has ever been verified.
function usable(m) {
  return Boolean(m && m.enabled && m.baseUrl.trim() && m.modelId.trim() && hasCredential(m));
}
function modelStatus(m) {
  if (!m.baseUrl.trim() || !m.modelId.trim()) return { label: '未配置', dot: '' };
  if (m.needsKey && !(m.apiKey || '').trim()) return { label: '未连接 · 未填 Key', dot: '' };
  if (m.lastTestOk === 1) {
    return m.enabled
      ? { label: '已连接', dot: 'on' }
      : { label: '已连接 · 已停用', dot: 'warn' };
  }
  if (m.lastTestOk === -1) return { label: '连接失败 · 请检查配置', dot: 'warn' };
  return { label: '已配置 · 未验证', dot: 'warn' };
}
function endpointOf(m) {
  return {
    provider: m.provider,
    baseUrl: m.baseUrl,
    modelId: m.modelId,
    apiKey: m.apiKey || '',
    temperature: m.temperature
  };
}
function connectedModels() {
  return state.models.filter((m) => m.enabled && m.lastTestOk === 1);
}
function usableModels() {
  return state.models.filter(usable);
}

/* ---------------- generic UI: toast / modal / confirm ---------------- */

function toast(message) {
  const el = document.createElement('div');
  el.className = 'toast';
  el.textContent = message;
  $('#toast-root').appendChild(el);
  setTimeout(() => el.remove(), 4200);
}

function openModal(html) {
  const root = $('#modal-root');
  root.innerHTML = '<div class="modal-backdrop"><div class="modal">' + html + '</div></div>';
  const backdrop = $('.modal-backdrop', root);
  const close = () => { root.innerHTML = ''; };
  backdrop.addEventListener('mousedown', (e) => { if (e.target === backdrop) close(); });
  return { root, close };
}

function confirmDialog(title, body, confirmLabel) {
  return new Promise((resolve) => {
    const { root, close } = openModal(
      '<h2>' + esc(title) + '</h2><p class="muted" style="line-height:1.7">' + esc(body) + '</p>' +
      '<div class="modal-actions"><button class="btn" data-act="cancel">取消</button>' +
      '<button class="btn primary" data-act="ok">' + esc(confirmLabel || '确认') + '</button></div>'
    );
    $('[data-act="cancel"]', root).onclick = () => { close(); resolve(false); };
    $('[data-act="ok"]', root).onclick = () => { close(); resolve(true); };
  });
}

/* ---------------- navigation ---------------- */

function renderNav() {
  $('#nav').innerHTML = SECTIONS.map((s) =>
    '<div class="nav-item' + (ui.section === s.id ? ' active' : '') + '" data-section="' + s.id + '">' +
    '<svg class="nav-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round">' + s.icon + '</svg>' +
    esc(s.label) + '</div>'
  ).join('');
  $$('#nav .nav-item').forEach((el) => {
    el.onclick = () => switchSection(el.dataset.section);
  });
  const connected = connectedModels().length;
  $('#controller-status').innerHTML = connected > 0
    ? '<span class="dot on" style="display:inline-block;vertical-align:middle;margin-right:6px"></span>总控可用 · ' + connected + ' 个模型已连接'
    : '<span class="dot" style="display:inline-block;vertical-align:middle;margin-right:6px"></span>总控未连接<br>先在个人中心配置并测试一个模型';
}

function switchSection(id) {
  ui.section = id;
  SECTIONS.forEach((s) => {
    $('#section-' + s.id).classList.toggle('hidden', s.id !== id);
  });
  renderNav();
  renderSection(id);
}

function renderSection(id) {
  if (id === 'home') renderHome();
  else if (id === 'chat') renderChat();
  else if (id === 'agents') renderAgents();
  else if (id === 'automation') renderAutomation();
  else if (id === 'profile') renderProfile();
}

function pageHead(title, sub) {
  return '<h1 class="page-title">' + esc(title) + '</h1><div class="page-sub">' + esc(sub) + '</div>';
}

/* ---------------- home ---------------- */

function renderHome() {
  const connected = connectedModels();
  const enabledAgents = state.agents.filter((a) => a.enabled);
  const totalCalls = state.models.reduce((sum, m) => sum + (m.callCount || 0), 0);
  const enabledTasks = state.automation.filter((t) => t.enabled);
  const recentConvs = state.conversations.slice(0, 5);
  const recentLogs = state.logs.slice(0, 5);
  const configured = state.models.filter((m) => hasCredential(m) && m.baseUrl.trim() && m.modelId.trim());

  $('#section-home').innerHTML =
    pageHead('集成 AI 智能控制', '一个总控 AI + 专业 Agent + 自动化引擎。未配置或未通过连接测试的模型如实显示未连接。') +
    (encryptionAvailable ? '' :
      '<div class="card" style="margin-bottom:14px;color:var(--orange)">当前系统未提供安全存储，API Key 无法加密保存，请谨慎使用。</div>') +
    '<div class="grid stats-grid">' +
      statCard('已连接模型', connected.length + ' / ' + state.models.length,
        connected.length ? connected.map((m) => m.name).join('、') : '尚无模型通过连接测试') +
      statCard('已配置模型', String(configured.length), '填好 Key / 地址 / 模型 ID 的模型') +
      statCard('启用中的 Agent', enabledAgents.length + ' / ' + state.agents.length,
        enabledAgents.length ? enabledAgents.map((a) => a.name).join('、') : '没有启用的 Agent') +
      statCard('累计模型调用', String(totalCalls), '本机真实调用计数（对话 / 总控 / 自动化）') +
      statCard('对话', String(state.conversations.length), '保存在本机的对话记录') +
      statCard('自动化任务', enabledTasks.length + ' 启用 / ' + state.automation.length + ' 全部',
        '定时任务在应用运行期间执行') +
    '</div>' +
    '<div class="grid two-col">' +
      '<div class="card"><h3>快捷入口</h3><div class="card-actions" style="margin-top:0">' +
        '<button class="btn primary" data-go="chat">开始 AI 对话</button>' +
        '<button class="btn" data-go="profile">配置模型 / API Key</button>' +
        '<button class="btn" data-go="agents">管理 Agent</button>' +
        '<button class="btn" data-go="automation">自动化任务</button>' +
      '</div>' +
      '<h3 style="margin-top:22px">模型连接状态</h3>' +
      state.models.filter((m) => m.enabled || m.lastTestOk !== 0 || (m.apiKey || '').trim()).slice(0, 8).map((m) => {
        const st = modelStatus(m);
        return '<div class="row between" style="padding:7px 0;border-top:1px solid var(--hairline)">' +
          '<span class="row"><span class="dot ' + st.dot + '"></span>' + esc(m.name) + '</span>' +
          '<span class="muted small">' + esc(st.label) + '</span></div>';
      }).join('') +
      (configured.length === 0 ? '<div class="muted small" style="line-height:1.7">还没有配置任何模型。去「个人中心」选一家（如智谱免费模型或 DeepSeek），填入你自己的 API Key，启用后点「测试连接」。</div>' : '') +
      '</div>' +
      '<div class="card"><h3>最近对话</h3>' +
        (recentConvs.length ? recentConvs.map((c) =>
          '<div class="row between" style="padding:7px 0;border-top:1px solid var(--hairline)">' +
          '<span style="overflow:hidden;text-overflow:ellipsis;white-space:nowrap">' + esc(c.title || '新对话') + '</span>' +
          '<span class="muted small">' + esc(fmtTime(c.updatedAt)) + '</span></div>').join('')
          : '<div class="muted small">暂无对话记录</div>') +
        '<h3 style="margin-top:22px">最近自动化运行</h3>' +
        (recentLogs.length ? recentLogs.map((l) =>
          '<div class="log-item"><span class="badge ' + (l.status === 'success' ? 'free' : 'freemium') + '">' +
          (l.status === 'success' ? '成功' : '失败') + '</span> ' + esc(l.taskName) +
          ' <span class="muted small">' + esc(fmtTime(l.at)) + '</span>' +
          '<div class="muted small">' + esc(String(l.summary || '').slice(0, 120)) + '</div></div>').join('')
          : '<div class="muted small">暂无运行日志</div>') +
      '</div>' +
    '</div>';
  $$('#section-home [data-go]').forEach((el) => {
    el.onclick = () => switchSection(el.dataset.go);
  });
}

function statCard(label, value, note) {
  return '<div class="card"><div class="stat-label">' + esc(label) + '</div>' +
    '<div class="stat-value">' + esc(value) + '</div>' +
    '<div class="stat-note">' + esc(note) + '</div></div>';
}

/* ---------------- model calls via main process ---------------- */

window.hub.onStreamEvent((payload) => {
  const waiter = streamWaiters.get(payload.id);
  if (!waiter) return;
  if (payload.type === 'chunk') waiter.onChunk(payload.text);
  else {
    streamWaiters.delete(payload.id);
    waiter.resolve(payload); // {type:'done'|'error'|'cancelled', message?}
  }
});

function streamChat(model, messages, onChunk) {
  const id = uid();
  ui.activeCallId = id;
  model.callCount = (model.callCount || 0) + 1;
  return new Promise((resolve) => {
    streamWaiters.set(id, { onChunk, resolve });
    window.hub.startStream({ id, endpoint: endpointOf(model), messages })
      .catch((err) => {
        streamWaiters.delete(id);
        resolve({ type: 'error', message: err.message });
      });
  });
}

async function completeChat(model, messages) {
  const id = uid();
  ui.activeCallId = id;
  model.callCount = (model.callCount || 0) + 1;
  return window.hub.complete({ id, endpoint: endpointOf(model), messages });
}

function stopGenerating() {
  ui.stopRequested = true;
  if (ui.activeCallId) window.hub.cancelStream(ui.activeCallId);
}

/* ---------------- chat ---------------- */

function currentConversation() {
  return state.conversations.find((c) => c.id === ui.convId) || null;
}

function newConversation() {
  const conv = {
    id: uid(),
    title: '新对话',
    messages: [],
    createdAt: Date.now(),
    updatedAt: Date.now()
  };
  state.conversations.unshift(conv);
  ui.convId = conv.id;
  save();
  return conv;
}

function renderChat() {
  const models = usableModels();
  if (!models.find((m) => m.id === ui.chatModelId)) {
    ui.chatModelId = models.length ? models[0].id : '';
  }
  const conv = currentConversation();
  const section = $('#section-chat');
  section.innerHTML =
    '<div class="chat-wrap">' +
      '<div class="chat-side glass">' +
        '<button class="btn primary" id="new-conv">＋ 新建对话</button>' +
        '<div class="conv-list">' +
          (state.conversations.length ? state.conversations.map((c) =>
            '<div class="conv-item' + (c.id === ui.convId ? ' active' : '') + '" data-conv="' + c.id + '">' +
              '<div class="row between"><span class="conv-title">' + esc(c.title || '新对话') + '</span>' +
              '<button class="btn small-btn danger" data-del-conv="' + c.id + '" title="删除对话">删</button></div>' +
              '<div class="conv-meta">' + c.messages.filter((m) => m.role === 'user').length + ' 轮 · ' + esc(fmtTime(c.updatedAt)) + '</div>' +
            '</div>').join('')
            : '<div class="muted small" style="padding:8px">暂无对话，点上方新建。</div>') +
        '</div>' +
      '</div>' +
      '<div class="chat-main">' +
        '<div class="chat-toolbar">' +
          '<select id="chat-model" title="选择模型">' +
            (models.length ? models.map((m) =>
              '<option value="' + esc(m.id) + '"' + (m.id === ui.chatModelId ? ' selected' : '') + '>' +
              esc(m.name) + ' · ' + esc(m.modelId) + (m.lastTestOk === 1 ? '' : '（未验证）') + '</option>').join('')
              : '<option value="">没有可用模型，先去个人中心配置</option>') +
          '</select>' +
          '<select id="chat-agent" title="指定 Agent（普通对话）">' +
            '<option value="">不指定 Agent</option>' +
            state.agents.filter((a) => a.enabled).map((a) =>
              '<option value="' + esc(a.id) + '"' + (a.id === ui.chatAgentId ? ' selected' : '') + '>' + esc(a.name) + '</option>').join('') +
          '</select>' +
          '<div class="mode-toggle">' +
            '<button data-mode="chat" class="' + (ui.mode === 'chat' ? 'active' : '') + '">普通对话</button>' +
            '<button data-mode="controller" class="' + (ui.mode === 'controller' ? 'active' : '') + '">总控协作</button>' +
          '</div>' +
          (ui.mode === 'controller'
            ? '<span class="muted small">总控拆任务 → Agent 依次真实执行 → 总控整合（多次调用，消耗额度）</span>' : '') +
        '</div>' +
        '<div class="messages" id="messages">' + renderMessages(conv) + '</div>' +
        '<div class="chat-input-row">' +
          '<textarea id="chat-input" rows="2" placeholder="' +
            (ui.mode === 'controller' ? '给总控派一个任务…（Enter 发送，Shift+Enter 换行）' : '输入消息…（Enter 发送，Shift+Enter 换行）') +
          '"></textarea>' +
          '<button class="send-btn" id="send-btn" title="发送">↑</button>' +
        '</div>' +
      '</div>' +
    '</div>';

  $('#new-conv').onclick = () => { newConversation(); renderChat(); focusInput(); };
  $$('#section-chat [data-conv]').forEach((el) => {
    el.onclick = (e) => {
      if (e.target.dataset.delConv) return;
      ui.convId = el.dataset.conv;
      renderChat();
    };
  });
  $$('#section-chat [data-del-conv]').forEach((el) => {
    el.onclick = async (e) => {
      e.stopPropagation();
      const ok = await confirmDialog('删除对话', '确定删除这条对话记录吗？删除后无法恢复。', '删除');
      if (!ok) return;
      state.conversations = state.conversations.filter((c) => c.id !== el.dataset.delConv);
      if (ui.convId === el.dataset.delConv) ui.convId = null;
      save();
      renderChat();
    };
  });
  $('#chat-model').onchange = (e) => { ui.chatModelId = e.target.value; };
  $('#chat-agent').onchange = (e) => { ui.chatAgentId = e.target.value; };
  $$('#section-chat [data-mode]').forEach((el) => {
    el.onclick = () => { ui.mode = el.dataset.mode; renderChat(); focusInput(); };
  });
  const input = $('#chat-input');
  input.addEventListener('keydown', (e) => {
    if (e.key === 'Enter' && !e.shiftKey && !e.isComposing) {
      e.preventDefault();
      onSend();
    }
  });
  $('#send-btn').onclick = () => {
    if (ui.generating) stopGenerating();
    else onSend();
  };
  scrollMessages();
  updateSendButton();
}

function focusInput() {
  const input = $('#chat-input');
  if (input) input.focus();
}

function updateSendButton() {
  const btn = $('#send-btn');
  if (!btn) return;
  btn.textContent = ui.generating ? '■' : '↑';
  btn.title = ui.generating ? '停止生成' : '发送';
}

function renderMessages(conv) {
  if (!conv || conv.messages.length === 0) {
    return '<div class="empty">选择模型后输入问题开始对话。<br>选「总控协作」可以把一个任务派给多个 Agent 协作完成。</div>';
  }
  return conv.messages.map((m) => {
    if (m.role === 'user') {
      return '<div class="msg user"><div class="bubble">' + esc(m.content) + '</div></div>';
    }
    if (m.role === 'process') {
      return '<div class="msg process">' + esc(m.content) + '</div>';
    }
    return '<div class="msg assistant">' +
      (m.who ? '<div class="who">' + esc(m.who) + '</div>' : '') +
      '<div class="bubble">' + esc(m.content) + '</div></div>';
  }).join('');
}

function scrollMessages() {
  const box = $('#messages');
  if (box) box.scrollTop = box.scrollHeight;
}

// Append a live (streaming) assistant bubble; returns a setter for its text.
function liveBubble(who) {
  const box = $('#messages');
  const empty = $('.empty', box);
  if (empty) empty.remove();
  const wrap = document.createElement('div');
  wrap.className = 'msg assistant';
  wrap.innerHTML = (who ? '<div class="who">' + esc(who) + '</div>' : '') + '<div class="bubble"></div>';
  box.appendChild(wrap);
  const bubble = $('.bubble', wrap);
  scrollMessages();
  return (text) => { bubble.textContent = text; scrollMessages(); };
}

function contextMessages(conv, systemPrompt) {
  // Last 20 real turns; process (collaboration progress) messages are
  // display-only and never sent back to a model as context.
  const turns = conv.messages
    .filter((m) => m.role === 'user' || m.role === 'assistant')
    .slice(-20)
    .map((m) => ({ role: m.role, content: m.content }));
  return systemPrompt
    ? [{ role: 'system', content: systemPrompt }].concat(turns)
    : turns;
}

async function onSend() {
  const input = $('#chat-input');
  const text = input.value.trim();
  if (!text || ui.generating) return;
  const model = modelById(ui.chatModelId);
  if (!usable(model)) {
    toast('没有可用模型：请先在个人中心启用一个模型并填好 Key');
    return;
  }
  let conv = currentConversation();
  if (!conv) conv = newConversation();
  conv.messages.push({ role: 'user', content: text, at: Date.now() });
  if (conv.title === '新对话') conv.title = text.slice(0, 28);
  conv.updatedAt = Date.now();
  input.value = '';
  ui.generating = true;
  ui.stopRequested = false;
  renderChat();
  focusInput();
  try {
    if (ui.mode === 'controller') await runController(conv, model, text);
    else await runPlainChat(conv, model);
  } finally {
    ui.generating = false;
    ui.activeCallId = null;
    conv.updatedAt = Date.now();
    save();
    renderNav();
    if (ui.section === 'chat') renderChat();
  }
}

async function runPlainChat(conv, model) {
  const agent = ui.chatAgentId ? agentById(ui.chatAgentId) : null;
  const setText = liveBubble(agent ? agent.name + ' · ' + model.name : model.name);
  let full = '';
  const result = await streamChat(model, contextMessages(conv, agent ? agent.prompt : ''), (chunk) => {
    full += chunk;
    setText(full);
  });
  if (result.type === 'error') {
    full = full ? full + '\n\n⚠ ' + result.message : '⚠ ' + result.message;
    setText(full);
  } else if (result.type === 'cancelled') {
    full = full ? full + '\n\n（已停止生成）' : '（已停止生成）';
    setText(full);
  }
  conv.messages.push({
    role: 'assistant',
    content: full || '（模型未返回内容）',
    who: agent ? agent.name + ' · ' + model.name : model.name,
    at: Date.now()
  });
}

/* 总控协作: controller decomposes -> agents execute sequentially with
   real API calls (results passed forward) -> controller integrates.
   Parse failure falls back honestly to the first enabled agents; no
   fake plan is ever shown as if the controller produced it. */
async function runController(conv, controllerModel, task) {
  const agents = state.agents.filter((a) => a.enabled);
  const pushProcess = (content) => {
    conv.messages.push({ role: 'process', content, at: Date.now() });
    const box = $('#messages');
    if (box) {
      const el = document.createElement('div');
      el.className = 'msg process';
      el.textContent = content;
      box.appendChild(el);
      scrollMessages();
    }
  };
  if (agents.length === 0) {
    pushProcess('总控协作：没有已启用的 Agent，请先在「Agent 管理」启用至少一个。');
    return;
  }
  pushProcess('总控（' + controllerModel.name + '）正在拆解任务…');
  const roster = agents.map((a) => '- ' + a.name + '（' + a.role + '）').join('\n');
  const planResult = await completeChat(controllerModel, [
    {
      role: 'system',
      content: '你是总控，负责把用户任务拆成最多 4 个子任务并分配给下列 Agent。' +
        '严格按行输出，每行格式：Agent名称 | 子任务描述。不要输出任何其他文字。\n可用 Agent：\n' + roster
    },
    { role: 'user', content: task }
  ]);
  if (ui.stopRequested) { pushProcess('已停止总控协作。'); return; }

  let steps = [];
  if (planResult.ok) {
    for (const line of planResult.text.split('\n')) {
      const parts = line.split('|');
      if (parts.length < 2) continue;
      const name = parts[0].trim().replace(/^[-*\d.、\s]+/, '');
      const agent = agents.find((a) => a.name === name) ||
        agents.find((a) => name.includes(a.name.split(' ')[0]) || a.name.includes(name));
      const subtask = parts.slice(1).join('|').trim();
      if (agent && subtask) steps.push({ agent, subtask });
      if (steps.length >= 4) break;
    }
  }
  if (steps.length === 0) {
    steps = agents.slice(0, 2).map((agent) => ({ agent, subtask: task }));
    pushProcess('总控拆解未返回可解析的计划（如实说明：' +
      (planResult.ok ? '输出格式不符合约定' : planResult.message) +
      '），改为直接分配给前 ' + steps.length + ' 个已启用 Agent 执行。');
  } else {
    pushProcess('总控计划（共 ' + steps.length + ' 步）：\n' +
      steps.map((s, i) => (i + 1) + '. ' + s.agent.name + '：' + s.subtask).join('\n'));
  }

  const results = [];
  for (let i = 0; i < steps.length; i++) {
    if (ui.stopRequested) { pushProcess('已停止总控协作（完成 ' + i + '/' + steps.length + ' 步）。'); return; }
    const step = steps[i];
    let execModel = step.agent.modelId ? modelById(step.agent.modelId) : null;
    let note = '';
    if (!usable(execModel)) {
      if (step.agent.modelId) note = '（绑定模型不可用，改用总控模型 ' + controllerModel.name + '）';
      execModel = controllerModel;
    }
    pushProcess('▶ 第 ' + (i + 1) + '/' + steps.length + ' 步：' + step.agent.name +
      ' 使用 ' + execModel.name + ' 执行中…' + note);
    const prior = results.length
      ? '\n\n前面 Agent 的成果（供参考衔接）：\n' +
        results.map((r) => '【' + r.agent.name + '】' + r.text).join('\n\n')
      : '';
    const res = await completeChat(execModel, [
      { role: 'system', content: step.agent.prompt },
      { role: 'user', content: '总任务：' + task + '\n\n你的子任务：' + step.subtask + prior }
    ]);
    if (ui.stopRequested) { pushProcess('已停止总控协作。'); return; }
    if (!res.ok) {
      pushProcess('✗ ' + step.agent.name + ' 执行失败：' + res.message);
      results.push({ agent: step.agent, text: '（执行失败：' + res.message + '）' });
    } else {
      pushProcess('✓ ' + step.agent.name + ' 完成：\n' + res.text);
      results.push({ agent: step.agent, text: res.text });
    }
    save();
  }

  pushProcess('总控正在整合各 Agent 成果…');
  const setText = liveBubble('总控整合 · ' + controllerModel.name);
  let full = '';
  const final = await streamChat(controllerModel, [
    {
      role: 'system',
      content: '你是总控 CEO。把各 Agent 的成果整合成一份完整、连贯的最终答复，直接给用户，不要提及拆解过程。'
    },
    {
      role: 'user',
      content: '总任务：' + task + '\n\n各 Agent 成果：\n' +
        results.map((r) => '【' + r.agent.name + '】\n' + r.text).join('\n\n')
    }
  ], (chunk) => { full += chunk; setText(full); });
  if (final.type === 'error') {
    full = full ? full + '\n\n⚠ 整合失败：' + final.message : '⚠ 整合失败：' + final.message;
    setText(full);
  } else if (final.type === 'cancelled') {
    full = full ? full + '\n\n（已停止生成）' : '（已停止生成）';
    setText(full);
  }
  conv.messages.push({
    role: 'assistant',
    content: full || '（总控未返回整合结果）',
    who: '总控整合 · ' + controllerModel.name,
    at: Date.now()
  });
}

/* ---------------- agents ---------------- */

function renderAgents() {
  $('#section-agents').innerHTML =
    pageHead('Agent 管理', '每个 Agent 有独立角色、绑定模型、系统提示词与权限范围。未绑定模型时跟随对话所选模型。') +
    '<div class="card-actions" style="margin:0 0 16px"><button class="btn primary" id="add-agent">＋ 新建 Agent</button></div>' +
    '<div class="grid two-col">' +
    state.agents.map((a) => {
      const bound = a.modelId ? modelById(a.modelId) : null;
      const boundText = !a.modelId
        ? '跟随对话模型'
        : bound
          ? bound.name + (usable(bound) ? '' : '（当前不可用，协作时改用总控模型）')
          : '绑定模型已不存在（协作时改用总控模型）';
      return '<div class="card">' +
        '<div class="row between"><div class="model-name">' + esc(a.name) + '</div>' +
        '<label class="switch"><input type="checkbox" data-agent-toggle="' + a.id + '"' + (a.enabled ? ' checked' : '') + '><span class="track"></span></label></div>' +
        '<div class="model-id">' + esc(a.role) + '</div>' +
        '<div class="row" style="margin-top:11px;flex-wrap:wrap">' +
          '<span class="badge">' + esc(a.permission) + '</span>' +
          '<span class="badge">' + esc(boundText) + '</span>' +
          '<span class="badge ' + (a.enabled ? 'free' : '') + '">' + (a.enabled ? '已启用' : '已停用') + '</span>' +
        '</div>' +
        '<p class="muted small" style="margin-top:11px;line-height:1.65">' + esc(a.prompt) + '</p>' +
        '<div class="card-actions">' +
          '<button class="btn small-btn" data-agent-edit="' + a.id + '">编辑</button>' +
          '<button class="btn small-btn danger" data-agent-del="' + a.id + '">删除</button>' +
        '</div></div>';
    }).join('') + '</div>';
  $('#add-agent').onclick = () => editAgent(null);
  $$('#section-agents [data-agent-toggle]').forEach((el) => {
    el.onchange = () => {
      const a = agentById(el.dataset.agentToggle);
      a.enabled = el.checked;
      save(); renderAgents(); renderNav();
    };
  });
  $$('#section-agents [data-agent-edit]').forEach((el) => {
    el.onclick = () => editAgent(agentById(el.dataset.agentEdit));
  });
  $$('#section-agents [data-agent-del]').forEach((el) => {
    el.onclick = async () => {
      const a = agentById(el.dataset.agentDel);
      const ok = await confirmDialog('删除 Agent', '确定删除「' + a.name + '」吗？', '删除');
      if (!ok) return;
      state.agents = state.agents.filter((x) => x.id !== a.id);
      save(); renderAgents(); renderNav();
    };
  });
}

function editAgent(existing) {
  const a = existing || {
    id: uid(), name: '', role: '', prompt: '', modelId: '',
    permission: '仅对话', enabled: true
  };
  const { root, close } = openModal(
    '<h2>' + (existing ? '编辑 Agent' : '新建 Agent') + '</h2>' +
    '<label class="field"><span>名称</span><input type="text" id="f-name" value="' + esc(a.name) + '" placeholder="如：研究部"></label>' +
    '<label class="field"><span>职责</span><input type="text" id="f-role" value="' + esc(a.role) + '" placeholder="如：资料收集与整理"></label>' +
    '<label class="field"><span>系统提示词</span><textarea id="f-prompt" rows="4">' + esc(a.prompt) + '</textarea></label>' +
    '<label class="field"><span>绑定模型</span><select id="f-model">' +
      '<option value="">跟随对话所选模型</option>' +
      state.models.map((m) => '<option value="' + esc(m.id) + '"' + (m.id === a.modelId ? ' selected' : '') + '>' +
        esc(m.name) + ' · ' + esc(m.modelId || '未填模型 ID') + '</option>').join('') +
    '</select></label>' +
    '<label class="field"><span>权限范围</span><select id="f-permission">' +
      PERMISSIONS.map((p) => '<option' + (p === a.permission ? ' selected' : '') + '>' + esc(p) + '</option>').join('') +
    '</select></label>' +
    '<div class="modal-actions"><button class="btn" data-act="cancel">取消</button>' +
    '<button class="btn primary" data-act="save">保存</button></div>'
  );
  $('[data-act="cancel"]', root).onclick = close;
  $('[data-act="save"]', root).onclick = () => {
    const name = $('#f-name', root).value.trim();
    if (!name) { toast('请填写 Agent 名称'); return; }
    a.name = name;
    a.role = $('#f-role', root).value.trim();
    a.prompt = $('#f-prompt', root).value.trim();
    a.modelId = $('#f-model', root).value;
    a.permission = $('#f-permission', root).value;
    if (!existing) state.agents.push(a);
    save(); close(); renderAgents(); renderNav();
    toast('Agent 已保存');
  };
}

/* ---------------- automation ---------------- */

function scheduleAutomation() {
  for (const timer of automationTimers.values()) clearTimeout(timer);
  automationTimers.clear();
  for (const task of state.automation) armTask(task.id);
}

// The next run is counted from the last run (persisted), not from app start,
// so overdue tasks run shortly after launch and editing never resets others.
function armTask(taskId) {
  clearTimeout(automationTimers.get(taskId));
  automationTimers.delete(taskId);
  const task = state.automation.find((t) => t.id === taskId);
  if (!task || !task.enabled || !task.intervalHours || runningTasks.has(taskId)) return;
  if (!task.lastRunAt && !task.scheduledFrom) {
    task.scheduledFrom = Date.now();
    save();
  }
  const due = (task.lastRunAt || task.scheduledFrom) + task.intervalHours * 60 * 60 * 1000;
  const delay = Math.max(10000, due - Date.now());
  automationTimers.set(taskId, setTimeout(() => {
    if (!runningTasks.has(taskId)) runAutomation(task, '定时');
  }, delay));
}

async function runAutomation(task, source) {
  runningTasks.add(task.id);
  clearTimeout(automationTimers.get(task.id));
  try {
    return await executeAutomation(task, source);
  } finally {
    runningTasks.delete(task.id);
    armTask(task.id);
  }
}

async function executeAutomation(task, source) {
  const model = task.modelId ? modelById(task.modelId) : usableModels()[0];
  const startedAt = Date.now();
  let status = 'success';
  let summary = '';
  if (!usable(model)) {
    status = 'failed';
    summary = '没有可用模型：请先在个人中心启用一个模型并填好 Key，或为任务选择可用模型。';
  } else {
    const res = await completeChat(model, [
      { role: 'system', content: '你是 X Agnt HUB 自动化执行引擎，按任务要求直接给出结果。' },
      { role: 'user', content: task.prompt }
    ]);
    if (res.ok) summary = res.text || '（模型未返回内容）';
    else { status = 'failed'; summary = res.message; }
  }
  task.lastRunAt = startedAt;
  task.lastStatus = status;
  task.lastSummary = summary;
  state.logs.unshift({
    id: uid(), taskId: task.id, taskName: task.name,
    at: startedAt, status, summary, source: source || '手动'
  });
  state.logs = state.logs.slice(0, 200);
  save();
  renderNav();
  if (ui.section === 'automation') renderAutomation();
  if (ui.section === 'home') renderHome();
  return { status, summary };
}

function renderAutomation() {
  const intervalLabel = (h) => (INTERVALS.find((i) => i.hours === h) || INTERVALS[0]).label;
  $('#section-automation').innerHTML =
    pageHead('自动化', '任务立即运行会真实调用所选模型并写入日志；定时任务在应用运行期间按周期执行（关闭应用后不运行）。') +
    '<div class="card-actions" style="margin:0 0 16px"><button class="btn primary" id="add-task">＋ 新建任务</button></div>' +
    (state.automation.length === 0
      ? '<div class="card empty">暂无自动化任务。<br>新建一个任务，写清要模型做什么，选好模型即可立即运行或定时运行。</div>'
      : '<div class="model-list">' + state.automation.map((t) => {
          const model = t.modelId ? modelById(t.modelId) : null;
          return '<div class="card">' +
            '<div class="row between"><div class="model-name">' + esc(t.name) + '</div>' +
            '<label class="switch"><input type="checkbox" data-task-toggle="' + t.id + '"' + (t.enabled ? ' checked' : '') + '><span class="track"></span></label></div>' +
            '<p class="muted small" style="margin-top:8px;line-height:1.65">' + esc(t.description || t.prompt) + '</p>' +
            '<div class="row" style="margin-top:11px;flex-wrap:wrap">' +
              '<span class="badge">' + esc(intervalLabel(t.intervalHours)) + '</span>' +
              '<span class="badge">' + esc(model ? model.name : '自动选择可用模型') + '</span>' +
              (t.lastRunAt
                ? '<span class="badge ' + (t.lastStatus === 'success' ? 'free' : 'freemium') + '">上次' +
                  (t.lastStatus === 'success' ? '成功' : '失败') + ' · ' + esc(fmtTime(t.lastRunAt)) + '</span>'
                : '<span class="badge">尚未运行</span>') +
            '</div>' +
            (t.lastSummary
              ? '<p class="muted small" style="margin-top:11px;line-height:1.65;white-space:pre-wrap">' +
                esc(String(t.lastSummary).slice(0, 400)) + (String(t.lastSummary).length > 400 ? '…' : '') + '</p>' : '') +
            '<div class="card-actions">' +
              '<button class="btn small-btn primary" data-task-run="' + t.id + '">立即运行</button>' +
              '<button class="btn small-btn" data-task-logs="' + t.id + '">运行日志</button>' +
              '<button class="btn small-btn" data-task-edit="' + t.id + '">编辑</button>' +
              '<button class="btn small-btn danger" data-task-del="' + t.id + '">删除</button>' +
            '</div></div>';
        }).join('') + '</div>');
  $('#add-task').onclick = () => editTask(null);
  $$('#section-automation [data-task-toggle]').forEach((el) => {
    el.onchange = () => {
      const t = state.automation.find((x) => x.id === el.dataset.taskToggle);
      t.enabled = el.checked;
      save(); scheduleAutomation(); renderAutomation();
    };
  });
  $$('#section-automation [data-task-run]').forEach((el) => {
    el.onclick = async () => {
      const t = state.automation.find((x) => x.id === el.dataset.taskRun);
      const ok = await confirmDialog('立即运行',
        '将真实调用模型执行「' + t.name + '」，会消耗对应模型的额度。确认运行吗？', '运行');
      if (!ok) return;
      el.disabled = true;
      el.textContent = '运行中…';
      const result = await runAutomation(t, '手动');
      toast(result.status === 'success' ? '任务运行完成，结果已写入日志' : '任务运行失败：' + result.summary.slice(0, 80));
    };
  });
  $$('#section-automation [data-task-logs]').forEach((el) => {
    el.onclick = () => showTaskLogs(el.dataset.taskLogs);
  });
  $$('#section-automation [data-task-edit]').forEach((el) => {
    el.onclick = () => editTask(state.automation.find((x) => x.id === el.dataset.taskEdit));
  });
  $$('#section-automation [data-task-del]').forEach((el) => {
    el.onclick = async () => {
      const t = state.automation.find((x) => x.id === el.dataset.taskDel);
      const ok = await confirmDialog('删除任务', '确定删除自动化任务「' + t.name + '」吗？其运行日志会保留。', '删除');
      if (!ok) return;
      state.automation = state.automation.filter((x) => x.id !== t.id);
      save(); scheduleAutomation(); renderAutomation();
    };
  });
}

function showTaskLogs(taskId) {
  const task = state.automation.find((x) => x.id === taskId);
  const logs = state.logs.filter((l) => l.taskId === taskId);
  const { root, close } = openModal(
    '<h2>运行日志 · ' + esc(task ? task.name : '') + '</h2>' +
    (logs.length ? logs.map((l) =>
      '<div class="log-item"><span class="badge ' + (l.status === 'success' ? 'free' : 'freemium') + '">' +
      (l.status === 'success' ? '成功' : '失败') + '</span> ' +
      '<span class="muted small">' + esc(fmtTime(l.at)) + ' · ' + esc(l.source || '手动') + '</span>' +
      '<div style="white-space:pre-wrap;margin-top:6px">' + esc(l.summary) + '</div></div>').join('')
      : '<div class="muted">暂无运行日志</div>') +
    '<div class="modal-actions"><button class="btn primary" data-act="close">关闭</button></div>'
  );
  $('[data-act="close"]', root).onclick = close;
}

function editTask(existing) {
  const t = existing || {
    id: uid(), name: '', description: '', prompt: '', modelId: '',
    intervalHours: 0, enabled: true, lastRunAt: 0, lastStatus: '', lastSummary: ''
  };
  const { root, close } = openModal(
    '<h2>' + (existing ? '编辑任务' : '新建任务') + '</h2>' +
    '<label class="field"><span>任务名称</span><input type="text" id="f-name" value="' + esc(t.name) + '" placeholder="如：每日行业简报"></label>' +
    '<label class="field"><span>任务说明（可选）</span><input type="text" id="f-desc" value="' + esc(t.description || '') + '"></label>' +
    '<label class="field"><span>执行内容（发给模型的指令）</span><textarea id="f-prompt" rows="5" placeholder="写清要模型做什么，如：整理今天 AI 行业的 5 条重要动态并给出处。">' + esc(t.prompt) + '</textarea></label>' +
    '<label class="field"><span>使用模型</span><select id="f-model">' +
      '<option value="">自动选择第一个可用模型</option>' +
      state.models.map((m) => '<option value="' + esc(m.id) + '"' + (m.id === t.modelId ? ' selected' : '') + '>' +
        esc(m.name) + ' · ' + esc(m.modelId || '未填模型 ID') + '</option>').join('') +
    '</select></label>' +
    '<label class="field"><span>定时周期（应用运行期间）</span><select id="f-interval">' +
      INTERVALS.map((i) => '<option value="' + i.hours + '"' + (i.hours === t.intervalHours ? ' selected' : '') + '>' + esc(i.label) + '</option>').join('') +
    '</select></label>' +
    '<div class="modal-actions"><button class="btn" data-act="cancel">取消</button>' +
    '<button class="btn primary" data-act="save">保存</button></div>'
  );
  $('[data-act="cancel"]', root).onclick = close;
  $('[data-act="save"]', root).onclick = () => {
    const name = $('#f-name', root).value.trim();
    const prompt = $('#f-prompt', root).value.trim();
    if (!name) { toast('请填写任务名称'); return; }
    if (!prompt) { toast('请填写执行内容'); return; }
    t.name = name;
    t.description = $('#f-desc', root).value.trim();
    t.prompt = prompt;
    t.modelId = $('#f-model', root).value;
    t.intervalHours = Number($('#f-interval', root).value);
    if (!existing) state.automation.unshift(t);
    save(); scheduleAutomation(); close(); renderAutomation();
    toast('任务已保存' + (t.intervalHours ? '，定时已生效（应用运行期间）' : ''));
  };
}

/* ---------------- profile / model management ---------------- */

function renderProfile() {
  const tiers = ['free', 'freemium', 'paid'];
  $('#section-profile').innerHTML =
    pageHead('个人中心', '22 家 AI 预置按免费 / 有免费额度 / 付费分组。API Key 经系统安全存储加密保存在本机，不写入源码、不上传。') +
    '<div class="card-actions" style="margin:0 0 6px"><button class="btn" id="add-custom">＋ 添加自定义模型</button></div>' +
    tiers.map((tier) => {
      const models = state.models.filter((m) => m.tier === tier);
      if (!models.length) return '';
      return '<div class="tier-title">' + TIER_LABEL[tier] + '</div><div class="model-list">' +
        models.map(modelCard).join('') + '</div>';
    }).join('') +
    '<div class="tier-title">关于</div>' +
    '<div class="card">' +
      '<div class="row"><img src="../assets/icon.png" alt="" style="width:52px;height:52px;border-radius:14px">' +
      '<div><div class="model-name">X Agnt HUB</div>' +
      '<div class="model-id">版本 V26.12.24 · Windows 桌面端 AI 智能中枢</div></div></div>' +
      '<p class="muted" style="margin-top:14px;line-height:1.8">永鑫科技（YONGXIN TECHNOLOGY）<br>作者：周永鑫（GitHub: zhouyongxin7）</p>' +
      '<div class="card-actions">' +
        '<button class="btn primary" id="check-update">检查版本更新</button>' +
        '<button class="btn" id="open-repo">打开 GitHub 仓库</button>' +
      '</div>' +
      '<p class="muted small" style="margin-top:14px;line-height:1.7">数据保存在本机用户目录；API Key 使用 Electron safeStorage（Windows DPAPI）加密。' +
      '自动化目前只让模型生成文字结果，不会删除文件、发送信息或支付。</p>' +
    '</div>';

  $$('#section-profile [data-model-toggle]').forEach((el) => {
    el.onchange = () => {
      const m = modelById(el.dataset.modelToggle);
      m.enabled = el.checked;
      save(); renderProfile(); renderNav();
    };
  });
  $$('#section-profile [data-model-edit]').forEach((el) => {
    el.onclick = () => editModel(modelById(el.dataset.modelEdit));
  });
  $$('#section-profile [data-model-key]').forEach((el) => {
    el.onclick = () => {
      const m = modelById(el.dataset.modelKey);
      if (m.keyUrl) window.hub.openExternal(m.keyUrl);
    };
  });
  $$('#section-profile [data-model-test]').forEach((el) => {
    el.onclick = () => testModel(modelById(el.dataset.modelTest), el);
  });
  $$('#section-profile [data-model-del]').forEach((el) => {
    el.onclick = async () => {
      const m = modelById(el.dataset.modelDel);
      const ok = await confirmDialog('删除模型', '确定删除自定义模型「' + m.name + '」及其保存的 Key 吗？', '删除');
      if (!ok) return;
      state.models = state.models.filter((x) => x.id !== m.id);
      save(); renderProfile(); renderNav();
    };
  });
  $('#add-custom').onclick = () => {
    const preset = window.PROVIDER_PRESETS.find((p) => p.provider === 'custom');
    const m = {
      id: 'custom-' + uid(), provider: 'custom', name: '自定义兼容 API',
      baseUrl: '', modelId: '', needsKey: true, note: preset.note, keyUrl: '',
      brandColor: preset.brandColor, mark: preset.mark, tier: 'freemium',
      apiKey: '', enabled: false, temperature: 0.7, callCount: 0,
      lastTestOk: 0, lastTestAt: 0, custom: true
    };
    state.models.push(m);
    save();
    editModel(m);
  };
  $('#check-update').onclick = () =>
    window.hub.openExternal('https://github.com/zhouyongxin7/X-Agnt-HUB/releases');
  $('#open-repo').onclick = () =>
    window.hub.openExternal('https://github.com/zhouyongxin7/X-Agnt-HUB');
}

function modelCard(m) {
  const st = modelStatus(m);
  return '<div class="card">' +
    '<div class="row">' +
      '<div class="logo-tile" style="background:' + esc(m.brandColor) + '">' + esc(m.mark) + '</div>' +
      '<div style="flex:1;min-width:0"><div class="model-name">' + esc(m.name) + '</div>' +
      '<div class="model-id">' + esc(m.modelId || '未填模型 ID') + (m.baseUrl ? ' · ' + esc(m.baseUrl) : '') + '</div></div>' +
      '<label class="switch"><input type="checkbox" data-model-toggle="' + m.id + '"' + (m.enabled ? ' checked' : '') + '><span class="track"></span></label>' +
    '</div>' +
    '<div class="row" style="margin-top:12px;flex-wrap:wrap">' +
      '<span class="badge ' + m.tier + '">' + TIER_LABEL[m.tier] + '</span>' +
      '<span class="row small"><span class="dot ' + st.dot + '"></span>' + esc(st.label) + '</span>' +
      '<span class="muted small">调用 ' + (m.callCount || 0) + ' 次</span>' +
      (m.lastTestAt ? '<span class="muted small">上次测试 ' + esc(fmtTime(m.lastTestAt)) + '</span>' : '') +
    '</div>' +
    (m.note ? '<p class="muted small" style="margin-top:9px">' + esc(m.note) + '</p>' : '') +
    '<div class="card-actions">' +
      '<button class="btn small-btn primary" data-model-test="' + m.id + '">测试连接</button>' +
      (m.keyUrl ? '<button class="btn small-btn" data-model-key="' + m.id + '">申请 API Key</button>' : '') +
      '<button class="btn small-btn" data-model-edit="' + m.id + '">编辑配置</button>' +
      (m.custom ? '<button class="btn small-btn danger" data-model-del="' + m.id + '">删除</button>' : '') +
    '</div></div>';
}

async function testModel(m, btn) {
  if (!m.baseUrl.trim() || !m.modelId.trim()) {
    toast('请先编辑配置，填好 Base URL 与模型 ID');
    return;
  }
  if (m.needsKey && !(m.apiKey || '').trim()) {
    toast('请先编辑配置，填入 API Key');
    return;
  }
  btn.disabled = true;
  btn.textContent = '测试中…';
  const result = await window.hub.testConnection(endpointOf(m));
  m.lastTestOk = result.ok ? 1 : -1;
  m.lastTestAt = Date.now();
  if (result.ok) m.enabled = true;
  save();
  renderProfile();
  renderNav();
  toast(m.name + '：' + result.message);
}

function editModel(m) {
  const { root, close } = openModal(
    '<h2>编辑配置 · ' + esc(m.name) + '</h2>' +
    '<label class="field"><span>显示名称</span><input type="text" id="f-name" value="' + esc(m.name) + '"></label>' +
    '<label class="field"><span>Base URL</span><input type="text" id="f-base" value="' + esc(m.baseUrl) + '" placeholder="https://api.example.com/v1"></label>' +
    '<label class="field"><span>模型 ID</span><input type="text" id="f-model" value="' + esc(m.modelId) + '"></label>' +
    '<label class="field"><span>API Key' + (m.needsKey ? '' : '（本地模型可留空）') + '</span>' +
      '<input type="password" id="f-key" value="' + esc(m.apiKey || '') + '" autocomplete="off" placeholder="只保存在本机，加密存储"></label>' +
    '<label class="field"><span>温度（0.7 为默认，默认时不发送给模型）</span>' +
      '<input type="number" id="f-temp" step="0.1" min="0" max="2" value="' + m.temperature + '"></label>' +
    (m.keyUrl ? '<button class="btn small-btn" id="f-apply">申请 API Key（打开官网）</button>' : '') +
    '<div class="modal-actions"><button class="btn" data-act="cancel">取消</button>' +
    '<button class="btn primary" data-act="save">保存</button></div>'
  );
  const apply = $('#f-apply', root);
  if (apply) apply.onclick = () => window.hub.openExternal(m.keyUrl);
  $('[data-act="cancel"]', root).onclick = () => { close(); renderProfile(); };
  $('[data-act="save"]', root).onclick = () => {
    const baseUrl = $('#f-base', root).value.trim();
    const modelId = $('#f-model', root).value.trim();
    const apiKey = $('#f-key', root).value.trim();
    // Changing address/model/key invalidates the previous test result:
    // status returns to 未验证 until a real test passes again.
    if (baseUrl !== m.baseUrl || modelId !== m.modelId || apiKey !== (m.apiKey || '')) {
      m.lastTestOk = 0;
      m.lastTestAt = 0;
    }
    m.name = $('#f-name', root).value.trim() || m.name;
    m.baseUrl = baseUrl;
    m.modelId = modelId;
    m.apiKey = apiKey;
    const temp = Number($('#f-temp', root).value);
    m.temperature = Number.isFinite(temp) ? temp : 0.7;
    save(); close(); renderProfile(); renderNav();
    toast('配置已保存' + (m.lastTestOk === 1 ? '' : '，请点「测试连接」验证'));
  };
}

/* ---------------- init ---------------- */

(async function init() {
  try {
    const loaded = await window.hub.loadState();
    encryptionAvailable = loaded.encryptionAvailable;
    state = loaded.state && Array.isArray(loaded.state.models)
      ? topUpPresets(loaded.state)
      : seedState();
  } catch (_) {
    state = seedState();
  }
  if (state.conversations.length) ui.convId = state.conversations[0].id;
  switchSection('home');
  scheduleAutomation();
  save();
})();
