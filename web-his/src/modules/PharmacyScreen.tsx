import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { PackageMinus, PackagePlus, Pill, RefreshCw, ScrollText, ShoppingCart } from 'lucide-react';
import { apiRequest } from '../lib/api';
import { getPrintFacility } from '../lib/printExport';
import { SwingPrintDialog } from '../components/SwingPrintDialog';

type Tab = 'RX' | 'STOCK' | 'TICKETS' | 'RETAIL' | 'IMPORT';
interface Option { id: number; ten: string }
interface Drug { id: number; ma: string; ten: string; donVi: string; hamLuong: string; donGiaVonMacDinh: number; donGiaMacDinh: number }
interface Rx { id: number; ma: string; trangThai: string; ngay: string | null; idKho: number | null; kho: string; tenBenhNhan: string; tenBacSi: string; maLuotKham: string; tongSoTien: number; daThanhToan: boolean; ghiChu: string }
interface Line { maMatHang: string; tenMatHang: string; donVi: string; lo: string; hanSuDung: string | null; soLuong: number; gia: number; soTien: number }
interface Stock { id: number; ma: string; ten: string; hoatChat: string; hamLuong: string; donVi: string; nhom: string; kho: string; lo: string; hanSuDung: string | null; soLuongTon: number }
interface Ticket { id: number; loai: string; ma: string; trangThai: string; ngay: string | null; kho: string; dichDen: string; loaiChiTiet: string; soTien: number }
interface Lot { id: number; ma: string; ten: string; donVi: string; lo: string; hanSuDung: string; soLuongTon: number; gia: number }
interface CartLine { lot: Lot; soLuong: string; huongDan: string }
interface ImportLine { itemId: number; soLo: string; hanSuDung: string; soLuong: string; donGiaVon: string; giaBan: string }

const API = '/api/his/inventory/pharmacy';
const fmt = (n: number) => `${Math.round(n || 0).toLocaleString('vi-VN')}đ`;
const ngayVn = (iso?: string | null) => (iso ? iso.slice(0, 10).split('-').reverse().join('/') : '');
const conNgay = (iso: string) => Math.floor((new Date(iso).getTime() - Date.now()) / 86400000);
const CAN_DATE = 90;
const TRANG_THAI_DON: Record<string, string> = { TAM: 'Lưu tạm', DA_DUYET: 'Đã duyệt', DA_XUAT_HET: 'Đã xuất hết', HUY: 'Đã hủy' };
const LOAI_PHIEU: Record<string, string> = { XUAT_DON_THUOC: 'Xuất theo đơn', XUAT_LE: 'Bán lẻ', XUAT_BAN_LE: 'Bán lẻ', CHUYEN_KHO: 'Chuyển kho', NHAP_NCC: 'Nhập nhà cung cấp', XUAT_HUY: 'Xuất hủy' };
const TRANG_THAI_PHIEU: Record<string, string> = { DA_XUAT: 'Đã xuất', DA_NHAN: 'Đã nhận', DA_NHAP: 'Đã nhập', HOAN_THANH: 'Hoàn thành', DA_HUY: 'Đã hủy', CHO_DUYET: 'Chờ duyệt' };
const dongMoi = (): ImportLine => ({ itemId: 0, soLo: '', hanSuDung: '', soLuong: '', donGiaVon: '', giaBan: '' });
const num: React.CSSProperties = { textAlign: 'right' };

const LinesTable: React.FC<{ lines: Line[] }> = ({ lines }) => (
  <table className="sw-table">
    <thead><tr><th>Mã</th><th>Tên thuốc</th><th>ĐVT</th><th>Số lô</th><th>Hạn dùng</th><th style={num}>Số lượng</th><th style={num}>Đơn giá</th><th style={num}>Thành tiền</th></tr></thead>
    <tbody>
      {lines.map((l, i) => (
        <tr key={i}><td>{l.maMatHang}</td><td><strong>{l.tenMatHang}</strong></td><td>{l.donVi}</td><td>{l.lo}</td><td>{ngayVn(l.hanSuDung)}</td><td style={num}>{l.soLuong}</td><td style={num}>{fmt(l.gia)}</td><td style={num}>{fmt(l.soTien)}</td></tr>
      ))}
      {lines.length === 0 && <tr><td colSpan={8}>Chọn một dòng ở trên để xem thuốc.</td></tr>}
    </tbody>
  </table>
);

/** Phiếu nhập, phiếu xuất kho: có bảng thuốc nên hộp in cho xuất cả Excel. */
const TicketPrint: React.FC<{ ticket: Ticket; lines: Line[]; onClose: () => void }> = ({ ticket, lines, onClose }) => {
  const nhap = ticket.loai === 'NHAP_KHO';
  const sign = (role: string) => (
    <div style={{ textAlign: 'center', width: '25%' }}><strong>{role}</strong><div style={{ fontStyle: 'italic' }}>(Ký, ghi rõ họ tên)</div><div style={{ height: 64 }}>&nbsp;</div></div>
  );
  return (
    <SwingPrintDialog title={`${nhap ? 'Phiếu nhập kho' : 'Phiếu xuất kho'} ${ticket.ma}`} onClose={onClose}>
      <strong style={{ textTransform: 'uppercase' }}>{getPrintFacility()}</strong>
      <h2 style={{ textAlign: 'center', fontSize: 18, margin: '14px 0 2px' }}>{nhap ? 'PHIẾU NHẬP KHO' : 'PHIẾU XUẤT KHO'}</h2>
      <div style={{ textAlign: 'center', fontStyle: 'italic', marginBottom: 12 }}>Số {ticket.ma}, ngày {ngayVn(ticket.ngay)}</div>
      <p>Kho: <strong>{ticket.kho}</strong>. {nhap ? 'Nguồn nhập' : 'Nơi nhận'}: <strong>{ticket.dichDen || '-'}</strong></p>
      <table className="sw-slip-table">
        <thead><tr><th>STT</th><th>Mã</th><th>Tên thuốc, vật tư</th><th>ĐVT</th><th>Số lô</th><th>Hạn dùng</th><th>Số lượng</th><th>Đơn giá</th><th>Thành tiền</th></tr></thead>
        <tbody>
          {lines.map((l, i) => (
            <tr key={i}><td style={{ textAlign: 'center' }}>{i + 1}</td><td>{l.maMatHang}</td><td>{l.tenMatHang}</td><td>{l.donVi}</td><td>{l.lo}</td><td>{ngayVn(l.hanSuDung)}</td><td style={num}>{l.soLuong}</td><td style={num}>{fmt(l.gia)}</td><td style={num}>{fmt(l.soTien)}</td></tr>
          ))}
          <tr style={{ fontWeight: 700 }}><td colSpan={8} style={num}>Tổng cộng</td><td style={num}>{fmt(lines.reduce((s, l) => s + l.soTien, 0))}</td></tr>
        </tbody>
      </table>
      <div style={{ display: 'flex', justifyContent: 'space-between', marginTop: 24 }}>
        {sign('NGƯỜI LẬP PHIẾU')}{sign(nhap ? 'NGƯỜI GIAO' : 'NGƯỜI NHẬN')}{sign('THỦ KHO')}{sign('PHỤ TRÁCH')}
      </div>
    </SwingPrintDialog>
  );
};

/** Nhà thuốc: cấp phát đơn, tồn kho theo lô, phiếu nhập xuất, bán lẻ và nhập hàng nhà cung cấp. */
export const PharmacyScreen: React.FC = () => {
  const [tab, setTab] = useState<Tab>('RX');
  const [notice, setNotice] = useState<{ type: 'ok' | 'err'; text: string } | null>(null);
  const [busy, setBusy] = useState(false);
  const [kw, setKw] = useState('');
  const [warehouses, setWarehouses] = useState<Option[]>([]);
  const [suppliers, setSuppliers] = useState<Option[]>([]);
  const [drugs, setDrugs] = useState<Drug[]>([]);
  const [warehouseId, setWarehouseId] = useState(0);
  const [rx, setRx] = useState<Rx[]>([]);
  const [stock, setStock] = useState<Stock[]>([]);
  const [tickets, setTickets] = useState<Ticket[]>([]);
  const [lots, setLots] = useState<Lot[]>([]);
  const [selected, setSelected] = useState<{ type: string; id: number } | null>(null);
  const [lines, setLines] = useState<Line[]>([]);
  const [printing, setPrinting] = useState(false);
  const [cart, setCart] = useState<CartLine[]>([]);
  const [customer, setCustomer] = useState({ name: '', phone: '' });
  const [supplierId, setSupplierId] = useState(0);
  const [soHoaDon, setSoHoaDon] = useState('');
  const [imports, setImports] = useState<ImportLine[]>([dongMoi()]);

  const fail = (e: unknown) => setNotice({ type: 'err', text: (e as Error).message });

  useEffect(() => {
    apiRequest<{ warehouses: Option[]; suppliers: Option[]; drugs: Drug[] }>(`${API}/init`)
      .then((r) => { setWarehouses(r.warehouses); setSuppliers(r.suppliers); setDrugs(r.drugs); setWarehouseId(r.warehouses[0]?.id || 0); })
      .catch(fail);
  }, []);

  const load = useCallback(async () => {
    try {
      if (tab === 'RX') setRx((await apiRequest<{ items: Rx[] }>(`${API}/prescriptions`)).items);
      if (tab === 'STOCK') setStock((await apiRequest<{ items: Stock[] }>(`${API}/catalog`)).items);
      if (tab === 'TICKETS') setTickets((await apiRequest<{ items: Ticket[] }>(`${API}/tickets`)).items);
      if (tab === 'RETAIL' && warehouseId > 0) setLots(await apiRequest<Lot[]>(`${API}/lots?warehouseId=${warehouseId}`));
    } catch (e) { fail(e); }
  }, [tab, warehouseId]);
  useEffect(() => { load(); }, [load]);

  const openTab = (t: Tab) => { setTab(t); setSelected(null); setLines([]); setKw(''); setNotice(null); };
  const openLines = async (type: string, id: number) => {
    setSelected({ type, id });
    try { setLines(await apiRequest<Line[]>(`${API}/tickets/${type}/${id}`)); } catch (e) { setLines([]); fail(e); }
  };
  const run = async (fn: () => Promise<string>) => {
    setBusy(true);
    try { const text = await fn(); await load(); setNotice({ type: 'ok', text }); } catch (e) { fail(e); } finally { setBusy(false); }
  };

  const match = useCallback((...s: (string | null)[]) => s.join(' ').toLowerCase().includes(kw.trim().toLowerCase()), [kw]);
  const rxView = useMemo(() => rx.filter((r) => match(r.ma, r.tenBenhNhan, r.tenBacSi, r.maLuotKham)), [rx, match]);
  const stockView = useMemo(() => stock.filter((s) => match(s.ma, s.ten, s.hoatChat, s.lo, s.nhom)), [stock, match]);
  const ticketView = useMemo(() => tickets.filter((t) => match(t.ma, t.kho, t.loaiChiTiet, t.dichDen)), [tickets, match]);
  const lotView = useMemo(() => lots.filter((l) => match(l.ma, l.ten, l.lo)).slice(0, 200), [lots, match]);
  const canDate = stock.filter((s) => s.soLuongTon > 0 && s.hanSuDung && conNgay(s.hanSuDung) <= CAN_DATE).length;
  const ticket = tab === 'TICKETS' ? tickets.find((t) => t.id === selected?.id && t.loai === selected?.type) : undefined;
  const current = selected?.type === 'DON_THUOC' ? rx.find((r) => r.id === selected.id) : undefined;

  const dispense = (r: Rx) => {
    if (!window.confirm(`Cấp phát đơn ${r.ma} cho ${r.tenBenhNhan}?\nHãy đối chiếu tên bệnh nhân và từng thuốc trước khi giao.${r.ghiChu ? `\n\nGHI CHÚ TRÊN ĐƠN: ${r.ghiChu}` : ''}`)) return;
    run(async () => {
      const res = await apiRequest<{ issueCode: string }>(`${API}/prescriptions/${r.id}/dispense`, { method: 'POST' });
      setSelected(null); setLines([]);
      return `Đã cấp phát, phiếu xuất ${res.issueCode}.`;
    });
  };

  const cartTotal = cart.reduce((s, c) => s + c.lot.gia * (Number(c.soLuong) || 0), 0);
  const cartValid = cart.length > 0 && cart.every((c) => Number(c.soLuong) > 0 && Number(c.soLuong) <= c.lot.soLuongTon);
  const sell = () => run(async () => {
    const res = await apiRequest<{ ticketCode: string }>(`${API}/retail`, {
      method: 'POST',
      body: JSON.stringify({ warehouseId, customerName: customer.name, customerPhone: customer.phone, customerAddress: '', note: '', lines: cart.map((c) => ({ lotId: c.lot.id, soLuong: Number(c.soLuong), huongDan: c.huongDan })) }),
    });
    setCart([]); setCustomer({ name: '', phone: '' });
    return `Đã xuất bán, phiếu ${res.ticketCode}.`;
  });

  const setLine = (i: number, patch: Partial<ImportLine>) => setImports((ls) => ls.map((l, k) => (k === i ? { ...l, ...patch } : l)));
  const importValid = warehouseId > 0 && supplierId > 0 && imports.every((l) => l.itemId > 0 && l.soLo.trim() && l.hanSuDung && Number(l.soLuong) > 0 && Number(l.donGiaVon) >= 0 && l.donGiaVon !== '');
  const receive = () => run(async () => {
    const res = await apiRequest<{ receiptCode: string }>(`${API}/supplier-import`, {
      method: 'POST',
      body: JSON.stringify({
        warehouseId, supplierId, soHoaDon, nguoiGiaoHang: '', ghiChu: '',
        lines: imports.map((l) => {
          const d = drugs.find((x) => x.id === l.itemId)!;
          return { itemId: d.id, maMatHang: d.ma, tenMatHang: d.ten, donVi: d.donVi, soLo: l.soLo.trim(), hanSuDung: l.hanSuDung, soLuong: Number(l.soLuong), donGiaVon: Number(l.donGiaVon), giaBan: Number(l.giaBan) || 0 };
        }),
      }),
    });
    setImports([dongMoi()]); setSoHoaDon('');
    return `Đã nhập kho, phiếu ${res.receiptCode}.`;
  });

  const tabs: { key: Tab; label: string; icon: React.ReactNode }[] = [
    { key: 'RX', label: 'Đơn Chờ Cấp', icon: <Pill size={20} color="#1d6ec2" /> },
    { key: 'STOCK', label: 'Tồn Kho', icon: <ScrollText size={20} color="#0d9488" /> },
    { key: 'TICKETS', label: 'Phiếu Kho', icon: <PackageMinus size={20} color="#d97706" /> },
    { key: 'RETAIL', label: 'Bán Lẻ', icon: <ShoppingCart size={20} color="#16a34a" /> },
    { key: 'IMPORT', label: 'Nhập Hàng', icon: <PackagePlus size={20} color="#7c3aed" /> },
  ];
  const warehouseSelect = (
    <select className="sw-select" aria-label="Kho" value={warehouseId} onChange={(e) => { setWarehouseId(Number(e.target.value)); setCart([]); }}>
      {warehouses.length === 0 && <option value={0}>Chưa được giao kho nào</option>}
      {warehouses.map((w) => <option key={w.id} value={w.id}>{w.ten}</option>)}
    </select>
  );

  return (
    <div style={{ display: 'flex', flexDirection: 'column', height: '100%', minHeight: 0 }}>
      <div className="sw-ribbon">
        {tabs.map((t) => <button key={t.key} type="button" aria-pressed={tab === t.key} className={`sw-ribbon-btn ${tab === t.key ? 'active' : ''}`} style={tab === t.key ? { background: '#dbeafe' } : undefined} onClick={() => openTab(t.key)}>{t.icon}<span>{t.label}</span></button>)}
        <div className="sw-ribbon-sep" />
        <button type="button" className="sw-ribbon-btn" onClick={load}><RefreshCw size={20} color="#0284c7" /><span>Làm Mới</span></button>
      </div>
      {notice && <div className={`sw-notice ${notice.type}`}>{notice.text}</div>}
      <div style={{ display: 'flex', gap: 8, padding: 8, background: '#f8fafc', borderBottom: '1px solid #cbd5e1', alignItems: 'center' }}>
        {(tab === 'RETAIL' || tab === 'IMPORT') && warehouseSelect}
        {tab !== 'IMPORT' && <input className="sw-input" style={{ flex: 1, maxWidth: 420 }} placeholder={tab === 'RX' ? 'Tìm bệnh nhân, bác sĩ, mã đơn' : 'Tìm mã, tên thuốc, số lô'} value={kw} onChange={(e) => setKw(e.target.value)} />}
        {tab === 'STOCK' && canDate > 0 && <span style={{ color: '#b91c1c', fontWeight: 600 }}>{canDate} lô hết hạn hoặc còn dưới {CAN_DATE} ngày</span>}
      </div>

      {tab === 'RX' && (
        <>
          <div className="sw-table-wrap" style={{ flex: 1 }}>
            <table className="sw-table">
              <thead><tr><th>Đơn</th><th>Ngày kê</th><th>Bệnh nhân</th><th>Lượt khám</th><th>Bác sĩ</th><th>Kho</th><th style={num}>Tiền thuốc</th><th>Viện phí</th><th>Trạng thái</th></tr></thead>
              <tbody>
                {rxView.map((r) => (
                  <tr key={r.id} className={selected?.id === r.id ? 'active' : ''} style={{ cursor: 'pointer', background: selected?.id === r.id ? '#dbeafe' : undefined }} onClick={() => openLines('DON_THUOC', r.id)}>
                    <td>{r.ma}</td><td>{ngayVn(r.ngay)}</td><td><strong>{r.tenBenhNhan}</strong>{r.ghiChu && <span title={r.ghiChu} style={{ marginLeft: 6, color: '#b91c1c', fontWeight: 700 }}>Có ghi chú</span>}</td><td>{r.maLuotKham}</td><td>{r.tenBacSi}</td><td>{r.kho}</td><td style={num}>{fmt(r.tongSoTien)}</td>
                    <td style={{ color: r.daThanhToan ? '#15803d' : '#b91c1c' }}>{r.daThanhToan ? 'Đã thu' : 'Chưa thu'}</td><td>{TRANG_THAI_DON[r.trangThai] || r.trangThai}</td>
                  </tr>
                ))}
                {rxView.length === 0 && <tr><td colSpan={9}>Không có đơn nào chờ cấp trong 30 ngày qua.</td></tr>}
              </tbody>
            </table>
          </div>
          <div style={{ flex: 1, minHeight: 0, display: 'flex', flexDirection: 'column', borderTop: '2px solid #cbd5e1' }}>
            <div style={{ display: 'flex', gap: 12, alignItems: 'center', padding: 6 }}>
              <strong style={{ flex: 1 }}>{current ? `${current.ma} · ${current.tenBenhNhan}` : 'Chi tiết đơn'}</strong>
              {current && !current.daThanhToan && <span style={{ color: '#b91c1c' }}>Chưa thanh toán, mời bệnh nhân qua thu ngân.</span>}
              <button type="button" className="sw-btn sw-btn-green" disabled={busy || !current?.daThanhToan || current.trangThai !== 'DA_DUYET' || lines.length === 0} onClick={() => current && dispense(current)}>Cấp phát</button>
            </div>
            {current?.ghiChu && (
              <div role="alert" style={{ background: '#fee2e2', borderTop: '2px solid #b91c1c', color: '#7f1d1d', padding: '5px 10px', fontSize: 12.5, fontWeight: 600 }}>
                Ghi chú trên đơn: {current.ghiChu}
              </div>
            )}
            <div className="sw-table-wrap"><LinesTable lines={lines} /></div>
          </div>
        </>
      )}

      {tab === 'STOCK' && (
        <div className="sw-table-wrap">
          <table className="sw-table">
            <thead><tr><th>Mã</th><th>Tên thuốc</th><th>Hoạt chất</th><th>Hàm lượng</th><th>ĐVT</th><th>Kho</th><th>Số lô</th><th>Hạn dùng</th><th style={num}>Tồn</th></tr></thead>
            <tbody>
              {stockView.slice(0, 500).map((s, i) => {
                const con = s.hanSuDung ? conNgay(s.hanSuDung) : null;
                return (
                  <tr key={`${s.id}-${s.lo}-${i}`}>
                    <td>{s.ma}</td><td><strong>{s.ten}</strong></td><td>{s.hoatChat}</td><td>{s.hamLuong}</td><td>{s.donVi}</td><td>{s.kho}</td><td>{s.lo}</td>
                    <td style={{ color: con !== null && con <= CAN_DATE ? '#b91c1c' : undefined }}>{ngayVn(s.hanSuDung)}{con !== null && con < 0 ? ' (hết hạn)' : con !== null && con <= CAN_DATE ? ` (còn ${con} ngày)` : ''}</td>
                    <td style={{ ...num, color: s.soLuongTon <= 0 ? '#b91c1c' : undefined }}>{s.soLuongTon}</td>
                  </tr>
                );
              })}
            </tbody>
          </table>
          {stockView.length > 500 && <p style={{ padding: 8 }}>Đang hiện 500/{stockView.length} dòng, hãy tìm để thu hẹp.</p>}
        </div>
      )}

      {tab === 'TICKETS' && (
        <>
          <div className="sw-table-wrap" style={{ flex: 1 }}>
            <table className="sw-table">
              <thead><tr><th>Mã phiếu</th><th>Loại</th><th>Ngày</th><th>Kho</th><th>Đối tác / nơi nhận</th><th style={num}>Số tiền</th><th>Trạng thái</th></tr></thead>
              <tbody>
                {ticketView.map((t) => (
                  <tr key={`${t.loai}-${t.id}`} style={{ cursor: 'pointer', background: selected?.id === t.id && selected.type === t.loai ? '#dbeafe' : undefined }} onClick={() => openLines(t.loai, t.id)}>
                    <td><strong>{t.ma}</strong></td><td>{LOAI_PHIEU[t.loaiChiTiet] || t.loaiChiTiet || (t.loai === 'NHAP_KHO' ? 'Nhập kho' : 'Xuất kho')}</td><td>{ngayVn(t.ngay)}</td><td>{t.kho}</td><td>{t.dichDen}</td><td style={num}>{fmt(t.soTien)}</td><td>{TRANG_THAI_PHIEU[t.trangThai] || t.trangThai}</td>
                  </tr>
                ))}
                {ticketView.length === 0 && <tr><td colSpan={7}>Không có phiếu nào trong 30 ngày qua.</td></tr>}
              </tbody>
            </table>
          </div>
          <div style={{ flex: 1, minHeight: 0, display: 'flex', flexDirection: 'column', borderTop: '2px solid #cbd5e1' }}>
            <div style={{ display: 'flex', alignItems: 'center', padding: 6 }}>
              <strong style={{ flex: 1 }}>{ticket ? ticket.ma : 'Chi tiết phiếu'}</strong>
              <button type="button" className="sw-btn" disabled={!ticket || lines.length === 0} onClick={() => setPrinting(true)}>In phiếu</button>
            </div>
            <div className="sw-table-wrap"><LinesTable lines={lines} /></div>
          </div>
          {printing && ticket && <TicketPrint ticket={ticket} lines={lines} onClose={() => setPrinting(false)} />}
        </>
      )}

      {tab === 'RETAIL' && (
        <div style={{ flex: 1, minHeight: 0, display: 'grid', gridTemplateColumns: '1fr 1fr' }}>
          <div className="sw-table-wrap">
            <table className="sw-table">
              <thead><tr><th>Tên thuốc</th><th>Số lô</th><th>Hạn dùng</th><th style={num}>Tồn</th><th style={num}>Giá</th><th /></tr></thead>
              <tbody>
                {lotView.map((l) => (
                  <tr key={l.id}>
                    <td><strong>{l.ten}</strong> {l.ma}</td><td>{l.lo}</td><td>{ngayVn(l.hanSuDung)}</td><td style={num}>{l.soLuongTon} {l.donVi}</td><td style={num}>{fmt(l.gia)}</td>
                    <td><button type="button" className="sw-btn" disabled={cart.some((c) => c.lot.id === l.id)} onClick={() => setCart([...cart, { lot: l, soLuong: '1', huongDan: '' }])}>Thêm</button></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <div style={{ padding: 10, borderLeft: '1px solid #cbd5e1', overflow: 'auto' }}>
            <div style={{ display: 'flex', gap: 8, marginBottom: 8 }}>
              <input className="sw-input" style={{ flex: 1 }} placeholder="Tên khách" value={customer.name} onChange={(e) => setCustomer({ ...customer, name: e.target.value })} />
              <input className="sw-input" placeholder="Điện thoại" value={customer.phone} onChange={(e) => setCustomer({ ...customer, phone: e.target.value })} />
            </div>
            <table className="sw-table">
              <thead><tr><th>Thuốc</th><th>Số lượng</th><th>Hướng dẫn</th><th style={num}>Tiền</th><th /></tr></thead>
              <tbody>
                {cart.map((c, i) => (
                  <tr key={c.lot.id}>
                    <td>{c.lot.ten}<div style={{ color: '#64748b' }}>Lô {c.lot.lo}</div></td>
                    <td><input type="number" min={1} max={c.lot.soLuongTon} className="sw-input" aria-label={`Số lượng ${c.lot.ten}`} style={{ width: 70 }} value={c.soLuong} onChange={(e) => setCart(cart.map((x, k) => (k === i ? { ...x, soLuong: e.target.value } : x)))} /></td>
                    <td><input className="sw-input" aria-label={`Hướng dẫn ${c.lot.ten}`} value={c.huongDan} onChange={(e) => setCart(cart.map((x, k) => (k === i ? { ...x, huongDan: e.target.value } : x)))} /></td>
                    <td style={num}>{fmt(c.lot.gia * (Number(c.soLuong) || 0))}</td>
                    <td><button type="button" className="sw-btn" onClick={() => setCart(cart.filter((_, k) => k !== i))}>Bỏ</button></td>
                  </tr>
                ))}
                {cart.length === 0 && <tr><td colSpan={5}>Chọn thuốc ở bảng bên trái.</td></tr>}
              </tbody>
            </table>
            <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 12, alignItems: 'center', marginTop: 10 }}>
              <strong>Tổng {fmt(cartTotal)}</strong>
              <button type="button" className="sw-btn sw-btn-primary" disabled={busy || !cartValid} onClick={sell}>Xuất bán</button>
            </div>
          </div>
        </div>
      )}

      {tab === 'IMPORT' && (
        <div style={{ padding: 10, overflow: 'auto' }}>
          <div style={{ display: 'flex', gap: 8, marginBottom: 8 }}>
            <select className="sw-select" aria-label="Nhà cung cấp" value={supplierId} onChange={(e) => setSupplierId(Number(e.target.value))}>
              <option value={0}>Chọn nhà cung cấp</option>
              {suppliers.map((s) => <option key={s.id} value={s.id}>{s.ten}</option>)}
            </select>
            <input className="sw-input" placeholder="Số hóa đơn" value={soHoaDon} onChange={(e) => setSoHoaDon(e.target.value)} />
          </div>
          <table className="sw-table">
            <thead><tr><th>Thuốc</th><th>Số lô</th><th>Hạn dùng</th><th>Số lượng</th><th>Giá nhập</th><th>Giá bán</th><th /></tr></thead>
            <tbody>
              {imports.map((l, i) => (
                <tr key={i}>
                  <td>
                    <select className="sw-select" style={{ width: 260 }} aria-label="Thuốc" value={l.itemId} onChange={(e) => { const d = drugs.find((x) => x.id === Number(e.target.value)); setLine(i, { itemId: Number(e.target.value), donGiaVon: String(d?.donGiaVonMacDinh || ''), giaBan: String(d?.donGiaMacDinh || '') }); }}>
                      <option value={0}>Chọn thuốc</option>
                      {drugs.map((d) => <option key={d.id} value={d.id}>{d.ten} {d.hamLuong} ({d.donVi})</option>)}
                    </select>
                  </td>
                  <td><input className="sw-input" aria-label="Số lô" style={{ width: 120 }} value={l.soLo} onChange={(e) => setLine(i, { soLo: e.target.value })} /></td>
                  <td><input type="date" className="sw-input" aria-label="Hạn dùng" value={l.hanSuDung} onChange={(e) => setLine(i, { hanSuDung: e.target.value })} /></td>
                  <td><input type="number" min={1} className="sw-input" aria-label="Số lượng" style={{ width: 90 }} value={l.soLuong} onChange={(e) => setLine(i, { soLuong: e.target.value })} /></td>
                  <td><input type="number" min={0} className="sw-input" aria-label="Giá nhập" style={{ width: 110 }} value={l.donGiaVon} onChange={(e) => setLine(i, { donGiaVon: e.target.value })} /></td>
                  <td><input type="number" min={0} className="sw-input" aria-label="Giá bán" style={{ width: 110 }} value={l.giaBan} onChange={(e) => setLine(i, { giaBan: e.target.value })} /></td>
                  <td><button type="button" className="sw-btn" disabled={imports.length === 1} onClick={() => setImports(imports.filter((_, k) => k !== i))}>Bỏ</button></td>
                </tr>
              ))}
            </tbody>
          </table>
          <div style={{ display: 'flex', gap: 8, marginTop: 10 }}>
            <button type="button" className="sw-btn" onClick={() => setImports([...imports, dongMoi()])}>Thêm dòng</button>
            <button type="button" className="sw-btn sw-btn-primary" disabled={busy || !importValid} onClick={receive}>Nhập kho</button>
          </div>
        </div>
      )}
    </div>
  );
};
