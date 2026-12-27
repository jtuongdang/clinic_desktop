import React, { useCallback, useEffect, useState } from 'react';
import { CheckCircle2, RefreshCw, Search } from 'lucide-react';
import { apiRequest } from '../lib/api';
import { SwingPager } from '../components/SwingPager';
import { QueueStatusBadge, QueueStatusLegend, QueueSttCell } from '../components/QueueStatusCell';

interface LabSlip {
  idChiDinh: number; idLuotKham: number; maChiDinh: string; maVach: string; maBenhNhan: string;
  tenBenhNhan: string; doiTuong: string; loaiBenhPham: string; noiLayMau: string; chanDoan: string;
  trangThai: string; tenNguoiChiDinh: string; daThanhToan: boolean;
  xetNghiem: { idChiDinh: number; maDichVu: string; tenDichVu: string; soLuong: number; loaiBenhPham: string; trangThai: string; ghiChu: string }[];
}

const today = () => new Date().toISOString().slice(0, 10);
const daysAgo = (n: number) => { const d = new Date(); d.setDate(d.getDate() - n); return d.toISOString().slice(0, 10); };

export const SpecimenScreen: React.FC = () => {
  const [from, setFrom] = useState(daysAgo(7));
  const [to, setTo] = useState(today());
  const [status, setStatus] = useState('ALL');
  const [kw, setKw] = useState('');
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState(50);
  const [total, setTotal] = useState(0);
  const [items, setItems] = useState<LabSlip[]>([]);
  const [selected, setSelected] = useState<LabSlip | null>(null);
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState<{ type: 'ok' | 'err'; text: string } | null>(null);

  const load = useCallback(async () => {
    const q = new URLSearchParams({ from, to, status, keyword: kw, page: String(page), pageSize: String(pageSize) });
    const res = await apiRequest<{ items: LabSlip[]; total: number }>(`/api/his/paraclinical/specimens?${q.toString()}`);
    setItems(res.items || []);
    setTotal(res.total || 0);
    if (selected) setSelected((res.items || []).find((x) => x.idChiDinh === selected.idChiDinh) || null);
  }, [from, to, status, kw, page, pageSize]);

  useEffect(() => { load().catch(() => {}); }, [load]);

  const collect = async () => {
    if (!selected) return;
    setBusy(true);
    try {
      await apiRequest('/api/his/paraclinical/specimens/collect', {
        method: 'POST',
        body: JSON.stringify({ visitId: selected.idLuotKham, barcode: selected.maVach, orderId: selected.idChiDinh }),
      });
      setNotice({ type: 'ok', text: `Đã lấy mẫu bệnh phẩm (${selected.maVach}).` });
      load();
    } catch (e) { setNotice({ type: 'err', text: (e as Error).message }); } finally { setBusy(false); }
  };

  const canCollect = selected && (selected.trangThai === 'CHO_THUC_HIEN' || selected.trangThai === 'DA_CHI_DINH');

  return (
    <div style={{ display: 'flex', flexDirection: 'column', flex: 1, minHeight: 0, overflow: 'hidden' }}>
      <div className="sw-ribbon">
        <button type="button" className="sw-ribbon-btn" onClick={load}><RefreshCw size={20} color="#0284c7" /><span>Làm Mới</span></button>
        <div className="sw-ribbon-sep" />
        <button type="button" className="sw-ribbon-btn" disabled={!canCollect || busy} onClick={collect}>
          <CheckCircle2 size={20} color="#15803d" /><span>Lấy Mẫu</span>
        </button>
        {selected && (
          <div className="sw-ribbon-patient">
            <div className="name">{selected.tenBenhNhan} | {selected.maBenhNhan} | Barcode: {selected.maVach}</div>
            <div className="sub">Phiếu: {selected.maChiDinh} | {selected.noiLayMau} | {selected.chanDoan || '—'}</div>
          </div>
        )}
      </div>

      {notice && <div className={`sw-notice ${notice.type}`}>{notice.text}</div>}

      <div className="sw-split">
        <div className="sw-left-pane" style={{ width: 350 }}>
          <div className="sw-search-bar"><input placeholder="Barcode, mã BN, họ tên..." value={kw} onChange={(e) => { setKw(e.target.value); setPage(1); }} /><Search size={14} color="#2563eb" /></div>
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 4, padding: 4, background: '#f3f4f6', borderBottom: '1px solid #d1d5db' }}>
            <input type="date" className="sw-input" value={from} onChange={(e) => { setFrom(e.target.value); setPage(1); }} />
            <input type="date" className="sw-input" value={to} onChange={(e) => { setTo(e.target.value); setPage(1); }} />
          </div>
          <div className="sw-left-header-bar">
            <span>Phiếu Lấy Mẫu ({total})</span>
            <select className="sw-select" style={{ height: 22 }} value={status} onChange={(e) => { setStatus(e.target.value); setPage(1); }}>
              <option value="ALL">Tất cả</option><option value="CHO_THUC_HIEN">Chờ lấy mẫu</option><option value="DA_LAY_MAU">Đã lấy mẫu</option><option value="DA_CO_KET_QUA">Đã có KQ</option>
            </select>
          </div>
          <QueueStatusLegend codes={['CHO_THUC_HIEN', 'DA_LAY_MAU', 'DANG_THUC_HIEN', 'CHO_KET_QUA', 'DA_CO_KET_QUA']} />
          <div className="sw-table-wrap">
            <table className="sw-table">
              <thead><tr><th style={{ width: 42, textAlign: 'center' }}>STT</th><th>Bệnh nhân / Barcode</th><th style={{ width: 96 }}>Trạng thái</th></tr></thead>
              <tbody>
                {items.map((s, idx) => (
                  <tr key={`${s.idLuotKham}-${s.maVach}-${s.idChiDinh}`} className={selected?.idChiDinh === s.idChiDinh ? 'selected' : ''} style={{ cursor: 'pointer' }} onClick={() => setSelected(s)}>
                    <QueueSttCell stt={(page - 1) * pageSize + idx + 1} status={s.trangThai} />
                    <td><div style={{ fontWeight: 700 }}>{s.tenBenhNhan}</div><div style={{ fontSize: 11, color: '#4b5563' }}>{s.maBenhNhan} · {s.maVach}</div></td>
                    <td><QueueStatusBadge status={s.trangThai} /></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <SwingPager page={page} pageSize={pageSize} total={total} onChange={(p, sz) => { setPage(p); setPageSize(sz); }} />
        </div>

        <div className="sw-right-pane">
          <div className="sw-table-wrap">
            <table className="sw-table">
              <thead><tr><th>Mã DV</th><th>Tên xét nghiệm</th><th>Loại bệnh phẩm</th><th style={{ textAlign: 'center' }}>SL</th><th>Trạng thái</th><th>Ghi chú</th></tr></thead>
              <tbody>
                {!selected ? (
                  <tr><td colSpan={6} style={{ textAlign: 'center', padding: 24, color: '#6b7280' }}>Chọn phiếu lấy mẫu bên trái.</td></tr>
                ) : (
                  (selected.xetNghiem || []).map((l) => (
                    <tr key={l.idChiDinh}>
                      <td>{l.maDichVu}</td><td><strong>{l.tenDichVu}</strong></td><td>{l.loaiBenhPham}</td>
                      <td style={{ textAlign: 'center' }}>{l.soLuong}</td><td>{l.trangThai}</td><td>{l.ghiChu}</td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        </div>
      </div>
    </div>
  );
};
