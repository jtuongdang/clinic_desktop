package vn.clinicmanagement.application.cls.interfaces;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import vn.clinicmanagement.application.cls.interfaces.IKiemTraPhamViGhiCanLamSang.PhamViXemDanhSach;
import vn.clinicmanagement.application.cls.interfaces.IChiDinhChanDoanHinhAnhRepository.ChiDinhChanDoanHinhAnhDongRecord;
import vn.clinicmanagement.application.cls.interfaces.IThongTinChanDoanHinhAnhRepository.ThongTinChanDoanHinhAnhRecord;

public interface IDanhSachChanDoanHinhAnhRepository {
    record Dong(ChiDinhChanDoanHinhAnhDongRecord chiDinh, ThongTinChanDoanHinhAnhRecord thongTin) {}

    // Khi maBenhNhan co gia tri, doc lich su cua benh nhan trong moi ngay.
    List<Dong> docDanhSach(int maCoSo, PhamViXemDanhSach phamVi, LocalDate tuNgay,
                           LocalDate denNgay, boolean ngayTraKetQua, String maBenhNhan) throws SQLException;
}
