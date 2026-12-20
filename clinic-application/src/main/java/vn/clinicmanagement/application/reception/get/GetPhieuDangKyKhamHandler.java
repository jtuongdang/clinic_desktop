package vn.clinicmanagement.application.reception.get;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;

import vn.clinicmanagement.application.reception.interfaces.IPhieuDangKyKhamRepository;
import vn.clinicmanagement.application.reception.print.PhieuDangKyKhamDTO;
import vn.clinicmanagement.application.reception.audit.TiepDonReadKiemToan;

import vn.clinicmanagement.application.common.interfaces.IQueryHandler;
import vn.clinicmanagement.application.common.*;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;

/** Kiểm tra quyền trước khi truy vấn và ghi kiểm toán khi đọc phiếu. */
public final class GetPhieuDangKyKhamHandler implements IQueryHandler<GetPhieuDangKyKhamQuery, PhieuDangKyKhamDTO> {
    private final IPhieuDangKyKhamRepository khoLuuTruThanhVien;
    private final PhanQuyenDichVu phanQuyenThanhVien;
    private final IKiemToanWriteRepository kiemToanThanhVien;
    public GetPhieuDangKyKhamHandler(IPhieuDangKyKhamRepository repository, PhanQuyenDichVu authorization,
                                    IKiemToanWriteRepository audit) {
        this.khoLuuTruThanhVien = repository; this.phanQuyenThanhVien = authorization; this.kiemToanThanhVien = audit;
    }
    @Override public KetQua<PhieuDangKyKhamDTO> handle(GetPhieuDangKyKhamQuery query) {
        if (query == null || query.idLuotKham() <= 0) return KetQua.failure("PRINT_VISIT_REQUIRED", "Vui lòng lưu hoặc chọn lượt đăng ký trước khi in phiếu.");
        var quyetDinh = TiepDonReadKiemToan.evaluate(query.nguCanhPhanQuyen(), query.nguCanhTacNhanKiemToan(), phanQuyenThanhVien, "TIEP_DON");
        if (quyetDinh.duocPhep()) {
            var hanhDong = query.hanhDong();
            if (hanhDong != vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM
                    && hanhDong != vn.clinicmanagement.domain.common.enums.HanhDongQuyen.IN
                    && hanhDong != vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XUAT_FILE)
                return KetQua.failure("PRINT_ACTION_INVALID", "Thao tác phiếu không hợp lệ.");
            if (hanhDong != vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM)
                quyetDinh = phanQuyenThanhVien.evaluate(new vn.clinicmanagement.application.authorization.model.PhanQuyenYeuCau(
                        query.nguCanhPhanQuyen(), "TIEP_DON", hanhDong, query.nguCanhPhanQuyen().idCoSo(), query.nguCanhPhanQuyen().idKhoa()));
        }
        if (!quyetDinh.duocPhep()) {
            TiepDonReadKiemToan.denied(kiemToanThanhVien, query.nguCanhTacNhanKiemToan(), quyetDinh);
            return KetQua.failure("AUTHORIZATION_DENIED", "Không có quyền xem phiếu trong phiên hiện tại.");
        }
        try {
            var nguCanh = query.nguCanhPhanQuyen();
            java.util.Optional<PhieuDangKyKhamDTO> ketQua;
            if (TiepDonReadKiemToan.toanCoSo(nguCanh, phanQuyenThanhVien)) {
                var ketQuaCoSo = khoLuuTruThanhVien.getPhieuDangKyKhamTheoLuotKhamTaiCoSo(query.idLuotKham(), nguCanh.idCoSo());
                ketQua = (ketQuaCoSo != null && ketQuaCoSo.isPresent())
                        ? ketQuaCoSo
                        : khoLuuTruThanhVien.getPhieuDangKyKhamTheoLuotKham(query.idLuotKham(), nguCanh.idCoSo(), nguCanh.idKhoa());
            } else {
                ketQua = khoLuuTruThanhVien.getPhieuDangKyKhamTheoLuotKham(query.idLuotKham(), nguCanh.idCoSo(), nguCanh.idKhoa());
            }
            if (ketQua.isEmpty()) return KetQua.failure("PRINT_VISIT_NOT_FOUND", "Không tìm thấy lượt khám trong phạm vi được phép.");
            TiepDonReadKiemToan.success(kiemToanThanhVien, query.nguCanhTacNhanKiemToan(), KiemToanHanhDongMa.PATIENT_VIEW);
            return KetQua.success(ketQua.get());
        } catch (RuntimeException error) {
            UngDungThatBaiChanDoanLoi.logUnexpectedFailure("RECEPTION_PRINT_PREVIEW", "PRINT_LOAD_FAILED", query.nguCanhTacNhanKiemToan().maTuongQuan().toString(), error);
            return KetQua.failure("PRINT_LOAD_FAILED", "Không thể tải phiếu từ cơ sở dữ liệu. Vui lòng thử lại.");
        }
    }
}
