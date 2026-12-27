package vn.clinicmanagement.application.billing.interfaces;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Cong doc du lieu quan ly doanh thu va cac bao cao lien quan. */
public interface IBaoCaoDoanhThuVienPhiRepository {

    // Du lieu mot luot kham trong bao cao doanh thu.
    record RevenueVisitRow(
            // Ma luot kham.
            int idLuotKham,
            // Thoi diem tiep nhan.
            LocalDateTime thoiDiemNhapVien,
            // Thoi diem ket thuc kham.
            LocalDateTime thoiDiemXuatVien,
            // Ma benh nhan.
            String maBenhNhan,
            // Ho ten benh nhan.
            String tenBenhNhan,
            // Ngay sinh benh nhan.
            LocalDate ngaySinh,
            // Gioi tinh benh nhan.
            String gioiTinh,
            // Khoa thuc hien.
            String khoa,
            // Phong thuc hien.
            String phong,
            // Nhom doi tuong.
            String loaiDoiTuong,
            // Loai dieu tri.
            String loaiDieuTri,
            // Trang thai luot kham.
            String trangThai,
            // Tong chi phi luot kham.
            BigDecimal tongChiPhi,
            // So tien benh nhan da tra.
            BigDecimal soTienBenhNhanDaTra
    ) {}

    // Du lieu mot phieu thu trong bao cao.
    record ReceiptReportRow(
            // Ma phieu thu.
            int idPhieuThu,
            // Ma hoa don.
            int idHoaDon,
            // So phieu thu.
            String maPhieuThu,
            // Thoi diem thu tien.
            LocalDateTime thoiDiemPhieuThu,
            // Ngay kham.
            LocalDateTime ngayKham,
            // Ho ten benh nhan.
            String tenBenhNhan,
            // Ngay sinh benh nhan.
            LocalDate ngaySinh,
            // Gioi tinh benh nhan.
            String gioiTinh,
            // Dia chi benh nhan.
            String diaChi,
            // Ten thu ngan.
            String tenThuNgan,
            // Hinh thuc thanh toan.
            String phuongThucThanhToan,
            // Nhom doi tuong.
            String loaiDoiTuong,
            // Loai dieu tri.
            String loaiDieuTri,
            // Loai kham.
            String loaiKham,
            // Khoa thuc hien.
            String khoa,
            // Phong thuc hien.
            String phong,
            // So dong bao hiem.
            int soLuotBHYT,
            // So dong dich vu.
            int soDichVu,
            // So dong phi.
            int soKhoanPhi,
            // Tong so dong chi tiet.
            int soDong,
            // Tong tien phieu thu.
            BigDecimal soTien,
            // Tong tien da hoan.
            BigDecimal tongSoTienHoan,
            // Tong tien tam ung.
            BigDecimal tongSoTienTamUng,
            // Tien hoan cua phieu.
            BigDecimal soTienHoanTien,
            // Tien tam ung cua phieu.
            BigDecimal soTienTamUng,
            // Tien giam gia.
            BigDecimal soTienGiamGia,
            // Ly do giam gia.
            String lyDoGiamGia,
            // Ghi chu phieu thu.
            String ghiChu,
            // Tom tat dich vu.
            String tomTatDichVu,
            // So quyen thu.
            String soPhieuThu,
            // Phieu thu thuoc so ca.
            boolean soPhieuCa,
            // Loai phieu thu.
            String loaiPhieuThu,
            // Trang thai dong phieu.
            boolean daChot,
            // Trang thai hoa don.
            String trangThaiHoaDon
    ) {}

    // Du lieu mot dong bao cao theo loai dich vu.
    record ServiceTypeReportRow(
            // Ngay phat sinh.
            String ngayDangChu,
            // Ten phong.
            String tenPhong,
            // Nhom dich vu.
            String loaiNhom,
            // Ten dich vu.
            String tenDichVu,
            // Ten benh nhan.
            String tenBenhNhan,
            // So luong dich vu.
            int soLuong,
            // Don gia dich vu.
            BigDecimal donGia,
            // Thanh tien truoc giam.
            BigDecimal soTien,
            // Tien giam gia.
            BigDecimal giamGia,
            // So tien benh nhan phai tra.
            BigDecimal soTienBenhNhanTra,
            // So tien da thu.
            BigDecimal daThanhToan
    ) {}

    // Lua chon phong kham.
    record RoomOption(Integer id, String ten) {
        // Hien thi ten phong trong giao dien.
        @Override public String toString() { return ten; }
    }

    // Mot dich vu trong chi tiet luot kham.
    record RoomServiceLine(
            // Ten dich vu.
            String ten,
            // So luong dich vu.
            int soLuong,
            // Thanh tien truoc giam.
            BigDecimal soTien,
            // Tien giam gia.
            BigDecimal giamGia,
            // So tien benh nhan phai tra.
            BigDecimal soTienBenhNhanTra) {}

    // Chi tiet luot kham trong bao cao phong.
    record RoomVisitDetail(
            // Ma luot kham.
            int idLuotKham,
            // Ngay kham dang chuoi.
            String ngayDangChu,
            // Ten phong.
            String tenPhong,
            // Ten benh nhan.
            String tenBenhNhan,
            // Ngay sinh hien thi cho nam.
            String soBeTrai,
            // Ngay sinh hien thi cho nu.
            String soBeGai,
            // Dia chi benh nhan.
            String diaChi,
            // Tong tien truoc giam.
            BigDecimal soTien,
            // Tong tien giam.
            BigDecimal giamGia,
            // So tien benh nhan phai tra.
            BigDecimal soTienBenhNhanTra,
            // So tien da thu.
            BigDecimal daThanhToan,
            // Danh sach dich vu trong luot kham.
            List<RoomServiceLine> cacDichVu
    ) {}

    // Du lieu tho cho bao cao mau 019.
    record Service019RawRow(
            // Ngay phat sinh.
            String ngayDangChu,
            // Ten phong.
            String tenPhong,
            // Nhom dich vu.
            String loaiNhom,
            // Ten dich vu.
            String tenDichVu,
            // Ma benh nhan.
            String maBenhNhan,
            // Ten benh nhan.
            String tenBenhNhan,
            // Loai dieu tri.
            String loaiDieuTri,
            // Loai kham.
            String loaiKham,
            // Doi tuong benh nhan.
            String doiTuongBenhNhan,
            // Doi tuong ap dung cho dich vu.
            String doiTuongDichVu,
            // So quyen thu.
            String soPhieuThu,
            // Ten thu ngan.
            String tenThuNgan,
            // Nguoi thuc hien dich vu.
            String nguoiThucHien,
            // So luong dich vu.
            int soLuong,
            // Don gia dich vu.
            BigDecimal donGia,
            // Thanh tien truoc giam.
            BigDecimal soTien,
            // Tien giam gia.
            BigDecimal giamGia,
            // So tien benh nhan phai tra.
            BigDecimal soTienBenhNhanTra,
            // So tien da thu.
            BigDecimal daThanhToan
    ) {}

    // So lieu tong hop doanh thu cua co so.
    record ClinicSummaryStats(
            // Tong so luot kham.
            int soLuotKham,
            // Tong doanh thu.
            BigDecimal tongDoanhThu,
            // Doanh thu tien kham.
            BigDecimal doanhThuKham,
            // Doanh thu xet nghiem.
            BigDecimal doanhThuXetNghiem,
            // Doanh thu chan doan hinh anh.
            BigDecimal doanhThuCDHA,
            // Doanh thu ban le thuoc.
            BigDecimal doanhThuBanLeThuoc,
            // Tong tien da thu.
            BigDecimal tongSoTienDaThu,
            // Tong giam gia dich vu.
            BigDecimal giamGiaDichVu,
            // Tong giam gia hoa don.
            BigDecimal giamGiaHoaDon
    ) {}

    // Lay danh sach luot kham theo co so va khoang thoi gian.
    List<RevenueVisitRow> getDanhSachLuotKhamBaoCao(int facilityId, boolean filterByDischarge, LocalDateTime from, LocalDateTime to);

    // Lay bao cao phieu thu theo bo loc va thu tu sap xep.
    List<ReceiptReportRow> getBaoCaoPhieuThu(int facilityId, boolean filterByDate, int timeModeIndex,
                                             LocalDateTime from, LocalDateTime to, int sortModeIndex);

    // Lay cac gia tri loc phieu thu.
    List<String> getGiaTriLocPhieuThu(int facilityId, String filterKey);

    // Lay bao cao dich vu theo co so, thoi gian, phong va nhom.
    List<ServiceTypeReportRow> getBaoCaoDoanhThuTheoLoaiDichVu(int facilityId, LocalDateTime from, LocalDateTime to,
                                                     Integer roomId, String groupType, String serviceName,
                                                     boolean groupByDate, boolean groupByRoom);

    // Lay danh sach ten dich vu.
    List<String> getDanhSachTenDichVu();

    // Lay danh sach phong kham cua co so.
    List<RoomOption> getDanhSachPhongKham(int facilityId);

    // Lay bao cao luot kham theo phong.
    List<RoomVisitDetail> getBaoCaoDoanhThuTheoPhong(int facilityId, LocalDateTime from, LocalDateTime to,
                                         Integer roomId, boolean groupByDate, boolean withService, boolean paidOnly);

    // Lay cac gia tri loc cho bao cao mau 019.
    List<String> getGiaTriLocDichVu019(int facilityId, String filterKey);

    // Lay du lieu bao cao dich vu mau 019.
    List<Service019RawRow> getBaoCaoDichVu019(int facilityId, int searchByIndex, LocalDateTime from, LocalDateTime to);

    // Lay so lieu tong hop doanh thu cua co so.
    ClinicSummaryStats getTongHopKhamBenhVien(int facilityId, LocalDateTime from, LocalDateTime to);
}
