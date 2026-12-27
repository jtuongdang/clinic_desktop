package vn.clinicmanagement.application.examination.complete;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.ICommand;
import vn.clinicmanagement.domain.common.enums.HinhThucDieuTri;
import vn.clinicmanagement.domain.common.enums.HuongXuTri;
import vn.clinicmanagement.domain.common.enums.KetQuaDieuTri;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public record CompleteKhamCommand(
        int idLuotKham,
        int idBacSi,
        KetQuaDieuTri ketQuaDieuTri,
        HuongXuTri huongXuTri,
        String loiDanBacSi,
        LocalDate ngayHenTaiKham,
        /** Thời điểm xử trí / kết thúc khám do bác sĩ xác nhận (null = giờ hệ thống hiện tại). */
        LocalDateTime thoiGianXuTri,
        /** Hình thức điều trị cập nhật (VD: `NOI_TRU` khi nhập viện). */
        HinhThucDieuTri hinhThucDieuTri,
        /** Hướng điều trị / khoa điều trị (VD: khoa ngoại trú hoặc khoa nội trú). */
        String huongDieuTri,
        /** Số ngày nghỉ hưởng BHXH (khi xử trí Cấp giấy tờ). */
        Integer soNgayNghiHuongBHXH,
        PhanQuyenNguCanh nguCanhPhanQuyen,
        KiemToanTacNhanNguCanh nguCanhTacNhanKiemToan,
        Integer idKhoaDichDen, String noiChuyenDen, String lyDoChuyenTuyen) implements ICommand<CompleteKhamBienNhan> {

    public CompleteKhamCommand(int visitId, int doctorId, KetQuaDieuTri result, HuongXuTri direction,
            String instructions, LocalDate reexam, LocalDateTime time, HinhThucDieuTri type,
            String treatment, Integer leaveDays, PhanQuyenNguCanh auth, KiemToanTacNhanNguCanh actor) {
        this(visitId, doctorId, result, direction, instructions, reexam, time, type, treatment, leaveDays, auth, actor, null, null, null);
    }

    public CompleteKhamCommand withDestination(Integer departmentId, String destination, String reason) {
        return new CompleteKhamCommand(idLuotKham, idBacSi, ketQuaDieuTri, huongXuTri, loiDanBacSi,
                ngayHenTaiKham, thoiGianXuTri, hinhThucDieuTri, huongDieuTri, soNgayNghiHuongBHXH,
                nguCanhPhanQuyen, nguCanhTacNhanKiemToan, departmentId, destination, reason);
    }

    public CompleteKhamCommand(int visitId, int doctorId, PhanQuyenNguCanh authorizationContext) {
        this(visitId, doctorId, null, null, null, null, null, null, null, null, authorizationContext);
    }

    public CompleteKhamCommand(int visitId, int doctorId, KetQuaDieuTri ketQuaDieuTri,
                               HuongXuTri huongXuTri, String loiDanBacSi, LocalDate ngayHenTaiKham,
                               PhanQuyenNguCanh authorizationContext) {
        this(visitId, doctorId, ketQuaDieuTri, huongXuTri, loiDanBacSi, ngayHenTaiKham,
                null, null, null, null, authorizationContext, createTacNhanKiemToan(authorizationContext));
    }

    public CompleteKhamCommand(int visitId, int doctorId, KetQuaDieuTri ketQuaDieuTri,
                               HuongXuTri huongXuTri, String loiDanBacSi, LocalDate ngayHenTaiKham,
                               PhanQuyenNguCanh authorizationContext, KiemToanTacNhanNguCanh auditActorContext) {
        this(visitId, doctorId, ketQuaDieuTri, huongXuTri, loiDanBacSi, ngayHenTaiKham,
                null, null, null, null, authorizationContext, auditActorContext);
    }

    public CompleteKhamCommand(int visitId, int doctorId, KetQuaDieuTri ketQuaDieuTri,
                               HuongXuTri huongXuTri, String loiDanBacSi, LocalDate ngayHenTaiKham,
                               LocalDateTime thoiGianXuTri, HinhThucDieuTri hinhThucDieuTri,
                               String huongDieuTri, Integer soNgayNghiHuongBHXH,
                               PhanQuyenNguCanh authorizationContext) {
        this(visitId, doctorId, ketQuaDieuTri, huongXuTri, loiDanBacSi, ngayHenTaiKham,
                thoiGianXuTri, hinhThucDieuTri, huongDieuTri, soNgayNghiHuongBHXH,
                authorizationContext, createTacNhanKiemToan(authorizationContext));
    }

    private static KiemToanTacNhanNguCanh createTacNhanKiemToan(PhanQuyenNguCanh context) {
        return context != null && context.isValid()
                ? new KiemToanTacNhanNguCanh(
                        context.idNhanVien(),
                        context.idVaiTro(),
                        context.maVaiTro(),
                        context.idCoSo(),
                        context.idKhoa(),
                        null,
                        UUID.randomUUID())
                : null;
    }
}
