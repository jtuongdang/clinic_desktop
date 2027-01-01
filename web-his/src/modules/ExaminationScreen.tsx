import React, { useCallback, useEffect, useRef, useState } from 'react';
import { BedDouble, CheckCircle2, Lock, Play, Plus, Printer, RefreshCw, Save, Search, Trash2 } from 'lucide-react';
import { ApiRequestError, apiRequest, isAiImage, withAuthToken } from '../lib/api';
import type { HisSession } from '../types/auth';
import { ExamPrintTemplates, type ExamPrintDocType } from '../components/ExamPrintTemplates';
import { InpatientBedModal } from '../components/InpatientBedModal';
import { QueueContextMenu, type ContextQueuePatient } from '../components/QueueContextMenu';
import { SwingPager } from '../components/SwingPager';
import { QueueStatusBadge, QueueSttCell } from '../components/QueueStatusCell';
import { SwingSelect } from '../components/SwingSelect';

type ExamTab = 'INFO' | 'CLINICAL' | 'LAB' | 'CDHA' | 'RX' | 'DISPOSITION' | 'EMR';

interface QueueItem {
  idLuotKham: number; maBenhNhan: string; hoTen: string; soThuTuHienThi: string;
  trangThaiLuotKham: string; loaiBenTra: string; tenPhongKham: string; lyDo: string;
  ngaySinh?: string; maGioiTinh?: string;
}

interface VisitDetail {
  visit: {
    id: number; maLuotKham: string; maBenhNhan: string; hoTen: string; ngaySinh: string; gioiTinh: string;
    sdt: string; diaChi: string; tenPhong: string; tenKhoa: string; doiTuongKham: string; trangThai: string;
    lyDoKham: string; quaTrinhBenhLy: string; tienSuBanThan: string; tienSuGiaDinh: string;
    khamToanThan: string; khamBoPhan: string; tomTatBenhAn: string; huongDieuTri: string;
    loiDanBacSi: string; huongXuTri: string; ngayHenTaiKham: string; ketQuaDieuTri?: string;
    emrLocked?: boolean; emrSignature?: string; emrLockedAt?: string; thoiGianTiepNhan?: string; tenBacSi?: string;
  };
  diagnoses: { id: number; icdId: number | null; icdCode: string; icdName: string; text: string; primary: boolean }[];
  vitals: Record<string, string>;
  orders: {
    id: number; maDichVu: string; tenDichVu: string; loaiDichVu: string; soLuong: number;
    thanhTien: number; trangThai: string; ghiChu: string; ketQua: string;
    ketLuan?: string; bacSiThucHien?: string; thoiGianTraKetQua?: string; imageUrls?: string[];
  }[];
  /** Gom từ tiền sử và mọi lượt khám trước, kể cả khoa khác. */
  allergies: string[];
  prescriptions: {
    id: number; trangThai: string; ghiChu: string; loiDan: string;
    lines: { id: number; maItem: number; tenThuoc: string; donVi: string; soLuongKe: number; duongDung: string; sang: number; trua: number; chieu: number; toi: number; soNgay: number; huongDan: string; donGiaKe: number }[];
  }[];
}

interface ClsSvc { id: number; code: string; name: string; type: string; group: string; price: number; }
interface MedOpt { id: number; maItem: string; tenItem: string; hoatChat: string; hamLuong: string; donViCoBan: string; quyCach: string; duongDung: string; giaBan: number; tonKho: number; }

const ROUTES = ['Uống', 'Tiêm tĩnh mạch', 'Tiêm bắp', 'Bôi ngoài da', 'Nhỏ mắt', 'Nhỏ mũi', 'Xịt', 'Đặt'];
const KET_QUA_DT = ['Khỏi', 'Đỡ, giảm', 'Không thay đổi', 'Nặng hơn', 'Tử vong'];
const today = () => new Date().toISOString().slice(0, 10);
const daysAgo = (n: number) => { const d = new Date(); d.setDate(d.getDate() - n); return d.toISOString().slice(0, 10); };
const fmt = (n?: number) => `${Math.round(n || 0).toLocaleString('vi-VN')}đ`;

/** Ô dị ứng được lưu chung trong "Tiền sử bản thân"; tách ra để không lặp lại sau mỗi lần lưu. */
const ALLERGY_NOTE = /\s*\[Dị ứng: ([^\]]*)\]/g;
function splitAllergy(history: string): { history: string; allergy: string } {
  const found = [...new Set([...history.matchAll(ALLERGY_NOTE)].map((m) => m[1].trim()).filter(Boolean))];
  return { history: history.replace(ALLERGY_NOTE, '').trim(), allergy: found.join(', ') };
}

/** 100% Java Swing Replica of KhamBenhManHinh (6 tabs: Thông tin BN, Khám Bệnh, Xét Nghiệm, CĐHA, Thuốc, Xử Trí) */
export const ExaminationScreen: React.FC<{ session: HisSession }> = ({ session }) => {
  const [from, setFrom] = useState(daysAgo(7));
  const [to, setTo] = useState(today());
  const [status, setStatus] = useState('ALL');
  const [kw, setKw] = useState('');
  const [queue, setQueue] = useState<QueueItem[]>([]);
  const [detail, setDetail] = useState<VisitDetail | null>(null);
  const [tab, setTab] = useState<ExamTab>('CLINICAL');
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState<{ type: 'ok' | 'err'; text: string } | null>(null);

  // Clinical fields matching KhamBenhLamSangThe + KhamBenhXuTriThe
  const [capSoMoi, setCapSoMoi] = useState(false);
  const [coDiUng, setCoDiUng] = useState(false);
  const [diUngText, setDiUngText] = useState('');
  const [quaTrinh, setQuaTrinh] = useState('');
  const [tienSu, setTienSu] = useState('');
  const [tienSuGd, setTienSuGd] = useState('');
  const [khamToanThan, setKhamToanThan] = useState('');
  const [khamBoPhan, setKhamBoPhan] = useState('');
  const [tomTat, setTomTat] = useState('');
  const [huongDieuTri, setHuongDieuTri] = useState('');
  const [loiDan, setLoiDan] = useState('');
  const [ketQuaDt, setKetQuaDt] = useState('Đỡ, giảm');
  const [huongXuTri, setHuongXuTri] = useState('CHO_VE_TOA');
  const [soNgayTaiKham, setSoNgayTaiKham] = useState('');
  const [ngayTaiKham, setNgayTaiKham] = useState('');
  const [treatmentDepartments, setTreatmentDepartments] = useState<{ id: number; tenKhoa: string }[]>([]);
  const [destinationDepartment, setDestinationDepartment] = useState('');
  const [referralDestination, setReferralDestination] = useState('');
  const [referralReason, setReferralReason] = useState('');
  useEffect(() => {
    apiRequest<{ id: number; tenKhoa: string }[]>('/api/his/examination/catalog/treatment-departments')
      .then(setTreatmentDepartments).catch(() => {});
  }, []);

  // ICD-10
  const [icdKw, setIcdKw] = useState('');
  const [icdList, setIcdList] = useState<{ id: number; code: string; name: string }[]>([]);
  const [priIcdId, setPriIcdId] = useState<number | null>(null);
  const [priIcdCode, setPriIcdCode] = useState('');
  const [priDiag, setPriDiag] = useState('');
  const [secDiag, setSecDiag] = useState('');

  // 9 Vitals + Auto BMI
  const [vPulse, setVPulse] = useState('');
  const [vTemp, setVTemp] = useState('');
  const [vSys, setVSys] = useState('');
  const [vDia, setVDia] = useState('');
  const [vResp, setVResp] = useState('');
  const [vSpo2, setVSpo2] = useState('');
  const [vWeight, setVWeight] = useState('');
  const [vHeight, setVHeight] = useState('');
  const vBmi = (() => {
    const w = parseFloat(vWeight), h = parseFloat(vHeight);
    return w > 0 && h > 0 ? (w / Math.pow(h / 100, 2)).toFixed(1) : '';
  })();

  // CLS & Rx
  const [clsKw, setClsKw] = useState('');
  const [rxWarning, setRxWarning] = useState('');
  const [clsNote, setClsNote] = useState('');
  const [clsRooms, setClsRooms] = useState<{ id: number; tenPhong: string; tenKhoa: string }[]>([]);
  // '' = phòng đã dùng gần nhất cho dịch vụ (máy chủ chọn), '0' = tại khoa khám, còn lại là mã phòng.
  const [clsRoom, setClsRoom] = useState<Record<string, string>>({});
  const [clsCatalog, setClsCatalog] = useState<ClsSvc[]>([]);
  const [medKw, setMedKw] = useState('');
  const [medList, setMedList] = useState<MedOpt[]>([]);
  const [pickedMed, setPickedMed] = useState<MedOpt | null>(null);
  const [rxRoute, setRxRoute] = useState('Uống');
  const [rxSang, setRxSang] = useState('1');
  const [rxTrua, setRxTrua] = useState('0');
  const [rxChieu, setRxChieu] = useState('1');
  const [rxToi, setRxToi] = useState('0');
  const [rxDays, setRxDays] = useState('5');
  const [rxQty, setRxQty] = useState('10');
  const [rxGuide, setRxGuide] = useState('Uống sau ăn');
  const [draftRx, setDraftRx] = useState<{ med: MedOpt; route: string; sang: number; trua: number; chieu: number; toi: number; soNgay: number; qty: number; huongDan: string }[]>([]);
  const [printDoc, setPrintDoc] = useState<ExamPrintDocType | null>(null);
  const [printRxIdx, setPrintRxIdx] = useState<number>(0);
  const [bedModalOpen, setBedModalOpen] = useState(false);
  const [printMenuOpen, setPrintMenuOpen] = useState(false);
  const printMenuRef = useRef<HTMLDivElement | null>(null);
  const [ctxMenu, setCtxMenu] = useState<{ x: number; y: number; patient: ContextQueuePatient } | null>(null);
  const [pickedCdhaOrderId, setPickedCdhaOrderId] = useState<number | null>(null);
  const [zoomImgUrl, setZoomImgUrl] = useState<string | null>(null);
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState(50);
  const [total, setTotal] = useState(0);
  useEffect(() => {
    setDestinationDepartment(''); setReferralDestination(''); setReferralReason('');
  }, [detail?.visit.id]);

  const loadQueue = useCallback(async () => {
    const q = new URLSearchParams({ from, to, status, keyword: kw, page: String(page), pageSize: String(pageSize) });
    const res = await apiRequest<{ items: QueueItem[]; total: number }>(`/api/his/examination/queue?${q.toString()}`);
    const list = res.items || [];
    setQueue(list);
    setTotal(res.total || 0);
    if (!detail && list[0]) {
      apiRequest<VisitDetail>(`/api/his/examination/visits/${list[0].idLuotKham}`).then(hydrate).catch(() => {});
    }
  }, [from, to, status, kw, page, pageSize]);

  useEffect(() => { loadQueue().catch(() => {}); }, [loadQueue]);

  const hydrate = (d: VisitDetail) => {
    setDetail(d);
    const v = d.visit;
    setQuaTrinh(v.quaTrinhBenhLy || '');
    const split = splitAllergy(v.tienSuBanThan || '');
    setTienSu(split.history);
    setDiUngText(split.allergy);
    setCoDiUng(!!split.allergy);
    setTienSuGd(v.tienSuGiaDinh || '');
    setKhamToanThan(v.khamToanThan || '');
    setKhamBoPhan(v.khamBoPhan || '');
    setTomTat(v.tomTatBenhAn || '');
    setHuongDieuTri(v.huongDieuTri || '');
    setLoiDan(v.loiDanBacSi || '');
    setHuongXuTri(v.huongXuTri || 'CHO_VE_TOA');
    setNgayTaiKham(v.ngayHenTaiKham || '');
    setKetQuaDt(KET_QUA_DT[['KHOI', 'DO_GIAM', 'KHONG_THAY_DOI', 'NANG_HON', 'TU_VONG'].indexOf(v.ketQuaDieuTri || 'DO_GIAM')] || 'Đỡ, giảm');
    const p = d.diagnoses.find((x) => x.primary) || d.diagnoses[0];
    const s = d.diagnoses.find((x) => !x.primary);
    setPriIcdId(p?.icdId ?? null);
    setPriIcdCode(p?.icdCode || '');
    setPriDiag(p ? (p.icdCode ? `${p.icdCode} - ${p.text}` : p.text) : '');
    setSecDiag(s?.text || '');
    setVPulse(d.vitals.pulse || '');
    setVTemp(d.vitals.temp || '');
    setVSys(d.vitals.sys || '');
    setVDia(d.vitals.dia || '');
    setVResp(d.vitals.resp || '');
    setVSpo2(d.vitals.spo2 || '');
    setVWeight(d.vitals.weight || '');
    setVHeight(d.vitals.height || '');
    setDraftRx([]);
  };

  const selectVisit = async (id: number) => {
    setNotice(null);
    const d = await apiRequest<VisitDetail>(`/api/his/examination/visits/${id}`);
    hydrate(d);
  };

  useEffect(() => {
    if (tab === 'LAB' || tab === 'CDHA') {
      apiRequest<ClsSvc[]>(`/api/his/examination/catalog/services?keyword=${encodeURIComponent(clsKw)}`).then(setClsCatalog).catch(() => {});
    }
  }, [tab, clsKw]);

  useEffect(() => {
    if ((tab === 'LAB' || tab === 'CDHA') && clsRooms.length === 0) {
      apiRequest<typeof clsRooms>('/api/his/examination/rooms').then(setClsRooms).catch(() => {});
    }
  }, [tab, clsRooms.length]);

  useEffect(() => {
    if (!icdKw.trim()) { setIcdList([]); return; }
    const t = setTimeout(() => {
      apiRequest<{ id: number; code: string; name: string }[]>(`/api/his/examination/catalog/icd?keyword=${encodeURIComponent(icdKw)}`).then(setIcdList).catch(() => {});
    }, 180);
    return () => clearTimeout(t);
  }, [icdKw]);

  useEffect(() => {
    if (!medKw.trim() || pickedMed) { setMedList([]); return; }
    const t = setTimeout(() => {
      apiRequest<MedOpt[]>(`/api/his/examination/catalog/medicines?keyword=${encodeURIComponent(medKw)}`).then(setMedList).catch(() => {});
    }, 180);
    return () => clearTimeout(t);
  }, [medKw, pickedMed]);

  // Auto-calculate Rx quantity from Sáng/Trưa/Chiều/Tối × Số ngày
  useEffect(() => {
    const perDay = (parseFloat(rxSang) || 0) + (parseFloat(rxTrua) || 0) + (parseFloat(rxChieu) || 0) + (parseFloat(rxToi) || 0);
    const days = parseInt(rxDays, 10) || 1;
    if (perDay > 0 && days > 0) setRxQty(String(Math.ceil(perDay * days)));
  }, [rxSang, rxTrua, rxChieu, rxToi, rxDays]);

  const payload = () => ({
    quaTrinhBenhLy: quaTrinh,
    tienSuBanThan: coDiUng && diUngText.trim() ? `${tienSu} [Dị ứng: ${diUngText.trim().replace(/[[\]]/g, '')}]`.trim() : tienSu,
    tienSuGiaDinh: tienSuGd,
    khamToanThan, khamBoPhan, tomTatBenhAn: tomTat, huongDieuTri, loiDanBacSi: loiDan,
    primaryIcdId: priIcdId, primaryDiagnosisText: priDiag, secondaryDiagnosisText: secDiag,
    huongXuTri, ngayHenTaiKham: ngayTaiKham,
    ketQuaDieuTri: ['KHOI', 'DO_GIAM', 'KHONG_THAY_DOI', 'NANG_HON', 'TU_VONG'][KET_QUA_DT.indexOf(ketQuaDt)],
    departmentId: destinationDepartment ? Number(destinationDepartment) : null,
    referralDestination, referralReason,
    vitals: { pulse: vPulse, temp: vTemp, sys: vSys, dia: vDia, resp: vResp, weight: vWeight, height: vHeight, bmi: vBmi, spo2: vSpo2 },
  });

  const saveClinical = async () => {
    if (!detail) return;
    setBusy(true);
    try {
      const d = await apiRequest<VisitDetail>(`/api/his/examination/visits/${detail.visit.id}/clinical`, { method: 'PUT', body: JSON.stringify(payload()) });
      hydrate(d);
      setNotice({ type: 'ok', text: 'Đã lưu hồ sơ khám lâm sàng & sinh hiệu (F2).' });
      loadQueue();
    } catch (e) { setNotice({ type: 'err', text: (e as Error).message }); } finally { setBusy(false); }
  };

  const startVisit = async () => {
    if (!detail) return;
    setBusy(true);
    try {
      const d = await apiRequest<VisitDetail>(`/api/his/examination/visits/${detail.visit.id}/start`, { method: 'POST' });
      hydrate(d);
      setNotice({ type: 'ok', text: 'Đã bắt đầu lượt khám.' });
      loadQueue();
    } catch (e) { setNotice({ type: 'err', text: (e as Error).message }); } finally { setBusy(false); }
  };

  const completeVisit = async () => {
    if (!detail || !window.confirm('Xác nhận hoàn tất lượt khám cho bệnh nhân này?')) return;
    setBusy(true);
    try {
      const d = await apiRequest<VisitDetail>(`/api/his/examination/visits/${detail.visit.id}/complete`, { method: 'POST', body: JSON.stringify(payload()) });
      hydrate(d);
      setNotice({ type: 'ok', text: 'Đã hoàn tất lượt khám.' });
      loadQueue();
    } catch (e) { setNotice({ type: 'err', text: (e as Error).message }); } finally { setBusy(false); }
  };

  const lockEmr = async () => {
    if (!detail) return;
    if (!window.confirm('Xác nhận Ký số & Khóa Bệnh Án Điện Tử cho lượt khám này?')) return;
    setBusy(true);
    setNotice(null);
    try {
      const updated = await apiRequest<VisitDetail>(`/api/his/examination/visits/${detail.visit.id}/lock-emr`, { method: 'POST' });
      hydrate(updated);
      setNotice({ type: 'ok', text: 'Đã ký số & khóa Bệnh Án Điện Tử thành công.' });
    } catch (e) {
      setNotice({ type: 'err', text: (e as Error).message });
    } finally {
      setBusy(false);
    }
  };

  const addOrder = async (svc: ClsSvc) => {
    if (!detail) return;
    const res = await apiRequest<{ orders: VisitDetail['orders'] }>(`/api/his/examination/visits/${detail.visit.id}/orders`, {
      method: 'POST', body: JSON.stringify({ serviceId: svc.id, note: clsNote, roomId: clsRoom[tab] ? Number(clsRoom[tab]) : null }),
    });
    setDetail({ ...detail, orders: res.orders });
    setClsNote('');
    setNotice({ type: 'ok', text: `Đã chỉ định: ${svc.name}` });
  };

  const cancelOrder = async (orderId: number) => {
    if (!detail) return;
    const res = await apiRequest<{ orders: VisitDetail['orders'] }>(`/api/his/examination/visits/${detail.visit.id}/orders/${orderId}`, { method: 'DELETE' });
    setDetail({ ...detail, orders: res.orders });
    setNotice({ type: 'ok', text: 'Đã hủy chỉ định CLS.' });
  };

  const saveRx = async (confirmWarnings = false): Promise<void> => {
    if (!detail || draftRx.length === 0) return;
    setBusy(true);
    try {
      const res = await apiRequest<{ prescriptions: VisitDetail['prescriptions']; prescriptionId: number }>(`/api/his/examination/visits/${detail.visit.id}/prescriptions`, {
        method: 'POST',
        body: JSON.stringify({
          ghiChu: '', loiDan, confirmWarnings,
          lines: draftRx.map((r) => ({
            itemId: r.med.id, soLuongKe: r.qty, duongDung: r.route || 'Uống',
            sang: r.sang, trua: r.trua, chieu: r.chieu, toi: r.toi, soNgay: r.soNgay,
            huongDan: r.huongDan, donGiaKe: r.med.giaBan || 0,
          })),
        }),
      });
      setDetail({ ...detail, prescriptions: res.prescriptions });
      setDraftRx([]);
      setNotice({ type: 'ok', text: `Đã lưu đơn thuốc #${res.prescriptionId} thành công.` });
    } catch (e) {
      const warning = e instanceof ApiRequestError && e.status === 409 && e.code.endsWith('_WARNING');
      if (warning && !confirmWarnings) { setRxWarning((e as Error).message); return; }
      setNotice({ type: 'err', text: warning ? `Chưa lưu đơn. ${e.message}` : (e as Error).message });
    } finally { setBusy(false); }
  };

  // F2 keyboard shortcut + click outside print menu
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'F2' && detail) { e.preventDefault(); saveClinical(); }
      if (e.key === 'Escape') setPrintMenuOpen(false);
    };
    const onDown = (e: MouseEvent) => {
      if (printMenuRef.current && !printMenuRef.current.contains(e.target as Node)) {
        setPrintMenuOpen(false);
      }
    };
    window.addEventListener('keydown', onKey);
    window.addEventListener('mousedown', onDown);
    return () => {
      window.removeEventListener('keydown', onKey);
      window.removeEventListener('mousedown', onDown);
    };
  });

  const openPrintDoc = (docType: ExamPrintDocType, rxIdx = 0) => {
    setPrintMenuOpen(false);
    if (!detail) return;
    if (docType === 'DON_THUOC' && detail.prescriptions.length === 0) {
      setNotice({ type: 'err', text: 'Lượt khám này chưa có đơn thuốc nào để in.' });
      return;
    }
    if (docType === 'PHIEU_KET_QUA_XN' && !detail.orders.some((o) => (o.loaiDichVu || '').toUpperCase().includes('XET_NGHIEM'))) {
      setNotice({ type: 'err', text: 'Lượt khám này chưa có phiếu xét nghiệm để in.' });
      return;
    }
    setPrintRxIdx(rxIdx);
    setPrintDoc(docType);
  };

  const labServices = clsCatalog.filter((s) => (s.type || '').toUpperCase().includes('XET_NGHIEM'));
  const cdhaServices = clsCatalog.filter((s) => !(s.type || '').toUpperCase().includes('XET_NGHIEM') && !(s.type || '').toUpperCase().includes('KHAM'));
  const labOrders = (detail?.orders || []).filter((o) => (o.loaiDichVu || '').toUpperCase().includes('XET_NGHIEM'));
  const cdhaOrders = (detail?.orders || []).filter((o) => !(o.loaiDichVu || '').toUpperCase().includes('XET_NGHIEM'));

  return (
    <div style={{ display: 'flex', flexDirection: 'column', flex: 1, minHeight: 0, overflow: 'hidden' }}>
      <div className="sw-ribbon">
        <button type="button" className="sw-ribbon-btn" onClick={loadQueue}><RefreshCw size={20} color="#0284c7" /><span>Làm Mới</span></button>
        <div className="sw-ribbon-sep" />
        <button type="button" className="sw-ribbon-btn" disabled={!detail || detail.visit.trangThai !== 'CHO_KHAM' || busy} onClick={startVisit}>
          <Play size={20} color="#2563eb" /><span>Bắt Đầu Khám</span>
        </button>
        <button type="button" className="sw-ribbon-btn" disabled={!detail || busy} onClick={saveClinical}>
          <Save size={20} color="#1d4ed8" /><span>Lưu (F2)</span>
        </button>
        <button type="button" className="sw-ribbon-btn" disabled={!detail || detail.visit.trangThai === 'HOAN_THANH' || busy} onClick={completeVisit}>
          <CheckCircle2 size={20} color="#15803d" /><span>Hoàn Tất</span>
        </button>
        <div className="sw-ribbon-sep" />
        <button type="button" className="sw-ribbon-btn" onClick={() => setBedModalOpen(true)}>
          <BedDouble size={20} color="#0369a1" /><span>Phân Giường</span>
        </button>
        <div className="sw-ribbon-dropdown" ref={printMenuRef}>
          <button
            type="button"
            className="sw-ribbon-btn"
            disabled={!detail}
            onClick={() => setPrintMenuOpen((v) => !v)}
          >
            <Printer size={20} color="#000000" /><span>In ▾</span>
          </button>
          {printMenuOpen && detail && (
            <div className="sw-ribbon-menu">
              <div className="sw-ribbon-menu-group">Phiếu</div>
              <button type="button" className="sw-ribbon-menu-item" onClick={() => openPrintDoc('PHIEU_DANG_KY')}>Phiếu Đăng Ký Khám</button>
              <button type="button" className="sw-ribbon-menu-item" onClick={() => openPrintDoc('PHIEU_KHAM_VAO_VIEN')}>Phiếu Khám Bệnh Vào Viện</button>
              <button type="button" className="sw-ribbon-menu-item" onClick={() => openPrintDoc('PHIEU_HEN_TAI_KHAM')}>Phiếu Hẹn Tái Khám</button>
              <button type="button" className="sw-ribbon-menu-item" onClick={() => openPrintDoc('PHIEU_CHI_DINH_CLS')}>Phiếu Chỉ Định Cận Lâm Sàng</button>
              <button type="button" className="sw-ribbon-menu-item" onClick={() => openPrintDoc('PHIEU_KET_QUA_XN')}>Phiếu Kết Quả Xét Nghiệm</button>
              <button type="button" className="sw-ribbon-menu-item" onClick={() => openPrintDoc('TO_DIEU_TRI')}>Tờ Điều Trị</button>
              <button type="button" className="sw-ribbon-menu-item" onClick={() => openPrintDoc('DON_THUOC', 0)}>Đơn Thuốc</button>
              <button type="button" className="sw-ribbon-menu-item" onClick={() => openPrintDoc('BANG_KE_CHI_PHI')}>Bảng Kê Chi Phí Khám Chữa Bệnh</button>
              <div className="sw-ribbon-menu-sep" />
              <div className="sw-ribbon-menu-group">Bệnh Án</div>
              <button type="button" className="sw-ribbon-menu-item" onClick={() => openPrintDoc('BENH_AN')}>Bệnh Án Khám Bệnh</button>
            </div>
          )}
        </div>

        {detail && (
          <div className="sw-ribbon-patient">
            <div className="name">
              {detail.visit.hoTen} | {detail.visit.maBenhNhan} | {detail.visit.gioiTinh === 'M' ? 'Nam' : 'Nữ'} ({detail.visit.ngaySinh})
            </div>
            <div className="sub">
              {detail.visit.tenKhoa} &gt; {detail.visit.tenPhong} | {detail.visit.doiTuongKham} | {detail.visit.trangThai}
            </div>
          </div>
        )}
      </div>

      {notice && <div className={`sw-notice ${notice.type}`}>{notice.text}</div>}

      <div className="sw-split">
        {/* LEFT QUEUE */}
        <div className="sw-left-pane" style={{ width: 350 }}>
          <div className="sw-search-bar"><input placeholder="Tìm tên, mã BN, phòng khám..." value={kw} onChange={(e) => { setKw(e.target.value); setPage(1); }} /><Search size={14} color="#2563eb" /></div>
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 5, padding: '5px 6px', background: '#f8fafc', borderBottom: '1px solid #cbd5e1' }}>
            <input type="date" className="sw-input" value={from} onChange={(e) => { setFrom(e.target.value); setPage(1); }} />
            <input type="date" className="sw-input" value={to} onChange={(e) => { setTo(e.target.value); setPage(1); }} />
          </div>

          {/* Quick Status Filter Pills */}
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(5, 1fr)', gap: 3, padding: '5px 6px', background: '#f1f5f9', borderBottom: '1px solid #cbd5e1' }}>
            {[
              { code: 'ALL', label: 'Tất cả', bg: '#e2e8f0', fg: '#1e293b', activeBg: '#1e3a8a' },
              { code: 'CHO_KHAM', label: 'Chờ khám', bg: '#fef3c7', fg: '#92400e', activeBg: '#d97706' },
              { code: 'DANG_KHAM', label: 'Đang khám', bg: '#dbeafe', fg: '#1e40af', activeBg: '#2563eb' },
              { code: 'CHO_CLS', label: 'Chờ CLS', bg: '#ede9fe', fg: '#5b21b6', activeBg: '#7c3aed' },
              { code: 'HOAN_THANH', label: 'Xong', bg: '#dcfce7', fg: '#166534', activeBg: '#16a34a' },
            ].map((pill) => {
              const on = status === pill.code;
              return (
                <button
                  key={pill.code}
                  type="button"
                  onClick={() => { setStatus(pill.code); setPage(1); }}
                  style={{
                    border: 'none',
                    borderRadius: 4,
                    padding: '4px 2px',
                    cursor: 'pointer',
                    fontSize: 10.5,
                    fontWeight: 700,
                    background: on ? pill.activeBg : pill.bg,
                    color: on ? '#fff' : pill.fg,
                    whiteSpace: 'nowrap',
                  }}
                >
                  {pill.label}
                </button>
              );
            })}
          </div>

          <div className="sw-left-header-bar">
            <span style={{ fontWeight: 700, color: '#0f172a' }}>Hàng Đợi Khám Bệnh ({total})</span>
          </div>

          <div className="sw-table-wrap">
            <table className="sw-table sw-queue-table">
              <thead><tr><th style={{ width: 42, textAlign: 'center' }}>STT</th><th>Bệnh Nhân &amp; Trạng Thái</th></tr></thead>
              <tbody>
                {queue.map((q, idx) => {
                  const isNumericStt = /^\d+$/.test((q.soThuTuHienThi || '').trim());
                  const sttVal = isNumericStt ? q.soThuTuHienThi : (page - 1) * pageSize + idx + 1;
                  const active = detail?.visit.id === q.idLuotKham;
                  return (
                    <tr
                      key={q.idLuotKham}
                      className={active ? 'selected' : ''}
                      style={{ cursor: 'pointer' }}
                      onClick={() => selectVisit(q.idLuotKham)}
                      onContextMenu={(e) => {
                        e.preventDefault();
                        selectVisit(q.idLuotKham);
                        setCtxMenu({ x: e.clientX, y: e.clientY, patient: q });
                      }}
                    >
                      <QueueSttCell stt={sttVal} status={q.trangThaiLuotKham} />
                      <td style={{ padding: '6px 8px' }}>
                        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 6, marginBottom: 2 }}>
                          <span style={{ fontWeight: 700, fontSize: 12.5, color: '#0f172a', overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                            {q.hoTen}
                          </span>
                          <QueueStatusBadge status={q.trangThaiLuotKham} />
                        </div>
                        <div style={{ fontSize: 11.5, color: '#475569', overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                          <span style={{ fontWeight: 600, color: '#1d4ed8' }}>{q.maBenhNhan}</span> · {q.tenPhongKham}
                        </div>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
          <SwingPager page={page} pageSize={pageSize} total={total} onChange={(p, sz) => { setPage(p); setPageSize(sz); }} />
        </div>

        {/* RIGHT 6-TAB DOCTOR WORKSTATION */}
        <div className="sw-right-pane" style={{ background: '#f1f5f9' }}>
          {!detail ? (
            <div style={{ flex: 1, display: 'flex', alignItems: 'center', justifyContent: 'center', padding: 24 }}>
              <div style={{ background: '#fff', border: '1px solid #cbd5e1', borderRadius: 8, padding: '24px 32px', textAlign: 'center', maxWidth: 420, boxShadow: '0 4px 16px rgba(15,23,42,0.06)' }}>
                <div style={{ fontSize: 15, fontWeight: 700, color: '#0f172a', marginBottom: 6 }}>Bàn Khám Bệnh Bác Sĩ</div>
                <div style={{ fontSize: 12.5, color: '#475569', marginBottom: 14 }}>
                  {queue.length === 0 ? 'Hiện không có bệnh nhân nào trong khoảng thời gian đã chọn.' : 'Chọn một bệnh nhân ở hàng đợi bên trái để xem hồ sơ và bắt đầu khám.'}
                </div>
                <button type="button" className="sw-btn sw-btn-blue" onClick={loadQueue}>
                  <RefreshCw size={13} /> Tải lại hàng đợi
                </button>
              </div>
            </div>
          ) : (
            <>
              {detail.allergies.length > 0 && (
                <div role="alert" style={{ background: '#fee2e2', borderBottom: '2px solid #b91c1c', color: '#7f1d1d', padding: '5px 10px', fontSize: 12.5, fontWeight: 700 }}>
                  DỊ ỨNG ĐÃ GHI NHẬN: {detail.allergies.join(' · ')}
                </div>
              )}
              <div className="sw-subtabs">
                <button type="button" className={`sw-subtab ${tab === 'INFO' ? 'active' : ''}`} onClick={() => setTab('INFO')}>Thông Tin BN</button>
                <button type="button" className={`sw-subtab ${tab === 'CLINICAL' ? 'active' : ''}`} onClick={() => setTab('CLINICAL')}>Khám Bệnh</button>
                <button type="button" className={`sw-subtab ${tab === 'LAB' ? 'active' : ''}`} onClick={() => setTab('LAB')}>Xét Nghiệm ({labOrders.length})</button>
                <button type="button" className={`sw-subtab ${tab === 'CDHA' ? 'active' : ''}`} onClick={() => setTab('CDHA')}>CĐHA &amp; Thăm Dò ({cdhaOrders.length})</button>
                <button type="button" className={`sw-subtab ${tab === 'RX' ? 'active' : ''}`} onClick={() => setTab('RX')}>Thuốc ({detail.prescriptions.length})</button>
                <button type="button" className={`sw-subtab ${tab === 'DISPOSITION' ? 'active' : ''}`} onClick={() => setTab('DISPOSITION')}>Xử Trí</button>
                <button type="button" className={`sw-subtab ${tab === 'EMR' ? 'active' : ''}`} onClick={() => setTab('EMR')}>Bệnh Án Điện Tử</button>
              </div>

              <div style={{ flex: 1, overflow: 'auto', padding: 10, background: '#f5f7fa' }}>
                {tab === 'INFO' && (
                  <div className="sw-form-grid" style={{ gridTemplateColumns: '1fr 1fr', background: '#fff', border: '1px solid #c5cad1' }}>
                    <div className="sw-form-cell"><span>Mã bệnh nhân:</span><strong>{detail.visit.maBenhNhan}</strong></div>
                    <div className="sw-form-cell"><span>Mã lượt khám:</span><strong>{detail.visit.maLuotKham}</strong></div>
                    <div className="sw-form-cell"><span>Họ và tên:</span><strong style={{ color: '#9b1c1c' }}>{detail.visit.hoTen}</strong></div>
                    <div className="sw-form-cell"><span>Ngày sinh / GT:</span><strong>{detail.visit.ngaySinh} ({detail.visit.gioiTinh === 'M' ? 'Nam' : 'Nữ'})</strong></div>
                    <div className="sw-form-cell"><span>Điện thoại:</span><strong>{detail.visit.sdt || '—'}</strong></div>
                    <div className="sw-form-cell"><span>Đối tượng:</span><strong className="sw-val-blue">{detail.visit.doiTuongKham}</strong></div>
                    <div className="sw-form-cell" style={{ gridColumn: '1 / -1' }}><span>Địa chỉ:</span><strong>{detail.visit.diaChi || '—'}</strong></div>
                    <div className="sw-form-cell" style={{ gridColumn: '1 / -1' }}><span>Lý do khám:</span><strong>{detail.visit.lyDoKham || '—'}</strong></div>
                  </div>
                )}

                {tab === 'CLINICAL' && (
                  <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
                    <div style={{ background: '#fff', border: '1px solid #c5cad1', padding: 8, display: 'flex', flexDirection: 'column', gap: 6 }}>
                      <div style={{ display: 'flex', gap: 16, alignItems: 'center' }}>
                        <label style={{ display: 'inline-flex', alignItems: 'center', gap: 4 }}>
                          <input type="checkbox" checked={capSoMoi} onChange={(e) => setCapSoMoi(e.target.checked)} /> Bệnh nhân cấp số khám mới
                        </label>
                        <label style={{ display: 'inline-flex', alignItems: 'center', gap: 4, color: '#b91c1c', fontWeight: 600 }}>
                          <input type="checkbox" checked={coDiUng} onChange={(e) => setCoDiUng(e.target.checked)} /> Tiền sử dị ứng
                        </label>
                        {coDiUng && (
                          <input className="sw-input" style={{ flex: 1 }} placeholder="Nhập dị ứng thuốc / thức ăn..." value={diUngText} onChange={(e) => setDiUngText(e.target.value)} />
                        )}
                      </div>
                      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(9, 1fr)', gap: 5 }}>
                        {[
                          ['Mạch', vPulse, setVPulse], ['Nhiệt độ', vTemp, setVTemp], ['HA Thu', vSys, setVSys], ['HA Trương', vDia, setVDia],
                          ['Nhịp thở', vResp, setVResp], ['SpO2 (%)', vSpo2, setVSpo2], ['Cân (kg)', vWeight, setVWeight], ['Cao (cm)', vHeight, setVHeight],
                        ].map(([lbl, val, set]) => (
                          <div key={lbl as string}><div className="sw-form-label">{lbl as string}</div><input className="sw-input" style={{ width: '100%' }} value={val as string} onChange={(e) => (set as (s: string) => void)(e.target.value)} /></div>
                        ))}
                        <div><div className="sw-form-label">BMI</div><input className="sw-input" style={{ width: '100%', fontWeight: 700 }} readOnly value={vBmi} /></div>
                      </div>
                    </div>

                    <div style={{ background: '#fff', border: '1px solid #c5cad1', padding: 8, display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 8 }}>
                      <div><div className="sw-form-label">Quá trình bệnh lý</div><textarea className="sw-textarea" style={{ width: '100%', height: 58 }} value={quaTrinh} onChange={(e) => setQuaTrinh(e.target.value)} /></div>
                      <div><div className="sw-form-label">Tiền sử bản thân</div><textarea className="sw-textarea" style={{ width: '100%', height: 58 }} value={tienSu} onChange={(e) => setTienSu(e.target.value)} /></div>
                      <div><div className="sw-form-label">Khám toàn thân</div><textarea className="sw-textarea" style={{ width: '100%', height: 58 }} value={khamToanThan} onChange={(e) => setKhamToanThan(e.target.value)} /></div>
                      <div><div className="sw-form-label">Khám bộ phận</div><textarea className="sw-textarea" style={{ width: '100%', height: 58 }} value={khamBoPhan} onChange={(e) => setKhamBoPhan(e.target.value)} /></div>
                      <div><div className="sw-form-label">Tiền sử gia đình</div><input className="sw-input" style={{ width: '100%' }} value={tienSuGd} onChange={(e) => setTienSuGd(e.target.value)} /></div>
                      <div><div className="sw-form-label">Tóm tắt bệnh án</div><input className="sw-input" style={{ width: '100%' }} value={tomTat} onChange={(e) => setTomTat(e.target.value)} /></div>
                    </div>

                    <div style={{ background: '#fff', border: '1px solid #c5cad1', padding: 8, display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 8 }}>
                      <div style={{ position: 'relative' }}>
                        <div className="sw-form-label">Tìm ICD-10 (Chẩn đoán ban đầu)</div>
                        <input className="sw-input" style={{ width: '100%', background: '#fefce8' }} placeholder="Gõ mã/tên bệnh (VD: J06, I10)..." value={icdKw} onChange={(e) => setIcdKw(e.target.value)} />
                        {icdList.length > 0 && (
                          <div style={{ position: 'absolute', left: 0, right: 0, top: '100%', background: '#fff', border: '1px solid #999', maxHeight: 160, overflowY: 'auto', zIndex: 25 }}>
                            {icdList.map((i) => (
                              <div key={i.id} style={{ padding: '4px 8px', cursor: 'pointer', borderBottom: '1px solid #eee' }} onClick={() => { setPriIcdId(i.id); setPriIcdCode(i.code); setPriDiag(`${i.code} - ${i.name}`); setIcdKw(''); setIcdList([]); }}>
                                <strong>{i.code}</strong> — {i.name}
                              </div>
                            ))}
                          </div>
                        )}
                      </div>
                      <div><div className="sw-form-label">Chẩn đoán chính</div><input className="sw-input" style={{ width: '100%', fontWeight: 600 }} value={priDiag} onChange={(e) => setPriDiag(e.target.value)} /></div>
                    </div>
                  </div>
                )}

                {(tab === 'LAB' || tab === 'CDHA') && (
                  <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 8 }}>
                      <div style={{ background: '#fff', border: '1px solid #000' }}>
                        <div className="sw-search-bar"><input placeholder={tab === 'LAB' ? 'Tìm xét nghiệm...' : 'Tìm siêu âm, X-quang, điện tim...'} value={clsKw} onChange={(e) => setClsKw(e.target.value)} /><Search size={14} color="#2563eb" /></div>
                        <div style={{ padding: 4, borderBottom: '1px solid #000' }}>
                          <input className="sw-input" style={{ width: '100%' }} placeholder="Ghi chú chỉ định..." value={clsNote} onChange={(e) => setClsNote(e.target.value)} />
                          <select className="sw-input" style={{ width: '100%', marginTop: 4 }} aria-label="Phòng thực hiện" value={clsRoom[tab] ?? ''} onChange={(e) => setClsRoom({ ...clsRoom, [tab]: e.target.value })}>
                            <option value="">Phòng thực hiện: như lần chỉ định gần nhất</option>
                            <option value="0">Tại khoa khám</option>
                            {clsRooms.map((r) => <option key={r.id} value={r.id}>{r.tenKhoa} — {r.tenPhong}</option>)}
                          </select>
                        </div>
                        <div style={{ maxHeight: 260, overflowY: 'auto' }}>
                          <table className="sw-table">
                            <thead><tr><th>Mã</th><th>Tên Dịch Vụ</th><th style={{ textAlign: 'right' }}>Giá</th><th></th></tr></thead>
                            <tbody>
                              {(tab === 'LAB' ? labServices : cdhaServices).map((s) => (
                                <tr key={s.id}>
                                  <td>{s.code}</td><td>{s.name}</td><td style={{ textAlign: 'right' }}>{fmt(s.price)}</td>
                                  <td><button type="button" className="sw-btn sw-btn-blue" onClick={() => addOrder(s)}><Plus size={11} /> Chỉ định</button></td>
                                </tr>
                              ))}
                            </tbody>
                          </table>
                        </div>
                      </div>
                      <div style={{ background: '#fff', border: '1px solid #000' }}>
                        <div className="sw-left-header-bar">Đã chỉ định ({(tab === 'LAB' ? labOrders : cdhaOrders).length})</div>
                        <div style={{ maxHeight: 295, overflowY: 'auto' }}>
                          <table className="sw-table">
                            <thead><tr><th>Dịch Vụ</th><th style={{ textAlign: 'right' }}>Tiền</th><th>Trạng Thái</th><th>Ảnh</th><th></th></tr></thead>
                            <tbody>
                              {(tab === 'LAB' ? labOrders : cdhaOrders).map((o) => {
                                const isSel = tab === 'CDHA' && (pickedCdhaOrderId === o.id || (!pickedCdhaOrderId && cdhaOrders[0]?.id === o.id));
                                return (
                                  <tr
                                    key={o.id}
                                    className={isSel ? 'selected' : ''}
                                    style={{ cursor: tab === 'CDHA' ? 'pointer' : 'default' }}
                                    onClick={() => tab === 'CDHA' && setPickedCdhaOrderId(o.id)}
                                  >
                                    <td><strong>{o.tenDichVu}</strong></td>
                                    <td style={{ textAlign: 'right' }}>{fmt(o.thanhTien)}</td>
                                    <td><QueueStatusBadge status={o.trangThai} /></td>
                                    <td style={{ textAlign: 'center', fontWeight: 700 }}>{o.imageUrls?.length ? `${o.imageUrls.length} ảnh` : '—'}</td>
                                    <td>{o.trangThai === 'CHO_THUC_HIEN' && <button type="button" className="sw-btn" onClick={(ev) => { ev.stopPropagation(); cancelOrder(o.id); }}><Trash2 size={11} /></button>}</td>
                                  </tr>
                                );
                              })}
                            </tbody>
                          </table>
                        </div>
                      </div>
                    </div>

                    {/* Khung Kết Quả & Hình Ảnh CĐHA (giống bản Desktop) */}
                    {tab === 'CDHA' && (() => {
                      const activeCdha = cdhaOrders.find((o) => o.id === pickedCdhaOrderId) || cdhaOrders[0] || null;
                      if (!activeCdha) return null;
                      const imgs = activeCdha.imageUrls || [];
                      return (
                        <div style={{ display: 'grid', gridTemplateColumns: '1.15fr 0.85fr', gap: 8 }}>
                          <div style={{ background: '#fff', border: '1px solid #000', padding: 10, display: 'flex', flexDirection: 'column', gap: 6 }}>
                            <div style={{ fontWeight: 700 }}>Kết quả: {activeCdha.tenDichVu}</div>
                            <div style={{ fontSize: 12 }}>
                              Trạng thái: <QueueStatusBadge status={activeCdha.trangThai} />
                              {activeCdha.bacSiThucHien ? ` · BS thực hiện: ${activeCdha.bacSiThucHien}` : ''}
                              {activeCdha.thoiGianTraKetQua ? ` · Trả KQ: ${activeCdha.thoiGianTraKetQua}` : ''}
                            </div>
                            <div style={{ border: '1px solid #000', padding: 8, minHeight: 110, whiteSpace: 'pre-wrap', background: '#fff' }}>
                              {activeCdha.ketQua || '(Chưa có mô tả kết quả từ phòng CĐHA)'}
                            </div>
                            <div style={{ border: '1px solid #000', padding: '6px 8px', background: '#f8fafc' }}>
                              <strong>Kết luận: </strong>{activeCdha.ketLuan || 'Chưa có kết luận'}
                            </div>
                          </div>

                          <div style={{ background: '#fff', border: '1px solid #000', padding: 10, display: 'flex', flexDirection: 'column', gap: 6 }}>
                            <div style={{ fontWeight: 700 }}>Hình ảnh kết quả ({imgs.length})</div>
                            {imgs.length === 0 ? (
                              <div style={{ flex: 1, display: 'flex', alignItems: 'center', justifyContent: 'center', border: '1px dashed #000', padding: 14, fontSize: 12 }}>
                                Chưa có hình ảnh kết quả đính kèm từ phòng CĐHA.
                              </div>
                            ) : (
                              <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
                                {imgs.map((url, idx) => {
                                  const src = withAuthToken(url);
                                  const isAiImg = isAiImage(url);
                                  return (
                                    <div
                                      key={url + idx}
                                      style={{
                                        width: 138,
                                        border: isAiImg ? '1.5px solid #7c3aed' : '1px solid #000',
                                        background: isAiImg ? '#faf5ff' : '#fff',
                                        padding: 4,
                                        cursor: 'pointer',
                                        textAlign: 'center',
                                      }}
                                      title="Bấm để phóng to ảnh"
                                      onClick={() => setZoomImgUrl(src)}
                                    >
                                      <div style={{ height: 92, display: 'flex', alignItems: 'center', justifyContent: 'center', overflow: 'hidden' }}>
                                        <img src={src} alt={`Ảnh ${idx + 1}`} style={{ maxWidth: '100%', maxHeight: '100%', objectFit: 'contain' }} />
                                      </div>
                                      <div style={{ fontSize: 11, fontWeight: 700, marginTop: 2, color: isAiImg ? '#6d28d9' : '#0f172a' }}>
                                        {isAiImg ? 'Ảnh AI (Khoanh vùng)' : `Ảnh ${idx + 1}`}
                                      </div>
                                    </div>
                                  );
                                })}
                              </div>
                            )}
                          </div>
                        </div>
                      );
                    })()}
                  </div>
                )}

                {tab === 'RX' && (
                  <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
                    <div style={{ background: '#fff', border: '1px solid #c5cad1', padding: 8 }}>
                      <div style={{ display: 'grid', gridTemplateColumns: '2.2fr 0.9fr 48px 48px 48px 48px 54px 62px auto', gap: 5, alignItems: 'end' }}>
                        <div style={{ position: 'relative' }}>
                          <div className="sw-form-label">Tìm thuốc thông minh (7 trường: Tên/Hoạt chất/Biệt dược/Mã/BHYT/ATC/Vạch)</div>
                          <input className="sw-input" style={{ width: '100%', background: '#fefce8' }} placeholder="VD: vitamin, para 500..." value={medKw} onChange={(e) => { setMedKw(e.target.value); setPickedMed(null); }} />
                          {medList.length > 0 && (
                            <div style={{ position: 'absolute', left: 0, width: 480, top: '100%', background: '#fff', border: '1px solid #999', maxHeight: 220, overflowY: 'auto', zIndex: 30 }}>
                              {medList.map((m) => (
                                <div key={m.id} style={{ padding: '5px 8px', cursor: 'pointer', borderBottom: '1px solid #eee' }} onClick={() => { setPickedMed(m); setMedKw(`${m.tenItem} (${m.maItem})`); if (m.duongDung) setRxRoute(m.duongDung); setMedList([]); }}>
                                  <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                                    <strong>{m.tenItem} {m.hamLuong}</strong>
                                    <span style={{ color: m.tonKho > 0 ? '#15803d' : '#b91c1c', fontWeight: 700 }}>Tồn: {m.tonKho} {m.donViCoBan} · {fmt(m.giaBan)}</span>
                                  </div>
                                  <div style={{ fontSize: 11, color: '#6b7280' }}>{m.maItem} · HC: {m.hoatChat} · {m.quyCach}</div>
                                </div>
                              ))}
                            </div>
                          )}
                        </div>
                        <div>
                          <div className="sw-form-label">Đường dùng</div>
                          <SwingSelect value={rxRoute} onChange={setRxRoute} options={ROUTES.map((r) => ({ value: r, label: r }))} />
                        </div>
                        <div><div className="sw-form-label">Sáng</div><input className="sw-input" style={{ width: '100%' }} value={rxSang} onChange={(e) => setRxSang(e.target.value)} /></div>
                        <div><div className="sw-form-label">Trưa</div><input className="sw-input" style={{ width: '100%' }} value={rxTrua} onChange={(e) => setRxTrua(e.target.value)} /></div>
                        <div><div className="sw-form-label">Chiều</div><input className="sw-input" style={{ width: '100%' }} value={rxChieu} onChange={(e) => setRxChieu(e.target.value)} /></div>
                        <div><div className="sw-form-label">Tối</div><input className="sw-input" style={{ width: '100%' }} value={rxToi} onChange={(e) => setRxToi(e.target.value)} /></div>
                        <div><div className="sw-form-label">Ngày</div><input className="sw-input" style={{ width: '100%' }} value={rxDays} onChange={(e) => setRxDays(e.target.value)} /></div>
                        <div><div className="sw-form-label">Tổng SL</div><input className="sw-input" style={{ width: '100%', fontWeight: 700 }} value={rxQty} onChange={(e) => setRxQty(e.target.value)} /></div>
                        <button type="button" className="sw-btn sw-btn-primary" onClick={() => { if (!pickedMed) return; setDraftRx((p) => [...p, { med: pickedMed, route: rxRoute, sang: Number(rxSang) || 0, trua: Number(rxTrua) || 0, chieu: Number(rxChieu) || 0, toi: Number(rxToi) || 0, soNgay: Number(rxDays) || 5, qty: Number(rxQty) || 1, huongDan: rxGuide }]); setPickedMed(null); setMedKw(''); }}><Plus size={12} /> Thêm</button>
                      </div>
                      <input className="sw-input" style={{ width: '100%', marginTop: 6 }} placeholder="Hướng dẫn sử dụng (VD: Uống sau ăn 30 phút)..." value={rxGuide} onChange={(e) => setRxGuide(e.target.value)} />
                      {draftRx.length > 0 && (
                        <div style={{ marginTop: 8 }}>
                          <table className="sw-table">
                            <thead><tr><th>Thuốc</th><th>Đường Dùng &amp; Liều</th><th style={{ textAlign: 'right' }}>SL</th><th></th></tr></thead>
                            <tbody>
                              {draftRx.map((r, i) => (
                                <tr key={i}>
                                  <td><strong>{r.med.tenItem}</strong></td>
                                  <td>{r.route} · S:{r.sang} T:{r.trua} C:{r.chieu} T:{r.toi} ({r.soNgay} ngày) — {r.huongDan}</td>
                                  <td style={{ textAlign: 'right', fontWeight: 700 }}>{r.qty} {r.med.donViCoBan}</td>
                                  <td><button type="button" className="sw-btn" onClick={() => setDraftRx((p) => p.filter((_, idx) => idx !== i))}><Trash2 size={11} /></button></td>
                                </tr>
                              ))}
                            </tbody>
                          </table>
                          <div style={{ display: 'flex', justifyContent: 'flex-end', marginTop: 6 }}>
                            <button type="button" className="sw-btn sw-btn-primary" disabled={busy} onClick={() => saveRx()}><Save size={12} /> Lưu Đơn Thuốc</button>
                          </div>
                        </div>
                      )}
                    </div>

                    <div style={{ background: '#fff', border: '1px solid #c5cad1', padding: 8 }}>
                      <div style={{ fontWeight: 700, marginBottom: 6 }}>Đơn thuốc đã kê ({detail.prescriptions.length})</div>
                      {detail.prescriptions.map((rx, idx) => (
                        <div key={rx.id} style={{ border: '1px solid #d1d5db', padding: 6, marginBottom: 6 }}>
                          <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 4 }}>
                            <strong>Đơn #{rx.id} ({rx.trangThai})</strong>
                            <button type="button" className="sw-btn" onClick={() => openPrintDoc('DON_THUOC', idx)}><Printer size={12} /> In đơn</button>
                          </div>
                          <table className="sw-table">
                            <tbody>
                              {rx.lines.map((l) => (
                                <tr key={l.id}>
                                  <td><strong>{l.tenThuoc}</strong></td>
                                  <td>{l.duongDung} · S:{l.sang} T:{l.trua} C:{l.chieu} T:{l.toi} ({l.soNgay} ngày) {l.huongDan}</td>
                                  <td style={{ textAlign: 'right', fontWeight: 700 }}>{l.soLuongKe} {l.donVi}</td>
                                </tr>
                              ))}
                            </tbody>
                          </table>
                        </div>
                      ))}
                    </div>
                  </div>
                )}

                {tab === 'DISPOSITION' && (
                  <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
                    {/* 1:1 KhamBenhXuTriThe upper split */}
                    <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 8 }}>
                      <div style={{ background: '#fff', border: '1px solid #c5cad1', padding: 8 }}>
                        <div style={{ fontWeight: 700, color: '#1e3a8a', marginBottom: 4 }}>Chẩn đoán xác định</div>
                        <textarea className="sw-textarea" style={{ width: '100%', height: 90 }} value={priDiag} onChange={(e) => setPriDiag(e.target.value)} />
                      </div>
                      <div style={{ background: '#fff', border: '1px solid #c5cad1', padding: 8, display: 'flex', flexDirection: 'column', gap: 6 }}>
                        <div style={{ fontWeight: 700, color: '#1e3a8a' }}>Bệnh chính - ICD10</div>
                        <div style={{ display: 'grid', gridTemplateColumns: '80px 1fr', gap: 6 }}>
                          <input className="sw-input" readOnly value={priIcdCode} placeholder="Mã ICD" />
                          <input className="sw-input" value={priDiag} onChange={(e) => setPriDiag(e.target.value)} />
                        </div>
                        <div style={{ fontWeight: 700, color: '#1e3a8a' }}>Bệnh kèm theo - ICD10</div>
                        <input className="sw-input" style={{ width: '100%' }} value={secDiag} onChange={(e) => setSecDiag(e.target.value)} placeholder="Nhập bệnh kèm theo..." />
                      </div>
                    </div>

                    <div style={{ background: '#fff', border: '1px solid #c5cad1', padding: 8, display: 'grid', gridTemplateColumns: '1fr 1fr 0.7fr 1fr', gap: 8 }}>
                      <div>
                        <div className="sw-form-label">Kết quả điều trị</div>
                        <SwingSelect value={ketQuaDt} onChange={setKetQuaDt} options={KET_QUA_DT.map((k) => ({ value: k, label: k }))} />
                      </div>
                      <div>
                        <div className="sw-form-label">Hình thức xử trí</div>
                        <SwingSelect
                          value={huongXuTri}
                          onChange={setHuongXuTri}
                          options={[
                            { value: 'CHO_VE_TOA', label: 'Cho về / Kê đơn ngoại trú' },
                            { value: 'HEN_TAI_KHAM', label: 'Hẹn tái khám' },
                            { value: 'NHAP_VIEN_NOI_TRU', label: 'Nhập viện điều trị' },
                            { value: 'CHUYEN_TUYEN_TREN', label: 'Chuyển tuyến' },
                            { value: 'THEO_DOI', label: 'Theo dõi tại phòng khám' },
                            { value: 'TU_VONG', label: 'Tử vong' },
                            { value: 'BO_KHAM', label: 'Bỏ khám' },
                          ]}
                        />
                      </div>
                      <div>
                        <div className="sw-form-label">Số ngày tái khám</div>
                        <input
                          type="number"
                          className="sw-input"
                          style={{ width: '100%' }}
                          value={soNgayTaiKham}
                          onChange={(e) => {
                            setSoNgayTaiKham(e.target.value);
                            const n = parseInt(e.target.value, 10);
                            if (n > 0) {
                              const d = new Date();
                              d.setDate(d.getDate() + n);
                              setNgayTaiKham(d.toISOString().slice(0, 10));
                            }
                          }}
                        />
                      </div>
                      <div>
                        <div className="sw-form-label">Ngày hẹn tái khám</div>
                        <input type="date" className="sw-input" style={{ width: '100%' }} value={ngayTaiKham} onChange={(e) => setNgayTaiKham(e.target.value)} />
                      </div>
                      {huongXuTri === 'NHAP_VIEN_NOI_TRU' && <div style={{ gridColumn: '1 / -1' }}>
                        <div className="sw-form-label">Khoa tiếp nhận</div>
                        <SwingSelect value={destinationDepartment} onChange={setDestinationDepartment}
                          options={[{ value: '', label: 'Chọn khoa tiếp nhận' }, ...treatmentDepartments.map(dept => ({ value: String(dept.id), label: dept.tenKhoa }))]} />
                      </div>}
                      {huongXuTri === 'CHUYEN_TUYEN_TREN' && <>
                        <div><div className="sw-form-label">Cơ sở tiếp nhận</div><input className="sw-input" value={referralDestination} onChange={event => setReferralDestination(event.target.value)} /></div>
                        <div><div className="sw-form-label">Lý do chuyển tuyến</div><input className="sw-input" value={referralReason} onChange={event => setReferralReason(event.target.value)} /></div>
                      </>}
                      <div style={{ gridColumn: '1 / -1' }}><div className="sw-form-label">Hướng điều trị</div><textarea className="sw-textarea" style={{ width: '100%', height: 56 }} value={huongDieuTri} onChange={(e) => setHuongDieuTri(e.target.value)} /></div>
                      <div style={{ gridColumn: '1 / -1' }}><div className="sw-form-label">Lời dặn của bác sĩ</div><textarea className="sw-textarea" style={{ width: '100%', height: 64 }} value={loiDan} onChange={(e) => setLoiDan(e.target.value)} /></div>
                    </div>
                  </div>
                )}

                {tab === 'EMR' && (
                  <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
                    {/* 1:1 Swing KhamBenhBenhAnDienTuThe top bar */}
                    <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', background: '#fff', border: '1px solid #000', padding: '6px 10px', flexWrap: 'wrap', gap: 8 }}>
                      <div style={{ fontWeight: 700, fontSize: 12.5 }}>
                        BA-{String(detail.visit.id).padStart(6, '0')} · <QueueStatusBadge status={detail.visit.trangThai} /> ·{' '}
                        <span style={{ color: detail.visit.emrLocked ? '#15803d' : '#b45309' }}>
                          {detail.visit.emrLocked ? `Đã ký & khóa (${detail.visit.emrLockedAt || ''})` : 'Chưa khóa bệnh án'}
                        </span>
                      </div>
                      <div style={{ display: 'flex', gap: 6 }}>
                        <button
                          type="button"
                          className="sw-btn"
                          disabled={busy || detail.visit.emrLocked}
                          onClick={lockEmr}
                        >
                          <Lock size={12} /> {detail.visit.emrLocked ? 'Đã khóa bệnh án' : 'Ký & khóa bệnh án'}
                        </button>
                        <button type="button" className="sw-btn sw-btn-primary" onClick={() => openPrintDoc('BENH_AN')}>
                          <Printer size={12} /> In bệnh án ngoại trú
                        </button>
                      </div>
                    </div>

                    {/* A4 Outpatient EMR Preview Sheet (1:1 BenhAnNgoaiTruTrangIn) */}
                    <div style={{ background: '#d4d8de', padding: 14, border: '1px solid #000', display: 'flex', justifyContent: 'center' }}>
                      <div style={{ width: '100%', maxWidth: 820, background: '#fff', border: '1px solid #000', padding: '22px 28px', fontFamily: "'Times New Roman', Times, serif", fontSize: 13.5, lineHeight: 1.5, color: '#000' }}>
                        <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 10 }}>
                          <div>
                            <div style={{ fontWeight: 700, textTransform: 'uppercase' }}>{session.facilityName}</div>
                            <div>Khoa: <strong>{detail.visit.tenKhoa}</strong> — {detail.visit.tenPhong}</div>
                          </div>
                          <div style={{ textAlign: 'right' }}>
                            <div>Mẫu số: <strong>01/BV-01</strong></div>
                            <div>Số bệnh án: <strong>BA-{String(detail.visit.id).padStart(6, '0')}</strong></div>
                            <div>Mã BN: <strong>{detail.visit.maBenhNhan}</strong></div>
                          </div>
                        </div>

                        <h2 style={{ textAlign: 'center', margin: '8px 0 12px', fontSize: 18, textTransform: 'uppercase' }}>BỆNH ÁN NGOẠI TRÚ</h2>

                        <div style={{ fontWeight: 700, marginBottom: 4 }}>I. HÀNH CHÍNH</div>
                        <div style={{ display: 'grid', gridTemplateColumns: '1.3fr 1fr', gap: '2px 16px', marginBottom: 10 }}>
                          <div>1. Họ và tên: <strong style={{ textTransform: 'uppercase' }}>{detail.visit.hoTen}</strong></div>
                          <div>2. Ngày sinh: <strong>{detail.visit.ngaySinh || '—'}</strong> · Giới tính: <strong>{detail.visit.gioiTinh === 'M' ? 'Nam' : 'Nữ'}</strong></div>
                          <div>3. Điện thoại: <strong>{detail.visit.sdt || '—'}</strong></div>
                          <div>4. Đối tượng: <strong>{detail.visit.doiTuongKham === 'BHYT' ? 'BHYT' : 'Viện phí'}</strong></div>
                          <div style={{ gridColumn: '1 / -1' }}>5. Địa chỉ: {detail.visit.diaChi || '—'}</div>
                          <div style={{ gridColumn: '1 / -1' }}>6. Thời gian tiếp nhận: {detail.visit.thoiGianTiepNhan || '—'}</div>
                        </div>

                        <div style={{ fontWeight: 700, marginBottom: 4 }}>II. LÝ DO VÀO KHÁM &amp; HỎI BỆNH</div>
                        <div style={{ marginBottom: 10 }}>
                          <div>- Lý do khám: {detail.visit.lyDoKham || '—'}</div>
                          <div>- Quá trình bệnh lý: {quaTrinh || '—'}</div>
                          <div>- Tiền sử bản thân: {payload().tienSuBanThan || '—'}</div>
                          <div>- Tiền sử gia đình: {tienSuGd || '—'}</div>
                        </div>

                        <div style={{ fontWeight: 700, marginBottom: 4 }}>III. KHÁM BỆNH &amp; SINH HIỆU</div>
                        <table className="sw-slip-table" style={{ marginBottom: 8 }}>
                          <thead>
                            <tr><th>Mạch (l/p)</th><th>Nhiệt độ (°C)</th><th>Huyết áp (mmHg)</th><th>Nhịp thở</th><th>SpO2 (%)</th><th>Cân nặng (kg)</th><th>Chiều cao (cm)</th><th>BMI</th></tr>
                          </thead>
                          <tbody>
                            <tr style={{ textAlign: 'center' }}>
                              <td>{vPulse || '—'}</td><td>{vTemp || '—'}</td><td>{vSys || vDia ? `${vSys}/${vDia}` : '—'}</td>
                              <td>{vResp || '—'}</td><td>{vSpo2 || '—'}</td><td>{vWeight || '—'}</td><td>{vHeight || '—'}</td><td>{vBmi || '—'}</td>
                            </tr>
                          </tbody>
                        </table>
                        <div style={{ marginBottom: 10 }}>
                          <div>- Khám toàn thân: {khamToanThan || '—'}</div>
                          <div>- Khám bộ phận: {khamBoPhan || '—'}</div>
                          <div>- Tóm tắt bệnh án: {tomTat || '—'}</div>
                        </div>

                        <div style={{ fontWeight: 700, marginBottom: 4 }}>IV. CHẨN ĐOÁN &amp; CẬN LÂM SÀNG</div>
                        <div style={{ marginBottom: 6 }}>
                          <div>- Chẩn đoán chính (ICD-10): <strong>{priDiag || '—'}</strong></div>
                          <div>- Bệnh kèm theo: {secDiag || '—'}</div>
                        </div>
                        {detail.orders.length > 0 && (
                          <table className="sw-slip-table" style={{ marginBottom: 10 }}>
                            <thead><tr><th style={{ width: 32 }}>STT</th><th>Dịch vụ CLS</th><th>Trạng thái</th><th>Kết quả / Kết luận</th></tr></thead>
                            <tbody>
                              {detail.orders.map((o, idx) => (
                                <tr key={o.id}>
                                  <td style={{ textAlign: 'center' }}>{idx + 1}</td>
                                  <td><strong>{o.tenDichVu}</strong></td>
                                  <td>{o.trangThai}</td>
                                  <td>{o.ketLuan || o.ketQua || '—'}</td>
                                </tr>
                              ))}
                            </tbody>
                          </table>
                        )}

                        <div style={{ fontWeight: 700, marginBottom: 4 }}>V. HƯỚNG XỬ TRÍ &amp; ĐƠN THUỐC</div>
                        <div style={{ marginBottom: 8 }}>
                          <div>- Hướng xử trí: <strong>{huongXuTri}</strong> {ngayTaiKham ? `· Hẹn tái khám: ${ngayTaiKham}` : ''}</div>
                          <div>- Hướng điều trị: {huongDieuTri || '—'}</div>
                          <div>- Lời dặn bác sĩ: {loiDan || '—'}</div>
                        </div>
                        {detail.prescriptions.length > 0 && (
                          <table className="sw-slip-table" style={{ marginBottom: 12 }}>
                            <thead><tr><th style={{ width: 32 }}>STT</th><th>Tên thuốc &amp; Cách dùng</th><th>ĐVT</th><th>SL</th></tr></thead>
                            <tbody>
                              {detail.prescriptions.flatMap((rx) => rx.lines).map((l, idx) => (
                                <tr key={`${l.id}-${idx}`}>
                                  <td style={{ textAlign: 'center' }}>{idx + 1}</td>
                                  <td><strong>{l.tenThuoc}</strong> ({l.duongDung} · S:{l.sang} T:{l.trua} C:{l.chieu} T:{l.toi} · {l.soNgay} ngày {l.huongDan})</td>
                                  <td style={{ textAlign: 'center' }}>{l.donVi}</td>
                                  <td style={{ textAlign: 'right' }}>{l.soLuongKe}</td>
                                </tr>
                              ))}
                            </tbody>
                          </table>
                        )}

                        <div style={{ display: 'flex', justifyContent: 'space-between', marginTop: 22 }}>
                          <div>
                            {detail.visit.emrLocked && (
                              <div style={{ border: '1.5px solid #15803d', padding: '6px 10px', color: '#15803d', fontSize: 12 }}>
                                <strong>ĐÃ KÝ SỐ &amp; KHÓA BỆNH ÁN</strong>
                                <div>Thời gian: {detail.visit.emrLockedAt}</div>
                              </div>
                            )}
                          </div>
                          <div style={{ textAlign: 'center', minWidth: 210 }}>
                            <div><em>Ngày {new Date().getDate()} tháng {new Date().getMonth() + 1} năm {new Date().getFullYear()}</em></div>
                            <div><strong>BÁC SĨ KHÁM BỆNH</strong></div>
                            <div style={{ marginTop: 44, fontWeight: 700 }}>{detail.visit.tenBacSi || session.fullName}</div>
                          </div>
                        </div>
                      </div>
                    </div>
                  </div>
                )}
              </div>
            </>
          )}
        </div>
      </div>

      {zoomImgUrl && (
        <div className="sw-print-backdrop" onClick={() => setZoomImgUrl(null)}>
          <div style={{ background: '#fff', border: '1px solid #000', maxWidth: '90vw', maxHeight: '90vh', display: 'flex', flexDirection: 'column' }} onClick={(e) => e.stopPropagation()}>
            <div className="sw-print-titlebar">
              <span>Xem Ảnh Kết Quả CĐHA</span>
              <button type="button" className="sw-btn" style={{ height: 22 }} onClick={() => setZoomImgUrl(null)}>×</button>
            </div>
            <div style={{ padding: 10, overflow: 'auto', textAlign: 'center' }}>
              <img src={zoomImgUrl} alt="Phóng to ảnh CĐHA" style={{ maxWidth: '85vw', maxHeight: '80vh', objectFit: 'contain' }} />
            </div>
          </div>
        </div>
      )}

      <QueueContextMenu
        menu={ctxMenu}
        facilityName={session.facilityName}
        onCloseMenu={() => setCtxMenu(null)}
        onOpenEmr={(visitId) => {
          selectVisit(visitId);
          setTab('EMR');
        }}
        onRefresh={(reselectVisitId) => {
          loadQueue();
          if (reselectVisitId) selectVisit(reselectVisitId);
        }}
        onNotice={(n) => setNotice(n)}
      />

      {bedModalOpen && (
        <InpatientBedModal
          initialVisitId={detail?.visit.id ?? null}
          onClose={() => setBedModalOpen(false)}
          onNotice={(n) => setNotice(n)}
        />
      )}

      {printDoc && detail && (
        <ExamPrintTemplates
          docType={printDoc}
          rxIndex={printRxIdx}
          onClose={() => setPrintDoc(null)}
          data={{
            facilityName: session.facilityName,
            doctorFallback: session.fullName,
            visit: detail.visit,
            clinical: {
              quaTrinh,
              tienSu: payload().tienSuBanThan,
              tienSuGd,
              khamToanThan,
              khamBoPhan,
              tomTat,
              priDiag,
              secDiag,
              huongXuTri,
              huongDieuTri,
              loiDan,
              ngayTaiKham,
              ketQuaDt,
              vitals: {
                pulse: vPulse,
                temp: vTemp,
                sys: vSys,
                dia: vDia,
                resp: vResp,
                spo2: vSpo2,
                weight: vWeight,
                height: vHeight,
                bmi: vBmi,
              },
            },
            orders: detail.orders,
            prescriptions: detail.prescriptions,
          }}
        />
      )}
      {rxWarning && (
        <div style={{ position: 'fixed', inset: 0, background: 'rgba(15,23,42,0.55)', display: 'flex', alignItems: 'center', justifyContent: 'center', zIndex: 1000 }}
          onKeyDown={(e) => { if (e.key === 'Escape') setRxWarning(''); }}>
          <div role="alertdialog" aria-modal="true" aria-labelledby="rx-warning-title" aria-describedby="rx-warning-text"
            style={{ background: '#fff', width: 560, maxWidth: '92vw', border: '2px solid #b91c1c', borderRadius: 6, overflow: 'hidden', boxShadow: '0 12px 40px rgba(0,0,0,0.35)' }}>
            <div id="rx-warning-title" style={{ background: '#b91c1c', color: '#fff', padding: '10px 16px', fontSize: 16, fontWeight: 700 }}>CẢNH BÁO AN TOÀN THUỐC</div>
            <div id="rx-warning-text" style={{ padding: 16, fontSize: 15, lineHeight: 1.5, whiteSpace: 'pre-line' }}>{rxWarning}</div>
            <div style={{ padding: '0 16px 12px', fontSize: 12.5, color: '#475569' }}>Đơn chưa được lưu. Nếu vẫn kê, cảnh báo này sẽ được lưu trên đơn cho dược sĩ thấy.</div>
            <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 8, padding: '10px 16px', borderTop: '1px solid #e2e8f0' }}>
              <button type="button" className="sw-btn" disabled={busy} onClick={() => { setRxWarning(''); saveRx(true); }}>Vẫn kê đơn</button>
              <button type="button" className="sw-btn sw-btn-blue" autoFocus onClick={() => setRxWarning('')}>Quay lại sửa đơn</button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
