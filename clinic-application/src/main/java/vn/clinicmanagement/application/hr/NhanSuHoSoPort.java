package vn.clinicmanagement.application.hr;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Cổng đọc/ghi hồ sơ nhân viên, danh mục chức vụ, vai trò và khoa phòng. */
public interface NhanSuHoSoPort {

    record EmployeeRow(
            int id,
            String maNhanVien,
            String fullName,
            String username,
            String phone,
            String email,
            String positionName,
            String roles,
            String departments,
            boolean active
    ) {}

    record RoleOption(int id, String code, String name) {
        @Override
        public String toString() {
            return code + " - " + name;
        }
    }

    record PositionOption(int id, String name) {
        @Override
        public String toString() {
            return name;
        }
    }

    record DepartmentOption(int id, String name) {
        @Override
        public String toString() {
            return name;
        }
    }

    record ProfileExtra(
            String soCccd,
            LocalDate ngayCapCccd,
            String noiCapCccd,
            String lienHeKhanCap,
            String trinhDoChuyenMon,
            String chuyenKhoa,
            LocalDate ngayCapCchn,
            LocalDate ngayHetHanCchn,
            String loaiHopDong,
            LocalDate ngayHetHanHopDong,
            String soTaiKhoanNganHang,
            String tenNganHang,
            String maSoThueCaNhan,
            String soSoBhxh
    ) {
        public static final ProfileExtra EMPTY = new ProfileExtra(
                "", null, "", "", "", "", null, null, "", null, "", "", "", "");

        public ProfileExtra {
            soCccd = soCccd != null ? soCccd : "";
            noiCapCccd = noiCapCccd != null ? noiCapCccd : "";
            lienHeKhanCap = lienHeKhanCap != null ? lienHeKhanCap : "";
            trinhDoChuyenMon = trinhDoChuyenMon != null ? trinhDoChuyenMon : "";
            chuyenKhoa = chuyenKhoa != null ? chuyenKhoa : "";
            loaiHopDong = loaiHopDong != null ? loaiHopDong : "";
            soTaiKhoanNganHang = soTaiKhoanNganHang != null ? soTaiKhoanNganHang : "";
            tenNganHang = tenNganHang != null ? tenNganHang : "";
            maSoThueCaNhan = maSoThueCaNhan != null ? maSoThueCaNhan : "";
            soSoBhxh = soSoBhxh != null ? soSoBhxh : "";
        }
    }

    record EmployeeDetail(
            int id,
            String maNhanVien,
            String ho,
            String ten,
            String soDienThoai,
            String email,
            String diaChi,
            String gioiTinh,
            LocalDate ngaySinh,
            Integer maChucVu,
            String username,
            String chungChiHanhNghe,
            LocalDate ngayVaoLam,
            BigDecimal luongCoBan,
            BigDecimal heSoLuong,
            BigDecimal phuCap,
            boolean hoatDong,
            List<Integer> roleIds,
            List<Integer> departmentIds,
            LocalDate ngayNghiViec,
            String lyDoNghiViec,
            LocalDateTime dangNhapCuoi,
            ProfileExtra extra
    ) {
        public EmployeeDetail {
            roleIds = roleIds != null ? List.copyOf(roleIds) : List.of();
            departmentIds = departmentIds != null ? List.copyOf(departmentIds) : List.of();
            extra = extra != null ? extra : ProfileExtra.EMPTY;
        }

        public EmployeeDetail(
                int id, String maNhanVien, String ho, String ten, String soDienThoai, String email,
                String diaChi, String gioiTinh, LocalDate ngaySinh, Integer maChucVu, String username,
                String chungChiHanhNghe, LocalDate ngayVaoLam, BigDecimal luongCoBan, BigDecimal heSoLuong,
                BigDecimal phuCap, boolean hoatDong, List<Integer> roleIds, List<Integer> departmentIds,
                LocalDate ngayNghiViec, String lyDoNghiViec, LocalDateTime dangNhapCuoi) {
            this(id, maNhanVien, ho, ten, soDienThoai, email, diaChi, gioiTinh, ngaySinh, maChucVu, username,
                    chungChiHanhNghe, ngayVaoLam, luongCoBan, heSoLuong, phuCap, hoatDong, roleIds, departmentIds,
                    ngayNghiViec, lyDoNghiViec, dangNhapCuoi, ProfileExtra.EMPTY);
        }

        public EmployeeDetail(
                int id, String maNhanVien, String ho, String ten, String soDienThoai, String email,
                String diaChi, String gioiTinh, LocalDate ngaySinh, Integer maChucVu, String username,
                String chungChiHanhNghe, LocalDate ngayVaoLam, BigDecimal luongCoBan, BigDecimal heSoLuong,
                BigDecimal phuCap, boolean hoatDong, List<Integer> roleIds, List<Integer> departmentIds) {
            this(id, maNhanVien, ho, ten, soDienThoai, email, diaChi, gioiTinh, ngaySinh, maChucVu, username,
                    chungChiHanhNghe, ngayVaoLam, luongCoBan, heSoLuong, phuCap, hoatDong, roleIds, departmentIds,
                    null, "", null, ProfileExtra.EMPTY);
        }
    }

    List<EmployeeRow> listEmployees(int facilityId);

    List<RoleOption> listRoles();

    List<PositionOption> listPositions();

    default EmployeeDetail getEmployeeDetail(int employeeId) { return null; }

    default List<DepartmentOption> listDepartments(int facilityId) { return List.of(); }

    default void saveEmployeeDetail(EmployeeDetail detail, char[] newPassword, int actorId) {}

    default void saveEmployeeDetail(EmployeeDetail detail, char[] newPassword, int facilityId, int actorId) {
        saveEmployeeDetail(detail, newPassword, actorId);
    }

    default int createEmployeeDetail(EmployeeDetail detail, char[] password, int facilityId, int actorId) { return 0; }

    default void resetEmployeePassword(int employeeId, char[] newPassword, int actorId) {}
}
