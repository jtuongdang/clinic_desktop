import React, { useEffect, useState } from 'react';
import {
  ArrowRightLeft,
  CalendarClock,
  CalendarPlus,
  ChevronRight,
  Edit3,
  FileText,
  History,
  MoreHorizontal,
  RotateCcw,
  StickyNote,
  Volume2,
} from 'lucide-react';
import { apiRequest } from '../lib/api';
import { SwingPrintDialog } from './SwingPrintDialog';

export interface ContextQueuePatient {
  idLuotKham: number;
  maBenhNhan: string;
  hoTen: string;
  trangThaiLuotKham: string;
  loaiBenTra: string;
  tenPhongKham: string;
}

interface RoomOption {
  id: number;
  maPhong: string;
  tenPhong: string;
  maKhoa: number;
  tenKhoa: string;
}

interface HistoryRow {
  idLuotKham: number;
  maLuotKham: string;
  thoiDiemKham: string;
  tenPhong: string;
  chanDoan: string;
  trangThai: string;
}

interface CardData {
  maBenhNhan: string;
  maLuotKham: string;
  tenBenhNhan: string;
  gioiTinh: string;
  ngaySinh: string;
  tenKhoa: string;
  tenPhong: string;
  loaiDoiTuong: string;
  soTheBHYT: string;
  diaChi: string;
}

type ModalKind =
  | null
  | 'HISTORY'
  | 'TRANSFER'
  | 'MOVE_TODAY'
  | 'BOOK_REEXAM'
  | 'GUARDIAN'
  | 'NOTE'
  | 'CANCEL'
  | 'SUBJECT'
  | 'CARD'
  | 'TRANSFER_SLIP';

const defaultReexamDate = () => {
  const d = new Date();
  d.setDate(d.getDate() + 7);
  return d.toISOString().slice(0, 10);
};

export const QueueContextMenu: React.FC<{
  menu: { x: number; y: number; patient: ContextQueuePatient } | null;
  facilityName: string;
  onCloseMenu: () => void;
  onOpenEmr: (visitId: number) => void;
  onRefresh: (reselectVisitId?: number) => void;
  onNotice: (notice: { type: 'ok' | 'err'; text: string }) => void;
}> = ({ menu, facilityName, onCloseMenu, onOpenEmr, onRefresh, onNotice }) => {
  const [subOpen, setSubOpen] = useState(false);
  const [activeModal, setActiveModal] = useState<ModalKind>(null);
  const [target, setTarget] = useState<ContextQueuePatient | null>(null);
  const [busy, setBusy] = useState(false);

  // Modal states
  const [historyRows, setHistoryRows] = useState<HistoryRow[]>([]);
  const [rooms, setRooms] = useState<RoomOption[]>([]);
  const [transferRoomId, setTransferRoomId] = useState<number>(0);
  const [transferNote, setTransferNote] = useState('');
  const [transferSlipInfo, setTransferSlipInfo] = useState<{ room: string; dept: string } | null>(null);

  const [reexamDate, setReexamDate] = useState(defaultReexamDate());
  const [reexamReason, setReexamReason] = useState('Tái khám');

  const [guardianName, setGuardianName] = useState('');
  const [guardianPhone, setGuardianPhone] = useState('');
  const [visitNote, setVisitNote] = useState('');
  const [cancelReason, setCancelReason] = useState('');
  const [subjectType, setSubjectType] = useState('BHYT');
  const [cardData, setCardData] = useState<CardData | null>(null);

  useEffect(() => {
    setSubOpen(false);
    if (!menu) return;
    const onDown = (e: MouseEvent) => {
      const el = e.target as HTMLElement | null;
      if (!el?.closest('.sw-ctx-menu')) onCloseMenu();
    };
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onCloseMenu();
    };
    window.addEventListener('mousedown', onDown);
    window.addEventListener('keydown', onKey);
    return () => {
      window.removeEventListener('mousedown', onDown);
      window.removeEventListener('keydown', onKey);
    };
  }, [menu, onCloseMenu]);

  const closeModal = () => {
    setActiveModal(null);
    setBusy(false);
  };

  const runDirectAction = async (patient: ContextQueuePatient, action: 'EMR' | 'CALL' | 'REOPEN') => {
    onCloseMenu();
    if (action === 'EMR') {
      onOpenEmr(patient.idLuotKham);
      return;
    }
    try {
      if (action === 'CALL') {
        await apiRequest(`/api/his/examination/visits/${patient.idLuotKham}/call`, { method: 'POST' });
        onNotice({ type: 'ok', text: `Đã gọi bệnh nhân ${patient.hoTen} (${patient.maBenhNhan}) vào phòng khám.` });
        onRefresh(patient.idLuotKham);
      } else if (action === 'REOPEN') {
        const reason = window.prompt(`Lý do mở lại bệnh án của ${patient.hoTen}:`)?.trim();
        if (!reason) return;
        await apiRequest(`/api/his/examination/visits/${patient.idLuotKham}/reopen`, { method: 'POST', body: JSON.stringify({ reason }) });
        onNotice({ type: 'ok', text: `Đã mở lại bệnh án cho ${patient.hoTen}.` });
        onRefresh(patient.idLuotKham);
      }
    } catch (e) {
      onNotice({ type: 'err', text: (e as Error).message });
    }
  };

  const openModalFor = async (patient: ContextQueuePatient, kind: ModalKind) => {
    onCloseMenu();
    setTarget(patient);
    setBusy(true);
    try {
      if (kind === 'HISTORY') {
        const rows = await apiRequest<HistoryRow[]>(`/api/his/examination/visits/${patient.idLuotKham}/history`);
        setHistoryRows(rows || []);
        setActiveModal('HISTORY');
      } else if (kind === 'TRANSFER') {
        const list = await apiRequest<RoomOption[]>('/api/his/examination/rooms');
        setRooms(list || []);
        setTransferRoomId(list?.[0]?.id || 0);
        setTransferNote('');
        setActiveModal('TRANSFER');
      } else if (kind === 'MOVE_TODAY') {
        setActiveModal('MOVE_TODAY');
      } else if (kind === 'BOOK_REEXAM') {
        setReexamDate(defaultReexamDate());
        setReexamReason('Tái khám');
        setActiveModal('BOOK_REEXAM');
      } else if (kind === 'GUARDIAN') {
        const g = await apiRequest<{ tenNguoiLienHe: string; soDienThoaiLienHe: string }>(`/api/his/examination/visits/${patient.idLuotKham}/guardian`);
        setGuardianName(g.tenNguoiLienHe || '');
        setGuardianPhone(g.soDienThoaiLienHe || '');
        setActiveModal('GUARDIAN');
      } else if (kind === 'NOTE') {
        const res = await apiRequest<{ note: string }>(`/api/his/examination/visits/${patient.idLuotKham}/note`);
        setVisitNote(res.note || '');
        setActiveModal('NOTE');
      } else if (kind === 'CANCEL') {
        setCancelReason('');
        setActiveModal('CANCEL');
      } else if (kind === 'SUBJECT') {
        setSubjectType(patient.loaiBenTra === 'BHYT' ? 'THU_PHI' : 'BHYT');
        setActiveModal('SUBJECT');
      } else if (kind === 'CARD') {
        const c = await apiRequest<CardData>(`/api/his/examination/visits/${patient.idLuotKham}/card`);
        setCardData(c);
        setActiveModal('CARD');
      }
    } catch (e) {
      onNotice({ type: 'err', text: (e as Error).message });
    } finally {
      setBusy(false);
    }
  };

  const submitTransfer = async () => {
    if (!target || !transferRoomId) return;
    setBusy(true);
    try {
      const res = await apiRequest<{ newRoomName: string; newDeptName: string }>(`/api/his/examination/visits/${target.idLuotKham}/transfer-room`, {
        method: 'POST',
        body: JSON.stringify({ roomId: transferRoomId, note: transferNote }),
      });
      setTransferSlipInfo({ room: res.newRoomName, dept: res.newDeptName });
      setActiveModal('TRANSFER_SLIP');
      onNotice({ type: 'ok', text: `Đã chuyển ${target.hoTen} sang ${res.newRoomName}.` });
      onRefresh(target.idLuotKham);
    } catch (e) {
      onNotice({ type: 'err', text: (e as Error).message });
      setBusy(false);
    }
  };

  const submitMoveToday = async () => {
    if (!target) return;
    setBusy(true);
    try {
      const res = await apiRequest<{ alreadyToday: boolean; newDate: string; newQueueNo: string }>(
        `/api/his/examination/visits/${target.idLuotKham}/move-today`,
        { method: 'POST' },
      );
      closeModal();
      if (res.alreadyToday) {
        onNotice({ type: 'ok', text: `Lượt khám đã nằm trong ngày hôm nay (STT: ${res.newQueueNo}).` });
      } else {
        onNotice({ type: 'ok', text: `Đã chuyển lượt khám của ${target.hoTen} sang ngày ${res.newDate} (STT mới: ${res.newQueueNo}).` });
      }
      onRefresh(target.idLuotKham);
    } catch (e) {
      onNotice({ type: 'err', text: (e as Error).message });
      setBusy(false);
    }
  };

  const submitReexam = async () => {
    if (!target || !reexamDate) return;
    setBusy(true);
    try {
      await apiRequest(`/api/his/examination/visits/${target.idLuotKham}/book-reexam`, {
        method: 'POST',
        body: JSON.stringify({ date: reexamDate, reason: reexamReason }),
      });
      closeModal();
      onNotice({ type: 'ok', text: `Đã lưu lịch hẹn tái khám ngày ${reexamDate} cho ${target.hoTen}.` });
    } catch (e) {
      onNotice({ type: 'err', text: (e as Error).message });
      setBusy(false);
    }
  };

  const submitGuardian = async () => {
    if (!target) return;
    setBusy(true);
    try {
      await apiRequest(`/api/his/examination/visits/${target.idLuotKham}/guardian`, {
        method: 'PUT',
        body: JSON.stringify({ tenNguoiLienHe: guardianName, soDienThoaiLienHe: guardianPhone }),
      });
      closeModal();
      onNotice({ type: 'ok', text: `Đã cập nhật thông tin Bố/Mẹ/NND cho ${target.hoTen}.` });
    } catch (e) {
      onNotice({ type: 'err', text: (e as Error).message });
      setBusy(false);
    }
  };

  const submitNote = async () => {
    if (!target) return;
    setBusy(true);
    try {
      await apiRequest(`/api/his/examination/visits/${target.idLuotKham}/note`, {
        method: 'PUT',
        body: JSON.stringify({ note: visitNote }),
      });
      closeModal();
      onNotice({ type: 'ok', text: `Đã lưu ghi chú lượt khám cho ${target.hoTen}.` });
    } catch (e) {
      onNotice({ type: 'err', text: (e as Error).message });
      setBusy(false);
    }
  };

  const submitCancel = async () => {
    if (!target || !cancelReason.trim()) {
      onNotice({ type: 'err', text: 'Vui lòng nhập lý do hủy tiếp đón.' });
      return;
    }
    setBusy(true);
    try {
      await apiRequest(`/api/his/examination/visits/${target.idLuotKham}/cancel-reception`, {
        method: 'POST',
        body: JSON.stringify({ reason: cancelReason.trim() }),
      });
      closeModal();
      onNotice({ type: 'ok', text: `Đã hủy tiếp đón lượt khám của ${target.hoTen}.` });
      onRefresh();
    } catch (e) {
      onNotice({ type: 'err', text: (e as Error).message });
      setBusy(false);
    }
  };

  const submitSubject = async () => {
    if (!target) return;
    setBusy(true);
    try {
      await apiRequest(`/api/his/examination/visits/${target.idLuotKham}/change-subject`, {
        method: 'POST',
        body: JSON.stringify({ subjectType }),
      });
      closeModal();
      onNotice({ type: 'ok', text: `Đã đổi đối tượng khám của ${target.hoTen} sang ${subjectType}.` });
      onRefresh(target.idLuotKham);
    } catch (e) {
      onNotice({ type: 'err', text: (e as Error).message });
      setBusy(false);
    }
  };

  const isDone = menu?.patient.trangThaiLuotKham === 'HOAN_THANH';
  const menuLeft = menu ? Math.min(menu.x, window.innerWidth - 280) : 0;
  const menuTop = menu ? Math.min(menu.y, window.innerHeight - 360) : 0;

  return (
    <>
      {menu && (
        <div className="sw-ctx-menu" style={{ left: menuLeft, top: menuTop }}>
          <button type="button" className="sw-ctx-item" onClick={() => runDirectAction(menu.patient, 'EMR')}>
            <FileText size={14} /> <span>Bệnh Án</span>
          </button>
          <button
            type="button"
            className="sw-ctx-item"
            disabled={isDone}
            onClick={() => runDirectAction(menu.patient, 'CALL')}
          >
            <Volume2 size={14} /> <span>Gọi Bệnh Nhân</span>
          </button>
          <button type="button" className="sw-ctx-item" onClick={() => openModalFor(menu.patient, 'HISTORY')}>
            <History size={14} /> <span>Lịch Sử Khám Bệnh</span>
          </button>
          {!isDone && (
            <>
              <button type="button" className="sw-ctx-item" onClick={() => openModalFor(menu.patient, 'TRANSFER')}>
                <ArrowRightLeft size={14} /> <span>Chuyển Bệnh Nhân Sang Phòng Khác</span>
              </button>
              <button type="button" className="sw-ctx-item" onClick={() => openModalFor(menu.patient, 'MOVE_TODAY')}>
                <CalendarClock size={14} /> <span>Chuyển Lượt Khám Sang Hôm Nay</span>
              </button>
            </>
          )}
          <button type="button" className="sw-ctx-item" onClick={() => openModalFor(menu.patient, 'BOOK_REEXAM')}>
            <CalendarPlus size={14} /> <span>Đặt Hẹn</span>
          </button>
          <button type="button" className="sw-ctx-item" onClick={() => openModalFor(menu.patient, 'GUARDIAN')}>
            <Edit3 size={14} /> <span>Sửa Thông Tin Bố, Mẹ, NND</span>
          </button>
          <button type="button" className="sw-ctx-item" onClick={() => openModalFor(menu.patient, 'NOTE')}>
            <StickyNote size={14} /> <span>Thông Tin Ghi Chú</span>
          </button>
          {isDone && (
            <button type="button" className="sw-ctx-item" onClick={() => runDirectAction(menu.patient, 'REOPEN')}>
              <RotateCcw size={14} /> <span>Mở Lại Bệnh Án</span>
            </button>
          )}
          <div className="sw-ctx-sep" />
          <div
            className="sw-ctx-sub-wrap"
            onMouseEnter={() => setSubOpen(true)}
            onMouseLeave={() => setSubOpen(false)}
          >
            <button
              type="button"
              className={`sw-ctx-item ${subOpen ? 'active' : ''}`}
              onClick={() => setSubOpen((v) => !v)}
            >
              <MoreHorizontal size={14} />
              <span style={{ flex: 1 }}>Chức Năng Khác</span>
              <ChevronRight size={14} />
            </button>
            {subOpen && (
              <div className="sw-ctx-submenu">
                {!isDone && (
                  <button type="button" className="sw-ctx-item" onClick={() => openModalFor(menu.patient, 'CANCEL')}>
                    <span>Hủy tiếp đón</span>
                  </button>
                )}
                <button type="button" className="sw-ctx-item" onClick={() => openModalFor(menu.patient, 'CARD')}>
                  <span>In thẻ khám bệnh</span>
                </button>
                <button type="button" className="sw-ctx-item" onClick={() => openModalFor(menu.patient, 'SUBJECT')}>
                  <span>Đổi đối tượng khám (BHYT / Viện phí)</span>
                </button>
              </div>
            )}
          </div>
        </div>
      )}

      {/* 1. Lịch sử khám bệnh */}
      {activeModal === 'HISTORY' && target && (
        <div className="sw-print-backdrop" onClick={closeModal}>
          <div style={{ background: '#fff', border: '1px solid #000', width: 760, maxWidth: '94vw', maxHeight: '85vh', display: 'flex', flexDirection: 'column' }} onClick={(e) => e.stopPropagation()}>
            <div className="sw-print-titlebar">
              <span>Lịch Sử Khám Bệnh — {target.hoTen} ({target.maBenhNhan})</span>
              <button type="button" className="sw-btn" style={{ height: 22 }} onClick={closeModal}>×</button>
            </div>
            <div style={{ padding: 10, overflow: 'auto' }}>
              <table className="sw-table">
                <thead>
                  <tr>
                    <th style={{ width: 90 }}>Mã LK</th>
                    <th style={{ width: 135 }}>Ngày khám</th>
                    <th style={{ width: 150 }}>Phòng khám</th>
                    <th>Chẩn đoán</th>
                    <th style={{ width: 110 }}>Trạng thái</th>
                  </tr>
                </thead>
                <tbody>
                  {historyRows.length === 0 ? (
                    <tr><td colSpan={5} style={{ textAlign: 'center', padding: 16 }}>Chưa có lịch sử khám bệnh.</td></tr>
                  ) : historyRows.map((r) => (
                    <tr key={r.idLuotKham}>
                      <td><strong>{r.maLuotKham}</strong></td>
                      <td>{r.thoiDiemKham}</td>
                      <td>{r.tenPhong}</td>
                      <td>{r.chanDoan || '—'}</td>
                      <td>{r.trangThai}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <div style={{ padding: 8, borderTop: '1px solid #000', textAlign: 'right' }}>
              <button type="button" className="sw-btn" onClick={closeModal}>Đóng</button>
            </div>
          </div>
        </div>
      )}

      {/* 2. Chuyển phòng khám */}
      {activeModal === 'TRANSFER' && target && (
        <div className="sw-print-backdrop" onClick={closeModal}>
          <div style={{ background: '#fff', border: '1px solid #000', width: 460, maxWidth: '94vw' }} onClick={(e) => e.stopPropagation()}>
            <div className="sw-print-titlebar">
              <span>Chuyển Bệnh Nhân Sang Phòng Khác</span>
              <button type="button" className="sw-btn" style={{ height: 22 }} onClick={closeModal}>×</button>
            </div>
            <div style={{ padding: 12, display: 'grid', gap: 10 }}>
              <div>Bệnh nhân: <strong>{target.hoTen}</strong> ({target.maBenhNhan}) · Phòng hiện tại: <strong>{target.tenPhongKham}</strong></div>
              <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                <label style={{ width: 115, fontWeight: 600 }}>Phòng đích (*):</label>
                <select className="sw-select" style={{ flex: 1 }} value={transferRoomId} onChange={(e) => setTransferRoomId(Number(e.target.value))}>
                  {rooms.map((r) => (
                    <option key={r.id} value={r.id}>{r.tenPhong} ({r.tenKhoa})</option>
                  ))}
                </select>
              </div>
              <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                <label style={{ width: 115, fontWeight: 600 }}>Lý do chuyển:</label>
                <input className="sw-input" style={{ flex: 1 }} placeholder="Nhập lý do chuyển phòng..." value={transferNote} onChange={(e) => setTransferNote(e.target.value)} />
              </div>
            </div>
            <div style={{ padding: 8, borderTop: '1px solid #000', display: 'flex', justifyContent: 'flex-end', gap: 8 }}>
              <button type="button" className="sw-btn" onClick={closeModal}>Hủy</button>
              <button type="button" className="sw-btn sw-btn-primary" disabled={busy || !transferRoomId} onClick={submitTransfer}>Xác nhận chuyển phòng</button>
            </div>
          </div>
        </div>
      )}

      {/* 2b. In phiếu chuyển phòng khám */}
      {activeModal === 'TRANSFER_SLIP' && target && transferSlipInfo && (
        <SwingPrintDialog title={`Phiếu Chuyển Phòng Khám — ${target.hoTen}`} onClose={closeModal}>
          <div style={{ fontWeight: 700, textTransform: 'uppercase', marginBottom: 8 }}>{facilityName}</div>
          <h2 style={{ textAlign: 'center', fontSize: 18, margin: '8px 0 14px' }}>PHIẾU CHUYỂN PHÒNG KHÁM</h2>
          <div style={{ lineHeight: 1.8 }}>
            <div>Bệnh nhân: <strong style={{ textTransform: 'uppercase' }}>{target.hoTen}</strong> · Mã BN: <strong>{target.maBenhNhan}</strong></div>
            <div>Phòng khám cũ: <strong>{target.tenPhongKham}</strong></div>
            <div>Chuyển đến phòng khám: <strong>{transferSlipInfo.room}</strong> ({transferSlipInfo.dept})</div>
            <div>Lý do chuyển: {transferNote || 'Chuyển chuyên khoa khám bệnh'}</div>
          </div>
          <div style={{ textAlign: 'right', marginTop: 28 }}>
            <strong>BÁC SĨ CHỈ ĐỊNH</strong>
            <div style={{ marginTop: 42 }}>__________________________</div>
          </div>
        </SwingPrintDialog>
      )}

      {/* 3. Chuyển lượt khám sang hôm nay */}
      {activeModal === 'MOVE_TODAY' && target && (
        <div className="sw-print-backdrop" onClick={closeModal}>
          <div style={{ background: '#fff', border: '1px solid #000', width: 440, maxWidth: '94vw' }} onClick={(e) => e.stopPropagation()}>
            <div className="sw-print-titlebar">
              <span>Chuyển Lượt Khám Sang Hôm Nay</span>
              <button type="button" className="sw-btn" style={{ height: 22 }} onClick={closeModal}>×</button>
            </div>
            <div style={{ padding: 12, lineHeight: 1.6 }}>
              Chuyển lượt khám của bệnh nhân <strong>{target.hoTen} ({target.maBenhNhan})</strong> sang ngày hôm nay và cấp lại số thứ tự mới cho phòng khám <strong>{target.tenPhongKham}</strong>?
            </div>
            <div style={{ padding: 8, borderTop: '1px solid #000', display: 'flex', justifyContent: 'flex-end', gap: 8 }}>
              <button type="button" className="sw-btn" onClick={closeModal}>Hủy</button>
              <button type="button" className="sw-btn sw-btn-primary" disabled={busy} onClick={submitMoveToday}>Chuyển sang hôm nay</button>
            </div>
          </div>
        </div>
      )}

      {/* 4. Đặt hẹn tái khám */}
      {activeModal === 'BOOK_REEXAM' && target && (
        <div className="sw-print-backdrop" onClick={closeModal}>
          <div style={{ background: '#fff', border: '1px solid #000', width: 440, maxWidth: '94vw' }} onClick={(e) => e.stopPropagation()}>
            <div className="sw-print-titlebar">
              <span>Đặt Hẹn Tái Khám</span>
              <button type="button" className="sw-btn" style={{ height: 22 }} onClick={closeModal}>×</button>
            </div>
            <div style={{ padding: 12, display: 'grid', gap: 10 }}>
              <div>Bệnh nhân: <strong>{target.hoTen}</strong> ({target.maBenhNhan})</div>
              <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                <label style={{ width: 110, fontWeight: 600 }}>Ngày hẹn (*):</label>
                <input type="date" className="sw-input" style={{ flex: 1 }} value={reexamDate} onChange={(e) => setReexamDate(e.target.value)} />
              </div>
              <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                <label style={{ width: 110, fontWeight: 600 }}>Lý do hẹn:</label>
                <input className="sw-input" style={{ flex: 1 }} value={reexamReason} onChange={(e) => setReexamReason(e.target.value)} />
              </div>
            </div>
            <div style={{ padding: 8, borderTop: '1px solid #000', display: 'flex', justifyContent: 'flex-end', gap: 8 }}>
              <button type="button" className="sw-btn" onClick={closeModal}>Hủy</button>
              <button type="button" className="sw-btn sw-btn-primary" disabled={busy || !reexamDate} onClick={submitReexam}>Lưu lịch hẹn</button>
            </div>
          </div>
        </div>
      )}

      {/* 5. Sửa Thông Tin Bố, Mẹ, NND */}
      {activeModal === 'GUARDIAN' && target && (
        <div className="sw-print-backdrop" onClick={closeModal}>
          <div style={{ background: '#fff', border: '1px solid #000', width: 440, maxWidth: '94vw' }} onClick={(e) => e.stopPropagation()}>
            <div className="sw-print-titlebar">
              <span>Sửa Thông Tin Bố, Mẹ, NND — {target.hoTen}</span>
              <button type="button" className="sw-btn" style={{ height: 22 }} onClick={closeModal}>×</button>
            </div>
            <div style={{ padding: 12, display: 'grid', gap: 10 }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                <label style={{ width: 135, fontWeight: 600 }}>Họ tên Bố/Mẹ/NND:</label>
                <input className="sw-input" style={{ flex: 1 }} value={guardianName} onChange={(e) => setGuardianName(e.target.value)} />
              </div>
              <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                <label style={{ width: 135, fontWeight: 600 }}>SĐT liên hệ:</label>
                <input className="sw-input" style={{ flex: 1 }} value={guardianPhone} onChange={(e) => setGuardianPhone(e.target.value)} />
              </div>
            </div>
            <div style={{ padding: 8, borderTop: '1px solid #000', display: 'flex', justifyContent: 'flex-end', gap: 8 }}>
              <button type="button" className="sw-btn" onClick={closeModal}>Hủy</button>
              <button type="button" className="sw-btn sw-btn-primary" disabled={busy} onClick={submitGuardian}>Lưu thông tin</button>
            </div>
          </div>
        </div>
      )}

      {/* 6. Thông Tin Ghi Chú */}
      {activeModal === 'NOTE' && target && (
        <div className="sw-print-backdrop" onClick={closeModal}>
          <div style={{ background: '#fff', border: '1px solid #000', width: 480, maxWidth: '94vw' }} onClick={(e) => e.stopPropagation()}>
            <div className="sw-print-titlebar">
              <span>Thông Tin Ghi Chú — {target.hoTen}</span>
              <button type="button" className="sw-btn" style={{ height: 22 }} onClick={closeModal}>×</button>
            </div>
            <div style={{ padding: 12 }}>
              <textarea className="sw-textarea" rows={5} style={{ width: '100%' }} value={visitNote} onChange={(e) => setVisitNote(e.target.value)} placeholder="Nhập ghi chú lượt khám..." />
            </div>
            <div style={{ padding: 8, borderTop: '1px solid #000', display: 'flex', justifyContent: 'flex-end', gap: 8 }}>
              <button type="button" className="sw-btn" onClick={closeModal}>Hủy</button>
              <button type="button" className="sw-btn sw-btn-primary" disabled={busy} onClick={submitNote}>Lưu ghi chú</button>
            </div>
          </div>
        </div>
      )}

      {/* 7. Hủy tiếp đón */}
      {activeModal === 'CANCEL' && target && (
        <div className="sw-print-backdrop" onClick={closeModal}>
          <div style={{ background: '#fff', border: '1px solid #000', width: 450, maxWidth: '94vw' }} onClick={(e) => e.stopPropagation()}>
            <div className="sw-print-titlebar">
              <span>Hủy Tiếp Đón — {target.hoTen}</span>
              <button type="button" className="sw-btn" style={{ height: 22 }} onClick={closeModal}>×</button>
            </div>
            <div style={{ padding: 12, display: 'grid', gap: 10 }}>
              <div>Xác nhận hủy tiếp đón lượt khám của <strong>{target.hoTen} ({target.maBenhNhan})</strong>?</div>
              <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                <label style={{ width: 95, fontWeight: 600 }}>Lý do hủy (*):</label>
                <input className="sw-input" style={{ flex: 1 }} placeholder="Nhập lý do hủy tiếp đón..." value={cancelReason} onChange={(e) => setCancelReason(e.target.value)} />
              </div>
            </div>
            <div style={{ padding: 8, borderTop: '1px solid #000', display: 'flex', justifyContent: 'flex-end', gap: 8 }}>
              <button type="button" className="sw-btn" onClick={closeModal}>Đóng</button>
              <button type="button" className="sw-btn sw-btn-danger" disabled={busy || !cancelReason.trim()} onClick={submitCancel}>Xác nhận hủy tiếp đón</button>
            </div>
          </div>
        </div>
      )}

      {/* 8. Đổi đối tượng khám */}
      {activeModal === 'SUBJECT' && target && (
        <div className="sw-print-backdrop" onClick={closeModal}>
          <div style={{ background: '#fff', border: '1px solid #000', width: 420, maxWidth: '94vw' }} onClick={(e) => e.stopPropagation()}>
            <div className="sw-print-titlebar">
              <span>Đổi Đối Tượng Khám — {target.hoTen}</span>
              <button type="button" className="sw-btn" style={{ height: 22 }} onClick={closeModal}>×</button>
            </div>
            <div style={{ padding: 12, display: 'grid', gap: 10 }}>
              <div>Đối tượng hiện tại: <strong>{target.loaiBenTra}</strong></div>
              <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                <label style={{ width: 125, fontWeight: 600 }}>Đối tượng mới:</label>
                <select className="sw-select" style={{ flex: 1 }} value={subjectType} onChange={(e) => setSubjectType(e.target.value)}>
                  <option value="BHYT">BHYT (Bảo hiểm y tế)</option>
                  <option value="THU_PHI">THU_PHI (Viện phí)</option>
                  <option value="YEU_CAU">YEU_CAU (Khám theo yêu cầu)</option>
                </select>
              </div>
            </div>
            <div style={{ padding: 8, borderTop: '1px solid #000', display: 'flex', justifyContent: 'flex-end', gap: 8 }}>
              <button type="button" className="sw-btn" onClick={closeModal}>Hủy</button>
              <button type="button" className="sw-btn sw-btn-primary" disabled={busy} onClick={submitSubject}>Lưu đối tượng</button>
            </div>
          </div>
        </div>
      )}

      {/* 9. In thẻ khám bệnh */}
      {activeModal === 'CARD' && cardData && (
        <SwingPrintDialog title={`Thẻ Khám Bệnh — ${cardData.tenBenhNhan}`} onClose={closeModal}>
          <div style={{ border: '2px solid #000', padding: 14, maxWidth: 480, margin: '0 auto' }}>
            <div style={{ textAlign: 'center', borderBottom: '1px solid #000', paddingBottom: 6, marginBottom: 10 }}>
              <div style={{ fontWeight: 700, textTransform: 'uppercase' }}>{facilityName}</div>
              <h2 style={{ margin: '4px 0 0', fontSize: 17 }}>THẺ KHÁM BỆNH</h2>
            </div>
            <div style={{ lineHeight: 1.8 }}>
              <div>Mã BN: <strong>{cardData.maBenhNhan}</strong> · Mã LK: <strong>{cardData.maLuotKham}</strong></div>
              <div>Họ tên: <strong style={{ textTransform: 'uppercase' }}>{cardData.tenBenhNhan}</strong> ({cardData.gioiTinh})</div>
              <div>Ngày sinh: <strong>{cardData.ngaySinh || '—'}</strong></div>
              <div>Khoa / Phòng: <strong>{cardData.tenKhoa} &gt; {cardData.tenPhong}</strong></div>
              <div>Đối tượng: <strong>{cardData.loaiDoiTuong}</strong> {cardData.soTheBHYT ? `(${cardData.soTheBHYT})` : ''}</div>
              <div>Địa chỉ: {cardData.diaChi || '—'}</div>
            </div>
          </div>
        </SwingPrintDialog>
      )}
    </>
  );
};
