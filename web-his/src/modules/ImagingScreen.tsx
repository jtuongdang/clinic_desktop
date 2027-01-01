import React, { useCallback, useEffect, useRef, useState } from 'react';
import { CheckCircle2, ImagePlus, Printer, RefreshCw, Save, Search, Sparkles, Trash2, X, ZoomIn } from 'lucide-react';
import { apiRequest, getStoredToken, isAiImage, withAuthToken } from '../lib/api';
import type { HisSession } from '../types/auth';
import { SwingPager } from '../components/SwingPager';
import { SwingPrintDialog } from '../components/SwingPrintDialog';
import { QueueStatusBadge, QueueStatusLegend, QueueSttCell } from '../components/QueueStatusCell';

interface ImagingRow {
  id: number; maPhieu: string; maBenhNhan: string; tenBenhNhan: string; ngaySinh: string; gioiTinh: string;
  diaChi: string; tenDichVu: string; bacSiChiDinh: string; bacSiThucHien: string; trangThai: string;
  ketQua: string; ketLuan: string; lyDoKham: string; imageUrls?: string[];
}

interface AiHealth {
  online: boolean;
  unetModelLoaded: boolean;
  yoloModelLoaded: boolean;
  device?: string;
}

interface AiLesion {
  class_name: string;
  confidence: number;
  lung_zone?: string;
}

interface AiAnalysisResult {
  examId: string;
  sourceFilename: string;
  dimensions: string;
  latency?: { total_ms?: number; unet_ms?: number; yolo_ms?: number };
  biomarkers?: {
    cardiothoracic_ratio?: { ctr_value?: number | null };
    pleural_collapse?: { detected?: boolean; collapse_percentage?: number; ptx_pixels?: number };
  };
  findings?: {
    pneumothorax_segmentation?: { detected?: boolean; collapse_percentage?: number; ptx_pixels?: number };
    localized_lesions?: AiLesion[];
    total_lesions_count?: number;
  };
  artifacts?: {
    rawUrl?: string;
    compositeUrl?: string;
    segUrl?: string;
    detUrl?: string;
  };
  draftKetQua?: string;
  draftKetLuan?: string;
  disclaimer?: string;
}

const translateAiClass = (raw: string) => {
  switch (raw) {
    case 'Cardiomegaly': return 'Bóng tim to';
    case 'Aortic enlargement': return 'Quai ĐMC giãn/vồng';
    case 'Pleural pathology': return 'Bệnh lý màng phổi';
    case 'Parenchymal opacity': return 'Đám mờ nhu mô phổi';
    default: return raw || 'Tổn thương';
  }
};

const translateAiZone = (raw?: string) => {
  switch (raw) {
    case 'Apical / Upper Zone': return 'vùng đỉnh/trên';
    case 'Mid Lung Zone': return 'vùng giữa phổi';
    case 'Basal / Lower Zone': return 'vùng đáy/dưới';
    default: return raw || '—';
  }
};

/** Dòng mở đầu mọi mô tả do AI soạn, trùng với API. */
const AI_MARK = '[Hỗ trợ AI X-quang ngực';
const LOCKED_HINT = 'Phiếu đã trả kết quả hoặc đã hủy, không thể thay đổi ảnh';

/** Kết luận AI soạn, kể cả khi đã lưu nháp và mở lại. */
const AI_CONCLUSION = /^\s*AI (gợi ý cần rà soát|chưa ghi nhận)/;
/** Phiếu ở các trạng thái này không nhận thay đổi ảnh nữa, trùng với API. */
const CLOSED_STATUS = new Set(['DA_CO_KET_QUA', 'DA_DUYET_KET_QUA', 'DA_HUY']);

const normVi = (s: string) =>
  (s || '').normalize('NFD').replace(/[\u0300-\u036f]/g, '').replace(/[đĐ]/g, 'd').toLowerCase();

function getPreset(serviceName: string, level: 0 | 1 | 2): { ketQua: string; ketLuan: string } {
  const n = normVi(serviceName);
  if (n.includes('sieu am') && (n.includes('bung') || n.includes('gan') || n.includes('tiet nieu'))) {
    if (level === 0) return {
      ketQua: '- Gan: KT 122 mm (< 140 mm), bờ đều, nhu mô đồng nhất, không khối khu trú.\n- Túi mật - đường mật: Thành mỏng 2 mm (< 3 mm), OMC 4 mm (< 6 mm), không sỏi.\n- Tụy: KT bình thường (đầu 22 mm < 30 mm), nhu mô đều, ống tụy không giãn.\n- Lách: KT 95 mm (< 120 mm), nhu mô đồng nhất.\n- Thận - hệ tiết niệu: Thận P 104 mm, Thận T 106 mm (90-120 mm), không sỏi, không ứ nước.\n- Ổ bụng: Không thấy dịch tự do ổ bụng.',
      ketLuan: 'Hiện tại chưa phát hiện bất thường trên siêu âm ổ bụng tổng quát.',
    };
    if (level === 1) return {
      ketQua: '- Gan: KT 148 mm, nhu mô tăng âm nhẹ lan tỏa (gan nhiễm mỡ độ I).\n- Túi mật - đường mật: Thành mỏng, dịch mật trong, không sỏi.\n- Thận - hệ tiết niệu: Thận P có nốt tăng âm nhỏ Ø 4 mm, chưa gây giãn đài bể thận.\n- Tụy, lách, ổ bụng: Chưa ghi nhận bất thường.',
      ketLuan: 'Gan nhiễm mỡ độ I; sỏi nhỏ thận phải Ø 4 mm chưa ứ nước — đề nghị theo dõi định kỳ.',
    };
    return {
      ketQua: '- Gan: KT 168 mm, nhu mô thô, có khối giảm âm khu trú Ø 32 mm.\n- Túi mật - đường mật: Thành dày 6 mm, sỏi kẹt cổ túi mật Ø 14 mm, giãn OMC 9 mm.\n- Ổ bụng: Có dịch tự do ổ bụng lượng vừa-nhiều (> 30 mm).',
      ketLuan: 'Bất thường nặng trên siêu âm ổ bụng — đề nghị bác sĩ chỉ định đánh giá & xử trí khẩn.',
    };
  }
  if (n.includes('x-quang') || n.includes('x quang')) {
    if (level === 0) return {
      ketQua: '- Nhu mô phổi: Hai trường phổi sáng đều, không thấy đám mờ hay nốt khu trú.\n- Màng phổi: Góc sườn hoành hai bên nhọn, không tràn dịch/tràn khí.\n- Tim - trung thất: Chỉ số tim/ngực 0.46 (< 0.50), trung thất cân đối.\n- Xương và mô mềm: Khung xương lồng ngực nguyên vẹn.',
      ketLuan: 'Hiện tại chưa phát hiện bất thường trên phim X-quang ngực thẳng.',
    };
    if (level === 1) return {
      ketQua: '- Nhu mô phổi: Tăng đậm vân phế quản hai bên rốn phổi và đáy phổi.\n- Màng phổi: Góc sườn hoành hai bên sáng, không tràn dịch.\n- Tim - trung thất: Bóng tim không to.',
      ketLuan: 'Tăng đậm vân phế quản hai bên (theo dõi viêm phế quản nhẹ) — đối chiếu lâm sàng.',
    };
    return {
      ketQua: '- Nhu mô phổi: Hình ảnh đám mờ đông đặc thùy dưới phổi.\n- Màng phổi: Mờ góc sườn hoành, nghi tràn dịch màng phổi lượng vừa.\n- Tim - trung thất: Chỉ số tim/ngực 0.58.',
      ketLuan: 'Đám mờ đông đặc phổi kèm tràn dịch màng phổi — đề nghị bác sĩ chỉ định xử trí khẩn.',
    };
  }
  if (n.includes('dien tim') || n.includes('ecg')) {
    if (level === 0) return {
      ketQua: '- Tần số tim: 74 lần/phút (60-100).\n- Nhịp: Nhịp xoang đều.\n- Trục QRS: +45° (-30° đến +90°).\n- Khoảng PR: 156 ms (120-200 ms); QRS: 86 ms (< 120 ms); QTc: 412 ms.\n- Đoạn ST - sóng T: Đẳng điện, không biến đổi bệnh lý.',
      ketLuan: 'Điện tâm đồ trong giới hạn bình thường.',
    };
    if (level === 1) return {
      ketQua: '- Tần số tim: 104 lần/phút (nhịp xoang nhanh nhẹ).\n- Đoạn ST - sóng T: Biến đổi nhẹ sóng T không đặc hiệu.',
      ketLuan: 'Nhịp xoang nhanh nhẹ — đề nghị theo dõi và đối chiếu lâm sàng.',
    };
    return {
      ketQua: '- Tần số tim: 132 lần/phút; rối loạn nhịp.\n- Đoạn ST: ST chênh lên > 2 mm chuyển đạo trước tim.',
      ketLuan: 'Bất thường nặng trên điện tâm đồ — cần báo ngay bác sĩ lâm sàng.',
    };
  }
  if (level === 0) return {
    ketQua: `Khảo sát ${serviceName || 'CĐHA'}: Hình ảnh các cấu trúc rõ nét, chưa ghi nhận tổn thương khu trú hay bất thường đáng kể.`,
    ketLuan: 'Hiện tại chưa phát hiện bất thường trên khảo sát.',
  };
  if (level === 1) return {
    ketQua: `Khảo sát ${serviceName || 'CĐHA'}: Ghi nhận biến đổi / tổn thương mức độ nhẹ tại vùng khảo sát.`,
    ketLuan: 'Bất thường mức độ nhẹ — đề nghị theo dõi và đối chiếu lâm sàng.',
  };
  return {
    ketQua: `Khảo sát ${serviceName || 'CĐHA'}: Ghi nhận tổn thương bất thường rõ mức độ nặng tại vùng khảo sát.`,
    ketLuan: 'Bất thường mức độ nặng — đề nghị bác sĩ chỉ định đánh giá & xử trí khẩn.',
  };
}

export const ImagingScreen: React.FC<{ session: HisSession }> = ({ session }) => {
  const [status, setStatus] = useState('ALL');
  const [kw, setKw] = useState('');
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState(50);
  const [total, setTotal] = useState(0);
  const [items, setItems] = useState<ImagingRow[]>([]);
  const [selected, setSelected] = useState<ImagingRow | null>(null);
  const [ketQua, setKetQua] = useState('');
  const [ketLuan, setKetLuan] = useState('');
  const [images, setImages] = useState<string[]>([]);
  const [zoomUrl, setZoomUrl] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState<{ type: 'ok' | 'err'; text: string } | null>(null);
  const [showPrint, setShowPrint] = useState(false);
  const [aiHealth, setAiHealth] = useState<AiHealth | null>(null);
  const [aiLoading, setAiLoading] = useState(false);
  const [aiResult, setAiResult] = useState<AiAnalysisResult | null>(null);
  const [aiLayer, setAiLayer] = useState<'composite' | 'seg' | 'det' | 'raw'>('composite');
  const fileInputRef = useRef<HTMLInputElement>(null);

  const selectionId = useRef<number | null>(null);
  const listRequest = useRef(0);
  const analysis = useRef<AbortController | null>(null);
  const resetAnalysis = () => {
    analysis.current?.abort();
    analysis.current = null;
    setAiResult(null);
    setAiLoading(false);
    setZoomUrl(null);
  };
  useEffect(() => () => { analysis.current?.abort(); }, []);

  const pickRow = (o: ImagingRow) => {
    selectionId.current = o.id;
    setSelected(o);
    setKetQua(o.ketQua || '');
    setKetLuan(o.ketLuan || '');
    setImages(o.imageUrls || []);
    resetAnalysis();
    setNotice(null);
  };

  const checkAiHealth = useCallback(async () => {
    try {
      const h = await apiRequest<AiHealth>('/api/his/paraclinical/imaging/ai/health');
      setAiHealth(h);
    } catch {
      setAiHealth({ online: false, unetModelLoaded: false, yoloModelLoaded: false });
    }
  }, []);

  useEffect(() => { checkAiHealth(); }, [checkAiHealth]);

  const runAiAnalysis = async (imageUrl?: string) => {
    if (!selected || images.length === 0) {
      setNotice({ type: 'err', text: 'Vui lòng tải ít nhất 1 ảnh X-quang ngực trước khi phân tích AI.' });
      return;
    }
    const targetUrl = imageUrl || images.find((u) => !isAiImage(u));
    if (!targetUrl) {
      setNotice({ type: 'err', text: 'Phiếu chỉ còn ảnh AI. Vui lòng tải phim gốc trước khi phân tích.' });
      return;
    }
    const filename = targetUrl.split('/').pop()?.split('?')[0] || '';
    resetAnalysis();
    const request = new AbortController();
    analysis.current = request;
    setAiLoading(true);
    setNotice(null);
    try {
      const res = await apiRequest<AiAnalysisResult>(
        `/api/his/paraclinical/imaging/${selected.id}/ai-analyze`,
        { method: 'POST', body: JSON.stringify({ filename }), signal: request.signal }
      );
      if (request.signal.aborted || selectionId.current !== selected.id) return;
      setAiResult(res);
      setAiLayer('composite');
      setNotice({ type: 'ok', text: `Đã phân tích AI X-quang (${res.latency?.total_ms ?? '—'} ms). Vui lòng đối chiếu phim gốc trước khi kết luận.` });
    } catch (err) {
      if (request.signal.aborted) return;
      setNotice({ type: 'err', text: (err as Error).message });
    } finally {
      if (analysis.current === request) {
        analysis.current = null;
        setAiLoading(false);
      }
    }
  };

  const applyAiDraft = async () => {
    if (!aiResult || !selected) return;
    const orderId = selected.id;
    const hadAiText = ketQua.includes(AI_MARK);
    if (aiResult.draftKetQua && !hadAiText) {
      setKetQua(ketQua.trim() ? `${ketQua.trim()}\n\n${aiResult.draftKetQua}` : aiResult.draftKetQua);
    }
    if (aiResult.draftKetLuan && !ketLuan.trim()) setKetLuan(aiResult.draftKetLuan);
    const textNote = hadAiText
      ? 'Mô tả đã có gợi ý AI từ trước nên được giữ nguyên, hãy tự cập nhật nếu lần phân tích này khác.'
      : 'Đã chèn gợi ý AI vào nháp. Bác sĩ cần rà soát trước khi trả kết quả.';
    setBusy(true);
    try {
      const res = await apiRequest<{ ok: boolean; imageUrls: string[] }>(
        `/api/his/paraclinical/imaging/${orderId}/ai-attach`,
        { method: 'POST', body: JSON.stringify({ examId: aiResult.examId }) }
      );
      setItems((prev) => prev.map((x) => (x.id === orderId ? { ...x, imageUrls: res.imageUrls } : x)));
      if (selectionId.current !== orderId) return;
      setImages(res.imageUrls);
      setNotice({ type: 'ok', text: `${textNote} Ảnh AI đã được đính kèm.` });
    } catch (err) {
      if (selectionId.current === orderId) {
        setNotice({ type: 'err', text: `${textNote} Chưa đính kèm được ảnh AI: ${(err as Error).message}` });
      }
    } finally {
      setBusy(false);
    }
  };

  const imagesLocked = CLOSED_STATUS.has(selected?.trangThai || '');
  const isXrayOrder = selected ? (normVi(selected.tenDichVu).includes('x-quang') || normVi(selected.tenDichVu).includes('x quang') || normVi(selected.tenDichVu).includes('cxr')) : false;
  const activeAiImageUrl = aiResult?.artifacts
    ? (aiLayer === 'composite' ? aiResult.artifacts.compositeUrl
      : aiLayer === 'seg' ? aiResult.artifacts.segUrl
      : aiLayer === 'det' ? aiResult.artifacts.detUrl
      : aiResult.artifacts.rawUrl)
    : '';

  const [overlay, setOverlay] = useState<{ path: string; url: string } | null>(null);
  const overlayUrl = overlay?.path === activeAiImageUrl ? overlay?.url : undefined;
  useEffect(() => {
    if (!activeAiImageUrl?.startsWith('/api/his/paraclinical/imaging/ai/artifacts/')) return;
    const controller = new AbortController();
    let objectUrl: string | undefined;
    const loadImage = async () => {
      const token = getStoredToken();
      if (!token) throw new Error('Vui lòng đăng nhập lại để xem ảnh AI.');
      const response = await fetch(activeAiImageUrl, {
        headers: { Authorization: `Bearer ${token}` },
        signal: controller.signal,
      });
      if (!response.ok) throw new Error(`Không tải được ảnh AI (HTTP ${response.status}).`);
      const blob = await response.blob();
      if (controller.signal.aborted) return;
      objectUrl = URL.createObjectURL(blob);
      setOverlay({ path: activeAiImageUrl, url: objectUrl });
    };
    setOverlay(null);
    loadImage().catch((error: Error) => {
      if (!controller.signal.aborted) setNotice({ type: 'err', text: error.message });
    });
    return () => {
      controller.abort();
      if (objectUrl) URL.revokeObjectURL(objectUrl);
    };
  }, [activeAiImageUrl]);

  const load = useCallback(async () => {
    const requestId = ++listRequest.current;
    const q = new URLSearchParams({ status, keyword: kw, page: String(page), pageSize: String(pageSize) });
    const res = await apiRequest<{ items: ImagingRow[]; total: number }>(`/api/his/paraclinical/imaging?${q.toString()}`);
    if (requestId !== listRequest.current) return;
    const list = res.items || [];
    setItems(list);
    setTotal(res.total || 0);
    if (selectionId.current !== null) {
      const hit = list.find((x) => x.id === selectionId.current);
      if (hit) {
        resetAnalysis();
        setSelected(hit);
        setImages(hit.imageUrls || []);
      }
    } else if (list[0]) {
      pickRow(list[0]);
    }
  }, [status, kw, page, pageSize]);

  useEffect(() => { load().catch(() => {}); }, [load]);

  const save = async (complete: boolean) => {
    if (!selected) return;
    if (complete && AI_CONCLUSION.test(ketLuan)
      && !window.confirm('Kết luận vẫn là câu gợi ý của AI. Bác sĩ đã đối chiếu phim gốc và đồng ý trả kết quả này?')) {
      return;
    }
    setBusy(true);
    try {
      await apiRequest(`/api/his/paraclinical/imaging/${selected.id}/result`, {
        method: 'PUT',
        body: JSON.stringify({ ketQua, ketLuan, complete }),
      });
      setNotice({ type: 'ok', text: complete ? 'Đã trả kết quả CĐHA.' : 'Đã lưu nháp CĐHA.' });
      load();
    } catch (e) { setNotice({ type: 'err', text: (e as Error).message }); } finally { setBusy(false); }
  };

  const handleUploadImages = async (e: React.ChangeEvent<HTMLInputElement>) => {
    if (!selected || !e.target.files || e.target.files.length === 0) return;
    const fd = new FormData();
    Array.from(e.target.files).forEach((f) => fd.append('files', f));
    e.target.value = '';
    setBusy(true);
    setNotice(null);
    try {
      const res = await apiRequest<{ ok: boolean; imageUrls: string[] }>(
        `/api/his/paraclinical/imaging/${selected.id}/images`,
        { method: 'POST', body: fd }
      );
      if (selectionId.current !== selected.id) return;
      resetAnalysis();
      setImages(res.imageUrls || []);
      setNotice({ type: 'ok', text: `Đã tải lên ảnh kết quả thành công (${(res.imageUrls || []).length} ảnh).` });
      load();
    } catch (err) {
      setNotice({ type: 'err', text: (err as Error).message });
    } finally {
      setBusy(false);
    }
  };

  const handleDeleteImage = async (url: string) => {
    if (!selected) return;
    const filename = url.split('/').pop()?.split('?')[0] || '';
    if (!filename) return;
    setBusy(true);
    try {
      const res = await apiRequest<{ ok: boolean; imageUrls: string[] }>(
        `/api/his/paraclinical/imaging/${selected.id}/images?filename=${encodeURIComponent(filename)}`,
        { method: 'DELETE' }
      );
      if (selectionId.current !== selected.id) return;
      resetAnalysis();
      setImages(res.imageUrls || []);
      load();
    } catch (err) {
      setNotice({ type: 'err', text: (err as Error).message });
    } finally {
      setBusy(false);
    }
  };

  const applyPreset = (level: 0 | 1 | 2) => {
    if (!selected) return;
    const p = getPreset(selected.tenDichVu, level);
    setKetQua(p.ketQua);
    setKetLuan(p.ketLuan);
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', flex: 1, minHeight: 0, overflow: 'hidden' }}>
      <div className="sw-ribbon">
        <button type="button" className="sw-ribbon-btn" onClick={load}><RefreshCw size={20} color="#0284c7" /><span>Làm Mới</span></button>
        <div className="sw-ribbon-sep" />
        <button type="button" className="sw-ribbon-btn" disabled={!selected || busy || imagesLocked} title={imagesLocked ? LOCKED_HINT : undefined} onClick={() => fileInputRef.current?.click()}>
          <ImagePlus size={20} color="#0f172a" /><span>Tải Ảnh CĐHA</span>
        </button>
        <button
          type="button"
          className="sw-ribbon-btn"
          disabled={!selected || images.length === 0 || aiLoading}
          onClick={() => runAiAnalysis()}
          title={isXrayOrder ? 'Chạy AI phân tích phim X-quang ngực (U-Net++ & YOLOv11m)' : 'Chỉ nên dùng cho phim X-quang ngực (CXR)'}
        >
          <Sparkles size={20} color={aiLoading ? '#64748b' : '#7c3aed'} />
          <span>{aiLoading ? 'Đang chạy AI...' : 'Phân Tích AI'}</span>
        </button>
        <button type="button" className="sw-ribbon-btn" disabled={!selected || busy} onClick={() => save(false)}><Save size={20} color="#1d4ed8" /><span>Lưu Nháp</span></button>
        <button type="button" className="sw-ribbon-btn" disabled={!selected || busy} onClick={() => save(true)}><CheckCircle2 size={20} color="#15803d" /><span>Trả Kết Quả</span></button>
        <button type="button" className="sw-ribbon-btn" disabled={!selected} onClick={() => setShowPrint(true)}><Printer size={20} color="#000000" /><span>In Phiếu</span></button>
        <input ref={fileInputRef} type="file" accept="image/*" multiple style={{ display: 'none' }} onChange={handleUploadImages} />
        {selected && (
          <div className="sw-ribbon-patient">
            <div className="name">{selected.tenBenhNhan} | {selected.maBenhNhan} | {selected.tenDichVu}</div>
            <div className="sub">Phiếu: {selected.maPhieu} | BS chỉ định: {selected.bacSiChiDinh}</div>
          </div>
        )}
      </div>

      {notice && <div className={`sw-notice ${notice.type}`}>{notice.text}</div>}

      <div className="sw-split">
        <div className="sw-left-pane" style={{ width: 380 }}>
          <div className="sw-search-bar"><input placeholder="Tìm tên BN, mã BN, dịch vụ..." value={kw} onChange={(e) => { setKw(e.target.value); setPage(1); }} /><Search size={14} color="#2563eb" /></div>
          <div className="sw-left-header-bar">
            <span>Danh sách CĐHA ({total})</span>
            <select className="sw-select" style={{ height: 22 }} value={status} onChange={(e) => { setStatus(e.target.value); setPage(1); }}>
              <option value="ALL">Tất cả</option><option value="CHO_THUC_HIEN">Chờ thực hiện</option><option value="DANG_THUC_HIEN">Đang thực hiện</option><option value="DA_CO_KET_QUA">Đã trả KQ</option>
            </select>
          </div>
          <QueueStatusLegend codes={['CHO_THUC_HIEN', 'DANG_THUC_HIEN', 'DA_CO_KET_QUA']} />
          <div className="sw-table-wrap">
            <table className="sw-table">
              <thead><tr><th style={{ width: 42, textAlign: 'center' }}>STT</th><th>Bệnh nhân / Dịch vụ</th><th style={{ width: 96 }}>Trạng thái</th></tr></thead>
              <tbody>
                {items.map((o, idx) => (
                  <tr key={o.id} className={selected?.id === o.id ? 'selected' : ''} style={{ cursor: 'pointer' }} onClick={() => pickRow(o)}>
                    <QueueSttCell stt={(page - 1) * pageSize + idx + 1} status={o.trangThai} />
                    <td>
                      <div style={{ fontWeight: 700 }}>{o.tenBenhNhan}</div>
                      <div style={{ fontSize: 11 }}>{o.tenDichVu} {(o.imageUrls?.length || 0) > 0 ? `(${o.imageUrls!.length} ảnh)` : ''}</div>
                    </td>
                    <td><QueueStatusBadge status={o.trangThai} /></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <SwingPager page={page} pageSize={pageSize} total={total} onChange={(p, sz) => { setPage(p); setPageSize(sz); }} />
        </div>

        <div className="sw-right-pane" style={{ padding: 10, background: '#f5f7fa', gap: 10, overflow: 'auto' }}>
          <div style={{ background: '#fff', border: '1px solid #000', padding: 10, display: 'flex', flexDirection: 'column', gap: 8, flex: 1, minHeight: 0 }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
              <strong>Mô tả kết quả hình ảnh / thăm dò chức năng</strong>
              <div style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                <span style={{ fontSize: 11.5, fontWeight: 600 }}>Mẫu nhanh:</span>
                <button type="button" className="sw-btn" disabled={!selected} onClick={() => applyPreset(0)}>Mức bình thường</button>
                <button type="button" className="sw-btn" disabled={!selected} onClick={() => applyPreset(1)}>Bất thường nhẹ</button>
                <button type="button" className="sw-btn" disabled={!selected} onClick={() => applyPreset(2)}>Bất thường nặng</button>
              </div>
            </div>
            <textarea className="sw-textarea" style={{ flex: 1, minHeight: 155 }} value={ketQua} onChange={(e) => setKetQua(e.target.value)} placeholder="Nhập mô tả hình ảnh hoặc chọn mẫu nhanh ở trên..." />
            <div>
              <div className="sw-form-label">Kết luận CĐHA</div>
              <input className="sw-input" style={{ width: '100%', fontWeight: 700 }} value={ketLuan} onChange={(e) => setKetLuan(e.target.value)} placeholder="Nhập kết luận chuyên khoa CĐHA..." />
            </div>

            {/* Hình ảnh kết quả CĐHA */}
            <div style={{ borderTop: '1px solid #000', paddingTop: 8 }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 6 }}>
                <strong>Hình ảnh kết quả ({images.length})</strong>
                <button type="button" className="sw-btn sw-btn-blue" disabled={!selected || busy || imagesLocked} title={imagesLocked ? LOCKED_HINT : undefined} onClick={() => fileInputRef.current?.click()}>
                  <ImagePlus size={12} /> + Tải ảnh từ máy
                </button>
              </div>
              {images.length === 0 ? (
                <div style={{ padding: 12, border: '1px dashed #000', textAlign: 'center', fontSize: 12 }}>
                  Chưa có ảnh kết quả đính kèm. Bấm "+ Tải ảnh từ máy" để thêm ảnh siêu âm, X-quang, nội soi...
                </div>
              ) : (
                <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
                  {images.map((url, i) => {
                    const src = withAuthToken(url);
                    const isAi = isAiImage(url);
                    return (
                      <div key={url + i} style={{ width: 148, border: isAi ? '1.5px solid #7c3aed' : '1px solid #000', background: isAi ? '#faf5ff' : '#fff', padding: 4, display: 'flex', flexDirection: 'column', gap: 4 }}>
                        <div
                          style={{ height: 100, display: 'flex', alignItems: 'center', justifyContent: 'center', overflow: 'hidden', cursor: 'pointer', background: '#f8fafc' }}
                          title="Bấm để phóng to"
                          onClick={() => setZoomUrl(src)}
                        >
                          <img src={src} alt={`Ảnh ${i + 1}`} style={{ maxWidth: '100%', maxHeight: '100%', objectFit: 'contain' }} />
                        </div>
                        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                          <span style={{ fontSize: 11, fontWeight: 600, color: isAi ? '#6d28d9' : undefined }}>{isAi ? 'Ảnh AI' : `Ảnh ${i + 1}`}</span>
                          <div style={{ display: 'flex', gap: 3 }}>
                            {!isAi && <button type="button" className="sw-btn" style={{ height: 22, padding: '0 4px' }} title="Phân tích AI ảnh này (CXR)" disabled={aiLoading} onClick={() => runAiAnalysis(url)}><Sparkles size={11} color="#7c3aed" /></button>}
                            <button type="button" className="sw-btn" style={{ height: 22, padding: '0 4px' }} title="Phóng to" onClick={() => setZoomUrl(src)}><ZoomIn size={11} /></button>
                            <button type="button" className="sw-btn" style={{ height: 22, padding: '0 4px' }} disabled={busy || imagesLocked} title={imagesLocked ? LOCKED_HINT : 'Xóa ảnh'} onClick={() => handleDeleteImage(url)}><Trash2 size={11} color="#b91c1c" /></button>
                          </div>
                        </div>
                      </div>
                    );
                  })}
                </div>
              )}
            </div>

            {/* Panel Hỗ trợ AI X-quang ngực (PneumoAI) */}
            <div style={{ borderTop: '1px solid #000', paddingTop: 8 }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8, flexWrap: 'wrap', marginBottom: 6 }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                  <strong>Hỗ trợ AI X-quang ngực (U-Net++ &amp; YOLOv11m)</strong>
                  <span
                    style={{
                      fontSize: 11,
                      fontWeight: 700,
                      padding: '1px 6px',
                      border: '1px solid #000',
                      background: aiHealth?.online ? '#dcfce7' : '#fee2e2',
                      color: aiHealth?.online ? '#166534' : '#991b1b',
                    }}
                  >
                    {aiHealth?.online ? `Sẵn sàng (${aiHealth.device || 'CPU'})` : 'Dịch vụ AI chưa bật'}
                  </span>
                </div>
                <div style={{ display: 'flex', gap: 6 }}>
                  <button type="button" className="sw-btn" onClick={checkAiHealth}>Kiểm tra AI</button>
                  <button type="button" className="sw-btn" disabled={!selected || images.length === 0 || aiLoading} onClick={() => runAiAnalysis()}>
                    <Sparkles size={12} color="#7c3aed" /> {aiLoading ? 'Đang phân tích...' : 'Phân tích AI'}
                  </button>
                  {aiResult && (
                    <button type="button" className="sw-btn sw-btn-blue" disabled={busy || imagesLocked} title="Chèn gợi ý vào nháp và đính kèm ảnh khoanh vùng" onClick={applyAiDraft}>
                      Áp dụng gợi ý &amp; ảnh AI
                    </button>
                  )}
                </div>
              </div>

              {aiResult && (
                <div style={{ border: '1px solid #000', background: '#f8fafc', padding: 8, display: 'grid', gridTemplateColumns: 'minmax(240px, 320px) 1fr', gap: 10 }}>
                  <div style={{ display: 'flex', flexDirection: 'column', gap: 6 }}>
                    <div style={{ display: 'flex', gap: 4, flexWrap: 'wrap' }}>
                      {([
                        ['composite', 'Tổng hợp'],
                        ['seg', 'U-Net++'],
                        ['det', 'YOLO11'],
                        ['raw', 'Ảnh gốc'],
                      ] as const).map(([key, label]) => (
                        <button
                          key={key}
                          type="button"
                          className="sw-btn"
                          style={{
                            height: 22,
                            fontSize: 11,
                            fontWeight: aiLayer === key ? 700 : 400,
                            background: aiLayer === key ? '#dbeafe' : undefined,
                          }}
                          onClick={() => setAiLayer(key)}
                        >
                          {label}
                        </button>
                      ))}
                    </div>
                    <div
                      style={{ height: 220, background: '#0f172a', border: '1px solid #000', display: 'flex', alignItems: 'center', justifyContent: 'center', overflow: 'hidden', cursor: overlayUrl ? 'pointer' : 'default' }}
                      onClick={() => overlayUrl && setZoomUrl(overlayUrl)}
                      title="Bấm để phóng to ảnh phân tích AI"
                    >
                      {overlayUrl ? (
                        <img src={overlayUrl} alt="AI Overlay" style={{ maxWidth: '100%', maxHeight: '100%', objectFit: 'contain' }} />
                      ) : (
                        <span style={{ color: '#e2e8f0', fontSize: 11 }}>Không có ảnh lớp này</span>
                      )}
                    </div>
                    <div style={{ fontSize: 11, color: '#334155' }}>
                      Ảnh: {aiResult.sourceFilename} · {aiResult.dimensions} · {aiResult.latency?.total_ms ?? '—'} ms
                    </div>
                  </div>

                  <div style={{ display: 'flex', flexDirection: 'column', gap: 8, fontSize: 12 }}>
                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 6 }}>
                      <div style={{ background: '#fff', border: '1px solid #000', padding: 6 }}>
                        <div style={{ fontSize: 10.5, color: '#475569' }}>Chỉ số tim/ngực (CTR)</div>
                        <div style={{ fontSize: 15, fontWeight: 700 }}>
                          {aiResult.biomarkers?.cardiothoracic_ratio?.ctr_value ?? '—'}
                        </div>
                      </div>
                      <div style={{ background: '#fff', border: '1px solid #000', padding: 6 }}>
                        <div style={{ fontSize: 10.5, color: '#475569' }}>Tràn khí / Xẹp phổi</div>
                        <div style={{ fontSize: 15, fontWeight: 700 }}>
                          {aiResult.findings?.pneumothorax_segmentation?.detected
                            ? `${aiResult.findings.pneumothorax_segmentation.collapse_percentage ?? 0}%`
                            : 'Không ghi nhận'}
                        </div>
                      </div>
                      <div style={{ background: '#fff', border: '1px solid #000', padding: 6 }}>
                        <div style={{ fontSize: 10.5, color: '#475569' }}>Số phát hiện</div>
                        <div style={{ fontSize: 15, fontWeight: 700 }}>
                          {aiResult.findings?.total_lesions_count ?? 0}
                        </div>
                      </div>
                    </div>

                    <div style={{ background: '#fff', border: '1px solid #000', padding: 6 }}>
                      <div style={{ fontWeight: 700, marginBottom: 4 }}>Vùng tổn thương định vị (YOLOv11m)</div>
                      {(aiResult.findings?.localized_lesions?.length || 0) === 0 ? (
                        <div style={{ color: '#475569' }}>Không phát hiện vùng bất thường vượt ngưỡng 25%.</div>
                      ) : (
                        <ul style={{ margin: 0, paddingLeft: 18 }}>
                          {aiResult.findings!.localized_lesions!.map((d, idx) => (
                            <li key={idx}>
                              <strong>{translateAiClass(d.class_name)}</strong> — {translateAiZone(d.lung_zone)} ({(d.confidence * 100).toFixed(1)}%)
                            </li>
                          ))}
                        </ul>
                      )}
                    </div>

                    <div style={{ fontSize: 11, color: '#92400e', background: '#fef3c7', border: '1px solid #d97706', padding: '5px 8px' }}>
                      {aiResult.disclaimer || 'Kết quả AI chỉ mang tính hỗ trợ tham khảo, không thay thế chẩn đoán của bác sĩ.'}
                    </div>
                  </div>
                </div>
              )}
            </div>
          </div>
        </div>
      </div>

      {/* Lightbox Zoom Image */}
      {zoomUrl && (
        <div className="sw-print-backdrop" onClick={() => setZoomUrl(null)}>
          <div style={{ background: '#fff', border: '1px solid #000', maxWidth: '90vw', maxHeight: '90vh', display: 'flex', flexDirection: 'column' }} onClick={(e) => e.stopPropagation()}>
            <div className="sw-print-titlebar">
              <span>Xem Ảnh Kết Quả CĐHA</span>
              <button type="button" className="sw-btn" style={{ height: 22 }} onClick={() => setZoomUrl(null)}><X size={12} /></button>
            </div>
            <div style={{ padding: 10, overflow: 'auto', textAlign: 'center' }}>
              <img src={zoomUrl} alt="Phóng to" style={{ maxWidth: '85vw', maxHeight: '80vh', objectFit: 'contain' }} />
            </div>
          </div>
        </div>
      )}

      {showPrint && selected && (
        <SwingPrintDialog title={`Phiếu Kết Quả CĐHA — ${selected.tenBenhNhan}`} onClose={() => setShowPrint(false)}>
          <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 8 }}>
            <div><strong>{session.facilityName}</strong><div>Khoa CĐHA &amp; Thăm Dò Chức Năng</div></div>
            <div style={{ textAlign: 'right' }}>PID: <strong>{selected.maBenhNhan}</strong><div>Mã phiếu: <strong>{selected.maPhieu}</strong></div></div>
          </div>
          <h2 style={{ textAlign: 'center', fontSize: 17 }}>PHIẾU KẾT QUẢ CHẨN ĐOÁN HÌNH ẢNH</h2>
          <div style={{ marginBottom: 10 }}>
            <div>Họ tên: <strong>{selected.tenBenhNhan}</strong> · NS: {selected.ngaySinh} · GT: {selected.gioiTinh}</div>
            <div>Kỹ thuật: <strong>{selected.tenDichVu}</strong> · BS chỉ định: {selected.bacSiChiDinh}</div>
          </div>
          {images.length > 0 && (
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(2, 1fr)', gap: 8, marginBottom: 10 }}>
              {images.slice(0, 4).map((url, idx) => (
                <div key={url + idx} style={{ border: '1px solid #000', padding: 4, textAlign: 'center' }}>
                  <img src={withAuthToken(url)} alt={`Ảnh ${idx + 1}`} style={{ maxWidth: '100%', maxHeight: 170, objectFit: 'contain' }} />
                </div>
              ))}
            </div>
          )}
          <div style={{ border: '1px solid #000', padding: 10, minHeight: 120, marginBottom: 10, whiteSpace: 'pre-wrap' }}>
            <strong>I. MÔ TẢ:</strong><br />{ketQua || '—'}
          </div>
          <div style={{ border: '1px solid #000', padding: 10, marginBottom: 18 }}>
            <strong>II. KẾT LUẬN:</strong> {ketLuan || '—'}
          </div>
          <div style={{ textAlign: 'right' }}><strong>BÁC SĨ THỰC HIỆN</strong><div style={{ marginTop: 42 }}>{selected.bacSiThucHien || session.fullName}</div></div>
        </SwingPrintDialog>
      )}
    </div>
  );
};
