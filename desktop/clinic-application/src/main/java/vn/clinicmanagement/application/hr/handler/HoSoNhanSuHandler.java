package vn.clinicmanagement.application.hr.handler;

import java.util.List;
import java.util.Objects;
import vn.clinicmanagement.application.hr.interfaces.INhanSuHoSoRepository;
import vn.clinicmanagement.application.hr.interfaces.INhanSuHoSoRepository.DepartmentOption;
import vn.clinicmanagement.application.hr.interfaces.INhanSuHoSoRepository.EmployeeDetail;
import vn.clinicmanagement.application.hr.interfaces.INhanSuHoSoRepository.EmployeeRow;
import vn.clinicmanagement.application.hr.interfaces.INhanSuHoSoRepository.PositionOption;
import vn.clinicmanagement.application.hr.interfaces.INhanSuHoSoRepository.RoleOption;

// Dieu phoi ho so nhan su voi nguon du lieu hien tai
public final class HoSoNhanSuHandler extends vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen {
    private void read() {
        if (duLieu instanceof vn.clinicmanagement.application.hr.interfaces.INhanSuCaNhanRepository
                && phamViDuLieu(nguCanhHienTai(), "NHAN_SU",
                        vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM_DU_LIEU_CA_NHAN).isPresent()) return;
        yeuCauQuyen("NHAN_SU", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM);
    }
    private void employee(int id) {
        var auth = nguCanhHienTai();
        if (duLieu instanceof vn.clinicmanagement.application.hr.interfaces.INhanSuCaNhanRepository) {
            if (auth == null || auth.idNhanVien() != id) throw new SecurityException("Hồ sơ ngoài phạm vi cá nhân.");
            return;
        }
        if (auth == null || !duLieu.isNhanVienTrongCoSo(id, auth.idCoSo()))
            throw new SecurityException("Nhân viên ngoài phạm vi cơ sở.");
    }
    private void write(int actor) {
        yeuCauQuyen("NHAN_SU", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.SUA, actor);
    }

    private final INhanSuHoSoRepository duLieu;

    public HoSoNhanSuHandler(INhanSuHoSoRepository duLieu) {
        this.duLieu = Objects.requireNonNull(duLieu, "duLieu");
    }

    public int createChiTietHoSoNhanVien(EmployeeDetail chiTietHoSo, char[] matKhau, int maCoSo, int maNguoiThucHien) {
        yeuCauQuyen("NHAN_SU", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.TAO, maNguoiThucHien);
        if (maCoSo != nguCanhHienTai().idCoSo()) throw new SecurityException("Cơ sở ngoài phạm vi phiên.");
        if (chiTietHoSo != null && !chiTietHoSo.dsIdVaiTro().isEmpty()) {
            yeuCauQuyen("HE_THONG", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.QUAN_LY_PHAN_QUYEN, maNguoiThucHien);
        }
        return duLieu.createChiTietHoSoNhanVien(chiTietHoSo, matKhau, maCoSo, maNguoiThucHien);
    }

    public EmployeeDetail getChiTietHoSoNhanVien(int maNhanVien) {
        read();
        employee(maNhanVien);
        return duLieu.getChiTietHoSoNhanVien(maNhanVien);
    }

    public List<PositionOption> getDanhSachChucVu() {
        read();
        return duLieu.getDanhSachChucVu();
    }

    public List<DepartmentOption> getDanhSachKhoaPhong(int maCoSo) {
        read();
        if (maCoSo != nguCanhHienTai().idCoSo()) throw new SecurityException("Cơ sở ngoài phạm vi phiên.");
        return duLieu.getDanhSachKhoaPhong(maCoSo);
    }

    public List<EmployeeRow> getDanhSachNhanVien(int maCoSo) {
        read();
        if (maCoSo != nguCanhHienTai().idCoSo()) throw new SecurityException("Cơ sở ngoài phạm vi phiên.");
        return duLieu.getDanhSachNhanVien(maCoSo);
    }

    public List<RoleOption> getDanhSachVaiTro() {
        read();
        return duLieu.getDanhSachVaiTro();
    }

    public void resetMatKhauNhanVien(int maNhanVien, char[] matKhauMoi, int maNguoiThucHien) {
        write(maNguoiThucHien);
        employee(maNhanVien);
        duLieu.resetMatKhauNhanVien(maNhanVien, matKhauMoi, maNguoiThucHien);
    }

    public void saveChiTietHoSoNhanVien(EmployeeDetail chiTietHoSo, char[] matKhauMoi, int maCoSo, int maNguoiThucHien) {
        write(maNguoiThucHien);
        if (chiTietHoSo == null) throw new SecurityException("Thiếu hồ sơ nhân viên.");
        employee(chiTietHoSo.id());
        if (maCoSo != nguCanhHienTai().idCoSo()) throw new SecurityException("Cơ sở ngoài phạm vi phiên.");
        var cu = duLieu.getChiTietHoSoNhanVien(chiTietHoSo.id());
        if (cu == null) throw new SecurityException("Không tìm thấy hồ sơ.");
        boolean doiVaiTro = !new java.util.HashSet<>(cu.dsIdVaiTro()).equals(new java.util.HashSet<>(chiTietHoSo.dsIdVaiTro()));
        if (doiVaiTro) {
            yeuCauQuyen("HE_THONG", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.QUAN_LY_PHAN_QUYEN, maNguoiThucHien);
        }
        duLieu.saveHoSoCoKiemTraVaiTro(chiTietHoSo, matKhauMoi, maCoSo, maNguoiThucHien, doiVaiTro);
    }
}
