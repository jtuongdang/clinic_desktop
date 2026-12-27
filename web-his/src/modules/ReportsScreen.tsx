import React, { useCallback, useEffect, useRef, useState } from 'react';
import { BarChart3, Download, Printer, RefreshCw, Search } from 'lucide-react';
import { apiRequest } from '../lib/api';
import { SwingPager } from '../components/SwingPager';
import { ReportPrintModal, REVENUE_REPORT_META, type RevenueReportType } from '../components/ReportPrintModal';
import { RevenueChartModal } from '../components/RevenueChartModal';

type RTab = 'OVERVIEW' | 'DEPT' | 'INV';

const today = () => new Date().toISOString().slice(0, 10);
const daysAgo = (n: number) => { const d = new Date(); d.setDate(d.getDate() - n); return d.toISOString().slice(0, 10); };
const fmt = (n?: number) => `${Math.round(n || 0).toLocaleString('vi-VN')}đ`;

export const ReportsScreen: React.FC = () => {
  const [tab, setTab] = useState<RTab>('OVERVIEW');
  const [from, setFrom] = useState(daysAgo(29));
  const [to, setTo] = useState(today());
  const [ov, setOv] = useState<{ kpi: Record<string, number>; byMethod: { method: string; collected: number; refunded: number; net: number; txCount: number }[]; byDay: { date: string; netAmount: number; txCount: number }[] } | null>(null);
  const [depts, setDepts] = useState<{ tenKhoa: string; visitCount: number; totalBilled: number; totalPaid: number }[]>([]);
  const [inv, setInv] = useState<{ maItem: string; tenItem: string; donVi: string; loaiItem: string; qtyIn: number; qtyOut: number; currentStock: number; stockValue: number }[]>([]);
  const [invKw, setInvKw] = useState('');
  const [invPage, setInvPage] = useState(1);
  const [invSize, setInvSize] = useState(50);
  const [invTotal, setInvTotal] = useState(0);
  const [dayPage, setDayPage] = useState(1);
  const [daySize, setDaySize] = useState(20);
  const [printMenuOpen, setPrintMenuOpen] = useState(false);
  const [chartMenuOpen, setChartMenuOpen] = useState(false);
  const [selectedReport, setSelectedReport] = useState<RevenueReportType | null>(null);
  const [selectedChartReport, setSelectedChartReport] = useState<RevenueReportType | null>(null);
  const printMenuRef = useRef<HTMLDivElement | null>(null);
  const chartMenuRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    const onDown = (e: MouseEvent) => {
      if (printMenuRef.current && !printMenuRef.current.contains(e.target as Node)) setPrintMenuOpen(false);
      if (chartMenuRef.current && !chartMenuRef.current.contains(e.target as Node)) setChartMenuOpen(false);
    };
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        setPrintMenuOpen(false);
        setChartMenuOpen(false);
      }
    };
    window.addEventListener('mousedown', onDown);
    window.addEventListener('keydown', onKey);
    return () => {
      window.removeEventListener('mousedown', onDown);
      window.removeEventListener('keydown', onKey);
    };
  }, []);

  const load = useCallback(() => {
    const q = `from=${from}&to=${to}`;
    if (tab === 'OVERVIEW') apiRequest<typeof ov>(`/api/his/reports/overview?${q}`).then(setOv).catch(() => {});
    if (tab === 'DEPT') apiRequest<typeof depts>(`/api/his/reports/revenue-by-department?${q}`).then(setDepts).catch(() => {});
    if (tab === 'INV') {
      const iq = new URLSearchParams({ from, to, keyword: invKw, page: String(invPage), pageSize: String(invSize) });
      apiRequest<{ items: typeof inv; total: number }>(`/api/his/reports/inventory-summary?${iq.toString()}`)
        .then((r) => { setInv(r.items || []); setInvTotal(r.total || 0); })
        .catch(() => {});
    }
  }, [tab, from, to, invKw, invPage, invSize]);

  useEffect(() => { load(); }, [load]);

  const exportCsv = () => {
    let csv = '\uFEFF';
    if (tab === 'OVERVIEW' && ov) {
      csv += 'Ngay,SoGD,DoanhThuRong\n';
      ov.byDay.forEach((d) => { csv += `${d.date},${d.txCount},${d.netAmount}\n`; });
    } else if (tab === 'DEPT') {
      csv += 'Khoa,LuotKham,TongChiPhi,DaThanhToan\n';
      depts.forEach((d) => { csv += `"${d.tenKhoa}",${d.visitCount},${d.totalBilled},${d.totalPaid}\n`; });
    } else {
      csv += 'Ma,Ten,DonVi,Nhap,Xuat,Ton,GiaTri\n';
      inv.forEach((r) => { csv += `"${r.maItem}","${r.tenItem}","${r.donVi}",${r.qtyIn},${r.qtyOut},${r.currentStock},${r.stockValue}\n`; });
    }
    const a = document.createElement('a');
    a.href = URL.createObjectURL(new Blob([csv], { type: 'text/csv;charset=utf-8;' }));
    a.download = `bao-cao-${tab.toLowerCase()}.csv`;
    a.click();
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', flex: 1, minHeight: 0, overflow: 'hidden' }}>
      <div className="sw-ribbon">
        <div className="sw-ribbon-dropdown" ref={chartMenuRef}>
          <button type="button" className="sw-ribbon-btn" onClick={() => { setPrintMenuOpen(false); setChartMenuOpen((v) => !v); }}>
            <BarChart3 size={20} color="#0284c7" /><span>Doanh Thu ▾</span>
          </button>
          {chartMenuOpen && (
            <div className="sw-ribbon-menu" style={{ minWidth: 325 }}>
              <div className="sw-ribbon-menu-group">Biểu Đồ &amp; Phân Tích Doanh Thu</div>
              {REVENUE_REPORT_META.map((item) => (
                <button
                  key={item.type}
                  type="button"
                  className="sw-ribbon-menu-item"
                  onClick={() => {
                    setChartMenuOpen(false);
                    setSelectedChartReport(item.type);
                  }}
                >
                  {item.label}
                </button>
              ))}
            </div>
          )}
        </div>
        <div className="sw-ribbon-dropdown" ref={printMenuRef}>
          <button type="button" className="sw-ribbon-btn" onClick={() => { setChartMenuOpen(false); setPrintMenuOpen((v) => !v); }}>
            <Printer size={20} color="#000000" /><span>Báo Cáo ▾</span>
          </button>
          {printMenuOpen && (
            <div className="sw-ribbon-menu" style={{ minWidth: 325 }}>
              <div className="sw-ribbon-menu-group">In Mẫu Báo Cáo Doanh Thu</div>
              {REVENUE_REPORT_META.map((item) => (
                <button
                  key={item.type}
                  type="button"
                  className="sw-ribbon-menu-item"
                  onClick={() => {
                    setPrintMenuOpen(false);
                    setSelectedReport(item.type);
                  }}
                >
                  {item.label}
                </button>
              ))}
            </div>
          )}
        </div>
        <div className="sw-ribbon-sep" />
        <button type="button" className="sw-ribbon-btn" onClick={load}><RefreshCw size={20} color="#2563eb" /><span>Xem Báo Cáo</span></button>
        <button type="button" className="sw-ribbon-btn" onClick={exportCsv}><Download size={20} color="#15803d" /><span>Xuất CSV</span></button>
        <div className="sw-ribbon-sep" />
        <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
          <span>Từ ngày:</span><input type="date" className="sw-input" value={from} onChange={(e) => setFrom(e.target.value)} />
          <span>Đến ngày:</span><input type="date" className="sw-input" value={to} onChange={(e) => setTo(e.target.value)} />
        </div>
      </div>

      <div className="sw-subtabs">
        <button type="button" className={`sw-subtab ${tab === 'OVERVIEW' ? 'active' : ''}`} onClick={() => setTab('OVERVIEW')}>Doanh Thu Viện Phí</button>
        <button type="button" className={`sw-subtab ${tab === 'DEPT' ? 'active' : ''}`} onClick={() => setTab('DEPT')}>Theo Khoa Phòng</button>
        <button type="button" className={`sw-subtab ${tab === 'INV' ? 'active' : ''}`} onClick={() => setTab('INV')}>Xuất – Nhập – Tồn Kho</button>
      </div>

      <div style={{ flex: 1, overflow: 'auto', padding: 10, background: '#f5f7fa' }}>
        {tab === 'OVERVIEW' && ov && (
          <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
            <div className="sw-form-grid" style={{ gridTemplateColumns: 'repeat(4, 1fr)', background: '#fff', border: '1px solid #c5cad1' }}>
              <div className="sw-form-cell" style={{ justifyContent: 'space-between' }}><span>Doanh thu ròng:</span><strong className="sw-val-green">{fmt(ov.kpi.netRevenue)}</strong></div>
              <div className="sw-form-cell" style={{ justifyContent: 'space-between' }}><span>Lượt khám:</span><strong className="sw-val-blue">{ov.kpi.totalVisits} (HT: {ov.kpi.completedVisits})</strong></div>
              <div className="sw-form-cell" style={{ justifyContent: 'space-between' }}><span>CLS hoàn tất:</span><strong className="sw-val-blue">{ov.kpi.completedCls}</strong></div>
              <div className="sw-form-cell" style={{ justifyContent: 'space-between' }}><span>Đơn đã cấp:</span><strong className="sw-val-blue">{ov.kpi.dispensedRx}</strong></div>
            </div>
            <div style={{ display: 'grid', gridTemplateColumns: '1fr 1.2fr', gap: 10 }}>
              <div style={{ background: '#fff', border: '1px solid #c5cad1' }}>
                <div className="sw-left-header-bar">Theo Hình Thức Thanh Toán</div>
                <table className="sw-table">
                  <thead><tr><th>Hình Thức</th><th style={{ textAlign: 'right' }}>Số GD</th><th style={{ textAlign: 'right' }}>Thực Thu</th><th style={{ textAlign: 'right' }}>Hoàn</th><th style={{ textAlign: 'right' }}>Ròng</th></tr></thead>
                  <tbody>
                    {ov.byMethod.map((m) => (
                      <tr key={m.method}>
                        <td><strong>{m.method === 'CHUYEN_KHOAN' ? 'VNPay-QR' : m.method === 'THE' ? 'Thẻ' : 'Tiền mặt'}</strong></td>
                        <td style={{ textAlign: 'right' }}>{m.txCount}</td><td style={{ textAlign: 'right' }}>{fmt(m.collected)}</td>
                        <td style={{ textAlign: 'right', color: '#b91c1c' }}>{fmt(m.refunded)}</td><td style={{ textAlign: 'right', fontWeight: 700, color: '#15803d' }}>{fmt(m.net)}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
              <div style={{ background: '#fff', border: '1px solid #c5cad1', display: 'flex', flexDirection: 'column' }}>
                <div className="sw-left-header-bar">Doanh Thu Theo Ngày ({ov.byDay.length})</div>
                <table className="sw-table">
                  <thead><tr><th>Ngày</th><th style={{ textAlign: 'right' }}>Số GD</th><th style={{ textAlign: 'right' }}>Doanh Thu Ròng</th></tr></thead>
                  <tbody>
                    {ov.byDay.slice((dayPage - 1) * daySize, dayPage * daySize).map((d) => (<tr key={d.date}><td>{d.date}</td><td style={{ textAlign: 'right' }}>{d.txCount}</td><td style={{ textAlign: 'right', fontWeight: 700 }}>{fmt(d.netAmount)}</td></tr>))}
                  </tbody>
                </table>
                <SwingPager page={dayPage} pageSize={daySize} total={ov.byDay.length} onChange={(p, sz) => { setDayPage(p); setDaySize(sz); }} />
              </div>
            </div>
          </div>
        )}

        {tab === 'DEPT' && (
          <div style={{ background: '#fff', border: '1px solid #c5cad1' }}>
            <table className="sw-table">
              <thead><tr><th>Khoa Phòng</th><th style={{ textAlign: 'right' }}>Lượt Khám</th><th style={{ textAlign: 'right' }}>Tổng Chi Phí</th><th style={{ textAlign: 'right' }}>Đã Thanh Toán</th></tr></thead>
              <tbody>{depts.map((d) => (<tr key={d.tenKhoa}><td><strong>{d.tenKhoa}</strong></td><td style={{ textAlign: 'right' }}>{d.visitCount}</td><td style={{ textAlign: 'right' }}>{fmt(d.totalBilled)}</td><td style={{ textAlign: 'right', fontWeight: 700, color: '#15803d' }}>{fmt(d.totalPaid)}</td></tr>))}</tbody>
            </table>
          </div>
        )}

        {tab === 'INV' && (
          <div style={{ background: '#fff', border: '1px solid #c5cad1', display: 'flex', flexDirection: 'column' }}>
            <div className="sw-search-bar">
              <input placeholder="Tìm mã hoặc tên thuốc / vật tư..." value={invKw} onChange={(e) => { setInvKw(e.target.value); setInvPage(1); }} />
              <Search size={14} color="#2563eb" />
            </div>
            <table className="sw-table">
              <thead><tr><th>Mã</th><th>Tên Thuốc / VT</th><th>Loại</th><th style={{ textAlign: 'right' }}>Nhập</th><th style={{ textAlign: 'right' }}>Xuất</th><th style={{ textAlign: 'right' }}>Tồn</th><th style={{ textAlign: 'right' }}>Giá Trị Tồn</th></tr></thead>
              <tbody>{inv.map((r) => (<tr key={r.maItem}><td>{r.maItem}</td><td><strong>{r.tenItem}</strong></td><td>{r.loaiItem}</td><td style={{ textAlign: 'right', color: '#15803d' }}>+{r.qtyIn}</td><td style={{ textAlign: 'right', color: '#b91c1c' }}>-{r.qtyOut}</td><td style={{ textAlign: 'right', fontWeight: 700 }}>{r.currentStock} {r.donVi}</td><td style={{ textAlign: 'right' }}>{fmt(r.stockValue)}</td></tr>))}</tbody>
            </table>
            <SwingPager page={invPage} pageSize={invSize} total={invTotal} onChange={(p, sz) => { setInvPage(p); setInvSize(sz); }} />
          </div>
        )}
      </div>
      <ReportPrintModal
        reportType={selectedReport}
        defaultFrom={from}
        defaultTo={to}
        onClose={() => setSelectedReport(null)}
      />
      <RevenueChartModal
        reportType={selectedChartReport}
        defaultFrom={from}
        defaultTo={to}
        onClose={() => setSelectedChartReport(null)}
      />
    </div>
  );
};
