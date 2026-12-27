package vn.clinicmanagement.application.audit.get;

import vn.clinicmanagement.application.common.interfaces.IQuery;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Truy vấn tra cứu nhật ký kiểm toán (AUD-01).
 * Hỗ trợ lọc theo actor, resourceType, actionCode, khoảng thời gian và phân trang.
 * Yêu cầu thẩm quyền ADMIN hoặc AUDITOR.
 */
public class GetKiemToanNhatKyQuery implements IQuery<List<KiemToanNhatKyDTO>> {
    private PhanQuyenNguCanh nguCanhPhanQuyen;
    public PhanQuyenNguCanh nguCanhPhanQuyen() { return nguCanhPhanQuyen; }

    public GetKiemToanNhatKyQuery(PhanQuyenNguCanh context, String actor, String resourceType,
            String actionCode, LocalDateTime fromTime, LocalDateTime toTime, int page, int pageSize) {
        this(context == null ? null : context.maVaiTro(), actor, resourceType, actionCode, fromTime, toTime, page, pageSize);
        this.nguCanhPhanQuyen = context;
    }
    // Vai tro cua nguoi gui truy van.
    private final String hienTaiVaiTroNguoiDung;
    // Bo loc theo nguoi thuc hien.
    private final String nguoiThucHienThanhVien;
    // Bo loc theo loai tai nguyen.
    private final String loaiTaiNguyenThanhVien;
    // Bo loc theo ma hanh dong.
    private final String maHanhDong;
    // Moc thoi gian bat dau loc.
    private final LocalDateTime tuThoiGianThanhVien;
    // Moc thoi gian ket thuc loc.
    private final LocalDateTime toThoiGian;
    // Vi tri trang can lay.
    private final int tuoiBenhNhanThanhVien;
    // So ban ghi tren moi trang.
    private final int kichThuocTrang;

    // Tao truy van voi bo loc va thong tin phan trang.
    public GetKiemToanNhatKyQuery(String currentUserRole, String actor, String resourceType,
                             String actionCode, LocalDateTime fromTime, LocalDateTime toTime,
                             int page, int pageSize) {
        this.hienTaiVaiTroNguoiDung = currentUserRole;
        this.nguoiThucHienThanhVien = actor;
        this.loaiTaiNguyenThanhVien = resourceType;
        this.maHanhDong = actionCode;
        this.tuThoiGianThanhVien = fromTime;
        this.toThoiGian = toTime;
        this.tuoiBenhNhanThanhVien = Math.max(page, 0);
        this.kichThuocTrang = pageSize > 0 ? pageSize : 50;
    }

    // Tao truy van voi phan trang mac dinh.
    public GetKiemToanNhatKyQuery(String currentUserRole, String actor, String resourceType,
                             String actionCode, LocalDateTime fromTime, LocalDateTime toTime) {
        this(currentUserRole, actor, resourceType, actionCode, fromTime, toTime, 0, 50);
    }

    // Tao truy van chi voi vai tro nguoi dung.
    public GetKiemToanNhatKyQuery(String currentUserRole) {
        this(currentUserRole, null, null, null, null, null, 0, 50);
    }

    // Tao truy van loc voi vai tro quan tri mac dinh.
    public GetKiemToanNhatKyQuery(String actor, String resourceType, String actionCode,
                             LocalDateTime fromTime, LocalDateTime toTime) {
        this("ADMIN", actor, resourceType, actionCode, fromTime, toTime, 0, 50);
    }

    // Lay vai tro nguoi gui truy van.
    public String getCurrentUserRole() { return hienTaiVaiTroNguoiDung; }
    // Lay vai tro theo cach goi ngan.
    public String currentUserRole() { return hienTaiVaiTroNguoiDung; }
    // Lay vai tro nguoi thuc hien theo ten thay the.
    public String getActorRole() { return hienTaiVaiTroNguoiDung; }
    // Lay vai tro nguoi thuc hien theo ten thay the ngan.
    public String actorRole() { return hienTaiVaiTroNguoiDung; }
    // Lay vai tro nguoi goi theo ten thay the.
    public String getCallerRole() { return hienTaiVaiTroNguoiDung; }
    // Lay vai tro nguoi goi theo ten thay the ngan.
    public String callerRole() { return hienTaiVaiTroNguoiDung; }
    // Lay vai tro theo ten tong quat.
    public String getRole() { return hienTaiVaiTroNguoiDung; }
    // Lay vai tro theo ten tong quat ngan.
    public String role() { return hienTaiVaiTroNguoiDung; }

    // Lay bo loc nguoi thuc hien.
    public String getActor() { return nguoiThucHienThanhVien; }
    // Lay bo loc nguoi thuc hien theo cach goi ngan.
    public String actor() { return nguoiThucHienThanhVien; }

    // Lay bo loc loai tai nguyen.
    public String getResourceType() { return loaiTaiNguyenThanhVien; }
    // Lay loai tai nguyen theo cach goi ngan.
    public String resourceType() { return loaiTaiNguyenThanhVien; }

    // Lay bo loc ma hanh dong.
    public String getActionCode() { return maHanhDong; }
    // Lay ma hanh dong theo cach goi ngan.
    public String actionCode() { return maHanhDong; }

    // Lay thoi diem bat dau loc.
    public LocalDateTime getFromTime() { return tuThoiGianThanhVien; }
    // Lay moc bat dau theo cach goi ngan.
    public LocalDateTime fromTime() { return tuThoiGianThanhVien; }
    // Lay moc bat dau theo ten ngay.
    public LocalDateTime getFromDate() { return tuThoiGianThanhVien; }
    // Lay moc bat dau ngay theo cach goi ngan.
    public LocalDateTime fromDate() { return tuThoiGianThanhVien; }
    // Lay moc bat dau bang ten tieng Viet.
    public LocalDateTime getTuNgay() { return tuThoiGianThanhVien; }
    // Lay moc bat dau tieng Viet theo cach goi ngan.
    public LocalDateTime tuNgay() { return tuThoiGianThanhVien; }

    // Lay thoi diem ket thuc loc.
    public LocalDateTime getToTime() { return toThoiGian; }
    // Lay moc ket thuc theo cach goi ngan.
    public LocalDateTime toTime() { return toThoiGian; }
    // Lay moc ket thuc theo ten ngay.
    public LocalDateTime getToDate() { return toThoiGian; }
    // Lay moc ket thuc ngay theo cach goi ngan.
    public LocalDateTime toDate() { return toThoiGian; }
    // Lay moc ket thuc bang ten tieng Viet.
    public LocalDateTime getDenNgay() { return toThoiGian; }
    // Lay moc ket thuc tieng Viet theo cach goi ngan.
    public LocalDateTime denNgay() { return toThoiGian; }

    // Lay so trang hien tai.
    public int getPage() { return tuoiBenhNhanThanhVien; }
    // Lay so trang theo cach goi ngan.
    public int page() { return tuoiBenhNhanThanhVien; }

    // Lay so dong moi trang.
    public int getPageSize() { return kichThuocTrang; }
    // Lay kich thuoc trang theo cach goi ngan.
    public int pageSize() { return kichThuocTrang; }
}
