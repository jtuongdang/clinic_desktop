package vn.clinicmanagement.desktop.core.session;

import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung.RoleChoice;
import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung.WorkScopeChoice;

import java.time.Instant;

public final class NguoiDungPhien {
    private static NguoiDungPhien theHienThanhVien;

    private volatile boolean daGhiNhatKyBat;
    private int maNguoiDungThanhVien;
    private String tenNguoiDungThanhVien;
    private String hoTenThanhVien;
    private int maVaiTroThanhVien;
    private String maVaiTroThanhVien2;
    private String tenVaiTroThanhVien;
    private int maCoSoThanhVien;
    private String tenCoSoThanhVien;
    private int maKhoaThanhVien;
    private String tenKhoaThanhVien;
    private String maTram;
    private String maMayTramThanhVien;
    private String maPhienThanhVien;
    private Instant thoiDiemXuat;
    private Instant thoiDiemHoatDongCuoi;
    private Instant tuyetDoiHanDung;
    private boolean daKhoaThanhVien;
    private boolean tuyetDoiHanDungDangCho;

    private NguoiDungPhien() { clearSession(); }

    // Lấy instance
    public static synchronized NguoiDungPhien getInstance() {
        if (theHienThanhVien == null) theHienThanhVien = new NguoiDungPhien();
        return theHienThanhVien;
    }

    // Gán phiên làm việc
    void setSession(int userId, String username, String fullName, RoleChoice role, WorkScopeChoice scope) {
        if (role == null || scope == null) throw new IllegalArgumentException("Role and work scope must be selected.");
        this.maNguoiDungThanhVien = userId;
        this.tenNguoiDungThanhVien = username;
        this.hoTenThanhVien = fullName;
        this.maVaiTroThanhVien = role.id();
        this.maVaiTroThanhVien2 = role.ma();
        this.tenVaiTroThanhVien = role.ten();
        this.maCoSoThanhVien = scope.idCoSo();
        this.tenCoSoThanhVien = scope.tenCoSo();
        this.maKhoaThanhVien = scope.idKhoa();
        this.tenKhoaThanhVien = scope.tenKhoa();
        this.maTram = "";
        this.maMayTramThanhVien = "";
        this.maPhienThanhVien = null;
        this.thoiDiemXuat = null;
        this.thoiDiemHoatDongCuoi = null;
        this.tuyetDoiHanDung = null;
        this.daKhoaThanhVien = false;
        this.tuyetDoiHanDungDangCho = false;
        this.daGhiNhatKyBat = true;
    }

    // Gán lifecycle metadata
    void setLifecycleMetadata(String sessionId, Instant issuedAt, Instant lastActivityAt, Instant absoluteExpiresAt) {
        if (sessionId == null || issuedAt == null || lastActivityAt == null || absoluteExpiresAt == null
                || !absoluteExpiresAt.isAfter(issuedAt)) {
            throw new IllegalArgumentException("A bounded session lifecycle is required.");
        }
        this.maPhienThanhVien = sessionId;
        this.thoiDiemXuat = issuedAt;
        this.thoiDiemHoatDongCuoi = lastActivityAt;
        this.tuyetDoiHanDung = absoluteExpiresAt;
        this.daKhoaThanhVien = false;
        this.tuyetDoiHanDungDangCho = false;
    }

    // Gán cuối cùng activity tại
    void setLastActivityAt(Instant value) { thoiDiemHoatDongCuoi = value; }
    // Gán đã khóa
    void setLocked(boolean value, boolean absoluteExpiryPending) {
        daKhoaThanhVien = value;
        this.tuyetDoiHanDungDangCho = value && absoluteExpiryPending;
    }

    // Xóa trắng phiên làm việc
    public void clearSession() {
        daGhiNhatKyBat = false;
        maNguoiDungThanhVien = 0;
        tenNguoiDungThanhVien = "";
        hoTenThanhVien = "";
        maVaiTroThanhVien = 0;
        maVaiTroThanhVien2 = "";
        tenVaiTroThanhVien = "";
        maCoSoThanhVien = 0;
        tenCoSoThanhVien = "";
        maKhoaThanhVien = 0;
        tenKhoaThanhVien = "";
        maTram = "";
        maMayTramThanhVien = "";
        maPhienThanhVien = null;
        thoiDiemXuat = null;
        thoiDiemHoatDongCuoi = null;
        tuyetDoiHanDung = null;
        daKhoaThanhVien = false;
        tuyetDoiHanDungDangCho = false;
    }

    // Kiểm tra xem có phải logged khi
    public boolean isLoggedOn() { return daGhiNhatKyBat; }
    // Lấy người dùng mã định danh
    public int getUserId() { return maNguoiDungThanhVien; }
    // Lấy username
    public String getUsername() { return tenNguoiDungThanhVien; }
    // Lấy đầy đủ tên
    public String getFullName() { return hoTenThanhVien; }
    // Lấy vai trò mã định danh
    public int getRoleId() { return maVaiTroThanhVien; }
    // Lấy vai trò mã
    public String getRoleCode() { return maVaiTroThanhVien2; }
    // Lấy vai trò tên
    public String getRoleName() { return tenVaiTroThanhVien; }
    /** Giữ lại để tương thích với các thành phần bảng điều khiển/thanh trạng thái hiện có. */
    public String getRole() { return tenVaiTroThanhVien; }
    // Lấy cơ sở mã định danh
    public int getFacilityId() { return maCoSoThanhVien; }
    // Lấy cơ sở tên
    public String getFacilityName() { return tenCoSoThanhVien; }
    // Lấy khoa phòng mã định danh
    public int getDepartmentId() { return maKhoaThanhVien; }
    // Lấy khoa phòng tên
    public String getDepartmentName() { return tenKhoaThanhVien; }
    // Lấy station mã định danh
    public String getStationId() { return maTram; }
    // Gán station mã định danh
    void setStationId(String stationId) { this.maTram = stationId; }
    // Lấy workstation mã định danh
    public String getWorkstationId() { return maMayTramThanhVien; }
    // Gán workstation mã định danh
    void setWorkstationId(String workstationId) { this.maMayTramThanhVien = workstationId; }
    // Lấy phiên làm việc mã định danh
    public String getSessionId() { return maPhienThanhVien; }
    // Lấy issued tại
    public Instant getIssuedAt() { return thoiDiemXuat; }
    // Lấy cuối cùng activity tại
    public Instant getLastActivityAt() { return thoiDiemHoatDongCuoi; }
    // Lấy absolute expires tại
    public Instant getAbsoluteExpiresAt() { return tuyetDoiHanDung; }
    // Kiểm tra xem có phải đã khóa
    public boolean isLocked() { return daKhoaThanhVien; }
    // Kiểm tra xem có phải absolute hạn sử dụng đang chờ
    public boolean isAbsoluteExpiryPending() { return tuyetDoiHanDungDangCho; }
}
