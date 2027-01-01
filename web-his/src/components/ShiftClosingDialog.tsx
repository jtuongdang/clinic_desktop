import React, { useCallback, useEffect, useState } from 'react';
import { apiRequest } from '../lib/api';
import { getPrintFacility } from '../lib/printExport';
import { SwingPrintDialog } from './SwingPrintDialog';

interface OpenDay {
  ngay: string; soPhieuThu: number; soPhieuHoan: number;
  tienMatThu: number; khongTienMatThu: number; tienMatHoan: number; khongTienMatHoan: number;
}
interface Closing extends OpenDay {
  id: number; thuNgan: string; tienMatThucDem: number; chenhLech: number; ghiChu: string; chotLuc: string;
}

const fmt = (n: number) => `${Math.round(n).toLocaleString('vi-VN')}đ`;
const ngayVn = (iso: string) => iso.slice(0, 10).split('-').reverse().join('/');

const ClosingPrint: React.FC<{ c: Closing; onClose: () => void }> = ({ c, onClose }) => {
  const row = (label: string, value: number, bold = false) => (
    <tr style={bold ? { fontWeight: 700 } : undefined}><td>{label}</td><td style={{ textAlign: 'right' }}>{fmt(value)}</td></tr>
  );
  const sign = (role: string, name = '') => (
    <div style={{ textAlign: 'center', width: '33%' }}><strong>{role}</strong><div style={{ fontStyle: 'italic' }}>(Ký, ghi rõ họ tên)</div><div style={{ height: 64 }}>&nbsp;</div><strong>{name}</strong></div>
  );
  return (
    <SwingPrintDialog title={`Biên bản chốt ca số ${c.id}`} onClose={onClose}>
      <strong style={{ textTransform: 'uppercase' }}>{getPrintFacility()}</strong>
      <h2 style={{ textAlign: 'center', fontSize: 18, margin: '14px 0 2px' }}>BIÊN BẢN CHỐT CA THU NGÂN</h2>
      <div style={{ textAlign: 'center', fontStyle: 'italic', marginBottom: 14 }}>Số {c.id}, ngày thu {ngayVn(c.ngay)}</div>
      <p>Thu ngân: <strong>{c.thuNgan}</strong>. Số phiếu thu: <strong>{c.soPhieuThu}</strong>. Số phiếu hoàn: <strong>{c.soPhieuHoan}</strong>.</p>
      <table className="sw-slip-table">
        <thead><tr><th>Nội dung</th><th>Số tiền</th></tr></thead>
        <tbody>
          {row('Thu tiền mặt', c.tienMatThu)}
          {row('Hoàn tiền mặt', c.tienMatHoan)}
          {row('Tiền mặt phải có', c.tienMatThu - c.tienMatHoan, true)}
          {row('Tiền mặt đếm được', c.tienMatThucDem, true)}
          {row('Chênh lệch', c.chenhLech, true)}
          {row('Thu chuyển khoản, thẻ', c.khongTienMatThu)}
          {row('Hoàn chuyển khoản, thẻ', c.khongTienMatHoan)}
        </tbody>
      </table>
      <p>Lý do chênh lệch, ghi chú: {c.ghiChu || 'Không có'}</p>
      <div style={{ display: 'flex', justifyContent: 'space-between', marginTop: 24 }}>
        {sign('THU NGÂN', c.thuNgan)}{sign('THỦ QUỸ')}{sign('KẾ TOÁN')}
      </div>
    </SwingPrintDialog>
  );
};

/** Cuối ca thu ngân đếm tiền mặt, hệ thống so với phiếu thu và phiếu hoàn rồi lưu biên bản không sửa được. */
export const ShiftClosingDialog: React.FC<{ onClose: () => void }> = ({ onClose }) => {
  const [open, setOpen] = useState<OpenDay[]>([]);
  const [closed, setClosed] = useState<Closing[]>([]);
  const [day, setDay] = useState('');
  const [counted, setCounted] = useState('');
  const [note, setNote] = useState('');
  const [busy, setBusy] = useState(false);
  const [printing, setPrinting] = useState<Closing | null>(null);
  const [notice, setNotice] = useState<{ type: 'ok' | 'err'; text: string } | null>(null);

  const load = useCallback(async () => {
    try {
      const [a, b] = await Promise.all([
        apiRequest<{ items: OpenDay[] }>('/api/his/billing/shift-closings/open'),
        apiRequest<{ items: Closing[] }>('/api/his/billing/shift-closings'),
      ]);
      setOpen(a.items);
      setClosed(b.items);
      setDay((d) => (a.items.some((x) => x.ngay === d) ? d : a.items[0]?.ngay || ''));
    } catch (e) {
      setNotice({ type: 'err', text: (e as Error).message });
    }
  }, []);
  useEffect(() => { load(); }, [load]);

  const cur = open.find((x) => x.ngay === day);
  const expected = cur ? cur.tienMatThu - cur.tienMatHoan : 0;
  const cash = counted.trim() === '' ? null : Number(counted.replace(/[.,\s]/g, ''));
  const diff = cash === null || Number.isNaN(cash) ? null : cash - expected;

  const submit = async () => {
    if (!cur || cash === null || diff === null) return;
    setBusy(true);
    try {
      const r = await apiRequest<Closing>('/api/his/billing/shift-closings', {
        method: 'POST',
        body: JSON.stringify({ date: cur.ngay, receiptCount: cur.soPhieuThu + cur.soPhieuHoan, countedCash: cash, note }),
      });
      setNotice({ type: 'ok', text: `Đã chốt ngày ${ngayVn(r.ngay)}, biên bản số ${r.id}.` });
      setCounted('');
      setNote('');
      setPrinting(r);
    } catch (e) {
      setNotice({ type: 'err', text: (e as Error).message });
    } finally {
      setBusy(false);
      load();
    }
  };

  const num: React.CSSProperties = { textAlign: 'right' };
  return (
    <>
    {printing && <ClosingPrint c={printing} onClose={() => setPrinting(null)} />}
    <div role="dialog" aria-label="Chốt ca thu ngân" style={{ position: 'fixed', inset: 0, background: 'rgba(15,23,42,.45)', zIndex: 60, display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
      <div style={{ background: '#fff', width: 860, maxWidth: '96vw', maxHeight: '92vh', display: 'flex', flexDirection: 'column', borderRadius: 6, overflow: 'hidden' }}>
        <div className="sw-section-title" style={{ display: 'flex', justifyContent: 'space-between', padding: '8px 12px' }}>
          <span>Chốt ca thu ngân</span>
          <button type="button" className="sw-btn" onClick={onClose}>Đóng</button>
        </div>
        {notice && <div className={`sw-notice ${notice.type}`}>{notice.text}</div>}
        <div style={{ padding: 12, overflow: 'auto' }}>
          {!cur && <p>Bạn không còn phiếu nào chưa chốt.</p>}
          {cur && (
            <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 16 }}>
              <div>
                <label className="sw-form-label" htmlFor="sc-day">Ngày thu chưa chốt ({open.length})</label>
                <select id="sc-day" className="sw-select" style={{ width: '100%' }} value={day} onChange={(e) => { setDay(e.target.value); setCounted(''); }}>
                  {open.map((d) => <option key={d.ngay} value={d.ngay}>{ngayVn(d.ngay)}: {d.soPhieuThu} phiếu thu, {d.soPhieuHoan} phiếu hoàn</option>)}
                </select>
                <table className="sw-slip-table" style={{ marginTop: 8, width: '100%' }}>
                  <tbody>
                    <tr><td>Thu tiền mặt</td><td style={num}>{fmt(cur.tienMatThu)}</td></tr>
                    <tr><td>Hoàn tiền mặt</td><td style={num}>-{fmt(cur.tienMatHoan)}</td></tr>
                    <tr style={{ fontWeight: 700 }}><td>Tiền mặt phải có</td><td style={num}>{fmt(expected)}</td></tr>
                    <tr><td>Chuyển khoản, thẻ</td><td style={num}>{fmt(cur.khongTienMatThu - cur.khongTienMatHoan)}</td></tr>
                  </tbody>
                </table>
              </div>
              <div>
                <label className="sw-form-label" htmlFor="sc-cash">Tiền mặt đếm được</label>
                <input id="sc-cash" className="sw-input" style={{ width: '100%' }} inputMode="numeric" value={counted} onChange={(e) => setCounted(e.target.value)} />
                {diff !== null && diff !== 0 && <p style={{ color: '#b91c1c', margin: '6px 0' }}>{diff > 0 ? 'Thừa' : 'Thiếu'} {fmt(Math.abs(diff))}. Cần ghi lý do.</p>}
                {diff === 0 && <p style={{ color: '#15803d', margin: '6px 0' }}>Khớp với hệ thống.</p>}
                <label className="sw-form-label" htmlFor="sc-note">Ghi chú</label>
                <input id="sc-note" className="sw-input" style={{ width: '100%' }} maxLength={500} value={note} onChange={(e) => setNote(e.target.value)} />
                <button type="button" className="sw-btn sw-btn-primary" style={{ marginTop: 10 }} disabled={busy || diff === null || (diff !== 0 && !note.trim())} onClick={submit}>Chốt ca</button>
              </div>
            </div>
          )}
          <h4 style={{ margin: '16px 0 6px' }}>Biên bản 30 ngày gần đây</h4>
          <table className="sw-table">
            <thead><tr><th>Số</th><th>Ngày thu</th><th>Thu ngân</th><th style={num}>Phiếu</th><th style={num}>Phải có</th><th style={num}>Đếm được</th><th style={num}>Lệch</th><th>Ghi chú</th><th /></tr></thead>
            <tbody>
              {closed.map((c) => (
                <tr key={c.id}>
                  <td>{c.id}</td><td>{ngayVn(c.ngay)}</td><td>{c.thuNgan}</td><td style={num}>{c.soPhieuThu + c.soPhieuHoan}</td>
                  <td style={num}>{fmt(c.tienMatThu - c.tienMatHoan)}</td><td style={num}>{fmt(c.tienMatThucDem)}</td>
                  <td style={{ ...num, color: c.chenhLech ? '#b91c1c' : undefined }}>{fmt(c.chenhLech)}</td><td>{c.ghiChu}</td>
                  <td><button type="button" className="sw-btn" onClick={() => setPrinting(c)}>In</button></td>
                </tr>
              ))}
              {closed.length === 0 && <tr><td colSpan={9}>Chưa có biên bản.</td></tr>}
            </tbody>
          </table>
        </div>
      </div>
    </div>
    </>
  );
};
