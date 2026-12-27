import React, { useCallback, useEffect, useState } from 'react';
import { CheckCircle2, Eraser, Play, Plus, Printer, RefreshCw, RotateCcw, Save, Search, Sparkles, Trash2 } from 'lucide-react';
import { apiRequest } from '../lib/api';
import type { HisSession } from '../types/auth';
import { SwingPrintDialog } from '../components/SwingPrintDialog';
import { SwingPager } from '../components/SwingPager';
import { QueueStatusBadge, QueueStatusLegend, QueueSttCell } from '../components/QueueStatusCell';

interface LabSlip {
  idChiDinh: number; idLuotKham: number; maChiDinh: string; maVach: string; maBenhNhan: string;
  tenBenhNhan: string; ngaySinh: string; gioiTinh: string; diaChi: string; doiTuong: string;
  tenPhong: string; chanDoan: string; tenDichVu: string; trangThai: string; tenNguoiChiDinh: string;
  tenNguoiThucHien: string; ketLuanDangChu: string;
  xetNghiem: { idChiDinh: number; tenDichVu: string; ketLuanDangChu: string }[];
}
interface Indicator { tenChiSo: string; giaTri: string; donViDo: string; khoangThamChieu: string; danhGia: string; }

interface TemplateRow {
  tenChiSo: string;
  normalVal: string;
  donViDo: string;
  khoangThamChieu: string;
}

const normalizeVi = (s: string) =>
  s.normalize('NFD').replace(/[\u0300-\u036f]/g, '').replace(/[đĐ]/g, 'd').toLowerCase();

/** Bộ mẫu chỉ số chuẩn theo từng loại xét nghiệm phổ biến */
function getLabTemplateForService(serviceName: string): TemplateRow[] | null {
  const n = normalizeVi(serviceName || '');
  if (n.includes('te bao mau') || n.includes('cong thuc mau') || n.includes('huyet hoc') || n.includes('ctm')) {
    return [
      { tenChiSo: 'WBC (Bạch cầu)', normalVal: '6.8', donViDo: 'G/L', khoangThamChieu: '4.0 - 10.0' },
      { tenChiSo: 'RBC (Hồng cầu)', normalVal: '4.75', donViDo: 'T/L', khoangThamChieu: '4.0 - 5.5' },
      { tenChiSo: 'HGB (Hemoglobin)', normalVal: '142', donViDo: 'g/L', khoangThamChieu: '120 - 165' },
      { tenChiSo: 'HCT (Hematocrit)', normalVal: '42.5', donViDo: '%', khoangThamChieu: '36 - 48' },
      { tenChiSo: 'MCV', normalVal: '89.2', donViDo: 'fL', khoangThamChieu: '80 - 100' },
      { tenChiSo: 'MCH', normalVal: '29.8', donViDo: 'pg', khoangThamChieu: '27 - 32' },
      { tenChiSo: 'MCHC', normalVal: '334', donViDo: 'g/L', khoangThamChieu: '320 - 360' },
      { tenChiSo: 'PLT (Tiểu cầu)', normalVal: '265', donViDo: 'G/L', khoangThamChieu: '150 - 450' },
      { tenChiSo: 'NEU% (BC Trung tính)', normalVal: '58.4', donViDo: '%', khoangThamChieu: '45 - 75' },
      { tenChiSo: 'LYM% (BC Lympho)', normalVal: '31.2', donViDo: '%', khoangThamChieu: '20 - 45' },
    ];
  }
  if (n.includes('glucose') || n.includes('duong huyet')) {
    return [
      { tenChiSo: 'Glucose máu đói', normalVal: '5.1', donViDo: 'mmol/L', khoangThamChieu: '3.9 - 6.4' },
    ];
  }
  if (n.includes('hba1c')) {
    return [
      { tenChiSo: 'HbA1c', normalVal: '5.3', donViDo: '%', khoangThamChieu: '4.0 - 6.0' },
    ];
  }
  if (n.includes('ure') && n.includes('creatinin')) {
    return [
      { tenChiSo: 'Ure máu', normalVal: '4.8', donViDo: 'mmol/L', khoangThamChieu: '2.5 - 7.5' },
      { tenChiSo: 'Creatinin máu', normalVal: '76', donViDo: 'µmol/L', khoangThamChieu: '53 - 106' },
    ];
  }
  if (n.includes('ure')) {
    return [{ tenChiSo: 'Ure máu', normalVal: '4.8', donViDo: 'mmol/L', khoangThamChieu: '2.5 - 7.5' }];
  }
  if (n.includes('creatinin')) {
    return [{ tenChiSo: 'Creatinin máu', normalVal: '76', donViDo: 'µmol/L', khoangThamChieu: '53 - 106' }];
  }
  if (n.includes('ast') || n.includes('got') || n.includes('alt') || n.includes('gpt') || n.includes('men gan')) {
    return [
      { tenChiSo: 'AST (GOT)', normalVal: '24', donViDo: 'U/L', khoangThamChieu: '0 - 37' },
      { tenChiSo: 'ALT (GPT)', normalVal: '26', donViDo: 'U/L', khoangThamChieu: '0 - 40' },
    ];
  }
  if (n.includes('cholesterol') || n.includes('triglycerid') || n.includes('mo mau') || n.includes('lipid')) {
    return [
      { tenChiSo: 'Cholesterol toàn phần', normalVal: '4.6', donViDo: 'mmol/L', khoangThamChieu: '3.9 - 5.2' },
      { tenChiSo: 'Triglycerid', normalVal: '1.25', donViDo: 'mmol/L', khoangThamChieu: '0.46 - 1.88' },
      { tenChiSo: 'HDL-Cholesterol', normalVal: '1.35', donViDo: 'mmol/L', khoangThamChieu: '1.0 - 2.0' },
      { tenChiSo: 'LDL-Cholesterol', normalVal: '2.6', donViDo: 'mmol/L', khoangThamChieu: '0 - 3.4' },
    ];
  }
  if (n.includes('nuoc tieu')) {
    return [
      { tenChiSo: 'pH nước tiểu', normalVal: '6.0', donViDo: '', khoangThamChieu: '5.0 - 7.5' },
      { tenChiSo: 'Tỷ trọng (SG)', normalVal: '1.015', donViDo: '', khoangThamChieu: '1.005 - 1.030' },
      { tenChiSo: 'Glucose niệu', normalVal: 'Âm tính', donViDo: '', khoangThamChieu: 'Âm tính' },
      { tenChiSo: 'Protein niệu', normalVal: 'Âm tính', donViDo: '', khoangThamChieu: 'Âm tính' },
      { tenChiSo: 'Bạch cầu (LEU)', normalVal: 'Âm tính', donViDo: '', khoangThamChieu: 'Âm tính' },
      { tenChiSo: 'Hồng cầu (BLD)', normalVal: 'Âm tính', donViDo: '', khoangThamChieu: 'Âm tính' },
    ];
  }
  return null;
}

/** Tự động đánh giá Bình thường / Cao (↑) / Thấp (↓) theo khoảng tham chiếu */
function autoEvaluate(valStr: string, refStr: string): string {
  const v = valStr.trim();
  const r = refStr.trim();
  if (!v) return '';
  if (!r) return 'Bình thường';

  const nv = normalizeVi(v);
  const nr = normalizeVi(r);
  if (nr.includes('am tinh')) {
    return nv.includes('am tinh') || nv === '-' || nv === 'neg' ? 'Bình thường' : 'Bất thường (↑)';
  }

  const num = parseFloat(v.replace(',', '.'));
  if (Number.isNaN(num)) return '';

  const rangeMatch = r.match(/(-?\d+(?:[.,]\d+)?)\s*[-–]\s*(-?\d+(?:[.,]\d+)?)/);
  if (rangeMatch) {
    const min = parseFloat(rangeMatch[1].replace(',', '.'));
    const max = parseFloat(rangeMatch[2].replace(',', '.'));
    if (num < min) return 'Thấp (↓)';
    if (num > max) return 'Cao (↑)';
    return 'Bình thường';
  }
  const ltMatch = r.match(/<\s*=?\s*(-?\d+(?:[.,]\d+)?)/);
  if (ltMatch) {
    const max = parseFloat(ltMatch[1].replace(',', '.'));
    return num <= max ? 'Bình thường' : 'Cao (↑)';
  }
  const gtMatch = r.match(/>\s*=?\s*(-?\d+(?:[.,]\d+)?)/);
  if (gtMatch) {
    const min = parseFloat(gtMatch[1].replace(',', '.'));
    return num >= min ? 'Bình thường' : 'Thấp (↓)';
  }
  return 'Bình thường';
}

const evalColor = (ev: string) => {
  const n = normalizeVi(ev);
  if (n.includes('cao') || n.includes('bat thuong') || n.includes('duong')) return { fg: '#b91c1c', bg: 'transparent' };
  if (n.includes('thap')) return { fg: '#c2410c', bg: 'transparent' };
  return { fg: '#000000', bg: 'transparent' };
};

const today = () => new Date().toISOString().slice(0, 10);
const daysAgo = (n: number) => { const d = new Date(); d.setDate(d.getDate() - n); return d.toISOString().slice(0, 10); };

export const LabScreen: React.FC<{ session: HisSession }> = ({ session }) => {
  const [from, setFrom] = useState(daysAgo(7));
  const [to, setTo] = useState(today());
  const [status, setStatus] = useState('ALL');
  const [kw, setKw] = useState('');
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState(50);
  const [total, setTotal] = useState(0);
  const [items, setItems] = useState<LabSlip[]>([]);
  const [selected, setSelected] = useState<LabSlip | null>(null);
  const [orderId, setOrderId] = useState<number>(0);
  const [svcName, setSvcName] = useState('');
  const [indicators, setIndicators] = useState<Indicator[]>([]);
  const [conclusion, setConclusion] = useState('');
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState<{ type: 'ok' | 'err'; text: string } | null>(null);
  const [showPrint, setShowPrint] = useState(false);

  const load = useCallback(async () => {
    const q = new URLSearchParams({ from, to, status, keyword: kw, page: String(page), pageSize: String(pageSize) });
    const res = await apiRequest<{ items: LabSlip[]; total: number }>(`/api/his/paraclinical/lab/queue?${q.toString()}`);
    const list = res.items || [];
    setItems(list);
    setTotal(res.total || 0);
  }, [from, to, status, kw, page, pageSize]);

  useEffect(() => { load().catch(() => {}); }, [load]);

  const pickSlip = async (s: LabSlip) => {
    setSelected(s);
    setNotice(null);
    const id = s.xetNghiem?.[0]?.idChiDinh || s.idChiDinh;
    setOrderId(id);
    setConclusion(s.ketLuanDangChu || '');
    const res = await apiRequest<{ serviceName: string; indicators: Indicator[] }>(`/api/his/paraclinical/lab/orders/${id}/indicators`);
    const name = res.serviceName || s.tenDichVu || '';
    setSvcName(name);

    const raw = res.indicators || [];
    const hasSavedValues = raw.some((r) => (r.giaTri || '').trim() !== '');
    const tpl = getLabTemplateForService(name);

    // Nếu phiếu chưa có kết quả nhập trước đó & có mẫu chuẩn -> tự nạp sẵn bộ chỉ số chuẩn kèm giá trị bình thường!
    if (!hasSavedValues && tpl && raw.length <= 1) {
      setIndicators(
        tpl.map((t) => ({
          tenChiSo: t.tenChiSo,
          giaTri: t.normalVal,
          donViDo: t.donViDo,
          khoangThamChieu: t.khoangThamChieu,
          danhGia: autoEvaluate(t.normalVal, t.khoangThamChieu),
        }))
      );
      if (!s.ketLuanDangChu) setConclusion('Các chỉ số xét nghiệm trong giới hạn bình thường.');
    } else {
      setIndicators(
        raw.map((r) => ({
          ...r,
          danhGia: r.danhGia || autoEvaluate(r.giaTri, r.khoangThamChieu),
        }))
      );
    }
  };

  const applyNormalTemplate = () => {
    const tpl = getLabTemplateForService(svcName || selected?.tenDichVu || '');
    if (tpl) {
      setIndicators(
        tpl.map((t) => ({
          tenChiSo: t.tenChiSo,
          giaTri: t.normalVal,
          donViDo: t.donViDo,
          khoangThamChieu: t.khoangThamChieu,
          danhGia: autoEvaluate(t.normalVal, t.khoangThamChieu),
        }))
      );
    } else {
      setIndicators((prev) =>
        prev.map((r) => {
          const m = r.khoangThamChieu.match(/(-?\d+(?:[.,]\d+)?)\s*[-–]\s*(-?\d+(?:[.,]\d+)?)/);
          const mid = m ? ((parseFloat(m[1]) + parseFloat(m[2])) / 2).toFixed(1) : (r.giaTri || 'Bình thường');
          return { ...r, giaTri: mid, danhGia: autoEvaluate(mid, r.khoangThamChieu) };
        })
      );
    }
    setConclusion('Các chỉ số xét nghiệm trong giới hạn bình thường.');
    setNotice({ type: 'ok', text: 'Đã nạp bộ chỉ số chuẩn bình thường. Bạn chỉ cần chỉnh lại các chỉ số bất thường (nếu có).' });
  };

  const clearValues = () => {
    setIndicators((prev) => prev.map((r) => ({ ...r, giaTri: '', danhGia: '' })));
    setConclusion('');
  };

  const updateIndicator = (index: number, patch: Partial<Indicator>) => {
    setIndicators((prev) =>
      prev.map((row, idx) => {
        if (idx !== index) return row;
        const next = { ...row, ...patch };
        if (patch.giaTri !== undefined || patch.khoangThamChieu !== undefined) {
          next.danhGia = autoEvaluate(next.giaTri, next.khoangThamChieu);
        }
        return next;
      })
    );
  };

  const transition = async (path: string, msg: string) => {
    if (!selected) return;
    setBusy(true);
    try {
      await apiRequest(`/api/his/paraclinical/lab/${path}`, {
        method: 'POST',
        body: JSON.stringify({ visitId: selected.idLuotKham, barcode: selected.maVach, orderId: selected.idChiDinh }),
      });
      setNotice({ type: 'ok', text: msg });
      load();
    } catch (e) { setNotice({ type: 'err', text: (e as Error).message }); } finally { setBusy(false); }
  };

  const save = async (approveFinal: boolean) => {
    if (!orderId) return;
    setBusy(true);
    try {
      await apiRequest('/api/his/paraclinical/lab/results', {
        method: 'POST',
        body: JSON.stringify({ orderId, conclusion, approveFinal, indicators }),
      });
      setNotice({ type: 'ok', text: approveFinal ? 'Đã duyệt & trả kết quả XN.' : 'Đã lưu nháp kết quả XN.' });
      load();
    } catch (e) { setNotice({ type: 'err', text: (e as Error).message }); } finally { setBusy(false); }
  };

  const abnormalCount = indicators.filter((x) => {
    const n = normalizeVi(x.danhGia);
    return n.includes('cao') || n.includes('thap') || n.includes('bat thuong');
  }).length;

  return (
    <div style={{ display: 'flex', flexDirection: 'column', flex: 1, minHeight: 0, overflow: 'hidden' }}>
      <div className="sw-ribbon">
        <button type="button" className="sw-ribbon-btn" onClick={load}><RefreshCw size={20} color="#0284c7" /><span>Làm Mới</span></button>
        <div className="sw-ribbon-sep" />
        <button type="button" className="sw-ribbon-btn" disabled={!selected || busy} onClick={() => transition('start', 'Đã tiếp nhận chạy XN.')}><Play size={20} color="#2563eb" /><span>Chạy XN</span></button>
        <button type="button" className="sw-ribbon-btn" disabled={!selected || busy} onClick={() => save(false)}><Save size={20} color="#1d4ed8" /><span>Lưu Nháp</span></button>
        <button type="button" className="sw-ribbon-btn" disabled={!selected || busy} onClick={() => save(true)}><CheckCircle2 size={20} color="#15803d" /><span>Duyệt &amp; Trả KQ</span></button>
        <button type="button" className="sw-ribbon-btn" disabled={!selected || busy} onClick={() => transition('reopen', 'Đã mở lại phiếu XN.')}><RotateCcw size={20} color="#d97706" /><span>Mở Lại</span></button>
        <button type="button" className="sw-ribbon-btn" disabled={!selected} onClick={() => setShowPrint(true)}><Printer size={20} color="#4b5563" /><span>In KQXN</span></button>
        {selected && (
          <div className="sw-ribbon-patient">
            <div className="name">{selected.tenBenhNhan} | {selected.maBenhNhan} | {selected.maVach}</div>
            <div className="sub">Mã phiếu: {selected.maChiDinh} | {selected.chanDoan || '—'}</div>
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
            <span>Hàng Đợi XN ({total})</span>
            <select className="sw-select" style={{ height: 22 }} value={status} onChange={(e) => { setStatus(e.target.value); setPage(1); }}>
              <option value="ALL">Tất cả</option><option value="DA_LAY_MAU">Đã lấy mẫu</option><option value="DANG_THUC_HIEN">Đang XN</option><option value="CHO_KET_QUA">Chờ KQ</option><option value="DA_CO_KET_QUA">Đã có KQ</option><option value="DA_DUYET_KET_QUA">Đã duyệt KQ</option>
            </select>
          </div>
          <QueueStatusLegend codes={['DA_LAY_MAU', 'DANG_THUC_HIEN', 'CHO_KET_QUA', 'DA_CO_KET_QUA', 'DA_DUYET_KET_QUA']} />
          <div className="sw-table-wrap">
            <table className="sw-table">
              <thead><tr><th style={{ width: 42, textAlign: 'center' }}>STT</th><th>Bệnh nhân</th><th style={{ width: 96 }}>Trạng thái</th></tr></thead>
              <tbody>
                {items.map((s, idx) => (
                  <tr key={`${s.idLuotKham}-${s.maVach}-${s.idChiDinh}`} className={selected?.idChiDinh === s.idChiDinh ? 'selected' : ''} style={{ cursor: 'pointer' }} onClick={() => pickSlip(s)}>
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

        {/* RIGHT PANE: BALANCED LAB RESULT ENTRY WORKSTATION */}
        <div className="sw-right-pane" style={{ background: '#f5f7fa' }}>
          {!selected ? (
            <div style={{ flex: 1, display: 'flex', alignItems: 'center', justifyContent: 'center', color: '#475569' }}>
              Chọn một phiếu xét nghiệm ở hàng đợi bên trái để nhập hoặc duyệt kết quả.
            </div>
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column', flex: 1, minHeight: 0, padding: 10, gap: 8 }}>
              {/* Patient & Order Summary Card */}
              <div style={{ background: '#fff', border: '1px solid #cbd5e1', borderRadius: 6, padding: '8px 12px', display: 'grid', gridTemplateColumns: '1.3fr 1fr 1fr 0.9fr', gap: '4px 12px', fontSize: 12 }}>
                <div><span style={{ color: '#64748b' }}>Bệnh nhân:</span> <strong style={{ color: '#9b1c1c' }}>{selected.tenBenhNhan}</strong> ({selected.maBenhNhan})</div>
                <div><span style={{ color: '#64748b' }}>Barcode:</span> <strong style={{ color: '#1d4ed8' }}>{selected.maVach}</strong></div>
                <div><span style={{ color: '#64748b' }}>BS chỉ định:</span> <strong>{selected.tenNguoiChiDinh || '—'}</strong></div>
                <div style={{ textAlign: 'right' }}><QueueStatusBadge status={selected.trangThai} /></div>
                <div style={{ gridColumn: '1 / 3' }}><span style={{ color: '#64748b' }}>Xét nghiệm:</span> <strong style={{ color: '#0f172a' }}>{svcName || selected.tenDichVu}</strong></div>
                <div style={{ gridColumn: '3 / 5' }}><span style={{ color: '#64748b' }}>Chẩn đoán:</span> <strong>{selected.chanDoan || '—'}</strong></div>
              </div>

              {/* Action Toolbar for Indicators */}
              <div style={{ background: '#fff', border: '1px solid #cbd5e1', borderRadius: 6, flex: 1, minHeight: 0, display: 'flex', flexDirection: 'column', overflow: 'hidden' }}>
                <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', padding: '6px 10px', background: '#ffffff', borderBottom: '1px solid #000000', gap: 8, flexWrap: 'wrap' }}>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                    <strong style={{ color: '#000000', fontSize: 12.5 }}>Bảng Chỉ Số Kết Quả ({indicators.length})</strong>
                    {abnormalCount > 0 && (
                      <span style={{ fontSize: 11.5, fontWeight: 700, color: '#b91c1c' }}>
                        · {abnormalCount} chỉ số ngoài ngưỡng
                      </span>
                    )}
                  </div>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                    <button type="button" className="sw-btn sw-btn-blue" onClick={applyNormalTemplate}>
                      <Sparkles size={12} /> Điền nhanh mẫu bình thường
                    </button>
                    <button type="button" className="sw-btn" onClick={clearValues}>
                      <Eraser size={12} /> Xóa KQ
                    </button>
                    <button
                      type="button"
                      className="sw-btn"
                      onClick={() => setIndicators((p) => [...p, { tenChiSo: '', giaTri: '', donViDo: '', khoangThamChieu: '', danhGia: '' }])}
                    >
                      <Plus size={12} /> Thêm chỉ số
                    </button>
                  </div>
                </div>

                {/* Balanced Indicator Table */}
                <div className="sw-table-wrap" style={{ flex: 1 }}>
                  <table className="sw-table">
                    <thead>
                      <tr>
                        <th style={{ width: 38, textAlign: 'center' }}>#</th>
                        <th style={{ width: '30%' }}>Tên chỉ số</th>
                        <th style={{ width: 130, textAlign: 'center' }}>Kết quả</th>
                        <th style={{ width: 95, textAlign: 'center' }}>Đơn vị</th>
                        <th style={{ width: 155, textAlign: 'center' }}>Khoảng tham chiếu</th>
                        <th style={{ width: 145 }}>Đánh giá (tự động)</th>
                        <th style={{ width: 38 }}></th>
                      </tr>
                    </thead>
                    <tbody>
                      {indicators.map((ind, i) => {
                        const ec = evalColor(ind.danhGia);
                        return (
                          <tr key={i}>
                            <td style={{ textAlign: 'center', color: '#64748b', fontWeight: 600 }}>{i + 1}</td>
                            <td>
                              <input
                                className="sw-input"
                                style={{ width: '100%', fontWeight: 600 }}
                                value={ind.tenChiSo}
                                onChange={(e) => updateIndicator(i, { tenChiSo: e.target.value })}
                              />
                            </td>
                            <td>
                              <input
                                className="sw-input"
                                style={{
                                  width: '100%',
                                  fontWeight: 700,
                                  textAlign: 'center',
                                  color: ec.fg,
                                  background: ec.bg,
                                }}
                                value={ind.giaTri}
                                onChange={(e) => updateIndicator(i, { giaTri: e.target.value })}
                              />
                            </td>
                            <td>
                              <input
                                className="sw-input"
                                style={{ width: '100%', textAlign: 'center' }}
                                value={ind.donViDo}
                                onChange={(e) => updateIndicator(i, { donViDo: e.target.value })}
                              />
                            </td>
                            <td>
                              <input
                                className="sw-input"
                                style={{ width: '100%', textAlign: 'center', color: '#334155' }}
                                value={ind.khoangThamChieu}
                                onChange={(e) => updateIndicator(i, { khoangThamChieu: e.target.value })}
                              />
                            </td>
                            <td>
                              <input
                                className="sw-input"
                                style={{ width: '100%', fontWeight: 700, color: ec.fg, background: ec.bg }}
                                value={ind.danhGia}
                                onChange={(e) => updateIndicator(i, { danhGia: e.target.value })}
                              />
                            </td>
                            <td style={{ textAlign: 'center' }}>
                              <button
                                type="button"
                                className="sw-btn"
                                style={{ height: 24, padding: '0 5px' }}
                                title="Xóa chỉ số"
                                onClick={() => setIndicators((p) => p.filter((_, idx) => idx !== i))}
                              >
                                <Trash2 size={12} color="#b91c1c" />
                              </button>
                            </td>
                          </tr>
                        );
                      })}
                    </tbody>
                  </table>
                </div>

                {/* Conclusion & Quick Phrases Footer */}
                <div style={{ padding: '8px 10px', borderTop: '1px solid #cbd5e1', background: '#f8fafc', display: 'flex', flexDirection: 'column', gap: 6 }}>
                  <div style={{ display: 'flex', gap: 6, alignItems: 'center', flexWrap: 'wrap' }}>
                    <span style={{ fontSize: 11.5, color: '#64748b', fontWeight: 600 }}>Kết luận nhanh:</span>
                    {[
                      'Các chỉ số xét nghiệm trong giới hạn bình thường.',
                      'Có chỉ số bất thường nhẹ, đề nghị theo dõi thêm.',
                      'Có chỉ số ngoài ngưỡng tham chiếu, đề nghị bác sĩ đánh giá lâm sàng.',
                    ].map((phrase) => (
                      <button
                        key={phrase}
                        type="button"
                        className="sw-btn"
                        style={{ height: 22, fontSize: 11, padding: '0 8px' }}
                        onClick={() => setConclusion(phrase)}
                      >
                        {phrase}
                      </button>
                    ))}
                  </div>
                  <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
                    <span className="sw-form-label" style={{ marginBottom: 0, whiteSpace: 'nowrap' }}>Kết luận:</span>
                    <input
                      className="sw-input"
                      style={{ flex: 1, fontWeight: 600 }}
                      placeholder="Nhập kết luận xét nghiệm..."
                      value={conclusion}
                      onChange={(e) => setConclusion(e.target.value)}
                    />
                    <button type="button" className="sw-btn" disabled={busy} onClick={() => save(false)}>
                      <Save size={12} /> Lưu Nháp
                    </button>
                    <button type="button" className="sw-btn sw-btn-primary" disabled={busy} onClick={() => save(true)}>
                      <CheckCircle2 size={12} /> Duyệt &amp; Trả KQ
                    </button>
                  </div>
                </div>
              </div>
            </div>
          )}
        </div>
      </div>

      {showPrint && selected && (
        <SwingPrintDialog title={`Phiếu Kết Quả Xét Nghiệm — ${selected.tenBenhNhan}`} onClose={() => setShowPrint(false)}>
          <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 8 }}>
            <div><strong>{session.facilityName}</strong><div>{selected.tenPhong || 'Phòng Xét Nghiệm'}</div></div>
            <div style={{ textAlign: 'right' }}>PID: <strong>{selected.maBenhNhan}</strong><div>Mã phiếu: <strong>{selected.maChiDinh}</strong></div></div>
          </div>
          <h2 style={{ textAlign: 'center', fontSize: 17 }}>PHIẾU KẾT QUẢ XÉT NGHIỆM</h2>
          <div style={{ marginBottom: 8 }}>
            <div>- Họ tên người bệnh: <strong>{selected.tenBenhNhan}</strong> · NS: {selected.ngaySinh} · Giới tính: {selected.gioiTinh}</div>
            <div>- Địa chỉ: {selected.diaChi}</div>
            <div>- Chẩn đoán: {selected.chanDoan}</div>
          </div>
          <table className="sw-slip-table">
            <thead><tr><th>Tên xét nghiệm / Chỉ số</th><th>Kết quả</th><th>Đơn vị</th><th>Khoảng tham chiếu</th><th>Đánh giá</th></tr></thead>
            <tbody>
              <tr><td colSpan={5} style={{ fontWeight: 700 }}>I. {svcName || selected.tenDichVu}</td></tr>
              {indicators.map((ind, i) => (
                <tr key={i}>
                  <td>{i + 1}. {ind.tenChiSo}</td>
                  <td style={{ textAlign: 'center', fontWeight: 700 }}>{ind.giaTri || '(Chưa có kết quả)'}</td>
                  <td style={{ textAlign: 'center' }}>{ind.donViDo}</td>
                  <td style={{ textAlign: 'center' }}>{ind.khoangThamChieu}</td>
                  <td>{ind.danhGia}</td>
                </tr>
              ))}
            </tbody>
          </table>
          <div style={{ display: 'flex', justifyContent: 'space-between', marginTop: 28, textAlign: 'center' }}>
            <div><strong>NGƯỜI THỰC HIỆN</strong><div style={{ marginTop: 42 }}>{selected.tenNguoiThucHien || session.fullName}</div></div>
            <div><strong>TRƯỞNG KHOA XÉT NGHIỆM</strong><div style={{ marginTop: 42 }}>&nbsp;</div></div>
          </div>
        </SwingPrintDialog>
      )}
    </div>
  );
};
