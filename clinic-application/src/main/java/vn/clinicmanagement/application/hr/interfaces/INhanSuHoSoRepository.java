package vn.clinicmanagement.application.hr.interfaces;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Cổng đọc/ghi hồ sơ nhân viên, danh mục chức vụ, vai trò và khoa phòng. */
public interface INhanSuHoSoRepository extends INhanSuPhamViRepository {

    record EmployeeRow(
            int id,
            String maNhanVien,
            String hoTen,
            String tenTaiKhoan,
            String soDienThoai,
            String thuDienTu,
            String tenChucVu,
            String cacVaiTro,
            String khoa,
            boolean dangHoatDong
    ) {}

    record RoleOption(int id, String ma, String ten) {
        @Override
        public String toString() {
            return ma + " - " + ten;
        }
    }

    record PositionOption(int id, String ten) {
        @Override
        public String toString() {
            return ten;
        }
    }

    record DepartmentOption(int id, String ten) {
        @Override
        public String toString() {
            return ten;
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
        public static final ProfileExtra RONG = new ProfileExtra(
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
            String thuDienTu,
            String diaChi,
            String gioiTinh,
            LocalDate ngaySinh,
            Integer maChucVu,
            String tenTaiKhoan,
            String chungChiHanhNghe,
            LocalDate ngayVaoLam,
            BigDecimal luongCoBan,
            BigDecimal heSoLuong,
            BigDecimal phuCap,
            boolean hoatDong,
            List<Integer> dsIdVaiTro,
            List<Integer> dsIdKhoa,
            LocalDate ngayNghiViec,
            String lyDoNghiViec,
            LocalDateTime dangNhapCuoi,
            ProfileExtra boSung
    ) {
        public EmployeeDetail {
            dsIdVaiTro = dsIdVaiTro != null ? List.copyOf(dsIdVaiTro) : List.of();
            dsIdKhoa = dsIdKhoa != null ? List.copyOf(dsIdKhoa) : List.of();
            boSung = boSung != null ? boSung : ProfileExtra.RONG;
        }

        public EmployeeDetail(
                int id, String maNhanVien, String ho, String ten, String soDienThoai, String email,
                String diaChi, String gioiTinh, LocalDate ngaySinh, Integer maChucVu, String username,
                String chungChiHanhNghe, LocalDate ngayVaoLam, BigDecimal luongCoBan, BigDecimal heSoLuong,
                BigDecimal phuCap, boolean hoatDong, List<Integer> roleIds, List<Integer> departmentIds,
                LocalDate ngayNghiViec, String lyDoNghiViec, LocalDateTime dangNhapCuoi) {
            this(id, maNhanVien, ho, ten, soDienThoai, email, diaChi, gioiTinh, ngaySinh, maChucVu, username,
                    chungChiHanhNghe, ngayVaoLam, luongCoBan, heSoLuong, phuCap, hoatDong, roleIds, departmentIds,
                    ngayNghiViec, lyDoNghiViec, dangNhapCuoi, ProfileExtra.RONG);
        }

        public EmployeeDetail(
                int id, String maNhanVien, String ho, String ten, String soDienThoai, String email,
                String diaChi, String gioiTinh, LocalDate ngaySinh, Integer maChucVu, String username,
                String chungChiHanhNghe, LocalDate ngayVaoLam, BigDecimal luongCoBan, BigDecimal heSoLuong,
                BigDecimal phuCap, boolean hoatDong, List<Integer> roleIds, List<Integer> departmentIds) {
            this(id, maNhanVien, ho, ten, soDienThoai, email, diaChi, gioiTinh, ngaySinh, maChucVu, username,
                    chungChiHanhNghe, ngayVaoLam, luongCoBan, heSoLuong, phuCap, hoatDong, roleIds, departmentIds,
                    null, "", null, ProfileExtra.RONG);
        }
    }

    List<EmployeeRow> getDanhSachNhanVien(int facilityId);

    List<RoleOption> getDanhSachVaiTro();

    List<PositionOption> getDanhSachChucVu();

    default EmployeeDetail getChiTietHoSoNhanVien(int employeeId) { return null; }

    default List<DepartmentOption> getDanhSachKhoaPhong(int facilityId) { return List.of(); }

    default void saveChiTietHoSoNhanVien(EmployeeDetail detail, char[] newPassword, int actorId) {}

    default void saveChiTietHoSoNhanVien(EmployeeDetail detail, char[] newPassword, int facilityId, int actorId) {
        saveChiTietHoSoNhanVien(detail, newPassword, actorId);
    }

    default void saveHoSoCoKiemTraVaiTro(EmployeeDetail detail, char[] password, int facilityId,
                                         int actorId, boolean allowRoleChanges) {
        saveChiTietHoSoNhanVien(detail, password, facilityId, actorId);
    }

    default int createChiTietHoSoNhanVien(EmployeeDetail detail, char[] password, int facilityId, int actorId) { return 0; }

    default void resetMatKhauNhanVien(int employeeId, char[] newPassword, int actorId) {}
}
