// Điều khiển một Chrome riêng (hồ sơ tạm, không đụng Chrome của người dùng) qua DevTools, không cần thư viện ngoài.
import { spawn } from 'node:child_process';
import { mkdtempSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';

const CHROME = '/Applications/Google Chrome.app/Contents/MacOS/Google Chrome';
export const nghi = (ms) => new Promise((r) => setTimeout(r, ms));

export async function moChrome() {
  const hoSo = mkdtempSync(join(tmpdir(), 'quay-demo-'));
  const p = spawn(CHROME, ['--headless=new', '--remote-debugging-port=0', `--user-data-dir=${hoSo}`, '--no-first-run', '--no-default-browser-check',
    '--hide-scrollbars', '--force-color-profile=srgb', '--lang=vi', '--accept-lang=vi-VN,vi', 'about:blank'], { stdio: ['ignore', 'ignore', 'pipe'] });
  const dia = await new Promise((ok, loi) => {
    let s = '';
    p.stderr.on('data', (d) => { s += d; const m = s.match(/ws:\/\/\S+/); if (m) ok(m[0]); });
    setTimeout(() => loi(new Error('Chrome không mở được: ' + s.slice(-300))), 20000);
  });
  const ws = new WebSocket(dia);
  await new Promise((ok) => ws.addEventListener('open', ok));
  let so = 0; const cho = new Map(), nghe = [];
  ws.addEventListener('message', (e) => {
    const m = JSON.parse(e.data);
    if (m.id) { const c = cho.get(m.id); cho.delete(m.id); m.error ? c.loi(new Error(m.error.message)) : c.ok(m.result); }
    else nghe.forEach((f) => f(m));
  });
  const gui = (method, params = {}, sessionId) => new Promise((ok, loi) => { const id = ++so; cho.set(id, { ok, loi }); ws.send(JSON.stringify({ id, method, params, sessionId })); });
  return {
    async trang({ rong = 1536, cao = 864, tiLe = 5 / 3, diDong = false } = {}) {
      const { browserContextId } = await gui('Target.createBrowserContext');
      const { targetId } = await gui('Target.createTarget', { url: 'about:blank', browserContextId });
      const { sessionId } = await gui('Target.attachToTarget', { targetId, flatten: true });
      const t = (m, p) => gui(m, p, sessionId);
      await t('Page.enable'); await t('Runtime.enable'); await t('Emulation.setFocusEmulationEnabled', { enabled: true });
      await t('Emulation.setDeviceMetricsOverride', { width: rong, height: cao, deviceScaleFactor: tiLe, mobile: diDong });
      await t('Emulation.setLocaleOverride', { locale: 'vi-VN' }).catch(() => {});
      nghe.push((m) => { if (m.sessionId === sessionId && m.method === 'Page.javascriptDialogOpening') t('Page.handleJavaScriptDialog', { accept: true }); });
      return new Trang(t, rong, cao);
    },
    async dong() { await gui('Browser.close').catch(() => {}); ws.close(); await nghi(500); p.kill(); rmSync(hoSo, { recursive: true, force: true, maxRetries: 5 }); },
  };
}

// Hàm chạy trong trang: tìm phần tử đang hiện theo chữ, nhãn hoặc CSS.
const TIM = `(q, o) => {
  const hien = (e) => { const r = e.getBoundingClientRect(); const s = getComputedStyle(e); return r.width > 0 && r.height > 0 && s.visibility !== 'hidden' && s.display !== 'none'; };
  const goc = o.trong ? [...document.querySelectorAll(o.trong)].filter(hien).pop() : document;
  if (!goc) return null;
  const chu = (e) => (e.innerText || e.value || e.placeholder || e.getAttribute('aria-label') || '').replace(/\\s+/g, ' ').trim();
  let ds;
  if (q.startsWith('css:')) ds = [...goc.querySelectorAll(q.slice(4))];
  else {
    const the = o.the || 'button,a,[role=button],[role=option],[role=combobox],label,input,textarea,select,td,tr,li,th,span,div';
    ds = [...goc.querySelectorAll(the)].filter((e) => o.dung ? chu(e) === q : (chu(e).includes(q) || (e.placeholder || '').includes(q) || (e.getAttribute('aria-label') || '').includes(q)));
  }
  ds = ds.filter(hien);
  if (!q.startsWith('css:')) ds.sort((a, b) => chu(a).length - chu(b).length);
  const e = ds.at(o.thu ?? 0);
  if (!e) return null;
  if (!o.khongCuon) {
    const r0 = e.getBoundingClientRect(), tren = document.elementFromPoint(r0.x + r0.width / 2, r0.y + r0.height / 2);
    if (r0.top < 0 || r0.bottom > innerHeight || !tren || !(e.contains(tren) || tren.contains(e))) e.scrollIntoView({ block: 'center', inline: 'nearest', behavior: 'instant' });
  }
  const r = e.getBoundingClientRect();
  return { x: r.x, y: r.y, w: r.width, h: r.height, chu: chu(e).slice(0, 80) };
}`;

class Trang {
  constructor(t, rong, cao) { this.t = t; this.rong = rong; this.cao = cao; }
  async js(bieuThuc) {
    const r = await this.t('Runtime.evaluate', { expression: bieuThuc, awaitPromise: true, returnByValue: true });
    if (r.exceptionDetails) throw new Error(r.exceptionDetails.exception?.description || r.exceptionDetails.text);
    return r.result.value;
  }
  async mo(url) { await this.t('Page.navigate', { url }); await nghi(900); await this.yen(); }
  async tim(q, o = {}, han = 6000) {
    for (let i = 0; i * 150 < han; i++) { const r = await this.js(`(${TIM})(${JSON.stringify(q)}, ${JSON.stringify(o)})`); if (r) return r; await nghi(150); }
    throw new Error(`Không thấy "${q}" ${JSON.stringify(o)}`);
  }
  async co(q, o = {}) { return this.js(`(${TIM})(${JSON.stringify(q)}, ${JSON.stringify({ ...o, khongCuon: true })})`); }
  async bamTai(x, y, lan = 1) {
    await this.t('Input.dispatchMouseEvent', { type: 'mouseMoved', x, y });
    for (const type of ['mousePressed', 'mouseReleased']) await this.t('Input.dispatchMouseEvent', { type, x, y, button: 'left', clickCount: lan });
  }
  async phim(key, code = key, ma = 0, modifiers = 0) { for (const type of ['keyDown', 'keyUp']) await this.t('Input.dispatchKeyEvent', { type, key, code, windowsVirtualKeyCode: ma, modifiers, ...(key === 'Enter' && type === 'keyDown' ? { text: '\r' } : {}) }); }
  async chonTep(css, tep) {
    const { root } = await this.t('DOM.getDocument'); const { nodeId } = await this.t('DOM.querySelector', { nodeId: root.nodeId, selector: css });
    await this.t('DOM.setFileInputFiles', { nodeId, files: [tep] });
  }
  async go(chu) { await this.t('Input.insertText', { text: chu }); }
  async yen(ms = 350) { await nghi(ms); await this.js('document.fonts.ready.then(() => new Promise((r) => requestAnimationFrame(() => requestAnimationFrame(r))))'); }
  async chup(tep) { const { data } = await this.t('Page.captureScreenshot', { format: 'png', optimizeForSpeed: true }); writeFileSync(tep, Buffer.from(data, 'base64')); }
}
