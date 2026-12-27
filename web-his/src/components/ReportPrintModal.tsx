import React, { useEffect, useState } from 'react';
import { apiRequest } from '../lib/api';
import { SwingPrintDialog } from './SwingPrintDialog';
import { buildReportPages, buildReportTable } from './reportPrintPages';

export type RevenueReportType =
  | 'PHIEU_THU'
  | 'LOAI_HINH_DV'
  | 'PHONG_KHAM'
  | 'DICH_VU_019'
  | 'DICH_VU_CHI_TIET_019';

export const REVENUE_REPORT_META: { type: RevenueReportType; label: string; title: string }[] = [
  { type: 'PHIEU_THU', label: 'Báo Cáo Doanh Thu Theo Phiếu Thu', title: 'BÁO CÁO DOANH THU THEO PHIẾU THU' },
  { type: 'LOAI_HINH_DV', label: 'Báo Cáo Doanh Thu Theo Loại Hình Dịch Vụ', title: 'BÁO CÁO DOANH THU THEO LOẠI HÌNH DỊCH VỤ' },
  { type: 'PHONG_KHAM', label: 'Báo Cáo Doanh Thu Theo Phòng Khám', title: 'BÁO CÁO DOANH THU THEO PHÒNG KHÁM' },
  { type: 'DICH_VU_019', label: 'Báo Cáo Theo Dịch Vụ (019)', title: 'BÁO CÁO THEO DỊCH VỤ (MẪU 019)' },
  { type: 'DICH_VU_CHI_TIET_019', label: 'Báo Cáo Doanh Thu Theo Dịch Vụ Chi Tiết (019)', title: 'BÁO CÁO DOANH THU THEO DỊCH VỤ CHI TIẾT (019)' },
];

export const ReportPrintModal: React.FC<{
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
  const [withPatient, setWithPatient] = useState(false);

  const [busy, setBusy] = useState(false);
  const [err, setErr] = useState('');
  const [printPayload, setPrintPayload] = useState<{
    type: RevenueReportType;
    from: string;
    to: string;
    withPatient: boolean;
    paidOnly: boolean;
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
    setWithPatient(reportType === 'DICH_VU_CHI_TIET_019');
    setErr('');
    setPrintPayload(null);
  }, [reportType, defaultFrom, defaultTo]);

  if (!reportType) return null;

  const meta = REVENUE_REPORT_META.find((m) => m.type === reportType)!;

  const computeEffectiveRange = () => {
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

  const fetchAndPreview = async () => {
    setBusy(true);
    setErr('');
    try {
      const { f, t } = computeEffectiveRange();
      const q = new URLSearchParams({
        type: reportType,
        from: f,
        to: t,
        paymentMethod,
        subjectType,
        serviceGroup,
        paidOnly: String(paidOnly),
        withPatient: String(withPatient),
      });
      const res = await apiRequest<typeof printPayload>(`/api/his/reports/print-data?${q.toString()}`);
      setPrintPayload(res);
    } catch (e) {
      setErr((e as Error).message);
    } finally {
      setBusy(false);
    }
  };

  // Step 2: Multi-page Print Preview Dialog (SwingPrintDialog)
  if (printPayload) {
    const table = buildReportTable(printPayload.type, printPayload.rows || [], printPayload.withPatient);
    const wide = printPayload.type === 'PHIEU_THU' || printPayload.type === 'DICH_VU_CHI_TIET_019';
    return (
      <SwingPrintDialog
        title={meta.label}
        defaultOrientation={wide ? 'landscape' : 'portrait'}
        onClose={() => setPrintPayload(null)}
        excelTable={{
          heading: meta.title,
          subtitle: `Từ ngày ${printPayload.from} đến ngày ${printPayload.to} (Tổng số dòng: ${table.body.length})`,
          headers: table.headers,
          rows: table.body,
          moneyCols: table.moneyCols,
          sumCols: table.sumCols,
        }}
        renderPages={(layout) =>
          buildReportPages({
            title: meta.title,
            from: printPayload.from,
            to: printPayload.to,
            note: printPayload.paidOnly ? 'Chỉ tính dịch vụ đã thu tiền' : undefined,
            table,
            layout,
          })
        }
      />
    );
  }

  // Step 1: Swing Option Confirmation Dialog ("JTuongTech - Tùy Chọn Báo Cáo")
  return (
    <div className="sw-print-backdrop" onClick={onClose}>
      <div style={{ background: '#fff', border: '1px solid #000', width: 540, maxWidth: '95vw' }} onClick={(e) => e.stopPropagation()}>
        <div className="sw-print-titlebar">
          <span>JTuongTech — Tùy Chọn Báo Cáo</span>
          <button type="button" className="sw-btn" style={{ height: 22 }} onClick={onClose}>×</button>
        </div>

        <div style={{ padding: 14, display: 'grid', gap: 12 }}>
          <div style={{ fontWeight: 700, fontSize: 13.5, borderBottom: '1px solid #000', paddingBottom: 6 }}>
            {meta.title}
          </div>

          {err && <div className="sw-notice err">{err}</div>}

          {/* Time Range Mode matching Swing TuyChonBaoCao*HopThoai */}
          <div style={{ display: 'grid', gap: 8, border: '1px solid #000', padding: 10 }}>
            <div style={{ fontWeight: 700, fontSize: 12 }}>1. Khoảng thời gian lấy dữ liệu</div>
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
                  <span style={{ whiteSpace: 'nowrap', fontWeight: 600 }}>Từ ngày:</span>
                  <input type="date" className="sw-input" style={{ flex: 1 }} value={from} onChange={(e) => setFrom(e.target.value)} />
                </div>
                <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                  <span style={{ whiteSpace: 'nowrap', fontWeight: 600 }}>Đến ngày:</span>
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

          {/* Report-specific filters */}
          <div style={{ display: 'grid', gap: 8, border: '1px solid #000', padding: 10 }}>
            <div style={{ fontWeight: 700, fontSize: 12 }}>2. Bộ lọc &amp; tùy chọn hiển thị</div>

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

            <div style={{ display: 'flex', gap: 18, flexWrap: 'wrap', paddingTop: 2 }}>
              {reportType !== 'PHIEU_THU' && (
                <label style={{ display: 'flex', alignItems: 'center', gap: 6, cursor: 'pointer' }}>
                  <input type="checkbox" checked={paidOnly} onChange={(e) => setPaidOnly(e.target.checked)} />
                  Chỉ in dịch vụ đã thu tiền
                </label>
              )}
              {reportType === 'DICH_VU_CHI_TIET_019' && (
                <label style={{ display: 'flex', alignItems: 'center', gap: 6, cursor: 'pointer' }}>
                  <input type="checkbox" checked={withPatient} onChange={(e) => setWithPatient(e.target.checked)} />
                  Chi tiết bệnh nhân
                </label>
              )}
            </div>
          </div>
        </div>

        <div style={{ padding: '8px 14px', borderTop: '1px solid #000', display: 'flex', justifyContent: 'flex-end', gap: 8 }}>
          <button type="button" className="sw-btn" onClick={onClose}>Đóng</button>
          <button type="button" className="sw-btn sw-btn-primary" disabled={busy} onClick={fetchAndPreview}>
            {busy ? 'Đang tổng hợp dữ liệu...' : 'Xác nhận & Xem Bản In'}
          </button>
        </div>
      </div>
    </div>
  );
};
