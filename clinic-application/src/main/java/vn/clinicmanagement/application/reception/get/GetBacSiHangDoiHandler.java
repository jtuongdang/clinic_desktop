package vn.clinicmanagement.application.reception.get;

import vn.clinicmanagement.application.reception.queue.BacSiHangDoiConnection;
import vn.clinicmanagement.application.reception.queue.TiepDonHangDoiMatHang;
import vn.clinicmanagement.application.reception.audit.TiepDonReadKiemToan;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.write.KiemToanWriteConnection;
import vn.clinicmanagement.application.authorization.model.PhanQuyenQuyetDinh;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.common.UngDungThatBaiChanDoanLoi;
import vn.clinicmanagement.application.common.QueryHandler;
import vn.clinicmanagement.application.common.KetQua;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

/** Đọc hàng đợi nhóm bác sĩ đang hoạt động sau khi kiểm tra quyền và ghi kiểm toán. */
public final class GetBacSiHangDoiHandler implements QueryHandler<GetBacSiHangDoiQuery, List<TiepDonHangDoiMatHang>> {
    private static final ZoneId NGHIEP_VU_MUI_GIO = ZoneId.of("Asia/Ho_Chi_Minh");

    private final BacSiHangDoiConnection bacSiHangDoi;
    private final PhanQuyenDichVu phanQuyenThanhVien;
    private final KiemToanWriteConnection kiemToanThanhVien;

    public GetBacSiHangDoiHandler(BacSiHangDoiConnection doctorQueue, PhanQuyenDichVu authorization,
                                 KiemToanWriteConnection audit) {
        this.bacSiHangDoi = doctorQueue;
        this.phanQuyenThanhVien = authorization;
        this.kiemToanThanhVien = audit;
    }

    @Override
    public KetQua<List<TiepDonHangDoiMatHang>> handle(GetBacSiHangDoiQuery query) {
        if (query == null) return KetQua.failure("RECEPTION_QUEUE_FAILED", "Không thể tải hàng đợi bác sĩ.");
        PhanQuyenQuyetDinh quyetDinh = TiepDonReadKiemToan.evaluate(query.nguCanhPhanQuyen(),
                query.nguCanhTacNhanKiemToan(), phanQuyenThanhVien, "RECEPTION");
        if (!quyetDinh.duocPhep()) {
            TiepDonReadKiemToan.denied(kiemToanThanhVien, query.nguCanhTacNhanKiemToan(), quyetDinh);
            return KetQua.failure("AUTHORIZATION_DENIED", "Không được phép xem hàng đợi trong phiên hiện tại.");
        }
        try {
            LocalDate homNay = LocalDate.now(NGHIEP_VU_MUI_GIO);
            LocalDate ngay = query.ngay() == null ? homNay : query.ngay();
            int maCoSo = query.nguCanhPhanQuyen().idCoSo();
            int maKhoa = query.nguCanhPhanQuyen().idKhoa();
            List<TiepDonHangDoiMatHang> cacPhanTu = !ngay.isBefore(homNay)
                    ? bacSiHangDoi.layHangDoiBacSiKemLuotTon(ngay, maCoSo, maKhoa, 7)
                    : bacSiHangDoi.layHangDoiBacSiDangHoatDong(ngay, maCoSo, maKhoa);
            TiepDonReadKiemToan.success(kiemToanThanhVien, query.nguCanhTacNhanKiemToan(), KiemToanHanhDongMa.PATIENT_VIEW);
            return KetQua.success(cacPhanTu);
        } catch (RuntimeException ex) {
            UngDungThatBaiChanDoanLoi.logUnexpectedFailure("DOCTOR_GET_QUEUE", "RECEPTION_QUEUE_FAILED",
                    correlationId(query), ex);
            return KetQua.failure("RECEPTION_QUEUE_FAILED", "Không thể tải hàng đợi bác sĩ.");
        }
    }

    private static String correlationId(GetBacSiHangDoiQuery query) {
        return query.nguCanhTacNhanKiemToan() == null || query.nguCanhTacNhanKiemToan().maTuongQuan() == null
                ? null : query.nguCanhTacNhanKiemToan().maTuongQuan().toString();
    }
}
