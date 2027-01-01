import React, { useCallback, useEffect, useState } from 'react';
import { CheckSquare, Lock, Menu, Printer, RefreshCw, RotateCcw, Search, Undo2 } from 'lucide-react';
import { QRCodeSVG } from 'qrcode.react';
import { apiRequest } from '../lib/api';
import type { HisSession } from '../types/auth';
import { ShiftClosingDialog } from '../components/ShiftClosingDialog';
import { SwingPager } from '../components/SwingPager';
import { SwingPrintDialog } from '../components/SwingPrintDialog';
import { SwingSelect } from '../components/SwingSelect';

/** Exact 1:1 DTOs matching HoaDonDTO, HoaDonDongDTO, BienNhanDTO, ThongTin */
interface HoaDonDongDTO {
  id: number;
  loaiMatHang: string;
  moTa: string;
  soLuong: number;
  donGia: number;
  thanhTienDong: number;
  loaiBenTra: string;
  tyLeMucHuong: number;
  soTienBaoHiem: number;
  soTienGiamGia: number;
  soTienBenhNhan: number;
}

interface BienNhanDTO {
  id: number;
  idHoaDon: number;
  soTien: number;
  thoiDiemThanhToan: string;
  phuongThucThanhToan: string;
  ghiChu: string;
}

interface HoaDonDTO {
  id: number;
  soHoaDon: string;
  idLuotKham: number;
  tongSoTien: number;
  soTienBaoHiemDaTra: number;
  soTienTamUng: number;
  soTienGiamGia: number;
  soTienGiamGiaDichVu: number;
  soTienBenhNhanDaTra: number;
  soTienDaThanhToan: number;
  soTienConLai: number;
  soTienHoanTien: number;
  trangThai: string;
  cacDong: HoaDonDongDTO[];
  cacPhieuThu: BienNhanDTO[];
}

interface ThongTin {
  maBenhNhan: string;
  tenBenhNhan: string;
  ngaySinh: string | null;
  gioiTinh: string;
  diaChi: string;
  soDienThoai: string;
  khoa: string;
  phong: string;
  doiTuong: string;
  trangThaiLuotKham: string;
  thoiDiemNhapVien: string | null;
  thoiDiemXuatVien: string | null;
  soTheBHYT: string;
  chanDoan: string;
}

interface InvoiceWrapper {
  invoice: HoaDonDTO;
  info: ThongTin | null;
}

interface QrTransaction {
  txnRef: string;
  transactionNo?: string;
  payUrl: string;
  localPayUrl: string;
  status: 'CHO_THANH_TOAN' | 'THANH_CONG' | 'DA_HUY' | 'HET_HAN';
}

interface QrPayment {
  invoice: InvoiceWrapper;
  amount: number;
  transaction?: QrTransaction;
}

interface Slip01Kccb {
  tenBenhNhan: string; maBenhNhan: string; namSinh: string; tuoi: number; gioiTinh: string;
  maPhi: string; maBHYT: string; diaChi: string; phanTramBHYT: string;
  tongSoTien: number; soTienBHYT: number; soTienBenhNhan: number;
  tenKhoa: string; maKhoa: string; thoiGianDenDangChu: string; thoiGianKetThucDangChu: string;
  maChanDoan: string; chanDoanDangChu: string;
  cacDongChiPhi: {
    noiDung: string; donVi: string; soLuong: string;
    donGiaBenhVien: string; tongBenhVien: string; soTienQuyBHYTDaTra: string; soTienTuChiTra: string;
    dam?: boolean; le?: number;
  }[];
}

const fmt = (n?: number) => `${Math.round(n || 0).toLocaleString('vi-VN')}đ`;
const fmtNum = (n?: number) => Math.round(n || 0).toLocaleString('vi-VN');
const today = () => new Date().toISOString().slice(0, 10);
const daysAgo = (n: number) => { const d = new Date(); d.setDate(d.getDate() - n); return d.toISOString().slice(0, 10); };
const calcAge = (dob?: string | null) => {
  if (!dob) return '';
  const y = parseInt(dob.slice(0, 4), 10);
  return y > 1900 ? String(new Date().getFullYear() - y) : '';
};

/** 100% Java Swing Replica of DanhSachVienPhiManHinh (Thu Ngân) */
export const BillingScreen: React.FC<{ session: HisSession }> = ({ session }) => {
  const [from, setFrom] = useState(daysAgo(14));
  const [to, setTo] = useState(today());
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [sortMode, setSortMode] = useState<'PRIORITY' | 'DEBT_DESC' | 'NEWEST'>('PRIORITY');
  const [keyword, setKeyword] = useState('');
  const [svcKw, setSvcKw] = useState('');
  const [showBhyt, setShowBhyt] = useState(true);
  const [showVp, setShowVp] = useState(true);
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState(50);
  const [total, setTotal] = useState(0);
  const [bhCount, setBhCount] = useState(0);
  const [vpCount, setVpCount] = useState(0);
  const [unpaidCount, setUnpaidCount] = useState(0);
  const [partialCount, setPartialCount] = useState(0);
  const [paidCount, setPaidCount] = useState(0);
  const [items, setItems] = useState<InvoiceWrapper[]>([]);
  const [selected, setSelected] = useState<InvoiceWrapper | null>(null);

  // Payment form state
  const [amount, setAmount] = useState('');
  const [paymentMethod, setPaymentMethod] = useState<'TIEN_MAT' | 'CHUYEN_KHOAN' | 'THE'>('CHUYEN_KHOAN');
  const [note, setNote] = useState('Thu tiền tại quầy thu ngân');
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState<{ type: 'ok' | 'err'; text: string } | null>(null);
  const [printSlip, setPrintSlip] = useState<Slip01Kccb | null>(null);
  const [printReceipt, setPrintReceipt] = useState<boolean>(false);
  const [qrPayment, setQrPayment] = useState<QrPayment | null>(null);
  const [qrError, setQrError] = useState('');
  const [closingShift, setClosingShift] = useState(false);

  const qrRef = qrPayment?.transaction?.txnRef;
  const qrStatus = qrPayment?.transaction?.status;
  useEffect(() => {
    if (!qrRef || qrStatus !== 'CHO_THANH_TOAN') return;
    const controller = new AbortController();
    let timer: ReturnType<typeof setTimeout>;
    const pollStatus = async () => {
      try {
        const transaction = await apiRequest<QrTransaction>(`/api/vnpay-mock/status/${encodeURIComponent(qrRef)}`, {
          signal: AbortSignal.any([controller.signal, AbortSignal.timeout(5000)]),
        });
        if (controller.signal.aborted) return;
        setQrError('');
        if (transaction.status !== 'CHO_THANH_TOAN') {
          setQrPayment((payment) => payment?.transaction?.txnRef === qrRef ? { ...payment, transaction } : payment);
          return;
        }
      } catch {
        if (controller.signal.aborted) return;
        setQrError('Chưa đọc được trạng thái VNPay-QR. Đang thử kết nối lại…');
      }
      timer = setTimeout(pollStatus, 1500);
    };
    timer = setTimeout(pollStatus, 1500);
    return () => {
      clearTimeout(timer);
      controller.abort();
    };
  }, [qrRef, qrStatus]);

  const selectInvoice = useCallback(async (id: number) => {
    try {
      const detail = await apiRequest<InvoiceWrapper>(`/api/his/billing/invoices/${id}`);
      setSelected(detail);
      const remain = Math.max(0, detail.invoice.soTienConLai || 0);
      setAmount(remain.toFixed(2));
      setNotice(null);
    } catch (e) {
      setNotice({ type: 'err', text: (e as Error).message });
    }
  }, []);

  const loadList = useCallback(async () => {
    try {
      const q = new URLSearchParams({
        from, to, status: statusFilter, sort: sortMode, bhyt: String(showBhyt), fee: String(showVp),
        keyword, page: String(page), pageSize: String(pageSize),
      });
      const res = await apiRequest<{
        items: InvoiceWrapper[];
        total: number;
        bhytCount: number;
        feeCount: number;
        unpaidCount?: number;
        partialCount?: number;
        paidCount?: number;
      }>(`/api/his/billing/invoices?${q.toString()}`);
      setItems(res.items || []);
      setTotal(res.total || 0);
      setBhCount(res.bhytCount || 0);
      setVpCount(res.feeCount || 0);
      setUnpaidCount(res.unpaidCount || 0);
      setPartialCount(res.partialCount || 0);
      setPaidCount(res.paidCount || 0);
      if (selected) {
        const hit = (res.items || []).find((x) => x.invoice.id === selected.invoice.id);
        if (hit) selectInvoice(hit.invoice.id);
      } else if (res.items?.[0]) {
        selectInvoice(res.items[0].invoice.id);
      }
    } catch (e) {
      setNotice({ type: 'err', text: (e as Error).message });
    }
  }, [from, to, statusFilter, sortMode, showBhyt, showVp, keyword, page, pageSize]);

  useEffect(() => { loadList(); }, [loadList]);

  const executePay = async () => {
    if (!selected || busy) return;
    const transaction = qrPayment?.transaction;
    if (qrPayment && transaction?.status !== 'THANH_CONG') return;
    const invoice = (qrPayment?.invoice ?? selected).invoice;
    const val = qrPayment?.amount ?? (parseFloat(amount) || 0);
    if (val <= 0) {
      setNotice({ type: 'err', text: 'Số tiền thanh toán phải lớn hơn 0.' });
      return;
    }
    setBusy(true);
    setNotice(null);
    try {
      const res = await apiRequest<{ detail: InvoiceWrapper }>(`/api/his/billing/invoices/${invoice.id}/pay`, {
        method: 'POST',
        body: JSON.stringify({
          amount: val,
          paymentMethod: transaction ? 'CHUYEN_KHOAN' : paymentMethod,
          note: transaction ? `VNPay-QR | ${transaction.txnRef} | GD: ${transaction.transactionNo}` : note,
          qrTransactionRef: transaction?.txnRef,
        }),
      });
      setQrPayment(null);
      setSelected(res.detail);
      setAmount(Math.max(0, res.detail.invoice.soTienConLai || 0).toFixed(2));
      setNotice({ type: 'ok', text: `Đã thu ${fmt(val)} thành công cho hóa đơn ${invoice.soHoaDon}.` });
      loadList();
    } catch (e) {
      if (qrPayment) setQrError((e as Error).message);
      else setNotice({ type: 'err', text: (e as Error).message });
    } finally {
      setBusy(false);
    }
  };

  const handlePayClick = async () => {
    if (!selected || busy || qrPayment) return;
    if (paymentMethod !== 'CHUYEN_KHOAN') {
      await executePay();
      return;
    }
    const val = Number(amount);
    if (!/^\d+(\.\d{1,2})?$/.test(amount.trim()) || val <= 0 || val > selected.invoice.soTienConLai) {
      setNotice({ type: 'err', text: 'Nhập số tiền lớn hơn 0, không vượt quá số tiền còn nợ và có tối đa hai chữ số thập phân.' });
      return;
    }
    const payment = { invoice: selected, amount: val };
    setNotice(null);
    setQrError('');
    setQrPayment(payment);
    try {
      const transaction = await apiRequest<QrTransaction>('/api/vnpay-mock/create', {
        method: 'POST',
        signal: AbortSignal.timeout(8000),
        body: JSON.stringify({
          invoiceId: selected.invoice.id,
          amount: val,
          orderInfo: note || `Thanh toán viện phí ${selected.invoice.soHoaDon}`,
        }),
      });
      setQrPayment({ ...payment, transaction });
    } catch {
      setQrError('Không tạo được mã VNPay-QR. Kiểm tra API trên cổng 8080 rồi mở lại.');
    }
  };

  const handleRefund = async () => {
    if (!selected) return;
    const val = parseFloat(amount) || 0;
    if (val <= 0) return;
    if (!window.confirm(`Xác nhận hoàn tiền ${fmt(val)} cho bệnh nhân ${selected.info?.tenBenhNhan}?`)) return;
    setBusy(true);
    setNotice(null);
    try {
      const res = await apiRequest<{ detail: InvoiceWrapper }>(`/api/his/billing/invoices/${selected.invoice.id}/refund`, {
        method: 'POST',
        body: JSON.stringify({ amount: val, paymentMethod, reason: 'Hoàn tiền tại quầy thu ngân' }),
      });
      setSelected(res.detail);
      setNotice({ type: 'ok', text: `Đã lập phiếu hoàn tiền ${fmt(val)}.` });
      loadList();
    } catch (e) {
      setNotice({ type: 'err', text: (e as Error).message });
    } finally {
      setBusy(false);
    }
  };

  const handleOpenSlip01 = async () => {
    if (!selected) return;
    try {
      const slip = await apiRequest<Slip01Kccb>(`/api/his/billing/invoices/${selected.invoice.id}/slip-01kccb`);
      setPrintSlip(slip);
    } catch (e) { setNotice({ type: 'err', text: (e as Error).message }); }
  };

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (qrPayment) return;
      if (e.key === 'F2' && selected) { e.preventDefault(); handlePayClick(); }
      if (e.key === 'F3' && selected) {
        e.preventDefault();
        setAmount(Math.max(0, selected.invoice.soTienConLai || 0).toFixed(2));
        setNote('Thu tiền tại quầy thu ngân');
      }
      if (e.key === 'F4' && selected) { e.preventDefault(); handleRefund(); }
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  });

  const inv = selected?.invoice;
  const inf = selected?.info;
  const remain = inv ? Math.max(0, inv.soTienConLai || 0) : 0;
  const lines = (inv?.cacDong || []).filter((l) =>
    !svcKw.trim() || (l.moTa || '').toLowerCase().includes(svcKw.trim().toLowerCase())
  );

  const statusMeta = (st: string) => {
    if (st === 'DA_THANH_TOAN') return { label: 'Đã thu', color: '#15803d' };
    if (st === 'THANH_TOAN_MOT_PHAN') return { label: 'Thu 1 phần', color: '#1d4ed8' };
    return { label: 'Chờ thu', color: '#c2410c' };
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', flex: 1, minHeight: 0, overflow: 'hidden' }}>
      {/* 1:1 SWING RIBBON */}
      <div className="sw-ribbon">
        <button type="button" className="sw-ribbon-btn"><Menu size={22} color="#1d6ec2" /><span>Menu</span></button>
        <button type="button" className="sw-ribbon-btn" disabled={!selected} onClick={handleOpenSlip01}>
          <Printer size={22} color="#4b5563" /><span>In 01/KCCB</span>
        </button>
        <button type="button" className="sw-ribbon-btn" disabled={!selected} onClick={() => setPrintReceipt(true)}>
          <Printer size={22} color="#1d4ed8" /><span>In Phiếu Thu</span>
        </button>
        <div className="sw-ribbon-sep" />

        <div style={{ display: 'flex', flexDirection: 'column', gap: 3 }}>
          <div style={{ display: 'flex', gap: 4 }}>
            <input type="date" className="sw-input" style={{ width: 118 }} value={from} onChange={(e) => { setFrom(e.target.value); setPage(1); }} />
            <input type="date" className="sw-input" style={{ width: 118 }} value={to} onChange={(e) => { setTo(e.target.value); setPage(1); }} />
          </div>
          <SwingSelect
            style={{ width: 240 }}
            value={statusFilter}
            onChange={(v) => { setStatusFilter(v); setPage(1); }}
            options={[
              { value: 'ALL', label: `(Tất cả bệnh án) - ${total}` },
              { value: 'CHO_THANH_TOAN', label: 'Chờ thu / Còn nợ' },
              { value: 'THANH_TOAN_MOT_PHAN', label: 'Thu 1 phần' },
              { value: 'DA_THANH_TOAN', label: 'Đã thu đủ' },
              { value: 'CO_HOAN_TRA', label: 'Có hoàn trả' },
            ]}
          />
        </div>

        <div style={{ display: 'flex', flexDirection: 'column', gap: 4, fontSize: 12 }}>
          <label style={{ display: 'flex', alignItems: 'center', gap: 4 }}>
            <input type="checkbox" checked={showBhyt} onChange={(e) => { setShowBhyt(e.target.checked); setPage(1); }} /> BHYT
          </label>
          <label style={{ display: 'flex', alignItems: 'center', gap: 4 }}>
            <input type="checkbox" checked={showVp} onChange={(e) => { setShowVp(e.target.checked); setPage(1); }} /> Viện phí
          </label>
        </div>

        <div className="sw-ribbon-sep" />
        <button type="button" className="sw-ribbon-btn" onClick={loadList}><RefreshCw size={20} color="#0284c7" /><span>Làm Mới</span></button>
        <button type="button" className="sw-ribbon-btn" disabled={!selected || remain <= 0} onClick={handlePayClick}>
          <CheckSquare size={20} color="#374151" /><span>Thanh Toán</span>
        </button>
        <button type="button" className="sw-ribbon-btn" onClick={() => setClosingShift(true)}><Lock size={20} color="#b45309" /><span>Chốt Ca</span></button>

        {inf && (
          <div className="sw-ribbon-patient">
            <div className="name">
              {inf.tenBenhNhan} | {inf.maBenhNhan} | {calcAge(inf.ngaySinh)} tuổi | {inf.gioiTinh === 'M' ? 'Nam' : inf.gioiTinh === 'F' ? 'Nữ' : inf.gioiTinh}
            </div>
            <div className="sub">
              {inf.diaChi || '—'} {inf.soDienThoai ? `| ${inf.soDienThoai}` : ''}
            </div>
          </div>
        )}
      </div>

      {notice && <div className={`sw-notice ${notice.type}`}>{notice.text}</div>}
      {closingShift && <ShiftClosingDialog onClose={() => setClosingShift(false)} />}

      <div className="sw-split">
        {/* LEFT PANE */}
        <div className="sw-left-pane" style={{ width: 320 }}>
          <div className="sw-search-bar">
            <input placeholder="Tìm tên, mã BN, mã lượt..." value={keyword} onChange={(e) => { setKeyword(e.target.value); setPage(1); }} />
            <Search size={14} color="#2563eb" />
          </div>
          <div className="sw-left-header-bar" style={{ gap: 6 }}>
            <select
              className="sw-select"
              style={{ height: 22, fontSize: 11.5, fontWeight: 600 }}
              value={sortMode}
              onChange={(e) => { setSortMode(e.target.value as 'PRIORITY' | 'DEBT_DESC' | 'NEWEST'); setPage(1); }}
              title="Thứ tự sắp xếp hàng đợi thanh toán"
            >
              <option value="PRIORITY">Ưu tiên: Chờ thu → 1 phần → Đã thu</option>
              <option value="DEBT_DESC">Còn nợ cao nhất lên đầu</option>
              <option value="NEWEST">Hóa đơn mới nhất</option>
            </select>
            <span style={{ whiteSpace: 'nowrap' }}>({total})</span>
          </div>

          {/* Quick Status Filter Pills */}
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(4, 1fr)', gap: 3, padding: '4px 5px', background: '#f8fafc', borderBottom: '1px solid #cbd5e1' }}>
            {[
              { code: 'ALL', label: `Tất cả`, count: unpaidCount + partialCount + paidCount, bg: '#e2e8f0', fg: '#1e293b', activeBg: '#1e3a8a' },
              { code: 'CHUA_THANH_TOAN', label: `Chờ thu`, count: unpaidCount, bg: '#fee2e2', fg: '#b91c1c', activeBg: '#dc2626' },
              { code: 'THANH_TOAN_MOT_PHAN', label: `1 phần`, count: partialCount, bg: '#dbeafe', fg: '#1d4ed8', activeBg: '#2563eb' },
              { code: 'DA_THANH_TOAN', label: `Đã thu`, count: paidCount, bg: '#dcfce7', fg: '#15803d', activeBg: '#16a34a' },
            ].map((pill) => {
              const on = statusFilter === pill.code;
              return (
                <button
                  key={pill.code}
                  type="button"
                  onClick={() => { setStatusFilter(pill.code); setPage(1); }}
                  style={{
                    border: 'none',
                    borderRadius: 4,
                    padding: '3px 2px',
                    cursor: 'pointer',
                    fontSize: 10.5,
                    fontWeight: 700,
                    background: on ? pill.activeBg : pill.bg,
                    color: on ? '#fff' : pill.fg,
                    lineHeight: 1.25,
                  }}
                >
                  <div>{pill.label}</div>
                  <div>({pill.count})</div>
                </button>
              );
            })}
          </div>

          <div className="sw-yellow-banner">
            {from.slice(5)} &gt;&gt; {to.slice(5)} · BH({bhCount}) VP({vpCount})
          </div>

          <div className="sw-table-wrap">
            <table className="sw-table">
              <thead><tr><th style={{ width: 40, textAlign: 'center' }}>STT</th><th>Tên Bệnh Nhân</th><th style={{ width: 38, textAlign: 'right' }}>Tuổi</th></tr></thead>
              <tbody>
                {items.map((w, idx) => {
                  const st = statusMeta(w.invoice.trangThai);
                  const active = selected?.invoice.id === w.invoice.id;
                  const debt = Math.max(0, w.invoice.soTienConLai || 0);
                  const sttBg =
                    w.invoice.trangThai === 'DA_THANH_TOAN' ? '#16a34a' :
                    w.invoice.trangThai === 'THANH_TOAN_MOT_PHAN' ? '#2563eb' :
                    w.invoice.trangThai === 'DA_HUY' ? '#64748b' : '#dc2626';
                  return (
                    <tr key={w.invoice.id} className={active ? 'selected' : ''} style={{ cursor: 'pointer' }} onClick={() => selectInvoice(w.invoice.id)}>
                      <td style={{ padding: '3px 4px', textAlign: 'center', verticalAlign: 'middle' }} title={st.label}>
                        <div style={{ minWidth: 26, height: 24, borderRadius: 4, background: sttBg, color: '#fff', fontWeight: 700, fontSize: 11.5, display: 'inline-flex', alignItems: 'center', justifyContent: 'center' }}>
                          {(page - 1) * pageSize + idx + 1}
                        </div>
                      </td>
                      <td>
                        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'baseline', gap: 4 }}>
                          <span style={{ fontWeight: 700 }}>{w.info?.tenBenhNhan || w.invoice.soHoaDon}</span>
                          {debt > 0 && <span style={{ fontSize: 11, fontWeight: 700, color: '#b91c1c', whiteSpace: 'nowrap' }}>{fmt(debt)}</span>}
                        </div>
                        <div style={{ fontSize: 11, color: '#4b5563' }}>
                          {w.info?.maBenhNhan} · {w.info?.doiTuong === 'BHYT' ? 'BHYT' : 'Viện phí'} · <span style={{ color: st.color, fontWeight: 600 }}>{st.label}</span>
                        </div>
                      </td>
                      <td style={{ textAlign: 'right' }}>{calcAge(w.info?.ngaySinh)}</td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
          <SwingPager page={page} pageSize={pageSize} total={total} onChange={(p, sz) => { setPage(p); setPageSize(sz); }} />
        </div>

        {/* RIGHT PANE */}
        <div className="sw-right-pane">
          <div className="sw-search-bar">
            <input placeholder="Tìm kiếm dịch vụ" value={svcKw} onChange={(e) => setSvcKw(e.target.value)} />
            <Search size={14} color="#2563eb" />
          </div>

          <div style={{ flex: 1, minHeight: 0, display: 'flex', overflow: 'hidden' }}>
            <div className="sw-table-wrap" style={{ flex: 1 }}>
              <table className="sw-table">
                <thead>
                  <tr>
                    <th>Tên Dịch Vụ</th>
                    <th style={{ width: 70 }}>Loại</th>
                    <th style={{ width: 75 }}>Đối Tượng</th>
                    <th style={{ width: 42, textAlign: 'right' }}>SL</th>
                    <th style={{ width: 85, textAlign: 'right' }}>Đơn Giá</th>
                    <th style={{ width: 52, textAlign: 'right' }}>% TT</th>
                    <th style={{ width: 90, textAlign: 'right' }}>Thành Tiền</th>
                    <th style={{ width: 90, textAlign: 'right' }}>BN Trả</th>
                  </tr>
                </thead>
                <tbody>
                  {lines.length === 0 ? (
                    <tr><td colSpan={8} style={{ textAlign: 'center', padding: 20, color: '#6b7280' }}>Chọn hóa đơn bên trái để xem chi tiết dịch vụ.</td></tr>
                  ) : (
                    lines.map((l) => (
                      <tr key={l.id}>
                        <td>✓ {l.moTa}</td>
                        <td>{l.loaiMatHang}</td>
                        <td>{l.loaiBenTra || 'Thu phí'}</td>
                        <td style={{ textAlign: 'right' }}>{l.soLuong}</td>
                        <td style={{ textAlign: 'right' }}>{fmtNum(l.donGia)}</td>
                        <td style={{ textAlign: 'right' }}>{l.tyLeMucHuong ? `${l.tyLeMucHuong}%` : '100%'}</td>
                        <td style={{ textAlign: 'right' }}>{fmtNum(l.thanhTienDong)}</td>
                        <td style={{ textAlign: 'right', fontWeight: 600 }}>{fmtNum(l.soTienBenhNhan)}</td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>

            {/* Right Receipt History Column */}
            <div style={{ width: 160, borderLeft: '1px solid #d1d5db', background: '#fff', overflowY: 'auto', padding: 6, fontSize: 11.5 }}>
              {(inv?.cacPhieuThu || []).map((pt) => (
                <div key={pt.id} style={{ borderBottom: '1px solid #e5e7eb', paddingBottom: 5, marginBottom: 5 }}>
                  <div style={{ fontWeight: 700 }}>{(pt.thoiDiemThanhToan || '').replace('T', ' ').slice(0, 16)}</div>
                  <div style={{ color: '#111827', fontWeight: 700 }}>(+) {fmtNum(pt.soTien)} VNĐ</div>
                  <div style={{ fontSize: 10.5, color: '#6b7280' }}>{pt.phuongThucThanhToan}</div>
                </div>
              ))}
            </div>
          </div>

          {/* 1:1 SWING BOTTOM PAYMENT FORM */}
          {inv && inf && (
            <div style={{ flexShrink: 0, borderTop: '1px solid #bdbdbd', background: '#f8fafc' }}>
              <div className="sw-form-grid" style={{ gridTemplateColumns: 'repeat(4, 1fr)', background: '#fff' }}>
                <div className="sw-form-cell" style={{ justifyContent: 'space-between' }}><span>Tổng chi phí:</span><span className="sw-val-red">{fmt(inv.tongSoTien)}</span></div>
                <div className="sw-form-cell" style={{ justifyContent: 'space-between' }}><span>BHYT:</span><span className="sw-val-red">{fmt(inv.soTienBaoHiemDaTra)}</span></div>
                <div className="sw-form-cell" style={{ justifyContent: 'space-between' }}><span>Miễn giảm dịch vụ:</span><span className="sw-val-red">{fmt(inv.soTienGiamGiaDichVu || inv.soTienGiamGia)}</span></div>
                <div className="sw-form-cell" style={{ justifyContent: 'space-between' }}><span>Bệnh nhân:</span><span className="sw-val-red">{fmt(inv.soTienBenhNhanDaTra)}</span></div>

                <div className="sw-form-cell" style={{ justifyContent: 'space-between' }}><span>Tạm ứng:</span><span className="sw-val-blue">{fmt(inv.soTienTamUng)}</span></div>
                <div className="sw-form-cell" style={{ justifyContent: 'space-between' }}><span>Đã thu:</span><span className="sw-val-blue">{fmt(inv.soTienDaThanhToan)}</span></div>
                <div className="sw-form-cell" style={{ justifyContent: 'space-between' }}><span>Hoàn trả:</span><span className="sw-val-red">{fmt(inv.soTienHoanTien)}</span></div>
                <div className="sw-form-cell" style={{ justifyContent: 'space-between' }}><span>Còn nợ:</span><span className="sw-val-red">{fmt(remain)}</span></div>
              </div>

              <div className="sw-form-grid" style={{ gridTemplateColumns: '1fr 1fr 1fr' }}>
                <div className="sw-form-cell"><span>Khoa phòng:</span><span className="sw-val-blue">{inf.khoa} {inf.phong ? `> ${inf.phong}` : ''}</span></div>
                <div className="sw-form-cell"><span>Đối tượng:</span><span className="sw-val-blue">{inf.doiTuong || 'Viện phí'}</span></div>
                <div className="sw-form-cell"><span>Trạng thái:</span><span className="sw-val-blue">{inf.trangThaiLuotKham || inv.trangThai}</span></div>

                <div className="sw-form-cell"><span>Ngày vào viện:</span><span className="sw-val-blue">{(inf.thoiDiemNhapVien || '').replace('T', ' ').slice(0, 16) || '—'}</span></div>
                <div className="sw-form-cell"><span>Ngày ra viện:</span><span className="sw-val-blue">{(inf.thoiDiemXuatVien || '').replace('T', ' ').slice(0, 16) || '—'}</span></div>
                <div className="sw-form-cell"><span>Mã hóa đơn:</span><span className="sw-val-blue">{inv.soHoaDon}</span></div>

                <div className="sw-form-cell"><span>Loại phiếu:</span><span className="sw-val-blue" style={{ marginLeft: 'auto' }}>Thu tiền</span></div>
                <div className="sw-form-cell"><span>Số tiền:</span><input className="sw-input" style={{ flex: 1 }} value={amount} onChange={(e) => setAmount(e.target.value)} /></div>
                <div className="sw-form-cell" style={{ justifyContent: 'space-between' }}><span>Số tiền thực thu:</span><span className="sw-val-red">{fmt(parseFloat(amount) || 0)}</span></div>

                <div className="sw-form-cell">
                  <span className="sw-form-label" style={{ marginBottom: 0 }}>Hình thức:</span>
                  <SwingSelect
                    style={{ flex: 1 }}
                    value={paymentMethod}
                    onChange={(v) => setPaymentMethod(v as 'TIEN_MAT' | 'CHUYEN_KHOAN' | 'THE')}
                    options={[
                      { value: 'TIEN_MAT', label: 'Tiền mặt' },
                      { value: 'CHUYEN_KHOAN', label: 'VNPay-QR (Chuyển khoản)' },
                      { value: 'THE', label: 'Thẻ ngân hàng' },
                    ]}
                  />
                </div>
                <div className="sw-form-cell"><span>Nội dung thu:</span><input className="sw-input" style={{ flex: 1 }} value={note} onChange={(e) => setNote(e.target.value)} /></div>
                <div className="sw-form-cell" style={{ justifyContent: 'flex-end', gap: 6 }}>
                  <button type="button" className="sw-btn sw-btn-blue" disabled={busy || remain <= 0} onClick={handlePayClick}>Thanh Toán (F2)</button>
                  <button type="button" className="sw-btn" disabled={busy || (inv.soTienDaThanhToan || 0) <= 0} onClick={handleRefund}><Undo2 size={12} /> Hoàn Tiền (F4)</button>
                  <button type="button" className="sw-btn" onClick={() => { setAmount(remain.toFixed(2)); setNote('Thu tiền tại quầy thu ngân'); }}><RotateCcw size={12} /> Lập Phiếu Mới (F3)</button>
                </div>
              </div>
            </div>
          )}
        </div>
      </div>

      {/* VNPay-QR Modal */}
      {qrPayment && (
        <div className="sw-print-backdrop">
          <div role="dialog" aria-modal="true" aria-labelledby="vnpay-qr-title" style={{ width: 380, maxWidth: '96vw', background: '#fff', border: '1px solid #999', borderRadius: 4, overflow: 'hidden' }}>
            <div className="sw-print-titlebar">
              <span id="vnpay-qr-title">Thanh toán VNPay-QR (mô phỏng)</span>
            </div>
            <div style={{ padding: 16, textAlign: 'center' }}>
              <div style={{ fontWeight: 700, color: '#1e3a8a' }}>{qrPayment.invoice.info?.tenBenhNhan} — {qrPayment.invoice.invoice.soHoaDon}</div>
              <div style={{ fontSize: 18, fontWeight: 700, color: '#b91c1c', marginBottom: 10 }}>{fmt(qrPayment.amount)}</div>
              {qrStatus === 'CHO_THANH_TOAN' && qrPayment.transaction && (
                <>
                  <QRCodeSVG value={qrPayment.transaction.payUrl} size={208} marginSize={4} level="M" title="Mã QR thanh toán VNPay" role="img" />
                  <div>
                    <a href={['localhost', '127.0.0.1', '[::1]'].includes(window.location.hostname)
                      ? qrPayment.transaction.localPayUrl : qrPayment.transaction.payUrl}
                    target="_blank" rel="noopener noreferrer">Mở trang thanh toán</a>
                  </div>
                  <p role="status">Đang chờ khách xác nhận thanh toán…</p>
                </>
              )}
              {!qrPayment.transaction && !qrError && <p role="status">Đang tạo mã VNPay-QR…</p>}
              {qrStatus === 'THANH_CONG' && <p role="status">VNPay-QR đã xác nhận. Mã giao dịch {qrPayment.transaction?.transactionNo}.</p>}
              {qrStatus === 'DA_HUY' && <p role="status">Khách đã hủy giao dịch.</p>}
              {qrStatus === 'HET_HAN' && <p role="status">Mã QR đã hết hạn. Vui lòng tạo mã mới.</p>}
              {qrError && <p role="alert" style={{ color: '#b91c1c' }}>{qrError}</p>}
              <div style={{ display: 'flex', gap: 8, justifyContent: 'center', marginTop: 12 }}>
                <button type="button" className="sw-btn" disabled={busy || (!qrPayment.transaction && !qrError)} onClick={() => setQrPayment(null)}>Đóng</button>
                {qrStatus === 'THANH_CONG' && <button type="button" className="sw-btn sw-btn-primary" disabled={busy} onClick={executePay}>Ghi nhận phiếu thu</button>}
              </div>
            </div>
          </div>
        </div>
      )}

      {/* 1:1 Print 01/KCCB */}
      {printSlip && (
        <SwingPrintDialog title={`Bảng Kê Chi Phí Khám Chữa Bệnh (01/KCCB) — ${printSlip.tenBenhNhan}`} onClose={() => setPrintSlip(null)}>
          <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 12, marginBottom: 8 }}>
            <div>
              <div>Bộ Y tế/Sở Y tế/Y tế ngành:</div>
              <div>Cơ sở khám, chữa bệnh: <strong>{session.facilityName}</strong></div>
              <div>Khoa: {printSlip.tenKhoa} · Mã khoa: {printSlip.maKhoa}</div>
            </div>
            <div style={{ textAlign: 'right' }}>
              <div><strong>Mẫu số: 01/KCCB</strong></div>
              <div>Mã số người bệnh: <strong>{printSlip.maBenhNhan}</strong></div>
              <div>Số khám bệnh: <strong>{printSlip.maPhi}</strong></div>
            </div>
          </div>
          <h2 style={{ textAlign: 'center', fontSize: 16, margin: '8px 0 10px' }}>BẢNG KÊ CHI PHÍ KHÁM BỆNH</h2>
          <div style={{ fontSize: 12.5, lineHeight: 1.55, marginBottom: 10 }}>
            <div>(1) Họ tên người bệnh: <strong>{printSlip.tenBenhNhan}</strong> &nbsp;&nbsp; Năm sinh: {printSlip.namSinh} &nbsp;&nbsp; Giới tính: {printSlip.gioiTinh}</div>
            <div>(2) Địa chỉ hiện tại: {printSlip.diaChi}</div>
            <div>(4) Mã thẻ BHYT: <strong>{printSlip.maBHYT || 'THU_PHI'}</strong> &nbsp;&nbsp; Mức hưởng: <strong>{printSlip.phanTramBHYT || '0%'}</strong></div>
            <div>(15) Chẩn đoán: <strong>{printSlip.maChanDoan} {printSlip.chanDoanDangChu}</strong></div>
          </div>
          <table className="sw-slip-table">
            <thead><tr><th>Nội dung</th><th>ĐVT</th><th>SL</th><th>Đơn giá BV</th><th>Thành tiền</th><th>Quỹ BHYT</th><th>Người bệnh trả</th></tr></thead>
            <tbody>
              {(printSlip.cacDongChiPhi || []).map((d, i) => (
                <tr key={i} style={{ fontWeight: d.dam ? 700 : 400 }}>
                  <td style={{ paddingLeft: (d.le || 0) * 12 + 6 }}>{d.noiDung}</td>
                  <td style={{ textAlign: 'center' }}>{d.donVi}</td>
                  <td style={{ textAlign: 'right' }}>{d.soLuong}</td>
                  <td style={{ textAlign: 'right' }}>{d.donGiaBenhVien}</td>
                  <td style={{ textAlign: 'right' }}>{d.tongBenhVien}</td>
                  <td style={{ textAlign: 'right' }}>{d.soTienQuyBHYTDaTra}</td>
                  <td style={{ textAlign: 'right' }}>{d.soTienTuChiTra}</td>
                </tr>
              ))}
              <tr style={{ fontWeight: 700 }}>
                <td colSpan={4}>Cộng</td><td style={{ textAlign: 'right' }}>{fmtNum(printSlip.tongSoTien)}</td>
                <td style={{ textAlign: 'right' }}>{fmtNum(printSlip.soTienBHYT)}</td><td style={{ textAlign: 'right' }}>{fmtNum(printSlip.soTienBenhNhan)}</td>
              </tr>
            </tbody>
          </table>
        </SwingPrintDialog>
      )}

      {/* 1:1 Print Phiếu Thu / Phiếu Thanh Toán */}
      {printReceipt && inv && inf && (
        <SwingPrintDialog title={`Phiếu Thanh Toán — ${inf.tenBenhNhan}`} onClose={() => setPrintReceipt(false)}>
          <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 10 }}>
            <div><strong>{session.facilityName}</strong><div>{inf.khoa} — {inf.phong}</div></div>
            <div style={{ textAlign: 'right' }}>PID: <strong>{inf.maBenhNhan}</strong><div>Hóa đơn: <strong>{inv.soHoaDon}</strong></div></div>
          </div>
          <h2 style={{ textAlign: 'center', fontSize: 17 }}>PHIẾU THANH TOÁN VIỆN PHÍ</h2>
          <div style={{ marginBottom: 10 }}>
            <div>- Họ tên người bệnh: <strong>{inf.tenBenhNhan}</strong> · NS: {inf.ngaySinh || '—'} · GT: {inf.gioiTinh}</div>
            <div>- Địa chỉ: {inf.diaChi || '—'}</div>
            <div>- Đối tượng: {inf.doiTuong || 'Viện phí'} · Chẩn đoán: {inf.chanDoan || '—'}</div>
          </div>
          <table className="sw-slip-table">
            <thead><tr><th>STT</th><th>Tên dịch vụ / Thuốc</th><th>SL</th><th>Đơn giá</th><th>Thành tiền</th><th>BHYT</th><th>Người bệnh</th></tr></thead>
            <tbody>
              {(inv.cacDong || []).map((d, i) => (
                <tr key={d.id}>
                  <td style={{ textAlign: 'center' }}>{i + 1}</td><td>{d.moTa}</td><td style={{ textAlign: 'right' }}>{d.soLuong}</td>
                  <td style={{ textAlign: 'right' }}>{fmtNum(d.donGia)}</td><td style={{ textAlign: 'right' }}>{fmtNum(d.thanhTienDong)}</td>
                  <td style={{ textAlign: 'right' }}>{fmtNum(d.soTienBaoHiem)}</td><td style={{ textAlign: 'right' }}>{fmtNum(d.soTienBenhNhan)}</td>
                </tr>
              ))}
              <tr style={{ fontWeight: 700 }}>
                <td colSpan={4}>Tổng Cộng</td><td style={{ textAlign: 'right' }}>{fmtNum(inv.tongSoTien)}</td>
                <td style={{ textAlign: 'right' }}>{fmtNum(inv.soTienBaoHiemDaTra)}</td><td style={{ textAlign: 'right' }}>{fmtNum(inv.soTienBenhNhanDaTra)}</td>
              </tr>
            </tbody>
          </table>
          <div style={{ display: 'flex', justifyContent: 'space-between', marginTop: 28, textAlign: 'center' }}>
            <div><strong>NGƯỜI NỘP TIỀN</strong><div style={{ marginTop: 42 }}>{inf.tenBenhNhan}</div></div>
            <div><strong>THU NGÂN</strong><div style={{ marginTop: 42 }}>{session.fullName}</div></div>
          </div>
        </SwingPrintDialog>
      )}
    </div>
  );
};
