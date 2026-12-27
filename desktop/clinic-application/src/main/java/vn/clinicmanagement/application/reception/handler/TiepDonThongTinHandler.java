package vn.clinicmanagement.application.reception.handler;

import java.sql.SQLException;
import java.util.List;
import java.util.Objects;

import vn.clinicmanagement.application.reception.interfaces.ITiepDonThongTinRepository;
import vn.clinicmanagement.application.reception.interfaces.ITiepDonThongTinRepository.ThongTin;

public final class TiepDonThongTinHandler {
    private final ITiepDonThongTinRepository duLieu;

    public TiepDonThongTinHandler(ITiepDonThongTinRepository duLieu) {
        this.duLieu = Objects.requireNonNull(duLieu, "duLieu");
    }

    // Lay danh sach benh nhan
    public List<Object[]> getDanhSachBenhNhan() throws SQLException {
        return duLieu.getDanhSachBenhNhan();
    }

    // Lay ngu canh tiep don
    public ThongTin getNguCanhTiepDon(Integer maBenhNhan, Integer maLuotKham, String tenBenhNhanDangChon) {
        return duLieu.getNguCanhTiepDon(maBenhNhan, maLuotKham, tenBenhNhanDangChon);
    }

    // Luu ghi chu va uu tien tiep don
    public void saveGhiChuVaUuTienTiepDon(int maLuotKham, String ghiChu, boolean uuTien) throws SQLException {
        duLieu.saveGhiChuVaUuTienTiepDon(maLuotKham, ghiChu, uuTien);
    }

    // Luu sinh hieu
    public void saveSinhHieu(int maLuotKham,
             String mach,
             String nhietDo,
             String huyetApTamThu,
             String huyetApTamTruong,
             String nhipTho,
             String canNang,
             String chieuCao,
             String bmi,
             String spo2) throws SQLException {
        duLieu.saveSinhHieu(maLuotKham, mach, nhietDo, huyetApTamThu, huyetApTamTruong, nhipTho, canNang, chieuCao, bmi, spo2);
    }

    // Luu thong tin lien he
    public void saveThongTinLienHe(int maBenhNhan,
             String soDienThoai,
             String diaChi,
             String tenNguoiLienHe,
             String soDienThoaiNguoiLienHe) throws SQLException {
        duLieu.saveThongTinLienHe(maBenhNhan, soDienThoai, diaChi, tenNguoiLienHe, soDienThoaiNguoiLienHe);
    }

    // Luu thong tin nguoi than
    public void saveThongTinNguoiThan(int maBenhNhan, String ten, String soDienThoai) throws SQLException {
        duLieu.saveThongTinNguoiThan(maBenhNhan, ten, soDienThoai);
    }

    // Luu trang thai xac thuc luot kham
    public void saveTrangThaiXacThucLuotKham(int maLuotKham, String trangThai, String ghiChu) throws SQLException {
        duLieu.saveTrangThaiXacThucLuotKham(maLuotKham, trangThai, ghiChu);
    }

}
