import React from 'react';
import { SwingPrintDialog } from './SwingPrintDialog';

export interface LeaveFormData {
  id: number; coSo: string; hoTen: string; maNV: string; ngaySinh: string | null; chucVu: string; khoa: string; dienThoai: string;
  loai: string; tuNgay: string; denNgay: string; lyDo: string; trangThai: string; lapLuc: string;
  nguoiDuyet: string; duyetLuc: string | null; ghiChuDuyet: string;
}

/**
 * Căn cứ theo Bộ luật Lao động 45/2019/QH14 (văn bản hợp nhất tháng 12/2026) và Luật Bảo hiểm xã hội 41/2024/QH15.
 * Luật không ban hành mẫu đơn bắt buộc; đây là mẫu nội bộ của phòng khám.
 */
export const LEAVE_TYPES: Record<string, { label: string; formLabel: string; basis: string; hint: string }> = {
  PHEP_NAM: {
    label: 'Phép năm', formLabel: 'Nghỉ hằng năm, hưởng nguyên lương', basis: 'Điều 113, Điều 114 Bộ luật Lao động',
    hint: 'Làm đủ 12 tháng: 12 ngày làm việc mỗi năm, 14 hoặc 16 ngày với việc nặng nhọc, độc hại; đủ mỗi 5 năm thêm 1 ngày (Điều 113, 114 Bộ luật Lao động).',
  },
  PHEP_BENH: {
    label: 'Nghỉ bệnh', formLabel: 'Nghỉ ốm đau', basis: 'Điều 42 Luật Bảo hiểm xã hội',
    hint: 'Nộp kèm giấy ra viện hoặc giấy chứng nhận nghỉ việc hưởng BHXH để làm chế độ ốm đau.',
  },
  PHEP_RIENG: {
    label: 'Việc riêng', formLabel: 'Nghỉ việc riêng, hưởng nguyên lương', basis: 'khoản 1 Điều 115 Bộ luật Lao động',
    hint: 'Có lương khi: bản thân kết hôn (3 ngày); con kết hôn (1 ngày); cha mẹ hai bên, vợ, chồng hoặc con mất (3 ngày). Việc khác chọn "Không lương" hoặc "Phép năm".',
  },
  KHONG_LUONG: {
    label: 'Không lương', formLabel: 'Nghỉ không hưởng lương', basis: 'khoản 2, khoản 3 Điều 115 Bộ luật Lao động',
    hint: 'Được nghỉ 1 ngày khi ông bà, anh chị em ruột mất, hoặc cha mẹ, anh chị em ruột kết hôn. Trường hợp khác do hai bên thỏa thuận.',
  },
};

const ngayVn = (iso: string) => iso.slice(0, 10).split('-').reverse().join('/');
const soNgay = (tu: string, den: string) => Math.round((Date.parse(den) - Date.parse(tu)) / 86400000) + 1;
const cham = (n: number) => '.'.repeat(n);

const Dong: React.FC<{ nhan: string; giaTri?: string; dai?: number }> = ({ nhan, giaTri, dai = 100 }) => (
  <p style={{ margin: '6px 0' }}>{nhan}: {giaTri ? <strong>{giaTri}</strong> : cham(dai)}</p>
);

const YKien: React.FC<{ data: LeaveFormData }> = ({ data }) => {
  const luc = data.duyetLuc ? ` lúc ${data.duyetLuc.slice(11, 16)} ngày ${ngayVn(data.duyetLuc)}` : '';
  if (data.trangThai === 'HUY') return <p style={{ margin: '10px 0', fontWeight: 700 }}>ĐƠN ĐÃ HỦY, KHÔNG CÒN HIỆU LỰC.</p>;
  if (data.trangThai === 'DA_DUYET' || data.trangThai === 'TU_CHOI') {
    return (
      <p style={{ margin: '10px 0' }}>
        Ý kiến phê duyệt: <strong>{data.trangThai === 'DA_DUYET' ? 'Đồng ý' : 'Không đồng ý'}</strong>
        {data.ghiChuDuyet && ` (${data.ghiChuDuyet})`}. {data.nguoiDuyet} xử lý trên phần mềm{luc}.
      </p>
    );
  }
  return <p style={{ margin: '10px 0' }}>Ý kiến phê duyệt: {cham(95)}</p>;
};

/** Đơn xin nghỉ: có dữ liệu thì điền sẵn, không có thì là mẫu trống để viết tay. Hộp in cho xuất cả PDF và Word. */
export const LeaveFormPrint: React.FC<{ data: LeaveFormData | null; facilityName: string; onClose: () => void }> = ({ data, facilityName, onClose }) => {
  const coSo = data?.coSo || facilityName;
  const lap = data ? data.lapLuc.slice(0, 10).split('-') : null;
  const ky = (chuc: string, ten?: string) => (
    <div style={{ textAlign: 'center', width: '33%' }}>
      <strong>{chuc}</strong>
      <div style={{ fontStyle: 'italic' }}>(Ký, ghi rõ họ tên)</div>
      <div style={{ height: 70 }}>&nbsp;</div>
      <strong>{ten || ''}</strong>
    </div>
  );
  return (
    <SwingPrintDialog title={data ? `Đơn xin nghỉ: ${data.hoTen}` : 'Mẫu đơn xin nghỉ'} onClose={onClose}>
      <div style={{ fontSize: 15, lineHeight: 1.5 }}>
        <div style={{ textAlign: 'center' }}>
          <div style={{ fontWeight: 700 }}>CỘNG HÒA XÃ HỘI CHỦ NGHĨA VIỆT NAM</div>
          <div style={{ fontWeight: 700 }}><span style={{ borderBottom: '1px solid #000', paddingBottom: 2 }}>Độc lập - Tự do - Hạnh phúc</span></div>
          <h2 style={{ margin: '24px 0 2px', fontSize: 20 }}>ĐƠN XIN NGHỈ</h2>
          {data && <div style={{ fontStyle: 'italic' }}>Số đơn: NP-{data.id}</div>}
        </div>
        <p style={{ margin: '16px 0 10px' }}>Kính gửi: <strong>Ban Giám đốc {coSo}</strong></p>

        <Dong nhan="Họ và tên" giaTri={data?.hoTen} dai={105} />
        <div style={{ display: 'flex', gap: 16 }}>
          <div style={{ width: '50%' }}><Dong nhan="Mã nhân viên" giaTri={data?.maNV} dai={38} /></div>
          <div style={{ width: '50%' }}><Dong nhan="Ngày sinh" giaTri={data?.ngaySinh ? ngayVn(data.ngaySinh) : ''} dai={42} /></div>
        </div>
        <div style={{ display: 'flex', gap: 16 }}>
          <div style={{ width: '50%' }}><Dong nhan="Chức vụ" giaTri={data?.chucVu} dai={46} /></div>
          <div style={{ width: '50%' }}><Dong nhan="Điện thoại" giaTri={data?.dienThoai} dai={42} /></div>
        </div>
        <Dong nhan="Khoa, phòng" giaTri={data?.khoa} dai={102} />

        <p style={{ margin: '12px 0 4px' }}>Tôi đề nghị được nghỉ theo hình thức:</p>
        {Object.entries(LEAVE_TYPES).map(([ma, t]) => (
          <p key={ma} style={{ margin: '3px 0 3px 18px' }}>
            {data?.loai === ma ? '☒' : '☐'} {data?.loai === ma ? <strong>{t.formLabel}</strong> : t.formLabel} ({t.basis})
          </p>
        ))}

        {data ? (
          <p style={{ margin: '10px 0 6px' }}>
            Thời gian nghỉ: từ ngày <strong>{ngayVn(data.tuNgay)}</strong> đến hết ngày <strong>{ngayVn(data.denNgay)}</strong>, tổng cộng <strong>{soNgay(data.tuNgay, data.denNgay)}</strong> ngày theo lịch.
          </p>
        ) : (
          <p style={{ margin: '10px 0 6px' }}>Thời gian nghỉ: từ ngày ....../....../.......... đến hết ngày ....../....../.........., tổng cộng .......... ngày.</p>
        )}
        <Dong nhan="Lý do" giaTri={data?.lyDo} dai={112} />
        <Dong nhan="Người nhận bàn giao công việc" dai={75} />
        <p style={{ margin: '10px 0' }}>
          Tôi đã bàn giao công việc trong thời gian nghỉ và sẽ trở lại làm việc đúng hạn. Nếu cần nghỉ thêm, tôi sẽ báo trước để được xem xét. Kính mong Ban Giám đốc chấp thuận.
        </p>
        {data ? <YKien data={data} /> : <p style={{ margin: '10px 0' }}>Ý kiến phê duyệt: {cham(95)}</p>}

        <p style={{ textAlign: 'right', fontStyle: 'italic', margin: '14px 0 8px' }}>
          {lap ? `Ngày ${lap[2]} tháng ${lap[1]} năm ${lap[0]}` : 'Ngày ...... tháng ...... năm ..........'}
        </p>
        <div style={{ display: 'flex', justifyContent: 'space-between' }}>
          {ky('NGƯỜI DUYỆT', data?.trangThai === 'DA_DUYET' || data?.trangThai === 'TU_CHOI' ? data.nguoiDuyet : '')}
          {ky('TRƯỞNG BỘ PHẬN')}
          {ky('NGƯỜI LÀM ĐƠN', data?.hoTen)}
        </div>
      </div>
    </SwingPrintDialog>
  );
};
