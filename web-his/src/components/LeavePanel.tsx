import React, { useCallback, useEffect, useState } from 'react';
import { apiRequest } from '../lib/api';
import { LeaveFormPrint, LEAVE_TYPES, type LeaveFormData } from './LeaveFormPrint';

interface Leave {
  id: number; maNhanVien: number; maNV: string; hoTen: string; loai: string; tuNgay: string; denNgay: string;
  lyDo: string; trangThai: string; nguoiDuyet: string; ghiChuDuyet: string; soCaTruc: number; soLichHen: number;
}
const TRANG_THAI: Record<string, string> = { CHO_DUYET: 'Chờ duyệt', DA_DUYET: 'Đã duyệt', TU_CHOI: 'Từ chối', HUY: 'Đã hủy' };
const ngayVn = (iso: string) => iso.split('-').reverse().join('/');

/** Nhân viên nộp đơn nghỉ; quản trị viên duyệt. Đơn đã duyệt khóa khung giờ đặt lịch của bác sĩ. */
export const LeavePanel: React.FC<{ isAdmin: boolean; userId: number; facilityName: string; employees: { id: number; hoTen: string }[] }> = ({ isAdmin, userId, facilityName, employees }) => {
  const [items, setItems] = useState<Leave[]>([]);
  const [status, setStatus] = useState('');
  const [form, setForm] = useState({ employeeId: userId, type: 'PHEP_NAM', from: '', to: '', reason: '' });
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState<{ type: 'ok' | 'err'; text: string } | null>(null);

  /** 'BLANK' là in mẫu trống để viết tay. */
  const [printing, setPrinting] = useState<LeaveFormData | 'BLANK' | null>(null);

  const openPrint = async (id: number) => {
    try { setPrinting(await apiRequest<LeaveFormData>(`/api/his/hr/leaves/${id}`)); }
    catch (e) { setNotice({ type: 'err', text: (e as Error).message }); }
  };
  const load = useCallback(() => {
    apiRequest<{ items: Leave[] }>(`/api/his/hr/leaves${status ? `?status=${status}` : ''}`)
      .then((r) => setItems(r.items))
      .catch((e) => setNotice({ type: 'err', text: (e as Error).message }));
  }, [status]);
  useEffect(load, [load]);

  const run = async (fn: () => Promise<string>) => {
    setBusy(true);
    try { setNotice({ type: 'ok', text: await fn() }); }
    catch (e) { setNotice({ type: 'err', text: (e as Error).message }); }
    finally { setBusy(false); load(); }
  };
  const create = (e: React.FormEvent) => {
    e.preventDefault();
    run(async () => {
      await apiRequest('/api/his/hr/leaves', { method: 'POST', body: JSON.stringify(form) });
      setForm((f) => ({ ...f, from: '', to: '', reason: '' }));
      return 'Đã gửi đơn nghỉ, chờ duyệt.';
    });
  };
  const decide = (l: Leave, approve: boolean) => {
    let note: string | null = '';
    if (!approve) { note = window.prompt(`Lý do từ chối đơn của ${l.hoTen}:`); if (!note?.trim()) return; }
    else if (l.soLichHen > 0 && !window.confirm(`${l.hoTen} còn ${l.soLichHen} lịch hẹn trong thời gian nghỉ. Duyệt rồi tiếp đón phải dời các lịch này. Vẫn duyệt?`)) return;
    run(async () => {
      const r = await apiRequest<{ leaveShifts: number; appointmentsToMove: number }>(`/api/his/hr/leaves/${l.id}/decision`, { method: 'POST', body: JSON.stringify({ approve, note }) });
      if (!approve) return 'Đã từ chối đơn.';
      return `Đã duyệt. Chấm phép ${r.leaveShifts} ca trực${r.appointmentsToMove ? `, còn ${r.appointmentsToMove} lịch hẹn cần dời` : ''}.`;
    });
  };
  const cancel = (l: Leave) => {
    if (!window.confirm('Hủy đơn nghỉ này?')) return;
    run(async () => { await apiRequest(`/api/his/hr/leaves/${l.id}/cancel`, { method: 'POST' }); return 'Đã hủy đơn nghỉ.'; });
  };

  return (
    <div style={{ flex: 1, minHeight: 0, display: 'flex', flexDirection: 'column', overflow: 'hidden' }}>
      {notice && <div className={`sw-notice ${notice.type}`}>{notice.text}</div>}
      <form onSubmit={create} style={{ display: 'flex', gap: 8, padding: 8, background: '#f8fafc', borderBottom: '1px solid #cbd5e1', alignItems: 'center', flexWrap: 'wrap' }}>
        {isAdmin && (
          <select className="sw-select" aria-label="Nhân viên" value={form.employeeId} onChange={(e) => setForm({ ...form, employeeId: Number(e.target.value) })}>
            {employees.map((n) => <option key={n.id} value={n.id}>{n.hoTen}</option>)}
          </select>
        )}
        <select className="sw-select" aria-label="Loại nghỉ" value={form.type} onChange={(e) => setForm({ ...form, type: e.target.value })}>
          {Object.entries(LEAVE_TYPES).map(([k, v]) => <option key={k} value={k}>{v.label}</option>)}
        </select>
        <span>Từ</span><input type="date" required className="sw-input" aria-label="Từ ngày" value={form.from} onChange={(e) => setForm({ ...form, from: e.target.value, to: form.to < e.target.value ? e.target.value : form.to })} />
        <span>đến</span><input type="date" required className="sw-input" aria-label="Đến ngày" min={form.from} value={form.to} onChange={(e) => setForm({ ...form, to: e.target.value })} />
        <input required maxLength={500} className="sw-input" style={{ flex: 1, minWidth: 160 }} placeholder="Lý do nghỉ" value={form.reason} onChange={(e) => setForm({ ...form, reason: e.target.value })} />
        <button type="submit" className="sw-btn sw-btn-primary" disabled={busy}>Gửi đơn</button>
        <button type="button" className="sw-btn" onClick={() => setPrinting('BLANK')}>In mẫu trống</button>
        <select className="sw-select" aria-label="Lọc trạng thái" value={status} onChange={(e) => setStatus(e.target.value)}>
          <option value="">Tất cả trạng thái</option>
          {Object.entries(TRANG_THAI).map(([k, v]) => <option key={k} value={k}>{v}</option>)}
        </select>
        <div style={{ flexBasis: '100%', color: '#475569', fontSize: 12 }}>{LEAVE_TYPES[form.type].hint}</div>
      </form>
      {printing && <LeaveFormPrint data={printing === 'BLANK' ? null : printing} facilityName={facilityName} onClose={() => setPrinting(null)} />}
      <div className="sw-table-wrap">
        <table className="sw-table">
          <thead><tr><th>Nhân viên</th><th>Loại</th><th>Thời gian</th><th>Lý do</th><th style={{ textAlign: 'right' }}>Ca trực</th><th style={{ textAlign: 'right' }}>Lịch hẹn</th><th>Trạng thái</th><th>Thao tác</th></tr></thead>
          <tbody>
            {items.map((l) => (
              <tr key={l.id}>
                <td><strong>{l.hoTen}</strong> {l.maNV}</td><td>{LEAVE_TYPES[l.loai]?.label || l.loai}</td>
                <td>{ngayVn(l.tuNgay)}{l.denNgay !== l.tuNgay && ` - ${ngayVn(l.denNgay)}`}</td>
                <td>{l.lyDo}{l.ghiChuDuyet && <div style={{ color: '#64748b' }}>Phản hồi: {l.ghiChuDuyet}</div>}</td>
                <td style={{ textAlign: 'right' }}>{l.soCaTruc}</td>
                <td style={{ textAlign: 'right', color: l.soLichHen ? '#b91c1c' : undefined }}>{l.soLichHen}</td>
                <td>{TRANG_THAI[l.trangThai] || l.trangThai}{l.nguoiDuyet && <div style={{ color: '#64748b' }}>{l.nguoiDuyet}</div>}</td>
                <td><div style={{ display: 'flex', gap: 4 }}>
                  <button type="button" className="sw-btn" onClick={() => openPrint(l.id)}>In đơn</button>
                  {isAdmin && l.trangThai === 'CHO_DUYET' && <button type="button" className="sw-btn sw-btn-green" disabled={busy} onClick={() => decide(l, true)}>Duyệt</button>}
                  {isAdmin && l.trangThai === 'CHO_DUYET' && <button type="button" className="sw-btn" disabled={busy} onClick={() => decide(l, false)}>Từ chối</button>}
                  {(isAdmin || l.maNhanVien === userId) && (l.trangThai === 'CHO_DUYET' || l.trangThai === 'DA_DUYET') && <button type="button" className="sw-btn" style={{ color: '#b91c1c' }} disabled={busy} onClick={() => cancel(l)}>Hủy đơn</button>}
                </div></td>
              </tr>
            ))}
            {items.length === 0 && <tr><td colSpan={8}>Chưa có đơn nghỉ nào.</td></tr>}
          </tbody>
        </table>
      </div>
    </div>
  );
};
