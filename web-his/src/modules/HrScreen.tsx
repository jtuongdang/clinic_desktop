import React, { useCallback, useEffect, useMemo, useState } from 'react';
import {
  Calendar,
  ChevronLeft,
  ChevronRight,
  Clock,
  Lock,
  Plus,
  Printer,
  RefreshCw,
  Search,
  Shield,
  Unlock,
  UserCheck,
  Users,
  Wallet,
  X,
} from 'lucide-react';
import { apiRequest, fetchAllPages } from '../lib/api';
import { exportTableToExcel } from '../lib/printExport';
import type { HisSession } from '../types/auth';
import { SwingSelect } from '../components/SwingSelect';
import { SwingPrintDialog } from '../components/SwingPrintDialog';
import { LeavePanel } from '../components/LeavePanel';
import { SwingPager } from '../components/SwingPager';

type HrTab = 'CALENDAR' | 'STAFF' | 'ATTENDANCE' | 'LEAVE' | 'PAYROLL';

interface ShiftOpt { id: number; tenCa: string; gioBatDau: string; gioKetThuc: string; }
interface RoomOpt { id: number; tenPhong: string; maKhoa: number; tenKhoa?: string; shiftCount?: number; }
interface EmpOpt { id: number; maNV: string; hoTen: string; chucVu: string; }
interface StaffRow {
  id: number; maNV: string; hoTen: string; username: string; sdt: string; email: string; diaChi: string;
  gioiTinh: string; ngaySinh: string; ngayVaoLam: string; cchn: string;
  luongCoBan: number; heSoLuong: number; phuCap: number; hoatDong: boolean; chucVu: string;
}
interface ScheduleItem {
  id: number; employeeId: number; maNV: string; tenNhanVien: string; chucVu: string;
  shiftId: number; tenCa: string; gioBatDau: string; gioKetThuc: string;
  roomId: number | null; tenPhong: string; tenKhoa: string; date: string; trangThai: string; ghiChu: string;
}
interface AttendanceRow {
  id: number; ngay: string; maNV: string; hoTen: string; tenCa: string;
  checkIn: string; checkOut: string; trangThai: string; soGioLam: number; soGioDiMuon: number; soGioVeSom: number;
}
interface PayrollPeriod { id: number; tenKy: string; thang: number; nam: number; daChot: boolean; }
interface PayrollSlip {
  id: number; employeeId: number; maNV: string; hoTen: string; chucVu: string;
  luongCoBan: number; heSoLuong: number; tongPhuCap: number; tongThuLaoKham: number; tongKhauTru: number; thucLinh: number;
}

const fmt = (n?: number) => `${Math.round(n || 0).toLocaleString('vi-VN')}đ`;
const pad2 = (n: number) => String(n).padStart(2, '0');
const currentYm = () => {
  const d = new Date();
  return `${d.getFullYear()}-${pad2(d.getMonth() + 1)}`;
};
const todayIso = () => new Date().toISOString().slice(0, 10);

const shiftStyle = (name: string) => {
  const s = name.toLowerCase();
  if (s.includes('sáng')) return { bg: '#fef3c7', bd: '#f59e0b', fg: '#92400e' };
  if (s.includes('chiều')) return { bg: '#dbeafe', bd: '#3b82f6', fg: '#1e40af' };
  if (s.includes('tối') || s.includes('đêm') || s.includes('trực')) return { bg: '#ede9fe', bd: '#8b5cf6', fg: '#5b21b6' };
  return { bg: '#dcfce7', bd: '#22c55e', fg: '#166534' };
};

export const HrScreen: React.FC<{ session: HisSession }> = ({ session }) => {
  const [tab, setTab] = useState<HrTab>('CALENDAR');
  const [isAdmin, setIsAdmin] = useState(session.roleCode === 'ADMIN');
  const [shifts, setShifts] = useState<ShiftOpt[]>([]);
  const [rooms, setRooms] = useState<RoomOpt[]>([]);
  const [employees, setEmployees] = useState<EmpOpt[]>([]);
  const [notice, setNotice] = useState<{ type: 'ok' | 'err'; text: string } | null>(null);

  // Calendar state
  const [month, setMonth] = useState(currentYm());
  const [filterEmpId, setFilterEmpId] = useState<string>('');
  const [filterRoomId, setFilterRoomId] = useState<string>('');
  const [schedules, setSchedules] = useState<ScheduleItem[]>([]);
  const [addModalDate, setAddModalDate] = useState<string | null>(null);
  const [newEmpId, setNewEmpId] = useState<number>(0);
  const [newShiftId, setNewShiftId] = useState<number>(0);
  const [newRoomId, setNewRoomId] = useState<number>(0);
  const [newNote, setNewNote] = useState('');
  const [busy, setBusy] = useState(false);

  // Staff / Attendance / Payroll
  const [staffKw, setStaffKw] = useState('');
  const [staffPage, setStaffPage] = useState(1);
  const [staffSize, setStaffSize] = useState(50);
  const [staffTotal, setStaffTotal] = useState(0);
  const [staffList, setStaffList] = useState<StaffRow[]>([]);
  const [attFrom, setAttFrom] = useState(`${currentYm()}-01`);
  const [attTo, setAttTo] = useState(todayIso());
  const [attPage, setAttPage] = useState(1);
  const [attSize, setAttSize] = useState(50);
  const [attTotal, setAttTotal] = useState(0);
  const [attList, setAttList] = useState<AttendanceRow[]>([]);
  const [periods, setPeriods] = useState<PayrollPeriod[]>([]);
  const [periodId, setPeriodId] = useState<number>(0);
  const [payPage, setPayPage] = useState(1);
  const [paySize, setPaySize] = useState(50);
  const [payTotal, setPayTotal] = useState(0);
  const [slips, setSlips] = useState<PayrollSlip[]>([]);
  const [printSlip, setPrintSlip] = useState<PayrollSlip | null>(null);

  useEffect(() => {
    apiRequest<{ isAdmin: boolean; shifts: ShiftOpt[]; rooms: RoomOpt[]; employees: EmpOpt[] }>('/api/his/hr/init')
      .then((res) => {
        setIsAdmin(res.isAdmin);
        setShifts(res.shifts || []);
        setRooms(res.rooms || []);
        setEmployees(res.employees || []);
        if (res.employees?.[0]) setNewEmpId(res.employees[0].id);
        if (res.shifts?.[0]) setNewShiftId(res.shifts[0].id);
        if (res.rooms?.[0]) setNewRoomId(res.rooms[0].id);
      })
      .catch(() => {});
  }, []);

  const loadSchedules = useCallback(() => {
    const q = new URLSearchParams({ month });
    if (isAdmin && filterEmpId) q.set('employeeId', filterEmpId);
    if (filterRoomId) q.set('roomId', filterRoomId);
    apiRequest<{ isAdmin: boolean; items: ScheduleItem[] }>(`/api/his/hr/schedules?${q.toString()}`)
      .then((r) => { setIsAdmin(r.isAdmin); setSchedules(r.items || []); })
      .catch((e) => setNotice({ type: 'err', text: (e as Error).message }));
  }, [month, isAdmin, filterEmpId, filterRoomId]);

  const loadStaff = useCallback(() => {
    const q = new URLSearchParams({ keyword: staffKw, page: String(staffPage), pageSize: String(staffSize) });
    apiRequest<{ isAdmin: boolean; items: StaffRow[]; total: number }>(`/api/his/hr/staff?${q.toString()}`)
      .then((r) => { setIsAdmin(r.isAdmin); setStaffList(r.items || []); setStaffTotal(r.total || 0); })
      .catch(() => {});
  }, [staffKw, staffPage, staffSize]);

  const loadAttendance = useCallback(() => {
    const q = new URLSearchParams({ from: attFrom, to: attTo, page: String(attPage), pageSize: String(attSize) });
    if (isAdmin && filterEmpId) q.set('employeeId', filterEmpId);
    apiRequest<{ items: AttendanceRow[]; total: number }>(`/api/his/hr/attendance?${q.toString()}`)
      .then((r) => { setAttList(r.items || []); setAttTotal(r.total || 0); })
      .catch(() => {});
  }, [attFrom, attTo, isAdmin, filterEmpId, attPage, attSize]);

  const loadPayroll = useCallback(() => {
    const q = new URLSearchParams({ page: String(payPage), pageSize: String(paySize) });
    if (periodId > 0) q.set('periodId', String(periodId));
    apiRequest<{ periods: PayrollPeriod[]; slips: PayrollSlip[]; total: number }>(`/api/his/hr/payroll?${q.toString()}`)
      .then((r) => {
        setPeriods(r.periods || []);
        setSlips(r.slips || []);
        setPayTotal(r.total || 0);
        if (periodId === 0 && r.periods?.[0]) setPeriodId(r.periods[0].id);
      })
      .catch(() => {});
  }, [periodId, payPage, paySize]);

  const exportPayroll = async () => {
    try {
      const period = periods.find((p) => p.id === periodId);
      const rows = await fetchAllPages<PayrollSlip>('/api/his/hr/payroll', { periodId: String(periodId) }, 'slips');
      exportTableToExcel({
        title: `Bảng lương ${period?.tenKy || ''}`.trim(), subtitle: period ? `Tháng ${period.thang}/${period.nam} (${period.daChot ? 'đã chốt' : 'đang mở'})` : undefined,
        headers: ['STT', 'Mã NV', 'Họ và tên', 'Chức vụ', 'Hệ số', 'Lương cơ bản', 'Phụ cấp', 'Thù lao khám', 'Khấu trừ', 'Thực lĩnh', 'Ký nhận'],
        rows: rows.map((s, i) => [i + 1, s.maNV, s.hoTen, s.chucVu, s.heSoLuong, s.luongCoBan, s.tongPhuCap, s.tongThuLaoKham, s.tongKhauTru, s.thucLinh, '']),
        moneyCols: [5, 6, 7, 8, 9], sumCols: [6, 7, 8, 9],
      });
    } catch (e) { setNotice({ type: 'err', text: (e as Error).message }); }
  };
  const exportAttendance = async () => {
    try {
      const params: Record<string, string> = { from: attFrom, to: attTo };
      if (isAdmin && filterEmpId) params.employeeId = filterEmpId;
      const rows = await fetchAllPages<AttendanceRow>('/api/his/hr/attendance', params);
      exportTableToExcel({
        title: 'Bảng chấm công', subtitle: `Từ ngày ${attFrom} đến ngày ${attTo}`,
        headers: ['Ngày', 'Mã NV', 'Họ và tên', 'Ca trực', 'Vào ca', 'Ra ca', 'Giờ làm', 'Đi muộn', 'Về sớm', 'Trạng thái'],
        rows: rows.map((a) => [a.ngay, a.maNV, a.hoTen, a.tenCa, a.checkIn || '', a.checkOut || '', a.soGioLam, a.soGioDiMuon, a.soGioVeSom, a.trangThai]),
      });
    } catch (e) { setNotice({ type: 'err', text: (e as Error).message }); }
  };

  useEffect(() => {
    if (tab === 'CALENDAR') loadSchedules();
    if (tab === 'STAFF') loadStaff();
    if (tab === 'ATTENDANCE') loadAttendance();
    if (tab === 'PAYROLL') loadPayroll();
  }, [tab, loadSchedules, loadStaff, loadAttendance, loadPayroll]);

  const shiftMonth = (delta: number) => {
    const [y, m] = month.split('-').map(Number);
    const d = new Date(y, m - 1 + delta, 1);
    setMonth(`${d.getFullYear()}-${pad2(d.getMonth() + 1)}`);
  };

  // Build 6-week (or 5-week) Monday-first calendar grid
  const calendarCells = useMemo(() => {
    const [y, m] = month.split('-').map(Number);
    const first = new Date(y, m - 1, 1);
    const lastDay = new Date(y, m, 0).getDate();
    const startOffset = (first.getDay() + 6) % 7; // Mon=0..Sun=6
    const cells: { iso: string; day: number; inMonth: boolean }[] = [];

    for (let i = startOffset - 1; i >= 0; i--) {
      const d = new Date(y, m - 1, -i);
      cells.push({ iso: `${d.getFullYear()}-${pad2(d.getMonth() + 1)}-${pad2(d.getDate())}`, day: d.getDate(), inMonth: false });
    }
    for (let day = 1; day <= lastDay; day++) {
      cells.push({ iso: `${y}-${pad2(m)}-${pad2(day)}`, day, inMonth: true });
    }
    while (cells.length % 7 !== 0) {
      const nextIdx = cells.length - startOffset - lastDay + 1;
      const d = new Date(y, m, nextIdx);
      cells.push({ iso: `${d.getFullYear()}-${pad2(d.getMonth() + 1)}-${pad2(d.getDate())}`, day: d.getDate(), inMonth: false });
    }
    return cells;
  }, [month]);

  const byDate = useMemo(() => {
    const map = new Map<string, ScheduleItem[]>();
    schedules.forEach((s) => {
      const arr = map.get(s.date) || [];
      arr.push(s);
      map.set(s.date, arr);
    });
    return map;
  }, [schedules]);

  const handleAddShift = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!isAdmin || !addModalDate || newEmpId <= 0 || newShiftId <= 0) return;
    setBusy(true);
    setNotice(null);
    try {
      await apiRequest('/api/his/hr/schedules', {
        method: 'POST',
        body: JSON.stringify({
          employeeId: newEmpId,
          shiftId: newShiftId,
          roomId: newRoomId || null,
          date: addModalDate,
          note: newNote,
        }),
      });
      setAddModalDate(null);
      setNewNote('');
      setNotice({ type: 'ok', text: `Đã xếp lịch trực ngày ${addModalDate}.` });
      loadSchedules();
    } catch (err) {
      setNotice({ type: 'err', text: (err as Error).message });
    } finally {
      setBusy(false);
    }
  };

  const handleDeleteShift = async (id: number) => {
    if (!isAdmin || !window.confirm('Xóa ca trực này khỏi lịch?')) return;
    try {
      await apiRequest(`/api/his/hr/schedules/${id}`, { method: 'DELETE' });
      setNotice({ type: 'ok', text: 'Đã xóa ca trực.' });
      loadSchedules();
    } catch (err) {
      setNotice({ type: 'err', text: (err as Error).message });
    }
  };

  const handleToggleStaff = async (st: StaffRow) => {
    if (!isAdmin) return;
    try {
      await apiRequest(`/api/his/hr/staff/${st.id}/status`, {
        method: 'PATCH',
        body: JSON.stringify({ active: !st.hoatDong }),
      });
      setNotice({ type: 'ok', text: `Đã ${st.hoatDong ? 'khóa' : 'mở khóa'} tài khoản ${st.hoTen}.` });
      loadStaff();
    } catch (err) {
      setNotice({ type: 'err', text: (err as Error).message });
    }
  };

  const [yr, mo] = month.split('-');
  const todayStr = todayIso();

  return (
    <div style={{ display: 'flex', flexDirection: 'column', flex: 1, minHeight: 0, overflow: 'hidden' }}>
      {/* Top Swing Ribbon */}
      <div className="sw-ribbon">
        <button type="button" className="sw-ribbon-btn" onClick={() => setTab('CALENDAR')}><Calendar size={20} color="#1d6ec2" /><span>Lịch Trực</span></button>
        <button type="button" className="sw-ribbon-btn" onClick={() => setTab('STAFF')}><Users size={20} color="#0d9488" /><span>{isAdmin ? 'DS Nhân Sự' : 'Hồ Sơ Của Tôi'}</span></button>
        <button type="button" className="sw-ribbon-btn" onClick={() => setTab('ATTENDANCE')}><Clock size={20} color="#d97706" /><span>Chấm Công</span></button>
        <button type="button" className="sw-ribbon-btn" onClick={() => setTab('PAYROLL')}><Wallet size={20} color="#16a34a" /><span>Bảng Lương</span></button>
        <div className="sw-ribbon-sep" />
        <button type="button" className="sw-ribbon-btn" onClick={() => { if (tab === 'CALENDAR') loadSchedules(); if (tab === 'STAFF') loadStaff(); if (tab === 'ATTENDANCE') loadAttendance(); if (tab === 'PAYROLL') loadPayroll(); }}>
          <RefreshCw size={20} color="#0284c7" /><span>Làm Mới</span>
        </button>
        {isAdmin && tab === 'CALENDAR' && (
          <button type="button" className="sw-ribbon-btn" onClick={() => setAddModalDate(todayStr)}>
            <Plus size={20} color="#15803d" /><span>Xếp Lịch Trực</span>
          </button>
        )}

        <div style={{ marginLeft: 'auto', display: 'flex', alignItems: 'center', gap: 8 }}>
          <span
            style={{
              display: 'inline-flex',
              alignItems: 'center',
              gap: 5,
              padding: '4px 10px',
              borderRadius: 4,
              fontSize: 12,
              fontWeight: 600,
              background: isAdmin ? '#fef3c7' : '#dbeafe',
              color: isAdmin ? '#92400e' : '#1e40af',
              border: `1px solid ${isAdmin ? '#f59e0b' : '#93c5fd'}`,
            }}
          >
            {isAdmin ? <Shield size={13} /> : <UserCheck size={13} />}
            {isAdmin ? 'Quản trị viên (ADMIN) — Toàn quyền quản lý nhân sự & lịch trực' : 'Chế độ cá nhân — Chỉ xem thông tin & lịch trực của bạn'}
          </span>
        </div>
      </div>

      {/* Sub-tabs */}
      <div className="sw-subtabs">
        <button type="button" className={`sw-subtab ${tab === 'CALENDAR' ? 'active' : ''}`} onClick={() => setTab('CALENDAR')}>
          <Calendar size={13} /> Lịch Trực Theo Tháng ({schedules.length})
        </button>
        <button type="button" className={`sw-subtab ${tab === 'STAFF' ? 'active' : ''}`} onClick={() => setTab('STAFF')}>
          <Users size={13} /> {isAdmin ? `Hồ Sơ Nhân Sự (${staffList.length})` : 'Thông Tin Cá Nhân'}
        </button>
        <button type="button" className={`sw-subtab ${tab === 'ATTENDANCE' ? 'active' : ''}`} onClick={() => setTab('ATTENDANCE')}>
          <Clock size={13} /> Chấm Công ({attList.length})
        </button>
        <button type="button" className={`sw-subtab ${tab === 'LEAVE' ? 'active' : ''}`} onClick={() => setTab('LEAVE')}>
          <Calendar size={13} /> Nghỉ Phép
        </button>
        <button type="button" className={`sw-subtab ${tab === 'PAYROLL' ? 'active' : ''}`} onClick={() => setTab('PAYROLL')}>
          <Wallet size={13} /> Bảng Lương &amp; Phiếu Lương
        </button>
      </div>

      {notice && <div className={`sw-notice ${notice.type}`}>{notice.text}</div>}

      {/* ==================== TAB 1: VISUAL MONTHLY DUTY CALENDAR ==================== */}
      {tab === 'CALENDAR' && (
        <div style={{ flex: 1, minHeight: 0, display: 'flex', flexDirection: 'column', background: '#f5f7fa', overflow: 'hidden' }}>
          {/* Calendar Control Bar */}
          <div style={{ display: 'flex', alignItems: 'center', gap: 10, padding: '8px 12px', background: '#ffffff', borderBottom: '1px solid #cbd5e1', flexWrap: 'wrap' }}>
            <div style={{ display: 'inline-flex', alignItems: 'center', gap: 4 }}>
              <button type="button" className="sw-btn" onClick={() => shiftMonth(-1)}><ChevronLeft size={14} /></button>
              <strong style={{ minWidth: 120, textAlign: 'center', fontSize: 14, color: '#1e3a8a' }}>
                Tháng {Number(mo)} / {yr}
              </strong>
              <button type="button" className="sw-btn" onClick={() => shiftMonth(1)}><ChevronRight size={14} /></button>
              <button type="button" className="sw-btn" onClick={() => setMonth(currentYm())}>Hôm nay</button>
            </div>

            {isAdmin && (
              <div style={{ width: 240 }}>
                <SwingSelect
                  searchable
                  value={filterEmpId}
                  onChange={(v) => {
                    setFilterEmpId(v);
                    if (v) setFilterRoomId('');
                  }}
                  options={[
                    { value: '', label: 'Tất cả nhân viên' },
                    ...employees.map((e) => ({ value: String(e.id), label: e.hoTen, subLabel: `${e.maNV} · ${e.chucVu}` })),
                  ]}
                />
              </div>
            )}

            <div style={{ width: 230 }}>
              <SwingSelect
                searchable
                value={filterRoomId}
                onChange={(v) => {
                  setFilterRoomId(v);
                  if (v) setFilterEmpId('');
                }}
                options={[
                  { value: '', label: 'Tất cả phòng khám' },
                  ...rooms.map((r) => ({
                    value: String(r.id),
                    label: r.tenPhong,
                    subLabel: `${r.tenKhoa || ''}${r.shiftCount ? ` · ${r.shiftCount} ca trực` : ''}`.replace(/^ · /, ''),
                  })),
                ]}
              />
            </div>

            {(filterEmpId || filterRoomId) && (
              <button
                type="button"
                className="sw-btn"
                onClick={() => { setFilterEmpId(''); setFilterRoomId(''); }}
              >
                Xóa lọc
              </button>
            )}

            {/* Shift Color Legend */}
            <div style={{ marginLeft: 'auto', display: 'flex', alignItems: 'center', gap: 8, fontSize: 11.5 }}>
              {[
                { label: 'Ca Sáng', bg: '#fef3c7', bd: '#f59e0b', fg: '#92400e' },
                { label: 'Ca Chiều', bg: '#dbeafe', bd: '#3b82f6', fg: '#1e40af' },
                { label: 'Ca Tối / Trực', bg: '#ede9fe', bd: '#8b5cf6', fg: '#5b21b6' },
                { label: 'Hành chính', bg: '#dcfce7', bd: '#22c55e', fg: '#166534' },
              ].map((l) => (
                <span key={l.label} style={{ padding: '2px 7px', borderRadius: 3, background: l.bg, border: `1px solid ${l.bd}`, color: l.fg, fontWeight: 600 }}>
                  {l.label}
                </span>
              ))}
            </div>
          </div>

          {/* 7-Column Calendar Header */}
          <div className="sw-cal-header">
            {['Thứ 2', 'Thứ 3', 'Thứ 4', 'Thứ 5', 'Thứ 6', 'Thứ 7', 'Chủ Nhật'].map((d, i) => (
              <div key={d} className="sw-cal-dow" style={{ color: i >= 5 ? '#b91c1c' : '#1e3a8a' }}>{d}</div>
            ))}
          </div>

          {/* 7-Column Calendar Grid */}
          <div className="sw-cal-grid">
            {calendarCells.map((cell) => {
              const dayShifts = byDate.get(cell.iso) || [];
              const isToday = cell.iso === todayStr;
              return (
                <div
                  key={cell.iso}
                  className={`sw-cal-cell ${cell.inMonth ? '' : 'outside'} ${isToday ? 'today' : ''}`}
                >
                  <div className="sw-cal-daybar">
                    <span className={`sw-cal-daynum ${isToday ? 'today' : ''}`}>{cell.day}</span>
                    {isAdmin && cell.inMonth && (
                      <button
                        type="button"
                        className="sw-cal-addbtn"
                        title={`Xếp lịch trực ngày ${cell.iso}`}
                        onClick={() => setAddModalDate(cell.iso)}
                      >
                        <Plus size={11} />
                      </button>
                    )}
                  </div>
                  <div className="sw-cal-events">
                    {dayShifts.map((ev) => {
                      const st = shiftStyle(ev.tenCa);
                      return (
                        <div
                          key={ev.id}
                          className="sw-cal-pill"
                          style={{ background: st.bg, borderLeft: `3px solid ${st.bd}`, color: st.fg }}
                          title={`${ev.tenNhanVien} · ${ev.tenCa} (${ev.gioBatDau}-${ev.gioKetThuc}) · ${ev.tenPhong || ev.tenKhoa}`}
                        >
                          <div style={{ flex: 1, minWidth: 0 }}>
                            <div style={{ fontWeight: 700, overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                              {ev.tenCa} {ev.gioBatDau ? `(${ev.gioBatDau})` : ''}
                            </div>
                            <div style={{ fontSize: 10.5, overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                              {isAdmin ? ev.tenNhanVien : (ev.tenPhong || ev.tenKhoa)}
                            </div>
                            {isAdmin && ev.tenPhong && (
                              <div style={{ fontSize: 10, opacity: 0.85, overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                                {ev.tenPhong}
                              </div>
                            )}
                          </div>
                          {isAdmin && (
                            <button
                              type="button"
                              className="sw-cal-delbtn"
                              title="Xóa ca trực"
                              onClick={() => handleDeleteShift(ev.id)}
                            >
                              <X size={10} />
                            </button>
                          )}
                        </div>
                      );
                    })}
                  </div>
                </div>
              );
            })}
          </div>
        </div>
      )}

      {/* ==================== TAB 2: STAFF PROFILE / DIRECTORY ==================== */}
      {tab === 'STAFF' && (
        <div style={{ flex: 1, minHeight: 0, display: 'flex', flexDirection: 'column', overflow: 'hidden' }}>
          {isAdmin && (
            <div className="sw-search-bar">
              <input placeholder="Tìm mã NV, họ tên, tài khoản, SĐT..." value={staffKw} onChange={(e) => { setStaffKw(e.target.value); setStaffPage(1); }} />
              <Search size={14} color="#2563eb" />
            </div>
          )}

          {!isAdmin && staffList[0] ? (
            <div style={{ padding: 14, overflow: 'auto', background: '#f5f7fa', flex: 1 }}>
              <div className="sw-section" style={{ maxWidth: 860 }}>
                <div className="sw-section-title">HỒ SƠ NHÂN VIÊN CÁ NHÂN (CHỈ XEM)</div>
                <div className="sw-form-grid" style={{ gridTemplateColumns: '1fr 1fr', background: '#fff', border: '1px solid #e2e8f0' }}>
                  <div className="sw-form-cell"><span>Mã nhân viên:</span><strong>{staffList[0].maNV}</strong></div>
                  <div className="sw-form-cell"><span>Tài khoản:</span><strong>{staffList[0].username}</strong></div>
                  <div className="sw-form-cell"><span>Họ và tên:</span><strong style={{ color: '#9b1c1c' }}>{staffList[0].hoTen}</strong></div>
                  <div className="sw-form-cell"><span>Chức vụ:</span><strong className="sw-val-blue">{staffList[0].chucVu || '—'}</strong></div>
                  <div className="sw-form-cell"><span>Ngày sinh / GT:</span><strong>{staffList[0].ngaySinh || '—'} ({staffList[0].gioiTinh === 'M' ? 'Nam' : 'Nữ'})</strong></div>
                  <div className="sw-form-cell"><span>Điện thoại:</span><strong>{staffList[0].sdt || '—'}</strong></div>
                  <div className="sw-form-cell"><span>Email:</span><strong>{staffList[0].email || '—'}</strong></div>
                  <div className="sw-form-cell"><span>Chứng chỉ hành nghề:</span><strong>{staffList[0].cchn || '—'}</strong></div>
                  <div className="sw-form-cell"><span>Ngày vào làm:</span><strong>{staffList[0].ngayVaoLam || '—'}</strong></div>
                  <div className="sw-form-cell"><span>Lương cơ bản:</span><strong className="sw-val-green">{fmt(staffList[0].luongCoBan)}</strong></div>
                  <div className="sw-form-cell" style={{ gridColumn: '1 / -1' }}><span>Địa chỉ:</span><strong>{staffList[0].diaChi || '—'}</strong></div>
                </div>
              </div>
            </div>
          ) : (
            <>
              <div className="sw-table-wrap">
                <table className="sw-table">
                  <thead>
                    <tr><th>Mã NV</th><th>Họ Tên</th><th>Tài Khoản</th><th>Chức Vụ</th><th>SĐT</th><th>CCHN</th><th style={{ textAlign: 'right' }}>Lương CB</th><th>Trạng Thái</th>{isAdmin && <th style={{ width: 90 }}>Thao Tác</th>}</tr>
                  </thead>
                  <tbody>
                    {staffList.map((s) => (
                      <tr key={s.id}>
                        <td><strong>{s.maNV}</strong></td><td><strong>{s.hoTen}</strong></td><td>{s.username}</td>
                        <td>{s.chucVu}</td><td>{s.sdt}</td><td>{s.cchn}</td>
                        <td style={{ textAlign: 'right' }}>{fmt(s.luongCoBan)}</td>
                        <td style={{ color: s.hoatDong ? '#15803d' : '#b91c1c', fontWeight: 600 }}>{s.hoatDong ? 'Hoạt động' : 'Đã khóa'}</td>
                        {isAdmin && (
                          <td>
                            <button type="button" className="sw-btn" style={{ height: 24 }} onClick={() => handleToggleStaff(s)}>
                              {s.hoatDong ? <><Lock size={11} /> Khóa</> : <><Unlock size={11} /> Mở</>}
                            </button>
                          </td>
                        )}
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
              <SwingPager page={staffPage} pageSize={staffSize} total={staffTotal} onChange={(p, sz) => { setStaffPage(p); setStaffSize(sz); }} />
            </>
          )}
        </div>
      )}

      {/* ==================== TAB 3: ATTENDANCE ==================== */}
      {tab === 'ATTENDANCE' && (
        <div style={{ flex: 1, minHeight: 0, display: 'flex', flexDirection: 'column', overflow: 'hidden' }}>
          <div style={{ display: 'flex', gap: 8, padding: 8, background: '#f8fafc', borderBottom: '1px solid #cbd5e1', alignItems: 'center' }}>
            <span>Từ ngày:</span><input type="date" className="sw-input" value={attFrom} onChange={(e) => { setAttFrom(e.target.value); setAttPage(1); }} />
            <span>Đến ngày:</span><input type="date" className="sw-input" value={attTo} onChange={(e) => { setAttTo(e.target.value); setAttPage(1); }} />
            <button type="button" className="sw-btn sw-btn-blue" onClick={loadAttendance}><Search size={12} /> Xem</button>
            <button type="button" className="sw-btn sw-btn-green" disabled={attTotal === 0} onClick={exportAttendance}>Xuất Excel</button>
          </div>
          <div className="sw-table-wrap">
            <table className="sw-table">
              <thead><tr><th>Ngày</th><th>Mã NV</th><th>Họ Tên</th><th>Ca Trực</th><th>Check-In</th><th>Check-Out</th><th style={{ textAlign: 'right' }}>Giờ Làm</th><th style={{ textAlign: 'right' }}>Đi Muộn</th><th style={{ textAlign: 'right' }}>Về Sớm</th><th>Trạng Thái</th></tr></thead>
              <tbody>
                {attList.map((a) => (
                  <tr key={a.id}>
                    <td>{a.ngay}</td><td>{a.maNV}</td><td><strong>{a.hoTen}</strong></td><td>{a.tenCa}</td>
                    <td>{a.checkIn || '—'}</td><td>{a.checkOut || '—'}</td>
                    <td style={{ textAlign: 'right', fontWeight: 600 }}>{a.soGioLam}h</td>
                    <td style={{ textAlign: 'right', color: a.soGioDiMuon > 0 ? '#b91c1c' : undefined }}>{a.soGioDiMuon}h</td>
                    <td style={{ textAlign: 'right', color: a.soGioVeSom > 0 ? '#b91c1c' : undefined }}>{a.soGioVeSom}h</td>
                    <td>{a.trangThai}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <SwingPager page={attPage} pageSize={attSize} total={attTotal} onChange={(p, sz) => { setAttPage(p); setAttSize(sz); }} />
        </div>
      )}

      {tab === 'LEAVE' && <LeavePanel isAdmin={isAdmin} userId={session.userId} facilityName={session.facilityName} employees={employees} />}

      {/* ==================== TAB 4: PAYROLL ==================== */}
      {tab === 'PAYROLL' && (
        <div style={{ flex: 1, minHeight: 0, display: 'flex', flexDirection: 'column', overflow: 'hidden' }}>
          <div style={{ display: 'flex', gap: 8, padding: 8, background: '#f8fafc', borderBottom: '1px solid #cbd5e1', alignItems: 'center' }}>
            <span className="sw-form-label" style={{ marginBottom: 0 }}>Kỳ lương:</span>
            <div style={{ width: 240 }}>
              <SwingSelect
                value={periodId}
                onChange={(v) => { setPeriodId(Number(v)); setPayPage(1); }}
                options={periods.map((p) => ({ value: p.id, label: `${p.tenKy} (${p.thang}/${p.nam})`, subLabel: p.daChot ? 'Đã chốt' : 'Đang mở' }))}
              />
            </div>
            <button type="button" className="sw-btn sw-btn-green" disabled={payTotal === 0} onClick={exportPayroll}>Xuất Excel</button>
          </div>
          <div className="sw-table-wrap">
            <table className="sw-table">
              <thead><tr><th>Mã NV</th><th>Họ Tên</th><th>Chức Vụ</th><th style={{ textAlign: 'right' }}>Lương CB</th><th style={{ textAlign: 'right' }}>Phụ Cấp</th><th style={{ textAlign: 'right' }}>Thù Lao Khám</th><th style={{ textAlign: 'right' }}>Khấu Trừ</th><th style={{ textAlign: 'right' }}>Thực Lĩnh</th><th style={{ width: 95 }}></th></tr></thead>
              <tbody>
                {slips.map((s) => (
                  <tr key={s.id}>
                    <td>{s.maNV}</td><td><strong>{s.hoTen}</strong></td><td>{s.chucVu}</td>
                    <td style={{ textAlign: 'right' }}>{fmt(s.luongCoBan)}</td>
                    <td style={{ textAlign: 'right' }}>{fmt(s.tongPhuCap)}</td>
                    <td style={{ textAlign: 'right' }}>{fmt(s.tongThuLaoKham)}</td>
                    <td style={{ textAlign: 'right', color: '#b91c1c' }}>{fmt(s.tongKhauTru)}</td>
                    <td style={{ textAlign: 'right', fontWeight: 700, color: '#15803d' }}>{fmt(s.thucLinh)}</td>
                    <td><button type="button" className="sw-btn" onClick={() => setPrintSlip(s)}><Printer size={11} /> Phiếu lương</button></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <SwingPager page={payPage} pageSize={paySize} total={payTotal} onChange={(p, sz) => { setPayPage(p); setPaySize(sz); }} />
        </div>
      )}

      {/* ADMIN MODAL: ASSIGN SHIFT */}
      {isAdmin && addModalDate && (
        <div className="sw-print-backdrop" onClick={() => setAddModalDate(null)}>
          <form onSubmit={handleAddShift} style={{ width: 440, background: '#fff', border: '1px solid #94a3b8', borderRadius: 5, overflow: 'hidden' }} onClick={(e) => e.stopPropagation()}>
            <div className="sw-print-titlebar">
              <span>Xếp Lịch Trực — Ngày {addModalDate}</span>
              <button type="button" className="sw-btn" style={{ height: 20 }} onClick={() => setAddModalDate(null)}>×</button>
            </div>
            <div style={{ padding: 14, display: 'flex', flexDirection: 'column', gap: 10 }}>
              <div>
                <div className="sw-form-label">Ngày trực (*)</div>
                <input type="date" className="sw-input" style={{ width: '100%' }} value={addModalDate} onChange={(e) => setAddModalDate(e.target.value)} required />
              </div>
              <div>
                <div className="sw-form-label">Nhân viên (*)</div>
                <SwingSelect
                  searchable
                  value={newEmpId}
                  onChange={(v) => setNewEmpId(Number(v))}
                  options={employees.map((e) => ({ value: e.id, label: e.hoTen, subLabel: `${e.maNV} · ${e.chucVu}` }))}
                />
              </div>
              <div>
                <div className="sw-form-label">Ca trực (*)</div>
                <SwingSelect
                  value={newShiftId}
                  onChange={(v) => setNewShiftId(Number(v))}
                  options={shifts.map((s) => ({ value: s.id, label: `${s.tenCa} (${s.gioBatDau} - ${s.gioKetThuc})` }))}
                />
              </div>
              <div>
                <div className="sw-form-label">Phòng khám phân công</div>
                <SwingSelect
                  searchable
                  value={newRoomId}
                  onChange={(v) => setNewRoomId(Number(v))}
                  options={[{ value: 0, label: '-- Không gắn phòng cụ thể --' }, ...rooms.map((r) => ({ value: r.id, label: r.tenPhong }))]}
                />
              </div>
              <div>
                <div className="sw-form-label">Ghi chú</div>
                <input className="sw-input" style={{ width: '100%' }} value={newNote} onChange={(e) => setNewNote(e.target.value)} />
              </div>
              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 8, marginTop: 4 }}>
                <button type="button" className="sw-btn" onClick={() => setAddModalDate(null)}>Hủy</button>
                <button type="submit" className="sw-btn sw-btn-primary" disabled={busy}>Lưu Lịch Trực</button>
              </div>
            </div>
          </form>
        </div>
      )}

      {/* PRINT PAYSLIP */}
      {printSlip && (
        <SwingPrintDialog title={`Phiếu Lương — ${printSlip.hoTen}`} onClose={() => setPrintSlip(null)}>
          <div style={{ textAlign: 'center', marginBottom: 14 }}>
            <div style={{ fontWeight: 700, fontSize: 14, textTransform: 'uppercase' }}>{session.facilityName}</div>
            <h2 style={{ margin: '8px 0', fontSize: 18 }}>PHIẾU LƯƠNG NHÂN VIÊN</h2>
          </div>
          <div style={{ marginBottom: 10 }}>
            <div>Họ và tên: <strong>{printSlip.hoTen}</strong> ({printSlip.maNV}) · Chức vụ: {printSlip.chucVu}</div>
          </div>
          <table className="sw-slip-table">
            <tbody>
              <tr><td>Lương cơ bản (Hệ số {printSlip.heSoLuong})</td><td style={{ textAlign: 'right' }}>{fmt(printSlip.luongCoBan)}</td></tr>
              <tr><td>Tổng phụ cấp</td><td style={{ textAlign: 'right' }}>{fmt(printSlip.tongPhuCap)}</td></tr>
              <tr><td>Tổng thù lao khám bệnh</td><td style={{ textAlign: 'right' }}>{fmt(printSlip.tongThuLaoKham)}</td></tr>
              <tr><td>Tổng khấu trừ</td><td style={{ textAlign: 'right' }}>-{fmt(printSlip.tongKhauTru)}</td></tr>
              <tr style={{ fontWeight: 700 }}><td>THỰC LĨNH</td><td style={{ textAlign: 'right' }}>{fmt(printSlip.thucLinh)}</td></tr>
            </tbody>
          </table>
        </SwingPrintDialog>
      )}
    </div>
  );
};
