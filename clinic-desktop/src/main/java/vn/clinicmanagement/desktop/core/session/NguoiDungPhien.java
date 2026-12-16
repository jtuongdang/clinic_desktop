package vn.clinicmanagement.desktop.core.session;

import vn.clinicmanagement.application.auth.DaXacThucNguoiDung.RoleChoice;
import vn.clinicmanagement.application.auth.DaXacThucNguoiDung.WorkScopeChoice;

import java.time.Instant;

public final class NguoiDungPhien {
    private static NguoiDungPhien instance;

    private volatile boolean loggedOn;
    private int userId;
    private String username;
    private String fullName;
    private int roleId;
    private String roleCode;
    private String roleName;
    private int facilityId;
    private String facilityName;
    private int departmentId;
    private String departmentName;
    private String stationId;
    private String workstationId;
    private String sessionId;
    private Instant issuedAt;
    private Instant lastActivityAt;
    private Instant absoluteExpiresAt;
    private boolean locked;
    private boolean absoluteExpiryPending;

    private NguoiDungPhien() { clearSession(); }

    // Lấy instance
    public static synchronized NguoiDungPhien getInstance() {
        if (instance == null) instance = new NguoiDungPhien();
        return instance;
    }

    // Gán phiên làm việc
    void setSession(int userId, String username, String fullName, RoleChoice role, WorkScopeChoice scope) {
        if (role == null || scope == null) throw new IllegalArgumentException("Role and work scope must be selected.");
        this.userId = userId;
        this.username = username;
        this.fullName = fullName;
        this.roleId = role.id();
        this.roleCode = role.code();
        this.roleName = role.name();
        this.facilityId = scope.facilityId();
        this.facilityName = scope.facilityName();
        this.departmentId = scope.departmentId();
        this.departmentName = scope.departmentName();
        this.stationId = "";
        this.workstationId = "";
        this.sessionId = null;
        this.issuedAt = null;
        this.lastActivityAt = null;
        this.absoluteExpiresAt = null;
        this.locked = false;
        this.absoluteExpiryPending = false;
        this.loggedOn = true;
    }

    // Gán lifecycle metadata
    void setLifecycleMetadata(String sessionId, Instant issuedAt, Instant lastActivityAt, Instant absoluteExpiresAt) {
        if (sessionId == null || issuedAt == null || lastActivityAt == null || absoluteExpiresAt == null
                || !absoluteExpiresAt.isAfter(issuedAt)) {
            throw new IllegalArgumentException("A bounded session lifecycle is required.");
        }
        this.sessionId = sessionId;
        this.issuedAt = issuedAt;
        this.lastActivityAt = lastActivityAt;
        this.absoluteExpiresAt = absoluteExpiresAt;
        this.locked = false;
        this.absoluteExpiryPending = false;
    }

    // Gán cuối cùng activity tại
    void setLastActivityAt(Instant value) { lastActivityAt = value; }
    // Gán đã khóa
    void setLocked(boolean value, boolean absoluteExpiryPending) {
        locked = value;
        this.absoluteExpiryPending = value && absoluteExpiryPending;
    }

    // Xóa trắng phiên làm việc
    public void clearSession() {
        loggedOn = false;
        userId = 0;
        username = "";
        fullName = "";
        roleId = 0;
        roleCode = "";
        roleName = "";
        facilityId = 0;
        facilityName = "";
        departmentId = 0;
        departmentName = "";
        stationId = "";
        workstationId = "";
        sessionId = null;
        issuedAt = null;
        lastActivityAt = null;
        absoluteExpiresAt = null;
        locked = false;
        absoluteExpiryPending = false;
    }

    // Kiểm tra xem có phải logged khi
    public boolean isLoggedOn() { return loggedOn; }
    // Lấy người dùng mã định danh
    public int getUserId() { return userId; }
    // Lấy username
    public String getUsername() { return username; }
    // Lấy đầy đủ tên
    public String getFullName() { return fullName; }
    // Lấy vai trò mã định danh
    public int getRoleId() { return roleId; }
    // Lấy vai trò mã
    public String getRoleCode() { return roleCode; }
    // Lấy vai trò tên
    public String getRoleName() { return roleName; }
    /** Giữ lại để tương thích với các thành phần bảng điều khiển/thanh trạng thái hiện có. */
    public String getRole() { return roleName; }
    // Lấy cơ sở mã định danh
    public int getFacilityId() { return facilityId; }
    // Lấy cơ sở tên
    public String getFacilityName() { return facilityName; }
    // Lấy khoa phòng mã định danh
    public int getDepartmentId() { return departmentId; }
    // Lấy khoa phòng tên
    public String getDepartmentName() { return departmentName; }
    // Lấy station mã định danh
    public String getStationId() { return stationId; }
    // Gán station mã định danh
    void setStationId(String stationId) { this.stationId = stationId; }
    // Lấy workstation mã định danh
    public String getWorkstationId() { return workstationId; }
    // Gán workstation mã định danh
    void setWorkstationId(String workstationId) { this.workstationId = workstationId; }
    // Lấy phiên làm việc mã định danh
    public String getSessionId() { return sessionId; }
    // Lấy issued tại
    public Instant getIssuedAt() { return issuedAt; }
    // Lấy cuối cùng activity tại
    public Instant getLastActivityAt() { return lastActivityAt; }
    // Lấy absolute expires tại
    public Instant getAbsoluteExpiresAt() { return absoluteExpiresAt; }
    // Kiểm tra xem có phải đã khóa
    public boolean isLocked() { return locked; }
    // Kiểm tra xem có phải absolute hạn sử dụng đang chờ
    public boolean isAbsoluteExpiryPending() { return absoluteExpiryPending; }
}
