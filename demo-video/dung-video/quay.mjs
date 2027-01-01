// Chạy thao tác thật trên bản demo, chụp màn hình sau mỗi bước và ghi vị trí con trỏ để dựng hình sau.
import { mkdirSync, rmSync, writeFileSync } from 'node:fs';
import { moChrome, nghi } from './trinh-duyet.mjs';
const [, , RA, MK, ANH] = process.argv;
const NV = 'http://127.0.0.1:5175', BN = 'http://127.0.0.1:5174';
rmSync(`${RA}/anh`, { recursive: true, force: true }); mkdirSync(`${RA}/anh`, { recursive: true });
const canh = {}; let hien, cuoi;
const chrome = await moChrome();

class Canh {
  constructor(id, t, khung = 'may') { this.id = id; this.t = t; this.b = []; this.khung = khung; canh[id] = { khung, buoc: this.b }; hien = this; }
  async them(c, x, { bam = false, con = null, tam = null, cho = 500, rieng } = {}) {
    await this.t.yen(cho);
    const ten = `${String(this.id).padStart(2, '0')}_${String(this.b.length).padStart(2, '0')}.png`;
    let o = null;
    if (tam) { const r = await this.t.tim(tam[0], tam[1] || {}); o = [r.x, r.y, r.w, r.h]; }
    await this.t.chup(`${RA}/anh/${ten}`);
    this.b.push({ c, anh: ten, con, bam, tam: o, ...(rieng || {}) });
  }
  /** Bấm vào phần tử rồi chụp kết quả. c là số thứ tự câu đọc mà bước này đi kèm. */
  async bam(c, q, o = {}) {
    const r = await this.t.tim(q, o); const x = r.x + (o.lech?.[0] ?? r.w / 2), y = r.y + (o.lech?.[1] ?? r.h / 2);
    await this.t.bamTai(x, y); await this.them(c, q, { ...o, bam: true, con: [x, y] });
  }
  async nhap(c, q, chu, o = {}) {
    const r = await this.t.tim(q, o); const x = r.x + Math.min(r.w / 2, 120), y = r.y + r.h / 2;
    await this.t.bamTai(x, y, o.thay ? 3 : 1);
    const nua = o.lien || chu.length < 5 ? [chu] : [chu.slice(0, Math.ceil(chu.length / 2)), chu.slice(Math.ceil(chu.length / 2))];
    for (const [i, p] of nua.entries()) { await this.t.go(p); await this.them(c, q, { ...o, bam: i === 0, con: [x, y], cho: i === nua.length - 1 ? (o.cho ?? 350) : 60 }); }
  }
  async xem(c, tam, o = {}) { await this.them(c, '', { ...o, tam: tam ? [tam, o] : null }); }
}
async function dangNhap(ten) {
  const t = await chrome.trang(); await t.mo(NV);
  const o = await t.tim('css:input:not([type=password]):not([type=checkbox])'); await t.bamTai(o.x + 20, o.y + 10); await t.go(ten);
  const m = await t.tim('css:input[type=password]'); await t.bamTai(m.x + 20, m.y + 10); await t.go(MK);
  await t.phim('Enter', 'Enter', 13); await t.js(`new Promise((ok, loi) => { const h = Date.now(); const i = setInterval(() => { if (document.body.innerText.includes('Đăng Xuất')) { clearInterval(i); ok(1); } else if (Date.now() - h > 12000) { clearInterval(i); loi(new Error('Không đăng nhập được ${ten}')); } }, 150); })`);
  await t.yen(600); return t;
}
const menu = (t, ten) => t.tim(ten, { the: 'button', dung: true }).then((r) => t.bamTai(r.x + r.w / 2, r.y + r.h / 2)).then(() => t.yen(900));
const HOI = { trong: '[role=alertdialog]' };

try {
  const phien = []; for (const u of ['admin', 'bs.khoa', 'letan', 'ktv', 'duocsi', 'thungan']) phien.push(await dangNhap(u));
  const [qt, bs, lt, ktv, ds, tn] = phien;
  const dt = await chrome.trang({ rong: 390, cao: 844, tiLe: 3, diDong: true });
  cuoi = dt; await dt.mo(`${BN}/#tai-khoan`); await dt.chup(`${RA}/anh/web-bn.png`);
  for (const [q, v] of [['css:form input[type=tel]', '0900000001'], ['css:form input[type=password]', MK]]) { const r = await dt.tim(q); await dt.bamTai(r.x + 30, r.y + r.h / 2); await dt.go(v); }
  let r = await dt.tim('css:form button[type=submit]', { trong: 'main' }); await dt.bamTai(r.x + r.w / 2, r.y + r.h / 2); await dt.tim('Đã đăng nhập'); 
  await qt.chup(`${RA}/anh/web-nv.png`);

  const LAN = 'Nguyễn Thị Lan', HANG = { the: 'tr' }; let k;
  const doan = async (so, viec) => { try { await viec(); } catch (e) { console.error('LỖI cảnh', so, 'sau bước', k?.b.length, e.message); await k?.t.chup(`${RA}/loi-${so}.png`); } };

  // 3. Đặt lịch
  await doan(3, async () => {
  k = new Canh(3, dt, 'dienthoai');
  await dt.js("location.hash='trang-chu'"); await k.xem(0, null, { cho: 1200 });
  await k.bam(0, 'Đặt lịch hẹn', { thu: -1, the: 'a', cho: 1200 });
  await k.bam(0, 'css:button[role=combobox][aria-label="Chuyên khoa"], [role=combobox][aria-label="Chuyên khoa"]', { cho: 400 });
  await k.bam(0, 'Khoa Khám Bệnh', { the: '[role=option]' });
  await k.bam(0, 'css:[role=combobox][aria-label="Bác sĩ"]', { cho: 400 });
  await k.bam(0, 'Trần Minh Khoa', { the: '[role=option]' });
  await k.bam(1, 'css:button[aria-label^="Thứ"], button[aria-label^="Chủ"]', { cho: 1300 });
  const gio = await dt.js("[...document.querySelectorAll('main button')].filter((b) => /^\\d\\d:\\d\\d$/.test(b.innerText.trim()) && !b.disabled).map((b) => b.innerText.trim())[1]");
  await k.bam(1, gio, { the: 'button', dung: true, cho: 900 });
  await k.nhap(1, 'css:textarea', 'Ho, đau họng 3 ngày');
  await k.bam(1, 'css:input[type=checkbox]', { thu: -1 });
  await k.bam(2, 'Kiểm tra thông tin', { the: 'button', cho: 900 });
  await k.bam(2, 'Xác nhận đặt lịch', { the: 'button', cho: 1400 });
  await dt.chup(`${RA}/anh/phieu-hen.png`);
  });

  // 4. Tiếp đón
  await doan(4, async () => {
  await menu(lt, 'Đón Tiếp');
  k = new Canh(4, lt);
  await k.xem(0, null);
  await k.bam(0, 'Lịch Hẹn (', { the: 'button', cho: 1200 });
  await k.nhap(0, 'Tìm mã BN', 'Lan', { the: 'input', lien: true, cho: 900 });
  await k.bam(0, LAN, { ...HANG, lech: [200, 12], cho: 1200 });
  await k.bam(0, 'Khám Mắt', { the: 'button,[role=combobox]', cho: 300 });
  await k.bam(0, 'Khám Nội tổng quát', { the: '[role=option]', cho: 300 });
  await k.bam(0, 'Tiếp nhận lịch hẹn', { the: 'button', cho: 1300 });
  const phieu = await lt.co('css:.sw-print-window');
  if (phieu) { await k.xem(0, 'css:.sw-print-window'); await k.bam(1, 'Đóng', { trong: '.sw-print-window', the: 'button' }); }
  await k.bam(1, 'Lịch Hẹn (', { the: 'button', cho: 1000 });
  await k.nhap(1, 'Tìm mã BN', '0900000003', { the: 'input', lien: true, thay: true, cho: 900 });
  await k.bam(1, 'Không đến', { the: 'button', cho: 1000 });
  await k.bam(2, 'Đăng Ký Khám Bệnh', { the: 'button', cho: 600 });
  await k.bam(2, 'Bệnh Nhân Mới', { the: 'button', cho: 500 });
  await k.nhap(2, 'css:input[placeholder="Nhập SĐT..."]', '0900000002', { lien: true });
  await k.bam(2, 'Tra cứu BN cũ', { the: 'button', cho: 1200 });
  writeFileSync(`${RA}/do.json`, JSON.stringify(await lt.js("[...document.querySelectorAll('button')].map((b) => b.innerText.trim()).filter(Boolean)")));
  await k.xem(3, '2. THÔNG TIN THẺ BHYT', { the: 'div' });
  await k.bam(3, 'Lưu & Cấp STT Khám', { the: 'button', cho: 1500 });
  if (await lt.co('css:.sw-print-window')) { await k.xem(3, 'css:.sw-print-window'); await k.bam(4, 'Đóng', { trong: '.sw-print-window', the: 'button' }); }
  await k.xem(4, 'Trạng Thái Phòng Khám', { the: 'div' });
  });

  // 5. Khám bệnh
  await doan(5, async () => {
  await menu(bs, 'Khám Bệnh');
  k = new Canh(5, bs);
  await k.bam(0, LAN.toUpperCase(), { the: 'tr', cho: 1000 });
  await k.xem(0, 'DỊ ỨNG ĐÃ GHI NHẬN', { the: 'div' });
  await k.xem(1, 'DỊ ỨNG ĐÃ GHI NHẬN', { the: 'div' });
  await k.bam(2, 'Bắt Đầu Khám', { the: 'button', cho: 900 });
  const o = async (i, v) => k.nhap(2, 'css:.sw-input, input', v, {});
  await bs.js(`(() => { const nhan = { 'Mạch': '82', 'Nhiệt độ': '37.6', 'HA Thu': '115', 'HA Trương': '75', 'Nhịp thở': '18', 'SpO2 (%)': '98', 'Cân (kg)': '52', 'Cao (cm)': '158' };
    const dat = Object.getOwnPropertyDescriptor(HTMLInputElement.prototype, 'value').set;
    for (const d of document.querySelectorAll('.sw-form-label')) { const v = nhan[d.innerText.trim()], i = d.parentElement.querySelector('input'); if (v && i) { dat.call(i, v); i.dispatchEvent(new Event('input', { bubbles: true })); } } })()`);
  await k.xem(2, 'Mạch', { cho: 300 });
  await k.nhap(2, 'css:textarea', 'Ho, đau họng 3 ngày, sốt nhẹ.', { cho: 300 });
  await k.nhap(2, 'Gõ mã/tên bệnh', 'J06', { the: 'input', cho: 900, lien: true });
  await k.bam(2, 'J06.9', { the: 'div', cho: 400 });
  await k.bam(2, 'Xét Nghiệm (', { the: 'button', cho: 900 });
  await k.nhap(2, 'Tìm xét nghiệm', 'tế bào máu', { the: 'input', cho: 900, lien: true });
  await k.bam(2, 'Chỉ định', { the: 'td button', cho: 900 });
  await k.bam(2, 'CĐHA & Thăm Dò (', { the: 'button', cho: 900 });
  await k.nhap(2, 'css:input[placeholder^="Tìm siêu âm"]', 'ngực', { thay: true, cho: 900, lien: true });
  await k.bam(2, 'Chỉ định', { the: 'td button', cho: 900 });
  await bs.bamTai(...Object.values(await bs.tim('Lưu (F2)', { the: 'button' })).slice(0, 2).map((v) => v + 15)); await bs.yen(900);
  });

  // 6. Xét nghiệm
  await doan(6, async () => {
  await menu(ktv, 'Lấy Mẫu Bệnh Phẩm');
  k = new Canh(6, ktv);
  await k.bam(0, LAN, { ...HANG, lech: [200, 12], cho: 900 });
  await k.bam(0, 'Lấy Mẫu', { the: 'button.sw-ribbon-btn', dung: true, cho: 900 });
  await menu(ktv, 'Xét Nghiệm');
  await k.bam(0, LAN, { ...HANG, lech: [200, 12], cho: 1000 });
  await k.bam(0, 'css:.sw-ribbon-btn', { thu: 1, cho: 900 });
  for (const [i, v] of ['11.2', '4.6', '132'].entries()) { const n = await ktv.js("document.querySelectorAll('.sw-table input').length"); if (i * 5 + 1 < n) await k.nhap(0, 'css:.sw-table input', v, { thu: i * 5 + 1, thay: true, lien: true, cho: 250 }); }
  await k.nhap(0, 'css:[placeholder^="Nhập kết luận xét nghiệm"]', 'Bạch cầu tăng nhẹ.', { thay: true, lien: true });
  await k.bam(0, 'Lưu Nháp', { the: 'button.sw-ribbon-btn', cho: 900 });
  await menu(qt, 'Xét Nghiệm');
  k.t = qt; await k.bam(1, LAN, { ...HANG, lech: [200, 12], cho: 1000 });
  await k.bam(1, 'Duyệt & Trả KQ', { the: 'button.sw-ribbon-btn', cho: 1300 });
  k.t = bs; await bs.bamTai(...Object.values(await bs.tim('Làm Mới', { the: 'button' })).slice(0, 2).map((v) => v + 15)); await bs.yen(1000);
  await k.bam(2, LAN.toUpperCase(), { the: 'tr', cho: 900 });
  await k.bam(2, 'Xét Nghiệm (', { the: 'button', cho: 900 });
  });

  // 7. Chẩn đoán hình ảnh
  await doan(7, async () => {
  await menu(ktv, 'CĐHA & Thăm Dò');
  k = new Canh(7, ktv);
  await k.bam(0, LAN, { ...HANG, lech: [200, 12], cho: 900 });
  await ktv.chonTep('input[type=file]', ANH); await nghi(1500);
  await k.xem(0, 'Hình ảnh kết quả (', { cho: 800 });
  await k.bam(0, 'Mức bình thường', { the: 'button', cho: 500 });
  await k.bam(0, 'Lưu Nháp', { the: 'button.sw-ribbon-btn', cho: 900 });
  await menu(qt, 'CĐHA & Thăm Dò');
  k.t = qt; await k.bam(1, LAN, { ...HANG, lech: [200, 12], cho: 1000 });
  await k.bam(1, 'css:.sw-ribbon-btn', { thu: -2, cho: 1300 });
  await k.bam(2, 'In Phiếu', { the: 'button.sw-ribbon-btn', cho: 1500 });
  await k.xem(2, 'css:.sw-print-window');
  await qt.bamTai(...Object.values(await qt.tim('Đóng', { the: 'button', trong: '.sw-print-window' })).slice(0, 2).map((v) => v + 8));
  });

  // 8. Kê đơn
  await doan(8, async () => {
  k = new Canh(8, bs);
  await k.bam(0, 'Thuốc (', { the: 'button', cho: 700 });
  await k.nhap(1, 'VD: vitamin', 'Amoxi', { the: 'input', cho: 1000, lien: true });
  await k.bam(1, 'Vigentin', { the: 'div', cho: 500 });
  await k.bam(1, 'Thêm', { the: 'button', cho: 500 });
  await k.bam(1, 'Lưu Đơn Thuốc', { the: 'button', cho: 1200 });
  await k.xem(1, 'css:[role=alertdialog]', {});
  await k.xem(2, 'css:[role=alertdialog]', {});
  await k.bam(3, 'Quay lại sửa đơn', { the: 'button', cho: 500 });
  await k.bam(3, 'css:td button', { thu: -1, cho: 500 });
  for (const ten of ['Azithro', 'Paracetamol']) {
    await k.nhap(3, 'VD: vitamin', ten, { the: 'input', cho: 1000, lien: true });
    await k.bam(3, ten === 'Azithro' ? 'Azithromycin' : 'Paracetamol 500mg', { the: 'div', cho: 400 });
    await bs.js(`(() => { const l = [...document.querySelectorAll('.sw-form-label')].find((e) => e.innerText.trim() === 'Tổng SL'); const i = l.parentElement.querySelector('input'); Object.getOwnPropertyDescriptor(HTMLInputElement.prototype, 'value').set.call(i, '${ten === 'Azithro' ? 1 : 10}'); i.dispatchEvent(new Event('input', { bubbles: true })); })()`);
    await k.bam(3, 'Thêm', { the: 'button', cho: 400 });
  }
  await k.bam(3, 'Lưu Đơn Thuốc', { the: 'button', cho: 1300 });
  await bs.bamTai(...Object.values(await bs.tim('Hoàn Tất', { the: 'button' })).slice(0, 2).map((v) => v + 15)); await bs.yen(1500);
  });

  // 9. Thu ngân
  await doan(9, async () => {
  await menu(tn, 'Thu Ngân');
  k = new Canh(9, tn);
  await k.nhap(0, 'css:input[placeholder^="Tìm tên, mã BN, mã lượt"]', 'Lan', { lien: true, cho: 1200 });
  await k.bam(0, LAN, { the: 'tr', cho: 1200 });
  await k.xem(0, null, {});
  await k.bam(1, 'VNPay-QR', { the: 'button,[role=combobox]', cho: 300 });
  await k.bam(1, 'Tiền mặt', { the: '[role=option]', cho: 300 });
  await k.bam(1, 'Thanh Toán (F2)', { the: 'button', cho: 1500 });
  if (await tn.co('css:.sw-print-window')) { await k.xem(1, 'css:.sw-print-window'); await k.bam(1, 'Đóng', { the: 'button', trong: '.sw-print-window' }); }
  await k.bam(1, 'In 01/KCCB', { the: 'button', cho: 1500 });
  await k.xem(1, 'css:.sw-print-window');
  await tn.bamTai(...Object.values(await tn.tim('Đóng', { the: 'button', trong: '.sw-print-window' })).slice(0, 2).map((v) => v + 8));
  });

  // 10. Nhà thuốc
  await doan(10, async () => {
  await menu(ds, 'Nhà Thuốc');
  k = new Canh(10, ds);
  await k.bam(0, LAN, { ...HANG, lech: [300, 12], cho: 1000 });
  await k.bam(0, 'Cấp phát', { the: 'button', dung: true, cho: 1400 });
  await k.bam(1, 'Tồn Kho', { the: 'button', cho: 1200 });
  await k.xem(1, 'còn', { the: 'td' });
  await k.bam(2, 'Phiếu Kho', { the: 'button', cho: 1300 });
  await k.bam(2, 'css:tbody tr', { thu: 0, lech: [200, 12], cho: 900 });
  await k.bam(2, 'In phiếu', { the: 'button', cho: 1300 });
  await k.xem(2, 'css:.sw-print-window');
  });

  // 11. Chốt ca
  await doan(11, async () => {
  k = new Canh(11, tn);
  await k.bam(0, 'Chốt Ca', { the: 'button.sw-ribbon-btn', cho: 1200 });
  const phaiCo = await tn.js("Number([...document.querySelectorAll('[role=dialog] tr')].find((r) => r.innerText.startsWith('Tiền mặt phải có')).cells[1].innerText.replace(/[^\\d]/g, ''))");
  await k.nhap(0, 'css:#sc-cash', String(phaiCo - 20000), { lien: true, cho: 400 });
  await k.xem(1, 'Cần ghi lý do', { the: 'p' });
  await k.nhap(1, 'css:#sc-note', 'Thối nhầm cho khách.', { cho: 400 });
  await k.bam(2, 'Chốt ca', { the: 'button', trong: '[role=dialog]', dung: true, cho: 1500 });
  await k.bam(2, 'In', { the: 'button', trong: '[role=dialog]', dung: true, cho: 1300 }).catch(() => {});
  if (await tn.co('css:.sw-print-window')) await k.xem(2, 'css:.sw-print-window');
  });

  // 12. Nhân sự
  await doan(12, async () => {
  await menu(bs, 'Nhân Sự');
  k = new Canh(12, bs);
  await k.bam(0, 'Nghỉ Phép', { the: 'button', cho: 900 });
  const ngay = await bs.js("(() => { const d = new Date(); d.setDate(d.getDate() + 7); if (d.getDay() === 0) d.setDate(d.getDate() + 1); const s = new Date(d - d.getTimezoneOffset() * 6e4).toISOString().slice(0, 10); const dat = Object.getOwnPropertyDescriptor(HTMLInputElement.prototype, 'value').set; for (const n of ['Từ ngày', 'Đến ngày']) { const i = document.querySelector(`input[aria-label=\"${n}\"]`); dat.call(i, s); i.dispatchEvent(new Event('input', { bubbles: true })); } return s; })()");
  await k.nhap(0, 'Lý do nghỉ', 'Việc gia đình', { the: 'input' });
  await k.bam(0, 'Gửi đơn', { the: 'button', cho: 1200 });
  await k.bam(0, 'In đơn', { the: 'button', cho: 1300 });
  await k.xem(0, 'css:.sw-print-window');
  await menu(qt, 'Nhân Sự');
  await qt.bamTai(...Object.values(await qt.tim('Nghỉ Phép', { the: 'button' })).slice(0, 2).map((v) => v + 10)); await qt.yen(900);
  k.t = qt; await k.xem(1, null);
  await k.bam(1, 'Duyệt', { the: 'button', dung: true, cho: 1300 });
  await menu(lt, 'Đón Tiếp');
  k.t = lt; await k.bam(1, 'Đặt Lịch Hẹn', { the: 'button', cho: 900 });
  writeFileSync(`${RA}/do2.json`, JSON.stringify(await lt.js("[...document.querySelectorAll('input,select,button')].map((b) => [b.tagName, b.type, (b.innerText || b.value || b.placeholder || '').trim().slice(0, 40)].join('|'))")));
  await lt.js(`(() => { const dat = Object.getOwnPropertyDescriptor(HTMLInputElement.prototype, 'value').set; const i = [...document.querySelectorAll('input[type=date]')].pop(); dat.call(i, '${ngay}'); i.dispatchEvent(new Event('input', { bubbles: true })); })()`);
  await lt.yen(1200); await k.xem(1, null);
  await lt.bamTai(...Object.values(await lt.tim('Hủy', { the: 'button', dung: true })).slice(0, 2).map((v) => v + 8));
  k.t = qt; await k.bam(2, 'Lịch Trực', { the: 'button.sw-ribbon-btn', cho: 1000 });
  await qt.tim('Chấm Công', { the: 'button.sw-ribbon-btn' }).then((r) => qt.bamTai(r.x + 20, r.y + 20)); await qt.yen(800);
  await qt.js(`(() => { const i = document.querySelector('input[type=date]'), n = new Date(); const s = new Date(Date.UTC(n.getFullYear(), n.getMonth() - 1, 1)).toISOString().slice(0, 10); Object.getOwnPropertyDescriptor(HTMLInputElement.prototype, 'value').set.call(i, s); i.dispatchEvent(new Event('input', { bubbles: true })); })()`);
  await k.bam(2, 'Xem', { the: 'button', dung: true, cho: 1100 });
  await k.bam(2, 'Bảng Lương', { the: 'button.sw-ribbon-btn', cho: 1200 });
  await k.bam(2, 'Kỳ lương', { the: 'button,[role=combobox]', cho: 300 });
  await k.bam(2, 'css:[role=option]', { thu: 1, cho: 1200 });
  await k.bam(2, 'Xuất Excel', { the: 'button', cho: 900 });
  });

  // 13. Báo cáo
  await doan(13, async () => {
  await menu(qt, 'Báo Cáo');
  k = new Canh(13, qt);
  await k.xem(0, null, { cho: 800 });
  await k.bam(0, 'Doanh Thu', { the: 'button.sw-ribbon-btn', cho: 400 });
  await k.bam(0, 'Theo Phòng Khám', { the: 'button,div', cho: 700 });
  await k.bam(0, 'Xác nhận & Mở Biểu Đồ', { the: 'button', cho: 1500 });
  await k.xem(0, null);
  await qt.phim('Escape', 'Escape', 27); await qt.yen(300);
  if (await qt.co('Đổi bộ lọc', { the: 'button' })) { const n = await qt.tim('Đổi bộ lọc', { the: 'button' }); await qt.bamTai(n.x + n.w + 20, n.y + n.h / 2); await qt.yen(400); }
  await k.bam(1, 'Xuất – Nhập – Tồn Kho', { the: 'button', cho: 1300 });
  await k.bam(1, 'Xuất Excel', { the: 'button.sw-ribbon-btn', cho: 900 });
  });

  // 14. Phân quyền
  await doan(14, async () => {
  await menu(lt, 'Trang Chủ').catch(() => {});
  k = new Canh(14, lt); await k.xem(0, null, { cho: 800 });
  await menu(qt, 'Trang Chủ'); k.t = qt; await k.xem(0, null, { cho: 800 });
  for (let i = 0; i < 3; i++) { const d = await tn.co('Đóng', { the: 'button' }); if (!d) break; await tn.bamTai(d.x + d.w / 2, d.y + d.h / 2); await tn.yen(400); }
  await menu(tn, 'Trang Chủ'); k.t = tn; await k.xem(1, null, { cho: 600 });
  await menu(qt, 'Quản Lý Hệ Thống'); k.t = qt; await k.bam(2, 'Phân Quyền', { the: 'button.sw-ribbon-btn', cho: 1200 });
  await k.bam(2, 'Nhật Ký', { the: 'button.sw-ribbon-btn', cho: 1300 });
  });

} catch (e) {
  console.error('LỖI cảnh', hien?.id, e.message); await (hien?.t ?? cuoi)?.chup(`${RA}/loi.png`);
}
writeFileSync(`${RA}/canh.json`, JSON.stringify(canh, null, 1));
await chrome.dong();
for (const [i, c] of Object.entries(canh)) console.log(i, c.buoc.length, 'bước');
