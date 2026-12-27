package vn.clinicmanagement.application.cls.interfaces;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.cls.dto.PhieuXetNghiem;

public interface IXetNghiemRepository {
    boolean reopenKetQuaXetNghiem(int maLuotKham, String maVach, int maChiDinh, PhanQuyenNguCanh nguCanhPhanQuyen);
    boolean markDaLayMau(int maLuotKham, String maVach, int maChiDinh, PhanQuyenNguCanh nguCanhPhanQuyen);
    boolean markDangXetNghiem(int maLuotKham, String maVach, int maChiDinh, PhanQuyenNguCanh nguCanhPhanQuyen);
    boolean cancelThucHienXetNghiem(int maLuotKham, String maVach, int maChiDinh, PhanQuyenNguCanh nguCanhPhanQuyen);
    List<PhieuXetNghiem> getDanhSachPhieuXetNghiem(PhanQuyenNguCanh nguCanhPhanQuyen,
             LocalDate tuNgay,
             LocalDate denNgay,
             int loaiNgayLoc);
    default List<LichSuKetQuaDong> getLichSuXetNghiemBenhNhan(PhanQuyenNguCanh context,int facility,String patient) { return List.of(); }
    List<LichSuKetQuaDong> getLichSuXetNghiemBenhNhan(int maCoSo, String maBenhNhan);
    List<PhieuXetNghiem> getMauDaThuChoXetNghiem(PhanQuyenNguCanh nguCanhPhanQuyen,
             LocalDate tuNgay,
             LocalDate denNgay,
             int loaiNgayLoc);
    boolean releaseKetQuaXetNghiemDaDuyet(int maLuotKham, String maVach, int maChiDinh, PhanQuyenNguCanh nguCanhPhanQuyen);

    public record LichSuKetQuaDong(
                LocalDateTime orderedAt,
                String orderCode,
                String serviceName,
                String indicatorName,
                String resultValue,
                String unit,
                String referenceRange,
                String evaluation) {}
}
