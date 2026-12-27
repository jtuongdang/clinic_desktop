import React, { useCallback, useEffect, useState } from 'react';
import { BedDouble, RefreshCw, Search, Trash2, X } from 'lucide-react';
import { apiRequest } from '../lib/api';

export interface InpatientBedRow {
  idLuotKham: number;
  maLuotKham: string;
  maBenhNhan: string;
  tenBenhNhan: string;
  gioiTinh: string;
  tenKhoa: string;
  huongDieuTri: string;
  phanCongGiuong: string;
  tenBuong: string;
  maGiuong: string;
  ghiChu: string;
  thoiDiemNhapVien: string;
}

interface Props {
  initialVisitId?: number | null;
  onClose: () => void;
  onNotice?: (n: { type: 'ok' | 'err'; text: string }) => void;
}

export const InpatientBedModal: React.FC<Props> = ({ initialVisitId, onClose, onNotice }) => {
  const [rows, setRows] = useState<InpatientBedRow[]>([]);
  const [loading, setLoading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [kw, setKw] = useState('');
  const [onlyUnassigned, setOnlyUnassigned] = useState(false);
  const [selectedId, setSelectedId] = useState<number | null>(initialVisitId ?? null);
  const [wardName, setWardName] = useState('');
  const [bedCode, setBedCode] = useState('');
  const [note, setNote] = useState('');
  const [feedback, setFeedback] = useState<{ type: 'ok' | 'err'; text: string } | null>(null);

  const syncForm = useCallback((row: InpatientBedRow | null) => {
    if (!row) {
      setWardName('');
      setBedCode('');
      setNote('');
      return;
    }
    setWardName(row.tenBuong || '');
    setBedCode(row.maGiuong || '');
    setNote(row.ghiChu || '');
  }, []);

  const loadBeds = useCallback(async (keepId?: number | null) => {
    setLoading(true);
    try {
      const data = await apiRequest<InpatientBedRow[]>('/api/his/examination/inpatient-beds');
      setRows(data);
      const targetId = keepId !== undefined ? keepId : selectedId;
      const picked = data.find((r) => r.idLuotKham === targetId) || null;
      if (picked) {
        setSelectedId(picked.idLuotKham);
        syncForm(picked);
      } else {
        setSelectedId(null);
        syncForm(null);
      }
    } catch (e: unknown) {
      const msg = e instanceof Error ? e.message : 'Không thể tải danh sách nhập viện.';
      setFeedback({ type: 'err', text: msg });
    } finally {
      setLoading(false);
    }
  }, [selectedId, syncForm]);

  useEffect(() => {
    loadBeds(initialVisitId ?? null);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [initialVisitId]);

  const filtered = rows.filter((r) => {
    if (onlyUnassigned && r.phanCongGiuong.trim()) return false;
    const q = kw.trim().toLowerCase();
    if (!q) return true;
    const hay = `${r.maLuotKham} ${r.maBenhNhan} ${r.tenBenhNhan} ${r.tenKhoa} ${r.phanCongGiuong}`.toLowerCase();
    return hay.includes(q);
  });

  const selectedRow = rows.find((r) => r.idLuotKham === selectedId) || null;

  const handleAssign = async () => {
    if (!selectedRow) return;
    if (!wardName.trim() || !bedCode.trim()) {
      setFeedback({ type: 'err', text: 'Vui lòng nhập đầy đủ Buồng bệnh và Mã giường.' });
      return;
    }
    setSaving(true);
    setFeedback(null);
    try {
      await apiRequest(`/api/his/examination/visits/${selectedRow.idLuotKham}/bed`, {
        method: 'PUT',
        body: JSON.stringify({
          wardName: wardName.trim(),
          bedCode: bedCode.trim(),
          note: note.trim(),
        }),
      });
      const msg = `Đã phân giường cho ${selectedRow.tenBenhNhan} (Buồng: ${wardName.trim()} | Giường: ${bedCode.trim().toUpperCase()}).`;
      setFeedback({ type: 'ok', text: msg });
      onNotice?.({ type: 'ok', text: msg });
      await loadBeds(selectedRow.idLuotKham);
    } catch (e: unknown) {
      const msg = e instanceof Error ? e.message : 'Không thể lưu phân giường.';
      setFeedback({ type: 'err', text: msg });
    } finally {
      setSaving(false);
    }
  };

  const handleRelease = async () => {
    if (!selectedRow || !selectedRow.phanCongGiuong.trim()) return;
    if (!window.confirm(`Xác nhận trả giường hiện tại của bệnh nhân ${selectedRow.tenBenhNhan}?`)) return;
    setSaving(true);
    setFeedback(null);
    try {
      await apiRequest(`/api/his/examination/visits/${selectedRow.idLuotKham}/bed`, {
        method: 'DELETE',
      });
      const msg = `Đã trả giường cho ${selectedRow.tenBenhNhan}.`;
      setFeedback({ type: 'ok', text: msg });
      onNotice?.({ type: 'ok', text: msg });
      await loadBeds(selectedRow.idLuotKham);
    } catch (e: unknown) {
      const msg = e instanceof Error ? e.message : 'Không thể trả giường.';
      setFeedback({ type: 'err', text: msg });
    } finally {
      setSaving(false);
    }
  };

  const assignedCount = rows.filter((r) => r.phanCongGiuong.trim()).length;

  return (
    <div
      style={{
        position: 'fixed',
        inset: 0,
        background: 'rgba(15, 23, 42, 0.45)',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        zIndex: 1000,
        padding: 16,
      }}
      onClick={onClose}
    >
      <div
        style={{
          width: 'min(1080px, 96vw)',
          maxHeight: '90vh',
          background: '#f8fafc',
          border: '1px solid #94a3b8',
          borderRadius: 6,
          boxShadow: '0 20px 50px rgba(15,23,42,0.28)',
          display: 'flex',
          flexDirection: 'column',
          overflow: 'hidden',
        }}
        onClick={(e) => e.stopPropagation()}
      >
        <div
          style={{
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'space-between',
            padding: '10px 14px',
            background: '#1e3a8a',
            color: '#fff',
          }}
        >
          <div style={{ display: 'flex', alignItems: 'center', gap: 8, fontWeight: 700, fontSize: 14 }}>
            <BedDouble size={18} />
            <span>Phân Giường Nội Trú</span>
            <span style={{ fontWeight: 400, fontSize: 12, opacity: 0.9 }}>
              ({rows.length} lượt nội trú · {assignedCount} đã phân giường)
            </span>
          </div>
          <button
            type="button"
            onClick={onClose}
            style={{ background: 'transparent', border: 'none', color: '#fff', cursor: 'pointer', display: 'flex' }}
            aria-label="Đóng"
          >
            <X size={18} />
          </button>
        </div>

        <div
          style={{
            display: 'flex',
            alignItems: 'center',
            gap: 10,
            padding: '8px 12px',
            background: '#fff',
            borderBottom: '1px solid #cbd5e1',
            flexWrap: 'wrap',
          }}
        >
          <div className="sw-search-bar" style={{ width: 320, border: '1px solid #cbd5e1', borderRadius: 4 }}>
            <input
              placeholder="Tìm mã BN, họ tên, khoa, buồng/giường..."
              value={kw}
              onChange={(e) => setKw(e.target.value)}
            />
            <Search size={14} color="#2563eb" />
          </div>
          <label style={{ display: 'flex', alignItems: 'center', gap: 6, fontSize: 12.5, cursor: 'pointer' }}>
            <input
              type="checkbox"
              checked={onlyUnassigned}
              onChange={(e) => setOnlyUnassigned(e.target.checked)}
            />
            Chỉ hiện chưa phân giường
          </label>
          <button type="button" className="sw-btn" disabled={loading} onClick={() => loadBeds(selectedId)}>
            <RefreshCw size={13} /> Làm mới
          </button>
        </div>

        {feedback && <div className={`sw-notice ${feedback.type}`}>{feedback.text}</div>}

        <div style={{ flex: 1, minHeight: 220, maxHeight: 360, overflowY: 'auto', background: '#fff' }}>
          <table className="sw-table">
            <thead>
              <tr>
                <th>Mã lượt</th>
                <th>Mã BN</th>
                <th>Bệnh nhân</th>
                <th>Giới tính</th>
                <th>Khoa</th>
                <th>Hướng điều trị</th>
                <th>Buồng / Giường</th>
                <th>Ngày nhập viện</th>
              </tr>
            </thead>
            <tbody>
              {loading && rows.length === 0 ? (
                <tr>
                  <td colSpan={8} style={{ textAlign: 'center', padding: 20, color: '#64748b' }}>
                    Đang tải danh sách bệnh nhân nhập viện...
                  </td>
                </tr>
              ) : filtered.length === 0 ? (
                <tr>
                  <td colSpan={8} style={{ textAlign: 'center', padding: 20, color: '#64748b' }}>
                    Không có lượt nhập viện nào phù hợp.
                  </td>
                </tr>
              ) : (
                filtered.map((r) => {
                  const isSel = r.idLuotKham === selectedId;
                  return (
                    <tr
                      key={r.idLuotKham}
                      className={isSel ? 'selected' : ''}
                      style={{ cursor: 'pointer' }}
                      onClick={() => {
                        setSelectedId(r.idLuotKham);
                        syncForm(r);
                        setFeedback(null);
                      }}
                    >
                      <td>{r.maLuotKham}</td>
                      <td><strong>{r.maBenhNhan}</strong></td>
                      <td><strong>{r.tenBenhNhan}</strong></td>
                      <td>{r.gioiTinh === 'M' ? 'Nam' : r.gioiTinh === 'F' ? 'Nữ' : r.gioiTinh}</td>
                      <td>{r.tenKhoa}</td>
                      <td>{r.huongDieuTri || '—'}</td>
                      <td style={{ color: r.phanCongGiuong ? '#15803d' : '#b45309', fontWeight: 600 }}>
                        {r.phanCongGiuong || '(Chưa phân giường)'}
                      </td>
                      <td>{(r.thoiDiemNhapVien || '').replace('T', ' ').slice(0, 16) || '—'}</td>
                    </tr>
                  );
                })
              )}
            </tbody>
          </table>
        </div>

        <div style={{ padding: 12, background: '#f1f5f9', borderTop: '1px solid #cbd5e1', display: 'flex', flexDirection: 'column', gap: 10 }}>
          <div style={{ fontWeight: 700, fontSize: 13, color: '#0f172a' }}>
            {selectedRow
              ? `Lượt #${selectedRow.maLuotKham} — ${selectedRow.tenBenhNhan} (${selectedRow.maBenhNhan}) · ${selectedRow.tenKhoa}`
              : 'Chọn một lượt nhập viện ở bảng trên để phân hoặc trả giường'}
          </div>
          <div style={{ display: 'grid', gridTemplateColumns: '1.2fr 0.8fr 1.6fr', gap: 10 }}>
            <div>
              <div className="sw-form-label">Buồng bệnh (*)</div>
              <input
                className="sw-input"
                style={{ width: '100%' }}
                placeholder="VD: Buồng 101"
                disabled={!selectedRow || saving}
                value={wardName}
                onChange={(e) => setWardName(e.target.value)}
              />
            </div>
            <div>
              <div className="sw-form-label">Mã giường (*)</div>
              <input
                className="sw-input"
                style={{ width: '100%' }}
                placeholder="VD: G01"
                disabled={!selectedRow || saving}
                value={bedCode}
                onChange={(e) => setBedCode(e.target.value)}
              />
            </div>
            <div>
              <div className="sw-form-label">Ghi chú</div>
              <input
                className="sw-input"
                style={{ width: '100%' }}
                placeholder="VD: Theo dõi sau mổ, giường đầu cửa sổ..."
                disabled={!selectedRow || saving}
                value={note}
                onChange={(e) => setNote(e.target.value)}
              />
            </div>
          </div>

          <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 8 }}>
            <button
              type="button"
              className="sw-btn"
              disabled={!selectedRow || !selectedRow.phanCongGiuong.trim() || saving}
              onClick={handleRelease}
            >
              <Trash2 size={13} /> Trả giường
            </button>
            <button
              type="button"
              className="sw-btn sw-btn-blue"
              disabled={!selectedRow || saving}
              onClick={handleAssign}
            >
              <BedDouble size={13} /> {saving ? 'Đang lưu...' : 'Phân / Cập nhật giường'}
            </button>
            <button type="button" className="sw-btn" onClick={onClose}>
              Đóng
            </button>
          </div>
        </div>
      </div>
    </div>
  );
};
