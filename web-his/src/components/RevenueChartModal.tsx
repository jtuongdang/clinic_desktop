import React, { useEffect, useState } from 'react';
import { BarChart3, FileSpreadsheet, Printer, Table2 } from 'lucide-react';
import { apiRequest } from '../lib/api';
import { REVENUE_REPORT_META, type RevenueReportType } from './ReportPrintModal';
import { SwingPrintDialog } from './SwingPrintDialog';
import { SwingPager } from './SwingPager';
import { buildReportPages, buildReportTable } from './reportPrintPages';

const CHART_COLORS = [
  '#1d4ed8', '#0284c7', '#059669', '#d97706', '#7c3aed',
  '#dc2626', '#0d9488', '#4f46e5', '#ea580c', '#65a30d',
];

const fmtNum = (n?: number) => Math.round(n || 0).toLocaleString('vi-VN');
const fmtShort = (n: number) => {
  if (n >= 1_000_000_000) return `${(n / 1_000_000_000).toFixed(1)}B`;
  if (n >= 1_000_000) return `${(n / 1_000_000).toFixed(1)}M`;
  if (n >= 1_000) return `${Math.round(n / 1_000)}k`;
  return String(Math.round(n));
};
const fmtMethod = (m?: string) => (m === 'CHUYEN_KHOAN' ? 'VNPay-QR' : m === 'THE' ? 'Thẻ' : 'Tiền mặt');

interface ChartEntry {
  label: string;
  value: number;
  count?: number;
}

export const RevenueChartModal: React.FC<{
  reportType: RevenueReportType | null;
  defaultFrom: string;
  defaultTo: string;
  onClose: () => void;
}> = ({ reportType, defaultFrom, defaultTo, onClose }) => {
  const [rangeMode, setRangeMode] = useState<'CUSTOM' | 'MONTH' | 'QUARTER'>('CUSTOM');
  const [from, setFrom] = useState(defaultFrom);
  const [to, setTo] = useState(defaultTo);
  const [month, setMonth] = useState(new Date().getMonth() + 1);
  const [quarter, setQuarter] = useState(Math.floor(new Date().getMonth() / 3) + 1);
  const [year, setYear] = useState(new Date().getFullYear());
  const [paymentMethod, setPaymentMethod] = useState('ALL');
  const [subjectType, setSubjectType] = useState('ALL');
  const [serviceGroup, setServiceGroup] = useState('ALL');
  const [paidOnly, setPaidOnly] = useState(false);

  const [busy, setBusy] = useState(false);
  const [err, setErr] = useState('');
  const [viewTab, setViewTab] = useState<'CHART' | 'DATA'>('CHART');
  const [showPrint, setShowPrint] = useState(false);
  const [dataPage, setDataPage] = useState(1);
  const [dataPageSize, setDataPageSize] = useState(50);
  const [data, setData] = useState<{
    type: RevenueReportType;
    from: string;
    to: string;
    rows: Record<string, any>[];
  } | null>(null);

  useEffect(() => {
    setFrom(defaultFrom);
    setTo(defaultTo);
    setRangeMode('CUSTOM');
    setPaymentMethod('ALL');
    setSubjectType('ALL');
    setServiceGroup('ALL');
    setPaidOnly(false);
    setErr('');
    setData(null);
    setViewTab('CHART');
    setShowPrint(false);
  }, [reportType, defaultFrom, defaultTo]);

  if (!reportType) return null;
  const meta = REVENUE_REPORT_META.find((m) => m.type === reportType)!;

  const computeRange = () => {
    if (rangeMode === 'MONTH') {
      const mStr = String(month).padStart(2, '0');
      const lastDay = new Date(year, month, 0).getDate();
      return { f: `${year}-${mStr}-01`, t: `${year}-${mStr}-${String(lastDay).padStart(2, '0')}` };
    }
    if (rangeMode === 'QUARTER') {
      const startM = (quarter - 1) * 3 + 1;
      const endM = startM + 2;
      const lastDay = new Date(year, endM, 0).getDate();
      return {
        f: `${year}-${String(startM).padStart(2, '0')}-01`,
        t: `${year}-${String(endM).padStart(2, '0')}-${String(lastDay).padStart(2, '0')}`,
      };
    }
    return { f: from, t: to };
  };

  const loadData = async () => {
    setBusy(true);
    setErr('');
    try {
      const { f, t } = computeRange();
      const q = new URLSearchParams({
        type: reportType,
        from: f,
        to: t,
        paymentMethod,
        subjectType,
        serviceGroup,
        paidOnly: String(paidOnly),
        withPatient: 'true',
      });
      const res = await apiRequest<typeof data>(`/api/his/reports/print-data?${q.toString()}`);
      setData(res);
      setDataPage(1);
      setViewTab('CHART');
    } catch (e) {
      setErr((e as Error).message);
    } finally {
      setBusy(false);
    }
  };

  // Build chart aggregation entries from rows
  const buildChartEntries = (rows: Record<string, any>[]): ChartEntry[] => {
    const map = new Map<string, { value: number; count: number }>();
    const add = (k: string, v: number, c = 1) => {
      const key = k || 'Khác';
      const cur = map.get(key) || { value: 0, count: 0 };
      cur.value += v;
      cur.count += c;
      map.set(key, cur);
    };

    if (reportType === 'PHIEU_THU') {
      rows.forEach((r) => {
        const day = String(r.ngayThu || '').slice(0, 10) || 'Khác';
        add(day, Number(r.soTienThu || 0) - Number(r.soTienHoan || 0), 1);
      });
      return Array.from(map.entries())
        .sort((a, b) => a[0].localeCompare(b[0]))
        .slice(-15)
        .map(([label, v]) => ({ label, value: v.value, count: v.count }));
    }

    if (reportType === 'PHONG_KHAM') {
      return rows.map((r) => ({
        label: `${r.tenPhong} (${r.tenKhoa})`,
        value: Number(r.daThu || r.tongChiPhi || 0),
        count: Number(r.soLuotKham || 0),
      }));
    }

    if (reportType === 'LOAI_HINH_DV' || reportType === 'DICH_VU_019') {
      return rows
        .slice()
        .sort((a, b) => Number(b.daThu || b.thanhTien || 0) - Number(a.daThu || a.thanhTien || 0))
        .slice(0, 12)
        .map((r) => ({
          label: String(r.noiDung || r.nhom || 'Dịch vụ'),
          value: Number(r.daThu || r.thanhTien || 0),
          count: Number(r.soLuong || 1),
        }));
    }

    // DICH_VU_CHI_TIET_019: group by noiDung
    rows.forEach((r) => add(String(r.noiDung || 'Dịch vụ'), Number(r.daThu || r.thanhTien || 0), Number(r.soLuong || 1)));
    return Array.from(map.entries())
      .sort((a, b) => b[1].value - a[1].value)
      .slice(0, 12)
      .map(([label, v]) => ({ label, value: v.value, count: v.count }));
  };

  // Build tabular columns + rows for Tab 2 & Excel export
  const buildTableModel = (rows: Record<string, any>[]) => {
    if (reportType === 'PHIEU_THU') {
      return {
        headers: ['STT', 'Số phiếu thu', 'Ngày thu', 'Tên bệnh nhân', 'Loại phiếu', 'Mã VP', 'Hình thức', 'Tiền thu', 'Hoàn trả', 'Ghi chú'],
        body: rows.map((r, i) => [
          i + 1, r.soThu, r.ngayThu, r.tenBenhNhan, r.loaiPhieu, r.maVienPhi,
          fmtMethod(r.phuongThuc), Number(r.soTienThu || 0), Number(r.soTienHoan || 0), r.ghiChu || '',
        ]),
        moneyCols: [7, 8],
      };
    }
    if (reportType === 'PHONG_KHAM') {
      return {
        headers: ['STT', 'Khoa', 'Phòng khám', 'Lượt khám', 'Tổng chi phí', 'BHYT chi trả', 'Miễn giảm', 'BN cần thu', 'Đã thu'],
        body: rows.map((r, i) => [
          i + 1, r.tenKhoa, r.tenPhong, Number(r.soLuotKham || 0),
          Number(r.tongChiPhi || 0), Number(r.bhytChiTra || 0), Number(r.mienGiam || 0),
          Number(r.bnCanThu || 0), Number(r.daThu || 0),
        ]),
        moneyCols: [4, 5, 6, 7, 8],
      };
    }
    if (reportType === 'LOAI_HINH_DV' || reportType === 'DICH_VU_019') {
      return {
        headers: ['STT', 'Nhóm', 'Nội dung dịch vụ', 'SL', 'Đơn giá', 'Thành tiền', 'Miễn giảm', 'Cần thu', 'Đã thu'],
        body: rows.map((r, i) => [
          i + 1, r.nhom, r.noiDung, Number(r.soLuong || 0), Number(r.donGia || 0),
          Number(r.thanhTien || 0), Number(r.mienGiam || 0), Number(r.canThu || 0), Number(r.daThu || 0),
        ]),
        moneyCols: [4, 5, 6, 7, 8],
      };
    }
    return {
      headers: ['STT', 'Nội dung dịch vụ', 'Bệnh nhân', 'SL', 'Đơn giá', 'Thành tiền', 'Miễn giảm', 'BN phải trả', 'Đã thu', 'Người thực hiện'],
      body: rows.map((r, i) => [
        i + 1, r.noiDung, `${r.tenBN || ''} (${r.maBN || ''})`, Number(r.soLuong || 0),
        Number(r.donGia || 0), Number(r.thanhTien || 0), Number(r.mienGiam || 0),
        Number(r.bnPhaiTra || 0), Number(r.daThu || 0), r.nguoiThucHien || r.tenPhong || '',
      ]),
      moneyCols: [4, 5, 6, 7, 8],
    };
  };

  const exportExcel = () => {
    if (!data) return;
    const { headers, body, moneyCols } = buildTableModel(data.rows);
    const esc = (v: any) => String(v ?? '').replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
    const html = `
      <html xmlns:o="urn:schemas-microsoft-com:office:office" xmlns:x="urn:schemas-microsoft-com:office:excel">
      <head><meta charset="utf-8" /></head>
      <body>
        <h3>PHÒNG KHÁM CẦN THƠ — JTUONGTECH</h3>
        <h2>${esc(meta.title)}</h2>
        <p>Từ ngày ${esc(data.from)} đến ngày ${esc(data.to)} (Tổng số dòng: ${body.length})</p>
        <table border="1" cellspacing="0" cellpadding="4">
          <thead>
            <tr style="background:#e5e7eb;font-weight:bold;">
              ${headers.map((h) => `<th>${esc(h)}</th>`).join('')}
            </tr>
          </thead>
          <tbody>
            ${body.map((row) => `<tr>${row.map((cell, ci) => `<td style="${moneyCols.includes(ci) ? 'text-align:right;' : ''}">${moneyCols.includes(ci) ? fmtNum(Number(cell)) : esc(cell)}</td>`).join('')}</tr>`).join('')}
          </tbody>
        </table>
      </body></html>`;
    const blob = new Blob(['\uFEFF' + html], { type: 'application/vnd.ms-excel;charset=utf-8;' });
    const a = document.createElement('a');
    a.href = URL.createObjectURL(blob);
    a.download = `${reportType.toLowerCase()}_${data.from}_${data.to}.xls`;
    a.click();
  };

  // Step 3: Multi-page Print view if requested from Tab 2
  if (data && showPrint) {
    const table = buildReportTable(data.type, data.rows || [], true);
    const wide = data.type === 'PHIEU_THU' || data.type === 'DICH_VU_CHI_TIET_019';
    return (
      <SwingPrintDialog
        title={meta.label}
        defaultOrientation={wide ? 'landscape' : 'portrait'}
        onClose={() => setShowPrint(false)}
        excelTable={{
          heading: meta.title,
          subtitle: `Từ ngày ${data.from} đến ngày ${data.to} (Tổng số dòng: ${table.body.length})`,
          headers: table.headers,
          rows: table.body,
          moneyCols: table.moneyCols,
          sumCols: table.sumCols,
        }}
        renderPages={(layout) =>
          buildReportPages({
            title: meta.title,
            from: data.from,
            to: data.to,
            note: paidOnly ? 'Chỉ tính dịch vụ đã thu tiền' : undefined,
            table,
            layout,
          })
        }
      />
    );
  }

  // Step 2: 2-Tab Chart & Excel Data Viewer Modal
  if (data) {
    const entries = buildChartEntries(data.rows);
    const totalVal = entries.reduce((s, e) => s + Math.max(0, e.value), 0);
    const maxVal = Math.max(1, ...entries.map((e) => Math.max(0, e.value)));
    const { headers, body, moneyCols } = buildTableModel(data.rows);

    // Pie/Donut segments
    const pieEntries = entries.slice(0, 8);
    const pieTotal = Math.max(1, pieEntries.reduce((s, e) => s + Math.max(0, e.value), 0));
    let accAngle = -Math.PI / 2;
    const pieSlices = pieEntries.map((e, idx) => {
      const ratio = Math.max(0, e.value) / pieTotal;
      const angle = ratio * Math.PI * 2;
      const start = accAngle;
      const end = accAngle + angle;
      accAngle = end;
      const r = 82;
      const cx = 100;
      const cy = 100;
      const x1 = cx + r * Math.cos(start);
      const y1 = cy + r * Math.sin(start);
      const x2 = cx + r * Math.cos(end);
      const y2 = cy + r * Math.sin(end);
      const largeArc = angle > Math.PI ? 1 : 0;
      const d = ratio >= 0.999
        ? `M ${cx} ${cy - r} A ${r} ${r} 0 1 1 ${cx - 0.01} ${cy - r} Z`
        : `M ${cx} ${cy} L ${x1} ${y1} A ${r} ${r} 0 ${largeArc} 1 ${x2} ${y2} Z`;
      return { ...e, d, pct: (ratio * 100).toFixed(1), color: CHART_COLORS[idx % CHART_COLORS.length] };
    });

    return (
      <div className="sw-print-backdrop" onClick={onClose}>
        <div
          style={{
            background: '#fff',
            border: '1px solid #000',
            width: '92vw',
            maxWidth: 1180,
            height: '88vh',
            display: 'flex',
            flexDirection: 'column',
          }}
          onClick={(e) => e.stopPropagation()}
        >
          <div className="sw-print-titlebar">
            <span>{meta.title} ({data.from} → {data.to})</span>
            <div style={{ display: 'flex', gap: 6 }}>
              <button type="button" className="sw-btn" style={{ height: 24 }} onClick={() => setData(null)}>Đổi bộ lọc</button>
              <button type="button" className="sw-btn" style={{ height: 24 }} onClick={onClose}>×</button>
            </div>
          </div>

          {/* 2 Tabs: Biểu Đồ | Dữ Liệu & Xuất Excel */}
          <div className="sw-subtabs" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', paddingRight: 10 }}>
            <div style={{ display: 'flex' }}>
              <button type="button" className={`sw-subtab ${viewTab === 'CHART' ? 'active' : ''}`} onClick={() => setViewTab('CHART')}>
                <BarChart3 size={13} style={{ marginRight: 5, verticalAlign: -2 }} />
                Biểu Đồ Trực Quan
              </button>
              <button type="button" className={`sw-subtab ${viewTab === 'DATA' ? 'active' : ''}`} onClick={() => setViewTab('DATA')}>
                <Table2 size={13} style={{ marginRight: 5, verticalAlign: -2 }} />
                Dữ Liệu Chi Tiết ({data.rows.length})
              </button>
            </div>
            <div style={{ display: 'flex', gap: 6 }}>
              <button type="button" className="sw-btn" onClick={exportExcel}>
                <FileSpreadsheet size={13} /> Xuất Excel (.xls)
              </button>
              <button type="button" className="sw-btn sw-btn-primary" onClick={() => setShowPrint(true)}>
                <Printer size={13} /> In Phiếu
              </button>
            </div>
          </div>

          <div style={{ flex: 1, overflow: 'auto', padding: 12, background: '#fff' }}>
            {viewTab === 'CHART' ? (
              <div style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
                {/* KPI Strip */}
                <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 10 }}>
                  <div style={{ border: '1px solid #000', padding: '10px 12px' }}>
                    <div style={{ fontSize: 11.5 }}>Tổng giá trị biểu diễn</div>
                    <div style={{ fontSize: 18, fontWeight: 700 }}>{fmtNum(totalVal)} đ</div>
                  </div>
                  <div style={{ border: '1px solid #000', padding: '10px 12px' }}>
                    <div style={{ fontSize: 11.5 }}>Số bản ghi dữ liệu</div>
                    <div style={{ fontSize: 18, fontWeight: 700 }}>{data.rows.length} dòng</div>
                  </div>
                  <div style={{ border: '1px solid #000', padding: '10px 12px' }}>
                    <div style={{ fontSize: 11.5 }}>Nhóm dẫn đầu</div>
                    <div style={{ fontSize: 14, fontWeight: 700, overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                      {entries[0] ? `${entries[0].label} (${fmtNum(entries[0].value)} đ)` : '—'}
                    </div>
                  </div>
                </div>

                {entries.length === 0 ? (
                  <div style={{ border: '1px solid #000', padding: 32, textAlign: 'center' }}>
                    Không có dữ liệu doanh thu để vẽ biểu đồ trong khoảng thời gian đã chọn.
                  </div>
                ) : (
                  <div style={{ display: 'grid', gridTemplateColumns: '1.45fr 1fr', gap: 14 }}>
                    {/* Bar Chart */}
                    <div style={{ border: '1px solid #000', padding: 12 }}>
                      <div style={{ fontWeight: 700, marginBottom: 10, borderBottom: '1px solid #000', paddingBottom: 4 }}>
                        Biểu Đồ Cột — {meta.label}
                      </div>
                      <svg viewBox="0 0 620 310" style={{ width: '100%', height: 300 }}>
                        {/* Grid lines */}
                        {[0, 0.25, 0.5, 0.75, 1].map((g, i) => {
                          const y = 250 - g * 210;
                          return (
                            <g key={i}>
                              <line x1={55} y1={y} x2={605} y2={y} stroke="#d4d4d8" strokeDasharray="3,3" />
                              <text x={50} y={y + 4} textAnchor="end" fontSize="10" fill="#000">{fmtShort(maxVal * g)}</text>
                            </g>
                          );
                        })}
                        <line x1={55} y1={250} x2={605} y2={250} stroke="#000" strokeWidth="1.2" />
                        <line x1={55} y1={35} x2={55} y2={250} stroke="#000" strokeWidth="1.2" />

                        {entries.map((e, idx) => {
                          const slotW = 540 / Math.max(1, entries.length);
                          const barW = Math.min(44, Math.max(14, slotW * 0.65));
                          const h = Math.max(2, (Math.max(0, e.value) / maxVal) * 210);
                          const x = 60 + idx * slotW + (slotW - barW) / 2;
                          const y = 250 - h;
                          const shortLbl = e.label.length > 12 ? `${e.label.slice(0, 11)}…` : e.label;
                          return (
                            <g key={idx}>
                              <title>{`${e.label}: ${fmtNum(e.value)} đ`}</title>
                              <rect x={x} y={y} width={barW} height={h} fill={CHART_COLORS[idx % CHART_COLORS.length]} />
                              <text x={x + barW / 2} y={y - 4} textAnchor="middle" fontSize="9.5" fontWeight="700" fill="#000">
                                {fmtShort(e.value)}
                              </text>
                              <text x={x + barW / 2} y={266} textAnchor="middle" fontSize="9.5" fill="#000">
                                {shortLbl}
                              </text>
                            </g>
                          );
                        })}
                      </svg>
                    </div>

                    {/* Donut Chart + Legend */}
                    <div style={{ border: '1px solid #000', padding: 12, display: 'flex', flexDirection: 'column' }}>
                      <div style={{ fontWeight: 700, marginBottom: 10, borderBottom: '1px solid #000', paddingBottom: 4 }}>
                        Cơ Cấu Tỷ Trọng (%)
                      </div>
                      <div style={{ display: 'flex', alignItems: 'center', gap: 12, flex: 1 }}>
                        <svg viewBox="0 0 200 200" style={{ width: 190, height: 190, flexShrink: 0 }}>
                          {pieSlices.map((s, idx) => (
                            <path key={idx} d={s.d} fill={s.color} stroke="#ffffff" strokeWidth="1.5">
                              <title>{`${s.label}: ${fmtNum(s.value)} đ (${s.pct}%)`}</title>
                            </path>
                          ))}
                          <circle cx={100} cy={100} r={42} fill="#ffffff" />
                          <text x={100} y={96} textAnchor="middle" fontSize="10" fill="#000">Tổng</text>
                          <text x={100} y={112} textAnchor="middle" fontSize="11.5" fontWeight="700" fill="#000">{fmtShort(pieTotal)}</text>
                        </svg>
                        <div style={{ flex: 1, display: 'grid', gap: 6, fontSize: 12 }}>
                          {pieSlices.map((s, idx) => (
                            <div key={idx} style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 6 }}>
                              <div style={{ display: 'flex', alignItems: 'center', gap: 6, minWidth: 0 }}>
                                <span style={{ width: 10, height: 10, background: s.color, display: 'inline-block', flexShrink: 0 }} />
                                <span style={{ overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>{s.label}</span>
                              </div>
                              <strong style={{ whiteSpace: 'nowrap' }}>{s.pct}%</strong>
                            </div>
                          ))}
                        </div>
                      </div>
                    </div>
                  </div>
                )}
              </div>
            ) : (
              <div style={{ display: 'flex', flexDirection: 'column', height: '100%' }}>
                <div style={{ flex: 1, overflow: 'auto', border: '1px solid #000' }}>
                  <table className="sw-table">
                    <thead>
                      <tr>
                        {headers.map((h, i) => (
                          <th key={i} style={{ textAlign: moneyCols.includes(i) ? 'right' : 'left' }}>{h}</th>
                        ))}
                      </tr>
                    </thead>
                    <tbody>
                      {body.length === 0 ? (
                        <tr><td colSpan={headers.length} style={{ textAlign: 'center', padding: 18 }}>Không có dữ liệu.</td></tr>
                      ) : body.slice((dataPage - 1) * dataPageSize, dataPage * dataPageSize).map((row, ri) => (
                        <tr key={ri}>
                          {row.map((cell, ci) => (
                            <td key={ci} style={{ textAlign: moneyCols.includes(ci) ? 'right' : ci === 0 ? 'center' : 'left', fontWeight: ci === headers.length - 1 && moneyCols.includes(ci) ? 700 : 400 }}>
                              {moneyCols.includes(ci) ? fmtNum(Number(cell)) : String(cell)}
                            </td>
                          ))}
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
                <SwingPager
                  page={dataPage}
                  pageSize={dataPageSize}
                  total={body.length}
                  onChange={(p, sz) => { setDataPage(p); setDataPageSize(sz); }}
                />
              </div>
            )}
          </div>
        </div>
      </div>
    );
  }

  // Step 1: Option Confirmation Dialog
  return (
    <div className="sw-print-backdrop" onClick={onClose}>
      <div style={{ background: '#fff', border: '1px solid #000', width: 540, maxWidth: '95vw' }} onClick={(e) => e.stopPropagation()}>
        <div className="sw-print-titlebar">
          <span>Tùy Chọn Biểu Đồ &amp; Dữ Liệu Doanh Thu</span>
          <button type="button" className="sw-btn" style={{ height: 22 }} onClick={onClose}>×</button>
        </div>

        <div style={{ padding: 14, display: 'grid', gap: 12 }}>
          <div style={{ fontWeight: 700, fontSize: 13.5, borderBottom: '1px solid #000', paddingBottom: 6 }}>
            {meta.title}
          </div>
          {err && <div className="sw-notice err">{err}</div>}

          <div style={{ display: 'grid', gap: 8, border: '1px solid #000', padding: 10 }}>
            <div style={{ fontWeight: 700, fontSize: 12 }}>1. Khoảng thời gian thống kê</div>
            <div style={{ display: 'flex', gap: 16 }}>
              <label style={{ display: 'flex', alignItems: 'center', gap: 5, cursor: 'pointer' }}>
                <input type="radio" checked={rangeMode === 'CUSTOM'} onChange={() => setRangeMode('CUSTOM')} />
                Từ ngày – Đến ngày
              </label>
              <label style={{ display: 'flex', alignItems: 'center', gap: 5, cursor: 'pointer' }}>
                <input type="radio" checked={rangeMode === 'MONTH'} onChange={() => setRangeMode('MONTH')} />
                Theo tháng
              </label>
              <label style={{ display: 'flex', alignItems: 'center', gap: 5, cursor: 'pointer' }}>
                <input type="radio" checked={rangeMode === 'QUARTER'} onChange={() => setRangeMode('QUARTER')} />
                Theo quý
              </label>
            </div>

            {rangeMode === 'CUSTOM' && (
              <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 10 }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                  <span style={{ fontWeight: 600 }}>Từ ngày:</span>
                  <input type="date" className="sw-input" style={{ flex: 1 }} value={from} onChange={(e) => setFrom(e.target.value)} />
                </div>
                <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                  <span style={{ fontWeight: 600 }}>Đến ngày:</span>
                  <input type="date" className="sw-input" style={{ flex: 1 }} value={to} onChange={(e) => setTo(e.target.value)} />
                </div>
              </div>
            )}

            {rangeMode === 'MONTH' && (
              <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 10 }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                  <span style={{ fontWeight: 600 }}>Tháng:</span>
                  <select className="sw-select" style={{ flex: 1 }} value={month} onChange={(e) => setMonth(Number(e.target.value))}>
                    {Array.from({ length: 12 }, (_, i) => i + 1).map((m) => <option key={m} value={m}>Tháng {m}</option>)}
                  </select>
                </div>
                <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                  <span style={{ fontWeight: 600 }}>Năm:</span>
                  <input type="number" className="sw-input" style={{ flex: 1 }} value={year} onChange={(e) => setYear(Number(e.target.value))} />
                </div>
              </div>
            )}

            {rangeMode === 'QUARTER' && (
              <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 10 }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                  <span style={{ fontWeight: 600 }}>Quý:</span>
                  <select className="sw-select" style={{ flex: 1 }} value={quarter} onChange={(e) => setQuarter(Number(e.target.value))}>
                    <option value={1}>Quý I</option>
                    <option value={2}>Quý II</option>
                    <option value={3}>Quý III</option>
                    <option value={4}>Quý IV</option>
                  </select>
                </div>
                <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                  <span style={{ fontWeight: 600 }}>Năm:</span>
                  <input type="number" className="sw-input" style={{ flex: 1 }} value={year} onChange={(e) => setYear(Number(e.target.value))} />
                </div>
              </div>
            )}
          </div>

          <div style={{ display: 'grid', gap: 8, border: '1px solid #000', padding: 10 }}>
            <div style={{ fontWeight: 700, fontSize: 12 }}>2. Bộ lọc dữ liệu</div>
            <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
              <label style={{ width: 145, fontWeight: 600 }}>Đối tượng khám:</label>
              <select className="sw-select" style={{ flex: 1 }} value={subjectType} onChange={(e) => setSubjectType(e.target.value)}>
                <option value="ALL">(Tất cả đối tượng)</option>
                <option value="BHYT">Bảo hiểm y tế (BHYT)</option>
                <option value="THU_PHI">Thu phí / Viện phí</option>
              </select>
            </div>
            {reportType === 'PHIEU_THU' && (
              <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                <label style={{ width: 145, fontWeight: 600 }}>Hình thức thanh toán:</label>
                <select className="sw-select" style={{ flex: 1 }} value={paymentMethod} onChange={(e) => setPaymentMethod(e.target.value)}>
                  <option value="ALL">(Tất cả hình thức)</option>
                  <option value="TIEN_MAT">Tiền mặt</option>
                  <option value="CHUYEN_KHOAN">VNPay-QR / Chuyển khoản</option>
                  <option value="THE">Thẻ ngân hàng</option>
                </select>
              </div>
            )}
            {reportType !== 'PHIEU_THU' && reportType !== 'PHONG_KHAM' && (
              <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                <label style={{ width: 145, fontWeight: 600 }}>Nhóm dịch vụ:</label>
                <select className="sw-select" style={{ flex: 1 }} value={serviceGroup} onChange={(e) => setServiceGroup(e.target.value)}>
                  <option value="ALL">(Tất cả loại hình / dịch vụ)</option>
                  <option value="KHAM">Khám bệnh</option>
                  <option value="DICH_VU">Dịch vụ CLS / Thủ thuật</option>
                  <option value="THUOC">Thuốc kê đơn</option>
                  <option value="VAT_TU">Vật tư y tế</option>
                </select>
              </div>
            )}
            {reportType !== 'PHIEU_THU' && (
              <label style={{ display: 'flex', alignItems: 'center', gap: 6, cursor: 'pointer' }}>
                <input type="checkbox" checked={paidOnly} onChange={(e) => setPaidOnly(e.target.checked)} />
                Chỉ tính dịch vụ đã thu tiền
              </label>
            )}
          </div>
        </div>

        <div style={{ padding: '8px 14px', borderTop: '1px solid #000', display: 'flex', justifyContent: 'flex-end', gap: 8 }}>
          <button type="button" className="sw-btn" onClick={onClose}>Đóng</button>
          <button type="button" className="sw-btn sw-btn-primary" disabled={busy} onClick={loadData}>
            {busy ? 'Đang tải dữ liệu...' : 'Xác nhận & Mở Biểu Đồ'}
          </button>
        </div>
      </div>
    </div>
  );
};
