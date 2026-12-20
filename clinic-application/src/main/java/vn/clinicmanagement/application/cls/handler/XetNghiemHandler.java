package vn.clinicmanagement.application.cls.handler;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.cls.dto.PhieuXetNghiem;
import vn.clinicmanagement.application.cls.interfaces.IXetNghiemRepository;
import vn.clinicmanagement.application.cls.interfaces.IXetNghiemRepository.LichSuKetQuaDong;

public final class XetNghiemHandler extends vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen {
    private final IXetNghiemRepository duLieu;

    public XetNghiemHandler(IXetNghiemRepository duLieu) {
        this.duLieu = Objects.requireNonNull(duLieu, "duLieu");
    }

    // Mo lai ket qua xet nghiem
    public boolean reopenKetQuaXetNghiem(int maLuotKham, String maVach, int maChiDinh, PhanQuyenNguCanh nguCanhPhanQuyen) {
        return duLieu.reopenKetQuaXetNghiem(maLuotKham, maVach, maChiDinh, nguCanhPhanQuyen);
    }

    // Danh dau da lay mau
    public boolean markDaLayMau(int maLuotKham, String maVach, int maChiDinh, PhanQuyenNguCanh nguCanhPhanQuyen) {
        return duLieu.markDaLayMau(maLuotKham, maVach, maChiDinh, nguCanhPhanQuyen);
    }

    // Danh dau dang xet nghiem
    public boolean markDangXetNghiem(int maLuotKham, String maVach, int maChiDinh, PhanQuyenNguCanh nguCanhPhanQuyen) {
        return duLieu.markDangXetNghiem(maLuotKham, maVach, maChiDinh, nguCanhPhanQuyen);
    }

    // Huy thuc hien xet nghiem
    public boolean cancelThucHienXetNghiem(int maLuotKham, String maVach, int maChiDinh, PhanQuyenNguCanh nguCanhPhanQuyen) {
        return duLieu.cancelThucHienXetNghiem(maLuotKham, maVach, maChiDinh, nguCanhPhanQuyen);
    }

    // Lay danh sach phieu xet nghiem
    public List<PhieuXetNghiem> getDanhSachPhieuXetNghiem(PhanQuyenNguCanh nguCanhPhanQuyen,
             LocalDate tuNgay,
             LocalDate denNgay,
             int loaiNgayLoc) {
        return duLieu.getDanhSachPhieuXetNghiem(nguCanhPhanQuyen, tuNgay, denNgay, loaiNgayLoc);
    }

    // Lay lich su xet nghiem benh nhan
    public List<LichSuKetQuaDong> getLichSuXetNghiemBenhNhan(int maCoSo, String maBenhNhan) {
        return getLichSuXetNghiemBenhNhan(nguCanhHienTai(), maCoSo, maBenhNhan);
    }

    public List<LichSuKetQuaDong> getLichSuXetNghiemBenhNhan(PhanQuyenNguCanh auth, int maCoSo, String maBenhNhan) {
        return duLieu.getLichSuXetNghiemBenhNhan(auth, maCoSo, maBenhNhan);
    }

    // Lay mau da thu cho xet nghiem
    public List<PhieuXetNghiem> getMauDaThuChoXetNghiem(PhanQuyenNguCanh nguCanhPhanQuyen,
             LocalDate tuNgay,
             LocalDate denNgay,
             int loaiNgayLoc) {
        return duLieu.getMauDaThuChoXetNghiem(nguCanhPhanQuyen, tuNgay, denNgay, loaiNgayLoc);
    }

    // Phat hanh ket qua xet nghiem da duyet
    public boolean releaseKetQuaXetNghiemDaDuyet(int maLuotKham, String maVach, int maChiDinh, PhanQuyenNguCanh nguCanhPhanQuyen) {
        return duLieu.releaseKetQuaXetNghiemDaDuyet(maLuotKham, maVach, maChiDinh, nguCanhPhanQuyen);
    }

}
