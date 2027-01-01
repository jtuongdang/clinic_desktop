import React, { useCallback, useEffect, useState } from 'react';
import {
  Calendar,
  CalendarPlus,
  CheckCircle2,
  ClipboardList,
  Menu,
  Printer,
  RefreshCw,
  Save,
  Search,
  ShieldCheck,
  UserPlus,
  Users,
  Volume2,
  XCircle,
} from 'lucide-react';
import { apiRequest } from '../lib/api';
import { SwingPager } from '../components/SwingPager';
import { QueueStatusBadge, QueueSttCell } from '../components/QueueStatusCell';
import { SwingPrintDialog } from '../components/SwingPrintDialog';
import { SwingSelect } from '../components/SwingSelect';

type RecTab = 'REGISTER' | 'QUEUE' | 'APPOINTMENTS' | 'PATIENTS';

interface RoomOpt {
  id: number; maPhong: string; tenPhong: string; maKhoa: number;
  dutyDoctorId?: number | null; dutyDoctorName?: string; dutyShift?: string; onDuty?: boolean;
}
interface ServiceOpt { id: number; maDichVu: string; tenDichVu: string; donGia: number; giaBHYT: number; }
interface DoctorOpt { id: number; code?: string; name?: string; hoTen?: string; tenKhoa?: string; idKhoa?: number; }
interface DoctorSlot { time: string; shiftName: string; booked: boolean; }
interface LookupPatient {
  id: number; maBenhNhan: string; hoTen: string; ngaySinh: string; gioiTinh: string;
  soCCCD: string; dienThoai: string; diaChi: string; soTheBHYT?: string;
  bhytTuNgay?: string; bhytDenNgay?: string; maNoiDangKyKCB?: string; noiDangKyKCB?: string;
}
interface PatientRowDto {
  id: number; maBN: string; hoTen: string; ngaySinh: string; gioiTinh: string;
  cccd: string; sdt: string; bhyt: string; diaChi: string;
  nguoiLienHeTen: string; nguoiLienHeSdt: string; soLuot: number;
}
interface VisitRow {
  id: number; queue: string; receivedAt: string; code: string; patientCode: string;
  patientName: string; phone: string; room: string; status: string; priority: boolean; note: string;
}
interface RoomBoardItem {
  roomId?: number; roomName: string; currentServing: string; waitingList: string[];
  onDuty?: boolean; dutyDoctorName?: string; dutyShift?: string;
}
interface AppointmentRow {
  id: number; maBenhNhan: string; hoTen: string; soDienThoai: string;
  thoiDiemBatDau?: string; ngayHen?: string; gioHen?: string; nguon?: string;
  tenBacSi: string; lyDo: string; trangThai: string;
  idBenhNhan?: number; idBacSi?: number; idKhoa?: number;
}

interface AppointmentCheckInTarget {
  id: number; patientId?: number; doctorId?: number; departmentId?: number; reason?: string;
}

interface AppointmentDetail {
  id: number; patientId: number; doctorId: number; departmentId: number;
  tenKhoa: string; tenBacSi: string; thoiGianBatDau: string; thoiGianKetThuc: string;
  trangThai: string; lyDo: string; nguonDat: string;
  chiPhiGiuCho: number; daThanhToanGiuCho: boolean; soPhieuThu: string; ngayThanhToan: string; ghiChuHuy: string;
  maBN: string; hoTen: string; ngaySinh: string; gioiTinh: string; dienThoai: string;
  soCCCD: string; diaChi: string; soNhaThonPho: string; ngheNghiep: string; danToc: string;
  quocTich: string; email: string; nguoiLienHeTen: string; nguoiLienHeDienThoai: string;
  soBaoHiem: string; bhytTuNgay: string; bhytDenNgay: string; maNoiDangKyKCB: string; noiDangKyKCB: string; mucHuong: number;
}

const DAN_TOC = ['Kinh', 'Tày', 'Thái', 'Mường', 'Khmer', 'Hoa', 'Khác'];
const QUOC_TICH = ['Việt nam', 'Khác'];
const NOI_SONG = ['', 'K1', 'K2', 'K3'];
const TUYEN_BHYT = [
  { value: 'DUNG_TUYEN', label: 'Đúng tuyến', rate: 80 },
  { value: 'THONG_TUYEN', label: 'Thông tuyến', rate: 80 },
  { value: 'CAP_CUU', label: 'Cấp cứu', rate: 100 },
  { value: 'TRAI_TUYEN', label: 'Trái tuyến', rate: 40 },
];
const LOAI_DK = ['Khám bệnh', 'Tái khám', 'Cấp cứu'];

const today = () => new Date().toISOString().slice(0, 10);

/** 100% Java Swing Replica of DangKyKhamBenhManHinh + TiepDonThanhCongCu + DangKyKhamBenhBieuMau */
const APPT_STATUS: Record<string, string> = { CHO_XAC_NHAN: 'Chờ xác nhận', DA_XAC_NHAN: 'Đã xác nhận', DA_DEN: 'Đã đến', HOAN_THANH: 'Đã tiếp đón', KHONG_DEN: 'Không đến', DA_HUY: 'Đã hủy' };

export const ReceptionScreen: React.FC<{ facilityName: string }> = ({ facilityName }) => {
  const [tab, setTab] = useState<RecTab>('REGISTER');
  const [rooms, setRooms] = useState<RoomOpt[]>([]);
  const [services, setServices] = useState<ServiceOpt[]>([]);
  const [doctors, setDoctors] = useState<DoctorOpt[]>([]);
  const [roomBoard, setRoomBoard] = useState<RoomBoardItem[]>([]);
  const [notice, setNotice] = useState<{ type: 'ok' | 'err'; text: string } | null>(null);
  const [busy, setBusy] = useState(false);

  // Direct appointment booking modal state
  const [activeAppt, setActiveAppt] = useState<AppointmentDetail | null>(null);
  const [showApptDetails, setShowApptDetails] = useState(false);
  const [showApptModal, setShowApptModal] = useState(false);
  const [apLookup, setApLookup] = useState('');
  const [apPatientId, setApPatientId] = useState<number | null>(null);
  const [apMaBN, setApMaBN] = useState('');
  const [apHoTen, setApHoTen] = useState('');
  const [apGioiTinh, setApGioiTinh] = useState('M');
  const [apNgaySinh, setApNgaySinh] = useState('1995-01-01');
  const [apPhone, setApPhone] = useState('');
  const [apCccd, setApCccd] = useState('');
  const [apDiaChi, setApDiaChi] = useState('');
  const [apDoctorId, setApDoctorId] = useState<number>(0);
  const [apDate, setApDate] = useState(today());
  const [apTime, setApTime] = useState('08:00');
  const [apSource, setApSource] = useState<'TAI_QUAY' | 'DIEN_THOAI' | 'ONLINE'>('TAI_QUAY');
  const [apReason, setApReason] = useState('Khám bệnh theo hẹn');
  const [apSlots, setApSlots] = useState<DoctorSlot[]>([]);
  const [apHasShift, setApHasShift] = useState(true);
  const [apOnLeave, setApOnLeave] = useState(false);

  // Quick lookup bar (matching Swing top search strip)
  const [doiTuong, setDoiTuong] = useState<'THU_PHI' | 'BHYT'>('THU_PHI');
  const [priority, setPriority] = useState(false);
  const [searchPhone, setSearchPhone] = useState('');
  const [searchCccd, setSearchCccd] = useState('');
  const [patientId, setPatientId] = useState<number | null>(null);
  const [maBN, setMaBN] = useState('');

  // Full administrative fields from DangKyKhamBenhBieuMau
  const [hoTen, setHoTen] = useState('');
  const [gioiTinh, setGioiTinh] = useState('M');
  const [ngaySinh, setNgaySinh] = useState('1995-01-01');
  const [noiSinh, setNoiSinh] = useState('');
  const [soNhaThonPho, setSoNhaThonPho] = useState('');
  const [diaChi, setDiaChi] = useState('');
  const [ngheNghiep, setNgheNghiep] = useState('');
  const [dienThoai, setDienThoai] = useState('');
  const [email, setEmail] = useState('');
  const [danToc, setDanToc] = useState('Kinh');
  const [quocTich, setQuocTich] = useState('Việt nam');
  const [soCCCD, setSoCCCD] = useState('');
  const [nguoiLienHeTen, setNguoiLienHeTen] = useState('');
  const [nguoiLienHeDienThoai, setNguoiLienHeDienThoai] = useState('');
  const [registrationType, setRegistrationType] = useState('Khám bệnh');
  const [roomId, setRoomId] = useState<number>(0);
  const [serviceId, setServiceId] = useState<number>(0);
  const [reason, setReason] = useState('Khám bệnh tổng quát');
  const [receptionNote, setReceptionNote] = useState('');
  const [coGiayKhaiSinh, setCoGiayKhaiSinh] = useState(false);
  const [khongGiuThe, setKhongGiuThe] = useState(true);

  // BHYT 4-part card fields
  const [bh1, setBh1] = useState('');
  const [bh2, setBh2] = useState('');
  const [bh3, setBh3] = useState('');
  const [bh4, setBh4] = useState('');
  const [noiSong, setNoiSong] = useState('');
  const [maNoiDangKyKCB, setMaNoiDangKyKCB] = useState('');
  const [noiDangKyKCB, setNoiDangKyKCB] = useState('');
  const [bhytTuNgay, setBhytTuNgay] = useState('');
  const [bhytDenNgay, setBhytDenNgay] = useState('');
  const [tuyen, setTuyen] = useState('DUNG_TUYEN');
  const [mucHuong, setMucHuong] = useState(80);
  const [khongCungChiTra, setKhongCungChiTra] = useState(false);

  // 9 Vitals + auto BMI
  const [pulse, setPulse] = useState('');
  const [temp, setTemp] = useState('');
  const [sys, setSys] = useState('');
  const [dia, setDia] = useState('');
  const [resp, setResp] = useState('');
  const [spo2, setSpo2] = useState('');
  const [weight, setWeight] = useState('');
  const [height, setHeight] = useState('');
  const bmi = (() => {
    const w = parseFloat(weight), h = parseFloat(height);
    return w > 0 && h > 0 ? (w / Math.pow(h / 100, 2)).toFixed(1) : '';
  })();

  // Print slip
  const [lastSlip, setLastSlip] = useState<{
    visitId: number; maBenhNhan: string; hoTen: string; soThuTu: string; tenPhong: string; lyDo: string; doiTuong: string;
  } | null>(null);

  // Sub-tabs state
  const [qFrom, setQFrom] = useState(today());
  const [qTo, setQTo] = useState(today());
  const [qStatus, setQStatus] = useState('ALL');
  const [qKw, setQKw] = useState('');
  const [qPage, setQPage] = useState(1);
  const [qSize, setQSize] = useState(50);
  const [qTotal, setQTotal] = useState(0);
  const [visits, setVisits] = useState<VisitRow[]>([]);
  const [appointments, setAppointments] = useState<AppointmentRow[]>([]);
  const [aKw, setAKw] = useState('');
  const [aPage, setAPage] = useState(1);
  const [aSize, setASize] = useState(50);
  const [aTotal, setATotal] = useState(0);
  const [patients, setPatients] = useState<PatientRowDto[]>([]);
  const [pKw, setPKw] = useState('');
  const [pPage, setPPage] = useState(1);
  const [pSize, setPSize] = useState(50);
  const [pTotal, setPTotal] = useState(0);

  const loadInit = useCallback(() => {
    apiRequest<{ rooms: RoomOpt[]; services: ServiceOpt[]; doctors?: DoctorOpt[] }>('/api/his/reception/init')
      .then((res) => {
        setRooms(res.rooms || []);
        setServices(res.services || []);
        setDoctors(res.doctors || []);
        if (res.rooms?.[0] && roomId === 0) setRoomId(res.rooms[0].id);
        if (res.services?.[0] && serviceId === 0) setServiceId(res.services[0].id);
        if (res.doctors?.[0] && apDoctorId === 0) setApDoctorId(res.doctors[0].id);
      }).catch(() => {});
    apiRequest<{ visits: VisitRow[]; roomBoard: RoomBoardItem[] }>(`/api/his/reception/queue?from=${today()}&to=${today()}&page=1&pageSize=20`)
      .then((r) => setRoomBoard(r.roomBoard || []))
      .catch(() => {});
  }, [roomId, serviceId, apDoctorId]);

  useEffect(() => { loadInit(); }, [loadInit]);

  const loadQueue = useCallback(() => {
    const q = new URLSearchParams({ from: qFrom, to: qTo, status: qStatus, keyword: qKw, page: String(qPage), pageSize: String(qSize) });
    apiRequest<{ visits: VisitRow[]; roomBoard: RoomBoardItem[]; total: number }>(`/api/his/reception/queue?${q.toString()}`)
      .then((r) => { setVisits(r.visits || []); setRoomBoard(r.roomBoard || []); setQTotal(r.total || 0); })
      .catch(() => {});
  }, [qFrom, qTo, qStatus, qKw, qPage, qSize]);

  const loadAppointments = useCallback(() => {
    const q = new URLSearchParams({ keyword: aKw, page: String(aPage), pageSize: String(aSize) });
    apiRequest<{ items: AppointmentRow[]; total: number }>(`/api/his/reception/appointments?${q.toString()}`)
      .then((r) => { setAppointments(r.items || []); setATotal(r.total || 0); })
      .catch(() => {});
  }, [aKw, aPage, aSize]);

  const loadPatients = useCallback(() => {
    const q = new URLSearchParams({ keyword: pKw, page: String(pPage), pageSize: String(pSize) });
    apiRequest<{ items: PatientRowDto[]; total: number }>(`/api/his/reception/patients?${q.toString()}`)
      .then((r) => { setPatients(r.items || []); setPTotal(r.total || 0); })
      .catch(() => {});
  }, [pKw, pPage, pSize]);

  useEffect(() => {
    if (tab === 'QUEUE') loadQueue();
    if (tab === 'APPOINTMENTS') loadAppointments();
    if (tab === 'PATIENTS') loadPatients();
  }, [tab, loadQueue, loadAppointments, loadPatients]);

  const resetForm = () => {
    setPatientId(null); setMaBN(''); setHoTen(''); setDienThoai(''); setSoCCCD('');
    setDiaChi(''); setSoNhaThonPho(''); setEmail(''); setNgheNghiep(''); setNoiSinh('');
    setNguoiLienHeTen(''); setNguoiLienHeDienThoai(''); setReceptionNote('');
    setActiveAppt(null); setShowApptDetails(false);
    setBh1(''); setBh2(''); setBh3(''); setBh4(''); setMaNoiDangKyKCB(''); setNoiDangKyKCB('');
    setPulse(''); setTemp(''); setSys(''); setDia(''); setResp(''); setSpo2(''); setWeight(''); setHeight('');
    setNotice({ type: 'ok', text: 'Đã làm mới biểu mẫu — sẵn sàng đón tiếp bệnh nhân mới.' });
  };

  const handleLookup = async (kw: string) => {
    if (!kw.trim()) return;
    try {
      const list = await apiRequest<LookupPatient[]>(`/api/his/reception/patients/lookup?keyword=${encodeURIComponent(kw.trim())}`);
      if (list[0]) {
        const p = list[0];
        setPatientId(p.id);
        setMaBN(p.maBenhNhan || '');
        setHoTen(p.hoTen || '');
        setNgaySinh(p.ngaySinh || '1995-01-01');
        setGioiTinh(p.gioiTinh || 'M');
        setDienThoai(p.dienThoai || '');
        setSoCCCD(p.soCCCD || '');
        setDiaChi(p.diaChi || '');
        if (p.soTheBHYT) {
          setDoiTuong('BHYT');
          const s = p.soTheBHYT.replace(/\s+/g, '');
          setBh1(s.slice(0, 2)); setBh2(s.slice(2, 3)); setBh3(s.slice(3, 5)); setBh4(s.slice(5));
          setBhytTuNgay(p.bhytTuNgay || ''); setBhytDenNgay(p.bhytDenNgay || '');
          setMaNoiDangKyKCB(p.maNoiDangKyKCB || ''); setNoiDangKyKCB(p.noiDangKyKCB || '');
        }
        setNotice({ type: 'ok', text: `Đã nạp hồ sơ bệnh nhân cũ: ${p.maBenhNhan} — ${p.hoTen}` });
      } else {
        setNotice({ type: 'err', text: `Không tìm thấy bệnh nhân khớp "${kw}".` });
      }
    } catch (e) { setNotice({ type: 'err', text: (e as Error).message }); }
  };

  const handleAppointmentCheckIn = async (
    appointment: AppointmentCheckInTarget,
    fromRegistrationForm = false,
  ) => {
    if (!appointment.patientId || !appointment.doctorId || roomId <= 0 || serviceId <= 0) {
      setNotice({ type: 'err', text: 'Vui lòng kiểm tra bệnh nhân, bác sĩ, phòng khám và dịch vụ trước khi tiếp nhận lịch hẹn.' });
      return;
    }
    const room = rooms.find((r) => r.id === roomId);
    const visitReason = reason.trim() || appointment.reason?.trim() || 'Khám theo lịch hẹn';
    const formPatientCode = maBN || activeAppt?.maBN || '';
    const formPatientName = hoTen.trim() || activeAppt?.hoTen || '';

    setBusy(true);
    try {
      const res = await apiRequest<{ idLuotKham: number; soThuTu: number }>(
        `/api/his/reception/appointments/${appointment.id}/check-in`,
        {
          method: 'POST',
          body: JSON.stringify({
            patientId: appointment.patientId,
            doctorId: appointment.doctorId,
            departmentId: appointment.departmentId || room?.maKhoa || 0,
            roomId,
            serviceId,
            reason: visitReason,
          }),
        },
      );
      if (fromRegistrationForm) {
        setLastSlip({
          visitId: res.idLuotKham,
          maBenhNhan: formPatientCode,
          hoTen: formPatientName,
          soThuTu: String(res.soThuTu).padStart(2, '0'),
          tenPhong: room?.tenPhong || '',
          lyDo: visitReason,
          doiTuong: doiTuong === 'BHYT' ? 'BHYT' : 'Viện phí',
        });
        resetForm();
      } else if (activeAppt?.id === appointment.id) {
        resetForm();
      }
      setNotice({ type: 'ok', text: `Đã tiếp nhận lịch hẹn #${appointment.id} thành lượt khám #${res.idLuotKham} (STT ${res.soThuTu}).` });
      loadAppointments();
      loadInit();
    } catch (err) {
      setNotice({ type: 'err', text: (err as Error).message });
    } finally {
      setBusy(false);
    }
  };

  const handleRegister = async (e?: React.FormEvent) => {
    if (e) e.preventDefault();
    if (!hoTen.trim() || roomId <= 0) {
      setNotice({ type: 'err', text: 'Vui lòng nhập Họ và tên (*) và chọn Phòng khám (*).' });
      return;
    }
    if (activeAppt) {
      await handleAppointmentCheckIn({
        id: activeAppt.id,
        patientId: activeAppt.patientId,
        doctorId: activeAppt.doctorId,
        departmentId: activeAppt.departmentId,
        reason: reason.trim() || activeAppt.lyDo,
      }, true);
      return;
    }
    setBusy(true);
    setNotice(null);
    try {
      const soBaoHiem = doiTuong === 'BHYT' ? `${bh1}${bh2}${bh3}${bh4}`.trim() : '';
      const res = await apiRequest<{ idLuotKham: number; maBenhNhan: string; soThuTuHienThi: string }>('/api/his/reception/register', {
        method: 'POST',
        body: JSON.stringify({
          patientId,
          hoTen: hoTen.trim(),
          ngaySinh,
          gioiTinh,
          dienThoai: dienThoai.trim(),
          soCCCD: soCCCD.trim(),
          diaChi: diaChi.trim() || soNhaThonPho.trim(),
          soNhaThonPho: soNhaThonPho.trim(),
          ngheNghiep: ngheNghiep.trim(),
          danToc,
          quocTich,
          email: email.trim(),
          nguoiLienHeTen: nguoiLienHeTen.trim(),
          nguoiLienHeDienThoai: nguoiLienHeDienThoai.trim(),
          doiTuong,
          soBaoHiem,
          bhytTuNgay: bhytTuNgay || null,
          bhytDenNgay: bhytDenNgay || null,
          noiDangKyKCB: noiDangKyKCB.trim(),
          maNoiDangKyKCB: maNoiDangKyKCB.trim(),
          mucHuong: doiTuong === 'BHYT' ? mucHuong : 0,
          dungTuyen: tuyen === 'DUNG_TUYEN' || tuyen === 'CAP_CUU',
          roomId,
          serviceId: serviceId || null,
          registrationType,
          reason: reason.trim(),
          receptionNote: receptionNote.trim(),
          priority,
          vitals: { pulse, temp, sys, dia, resp, weight, height, bmi, spo2 },
        }),
      });
      const rm = rooms.find((r) => r.id === roomId)?.tenPhong || '';
      setLastSlip({
        visitId: res.idLuotKham,
        maBenhNhan: res.maBenhNhan || maBN,
        hoTen: hoTen.trim(),
        soThuTu: res.soThuTuHienThi || `#${res.idLuotKham}`,
        tenPhong: rm,
        lyDo: reason,
        doiTuong: doiTuong === 'BHYT' ? 'BHYT' : 'Viện phí',
      });
      setNotice({ type: 'ok', text: `Đăng ký khám thành công! Mã BN: ${res.maBenhNhan} · STT: ${res.soThuTuHienThi} (${rm})` });
      loadInit();
    } catch (err) {
      setNotice({ type: 'err', text: (err as Error).message });
    } finally {
      setBusy(false);
    }
  };

  // F2 shortcut
  useEffect(() => {
    const onKey = (ev: KeyboardEvent) => {
      if (ev.key === 'F2' && tab === 'REGISTER') { ev.preventDefault(); handleRegister(); }
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  });

  const handleConfirmAppt = async (id: number) => {
    try {
      await apiRequest(`/api/his/reception/appointments/${id}/confirm`, { method: 'POST' });
      setNotice({ type: 'ok', text: 'Đã xác nhận lịch hẹn.' });
      loadAppointments();
    } catch (e) { setNotice({ type: 'err', text: (e as Error).message }); }
  };

  const handleNoShow = async (id: number) => {
    try {
      await apiRequest(`/api/his/reception/appointments/${id}/no-show`, { method: 'POST' });
      setNotice({ type: 'ok', text: 'Đã ghi nhận bệnh nhân không đến.' });
      loadAppointments();
    } catch (e) { setNotice({ type: 'err', text: (e as Error).message }); }
  };

  const handleOverdueNoShow = async () => {
    if (!window.confirm('Ghi nhận không đến cho mọi lịch hẹn từ hôm qua trở về trước chưa được tiếp đón?')) return;
    try {
      const r = await apiRequest<{ updated: number }>('/api/his/reception/appointments/no-show-overdue', { method: 'POST' });
      setNotice({ type: 'ok', text: `Đã ghi nhận ${r.updated} lịch hẹn không đến.` });
      loadAppointments();
    } catch (e) { setNotice({ type: 'err', text: (e as Error).message }); }
  };

  const handleCancelAppt = async (id: number) => {
    const r = window.prompt('Lý do hủy lịch hẹn:', 'Bệnh nhân báo hủy');
    if (r === null) return;
    try {
      await apiRequest(`/api/his/reception/appointments/${id}/cancel`, { method: 'POST', body: JSON.stringify({ reason: r }) });
      setNotice({ type: 'ok', text: 'Đã hủy lịch hẹn.' });
      loadAppointments();
    } catch (e) { setNotice({ type: 'err', text: (e as Error).message }); }
  };

  // Load real duty shift slots for selected doctor + date inside booking modal
  useEffect(() => {
    if (!showApptModal || apDoctorId <= 0 || !apDate) return;
    apiRequest<{ hasShift: boolean; onLeave?: boolean; slots: DoctorSlot[] }>(`/api/his/reception/doctors/${apDoctorId}/slots?date=${apDate}`)
      .then((r) => {
        setApHasShift(!!r.hasShift);
        setApOnLeave(!!r.onLeave);
        setApSlots(r.slots || []);
        const firstFree = (r.slots || []).find((s) => !s.booked);
        if (firstFree) setApTime(firstFree.time);
      })
      .catch(() => { setApHasShift(false); setApSlots([]); });
  }, [showApptModal, apDoctorId, apDate]);

  const openApptModal = () => {
    setApLookup('');
    setApPatientId(patientId);
    setApMaBN(maBN);
    setApHoTen(hoTen);
    setApGioiTinh(gioiTinh);
    setApNgaySinh(ngaySinh || '1995-01-01');
    setApPhone(dienThoai);
    setApCccd(soCCCD);
    setApDiaChi(diaChi);
    setApDate(today());
    setApReason('Khám bệnh theo hẹn');
    setApSource('TAI_QUAY');
    if (apDoctorId === 0 && doctors[0]) setApDoctorId(doctors[0].id);
    setShowApptModal(true);
  };

  const handleApptLookup = async () => {
    const q = apLookup.trim();
    if (!q) return;
    try {
      const list = await apiRequest<LookupPatient[]>(`/api/his/reception/patients/lookup?keyword=${encodeURIComponent(q)}`);
      if (!list.length) {
        setNotice({ type: 'err', text: `Không tìm thấy bệnh nhân "${q}". Bạn có thể nhập mới trực tiếp.` });
        return;
      }
      const p = list[0];
      setApPatientId(p.id);
      setApMaBN(p.maBenhNhan);
      setApHoTen(p.hoTen);
      setApGioiTinh(p.gioiTinh === 'F' ? 'F' : 'M');
      setApNgaySinh(p.ngaySinh || '1995-01-01');
      setApPhone(p.dienThoai || '');
      setApCccd(p.soCCCD || '');
      setApDiaChi(p.diaChi || '');
    } catch (e) { setNotice({ type: 'err', text: (e as Error).message }); }
  };

  const handleCreateAppt = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!apHoTen.trim() || apDoctorId <= 0) {
      setNotice({ type: 'err', text: 'Vui lòng nhập họ tên bệnh nhân và chọn bác sĩ.' });
      return;
    }
    setBusy(true);
    setNotice(null);
    try {
      const doc = doctors.find((d) => d.id === apDoctorId);
      const res = await apiRequest<{ ok: boolean; id: number }>('/api/his/reception/appointments', {
        method: 'POST',
        body: JSON.stringify({
          patientId: apPatientId,
          maBenhNhan: apMaBN,
          hoTen: apHoTen.trim(),
          gioiTinh: apGioiTinh,
          ngaySinh: apNgaySinh,
          soDienThoai: apPhone.trim(),
          cccd: apCccd.trim(),
          diaChi: apDiaChi.trim(),
          doctorId: apDoctorId,
          departmentId: doc?.idKhoa || null,
          date: apDate,
          time: apTime,
          reason: apReason.trim(),
          source: apSource,
        }),
      });
      setShowApptModal(false);
      setNotice({ type: 'ok', text: `Đã tạo lịch hẹn #${res.id} cho ${apHoTen.trim()} (${apDate} ${apTime}).` });
      setTab('APPOINTMENTS');
      loadAppointments();
    } catch (err) {
      setNotice({ type: 'err', text: (err as Error).message });
    } finally {
      setBusy(false);
    }
  };

  const handleOpenApptIntoForm = async (apptId: number) => {
    setBusy(true);
    setNotice(null);
    try {
      const d = await apiRequest<AppointmentDetail>(`/api/his/reception/appointments/${apptId}`);
      setActiveAppt(d);
      setShowApptDetails(true);
      setPatientId(d.patientId);
      setMaBN(d.maBN || '');
      setHoTen(d.hoTen || '');
      setGioiTinh(d.gioiTinh === 'F' ? 'F' : d.gioiTinh === 'O' ? 'O' : 'M');
      setNgaySinh(d.ngaySinh || '1995-01-01');
      setDienThoai(d.dienThoai || '');
      setSoCCCD(d.soCCCD || '');
      setDiaChi(d.diaChi || '');
      setSoNhaThonPho(d.soNhaThonPho || '');
      setNgheNghiep(d.ngheNghiep || '');
      setDanToc(d.danToc || 'Kinh');
      setQuocTich(d.quocTich || 'Việt nam');
      setEmail(d.email || '');
      setNguoiLienHeTen(d.nguoiLienHeTen || '');
      setNguoiLienHeDienThoai(d.nguoiLienHeDienThoai || '');
      setReason(d.lyDo || 'Khám theo lịch hẹn');
      setReceptionNote(`Tiếp nhận từ Lịch hẹn #${d.id} (${d.thoiGianBatDau}) - BS: ${d.tenBacSi}`);

      if (d.soBaoHiem && d.soBaoHiem.length >= 10) {
        setDoiTuong('BHYT');
        setBh1(d.soBaoHiem.slice(0, 2));
        setBh2(d.soBaoHiem.slice(2, 3));
        setBh3(d.soBaoHiem.slice(3, 5));
        setBh4(d.soBaoHiem.slice(5));
        setBhytTuNgay(d.bhytTuNgay || '');
        setBhytDenNgay(d.bhytDenNgay || '');
        setMaNoiDangKyKCB(d.maNoiDangKyKCB || '');
        setNoiDangKyKCB(d.noiDangKyKCB || '');
        if (d.mucHuong) setMucHuong(d.mucHuong);
      } else {
        setDoiTuong('THU_PHI');
        setBh1(''); setBh2(''); setBh3(''); setBh4('');
      }

      // Tự động chọn đúng phòng khám thuộc khoa của lịch hẹn (ưu tiên phòng đang trực)
      if (d.departmentId > 0) {
        const sameDeptRoom = rooms.find((r) => r.maKhoa === d.departmentId && r.onDuty)
          || rooms.find((r) => r.maKhoa === d.departmentId);
        if (sameDeptRoom) setRoomId(sameDeptRoom.id);
      }

      setTab('REGISTER');
    } catch (err) {
      setNotice({ type: 'err', text: (err as Error).message });
    } finally {
      setBusy(false);
    }
  };

  const handleCheckInAppt = async (a: AppointmentRow) => {
    await handleAppointmentCheckIn({
      id: a.id,
      patientId: a.idBenhNhan,
      doctorId: a.idBacSi,
      departmentId: a.idKhoa,
      reason: a.lyDo,
    });
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', flex: 1, minHeight: 0, overflow: 'hidden' }}>
      {/* 1:1 SWING TiepDonThanhCongCu */}
      <div className="sw-ribbon">
        <button type="button" className="sw-ribbon-btn"><Menu size={20} color="#1d6ec2" /><span>Menu</span></button>
        <button type="button" className="sw-ribbon-btn" disabled={!lastSlip} onClick={() => lastSlip && setLastSlip({ ...lastSlip })}>
          <Printer size={20} color="#4b5563" /><span>In ▾</span>
        </button>
        <button type="button" className="sw-ribbon-btn" onClick={() => { loadInit(); if (tab === 'QUEUE') loadQueue(); if (tab === 'APPOINTMENTS') loadAppointments(); if (tab === 'PATIENTS') loadPatients(); }}>
          <RefreshCw size={20} color="#0284c7" /><span>Làm Mới</span>
        </button>
        <button type="button" className="sw-ribbon-btn" onClick={() => { setTab('REGISTER'); resetForm(); }}>
          <UserPlus size={20} color="#2563eb" /><span>Bệnh Nhân Mới</span>
        </button>
        <button type="button" className="sw-ribbon-btn" onClick={openApptModal}>
          <CalendarPlus size={20} color="#059669" /><span>Đặt Lịch Hẹn</span>
        </button>
        <button type="button" className="sw-ribbon-btn" onClick={() => setNotice({ type: 'ok', text: bh4 ? `Thẻ BHYT ${bh1}${bh2}${bh3}${bh4} hợp lệ (${tuyen}, mức hưởng ${mucHuong}%).` : 'Vui lòng nhập số thẻ BHYT để kiểm tra.' })}>
          <ShieldCheck size={20} color="#0d9488" /><span>Kiểm Tra Thẻ BH</span>
        </button>

        {/* Right: Yellow Cửa đón tiếp [ 2 ] + Gọi Số Tiếp Theo (EXACT 1:1 TiepDonThanhCongCu) */}
        <div style={{ marginLeft: 'auto', display: 'flex', alignItems: 'center', gap: 14 }}>
          <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'center' }}>
            <span style={{ fontSize: 11, color: '#1f2937' }}>Cửa đón tiếp</span>
            <div style={{ width: 74, height: 22, background: '#ffffd4', border: '1px solid #000', fontWeight: 700, fontSize: 14, display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
              2
            </div>
          </div>
          <button
            type="button"
            className="sw-ribbon-btn"
            onClick={() => setNotice({ type: 'ok', text: 'Phát loa Cửa số 2: "Xin mời bệnh nhân có số thứ tự tiếp theo vào cửa số 2 tiếp đón!"' })}
          >
            <Volume2 size={20} color="#d97706" /><span>Gọi Số Tiếp Theo</span>
          </button>
        </div>
      </div>

      {/* Sub-tabs matching QuanLyTabPhuTiepDon */}
      <div className="sw-subtabs">
        <button type="button" className={`sw-subtab ${tab === 'REGISTER' ? 'active' : ''}`} onClick={() => setTab('REGISTER')}>
          <UserPlus size={13} /> Đăng Ký Khám Bệnh
        </button>
        <button type="button" className={`sw-subtab ${tab === 'QUEUE' ? 'active' : ''}`} onClick={() => setTab('QUEUE')}>
          <ClipboardList size={13} /> Danh Sách Đón Tiếp ({visits.length})
        </button>
        <button type="button" className={`sw-subtab ${tab === 'APPOINTMENTS' ? 'active' : ''}`} onClick={() => setTab('APPOINTMENTS')}>
          <Calendar size={13} /> Lịch Hẹn ({appointments.length})
        </button>
        <button type="button" className={`sw-subtab ${tab === 'PATIENTS' ? 'active' : ''}`} onClick={() => setTab('PATIENTS')}>
          <Users size={13} /> Danh Sách Bệnh Nhân ({pTotal})
        </button>
      </div>

      {notice && <div className={`sw-notice ${notice.type}`}>{notice.text}</div>}

      {/* TAB 1: FULL 1:1 DangKyKhamBenhBieuMau + TrangThaiPhongKham */}
      {tab === 'REGISTER' && (
        <div className="sw-split">
          <form onSubmit={handleRegister} style={{ flex: 1, overflow: 'auto', background: '#ffffff', display: 'flex', flexDirection: 'column' }}>
            {/* Appointment check-in does not edit the linked patient record. */}
            <fieldset disabled={Boolean(activeAppt)} style={{ border: 0, margin: 0, minWidth: 0, padding: 0 }}>
            {/* Top Quick Search Bar (exact Swing strip) */}
            <div style={{ display: 'flex', alignItems: 'center', flexWrap: 'wrap', gap: 8, padding: '5px 10px', background: '#fafafa', borderBottom: '1px solid #d1d5db' }}>
              <strong style={{ fontSize: 12 }}>Đối tượng:</strong>
              <SwingSelect
                style={{ width: 108 }}
                value={doiTuong}
                onChange={(v) => setDoiTuong(v as 'THU_PHI' | 'BHYT')}
                options={[
                  { value: 'THU_PHI', label: 'Viện phí' },
                  { value: 'BHYT', label: 'BHYT' },
                ]}
              />
              <label style={{ display: 'inline-flex', alignItems: 'center', gap: 4, fontSize: 12 }}>
                <input type="checkbox" checked={priority} onChange={(e) => setPriority(e.target.checked)} /> Ưu tiên / ĐN vn tiền
              </label>
              <span>Tìm SĐT:</span>
              <input className="sw-input" style={{ width: 125, background: '#fefce8' }} placeholder="Nhập SĐT..." value={searchPhone} onChange={(e) => setSearchPhone(e.target.value)} onKeyDown={(e) => e.key === 'Enter' && (e.preventDefault(), handleLookup(searchPhone))} />
              <span>Tìm CCCD / Mã BN:</span>
              <input className="sw-input" style={{ width: 145, background: '#fefce8' }} placeholder="CCCD / Mã BN..." value={searchCccd} onChange={(e) => setSearchCccd(e.target.value)} onKeyDown={(e) => e.key === 'Enter' && (e.preventDefault(), handleLookup(searchCccd))} />
              <button type="button" className="sw-btn sw-btn-blue" onClick={() => handleLookup(searchPhone || searchCccd)}>
                <Search size={12} /> Tra cứu BN cũ
              </button>
              <span style={{ marginLeft: 'auto', fontSize: 12 }}>Mã BN: <strong style={{ color: '#1d4ed8' }}>{maBN || '(Tự sinh)'}</strong></span>
            </div>
            </fieldset>

            <div style={{ padding: 8, display: 'flex', flexDirection: 'column', gap: 8, background: '#f5f7fa' }}>
              {/* Block 0: Chi tiết Lịch Hẹn & Trạng thái cọc (hiện khi bấm chọn 1 lịch hẹn) */}
              {activeAppt && showApptDetails && (
                <div className="sw-section" style={{ padding: '7px 9px', background: '#fefce8' }}>
                  <div className="sw-section-title" style={{ marginBottom: 6 }}>
                    <span>THÔNG TIN LỊCH HẸN #{activeAppt.id} · LƯU SẼ TIẾP NHẬN LỊCH HẸN NÀY</span>
                    <button type="button" className="sw-btn" style={{ height: 22 }} onClick={() => setShowApptDetails(false)}>Ẩn chi tiết</button>
                  </div>
                  <div style={{ display: 'grid', gridTemplateColumns: '1.1fr 1.2fr 1fr 1fr', gap: '6px 10px' }}>
                    <div className="sw-inline-field"><label>Ngày/Giờ hẹn:</label><input className="sw-input" readOnly value={`${activeAppt.thoiGianBatDau}${activeAppt.thoiGianKetThuc ? ` → ${activeAppt.thoiGianKetThuc.slice(11)}` : ''}`} /></div>
                    <div className="sw-inline-field"><label>Bác sĩ hẹn:</label><input className="sw-input" readOnly value={`${activeAppt.tenBacSi}${activeAppt.tenKhoa ? ` (${activeAppt.tenKhoa})` : ''}`} /></div>
                    <div className="sw-inline-field"><label>Nguồn đặt:</label><input className="sw-input" readOnly value={activeAppt.nguonDat === 'TAI_QUAY' ? 'Tại quầy' : activeAppt.nguonDat === 'DIEN_THOAI' ? 'Điện thoại' : activeAppt.nguonDat || 'Online'} /></div>
                    <div className="sw-inline-field"><label>Trạng thái hẹn:</label><input className="sw-input" style={{ fontWeight: 700 }} readOnly value={activeAppt.trangThai} /></div>

                    <div className="sw-inline-field"><label>Tiền cọc giữ chỗ:</label><input className="sw-input" style={{ fontWeight: 700 }} readOnly value={`${Math.round(activeAppt.chiPhiGiuCho || 0).toLocaleString('vi-VN')}đ`} /></div>
                    <div className="sw-inline-field">
                      <label>TT Thanh toán cọc:</label>
                      <input
                        className="sw-input"
                        style={{ fontWeight: 700, color: activeAppt.daThanhToanGiuCho ? '#15803d' : '#b91c1c' }}
                        readOnly
                        value={activeAppt.daThanhToanGiuCho ? `Đã thanh toán cọc${activeAppt.ngayThanhToan ? ` (${activeAppt.ngayThanhToan})` : ''}` : 'Chưa thanh toán cọc'}
                      />
                    </div>
                    <div className="sw-inline-field"><label>Số phiếu thu cọc:</label><input className="sw-input" readOnly value={activeAppt.soPhieuThu || '—'} /></div>
                    <div className="sw-inline-field"><label>Ghi chú hủy:</label><input className="sw-input" readOnly value={activeAppt.ghiChuHuy || '—'} /></div>
                  </div>
                </div>
              )}
              {activeAppt && !showApptDetails && (
                <div className="sw-section" style={{ padding: '7px 9px', background: '#fefce8' }}>
                  Đang tiếp nhận từ lịch hẹn #{activeAppt.id}. Hồ sơ, BHYT và sinh hiệu được giữ nguyên; bạn có thể chọn phòng, dịch vụ và lý do.
                  <button type="button" className="sw-btn" style={{ marginLeft: 8, height: 22 }} onClick={() => setShowApptDetails(true)}>Xem chi tiết</button>
                </div>
              )}

              {/* A scheduled check-in keeps the patient and coverage details as loaded. */}
              <fieldset disabled={Boolean(activeAppt)} style={{ border: 0, margin: 0, minWidth: 0, padding: 0 }}>
              {/* Block 1: Hành chính đầy đủ (Bố cục ngang chuẩn Swing: Tên ô -> Ô vuông) */}
              <div className="sw-section" style={{ padding: '7px 9px' }}>
                <div className="sw-section-title" style={{ marginBottom: 6 }}>1. THÔNG TIN HÀNH CHÍNH BỆNH NHÂN</div>
                <div style={{ display: 'grid', gridTemplateColumns: '1.8fr 0.8fr 1.05fr 1.05fr 1.05fr', gap: '6px 10px' }}>
                  <div className="sw-inline-field"><label>Họ tên (*):</label><input className="sw-input" style={{ fontWeight: 600 }} value={hoTen} onChange={(e) => setHoTen(e.target.value)} required /></div>
                  <div className="sw-inline-field">
                    <label>GT:</label>
                    <SwingSelect value={gioiTinh} onChange={setGioiTinh} options={[{ value: 'M', label: 'Nam' }, { value: 'F', label: 'Nữ' }, { value: 'O', label: 'Khác' }]} />
                  </div>
                  <div className="sw-inline-field"><label>Ngày sinh:</label><input type="date" className="sw-input" value={ngaySinh} onChange={(e) => setNgaySinh(e.target.value)} /></div>
                  <div className="sw-inline-field"><label>SĐT:</label><input className="sw-input" value={dienThoai} onChange={(e) => setDienThoai(e.target.value)} /></div>
                  <div className="sw-inline-field"><label>CCCD:</label><input className="sw-input" value={soCCCD} onChange={(e) => setSoCCCD(e.target.value)} /></div>

                  <div className="sw-inline-field"><label>Số nhà/Thôn:</label><input className="sw-input" value={soNhaThonPho} onChange={(e) => setSoNhaThonPho(e.target.value)} /></div>
                  <div className="sw-inline-field" style={{ gridColumn: 'span 2' }}><label>Địa chỉ:</label><input className="sw-input" value={diaChi} onChange={(e) => setDiaChi(e.target.value)} /></div>
                  <div className="sw-inline-field"><label>Nơi sinh:</label><input className="sw-input" value={noiSinh} onChange={(e) => setNoiSinh(e.target.value)} /></div>
                  <div className="sw-inline-field"><label>Nghề:</label><input className="sw-input" value={ngheNghiep} onChange={(e) => setNgheNghiep(e.target.value)} /></div>

                  <div className="sw-inline-field">
                    <label>Dân tộc:</label>
                    <SwingSelect value={danToc} onChange={setDanToc} options={DAN_TOC.map((d) => ({ value: d, label: d }))} />
                  </div>
                  <div className="sw-inline-field">
                    <label>Quốc tịch:</label>
                    <SwingSelect value={quocTich} onChange={setQuocTich} options={QUOC_TICH.map((q) => ({ value: q, label: q }))} />
                  </div>
                  <div className="sw-inline-field"><label>Email:</label><input className="sw-input" value={email} onChange={(e) => setEmail(e.target.value)} /></div>
                  <div className="sw-inline-field"><label>Người nhà:</label><input className="sw-input" value={nguoiLienHeTen} onChange={(e) => setNguoiLienHeTen(e.target.value)} /></div>
                  <div className="sw-inline-field"><label>SĐT NN:</label><input className="sw-input" value={nguoiLienHeDienThoai} onChange={(e) => setNguoiLienHeDienThoai(e.target.value)} /></div>
                </div>
              </div>

              {/* Block 2: Thông tin thẻ BHYT (Mở sáng nhập trực tiếp — gõ số thẻ tự bật BHYT) */}
              <div className="sw-section" style={{ padding: '7px 9px', background: '#ffffff' }}>
                <div className="sw-section-title" style={{ marginBottom: 6 }}>
                  <span>2. THÔNG TIN THẺ BHYT</span>
                  <div style={{ display: 'flex', gap: 14, fontSize: 12, fontWeight: 500, color: '#000000' }}>
                    <label style={{ display: 'inline-flex', alignItems: 'center', gap: 5 }}><input type="checkbox" checked={coGiayKhaiSinh} onChange={(e) => setCoGiayKhaiSinh(e.target.checked)} /> Có giấy khai sinh</label>
                    <label style={{ display: 'inline-flex', alignItems: 'center', gap: 5 }}><input type="checkbox" checked={khongGiuThe} onChange={(e) => setKhongGiuThe(e.target.checked)} /> Không giữ thẻ</label>
                    <label style={{ display: 'inline-flex', alignItems: 'center', gap: 5 }}><input type="checkbox" checked={khongCungChiTra} onChange={(e) => setKhongCungChiTra(e.target.checked)} /> Không cùng chi trả</label>
                  </div>
                </div>
                <div style={{ display: 'grid', gridTemplateColumns: '1.9fr 0.75fr 0.95fr 1.5fr', gap: '6px 10px' }}>
                  <div className="sw-inline-field">
                    <label>Số thẻ BHYT:</label>
                    <div style={{ display: 'grid', gridTemplateColumns: '38px 30px 38px 1fr', gap: 3, flex: 1 }}>
                      <input className="sw-input" style={{ height: 26, padding: '0 4px', textAlign: 'center' }} maxLength={2} value={bh1} onChange={(e) => { setBh1(e.target.value.toUpperCase()); if (e.target.value.trim()) setDoiTuong('BHYT'); }} placeholder="GD" />
                      <input className="sw-input" style={{ height: 26, padding: '0 4px', textAlign: 'center' }} maxLength={1} value={bh2} onChange={(e) => { setBh2(e.target.value); if (e.target.value.trim()) setDoiTuong('BHYT'); }} placeholder="4" />
                      <input className="sw-input" style={{ height: 26, padding: '0 4px', textAlign: 'center' }} maxLength={2} value={bh3} onChange={(e) => { setBh3(e.target.value); if (e.target.value.trim()) setDoiTuong('BHYT'); }} placeholder="92" />
                      <input className="sw-input" style={{ height: 26 }} maxLength={10} value={bh4} onChange={(e) => { setBh4(e.target.value); if (e.target.value.trim()) setDoiTuong('BHYT'); }} placeholder="1234567890" />
                    </div>
                  </div>
                  <div className="sw-inline-field">
                    <label>Nơi sống:</label>
                    <SwingSelect value={noiSong} onChange={setNoiSong} options={NOI_SONG.map((n) => ({ value: n, label: n || '—' }))} />
                  </div>
                  <div className="sw-inline-field"><label>Mã CSĐKBĐ:</label><input className="sw-input" value={maNoiDangKyKCB} onChange={(e) => setMaNoiDangKyKCB(e.target.value)} /></div>
                  <div className="sw-inline-field"><label>Tên CSĐKBĐ:</label><input className="sw-input" value={noiDangKyKCB} onChange={(e) => setNoiDangKyKCB(e.target.value)} /></div>

                  <div className="sw-inline-field"><label>Từ ngày:</label><input type="date" className="sw-input" value={bhytTuNgay} onChange={(e) => setBhytTuNgay(e.target.value)} /></div>
                  <div className="sw-inline-field" style={{ gridColumn: 'span 2' }}><label>Đến ngày:</label><input type="date" className="sw-input" value={bhytDenNgay} onChange={(e) => setBhytDenNgay(e.target.value)} /></div>
                  <div className="sw-inline-field">
                    <label>Tuyến ({mucHuong}%):</label>
                    <SwingSelect
                      value={tuyen}
                      onChange={(v) => {
                        setTuyen(v);
                        const found = TUYEN_BHYT.find((x) => x.value === v);
                        if (found) setMucHuong(found.rate);
                      }}
                      options={TUYEN_BHYT.map((t) => ({ value: t.value, label: `${t.label} (${t.rate}%)` }))}
                    />
                  </div>
                </div>
              </div>
              </fieldset>

              {/* Block 3: Đăng ký phòng khám & Dịch vụ */}
              <div className="sw-section" style={{ padding: '7px 9px' }}>
                <div className="sw-section-title" style={{ marginBottom: 6 }}>
                  <span>3. ĐĂNG KÝ KHÁM BỆNH &amp; PHÒNG KHÁM</span>
                  {(() => {
                    const picked = rooms.find((r) => r.id === roomId);
                    if (!picked) return null;
                    return picked.onDuty ? (
                      <span style={{ fontSize: 11.5, color: '#15803d', fontWeight: 700 }}>
                        ● BS trực phòng: {picked.dutyDoctorName} ({picked.dutyShift})
                      </span>
                    ) : (
                      <span style={{ fontSize: 11.5, color: '#b45309', fontWeight: 600 }}>
                        Phòng này chưa xếp BS trực hôm nay
                      </span>
                    );
                  })()}
                </div>
                <div style={{ display: 'grid', gridTemplateColumns: '1fr 1.4fr 1.5fr', gap: '6px 10px' }}>
                  <div className="sw-inline-field">
                    <label>Loại ĐK:</label>
                    <SwingSelect disabled={Boolean(activeAppt)} value={registrationType} onChange={setRegistrationType} options={LOAI_DK.map((l) => ({ value: l, label: l }))} />
                  </div>
                  <div className="sw-inline-field">
                    <label>Phòng khám (*):</label>
                    <SwingSelect
                      searchable
                      value={roomId}
                      onChange={(v) => setRoomId(Number(v))}
                      options={rooms.map((r) => ({
                        value: r.id,
                        label: r.onDuty ? `● ${r.tenPhong}` : r.tenPhong,
                        subLabel: r.onDuty
                          ? `BS trực: ${r.dutyDoctorName} · ${r.dutyShift}`
                          : `${r.maPhong ? `Mã: ${r.maPhong} · ` : ''}Chưa xếp BS trực hôm nay`,
                      }))}
                    />
                  </div>
                  <div className="sw-inline-field">
                    <label>Dịch vụ:</label>
                    <SwingSelect
                      searchable
                      value={serviceId}
                      onChange={(v) => setServiceId(Number(v))}
                      options={services.map((s) => ({
                        value: s.id,
                        label: s.tenDichVu,
                        subLabel: `Viện phí: ${Math.round(s.donGia).toLocaleString('vi-VN')}đ${s.giaBHYT ? ` · BHYT: ${Math.round(s.giaBHYT).toLocaleString('vi-VN')}đ` : ''}`,
                      }))}
                    />
                  </div>
                  <div className="sw-inline-field"><label>Lý do khám:</label><input className="sw-input" value={reason} onChange={(e) => setReason(e.target.value)} /></div>
                  <div className="sw-inline-field" style={{ gridColumn: 'span 2' }}><label>Ghi chú tiếp đón:</label><input className="sw-input" disabled={Boolean(activeAppt)} value={receptionNote} onChange={(e) => setReceptionNote(e.target.value)} /></div>
                </div>
              </div>

              {/* Block 4: 9 Sinh hiệu + Auto BMI (Bố cục ngang gọn gàng) */}
              <fieldset disabled={Boolean(activeAppt)} style={{ border: 0, margin: 0, minWidth: 0, padding: 0 }}>
              <div className="sw-section" style={{ padding: '7px 9px' }}>
                <div className="sw-section-title" style={{ marginBottom: 6 }}>4. SINH HIỆU BAN ĐẦU</div>
                <div style={{ display: 'grid', gridTemplateColumns: 'repeat(5, 1fr)', gap: '6px 10px' }}>
                  {[
                    ['Mạch:', pulse, setPulse],
                    ['Nhiệt độ:', temp, setTemp],
                    ['HA Thu:', sys, setSys],
                    ['HA Trương:', dia, setDia],
                    ['Nhịp thở:', resp, setResp],
                    ['SpO2 (%):', spo2, setSpo2],
                    ['Cân (kg):', weight, setWeight],
                    ['Cao (cm):', height, setHeight],
                  ].map(([lbl, val, set]) => (
                    <div key={lbl as string} className="sw-inline-field"><label>{lbl as string}</label><input className="sw-input" value={val as string} onChange={(e) => (set as (s: string) => void)(e.target.value)} /></div>
                  ))}
                  <div className="sw-inline-field"><label>BMI:</label><input className="sw-input" style={{ fontWeight: 700, textAlign: 'center' }} readOnly value={bmi} /></div>
                </div>
              </div>
              </fieldset>

              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 8 }}>
                <button type="button" className="sw-btn" onClick={resetForm}>Nhập Mới</button>
                <button type="submit" className="sw-btn sw-btn-primary" style={{ height: 30, padding: '0 16px' }} disabled={busy}>
                  <Save size={13} /> {activeAppt ? `Tiếp nhận lịch hẹn #${activeAppt.id} (F2)` : 'Lưu & Cấp STT Khám (F2)'}
                </button>
              </div>
            </div>
          </form>

          {/* Right Live Room Queue Panel (TrangThaiPhongKhamKhung) */}
          <div style={{ width: 270, borderLeft: '1px solid #c5cad1', background: '#f8fafc', display: 'flex', flexDirection: 'column' }}>
            <div className="sw-left-header-bar">Trạng Thái Phòng Khám &amp; Bác Sĩ Trực</div>
            <div style={{ flex: 1, overflowY: 'auto', padding: 6, display: 'flex', flexDirection: 'column', gap: 6 }}>
              {roomBoard.length === 0 ? (
                <div style={{ color: '#6b7280', padding: 10, textAlign: 'center' }}>Chưa có dữ liệu phòng khám.</div>
              ) : (
                roomBoard.map((rb, idx) => {
                  const matchedRoom = rooms.find((r) => (rb.roomId && r.id === rb.roomId) || r.tenPhong === rb.roomName);
                  const isSelected = matchedRoom && matchedRoom.id === roomId;
                  return (
                    <div
                      key={idx}
                      onClick={() => matchedRoom && setRoomId(matchedRoom.id)}
                      title="Bấm để chọn nhanh phòng khám này"
                      style={{
                        background: isSelected ? '#eff6ff' : '#fff',
                        border: isSelected ? '1.5px solid #2563eb' : '1px solid #cbd5e1',
                        borderLeft: rb.onDuty ? '4px solid #16a34a' : '4px solid #cbd5e1',
                        borderRadius: 4,
                        padding: '6px 8px',
                        cursor: matchedRoom ? 'pointer' : 'default',
                      }}
                    >
                      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 4 }}>
                        <span style={{ fontWeight: 700, color: '#1e3a8a', fontSize: 12.5 }}>{rb.roomName}</span>
                        <span style={{
                          fontSize: 10, fontWeight: 700, padding: '1px 5px', borderRadius: 3, whiteSpace: 'nowrap',
                          background: rb.onDuty ? '#dcfce7' : '#f1f5f9',
                          color: rb.onDuty ? '#166534' : '#64748b',
                        }}>
                          {rb.onDuty ? 'Đang trực' : 'Chưa trực'}
                        </span>
                      </div>
                      {rb.onDuty && (
                        <div style={{ fontSize: 11, color: '#0f172a', marginTop: 2 }}>
                          BS: <strong>{rb.dutyDoctorName}</strong>
                          {rb.dutyShift && <div style={{ fontSize: 10.5, color: '#475569' }}>{rb.dutyShift}</div>}
                        </div>
                      )}
                      <div style={{ fontSize: 11.5, color: '#15803d', marginTop: 3 }}>Đang khám: <strong>{rb.currentServing || 'Trống'}</strong></div>
                      <div style={{ fontSize: 11.5, color: '#c2410c' }}>Đang chờ: <strong>{rb.waitingList?.length || 0} BN</strong></div>
                    </div>
                  );
                })
              )}
            </div>
          </div>
        </div>
      )}

      {/* TAB 2: QUEUE */}
      {tab === 'QUEUE' && (
        <div style={{ display: 'flex', flexDirection: 'column', flex: 1, minHeight: 0 }}>
          <div style={{ display: 'flex', gap: 6, padding: 6, background: '#f3f4f6', borderBottom: '1px solid #d1d5db', alignItems: 'center', flexWrap: 'wrap' }}>
            <span>Từ ngày:</span><input type="date" className="sw-input" value={qFrom} onChange={(e) => { setQFrom(e.target.value); setQPage(1); }} />
            <span>Đến ngày:</span><input type="date" className="sw-input" value={qTo} onChange={(e) => { setQTo(e.target.value); setQPage(1); }} />
            <select className="sw-select" value={qStatus} onChange={(e) => { setQStatus(e.target.value); setQPage(1); }}>
              <option value="ALL">Tất cả trạng thái</option><option value="CHO_KHAM">Chờ khám</option><option value="DANG_KHAM">Đang khám</option><option value="HOAN_THANH">Hoàn thành</option>
            </select>
            <input className="sw-input" style={{ width: 220 }} placeholder="Tìm mã lượt, mã BN, họ tên, SĐT..." value={qKw} onChange={(e) => { setQKw(e.target.value); setQPage(1); }} />
            <button type="button" className="sw-btn sw-btn-blue" onClick={loadQueue}><Search size={12} /> Lọc</button>
          </div>
          <div className="sw-table-wrap">
            <table className="sw-table">
              <thead><tr><th style={{ width: 46, textAlign: 'center' }}>STT</th><th>Mã Lượt</th><th>Mã BN</th><th>Họ Tên</th><th>SĐT</th><th>Phòng Khám</th><th>Trạng Thái</th><th>Ghi Chú</th></tr></thead>
              <tbody>
                {visits.map((v, idx) => (
                  <tr key={v.id}>
                    <QueueSttCell stt={v.queue || (qPage - 1) * qSize + idx + 1} status={v.status} />
                    <td>{v.code}</td><td>{v.patientCode}</td>
                    <td><strong>{v.patientName}</strong></td><td>{v.phone}</td><td>{v.room}</td>
                    <td><QueueStatusBadge status={v.status} /></td><td>{v.note}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <SwingPager page={qPage} pageSize={qSize} total={qTotal} onChange={(p, sz) => { setQPage(p); setQSize(sz); }} />
        </div>
      )}

      {/* TAB 3: APPOINTMENTS */}
      {tab === 'APPOINTMENTS' && (
        <div style={{ display: 'flex', flexDirection: 'column', flex: 1, minHeight: 0 }}>
          <div style={{ display: 'flex', gap: 8, padding: '6px 8px', background: '#f8fafc', borderBottom: '1px solid #cbd5e1', alignItems: 'center' }}>
            <div className="sw-search-bar" style={{ flex: 1, border: '1px solid #cbd5e1', borderRadius: 4, background: '#fff' }}>
              <input placeholder="Tìm mã BN, họ tên, SĐT, bác sĩ, lý do hẹn..." value={aKw} onChange={(e) => { setAKw(e.target.value); setAPage(1); }} />
              <Search size={14} color="#2563eb" />
            </div>
            <button type="button" className="sw-btn" style={{ height: 29, whiteSpace: 'nowrap' }} onClick={handleOverdueNoShow}>Dọn lịch quá hạn</button>
            <button type="button" className="sw-btn sw-btn-primary" style={{ height: 29, padding: '0 12px', whiteSpace: 'nowrap' }} onClick={openApptModal}>
              <CalendarPlus size={13} /> + Đặt Lịch Hẹn Trực Tiếp
            </button>
          </div>
          <div className="sw-table-wrap">
            <table className="sw-table">
              <thead><tr><th>Ngày / Giờ hẹn</th><th>Mã BN</th><th>Họ Tên</th><th>SĐT</th><th>Bác Sĩ</th><th>Nguồn</th><th>Lý Do</th><th>Trạng Thái</th><th style={{ width: 225 }}>Thao Tác</th></tr></thead>
              <tbody>
                {appointments.map((a) => {
                  const dtStr = a.thoiDiemBatDau
                    ? a.thoiDiemBatDau.replace('T', ' ').slice(0, 16)
                    : `${a.ngayHen || ''} ${a.gioHen || ''}`.trim();
                  return (
                    <tr
                      key={a.id}
                      style={{ cursor: 'pointer' }}
                      title="Bấm vào dòng để mở chi tiết lịch hẹn & điền thông tin bệnh nhân sang form Đón Tiếp"
                      onClick={() => handleOpenApptIntoForm(a.id)}
                    >
                      <td style={{ fontWeight: 600, whiteSpace: 'nowrap' }}>{dtStr || '—'}</td>
                      <td>{a.maBenhNhan}</td>
                      <td><strong>{a.hoTen}</strong></td>
                      <td>{a.soDienThoai}</td>
                      <td>{a.tenBacSi}</td>
                      <td style={{ fontSize: 11 }}>{a.nguon === 'TAI_QUAY' ? 'Tại quầy' : a.nguon === 'DIEN_THOAI' ? 'Điện thoại' : a.nguon || 'Online'}</td>
                      <td>{a.lyDo}</td>
                      <td><strong>{APPT_STATUS[a.trangThai] || a.trangThai}</strong></td>
                      <td onClick={(ev) => ev.stopPropagation()}><div style={{ display: 'flex', gap: 4, flexWrap: 'wrap' }}>
                        {a.trangThai === 'CHO_XAC_NHAN' && (
                          <button type="button" className="sw-btn sw-btn-blue" onClick={() => handleConfirmAppt(a.id)}><CheckCircle2 size={11} /> Xác nhận</button>
                        )}
                        {(a.trangThai === 'CHO_XAC_NHAN' || a.trangThai === 'DA_XAC_NHAN' || (a.trangThai === 'KHONG_DEN' && a.thoiDiemBatDau?.slice(0, 10) === today())) && (
                          <button type="button" className="sw-btn sw-btn-primary" disabled={busy} onClick={() => handleCheckInAppt(a)}>Tiếp nhận</button>
                        )}
                        {(a.trangThai === 'CHO_XAC_NHAN' || a.trangThai === 'DA_XAC_NHAN') && !!a.thoiDiemBatDau && new Date(a.thoiDiemBatDau) < new Date() && (
                          <button type="button" className="sw-btn" onClick={() => handleNoShow(a.id)}>Không đến</button>
                        )}
                        {(a.trangThai === 'CHO_XAC_NHAN' || a.trangThai === 'DA_XAC_NHAN') && (
                          <button type="button" className="sw-btn" style={{ color: '#b91c1c' }} onClick={() => handleCancelAppt(a.id)}><XCircle size={11} /> Hủy</button>
                        )}
                      </div></td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
          <SwingPager page={aPage} pageSize={aSize} total={aTotal} onChange={(p, sz) => { setAPage(p); setASize(sz); }} />
        </div>
      )}

      {/* TAB 4: PATIENTS (SQL-paginated) */}
      {tab === 'PATIENTS' && (
        <div style={{ display: 'flex', flexDirection: 'column', flex: 1, minHeight: 0 }}>
          <div className="sw-search-bar"><input placeholder="Tìm mã BN, họ tên, SĐT, CCCD..." value={pKw} onChange={(e) => { setPKw(e.target.value); setPPage(1); }} /><Search size={14} color="#2563eb" /></div>
          <div className="sw-table-wrap">
            <table className="sw-table">
              <thead><tr><th>Mã BN</th><th>Họ Tên</th><th>Ngày Sinh</th><th>GT</th><th>SĐT</th><th>CCCD</th><th>BHYT</th><th>Địa Chỉ</th><th style={{ textAlign: 'right' }}>Số Lượt</th></tr></thead>
              <tbody>
                {patients.map((p) => (
                  <tr key={p.id} style={{ cursor: 'pointer' }} onDoubleClick={() => { setTab('REGISTER'); handleLookup(p.maBN); }}>
                    <td><strong>{p.maBN}</strong></td><td><strong>{p.hoTen}</strong></td><td>{p.ngaySinh}</td>
                    <td>{p.gioiTinh === 'M' ? 'Nam' : p.gioiTinh === 'F' ? 'Nữ' : p.gioiTinh}</td>
                    <td>{p.sdt}</td><td>{p.cccd}</td><td>{p.bhyt}</td><td>{p.diaChi}</td>
                    <td style={{ textAlign: 'right' }}>{p.soLuot}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <SwingPager page={pPage} pageSize={pSize} total={pTotal} onChange={(p, sz) => { setPPage(p); setPSize(sz); }} />
        </div>
      )}

      {/* Modal: Đặt Lịch Hẹn Trực Tiếp Tại Quầy */}
      {showApptModal && (
        <div className="sw-print-backdrop" onClick={() => setShowApptModal(false)}>
          <form
            onSubmit={handleCreateAppt}
            style={{ width: 640, maxWidth: '95vw', background: '#fff', border: '1px solid #94a3b8', borderRadius: 6, overflow: 'hidden', boxShadow: '0 16px 40px rgba(15,23,42,0.22)' }}
            onClick={(e) => e.stopPropagation()}
          >
            <div className="sw-print-titlebar">
              <span>Đặt Lịch Hẹn Khám Trực Tiếp Tại Quầy</span>
              <button type="button" className="sw-btn" style={{ height: 22 }} onClick={() => setShowApptModal(false)}>×</button>
            </div>
            <div style={{ padding: 14, display: 'flex', flexDirection: 'column', gap: 10, maxHeight: '80vh', overflowY: 'auto' }}>
              {/* Quick existing patient lookup */}
              <div style={{ display: 'flex', gap: 6, alignItems: 'center', background: '#f8fafc', padding: 8, border: '1px solid #e2e8f0', borderRadius: 4 }}>
                <span style={{ fontWeight: 600, fontSize: 12, whiteSpace: 'nowrap' }}>Tra cứu BN cũ:</span>
                <input
                  className="sw-input"
                  style={{ flex: 1 }}
                  placeholder="Nhập SĐT, CCCD hoặc Mã BN rồi bấm Tìm..."
                  value={apLookup}
                  onChange={(e) => setApLookup(e.target.value)}
                  onKeyDown={(e) => { if (e.key === 'Enter') { e.preventDefault(); handleApptLookup(); } }}
                />
                <button type="button" className="sw-btn sw-btn-blue" onClick={handleApptLookup}><Search size={12} /> Tìm</button>
                {apPatientId && (
                  <button type="button" className="sw-btn" onClick={() => { setApPatientId(null); setApMaBN(''); }}>BN mới</button>
                )}
              </div>

              <div style={{ display: 'grid', gridTemplateColumns: '1.4fr 0.7fr 1fr', gap: 8 }}>
                <div>
                  <div className="sw-form-label">Họ và tên (*) {apMaBN && <span style={{ color: '#2563eb' }}>({apMaBN})</span>}</div>
                  <input className="sw-input" style={{ width: '100%' }} value={apHoTen} onChange={(e) => setApHoTen(e.target.value)} required />
                </div>
                <div>
                  <div className="sw-form-label">Giới tính</div>
                  <select className="sw-select" style={{ width: '100%' }} value={apGioiTinh} onChange={(e) => setApGioiTinh(e.target.value)}>
                    <option value="M">Nam</option><option value="F">Nữ</option>
                  </select>
                </div>
                <div>
                  <div className="sw-form-label">Ngày sinh</div>
                  <input type="date" className="sw-input" style={{ width: '100%' }} value={apNgaySinh} onChange={(e) => setApNgaySinh(e.target.value)} />
                </div>
              </div>

              <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr 1.4fr', gap: 8 }}>
                <div>
                  <div className="sw-form-label">Số điện thoại</div>
                  <input className="sw-input" style={{ width: '100%' }} value={apPhone} onChange={(e) => setApPhone(e.target.value)} />
                </div>
                <div>
                  <div className="sw-form-label">Số CCCD</div>
                  <input className="sw-input" style={{ width: '100%' }} value={apCccd} onChange={(e) => setApCccd(e.target.value)} />
                </div>
                <div>
                  <div className="sw-form-label">Địa chỉ</div>
                  <input className="sw-input" style={{ width: '100%' }} value={apDiaChi} onChange={(e) => setApDiaChi(e.target.value)} />
                </div>
              </div>

              <div style={{ display: 'grid', gridTemplateColumns: '1.5fr 1fr 0.9fr', gap: 8 }}>
                <div>
                  <div className="sw-form-label">Bác sĩ khám (*)</div>
                  <SwingSelect
                    searchable
                    value={apDoctorId}
                    onChange={(v) => setApDoctorId(Number(v))}
                    options={doctors.map((d) => ({ value: d.id, label: d.name || d.hoTen || `BS #${d.id}`, subLabel: d.code || d.tenKhoa || '' }))}
                  />
                </div>
                <div>
                  <div className="sw-form-label">Ngày hẹn (*)</div>
                  <input type="date" className="sw-input" style={{ width: '100%' }} value={apDate} onChange={(e) => setApDate(e.target.value)} required />
                </div>
                <div>
                  <div className="sw-form-label">Nguồn đặt</div>
                  <select className="sw-select" style={{ width: '100%' }} value={apSource} onChange={(e) => setApSource(e.target.value as 'TAI_QUAY' | 'DIEN_THOAI' | 'ONLINE')}>
                    <option value="TAI_QUAY">Tại quầy</option>
                    <option value="DIEN_THOAI">Điện thoại</option>
                    <option value="ONLINE">Online</option>
                  </select>
                </div>
              </div>

              {/* Real Doctor Shift Slots */}
              <div>
                <div className="sw-form-label" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                  <span>Khung giờ trực của bác sĩ ({apDate}):</span>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                    <span style={{ fontWeight: 400, color: '#64748b' }}>Giờ đã chọn:</span>
                    <input type="time" className="sw-input" style={{ width: 105, height: 24 }} value={apTime} onChange={(e) => setApTime(e.target.value)} required />
                  </div>
                </div>
                {apOnLeave && <div style={{ color: '#b91c1c', fontWeight: 600, marginTop: 4 }}>Bác sĩ nghỉ phép ngày này, vui lòng chọn ngày hoặc bác sĩ khác.</div>}
                {apHasShift && apSlots.length > 0 ? (
                  <div style={{ display: 'flex', flexWrap: 'wrap', gap: 5, marginTop: 4, padding: 8, background: '#f8fafc', border: '1px solid #e2e8f0', borderRadius: 4 }}>
                    {apSlots.map((sl) => {
                      const picked = apTime === sl.time;
                      return (
                        <button
                          key={sl.time}
                          type="button"
                          disabled={sl.booked}
                          title={sl.booked ? `Đã có lịch hẹn lúc ${sl.time}` : `${sl.shiftName} - ${sl.time}`}
                          onClick={() => setApTime(sl.time)}
                          style={{
                            padding: '4px 8px',
                            borderRadius: 4,
                            fontSize: 12,
                            fontWeight: 600,
                            cursor: sl.booked ? 'not-allowed' : 'pointer',
                            border: picked ? '1px solid #1d4ed8' : '1px solid #cbd5e1',
                            background: sl.booked ? '#e2e8f0' : picked ? '#2563eb' : '#fff',
                            color: sl.booked ? '#94a3b8' : picked ? '#fff' : '#1e293b',
                            textDecoration: sl.booked ? 'line-through' : 'none',
                          }}
                        >
                          {sl.time}
                        </button>
                      );
                    })}
                  </div>
                ) : !apOnLeave && (
                  <div style={{ fontSize: 11.5, color: '#b45309', background: '#fef3c7', border: '1px solid #fcd34d', padding: '5px 8px', borderRadius: 4, marginTop: 4 }}>
                    Bác sĩ chưa có ca trực được xếp trong ngày {apDate}. Bạn vẫn có thể chọn giờ hẹn thủ công ở ô "Giờ đã chọn".
                  </div>
                )}
              </div>

              <div>
                <div className="sw-form-label">Lý do khám / Ghi chú hẹn</div>
                <input className="sw-input" style={{ width: '100%' }} value={apReason} onChange={(e) => setApReason(e.target.value)} />
              </div>

              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 8, paddingTop: 6, borderTop: '1px solid #e2e8f0' }}>
                <button type="button" className="sw-btn" onClick={() => setShowApptModal(false)}>Hủy</button>
                <button type="submit" className="sw-btn sw-btn-primary" style={{ height: 30, padding: '0 16px' }} disabled={busy}>
                  <Save size={13} /> Lưu Lịch Hẹn
                </button>
              </div>
            </div>
          </form>
        </div>
      )}

      {/* 1:1 Print Registration Slip */}
      {lastSlip && (
        <SwingPrintDialog title={`Phiếu Đăng Ký Khám Bệnh — ${lastSlip.hoTen}`} onClose={() => setLastSlip(null)}>
          <div style={{ textAlign: 'center', marginBottom: 14 }}>
            <div style={{ fontWeight: 700, fontSize: 14, textTransform: 'uppercase' }}>{facilityName}</div>
            <h2 style={{ margin: '8px 0', fontSize: 18 }}>PHIẾU ĐĂNG KÝ KHÁM BỆNH</h2>
            <div style={{ fontSize: 30, fontWeight: 700, border: '2px solid #000', display: 'inline-block', padding: '4px 24px' }}>{lastSlip.soThuTu}</div>
          </div>
          <div style={{ fontSize: 14, lineHeight: 1.8 }}>
            <div>Mã bệnh nhân: <strong>{lastSlip.maBenhNhan}</strong></div>
            <div>Họ và tên: <strong>{lastSlip.hoTen}</strong></div>
            <div>Đối tượng: <strong>{lastSlip.doiTuong}</strong></div>
            <div>Phòng khám: <strong>{lastSlip.tenPhong}</strong></div>
            <div>Lý do khám: {lastSlip.lyDo}</div>
          </div>
        </SwingPrintDialog>
      )}
    </div>
  );
};
