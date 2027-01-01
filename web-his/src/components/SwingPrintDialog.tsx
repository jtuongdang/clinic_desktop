import React, { useEffect, useMemo, useRef, useState } from 'react';
import { createPortal } from 'react-dom';
import {
  ChevronLeft,
  ChevronRight,
  ChevronsLeft,
  ChevronsRight,
  FileSpreadsheet,
  FileText,
  FileType2,
  Printer,
  X,
} from 'lucide-react';
import {
  exportPrintToExcel,
  exportPrintToWord,
  hasTabularDataInSheets,
  type ExplicitExcelTable,
} from '../lib/printExport';

export type PrintOrientation = 'portrait' | 'landscape';
export type PrintPaper = 'A4' | 'A5';

export interface PrintLayout {
  orientation: PrintOrientation;
  paper: PrintPaper;
}

interface Props {
  title: string;
  onClose: () => void;
  /** Nội dung 1 khối (tự ngắt trang khi in). */
  children?: React.ReactNode;
  /** Nội dung đã chia sẵn thành nhiều trang theo khổ giấy / chiều giấy đang chọn. */
  renderPages?: (layout: PrintLayout) => React.ReactNode[];
  defaultOrientation?: PrintOrientation;
  /** Dữ liệu bảng tường minh để xuất Excel chuẩn số học (nếu không truyền sẽ tự trích từ bảng trên phiếu). */
  excelTable?: ExplicitExcelTable;
}

const PAPER_MM: Record<PrintPaper, { w: number; h: number }> = {
  A4: { w: 210, h: 297 },
  A5: { w: 148, h: 210 },
};

/** 1:1 Replica of Desktop KhungXemTruocInChuan — hỗ trợ xem trước, in nhiều trang, xuất PDF / Word / Excel. */
export const SwingPrintDialog: React.FC<Props> = ({
  title,
  onClose,
  children,
  renderPages,
  defaultOrientation = 'portrait',
  excelTable,
}) => {
  const [copies, setCopies] = useState(1);
  const [zoom, setZoom] = useState(100);
  const [paper, setPaper] = useState<PrintPaper>('A4');
  const [orientation, setOrientation] = useState<PrintOrientation>(defaultOrientation);
  const [scope, setScope] = useState<'ALL' | 'CURRENT'>('ALL');
  const [current, setCurrent] = useState(0);
  const [hasDomTable, setHasDomTable] = useState(false);
  const printRootRef = useRef<HTMLDivElement | null>(null);

  const pages = useMemo<React.ReactNode[]>(() => {
    if (renderPages) {
      const list = renderPages({ orientation, paper });
      return list.length > 0 ? list : [children ?? null];
    }
    return [children ?? null];
  }, [renderPages, orientation, paper, children]);

  const totalPages = pages.length;
  useEffect(() => {
    if (current > totalPages - 1) setCurrent(Math.max(0, totalPages - 1));
  }, [current, totalPages]);

  const size = PAPER_MM[paper];
  const pageW = orientation === 'portrait' ? size.w : size.h;
  const pageH = orientation === 'portrait' ? size.h : size.w;

  const printablePages = scope === 'CURRENT' ? [pages[current]] : pages;
  const printSheets: React.ReactNode[] = [];
  for (let c = 0; c < copies; c += 1) {
    printablePages.forEach((pg, i) => {
      printSheets.push(
        <div key={`${c}-${i}`} className="sw-print-sheet" data-copy={c}>
          {pg}
        </div>,
      );
    });
  }

  const getPrimarySheets = (): HTMLElement[] => {
    if (!printRootRef.current) return [];
    return Array.from(printRootRef.current.querySelectorAll<HTMLElement>('.sw-print-sheet[data-copy="0"]'));
  };

  useEffect(() => {
    // Kiểm tra sau mỗi lần render trang xem phiếu có chứa bảng dữ liệu (.sw-slip-table) không
    const id = requestAnimationFrame(() => {
      setHasDomTable(hasTabularDataInSheets(getPrimarySheets()));
    });
    return () => cancelAnimationFrame(id);
  }, [pages, scope, current]);

  const canExportExcel = Boolean(excelTable) || hasDomTable;

  const doPrint = () => {
    document.body.classList.add('sw-printing');
    const cleanup = () => {
      document.body.classList.remove('sw-printing');
      window.removeEventListener('afterprint', cleanup);
    };
    window.addEventListener('afterprint', cleanup);
    setTimeout(() => window.print(), 60);
  };

  const doExportWord = () => {
    exportPrintToWord({
      sheets: getPrimarySheets(),
      title,
      paper,
      orientation,
    });
  };

  const doExportExcel = () => {
    exportPrintToExcel({
      sheets: getPrimarySheets(),
      title,
      explicitTable: excelTable,
    });
  };

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose();
      if (totalPages > 1 && e.key === 'PageDown') setCurrent((p) => Math.min(totalPages - 1, p + 1));
      if (totalPages > 1 && e.key === 'PageUp') setCurrent((p) => Math.max(0, p - 1));
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [onClose, totalPages]);

  return (
    <>
      <div className="sw-print-backdrop" onClick={onClose}>
        <div className="sw-print-window" onClick={(e) => e.stopPropagation()}>
          <div className="sw-print-titlebar">
            <span>In — {title}</span>
            <button type="button" className="sw-btn" style={{ height: 22, padding: '0 6px' }} onClick={onClose}>
              <X size={13} /> Đóng
            </button>
          </div>

          <div className="sw-print-body">
            {/* Left Print Settings Sidebar matching Desktop */}
            <aside className="sw-print-sidebar">
              <div style={{ display: 'flex', gap: 10, alignItems: 'flex-start' }}>
                <button type="button" className="sw-print-bigbtn" onClick={doPrint}>
                  <Printer size={28} color="#000000" />
                  <span>In</span>
                </button>
                <div style={{ display: 'flex', flexDirection: 'column', gap: 6, flex: 1 }}>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 4 }}>
                    <span>Bản in</span>
                    <input
                      type="number"
                      min={1}
                      max={20}
                      className="sw-input"
                      style={{ width: 46 }}
                      value={copies}
                      onChange={(e) => setCopies(Math.min(20, Math.max(1, Number(e.target.value) || 1)))}
                    />
                  </div>
                  <div style={{ fontSize: 11.5 }}>
                    Tổng: <strong>{totalPages}</strong> trang
                  </div>
                </div>
              </div>

              <div style={{ borderTop: '1px solid #000', paddingTop: 8 }}>
                <div style={{ fontWeight: 700, marginBottom: 4 }}>Tùy Chọn</div>
                <select className="sw-select" style={{ width: '100%' }} value={scope} onChange={(e) => setScope(e.target.value as 'ALL' | 'CURRENT')}>
                  <option value="ALL">In tất cả các trang ({totalPages})</option>
                  <option value="CURRENT">Trang hiện tại ({current + 1})</option>
                </select>
              </div>

              <div>
                <div style={{ fontWeight: 700, marginBottom: 4 }}>Chiều giấy</div>
                <select className="sw-select" style={{ width: '100%' }} value={orientation} onChange={(e) => setOrientation(e.target.value as PrintOrientation)}>
                  <option value="portrait">Chiều dọc</option>
                  <option value="landscape">Chiều ngang</option>
                </select>
              </div>

              <div>
                <div style={{ fontWeight: 700, marginBottom: 4 }}>Khổ giấy</div>
                <select className="sw-select" style={{ width: '100%' }} value={paper} onChange={(e) => setPaper(e.target.value as PrintPaper)}>
                  <option value="A4">A4 (210mm x 297mm)</option>
                  <option value="A5">A5 (148mm x 210mm)</option>
                </select>
              </div>

              <div style={{ borderTop: '1px solid #000', paddingTop: 8 }}>
                <div style={{ fontWeight: 700, marginBottom: 6 }}>Xuất File...</div>
                <div style={{ display: 'grid', gridTemplateColumns: canExportExcel ? 'repeat(3, 1fr)' : 'repeat(2, 1fr)', gap: 6 }}>
                  <button
                    type="button"
                    className="sw-print-bigbtn"
                    style={{ width: '100%', height: 68, padding: 4 }}
                    onClick={doPrint}
                    title="Xuất PDF đúng bố cục trang đang xem"
                  >
                    <FileText size={22} color="#dc2626" />
                    <span style={{ fontSize: 12 }}>PDF</span>
                  </button>
                  <button
                    type="button"
                    className="sw-print-bigbtn"
                    style={{ width: '100%', height: 68, padding: 4 }}
                    onClick={doExportWord}
                    title="Xuất file Word (.doc) giữ nguyên bố cục bản xem"
                  >
                    <FileType2 size={22} color="#1d4ed8" />
                    <span style={{ fontSize: 12 }}>Word</span>
                  </button>
                  {canExportExcel && (
                    <button
                      type="button"
                      className="sw-print-bigbtn"
                      style={{ width: '100%', height: 68, padding: 4 }}
                      onClick={doExportExcel}
                      title="Xuất bảng dữ liệu ra file Excel (.xlsx)"
                    >
                      <FileSpreadsheet size={22} color="#15803d" />
                      <span style={{ fontSize: 12 }}>Excel</span>
                    </button>
                  )}
                </div>
              </div>
            </aside>

            {/* Gray Canvas + White Paper (trang hiện tại) */}
            <div className="sw-print-canvas">
              <div
                className="sw-print-paper"
                style={{
                  width: `${pageW}mm`,
                  minHeight: `${pageH}mm`,
                  transform: `scale(${zoom / 100})`,
                }}
              >
                {pages[current]}
              </div>
            </div>
          </div>

          {/* Bottom Page Navigation & Zoom Bar */}
          <div className="sw-print-footer">
            <div style={{ display: 'flex', alignItems: 'center', gap: 4 }}>
              <button type="button" className="sw-btn" style={{ height: 22, padding: '0 4px' }} disabled={current <= 0} onClick={() => setCurrent(0)}>
                <ChevronsLeft size={13} />
              </button>
              <button type="button" className="sw-btn" style={{ height: 22, padding: '0 4px' }} disabled={current <= 0} onClick={() => setCurrent((p) => p - 1)}>
                <ChevronLeft size={13} />
              </button>
              <span style={{ padding: '0 6px' }}>
                Trang <strong>{current + 1}</strong> / {totalPages}
              </span>
              <button type="button" className="sw-btn" style={{ height: 22, padding: '0 4px' }} disabled={current >= totalPages - 1} onClick={() => setCurrent((p) => p + 1)}>
                <ChevronRight size={13} />
              </button>
              <button type="button" className="sw-btn" style={{ height: 22, padding: '0 4px' }} disabled={current >= totalPages - 1} onClick={() => setCurrent(totalPages - 1)}>
                <ChevronsRight size={13} />
              </button>
            </div>
            <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
              <span>{zoom}%</span>
              <input type="range" min={50} max={140} value={zoom} onChange={(e) => setZoom(Number(e.target.value))} />
            </div>
          </div>
        </div>
      </div>

      {/* Vùng in thật & nguồn xuất Word/Excel 1:1 */}
      {createPortal(
        <div className="sw-print-root" ref={printRootRef}>
          <style>{`@page { size: ${paper} ${orientation}; margin: 14mm; }`}</style>
          {printSheets}
        </div>,
        document.body,
      )}
    </>
  );
};
