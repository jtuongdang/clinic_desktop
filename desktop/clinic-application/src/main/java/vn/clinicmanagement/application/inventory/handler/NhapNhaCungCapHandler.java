package vn.clinicmanagement.application.inventory.handler;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.inventory.interfaces.IPhieuNhapNhaCungCapRepository;
import vn.clinicmanagement.application.inventory.interfaces.IPhieuNhapNhaCungCapRepository.DraftReceipt;
import vn.clinicmanagement.application.inventory.interfaces.IPhieuNhapNhaCungCapRepository.DrugOption;
import vn.clinicmanagement.application.inventory.interfaces.IPhieuNhapNhaCungCapRepository.Supplier;
import vn.clinicmanagement.application.inventory.interfaces.IPhieuNhapNhaCungCapRepository.SupplierPayment;
import vn.clinicmanagement.application.inventory.interfaces.IPhieuNhapNhaCungCapRepository.Warehouse;

// Dieu phoi nhap nha cung cap voi nguon du lieu hien tai
public final class NhapNhaCungCapHandler {
    private final IPhieuNhapNhaCungCapRepository duLieu;

    public NhapNhaCungCapHandler(IPhieuNhapNhaCungCapRepository duLieu) {
        this.duLieu = Objects.requireNonNull(duLieu, "duLieu");
    }

    public KetQua<SupplierPayment> addThanhToanNhaCungCap(String maPhieuNhap,
             String loaiThanhToan,
             BigDecimal soTien,
             String ghiChu,
             PhanQuyenNguCanh nguCanhPhanQuyen) {
        return duLieu.addThanhToanNhaCungCap(maPhieuNhap, loaiThanhToan, soTien, ghiChu, nguCanhPhanQuyen);
    }

    public KetQua<Void> cancelThanhToanNhaCungCap(int maThanhToan, PhanQuyenNguCanh nguCanhPhanQuyen) {
        return duLieu.cancelThanhToanNhaCungCap(maThanhToan, nguCanhPhanQuyen);
    }

    public List<Warehouse> getDanhSachKho(PhanQuyenNguCanh nguCanhPhanQuyen) {
        return duLieu.getDanhSachKho(nguCanhPhanQuyen);
    }

    public List<SupplierPayment> getDanhSachKhoanThanhToan(String maPhieuNhap, PhanQuyenNguCanh nguCanhPhanQuyen) {
        return duLieu.getDanhSachKhoanThanhToan(maPhieuNhap, nguCanhPhanQuyen);
    }

    public List<Supplier> getDanhSachNhaCungCap(PhanQuyenNguCanh nguCanhPhanQuyen) {
        return duLieu.getDanhSachNhaCungCap(nguCanhPhanQuyen);
    }

    public List<DrugOption> getDanhSachThuoc(PhanQuyenNguCanh nguCanhPhanQuyen) {
        return duLieu.getDanhSachThuoc(nguCanhPhanQuyen);
    }



    public KetQua<Supplier> saveNhaCungCap(Supplier nhaCungCap, PhanQuyenNguCanh nguCanhPhanQuyen) {
        return duLieu.saveNhaCungCap(nhaCungCap, nguCanhPhanQuyen);
    }

    public KetQua<String> savePhieuNhapNhaCungCap(DraftReceipt phieuNhap, PhanQuyenNguCanh nguCanhPhanQuyen) {
        return duLieu.savePhieuNhapNhaCungCap(phieuNhap, nguCanhPhanQuyen);
    }
}
