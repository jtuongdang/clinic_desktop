package vn.clinicmanagement.application.reception.print;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Dữ liệu phiếu đọc theo lượt khám đã lưu; giá null nghĩa là chưa có giá được chốt. */
public record PhieuDangKyKhamDTO(int idLuotKham, String maBenhNhan, String tenCoSo,
        String diaChiCoSo, String soDienThoaiCoSo, String tenBenhNhan, LocalDate ngaySinh,
        String gioiTinh, String diaChi, String tenPhong, LocalDateTime thoiDiemDangKy,
        LocalDateTime thoiDiemThuMau, String tenNguoiThuMau, List<DongDichVu> cacDichVu) {
    public PhieuDangKyKhamDTO { cacDichVu = List.copyOf(cacDichVu); }
    public boolean hasConfirmedPrice() { return !cacDichVu.isEmpty() && cacDichVu.stream().allMatch(s -> s.donGia() != null); }
    public BigDecimal total() {
        if (!hasConfirmedPrice()) return null;
        return cacDichVu.stream().map(s -> s.donGia().multiply(s.soLuong())).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
    /** Dòng dịch vụ và đơn giá chốt trong giao dịch đăng ký, không đọc lại giá danh mục để in lại. */
    public record DongDichVu(String ten, BigDecimal soLuong, BigDecimal donGia) { }
}
