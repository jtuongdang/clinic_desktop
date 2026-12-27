import React from 'react';
import { SwingPrintDialog } from './SwingPrintDialog';

export type ExamPrintDocType =
  | 'PHIEU_DANG_KY'
  | 'PHIEU_KHAM_VAO_VIEN'
  | 'PHIEU_HEN_TAI_KHAM'
  | 'PHIEU_CHI_DINH_CLS'
  | 'PHIEU_KET_QUA_XN'
  | 'TO_DIEU_TRI'
  | 'DON_THUOC'
  | 'BANG_KE_CHI_PHI'
  | 'BENH_AN';

export interface ExamPrintPayload {
  facilityName: string;
  doctorFallback: string;
  visit: {
    id: number;
    maLuotKham: string;
    maBenhNhan: string;
    hoTen: string;
    ngaySinh: string;
    gioiTinh: string;
    sdt: string;
    diaChi: string;
    tenPhong: string;
    tenKhoa: string;
    doiTuongKham: string;
    trangThai: string;
    lyDoKham: string;
    emrLocked?: boolean;
    emrLockedAt?: string;
    thoiGianTiepNhan?: string;
    tenBacSi?: string;
  };
  clinical: {
    quaTrinh: string;
    tienSu: string;
    tienSuGd: string;
    khamToanThan: string;
    khamBoPhan: string;
    tomTat: string;
    priDiag: string;
    secDiag: string;
    huongXuTri: string;
    huongDieuTri: string;
    loiDan: string;
    ngayTaiKham: string;
    ketQuaDt: string;
    vitals: {
      pulse: string;
      temp: string;
      sys: string;
      dia: string;
      resp: string;
      spo2: string;
      weight: string;
      height: string;
      bmi: string;
    };
  };
  orders: {
    id: number;
    maDichVu: string;
    tenDichVu: string;
    loaiDichVu: string;
    soLuong: number;
    thanhTien: number;
    trangThai: string;
    ghiChu: string;
    ketQua: string;
    ketLuan?: string;
    bacSiThucHien?: string;
    thoiGianTraKetQua?: string;
  }[];
  prescriptions: {
    id: number;
    trangThai: string;
    ghiChu: string;
    loiDan: string;
    lines: {
      id: number;
      tenThuoc: string;
      donVi: string;
      soLuongKe: number;
      duongDung: string;
      sang: number;
      trua: number;
      chieu: number;
      toi: number;
      soNgay: number;
      huongDan: string;
      donGiaKe: number;
    }[];
  }[];
}

const fmtMoney = (n?: number) => `${Math.round(n || 0).toLocaleString('vi-VN')} đ`;

const todayText = () => {
  const d = new Date();
  return `Ngày ${d.getDate()} tháng ${d.getMonth() + 1} năm ${d.getFullYear()}`;
};

const genderText = (g?: string) => (g === 'M' || g === 'Nam' ? 'Nam' : 'Nữ');

export const ExamPrintTemplates: React.FC<{
  docType: ExamPrintDocType;
  data: ExamPrintPayload;
  rxIndex?: number;
  onClose: () => void;
}> = ({ docType, data, rxIndex = 0, onClose }) => {
  const { visit, clinical, orders, prescriptions, facilityName, doctorFallback } = data;
  const doctorName = visit.tenBacSi || doctorFallback;
  const baCode = `BA-${String(visit.id).padStart(6, '0')}`;
  const labOrders = orders.filter((o) => (o.loaiDichVu || '').toUpperCase().includes('XET_NGHIEM'));
  const allRxLines = prescriptions.flatMap((rx) => rx.lines);
  const pickedRx = prescriptions[rxIndex] || prescriptions[0];

  const Header: React.FC<{ formCode: string; extraRight?: React.ReactNode }> = ({ formCode, extraRight }) => (
    <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 10, borderBottom: '1px solid #000', paddingBottom: 6 }}>
      <div>
        <div style={{ fontWeight: 700, textTransform: 'uppercase' }}>{facilityName}</div>
        <div>Khoa: <strong>{visit.tenKhoa}</strong> — {visit.tenPhong}</div>
      </div>
      <div style={{ textAlign: 'right' }}>
        <div>Mẫu số: <strong>{formCode}</strong></div>
        <div>Mã BN: <strong>{visit.maBenhNhan}</strong></div>
        {extraRight}
      </div>
    </div>
  );

  const PatientSummary = () => (
    <div style={{ marginBottom: 10, lineHeight: 1.6 }}>
      <div>
        Họ và tên: <strong style={{ textTransform: 'uppercase' }}>{visit.hoTen}</strong>
        {' · '}Ngày sinh: <strong>{visit.ngaySinh || '—'}</strong>
        {' · '}Giới tính: <strong>{genderText(visit.gioiTinh)}</strong>
      </div>
      <div>
        Địa chỉ: {visit.diaChi || '—'} · SĐT: {visit.sdt || '—'} · Đối tượng: <strong>{visit.doiTuongKham === 'BHYT' ? 'BHYT' : 'Viện phí'}</strong>
      </div>
      <div>Chẩn đoán: <strong>{clinical.priDiag || '—'}</strong>{clinical.secDiag ? ` (Bệnh kèm: ${clinical.secDiag})` : ''}</div>
    </div>
  );

  const SignatureBlock: React.FC<{ role: string; leftNote?: React.ReactNode }> = ({ role, leftNote }) => (
    <div style={{ display: 'flex', justifyContent: 'space-between', marginTop: 24 }}>
      <div>{leftNote}</div>
      <div style={{ textAlign: 'center', minWidth: 210 }}>
        <div><em>{todayText()}</em></div>
        <div><strong>{role}</strong></div>
        <div style={{ fontSize: 11, fontStyle: 'italic' }}>(Ký, ghi rõ họ tên)</div>
        <div style={{ marginTop: 42, fontWeight: 700 }}>{doctorName}</div>
      </div>
    </div>
  );

  if (docType === 'PHIEU_DANG_KY') {
    return (
      <SwingPrintDialog title={`Phiếu Đăng Ký Khám — ${visit.hoTen}`} onClose={onClose}>
        <Header formCode="01/ĐKKB" extraRight={<div>Lượt khám: <strong>{visit.maLuotKham || `#${visit.id}`}</strong></div>} />
        <h2 style={{ textAlign: 'center', margin: '8px 0 14px', fontSize: 18 }}>PHIẾU ĐĂNG KÝ KHÁM BỆNH</h2>
        <div style={{ lineHeight: 1.8, marginBottom: 14 }}>
          <div>1. Họ và tên người bệnh: <strong style={{ textTransform: 'uppercase' }}>{visit.hoTen}</strong></div>
          <div>2. Ngày sinh: <strong>{visit.ngaySinh || '—'}</strong> · Giới tính: <strong>{genderText(visit.gioiTinh)}</strong> · Điện thoại: <strong>{visit.sdt || '—'}</strong></div>
          <div>3. Địa chỉ: {visit.diaChi || '—'}</div>
          <div>4. Đối tượng khám: <strong>{visit.doiTuongKham === 'BHYT' ? 'Bảo hiểm y tế (BHYT)' : 'Thu phí / Viện phí'}</strong></div>
          <div>5. Phòng khám chỉ định: <strong>{visit.tenPhong}</strong> ({visit.tenKhoa})</div>
          <div>6. Bác sĩ phụ trách: <strong>{doctorName}</strong></div>
          <div>7. Thời gian tiếp nhận: <strong>{visit.thoiGianTiepNhan || '—'}</strong></div>
          <div>8. Lý do khám: {visit.lyDoKham || '—'}</div>
        </div>
        <SignatureBlock role="NHÂN VIÊN TIẾP ĐÓN / BÁC SĨ" />
      </SwingPrintDialog>
    );
  }

  if (docType === 'PHIEU_KHAM_VAO_VIEN') {
    const v = clinical.vitals;
    return (
      <SwingPrintDialog title={`Phiếu Khám Bệnh Vào Viện — ${visit.hoTen}`} onClose={onClose}>
        <Header formCode="43/BV-01" extraRight={<div>Số BA: <strong>{baCode}</strong></div>} />
        <h2 style={{ textAlign: 'center', margin: '8px 0 12px', fontSize: 18 }}>PHIẾU KHÁM BỆNH VÀO VIỆN</h2>
        <div style={{ fontWeight: 700, marginBottom: 4 }}>I. HÀNH CHÍNH</div>
        <PatientSummary />
        <div style={{ fontWeight: 700, marginBottom: 4 }}>II. LÝ DO VÀO VIỆN &amp; HỎI BỆNH</div>
        <div style={{ marginBottom: 8, lineHeight: 1.6 }}>
          <div>- Lý do vào viện: <strong>{visit.lyDoKham || '—'}</strong></div>
          <div>- Quá trình bệnh lý: {clinical.quaTrinh || '—'}</div>
          <div>- Tiền sử bản thân: {clinical.tienSu || '—'}</div>
          <div>- Tiền sử gia đình: {clinical.tienSuGd || '—'}</div>
        </div>
        <div style={{ fontWeight: 700, marginBottom: 4 }}>III. KHÁM XÉT</div>
        <div style={{ marginBottom: 8, lineHeight: 1.6 }}>
          <div>
            - Sinh hiệu: Mạch {v.pulse || '—'} l/p · Nhiệt độ {v.temp || '—'}°C · Huyết áp {v.sys || '—'}/{v.dia || '—'} mmHg · Nhịp thở {v.resp || '—'} l/p · SpO2 {v.spo2 || '—'}% · Cân nặng {v.weight || '—'} kg · Chiều cao {v.height || '—'} cm · BMI {v.bmi || '—'}
          </div>
          <div>- Toàn thân: {clinical.khamToanThan || '—'}</div>
          <div>- Các bộ phận: {clinical.khamBoPhan || '—'}</div>
          <div>- Tóm tắt kết quả lâm sàng / CLS: {clinical.tomTat || '—'}</div>
        </div>
        <div style={{ fontWeight: 700, marginBottom: 4 }}>IV. CHẨN ĐOÁN VÀO VIỆN &amp; XỬ TRÍ</div>
        <div style={{ marginBottom: 8, lineHeight: 1.6 }}>
          <div>- Chẩn đoán vào viện: <strong>{clinical.priDiag || '—'}</strong></div>
          <div>- Đã xử lý (thuốc, chăm sóc): {clinical.huongDieuTri || '—'}</div>
          <div>- Cho vào điều trị tại khoa: <strong>{visit.tenKhoa}</strong> · Hướng xử trí: <strong>{clinical.huongXuTri}</strong></div>
        </div>
        <SignatureBlock role="BÁC SĨ KHÁM BỆNH" />
      </SwingPrintDialog>
    );
  }

  if (docType === 'PHIEU_HEN_TAI_KHAM') {
    return (
      <SwingPrintDialog title={`Phiếu Hẹn Tái Khám — ${visit.hoTen}`} onClose={onClose}>
        <Header formCode="40/BV-01" extraRight={<div>Số BA: <strong>{baCode}</strong></div>} />
        <h2 style={{ textAlign: 'center', margin: '8px 0 14px', fontSize: 18 }}>GIẤY HẸN KHÁM LẠI</h2>
        <PatientSummary />
        <div style={{ border: '1px solid #000', padding: '10px 12px', marginBottom: 12, lineHeight: 1.8 }}>
          <div>Ngày khám: <strong>{visit.thoiGianTiepNhan || todayText()}</strong></div>
          <div>Hẹn khám lại vào ngày: <strong style={{ fontSize: 15 }}>{clinical.ngayTaiKham || 'Theo chỉ định khi có dấu hiệu bất thường'}</strong></div>
          <div>Tại phòng khám: <strong>{visit.tenPhong} — {visit.tenKhoa}</strong></div>
          <div>Kết quả điều trị hiện tại: <strong>{clinical.ketQuaDt || '—'}</strong></div>
          <div>Hướng dẫn / Lời dặn bác sĩ: {clinical.loiDan || clinical.huongDieuTri || 'Uống thuốc đúng chỉ định, mang theo phiếu này và các kết quả xét nghiệm cũ khi tái khám.'}</div>
        </div>
        <div style={{ fontSize: 12, fontStyle: 'italic' }}>
          * Lưu ý: Giấy hẹn khám lại chỉ có giá trị sử dụng 01 lần trong thời hạn 10 ngày làm việc kể từ ngày hẹn khám lại.
        </div>
        <SignatureBlock role="BÁC SĨ KHÁM BỆNH" />
      </SwingPrintDialog>
    );
  }

  if (docType === 'PHIEU_CHI_DINH_CLS') {
    return (
      <SwingPrintDialog title={`Phiếu Chỉ Định Cận Lâm Sàng — ${visit.hoTen}`} onClose={onClose}>
        <Header formCode="02/CLS" extraRight={<div>Lượt khám: <strong>{visit.maLuotKham || `#${visit.id}`}</strong></div>} />
        <h2 style={{ textAlign: 'center', margin: '8px 0 12px', fontSize: 18 }}>PHIẾU CHỈ ĐỊNH CẬN LÂM SÀNG</h2>
        <PatientSummary />
        <table className="sw-slip-table" style={{ marginBottom: 12 }}>
          <thead>
            <tr>
              <th style={{ width: 34 }}>STT</th>
              <th style={{ width: 90 }}>Mã DV</th>
              <th>Tên dịch vụ chỉ định</th>
              <th style={{ width: 110 }}>Nhóm</th>
              <th style={{ width: 42 }}>SL</th>
              <th>Ghi chú</th>
            </tr>
          </thead>
          <tbody>
            {orders.length === 0 ? (
              <tr><td colSpan={6} style={{ textAlign: 'center', padding: 14 }}>Chưa có dịch vụ cận lâm sàng nào được chỉ định trong lượt khám này.</td></tr>
            ) : orders.map((o, idx) => (
              <tr key={o.id}>
                <td style={{ textAlign: 'center' }}>{idx + 1}</td>
                <td>{o.maDichVu}</td>
                <td><strong>{o.tenDichVu}</strong></td>
                <td>{o.loaiDichVu}</td>
                <td style={{ textAlign: 'center' }}>{o.soLuong}</td>
                <td>{o.ghiChu || '—'}</td>
              </tr>
            ))}
          </tbody>
        </table>
        <SignatureBlock role="BÁC SĨ CHỈ ĐỊNH" />
      </SwingPrintDialog>
    );
  }

  if (docType === 'PHIEU_KET_QUA_XN') {
    return (
      <SwingPrintDialog title={`Phiếu Kết Quả Xét Nghiệm — ${visit.hoTen}`} onClose={onClose}>
        <Header formCode="03/XN" extraRight={<div>Số BA: <strong>{baCode}</strong></div>} />
        <h2 style={{ textAlign: 'center', margin: '8px 0 12px', fontSize: 18 }}>PHIẾU KẾT QUẢ XÉT NGHIỆM</h2>
        <PatientSummary />
        <table className="sw-slip-table" style={{ marginBottom: 12 }}>
          <thead>
            <tr>
              <th style={{ width: 34 }}>STT</th>
              <th>Tên xét nghiệm</th>
              <th style={{ width: 105 }}>Trạng thái</th>
              <th>Kết quả / Kết luận</th>
              <th style={{ width: 125 }}>Thời gian trả KQ</th>
            </tr>
          </thead>
          <tbody>
            {labOrders.length === 0 ? (
              <tr><td colSpan={5} style={{ textAlign: 'center', padding: 14 }}>Chưa có phiếu xét nghiệm nào trong lượt khám này.</td></tr>
            ) : labOrders.map((o, idx) => (
              <tr key={o.id}>
                <td style={{ textAlign: 'center' }}>{idx + 1}</td>
                <td><strong>{o.tenDichVu}</strong></td>
                <td>{o.trangThai}</td>
                <td style={{ whiteSpace: 'pre-wrap' }}>{o.ketLuan || o.ketQua || 'Chưa có kết quả'}</td>
                <td>{o.thoiGianTraKetQua || '—'}</td>
              </tr>
            ))}
          </tbody>
        </table>
        <SignatureBlock role="TRƯỞNG KHOA XÉT NGHIỆM / BS" />
      </SwingPrintDialog>
    );
  }

  if (docType === 'TO_DIEU_TRI') {
    const v = clinical.vitals;
    return (
      <SwingPrintDialog title={`Tờ Điều Trị — ${visit.hoTen}`} onClose={onClose}>
        <Header formCode="39/BV-01" extraRight={<div>Số BA: <strong>{baCode}</strong></div>} />
        <h2 style={{ textAlign: 'center', margin: '8px 0 12px', fontSize: 18 }}>TỜ ĐIỀU TRỊ</h2>
        <PatientSummary />
        <table className="sw-slip-table" style={{ marginBottom: 12 }}>
          <thead>
            <tr>
              <th style={{ width: 115 }}>Ngày giờ</th>
              <th style={{ width: '44%' }}>Diễn biến bệnh</th>
              <th>Y lệnh (Thuốc, CLS, Chăm sóc)</th>
            </tr>
          </thead>
          <tbody>
            <tr>
              <td style={{ verticalAlign: 'top' }}>{visit.thoiGianTiepNhan || todayText()}</td>
              <td style={{ verticalAlign: 'top', lineHeight: 1.55 }}>
                <div><strong>Lý do khám:</strong> {visit.lyDoKham || '—'}</div>
                <div><strong>Quá trình bệnh:</strong> {clinical.quaTrinh || '—'}</div>
                <div><strong>Sinh hiệu:</strong> M:{v.pulse || '—'} · T:{v.temp || '—'}°C · HA:{v.sys || '—'}/{v.dia || '—'} · SpO2:{v.spo2 || '—'}%</div>
                <div><strong>Khám lâm sàng:</strong> {clinical.khamToanThan || '—'}{clinical.khamBoPhan ? `; ${clinical.khamBoPhan}` : ''}</div>
                <div><strong>Chẩn đoán:</strong> {clinical.priDiag || '—'}</div>
              </td>
              <td style={{ verticalAlign: 'top', lineHeight: 1.55 }}>
                {orders.length > 0 && (
                  <div style={{ marginBottom: 6 }}>
                    <strong>1. Cận lâm sàng:</strong>
                    {orders.map((o, i) => <div key={o.id}>- {i + 1}. {o.tenDichVu} ({o.trangThai})</div>)}
                  </div>
                )}
                {allRxLines.length > 0 && (
                  <div style={{ marginBottom: 6 }}>
                    <strong>2. Thuốc điều trị:</strong>
                    {allRxLines.map((l, i) => (
                      <div key={`${l.id}-${i}`}>
                        - {i + 1}. <strong>{l.tenThuoc}</strong> x {l.soLuongKe} {l.donVi} ({l.duongDung}, S:{l.sang} T:{l.trua} C:{l.chieu} T:{l.toi} — {l.soNgay} ngày)
                      </div>
                    ))}
                  </div>
                )}
                <div><strong>3. Chăm sóc / Hướng điều trị:</strong> {clinical.huongDieuTri || clinical.loiDan || 'Theo dõi diễn biến lâm sàng.'}</div>
              </td>
            </tr>
          </tbody>
        </table>
        <SignatureBlock role="BÁC SĨ ĐIỀU TRỊ" />
      </SwingPrintDialog>
    );
  }

  if (docType === 'DON_THUOC') {
    return (
      <SwingPrintDialog title={pickedRx ? `Đơn Thuốc #${pickedRx.id} — ${visit.hoTen}` : `Đơn Thuốc — ${visit.hoTen}`} onClose={onClose}>
        <Header formCode="Đơn thuốc" extraRight={<div>Mã đơn: <strong>{pickedRx ? `#${pickedRx.id}` : '—'}</strong></div>} />
        <h2 style={{ textAlign: 'center', margin: '8px 0 12px', fontSize: 18 }}>ĐƠN THUỐC</h2>
        <PatientSummary />
        <table className="sw-slip-table" style={{ marginBottom: 10 }}>
          <thead>
            <tr>
              <th style={{ width: 34 }}>STT</th>
              <th>Tên thuốc &amp; Cách dùng</th>
              <th style={{ width: 65 }}>ĐVT</th>
              <th style={{ width: 55 }}>SL</th>
            </tr>
          </thead>
          <tbody>
            {!pickedRx || pickedRx.lines.length === 0 ? (
              <tr><td colSpan={4} style={{ textAlign: 'center', padding: 14 }}>Lượt khám này chưa có đơn thuốc nào được lưu.</td></tr>
            ) : pickedRx.lines.map((l, i) => (
              <tr key={`${l.id}-${i}`}>
                <td style={{ textAlign: 'center' }}>{i + 1}</td>
                <td>
                  <strong>{l.tenThuoc}</strong>
                  <div style={{ fontStyle: 'italic' }}>{l.duongDung} · S:{l.sang} T:{l.trua} C:{l.chieu} T:{l.toi} ({l.soNgay} ngày) {l.huongDan}</div>
                </td>
                <td style={{ textAlign: 'center' }}>{l.donVi}</td>
                <td style={{ textAlign: 'right', fontWeight: 700 }}>{l.soLuongKe}</td>
              </tr>
            ))}
          </tbody>
        </table>
        {(pickedRx?.loiDan || clinical.loiDan) && (
          <div style={{ marginBottom: 8 }}><strong>Lời dặn bác sĩ:</strong> {pickedRx?.loiDan || clinical.loiDan}</div>
        )}
        <SignatureBlock role="BÁC SĨ KÊ ĐƠN" />
      </SwingPrintDialog>
    );
  }

  if (docType === 'BANG_KE_CHI_PHI') {
    const clsTotal = orders.reduce((s, o) => s + (o.thanhTien || 0), 0);
    const rxTotal = allRxLines.reduce((s, l) => s + (l.donGiaKe || 0) * (l.soLuongKe || 0), 0);
    const grandTotal = clsTotal + rxTotal;
    return (
      <SwingPrintDialog title={`Bảng Kê Chi Phí KCB (01/KCCB) — ${visit.hoTen}`} onClose={onClose}>
        <Header formCode="01/KCCB" extraRight={<div>Số BA: <strong>{baCode}</strong></div>} />
        <h2 style={{ textAlign: 'center', margin: '8px 0 12px', fontSize: 17 }}>BẢNG KÊ CHI PHÍ KHÁM BỆNH, CHỮA BỆNH NGOẠI TRÚ</h2>
        <PatientSummary />
        <table className="sw-slip-table" style={{ marginBottom: 12 }}>
          <thead>
            <tr>
              <th style={{ width: 34 }}>STT</th>
              <th>Nội dung dịch vụ / Thuốc</th>
              <th style={{ width: 65 }}>ĐVT</th>
              <th style={{ width: 48 }}>SL</th>
              <th style={{ width: 105 }}>Đơn giá</th>
              <th style={{ width: 115 }}>Thành tiền</th>
            </tr>
          </thead>
          <tbody>
            {orders.length > 0 && (
              <tr><td colSpan={6} style={{ fontWeight: 700, background: '#f5f5f5' }}>I. Dịch vụ cận lâm sàng &amp; thủ thuật</td></tr>
            )}
            {orders.map((o, i) => {
              const unit = o.soLuong > 0 ? o.thanhTien / o.soLuong : o.thanhTien;
              return (
                <tr key={`cls-${o.id}`}>
                  <td style={{ textAlign: 'center' }}>{i + 1}</td>
                  <td>{o.tenDichVu}</td>
                  <td style={{ textAlign: 'center' }}>Lần</td>
                  <td style={{ textAlign: 'center' }}>{o.soLuong}</td>
                  <td style={{ textAlign: 'right' }}>{fmtMoney(unit)}</td>
                  <td style={{ textAlign: 'right' }}>{fmtMoney(o.thanhTien)}</td>
                </tr>
              );
            })}
            {allRxLines.length > 0 && (
              <tr><td colSpan={6} style={{ fontWeight: 700, background: '#f5f5f5' }}>II. Thuốc kê đơn</td></tr>
            )}
            {allRxLines.map((l, i) => (
              <tr key={`rx-${l.id}-${i}`}>
                <td style={{ textAlign: 'center' }}>{i + 1}</td>
                <td>{l.tenThuoc}</td>
                <td style={{ textAlign: 'center' }}>{l.donVi}</td>
                <td style={{ textAlign: 'center' }}>{l.soLuongKe}</td>
                <td style={{ textAlign: 'right' }}>{fmtMoney(l.donGiaKe)}</td>
                <td style={{ textAlign: 'right' }}>{fmtMoney((l.donGiaKe || 0) * (l.soLuongKe || 0))}</td>
              </tr>
            ))}
            {orders.length === 0 && allRxLines.length === 0 && (
              <tr><td colSpan={6} style={{ textAlign: 'center', padding: 14 }}>Chưa phát sinh chi phí CLS hoặc thuốc trong lượt khám này.</td></tr>
            )}
            <tr>
              <td colSpan={5} style={{ textAlign: 'right', fontWeight: 700 }}>TỔNG CỘNG CHI PHÍ TẠM TÍNH</td>
              <td style={{ textAlign: 'right', fontWeight: 700 }}>{fmtMoney(grandTotal)}</td>
            </tr>
          </tbody>
        </table>
        <SignatureBlock role="NGƯỜI LẬP BẢNG KÊ / BÁC SĨ" />
      </SwingPrintDialog>
    );
  }

  // Default: BENH_AN (Mẫu 01/BV-01)
  const v = clinical.vitals;
  return (
    <SwingPrintDialog title={`Bệnh Án Ngoại Trú ${baCode} — ${visit.hoTen}`} onClose={onClose}>
      <Header formCode="01/BV-01" extraRight={<div>Số BA: <strong>{baCode}</strong></div>} />
      <h2 style={{ textAlign: 'center', margin: '6px 0 12px', fontSize: 18 }}>BỆNH ÁN NGOẠI TRÚ</h2>
      <div style={{ fontWeight: 700, marginBottom: 4 }}>I. HÀNH CHÍNH</div>
      <div style={{ marginBottom: 8 }}>
        <div>1. Họ tên: <strong style={{ textTransform: 'uppercase' }}>{visit.hoTen}</strong> · NS: <strong>{visit.ngaySinh}</strong> · GT: <strong>{genderText(visit.gioiTinh)}</strong></div>
        <div>2. Địa chỉ: {visit.diaChi || '—'} · SĐT: {visit.sdt || '—'} · Đối tượng: <strong>{visit.doiTuongKham === 'BHYT' ? 'BHYT' : 'Viện phí'}</strong></div>
      </div>
      <div style={{ fontWeight: 700, marginBottom: 4 }}>II. HỎI BỆNH &amp; KHÁM LÂM SÀNG</div>
      <div style={{ marginBottom: 8 }}>
        <div>- Lý do khám: {visit.lyDoKham || '—'}</div>
        <div>- Quá trình bệnh lý: {clinical.quaTrinh || '—'}</div>
        <div>- Tiền sử: Bản thân ({clinical.tienSu || '—'}); Gia đình ({clinical.tienSuGd || '—'})</div>
        <div>- Sinh hiệu: Mạch {v.pulse || '—'} l/p · Nhiệt {v.temp || '—'}°C · HA {v.sys || '—'}/{v.dia || '—'} mmHg · Nhịp thở {v.resp || '—'} · SpO2 {v.spo2 || '—'}% · CN {v.weight || '—'} kg · CC {v.height || '—'} cm · BMI {v.bmi || '—'}</div>
        <div>- Khám toàn thân: {clinical.khamToanThan || '—'}</div>
        <div>- Khám bộ phận: {clinical.khamBoPhan || '—'}</div>
      </div>
      <div style={{ fontWeight: 700, marginBottom: 4 }}>III. CHẨN ĐOÁN &amp; CẬN LÂM SÀNG</div>
      <div style={{ marginBottom: 6 }}>
        <div>- Chẩn đoán chính (ICD-10): <strong>{clinical.priDiag || '—'}</strong></div>
        <div>- Bệnh kèm theo: {clinical.secDiag || '—'}</div>
      </div>
      {orders.length > 0 && (
        <table className="sw-slip-table" style={{ marginBottom: 8 }}>
          <thead><tr><th>STT</th><th>Dịch vụ CLS</th><th>Kết quả / Kết luận</th></tr></thead>
          <tbody>
            {orders.map((o, idx) => (
              <tr key={o.id}><td style={{ textAlign: 'center' }}>{idx + 1}</td><td><strong>{o.tenDichVu}</strong></td><td>{o.ketLuan || o.ketQua || '—'}</td></tr>
            ))}
          </tbody>
        </table>
      )}
      <div style={{ fontWeight: 700, marginBottom: 4 }}>IV. XỬ TRÍ &amp; ĐƠN THUỐC</div>
      <div style={{ marginBottom: 8 }}>
        <div>- Hướng xử trí: <strong>{clinical.huongXuTri}</strong> {clinical.ngayTaiKham ? `· Hẹn tái khám: ${clinical.ngayTaiKham}` : ''}</div>
        <div>- Hướng điều trị: {clinical.huongDieuTri || '—'}</div>
        <div>- Lời dặn: {clinical.loiDan || '—'}</div>
      </div>
      {allRxLines.length > 0 && (
        <table className="sw-slip-table" style={{ marginBottom: 12 }}>
          <thead><tr><th>STT</th><th>Thuốc &amp; Cách dùng</th><th>ĐVT</th><th>SL</th></tr></thead>
          <tbody>
            {allRxLines.map((l, idx) => (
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
      <SignatureBlock
        role="BÁC SĨ KHÁM BỆNH"
        leftNote={visit.emrLocked ? <div><strong>ĐÃ KÝ SỐ &amp; KHÓA BỆNH ÁN</strong> ({visit.emrLockedAt})</div> : undefined}
      />
    </SwingPrintDialog>
  );
};
