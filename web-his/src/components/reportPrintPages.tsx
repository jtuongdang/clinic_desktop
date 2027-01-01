import { getPrintFacility } from '../lib/printExport';
import React from 'react';
import type { PrintLayout } from './SwingPrintDialog';
import type { RevenueReportType } from './ReportPrintModal';

export type Cell = string | number;

export interface ReportTable {
  headers: string[];
  body: Cell[][];
  /** Cột tiền: căn phải + định dạng số. */
  moneyCols: number[];
  /** Cột được cộng ở dòng TỔNG CỘNG. */
  sumCols: number[];
}

export const fmtNum = (n?: number) => Math.round(Number(n) || 0).toLocaleString('vi-VN');
export const fmtMethod = (m?: string) => (m === 'CHUYEN_KHOAN' ? 'VNPay-QR' : m === 'THE' ? 'Thẻ' : 'Tiền mặt');

/** Chuyển dữ liệu API /reports/print-data thành bảng theo đúng cột mẫu in Desktop. */
export const buildReportTable = (type: RevenueReportType, rows: Record<string, any>[], withPatient: boolean): ReportTable => {
  if (type === 'PHIEU_THU') {
    return {
      headers: ['STT', 'Số phiếu thu', 'Ngày thu', 'Tên bệnh nhân', 'NS Nam', 'NS Nữ', 'Loại phiếu', 'Mã VP', 'Hình thức', 'Tiền thu', 'Hoàn trả'],
      body: rows.map((r, i) => [
        i + 1, r.soThu, r.ngayThu, r.tenBenhNhan, r.namSinhNam, r.namSinhNu, r.loaiPhieu, r.maVienPhi,
        fmtMethod(r.phuongThuc), Number(r.soTienThu || 0), Number(r.soTienHoan || 0),
      ]),
      moneyCols: [9, 10],
      sumCols: [9, 10],
    };
  }
  if (type === 'PHONG_KHAM') {
    return {
      headers: ['STT', 'Khoa', 'Phòng khám', 'Lượt khám', 'Tổng chi phí', 'BHYT chi trả', 'Miễn giảm', 'BN cần thu', 'Đã thu'],
      body: rows.map((r, i) => [
        i + 1, r.tenKhoa, r.tenPhong, Number(r.soLuotKham || 0), Number(r.tongChiPhi || 0),
        Number(r.bhytChiTra || 0), Number(r.mienGiam || 0), Number(r.bnCanThu || 0), Number(r.daThu || 0),
      ]),
      moneyCols: [3, 4, 5, 6, 7, 8],
      sumCols: [3, 4, 5, 6, 7, 8],
    };
  }
  if (type === 'LOAI_HINH_DV' || type === 'DICH_VU_019') {
    return {
      headers: ['STT', 'Loại hình / Nhóm', 'Nội dung dịch vụ', 'SL', 'Đơn giá', 'Thành tiền', 'Miễn giảm', 'Cần thu', 'Đã thu'],
      body: rows.map((r, i) => [
        i + 1, r.nhom, r.noiDung, Number(r.soLuong || 0), Number(r.donGia || 0), Number(r.thanhTien || 0),
        Number(r.mienGiam || 0), Number(r.canThu || 0), Number(r.daThu || 0),
      ]),
      moneyCols: [3, 4, 5, 6, 7, 8],
      sumCols: [3, 5, 6, 7, 8],
    };
  }
  // DICH_VU_CHI_TIET_019
  const headers = ['STT', 'Nội dung dịch vụ'];
  if (withPatient) headers.push('Bệnh nhân');
  headers.push('SL', 'Đơn giá', 'Thành tiền', 'Miễn giảm', 'BN phải trả', 'Đã thu', 'Người thực hiện');
  const off = withPatient ? 1 : 0;
  return {
    headers,
    body: rows.map((r, i) => {
      const row: Cell[] = [i + 1, r.noiDung];
      if (withPatient) row.push(`${r.tenBN || ''} (${r.maBN || ''})`);
      row.push(
        Number(r.soLuong || 0), Number(r.donGia || 0), Number(r.thanhTien || 0), Number(r.mienGiam || 0),
        Number(r.bnPhaiTra || 0), Number(r.daThu || 0), r.nguoiThucHien || r.tenPhong || '—',
      );
      return row;
    }),
    moneyCols: [2, 3, 4, 5, 6, 7].map((c) => c + off),
    sumCols: [2, 4, 5, 6, 7].map((c) => c + off),
  };
};

/** Số dòng dữ liệu tối đa trên mỗi trang theo khổ giấy & chiều giấy. */
export const rowsPerPageFor = (layout: PrintLayout) => {
  if (layout.paper === 'A5') return layout.orientation === 'portrait' ? 12 : 7;
  return layout.orientation === 'portrait' ? 20 : 13;
};

/** Chia bảng báo cáo thành nhiều trang in: mỗi trang lặp tiêu đề cột, trang cuối có TỔNG CỘNG + chữ ký. */
export const buildReportPages = (opts: {
  title: string;
  from: string;
  to: string;
  note?: string;
  table: ReportTable;
  layout: PrintLayout;
}): React.ReactNode[] => {
  const { title, from, to, note, table, layout } = opts;
  const perPage = rowsPerPageFor(layout);
  const firstPageRows = Math.max(4, perPage - 3);

  const chunks: Cell[][][] = [];
  if (table.body.length === 0) {
    chunks.push([]);
  } else {
    chunks.push(table.body.slice(0, firstPageRows));
    for (let i = firstPageRows; i < table.body.length; i += perPage) {
      chunks.push(table.body.slice(i, i + perPage));
    }
  }

  const totalPages = chunks.length;
  const today = new Date();
  const firstSum = table.sumCols.length > 0 ? Math.min(...table.sumCols) : table.headers.length;
  const totals = table.sumCols.reduce<Record<number, number>>((acc, c) => {
    acc[c] = table.body.reduce((s, r) => s + Number(r[c] || 0), 0);
    return acc;
  }, {});
  const smallFont = layout.paper === 'A5' || table.headers.length > 9 ? 11 : 12;

  return chunks.map((chunk, pi) => {
    const isFirst = pi === 0;
    const isLast = pi === totalPages - 1;
    return (
      <div key={pi} style={{ display: 'flex', flexDirection: 'column' }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 6, borderBottom: '1px solid #000', paddingBottom: 5 }}>
          <div>
            <div style={{ fontWeight: 700, textTransform: 'uppercase' }}>{getPrintFacility()}</div>
            <div>Bộ phận: Tài chính – Kế toán / Thu ngân</div>
          </div>
          <div style={{ textAlign: 'right' }}>
            <div>Ngày in: <strong>{today.toLocaleDateString('vi-VN')}</strong></div>
            <div>Trang: <strong>{pi + 1} / {totalPages}</strong></div>
          </div>
        </div>

        {isFirst ? (
          <>
            <h2 style={{ textAlign: 'center', margin: '6px 0 3px', fontSize: 17 }}>{title}</h2>
            <div style={{ textAlign: 'center', marginBottom: 8, fontSize: 12.5 }}>
              Từ ngày <strong>{from}</strong> đến ngày <strong>{to}</strong>
              {note ? ` · ${note}` : ''} · Tổng số dòng: <strong>{table.body.length}</strong>
            </div>
          </>
        ) : (
          <div style={{ fontSize: 11.5, fontStyle: 'italic', marginBottom: 4 }}>
            {title} (tiếp theo) — Từ {from} đến {to}
          </div>
        )}

        <table className="sw-slip-table" style={{ fontSize: smallFont, margin: '4px 0 10px' }}>
          <thead>
            <tr>
              {table.headers.map((h, i) => (
                <th key={i} style={{ textAlign: table.moneyCols.includes(i) ? 'right' : 'center', whiteSpace: 'nowrap' }}>{h}</th>
              ))}
            </tr>
          </thead>
          <tbody>
            {chunk.length === 0 ? (
              <tr>
                <td colSpan={table.headers.length} style={{ textAlign: 'center', padding: 14 }}>
                  Không có dữ liệu trong khoảng thời gian đã chọn.
                </td>
              </tr>
            ) : chunk.map((row, ri) => (
              <tr key={ri}>
                {row.map((cell, ci) => (
                  <td
                    key={ci}
                    style={{
                      textAlign: table.moneyCols.includes(ci) ? 'right' : ci === 0 ? 'center' : 'left',
                      fontWeight: ci === 1 ? 700 : 400,
                    }}
                  >
                    {table.moneyCols.includes(ci) ? fmtNum(Number(cell)) : String(cell ?? '')}
                  </td>
                ))}
              </tr>
            ))}
            {isLast && table.body.length > 0 && (
              <tr>
                <td colSpan={firstSum} style={{ textAlign: 'right', fontWeight: 700 }}>TỔNG CỘNG</td>
                {table.headers.slice(firstSum).map((_, k) => {
                  const ci = firstSum + k;
                  return (
                    <td key={ci} style={{ textAlign: 'right', fontWeight: 700 }}>
                      {table.sumCols.includes(ci) ? fmtNum(totals[ci]) : ''}
                    </td>
                  );
                })}
              </tr>
            )}
          </tbody>
        </table>

        {!isLast && (
          <div style={{ textAlign: 'right', fontSize: 11, fontStyle: 'italic' }}>
            Còn tiếp trang {pi + 2} / {totalPages} …
          </div>
        )}

        {isLast && (
          <div style={{ display: 'flex', justifyContent: 'space-between', marginTop: 18, textAlign: 'center', breakInside: 'avoid' }}>
            <div style={{ minWidth: 170 }}>
              <strong>NGƯỜI LẬP BIỂU</strong>
              <div style={{ fontSize: 11, fontStyle: 'italic' }}>(Ký, ghi rõ họ tên)</div>
              <div style={{ marginTop: 40 }}>______________________</div>
            </div>
            <div style={{ minWidth: 170 }}>
              <strong>KẾ TOÁN TRƯỞNG</strong>
              <div style={{ fontSize: 11, fontStyle: 'italic' }}>(Ký, ghi rõ họ tên)</div>
              <div style={{ marginTop: 40 }}>______________________</div>
            </div>
            <div style={{ minWidth: 190 }}>
              <div><em>Ngày {today.getDate()} tháng {today.getMonth() + 1} năm {today.getFullYear()}</em></div>
              <strong>GIÁM ĐỐC / THỦ TRƯỞNG</strong>
              <div style={{ marginTop: 40 }}>______________________</div>
            </div>
          </div>
        )}
      </div>
    );
  });
};
