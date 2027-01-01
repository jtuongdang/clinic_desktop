package vn.clinicmanagement.application.appointment.interfaces;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import vn.clinicmanagement.application.appointment.LichHenTiepDonDTO.DatHen;
import vn.clinicmanagement.application.appointment.LichHenTiepDonDTO.LichHen;
import vn.clinicmanagement.application.appointment.LichHenTiepDonDTO.TiepDon;

public interface ILichHenTiepDonRepository {
    TiepDon recordDenKham(int maLichHen,
             int maBenhNhan,
             int maBacSi,
             int maCoSo,
             int maKhoa,
             int maPhong,
             int maDichVu,
             String lyDo,
             int maNhanVien,
             LocalDate ngayHienTai, boolean toanCoSo) throws SQLException;
    void cancelLichHen(int maLichHen, int maCoSo, int maNhanVien, String lyDo) throws SQLException;
    List<BacSi> getDanhSachBacSi(int maCoSo) throws SQLException;
    List<LichHen> getDanhSachLichHen(LocalDate tuNgay, LocalDate denNgay, String trangThaiLoc, int maCoSo) throws SQLException;
    int saveLichHen(DatHen duLieuDatHen, int maCoSo, int maKhoa, int maNhanVien) throws SQLException;
    void confirmLichHen(int maLichHen, int maCoSo, int maNhanVien) throws SQLException;

    default int danhDauKhongDen(Integer id, int facility, Integer department, int actor) throws SQLException {
        throw new UnsupportedOperationException("Chưa hỗ trợ ghi nhận không đến.");
    }
    default boolean isTrongPhamVi(int id, int facility, int department) throws SQLException { return false; }
    default List<LichHen> getDanhSachTrongPhamVi(LocalDate from, LocalDate to, String status, int facility, int department) throws SQLException {
        throw new UnsupportedOperationException("Chưa hỗ trợ lịch hẹn theo khoa.");
    }
    default int saveTrongPhamVi(DatHen draft, int facility, int department, int actor) throws SQLException {
        throw new UnsupportedOperationException("Chưa hỗ trợ lưu lịch hẹn theo khoa.");
    }
    default void confirmTrongPhamVi(int id, int facility, int department, int actor) throws SQLException {
        throw new UnsupportedOperationException("Chưa hỗ trợ xác nhận theo khoa.");
    }
    default void cancelTrongPhamVi(int id, int facility, int department, int actor, String reason) throws SQLException {
        throw new UnsupportedOperationException("Chưa hỗ trợ hủy theo khoa.");
    }

    List<LichHen> getDanhSachCuaBacSi(LocalDate from, LocalDate to, String status, int facility, int doctor) throws SQLException;
    int saveCuaBacSi(DatHen draft, int facility, int department, int actor) throws SQLException;

    public record BacSi(int id, String code, String name) {}
}
