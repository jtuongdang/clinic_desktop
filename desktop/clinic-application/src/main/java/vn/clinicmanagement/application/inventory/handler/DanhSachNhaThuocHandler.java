package vn.clinicmanagement.application.inventory.handler;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocDanhSachRepository;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocDanhSachRepository.Bang;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocDanhSachRepository.DanhSach;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocDanhSachRepository.DonThuocChoCap;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocDanhSachRepository.NgayLoc;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocDanhSachRepository.Phieu;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocDanhSachRepository.PhieuChiTietDayDu;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocDanhSachRepository.TheKhoDong;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocDanhSachRepository.Thuoc;

// Dieu phoi danh sach nha thuoc voi nguon du lieu hien tai
public final class DanhSachNhaThuocHandler extends vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen {
    private final INhaThuocDanhSachRepository duLieu;

    public DanhSachNhaThuocHandler(INhaThuocDanhSachRepository duLieu) {
        this.duLieu = Objects.requireNonNull(duLieu, "duLieu");
    }

    public Optional<PhieuChiTietDayDu> getChiTietDayDuPhieu(String loaiPhieu, int maPhieu, int maCoSo) {
        var c = xemKho(maCoSo);
        var kho = duLieu.getKhoCuaPhieu(loaiPhieu, maPhieu, maCoSo);
        if (kho.isEmpty() || (!coQuyenXemToanCoSo(c, "KHO")
                && !khoTrongPhamVi(c, kho.getAsInt(), "KHO", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM))) return Optional.empty();
        return duLieu.getChiTietDayDuPhieu(loaiPhieu, maPhieu, maCoSo);
    }

    public List<Thuoc> getDanhMucThuoc(int maCoSo, Integer maKho) {
        var c = xemKho(maCoSo);
        if (maKho != null) { kiemTraKho(c, maKho); return duLieu.getDanhMucThuoc(maCoSo, maKho); }
        return cacKhoTrongPhamVi(c, "KHO", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM).stream()
                .flatMap(k -> duLieu.getDanhMucThuoc(maCoSo, k).stream()).toList();
    }

    public List<DonThuocChoCap> getDanhSachDonThuoc(int maCoSo, LocalDateTime tuNgay, LocalDateTime denNgay, NgayLoc truongNgayLoc) {
        var c = nguCanhHienTai();
        if (c == null || c.idCoSo() != maCoSo
                || phamViDuLieu(c, "DON_THUOC", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM).isEmpty()
                || !java.util.Set.of("ADMIN", "PHARMACIST").contains(c.maVaiTro())) {
            throw new SecurityException("Không có quyền xem hàng đợi cấp thuốc.");
        }
        return duLieu.getDanhSachDonThuoc(maCoSo, tuNgay, denNgay, truongNgayLoc);
    }

    public Bang getDanhSachGiaoDichThuocVatTu(DanhSach loai, int maCoSo, Integer maKho, LocalDateTime tuNgay, LocalDateTime denNgay) {
        var c = xemKho(maCoSo);
        if (maKho != null) { kiemTraKho(c, maKho); return duLieu.getDanhSachGiaoDichThuocVatTu(loai, maCoSo, maKho, tuNgay, denNgay); }
        if (loai == DanhSach.PHIEU_XUAT_LE && coQuyenXemToanCoSo(c, "KHO")) {
            return duLieu.getDanhSachGiaoDichThuocVatTu(loai, maCoSo, null, tuNgay, denNgay);
        }
        var tables = cacKhoTrongPhamVi(c, "KHO", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM).stream()
                .map(k -> duLieu.getDanhSachGiaoDichThuocVatTu(loai, maCoSo, k, tuNgay, denNgay)).toList();
        if (tables.isEmpty()) return new Bang(List.of(), List.of());
        return new Bang(tables.get(0).cacCot(), tables.stream().flatMap(t -> t.cacDong().stream()).toList());
    }

    public List<Phieu> getDanhSachPhieu(int maCoSo, LocalDateTime tuNgay, LocalDateTime denNgay, NgayLoc truongNgayLoc) {
        var c = xemKho(maCoSo);
        var cacPhieu = duLieu.getDanhSachPhieu(maCoSo, tuNgay, denNgay, truongNgayLoc);
        if (coQuyenXemToanCoSo(c, "KHO")) return cacPhieu;
        return cacPhieu.stream()
                .filter(p -> khoTrongPhamVi(c, p.idKho(), "KHO", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM)).toList();
    }

    public Map<String,String> getDuLieuThuocDayDu(int maMatHang, int maCoSo) {
        var c = yeuCauQuyen("DANH_MUC", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM);
        if (c.idCoSo() != maCoSo) throw new SecurityException("Cơ sở ngoài phạm vi phiên.");
        return duLieu.getDuLieuThuocDayDu(maMatHang, maCoSo);
    }

    public List<TheKhoDong> getTheKho(int maMatHang, int maCoSo, Integer maKho) {
        var c = xemKho(maCoSo);
        if (maKho != null) { kiemTraKho(c, maKho); return duLieu.getTheKho(maMatHang, maCoSo, maKho); }
        return cacKhoTrongPhamVi(c, "KHO", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM).stream()
                .flatMap(k -> duLieu.getTheKho(maMatHang, maCoSo, k).stream()).toList();
    }

    public INhaThuocDanhSachRepository.TheKhoPhanTrang getTheKhoPhanTrang(int maMatHang, int maCoSo, Integer maKho, int pageIndex, int pageSize) {
        var c = xemKho(maCoSo);
        if (maKho != null) {
            kiemTraKho(c, maKho);
            return duLieu.getTheKhoPhanTrang(maMatHang, maCoSo, maKho, pageIndex, pageSize);
        }
        return duLieu.getTheKhoPhanTrang(maMatHang, maCoSo, null, pageIndex, pageSize);
    }

    public void updateTrangThaiThuoc(int maMatHang, boolean hoatDong, int maCoSo, int maNhanVien) {
        var c = yeuCauQuyen("DANH_MUC", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.SUA, maNhanVien);
        if (c.idCoSo() != maCoSo) throw new SecurityException("Cơ sở ngoài phạm vi phiên.");
        duLieu.updateTrangThaiThuoc(maMatHang, hoatDong, maCoSo, maNhanVien);
    }
    private vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh xemKho(int facility) {
        var c = nguCanhHienTai();
        if (c == null || c.idCoSo() != facility
                || phamViDuLieu(c, "KHO", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM).isEmpty()) {
            throw new SecurityException("Không có quyền xem kho tại cơ sở này.");
        }
        return c;
    }
    private boolean coQuyenXemToanCoSo(
            vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh c, String module) {
        return c != null && java.util.Set.of("ADMIN", "PHARMACIST").contains(c.maVaiTro())
                && phamViDuLieu(c, module, vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM).isPresent();
    }
    private void kiemTraKho(vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh c, int id) {
        if (!khoTrongPhamVi(c, id, "KHO", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM))
            throw new SecurityException("Kho ngoài phạm vi được giao.");
    }
}
