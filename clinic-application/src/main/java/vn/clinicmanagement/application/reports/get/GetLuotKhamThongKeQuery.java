package vn.clinicmanagement.application.reports.get;

import vn.clinicmanagement.application.reports.dto.LuotKhamThongKeDTO;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.Query;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Locale;

/**
 * Truy vấn thống kê lượt khám bệnh và phân bố khoa/phòng (RPT-01).
 * Thẩm quyền truy cập: ADMIN, DIRECTOR, DOCTOR.
 */
public class GetLuotKhamThongKeQuery implements Query<LuotKhamThongKeDTO> {

    private final String hienTaiVaiTroNguoiDung;
    private final LocalDate tuNgayThanhVien;
    private final LocalDate denNgayThanhVien;
    private final Integer maCoSoThanhVien;
    private final Integer maKhoaThanhVien;
    private final PhanQuyenNguCanh phanQuyenNguCanhThanhVien;
    private final KiemToanTacNhanNguCanh kiemToanNguoiThucHienNguCanhThanhVien;

    public GetLuotKhamThongKeQuery(String currentUserRole, LocalDate fromDate, LocalDate toDate,
                                   Integer facilityId, Integer departmentId,
                                   PhanQuyenNguCanh authorizationContext,
                                   KiemToanTacNhanNguCanh auditActorContext) {
        this.hienTaiVaiTroNguoiDung = currentUserRole;
        this.tuNgayThanhVien = fromDate;
        this.denNgayThanhVien = toDate;
        this.maCoSoThanhVien = facilityId;
        this.maKhoaThanhVien = departmentId;
        this.phanQuyenNguCanhThanhVien = authorizationContext;
        this.kiemToanNguoiThucHienNguCanhThanhVien = auditActorContext;
    }

    public GetLuotKhamThongKeQuery(String currentUserRole, LocalDate fromDate, LocalDate toDate,
                                   Integer facilityId, Integer departmentId) {
        this(currentUserRole, fromDate, toDate, facilityId, departmentId, null, null);
    }

    public GetLuotKhamThongKeQuery(String currentUserRole, LocalDate fromDate, LocalDate toDate) {
        this(currentUserRole, fromDate, toDate, null, null, null, null);
    }

    public GetLuotKhamThongKeQuery(String currentUserRole, LocalDateTime fromTime, LocalDateTime toTime) {
        this(currentUserRole,
                fromTime != null ? fromTime.toLocalDate() : null,
                toTime != null ? toTime.toLocalDate() : null,
                null, null, null, null);
    }

    public GetLuotKhamThongKeQuery(String currentUserRole) {
        this(currentUserRole, null, null, null, null, null, null);
    }

    public GetLuotKhamThongKeQuery(PhanQuyenNguCanh authContext, LocalDate fromDate, LocalDate toDate) {
        this(authContext != null ? authContext.maVaiTro() : null,
                fromDate, toDate,
                authContext != null ? authContext.idCoSo() : null,
                authContext != null ? authContext.idKhoa() : null,
                authContext, null);
    }

    public GetLuotKhamThongKeQuery(PhanQuyenNguCanh authContext, KiemToanTacNhanNguCanh auditContext,
                                   LocalDate fromDate, LocalDate toDate) {
        this(authContext != null ? authContext.maVaiTro() : null,
                fromDate, toDate,
                authContext != null ? authContext.idCoSo() : null,
                authContext != null ? authContext.idKhoa() : null,
                authContext, auditContext);
    }

    public String getEffectiveRole() {
        if (hienTaiVaiTroNguoiDung != null && !hienTaiVaiTroNguoiDung.isBlank()) {
            return hienTaiVaiTroNguoiDung.trim().toUpperCase(Locale.ROOT);
        }
        if (phanQuyenNguCanhThanhVien != null && phanQuyenNguCanhThanhVien.maVaiTro() != null && !phanQuyenNguCanhThanhVien.maVaiTro().isBlank()) {
            return phanQuyenNguCanhThanhVien.maVaiTro().trim().toUpperCase(Locale.ROOT);
        }
        if (kiemToanNguoiThucHienNguCanhThanhVien != null && kiemToanNguoiThucHienNguCanhThanhVien.maVaiTro() != null && !kiemToanNguoiThucHienNguCanhThanhVien.maVaiTro().isBlank()) {
            return kiemToanNguoiThucHienNguCanhThanhVien.maVaiTro().trim().toUpperCase(Locale.ROOT);
        }
        return null;
    }

    public String getCurrentUserRole() { return hienTaiVaiTroNguoiDung; }
    public String currentUserRole() { return hienTaiVaiTroNguoiDung; }
    public String getRole() { return hienTaiVaiTroNguoiDung; }
    public String role() { return hienTaiVaiTroNguoiDung; }

    public LocalDate getFromDate() { return tuNgayThanhVien; }
    public LocalDate fromDate() { return tuNgayThanhVien; }
    public LocalDate getTuNgay() { return tuNgayThanhVien; }
    public LocalDate tuNgay() { return tuNgayThanhVien; }

    public LocalDate getToDate() { return denNgayThanhVien; }
    public LocalDate toDate() { return denNgayThanhVien; }
    public LocalDate getDenNgay() { return denNgayThanhVien; }
    public LocalDate denNgay() { return denNgayThanhVien; }

    public Integer getFacilityId() { return maCoSoThanhVien; }
    public Integer facilityId() { return maCoSoThanhVien; }

    public Integer getDepartmentId() { return maKhoaThanhVien; }
    public Integer departmentId() { return maKhoaThanhVien; }

    public PhanQuyenNguCanh getAuthorizationContext() { return phanQuyenNguCanhThanhVien; }
    public PhanQuyenNguCanh authorizationContext() { return phanQuyenNguCanhThanhVien; }

    public KiemToanTacNhanNguCanh getAuditActorContext() { return kiemToanNguoiThucHienNguCanhThanhVien; }
    public KiemToanTacNhanNguCanh auditActorContext() { return kiemToanNguoiThucHienNguCanhThanhVien; }
}
