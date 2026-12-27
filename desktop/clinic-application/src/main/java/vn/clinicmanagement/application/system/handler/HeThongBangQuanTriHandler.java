package vn.clinicmanagement.application.system.handler;

import java.sql.SQLException;
import vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import java.util.List;
import java.util.Objects;

import vn.clinicmanagement.application.system.interfaces.IHeThongBangQuanTriRepository;
import vn.clinicmanagement.application.system.interfaces.IHeThongBangQuanTriRepository.DepartmentRecord;
import vn.clinicmanagement.application.system.interfaces.IHeThongBangQuanTriRepository.OptionItem;
import vn.clinicmanagement.application.system.interfaces.IHeThongBangQuanTriRepository.RoomRecord;
import vn.clinicmanagement.application.system.interfaces.IHeThongBangQuanTriRepository.WarehouseRecord;

public final class HeThongBangQuanTriHandler extends BoXuLyCoPhanQuyen {
    private final IHeThongBangQuanTriRepository duLieu;

    public HeThongBangQuanTriHandler(IHeThongBangQuanTriRepository duLieu) {
        this.duLieu = Objects.requireNonNull(duLieu, "duLieu");
    }

    // Cap nhat trang thai hoat dong kho
    public void updateTrangThaiHoatDongKho(int id, boolean hoatDong, Integer maNguoiThucHien) throws SQLException {
        var auth = yeuCauQuyen("HE_THONG", HanhDongQuyen.SUA, maNguoiThucHien);
        kiemTraKho(id, auth.idCoSo());
        duLieu.updateTrangThaiHoatDongKho(id, hoatDong, maNguoiThucHien);
    }

    // Cap nhat trang thai hoat dong khoa
    public void updateTrangThaiHoatDongKhoa(int id, boolean hoatDong, Integer maNguoiThucHien) throws SQLException {
        var auth = yeuCauQuyen("HE_THONG", HanhDongQuyen.SUA, maNguoiThucHien);
        kiemTraKhoa(id, auth.idCoSo());
        duLieu.updateTrangThaiHoatDongKhoa(id, hoatDong, maNguoiThucHien);
    }

    // Cap nhat trang thai hoat dong phong
    public void updateTrangThaiHoatDongPhong(int id, boolean hoatDong, Integer maNguoiThucHien) throws SQLException {
        var auth = yeuCauQuyen("HE_THONG", HanhDongQuyen.SUA, maNguoiThucHien);
        kiemTraPhong(id, auth.idCoSo());
        duLieu.updateTrangThaiHoatDongPhong(id, hoatDong, maNguoiThucHien);
    }

    // Lay danh muc
    public List<Object[]> getDanhMuc(String tenDanhMuc) throws SQLException {
        var auth = yeuCauQuyen("HE_THONG", HanhDongQuyen.XEM);
        var rows = duLieu.getDanhMuc(tenDanhMuc);
        if (!List.of("Danh Sách Cơ Sở Y Tế Phân Tán", "Danh Sách Khoa", "Danh Sách Phòng", "Danh Sách Phòng Lưu Thuốc").contains(tenDanhMuc)) return rows;
        var result = new java.util.ArrayList<Object[]>();
        for (Object[] row : rows) {
            if (row.length == 0) continue;
            int id;
            try { id = Integer.parseInt(String.valueOf(row[0])); } catch (NumberFormatException ex) { continue; }
            boolean allowed = switch (tenDanhMuc) {
                case "Danh Sách Cơ Sở Y Tế Phân Tán" -> id == auth.idCoSo();
                case "Danh Sách Khoa" -> { var k = duLieu.findKhoa(id); yield k != null && k.facilityId() == auth.idCoSo(); }
                case "Danh Sách Phòng Lưu Thuốc" -> { var k = duLieu.findKho(id); yield k != null && k.facilityId() == auth.idCoSo(); }
                default -> { var p = duLieu.findPhong(id); var k = p == null ? null : duLieu.findKhoa(p.departmentId()); yield k != null && k.facilityId() == auth.idCoSo(); }
            };
            if (allowed) result.add(row);
        }
        return List.copyOf(result);
    }

    // Lay danh sach co so
    public List<OptionItem> getDanhSachCoSo() throws SQLException {
        var auth = yeuCauQuyen("HE_THONG", HanhDongQuyen.XEM);
        return duLieu.getDanhSachCoSo().stream().filter(row -> row.id() == auth.idCoSo()).toList();
    }

    // Lay danh sach khoa
    public List<OptionItem> getDanhSachKhoa() throws SQLException {
        var auth = yeuCauQuyen("HE_THONG", HanhDongQuyen.XEM);
        var result = new java.util.ArrayList<OptionItem>();
        for (var row : duLieu.getDanhSachKhoa()) {
            var khoa = duLieu.findKhoa(row.id());
            if (khoa != null && khoa.facilityId() == auth.idCoSo()) result.add(row);
        }
        return List.copyOf(result);
    }

    // Lay danh sach nhan vien
    public List<OptionItem> getDanhSachNhanVien() throws SQLException {
        var auth = yeuCauQuyen("HE_THONG", HanhDongQuyen.XEM);
        return duLieu.getDanhSachNhanVienTrongCoSo(auth.idCoSo());
    }

    // Lay du lieu cham cong
    public List<Object[]> getDuLieuChamCong() {
        var auth = yeuCauQuyen("NHAN_SU", HanhDongQuyen.XEM);
        return duLieu.getDuLieuChamCongTrongPhamVi(auth.idCoSo(), khoaTheoPhamVi(auth, "NHAN_SU", HanhDongQuyen.XEM));
    }

    // Luu kho
    public int saveKho(Integer id,
             int maCoSo,
             String ten,
             String loai,
             Integer maNguoiPhuTrach,
             boolean hoatDong,
             Integer maNguoiThucHien) throws SQLException {
        var auth = yeuCauQuyen("HE_THONG", id == null ? HanhDongQuyen.TAO : HanhDongQuyen.SUA, maNguoiThucHien);
        if (id != null) kiemTraKho(id, auth.idCoSo());
        if (maCoSo != auth.idCoSo()) throw new SecurityException("Cơ sở ngoài phạm vi phiên.");
        return duLieu.saveKho(id, maCoSo, ten, loai, maNguoiPhuTrach, hoatDong, maNguoiThucHien);
    }

    // Luu khoa
    public int saveKhoa(Integer id, int maCoSo, String ten, String moTa, boolean hoatDong, Integer maNguoiThucHien) throws SQLException {
        var auth = yeuCauQuyen("HE_THONG", id == null ? HanhDongQuyen.TAO : HanhDongQuyen.SUA, maNguoiThucHien);
        if (id != null) kiemTraKhoa(id, auth.idCoSo());
        if (maCoSo != auth.idCoSo()) throw new SecurityException("Cơ sở ngoài phạm vi phiên.");
        return duLieu.saveKhoa(id, maCoSo, ten, moTa, hoatDong, maNguoiThucHien);
    }

    // Luu phong
    public int savePhong(Integer id, int maKhoa, String ten, String viTri, boolean hoatDong, Integer maNguoiThucHien) throws SQLException {
        var auth = yeuCauQuyen("HE_THONG", id == null ? HanhDongQuyen.TAO : HanhDongQuyen.SUA, maNguoiThucHien);
        if (id != null) kiemTraPhong(id, auth.idCoSo());
        kiemTraKhoa(maKhoa, auth.idCoSo());
        return duLieu.savePhong(id, maKhoa, ten, viTri, hoatDong, maNguoiThucHien);
    }

    // Tim kho
    public WarehouseRecord findKho(int id) throws SQLException {
        var auth = yeuCauQuyen("HE_THONG", HanhDongQuyen.XEM);
        kiemTraKho(id, auth.idCoSo());
        return duLieu.findKho(id);
    }

    // Tim khoa
    public DepartmentRecord findKhoa(int id) throws SQLException {
        var auth = yeuCauQuyen("HE_THONG", HanhDongQuyen.XEM);
        kiemTraKhoa(id, auth.idCoSo());
        return duLieu.findKhoa(id);
    }

    // Tim phong
    public RoomRecord findPhong(int id) throws SQLException {
        var auth = yeuCauQuyen("HE_THONG", HanhDongQuyen.XEM);
        kiemTraPhong(id, auth.idCoSo());
        return duLieu.findPhong(id);
    }


    private void kiemTraKho(int id, int facility) throws SQLException {
        var row = duLieu.findKho(id);
        if (row == null || row.facilityId() != facility) throw new SecurityException("Kho ngoài phạm vi phiên.");
    }
    private void kiemTraKhoa(int id, int facility) throws SQLException {
        var row = duLieu.findKhoa(id);
        if (row == null || row.facilityId() != facility) throw new SecurityException("Khoa ngoài phạm vi phiên.");
    }
    private void kiemTraPhong(int id, int facility) throws SQLException {
        var row = duLieu.findPhong(id);
        if (row == null) throw new SecurityException("Không tìm thấy phòng.");
        kiemTraKhoa(row.departmentId(), facility);
    }
}
