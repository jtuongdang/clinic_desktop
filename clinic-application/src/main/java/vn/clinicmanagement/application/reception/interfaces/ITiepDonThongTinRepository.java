package vn.clinicmanagement.application.reception.interfaces;

import java.sql.SQLException;
import java.util.List;

public interface ITiepDonThongTinRepository {
    List<Object[]> getDanhSachBenhNhan() throws SQLException;
    ThongTin getNguCanhTiepDon(Integer maBenhNhan, Integer maLuotKham, String tenBenhNhanDangChon);
    void saveGhiChuVaUuTienTiepDon(int maLuotKham, String ghiChu, boolean uuTien) throws SQLException;
    void saveSinhHieu(int maLuotKham,
             String mach,
             String nhietDo,
             String huyetApTamThu,
             String huyetApTamTruong,
             String nhipTho,
             String canNang,
             String chieuCao,
             String bmi,
             String spo2) throws SQLException;
    void saveThongTinLienHe(int maBenhNhan,
             String soDienThoai,
             String diaChi,
             String tenNguoiLienHe,
             String soDienThoaiNguoiLienHe) throws SQLException;
    void saveThongTinNguoiThan(int maBenhNhan, String ten, String soDienThoai) throws SQLException;
    void saveTrangThaiXacThucLuotKham(int maLuotKham, String trangThai, String ghiChu) throws SQLException;

    public record ThongTin(
                String patName, String phone, String cccd, String issued, String place, String bhyt,
                String famName, String famPhone, String authStatus, String authNote, String recNote,
                boolean priority, String pulse, String temp, String sys, String dia, String resp,
                String weight, String height, String bmi, String spo2) { }
}
