// Vẽ các đoạn đồ họa và mọi lớp chữ bằng Chrome để có phông Inter và chữ sắc nét.
import { mkdirSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { pathToFileURL } from 'node:url';
import { moChrome } from './trinh-duyet.mjs';
const [, , RA, FONT] = process.argv, ke = JSON.parse(readFileSync(`${RA}/lop.json`, 'utf8'));
const html = `${RA}/do-hoa.html`; writeFileSync(html, readFileSync(new URL('./do-hoa.html', import.meta.url), 'utf8').replaceAll('FONTDIR', pathToFileURL(FONT).href));
rmSync(`${RA}/lop`, { recursive: true, force: true }); mkdirSync(`${RA}/lop`, { recursive: true });
const u = (f) => pathToFileURL(`${RA}/${f}`).href, c = await moChrome();
const q = (doc) => '?' + new URLSearchParams({ doc, logo: u('logo.png'), mt: u('maytinh/mt-2.png'), nv: u('anh/08_06.png'), bn: u('anh/phieu-hen.png'), lh: ke.lienHe || '' });
const viec = ke.doHoa.flatMap((d) => Array.from({ length: 3 }, (_, i) => ({ ...d, phan: i })));
await Promise.all(viec.map(async (d, so) => {
  await new Promise((r) => setTimeout(r, so * 250));
  const t = await c.trang(d.doc ? { rong: 1080, cao: 1920, tiLe: 1 } : { rong: 1920, cao: 1080, tiLe: 1 });
  await t.mo(pathToFileURL(html).href + q(d.doc ? '1' : '0')); await t.js(`dat('${d.ten}', ${JSON.stringify(d.moc)})`); await t.yen(900);
  const n = Math.ceil(d.dai * 30), dau = Math.floor(n * d.phan / 3), cuoi = Math.floor(n * (d.phan + 1) / 3); mkdirSync(`${RA}/lop/${d.ma}`, { recursive: true });
  for (let i = dau; i < cuoi; i++) { await t.js(`seek(${i / 30})`); const { data } = await t.t('Page.captureScreenshot', { format: 'jpeg', quality: 93, optimizeForSpeed: true }); writeFileSync(`${RA}/lop/${d.ma}/${String(i).padStart(4, '0')}.jpg`, Buffer.from(data, 'base64')); }
}));
for (const doc of [0, 1]) {
  const t = await c.trang(doc ? { rong: 1080, cao: 1920, tiLe: 1 } : { rong: 1920, cao: 1080, tiLe: 1 }); await t.mo(pathToFileURL(html).href + q(String(doc)));
  await t.t('Emulation.setDefaultBackgroundColorOverride', { color: { r: 0, g: 0, b: 0, a: 0 } });
  for (const l of ke.chu.filter((x) => !!x.doc === !!doc)) { await t.js(`chu(${JSON.stringify(l.html)})`); await t.js('document.fonts.ready.then(()=>new Promise(r=>requestAnimationFrame(()=>requestAnimationFrame(r))))'); await t.chup(`${RA}/lop/${l.ma}.png`); }
}
await c.dong(); console.log('xong', ke.doHoa.length, 'đoạn,', ke.chu.length, 'lớp chữ');
