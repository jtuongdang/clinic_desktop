package vn.clinicmanagement.application.patienthistory.get;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenQuyetDinh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenYeuCau;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.common.support.XuLyLoiVaGiaoDich;
import vn.clinicmanagement.application.authorization.KiemTraQuyen;
import vn.clinicmanagement.application.common.interfaces.IQueryHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.domain.patient.TienSuBenh;
import vn.clinicmanagement.domain.repositories.ITienSuBenhRepository;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Bác sĩ đọc tiền sử đúng phạm vi; ghi kiểm toán độc lập và commit trước khi trả lời.
 */
public final class GetBenhNhanTienSuHandler
        implements IQueryHandler<GetBenhNhanTienSuQuery, List<TienSuBenh>> {
    private static final String THONG_BAO_LOI = "Không thể tải tiền sử bệnh lúc này.";
    private final ITienSuBenhRepository cacLichSuThanhVien;
    private final PhanQuyenDichVu phanQuyenThanhVien;
    private final IKiemToanWriteRepository kiemToanThanhVien;

    public GetBenhNhanTienSuHandler(
            ITienSuBenhRepository histories,
            PhanQuyenDichVu authorization,
            IKiemToanWriteRepository audit) {
        this.cacLichSuThanhVien = histories;
        this.phanQuyenThanhVien = authorization;
        this.kiemToanThanhVien = audit;
    }

    @Override
    public KetQua<List<TienSuBenh>> handle(GetBenhNhanTienSuQuery query) {
        if (query == null || query.idBenhNhan() <= 0) {
            return KetQua.failure("PATIENT_ID_REQUIRED", "Mã người bệnh không hợp lệ.");
        }

        PhanQuyenNguCanh nguCanh = query.nguCanhPhanQuyen();
        KiemToanTacNhanNguCanh nguoiThucHien = query.nguCanhTacNhanKiemToan();
        if (cacLichSuThanhVien == null || phanQuyenThanhVien == null || kiemToanThanhVien == null
                || !isClinicalRole(nguCanh) || !sameActor(nguCanh, nguoiThucHien)) {
            return denied();
        }

        var scope = phanQuyenThanhVien.getPhamViDuLieu(nguCanh, "TIEN_SU_BENH", HanhDongQuyen.XEM);
        if (scope.isEmpty()) return denied();

        List<TienSuBenh> ketQua;
        try {
            List<TienSuBenh> timThay = scope.get() == vn.clinicmanagement.domain.common.enums.PhamViDuLieu.PHAN_CONG
                    ? cacLichSuThanhVien.getTienSuTheoBenhNhanDuocPhanCong(query.idBenhNhan(), nguCanh.idCoSo(), nguCanh.idNhanVien())
                    : cacLichSuThanhVien.getTienSuTheoBenhNhanTrongPhamVi(query.idBenhNhan(), nguCanh.idCoSo(), scope.get() == vn.clinicmanagement.domain.common.enums.PhamViDuLieu.CO_SO ? 0 : nguCanh.idKhoa());
            if (timThay == null) throw new IllegalStateException("History repository returned no result list.");
            ketQua = List.copyOf(timThay);
        } catch (RuntimeException exception) {
            logFailure("PATIENT_HISTORY_QUERY_FAILED", query, exception);
            return KetQua.failure("PATIENT_HISTORY_FAILED", THONG_BAO_LOI);
        }

        try {
            kiemToanThanhVien.recordDocLap(new HeThongKiemToanNhapLieu(
                    nguoiThucHien.idNhanVien(), nguoiThucHien.idVaiTro(), nguoiThucHien.maVaiTro(), nguoiThucHien.idCoSo(), nguoiThucHien.idKhoa(),
                    KiemToanHanhDongMa.PATIENT_VIEW, KiemToanTaiNguyenLoai.PATIENT, query.idBenhNhan(),
                    KiemToanKetQua.SUCCESS, null, Instant.now(), nguoiThucHien.idMayTram(), nguoiThucHien.maTuongQuan()));
        } catch (RuntimeException exception) {
            logFailure("PATIENT_HISTORY_AUDIT_FAILED", query, exception);
            return KetQua.failure("PATIENT_HISTORY_AUDIT_FAILED", THONG_BAO_LOI);
        }
        return KetQua.success(ketQua);
    }

    private static boolean isClinicalRole(PhanQuyenNguCanh context) {
        return context != null && context.isValid();
    }

    private static boolean sameActor(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        return KiemTraQuyen.isSameActor(context, actor);
    }

    private static KetQua<List<TienSuBenh>> denied() {
        return KetQua.failure("AUTHORIZATION_DENIED", "Không được phép xem tiền sử bệnh trong phiên hiện tại.");
    }

    private static void logFailure(String code, GetBenhNhanTienSuQuery query, RuntimeException exception) {
        vn.clinicmanagement.application.common.UngDungThatBaiChanDoanLoi.logUnexpectedFailure(
                "PATIENT_HISTORY_READ", code, XuLyLoiVaGiaoDich.correlationId(query.nguCanhTacNhanKiemToan()), exception);
    }
}
