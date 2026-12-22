'use strict';
/*
 * X Agnt HUB — Windows (Electron) main process.
 *
 * Responsibilities kept in main (never in the renderer):
 *  - Window creation with contextIsolation, no Node in the renderer.
 *  - Persisting app state to userData/state.json, with API keys encrypted
 *    at rest via Electron safeStorage (DPAPI on Windows). Plaintext keys
 *    only exist in memory and in IPC payloads between our own processes.
 *  - All model network calls (avoids renderer CORS limits), including
 *    SSE streaming relayed to the renderer as events.
 *  - Opening external links (API-key application pages, releases page)
 *    in the system browser, https only.
 */
const { app, BrowserWindow, ipcMain, safeStorage, shell } = require('electron');
const fs = require('fs');
const path = require('path');

const STATE_FILE = () => path.join(app.getPath('userData'), 'state.json');
const streams = new Map(); // id -> AbortController

function createWindow() {
  const win = new BrowserWindow({
    width: 1320,
    height: 880,
    minWidth: 1020,
    minHeight: 660,
    title: 'X Agnt HUB',
    icon: path.join(__dirname, 'assets', 'icon.png'),
    autoHideMenuBar: true,
    backgroundColor: '#f2f2f0',
    webPreferences: {
      preload: path.join(__dirname, 'preload.js'),
      contextIsolation: true,
      nodeIntegration: false,
      sandbox: true
    }
  });
  win.loadFile(path.join(__dirname, 'renderer', 'index.html'));
  // Any window.open / target=_blank goes to the system browser (https only).
  win.webContents.setWindowOpenHandler(({ url }) => {
    if (/^https:\/\//i.test(url)) shell.openExternal(url);
    return { action: 'deny' };
  });
  win.webContents.on('will-navigate', (event, url) => {
    if (!url.startsWith('file://')) {
      event.preventDefault();
      if (/^https:\/\//i.test(url)) shell.openExternal(url);
    }
  });
  return win;
}

/* ---------------- state persistence + key encryption ---------------- */

function encryptKey(plain) {
  if (!plain) return '';
  if (safeStorage.isEncryptionAvailable()) {
    return 'enc:' + safeStorage.encryptString(plain).toString('base64');
  }
  // No OS keystore available (not expected on Windows/DPAPI). Stored
  // obfuscated-but-not-encrypted and flagged so the UI can warn honestly
  // instead of claiming encryption that is not happening.
  return 'plain:' + Buffer.from(plain, 'utf8').toString('base64');
}

function decryptKey(stored) {
  if (!stored) return '';
  try {
    if (stored.startsWith('enc:')) {
      return safeStorage.decryptString(Buffer.from(stored.slice(4), 'base64'));
    }
    if (stored.startsWith('plain:')) {
      return Buffer.from(stored.slice(6), 'base64').toString('utf8');
    }
  } catch (_) {
    return '';
  }
  return '';
}

function loadState() {
  let raw = null;
  try {
    raw = JSON.parse(fs.readFileSync(STATE_FILE(), 'utf8'));
  } catch (_) {
    raw = null;
  }
  if (raw && Array.isArray(raw.models)) {
    for (const model of raw.models) {
      model.apiKey = decryptKey(model.apiKeyEnc || '');
      delete model.apiKeyEnc;
    }
  }
  return {
    state: raw,
    encryptionAvailable: safeStorage.isEncryptionAvailable()
  };
}

function saveState(state) {
  if (!state || typeof state !== 'object') throw new Error('invalid state');
  const copy = JSON.parse(JSON.stringify(state));
  if (Array.isArray(copy.models)) {
    for (const model of copy.models) {
      model.apiKeyEnc = encryptKey(model.apiKey || '');
      delete model.apiKey;
    }
  }
  const file = STATE_FILE();
  fs.mkdirSync(path.dirname(file), { recursive: true });
  const tmp = file + '.tmp';
  fs.writeFileSync(tmp, JSON.stringify(copy, null, 2), 'utf8');
  fs.renameSync(tmp, file);
  return { ok: true, encryptionAvailable: safeStorage.isEncryptionAvailable() };
}

/* ---------------- model calls (OpenAI-compatible) ---------------- */

function normalizeBase(baseUrl) {
  return String(baseUrl || '').trim().replace(/\/+$/, '');
}

function chatUrl(endpoint) {
  const base = normalizeBase(endpoint && endpoint.baseUrl);
  if (!base) throw new Error('Base URL 为空，请先填写接口地址');
  let url;
  try {
    url = new URL(base + '/chat/completions');
  } catch (_) {
    throw new Error('Base URL 格式不正确');
  }
  if (url.protocol !== 'https:' && url.protocol !== 'http:') {
    throw new Error('Base URL 格式不正确');
  }
  if (url.protocol === 'http:' && String((endpoint && endpoint.apiKey) || '').trim() && !isLocalHost(url.hostname)) {
    throw new Error('Base URL 不安全：公网地址请使用 https://，http 会让 API Key 明文传输');
  }
  return url.toString();
}

// Plain http is only acceptable for this machine or the local network.
function isLocalHost(host) {
  return host === 'localhost' || host === '[::1]' || host.endsWith('.local') ||
    /^(127|10)(\.\d{1,3}){3}$/.test(host) || /^192\.168(\.\d{1,3}){2}$/.test(host) ||
    /^172\.(1[6-9]|2\d|3[01])(\.\d{1,3}){2}$/.test(host);
}

function authHeaders(endpoint) {
  const headers = { 'Content-Type': 'application/json' };
  const key = String((endpoint && endpoint.apiKey) || '').trim();
  if (key) headers.Authorization = 'Bearer ' + key;
  return headers;
}

function httpHint(status) {
  if (status === 401 || status === 403) return 'API Key 无效或无权限';
  if (status === 404) return '接口或模型不存在，请检查 Base URL 与模型 ID';
  if (status === 429) return '请求过于频繁或额度不足（可能未充值/免费额度用完）';
  if (status >= 500 && status <= 599) return '服务端错误，请稍后重试';
  return '请求失败';
}

function networkError(err) {
  if (err && err.name === 'AbortError') return '已停止';
  const cause = err && err.cause;
  const code = (cause && cause.code) || (err && err.code) || '';
  if (code === 'ENOTFOUND' || code === 'EAI_AGAIN') {
    return '无法解析服务器地址，请检查网络或 Base URL';
  }
  if (code === 'ETIMEDOUT' || code === 'UND_ERR_CONNECT_TIMEOUT') {
    return '连接超时，请检查网络后重试';
  }
  return '网络错误：' + ((err && err.message) || '未知错误');
}

// Minimal real chat completion, same policy as Android: some providers
// (e.g. Zhipu) have no GET /models, reasoning models eat a 1-token cap,
// and several providers reject a non-default temperature. So: no
// temperature, 1024-token budget under each provider's field name.
async function testConnection(endpoint) {
  const payload = {
    model: endpoint.modelId,
    messages: [{ role: 'user', content: 'hi' }],
    stream: false
  };
  const provider = endpoint.provider || '';
  if (['openai', 'kimi', 'qwen', 'grok', 'groq', 'minimax'].includes(provider)) {
    payload.max_completion_tokens = 1024;
  } else if (provider !== 'custom' && provider !== '') {
    payload.max_tokens = 1024;
  }
  try {
    const response = await fetch(chatUrl(endpoint), {
      method: 'POST',
      headers: authHeaders(endpoint),
      body: JSON.stringify(payload),
      signal: AbortSignal.timeout(30000)
    });
    if (response.ok) {
      await response.text().catch(() => '');
      return { ok: true, message: '连接成功（HTTP ' + response.status + '）' };
    }
    const body = (await response.text().catch(() => '')).slice(0, 200);
    return {
      ok: false,
      message: httpHint(response.status) + '（HTTP ' + response.status + '）' + body
    };
  } catch (err) {
    if (err && err.name === 'TimeoutError') {
      return { ok: false, message: '连接超时，请检查网络后重试' };
    }
    return { ok: false, message: err.message && /Base URL/.test(err.message) ? err.message : networkError(err) };
  }
}

function buildPayload(request, stream) {
  const payload = {
    model: request.endpoint.modelId,
    messages: request.messages,
    stream: Boolean(stream)
  };
  // 0.7 is the untouched default: omit it, because Claude/OpenAI/Kimi/
  // MiniMax reject or fix temperature. Only an explicitly changed value
  // is sent, as the user set it (same rule as Android).
  const temperature = request.endpoint.temperature;
  if (typeof temperature === 'number' && temperature !== 0.7) {
    payload.temperature = temperature;
  }
  return payload;
}

function extractContent(data) {
  // Non-streaming response body -> assistant text.
  const choice = data && Array.isArray(data.choices) ? data.choices[0] : null;
  const content = choice && choice.message ? choice.message.content : '';
  return contentToText(content);
}

function contentToText(content) {
  if (typeof content === 'string') return content;
  if (Array.isArray(content)) {
    // Mistral can send a list of chunks.
    return content
      .map((part) => (part && typeof part.text === 'string' ? part.text : ''))
      .join('');
  }
  return '';
}

function parseDelta(data) {
  const root = JSON.parse(data);
  // Some aggregators (e.g. OpenRouter) send an error chunk after HTTP 200.
  if (root && root.error) {
    const msg = root.error.message || JSON.stringify(root.error);
    throw new Error('请求失败：' + String(msg).slice(0, 200));
  }
  const choice = root && Array.isArray(root.choices) ? root.choices[0] : null;
  const delta = choice && choice.delta ? choice.delta : null;
  return delta ? contentToText(delta.content) : '';
}

async function complete(request) {
  // Registered under the caller's id so the renderer's stop button can
  // cancel an in-flight controller/agent/automation call too.
  const controller = new AbortController();
  if (request.id) streams.set(request.id, controller);
  let timedOut = false;
  const timeout = setTimeout(() => { timedOut = true; controller.abort(); }, 180000);
  try {
    const response = await fetch(chatUrl(request.endpoint), {
      method: 'POST',
      headers: authHeaders(request.endpoint),
      body: JSON.stringify(buildPayload(request, false)),
      signal: controller.signal
    });
    if (!response.ok) {
      const body = (await response.text().catch(() => '')).slice(0, 300);
      return {
        ok: false,
        message: httpHint(response.status) + '（HTTP ' + response.status + '）' + body
      };
    }
    const data = await response.json();
    return { ok: true, text: extractContent(data) };
  } catch (err) {
    if (timedOut) return { ok: false, message: '响应超时，请稍后重试' };
    if (err && err.name === 'AbortError') return { ok: false, message: '已停止' };
    return { ok: false, message: err.message && /Base URL/.test(err.message) ? err.message : networkError(err) };
  } finally {
    clearTimeout(timeout);
    if (request.id) streams.delete(request.id);
  }
}

async function runStream(sender, request) {
  const id = request.id;
  const controller = new AbortController();
  streams.set(id, controller);
  const send = (payload) => {
    if (!sender.isDestroyed()) sender.send('model:streamEvent', { id, ...payload });
  };
  try {
    const response = await fetch(chatUrl(request.endpoint), {
      method: 'POST',
      headers: { ...authHeaders(request.endpoint), Accept: 'text/event-stream' },
      body: JSON.stringify(buildPayload(request, true)),
      signal: controller.signal
    });
    if (!response.ok) {
      const body = (await response.text().catch(() => '')).slice(0, 300);
      send({
        type: 'error',
        message: httpHint(response.status) + '（HTTP ' + response.status + '）' + body
      });
      return;
    }
    if (!response.body) {
      send({ type: 'error', message: '服务端未返回内容' });
      return;
    }
    const reader = response.body.getReader();
    const decoder = new TextDecoder('utf-8');
    let buffer = '';
    for (;;) {
      const { done, value } = await reader.read();
      if (done) break;
      buffer += decoder.decode(value, { stream: true });
      let newline;
      while ((newline = buffer.indexOf('\n')) >= 0) {
        const line = buffer.slice(0, newline).trim();
        buffer = buffer.slice(newline + 1);
        if (!line.startsWith('data:')) continue;
        const data = line.slice(5).trim();
        if (data === '[DONE]') {
          send({ type: 'done' });
          return;
        }
        try {
          const delta = parseDelta(data);
          if (delta) send({ type: 'chunk', text: delta });
        } catch (err) {
          send({ type: 'error', message: err.message });
          return;
        }
      }
    }
    send({ type: 'done' });
  } catch (err) {
    if (controller.signal.aborted) {
      send({ type: 'cancelled' });
    } else {
      send({
        type: 'error',
        message: err.message && /Base URL/.test(err.message) ? err.message : networkError(err)
      });
    }
  } finally {
    streams.delete(id);
  }
}

/* ---------------- IPC ---------------- */

ipcMain.handle('state:load', () => loadState());
ipcMain.handle('state:save', (_event, state) => saveState(state));
ipcMain.handle('shell:openExternal', (_event, url) => {
  if (typeof url === 'string' && /^https:\/\//i.test(url)) {
    return shell.openExternal(url).then(() => ({ ok: true }));
  }
  return { ok: false, message: '只允许打开 https 链接' };
});
ipcMain.handle('model:test', (_event, endpoint) => testConnection(endpoint || {}));
ipcMain.handle('model:complete', (_event, request) => complete(request));
ipcMain.handle('model:streamStart', (event, request) => {
  runStream(event.sender, request);
  return { ok: true };
});
ipcMain.handle('model:streamCancel', (_event, id) => {
  const controller = streams.get(id);
  if (controller) controller.abort();
  return { ok: true };
});

app.whenReady().then(() => {
  createWindow();
  app.on('activate', () => {
    if (BrowserWindow.getAllWindows().length === 0) createWindow();
  });
});

app.on('window-all-closed', () => {
  if (process.platform !== 'darwin') app.quit();
});
