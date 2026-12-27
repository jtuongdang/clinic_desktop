package vn.clinicmanagement.application.audit.get;

import vn.clinicmanagement.application.audit.support.BiMatChe;

import java.time.LocalDateTime;

/** Du lieu nhat ky kiem toan tra ve cho ung dung. */
public class KiemToanNhatKyDTO {
    // Ma dinh danh ban ghi nhat ky.
    private final Long id;
    // Ten hoac ma nguoi thuc hien.
    private final String nguoiThucHienThanhVien;
    // Vai tro cua nguoi thuc hien.
    private final String vaiTroNguoiThucHien;
    // Loai tai nguyen duoc tac dong.
    private final String loaiTaiNguyenThanhVien;
    // Ma hanh dong duoc ghi nhan.
    private final String maHanhDong;
    // Ma ban ghi tai nguyen.
    private final String maTaiNguyenThanhVien;
    // Noi dung chi tiet cua hanh dong.
    private final String cacChiTietThanhVien;
    // Dia chi mang cua nguoi thuc hien.
    private final String diaChiIp;
    // Thoi diem ghi nhan hanh dong.
    private final LocalDateTime dauThoiGian;
    // Ma lien ket cac su kien cung mot luong xu ly.
    private final String maLienKetThanhVien;

    // Tao DTO day du tu thong tin nhat ky.
    public KiemToanNhatKyDTO(Long id, String actor, String actorRole, String resourceType,
                       String actionCode, String resourceId, String details,
                       String ipAddress, LocalDateTime timestamp, String correlationId) {
        this.id = id;
        this.nguoiThucHienThanhVien = actor;
        this.vaiTroNguoiThucHien = actorRole;
        this.loaiTaiNguyenThanhVien = resourceType;
        this.maHanhDong = actionCode;
        this.maTaiNguyenThanhVien = resourceId;
        this.cacChiTietThanhVien = details;
        this.diaChiIp = ipAddress;
        this.dauThoiGian = timestamp != null ? timestamp : LocalDateTime.now();
        this.maLienKetThanhVien = correlationId;
    }

    // Tao DTO day du voi ma dinh danh dang so nguyen.
    public KiemToanNhatKyDTO(int id, String actor, String actorRole, String resourceType,
                       String actionCode, String resourceId, String details,
                       String ipAddress, LocalDateTime timestamp, String correlationId) {
        this((long) id, actor, actorRole, resourceType, actionCode, resourceId, details, ipAddress, timestamp, correlationId);
    }

    // Tao DTO rut gon khong co vai tro va ma tai nguyen.
    public KiemToanNhatKyDTO(Long id, String actor, String resourceType, String actionCode,
                       String details, LocalDateTime timestamp) {
        this(id, actor, null, resourceType, actionCode, null, details, null, timestamp, null);
    }

    // Tao DTO rut gon voi ma dinh danh dang so nguyen.
    public KiemToanNhatKyDTO(int id, String actor, String resourceType, String actionCode,
                       String details, LocalDateTime timestamp) {
        this((long) id, actor, null, resourceType, actionCode, null, details, null, timestamp, null);
    }

    // Tao ban sao da che cac gia tri nhay cam trong chi tiet.
    public KiemToanNhatKyDTO withMaskedSecrets() {
        return new KiemToanNhatKyDTO(
                id,
                nguoiThucHienThanhVien,
                vaiTroNguoiThucHien,
                loaiTaiNguyenThanhVien,
                maHanhDong,
                maTaiNguyenThanhVien,
                BiMatChe.mask(cacChiTietThanhVien),
                diaChiIp,
                dauThoiGian,
                maLienKetThanhVien
        );
    }

    // Lay ma dinh danh ban ghi.
    public Long getId() { return id; }
    // Lay ma dinh danh theo kieu truy cap ngan.
    public Long id() { return id; }

    // Lay nguoi thuc hien.
    public String getActor() { return nguoiThucHienThanhVien; }
    // Lay nguoi thuc hien theo kieu truy cap ngan.
    public String actor() { return nguoiThucHienThanhVien; }

    // Lay vai tro nguoi thuc hien.
    public String getActorRole() { return vaiTroNguoiThucHien; }
    // Lay vai tro theo kieu truy cap ngan.
    public String actorRole() { return vaiTroNguoiThucHien; }

    // Lay loai tai nguyen.
    public String getResourceType() { return loaiTaiNguyenThanhVien; }
    // Lay loai tai nguyen theo kieu truy cap ngan.
    public String resourceType() { return loaiTaiNguyenThanhVien; }

    // Lay ma hanh dong.
    public String getActionCode() { return maHanhDong; }
    // Lay ma hanh dong theo kieu truy cap ngan.
    public String actionCode() { return maHanhDong; }

    // Lay ma tai nguyen.
    public String getResourceId() { return maTaiNguyenThanhVien; }
    // Lay ma tai nguyen theo kieu truy cap ngan.
    public String resourceId() { return maTaiNguyenThanhVien; }

    // Lay chi tiet hanh dong.
    public String getDetails() { return cacChiTietThanhVien; }
    // Lay chi tiet theo kieu truy cap ngan.
    public String details() { return cacChiTietThanhVien; }

    // Lay dia chi mang.
    public String getIpAddress() { return diaChiIp; }
    // Lay dia chi mang theo kieu truy cap ngan.
    public String ipAddress() { return diaChiIp; }

    // Lay thoi diem ghi nhan.
    public LocalDateTime getTimestamp() { return dauThoiGian; }
    // Lay thoi diem theo kieu truy cap ngan.
    public LocalDateTime timestamp() { return dauThoiGian; }
    // Lay thoi diem bang ten tieng Viet.
    public LocalDateTime getThoiGian() { return dauThoiGian; }
    // Lay thoi diem bang ten tieng Viet ngan.
    public LocalDateTime thoiGian() { return dauThoiGian; }

    // Lay ma lien ket su kien.
    public String getCorrelationId() { return maLienKetThanhVien; }
    // Lay ma lien ket theo kieu truy cap ngan.
    public String correlationId() { return maLienKetThanhVien; }
}
