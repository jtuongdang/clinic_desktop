package vn.clinicmanagement.application.reports.get;

import vn.clinicmanagement.application.reports.dto.KhoBaoCaoDTO;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.IQuery;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Locale;

/**
 * Truy vấn báo cáo xuất nhập tồn kho dược & cảnh báo hết hạn (RPT-01).
 * Thẩm quyền truy cập: ADMIN, DIRECTOR, PHARMACIST.
 */
public class GetKhoBaoCaoQuery implements IQuery<KhoBaoCaoDTO> {

    public static final int SO_NGAY_MAC_DINH_HAN_DUNG_CANH_BAO = 180; // 6 tháng

    private final String hienTaiVaiTroNguoiDung;
    private final LocalDate tuNgayThanhVien;
    private final LocalDate denNgayThanhVien;
    private final Integer maKhoThanhVien;
    private final int soNgayHanDungCanhBao;
    private final PhanQuyenNguCanh phanQuyenNguCanhThanhVien;
    private final KiemToanTacNhanNguCanh kiemToanNguoiThucHienNguCanhThanhVien;

    public GetKhoBaoCaoQuery(String currentUserRole, LocalDate fromDate, LocalDate toDate,
                                   Integer warehouseId, int expiryAlertDays,
                                   PhanQuyenNguCanh authorizationContext,
                                   KiemToanTacNhanNguCanh auditActorContext) {
        this.hienTaiVaiTroNguoiDung = currentUserRole;
        this.tuNgayThanhVien = fromDate;
        this.denNgayThanhVien = toDate != null ? toDate : LocalDate.now();
        this.maKhoThanhVien = warehouseId;
        this.soNgayHanDungCanhBao = expiryAlertDays > 0 ? expiryAlertDays : SO_NGAY_MAC_DINH_HAN_DUNG_CANH_BAO;
        this.phanQuyenNguCanhThanhVien = authorizationContext;
        this.kiemToanNguoiThucHienNguCanhThanhVien = auditActorContext;
    }

    public GetKhoBaoCaoQuery(String currentUserRole, LocalDate fromDate, LocalDate toDate,
                                   Integer warehouseId, int expiryAlertDays) {
        this(currentUserRole, fromDate, toDate, warehouseId, expiryAlertDays, null, null);
    }

    public GetKhoBaoCaoQuery(String currentUserRole, LocalDate fromDate, LocalDate toDate, Integer warehouseId) {
        this(currentUserRole, fromDate, toDate, warehouseId, SO_NGAY_MAC_DINH_HAN_DUNG_CANH_BAO, null, null);
    }

    public GetKhoBaoCaoQuery(String currentUserRole, Integer warehouseId, int expiryAlertDays) {
        this(currentUserRole, null, LocalDate.now(), warehouseId, expiryAlertDays, null, null);
    }

    public GetKhoBaoCaoQuery(String currentUserRole, Integer warehouseId) {
        this(currentUserRole, null, LocalDate.now(), warehouseId, SO_NGAY_MAC_DINH_HAN_DUNG_CANH_BAO, null, null);
    }

    public GetKhoBaoCaoQuery(String currentUserRole) {
        this(currentUserRole, null, LocalDate.now(), null, SO_NGAY_MAC_DINH_HAN_DUNG_CANH_BAO, null, null);
    }

    public GetKhoBaoCaoQuery(String currentUserRole, LocalDateTime fromTime, LocalDateTime toTime) {
        this(currentUserRole,
                fromTime != null ? fromTime.toLocalDate() : null,
                toTime != null ? toTime.toLocalDate() : LocalDate.now(),
                null, SO_NGAY_MAC_DINH_HAN_DUNG_CANH_BAO, null, null);
    }

    public GetKhoBaoCaoQuery(PhanQuyenNguCanh authContext, Integer warehouseId) {
        this(authContext != null ? authContext.maVaiTro() : null,
                null, LocalDate.now(), warehouseId, SO_NGAY_MAC_DINH_HAN_DUNG_CANH_BAO, authContext, null);
    }

    public GetKhoBaoCaoQuery(PhanQuyenNguCanh authContext, KiemToanTacNhanNguCanh auditContext, Integer warehouseId) {
        this(authContext != null ? authContext.maVaiTro() : null,
                null, LocalDate.now(), warehouseId, SO_NGAY_MAC_DINH_HAN_DUNG_CANH_BAO, authContext, auditContext);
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

    public Integer getWarehouseId() { return maKhoThanhVien; }
    public Integer warehouseId() { return maKhoThanhVien; }
    public Integer getKhoId() { return maKhoThanhVien; }
    public Integer khoId() { return maKhoThanhVien; }

    public int getExpiryAlertDays() { return soNgayHanDungCanhBao; }
    public int expiryAlertDays() { return soNgayHanDungCanhBao; }

    public PhanQuyenNguCanh getAuthorizationContext() { return phanQuyenNguCanhThanhVien; }
    public PhanQuyenNguCanh authorizationContext() { return phanQuyenNguCanhThanhVien; }

    public KiemToanTacNhanNguCanh getAuditActorContext() { return kiemToanNguoiThucHienNguCanhThanhVien; }
    public KiemToanTacNhanNguCanh auditActorContext() { return kiemToanNguoiThucHienNguCanhThanhVien; }
}
