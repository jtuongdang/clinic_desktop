package vn.clinicmanagement.application.reception.get;

import vn.clinicmanagement.application.reception.queue.TiepDonHangDoiAnhChup;
import vn.clinicmanagement.application.reception.queue.TiepDonHangDoiConnection;
import vn.clinicmanagement.application.reception.audit.TiepDonReadKiemToan;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.write.KiemToanWriteConnection;
import vn.clinicmanagement.application.authorization.model.PhanQuyenQuyetDinh;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.common.UngDungThatBaiChanDoanLoi;
import vn.clinicmanagement.application.common.QueryHandler;
import vn.clinicmanagement.application.common.KetQua;

import java.time.LocalDate;

/** Đọc hàng đợi và phần tổng hợp phòng sau khi kiểm tra quyền. */
public final class GetTiepDonHangDoiHandler implements QueryHandler<GetTiepDonHangDoiQuery, TiepDonHangDoiAnhChup> {
    private final TiepDonHangDoiConnection tiepDonHangDoi;
    private final PhanQuyenDichVu phanQuyenThanhVien;
    private final KiemToanWriteConnection kiemToanThanhVien;

    public GetTiepDonHangDoiHandler(TiepDonHangDoiConnection receptionQueue, PhanQuyenDichVu authorization,
                                    KiemToanWriteConnection audit) {
        this.tiepDonHangDoi = receptionQueue;
        this.phanQuyenThanhVien = authorization;
        this.kiemToanThanhVien = audit;
    }

    /** Cách ghép nối cũ từ chối an toàn; để trả dữ liệu được bảo vệ phải có dịch vụ phân quyền và cổng kiểm toán. */
    @Deprecated
    public GetTiepDonHangDoiHandler(TiepDonHangDoiConnection receptionQueue) {
        this(receptionQueue, null, null);
    }

    @Override
    public KetQua<TiepDonHangDoiAnhChup> handle(GetTiepDonHangDoiQuery query) {
        if (query == null) return KetQua.failure("RECEPTION_QUEUE_FAILED", "Không thể tải hàng đợi tiếp đón.");
        PhanQuyenQuyetDinh quyetDinh = TiepDonReadKiemToan.evaluate(query.nguCanhPhanQuyen(),
                query.nguCanhTacNhanKiemToan(), phanQuyenThanhVien, "RECEPTION");
        if (!quyetDinh.duocPhep()) {
            TiepDonReadKiemToan.denied(kiemToanThanhVien, query.nguCanhTacNhanKiemToan(), quyetDinh);
            return KetQua.failure("AUTHORIZATION_DENIED", "Không được phép xem hàng đợi trong phiên hiện tại.");
        }
        try {
            LocalDate ngay = query.ngay() == null ? LocalDate.now() : query.ngay();
            var nguCanh = query.nguCanhPhanQuyen();
            int maCoSo = nguCanh.idCoSo();
            int maKhoa = nguCanh.idKhoa();
            boolean toanCoSo = "RECEPTIONIST".equals(nguCanh.maVaiTro()) || "ADMIN".equals(nguCanh.maVaiTro());
            var cacPhanTuHangDoi = toanCoSo ? tiepDonHangDoi.layHangDoiVienPhiToanCoSo(ngay, maCoSo)
                    : tiepDonHangDoi.layHangDoiTiepDon(ngay, maCoSo, maKhoa);
            if (toanCoSo && (cacPhanTuHangDoi == null || cacPhanTuHangDoi.isEmpty())) {
                cacPhanTuHangDoi = tiepDonHangDoi.layHangDoiTiepDon(ngay, maCoSo, maKhoa);
            }
            var phongCacTongHop = toanCoSo ? tiepDonHangDoi.layTongHopPhongKhamToanCoSo(ngay, maCoSo)
                    : tiepDonHangDoi.layTongHopPhongKhamTheoNgay(ngay, maCoSo, maKhoa);
            if (toanCoSo && (phongCacTongHop == null || phongCacTongHop.isEmpty())) {
                phongCacTongHop = tiepDonHangDoi.layTongHopPhongKhamTheoNgay(ngay, maCoSo, maKhoa);
            }
            TiepDonHangDoiAnhChup anhChup = new TiepDonHangDoiAnhChup(cacPhanTuHangDoi, phongCacTongHop);
            TiepDonReadKiemToan.success(kiemToanThanhVien, query.nguCanhTacNhanKiemToan(), KiemToanHanhDongMa.PATIENT_VIEW);
            return KetQua.success(anhChup);
        } catch (RuntimeException ex) {
            UngDungThatBaiChanDoanLoi.logUnexpectedFailure("RECEPTION_GET_QUEUE", "RECEPTION_QUEUE_FAILED",
                    correlationId(query), ex);
            return KetQua.failure("RECEPTION_QUEUE_FAILED", "Không thể tải hàng đợi tiếp đón.");
        }
    }

    private static String correlationId(GetTiepDonHangDoiQuery query) {
        return query.nguCanhTacNhanKiemToan() == null || query.nguCanhTacNhanKiemToan().maTuongQuan() == null
                ? null : query.nguCanhTacNhanKiemToan().maTuongQuan().toString();
    }
}
