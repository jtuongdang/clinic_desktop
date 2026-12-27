package vn.clinicmanagement.application.reports.print;

import vn.clinicmanagement.application.billing.dto.HoaDonDongDTO;
import vn.clinicmanagement.application.billing.dto.HoaDonDTO;
import vn.clinicmanagement.application.billing.interfaces.IThongTinVienPhiTheoLuotKhamRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.util.*;

public final class PhieuInVienPhiDTO {
    private static final ThreadLocal<DecimalFormat> TIEN_DINH_DANG = ThreadLocal.withInitial(() -> new DecimalFormat("#,##0"));

    private PhieuInVienPhiDTO() {}

    public record CostRow(
            String noiDung,
            String donVi,
            String soLuong,
            String donGiaBenhVien,
            String donGiaBHYT,
            String tyLeThanhToanDichVu,
            String tongBenhVien,
            String tyLeThanhToanBHYT,
            String tongBHYT,
            String soTienQuyBHYTDaTra,
            String soTienDongChiTra,
            String soTienKhacDaTra,
            String soTienTuChiTra,
            boolean dam,
            int le
    ) {}

    public record BillingSlipData(
            String tenBenhNhan,
            String maBenhNhan,
            String namSinh,
            String tuoi,
            String gioiTinh,
            String maPhi,
            String maBHYT,
            String soNgayConLai,
            String diaChi,
            String phanTramBHYT,
            BigDecimal tongSoTien,
            BigDecimal soTienBHYT,
            BigDecimal soTienBenhNhan,
            String tenKhoa,
            String maKhoa,
            String phamViHieuLucBHYT,
            String tenCoSoBHYT,
            String maCoSoBHYT,
            String thoiGianDenDangChu,
            String thoiGianKetThucDangChu,
            String maChanDoan,
            String chanDoanDangChu,
            boolean dangTrenTuyen,
            List<CostRow> cacDongChiPhi
    ) {
        public BillingSlipData(
                String patientName,
                String patientCode,
                String birthYear,
                String age,
                String gender,
                String feeCode,
                String bhytCode,
                String daysLeft,
                String address,
                String bhytPercent,
                BigDecimal totalAmount,
                BigDecimal bhytAmount,
                BigDecimal patientAmount) {
            this(patientName, patientCode, birthYear, age, gender, feeCode, bhytCode, daysLeft,
                    address, bhytPercent, totalAmount, bhytAmount, patientAmount,
                    "Khoa khám bệnh", "K01", "", "", "", "", "", "", "", true, List.of());
        }
    }

    public static BillingSlipData fromInvoice(HoaDonDTO invoice, IThongTinVienPhiTheoLuotKhamRepository.ThongTin info) {
        List<RawLine> cacDongChiTietTho = new ArrayList<>();
        if (invoice.cacDong() != null) {
            for (HoaDonDongDTO l : invoice.cacDong()) {
                BigDecimal q = l.soLuong() != null && l.soLuong().signum() > 0 ? l.soLuong() : BigDecimal.ONE;
                BigDecimal p = nz(l.donGia());
                String t = safe(l.loaiMatHang());
                cacDongChiTietTho.add(new RawLine(classifyGroup(t, t), safe(l.moTa()), t.contains("THUOC") ? "Viên" : "Lần", q, p,
                        new Funding(l.loaiBenTra(), l.giaBaoHiem(), l.tyLeMucHuong(), l.soTienBaoHiem(), l.soTienGiamGia(), l.soTienBenhNhan())));
            }
        }
        BigDecimal tong = nz(invoice.tongSoTien());
        BigDecimal bh = nz(invoice.soTienBaoHiemDaTra());
        BigDecimal pt = nz(invoice.soTienBenhNhanDaTra());
        String tenBenhNhan = info != null ? safe(info.tenBenhNhan()).toUpperCase(Locale.ROOT) : "";
        String maBenhNhan = info != null ? safe(info.maBenhNhan()) : "";
        List<CostRow> cacDong = buildGroupedCostRows("Khoa khám bệnh", cacDongChiTietTho, tong, bh, pt, bh.signum() > 0 ? 80 : 0);
        return new BillingSlipData(
                tenBenhNhan, maBenhNhan, "", "", "", String.valueOf(invoice.idLuotKham()),
                invoice.soHoaDon(), "", "", bh.signum() > 0 ? "80%" : "0%",
                tong, bh, pt, "Khoa khám bệnh", "K01", "", "", "", "", "", "", "", true, cacDong);
    }

    public record Funding(String benTra, BigDecimal giaBaoHiem, int mucHuong, BigDecimal baoHiem,
                          BigDecimal giamGia, BigDecimal benhNhan) {
        private boolean hasPay() {
            return nz(baoHiem).signum() > 0 || "BHYT".equalsIgnoreCase(benTra) || "BHYT_DICH_VU".equalsIgnoreCase(benTra);
        }
    }

    public record RawLine(String nhom, String ten, String donVi, BigDecimal soLuong, BigDecimal gia, Funding nguonKinhPhi) {
        public RawLine(String group, String name, String unit, BigDecimal qty, BigDecimal price) {
            this(group, name, unit, qty, price, null);
        }
    }

    public static String classifyGroup(String itemType, String serviceType) {
        String s = (itemType + " " + serviceType).toUpperCase(Locale.ROOT);
        if (s.contains("THUOC")) return "6. Thuốc, dịch truyền:";
        if (s.contains("VAT_TU") || s.contains("VATTU")) return "7. Vật tư y tế:";
        if (s.contains("XET_NGHIEM")) return "3. Xét nghiệm:";
        if (s.contains("CHAN_DOAN_HINH_ANH") || s.contains("CDHA")) return "4. Chẩn đoán hình ảnh:";
        if (s.contains("DICH_VU_KY_THUAT") || s.contains("THU_THUAT") || s.contains("CHUYEN_KHOA")) return "5. Thủ thuật, phẫu thuật:";
        return "1. Khám bệnh:";
    }

    public static List<CostRow> buildGroupedCostRows(
            String dept, List<RawLine> rawLines,
            BigDecimal totalAmt, BigDecimal bhytAmt, BigDecimal patientAmt, int bhRate) {
        List<CostRow> cacDong = new ArrayList<>();
        boolean coNguonChiTra = rawLines.stream().anyMatch(line -> line.nguonKinhPhi() != null);
        BigDecimal dongChiTra = BigDecimal.ZERO;
        BigDecimal banThanThanhToan = patientAmt;
        BigDecimal giamGia = BigDecimal.ZERO;
        if (coNguonChiTra) {
            dongChiTra = rawLines.stream().map(PhieuInVienPhiDTO::hasPay).reduce(BigDecimal.ZERO, BigDecimal::add);
            banThanThanhToan = patientAmt.subtract(dongChiTra);
            giamGia = rawLines.stream().map(PhieuInVienPhiDTO::discount).reduce(BigDecimal.ZERO, BigDecimal::add);
        }
        BigDecimal hoaDonTyLe = !coNguonChiTra && totalAmt.signum() > 0
                ? bhytAmt.divide(totalAmt, 4, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        if (!coNguonChiTra && bhytAmt.signum() > 0) {
            dongChiTra = patientAmt;
            banThanThanhToan = BigDecimal.ZERO;
        }
        cacDong.add(new CostRow(dept, "", "", "", "", "", fmt(totalAmt), "", fmt(bhytAmt), fmt(bhytAmt),
                fmt(dongChiTra), fmt(giamGia), fmt(banThanThanhToan), true, 0));

        Map<String, List<RawLine>> daNhom = new LinkedHashMap<>();
        for (RawLine rl : rawLines) {
            daNhom.computeIfAbsent(rl.nhom, k -> new ArrayList<>()).add(rl);
        }

        for (var banGhi : daNhom.entrySet()) {
            BigDecimal tongNhom = BigDecimal.ZERO, nhomBaoHiem = BigDecimal.ZERO;
            BigDecimal nhomDongChiTra = BigDecimal.ZERO, nhomBanThanThanhToan = BigDecimal.ZERO, nhomGiamGia = BigDecimal.ZERO;
            List<CostRow> chiTiet = new ArrayList<>();
            for (RawLine l : banGhi.getValue()) {
                BigDecimal soTien = l.soLuong.multiply(l.gia);
                var funding = l.nguonKinhPhi();
                BigDecimal baoHiem = funding != null ? nz(funding.baoHiem())
                        : soTien.multiply(hoaDonTyLe).setScale(0, RoundingMode.HALF_UP);
                BigDecimal benhNhan = funding != null ? nz(funding.benhNhan()) : soTien.subtract(baoHiem).max(BigDecimal.ZERO);
                BigDecimal dongChiTietDongChiTra = hasPay(l);
                BigDecimal dongChiTietBanThanThanhToan = benhNhan.subtract(dongChiTietDongChiTra);
                BigDecimal dongChiTietGiamGia = discount(l);
                tongNhom = tongNhom.add(soTien);
                nhomBaoHiem = nhomBaoHiem.add(baoHiem);
                nhomDongChiTra = nhomDongChiTra.add(dongChiTietDongChiTra);
                nhomBanThanThanhToan = nhomBanThanThanhToan.add(dongChiTietBanThanThanhToan);
                nhomGiamGia = nhomGiamGia.add(dongChiTietGiamGia);
                chiTiet.add(new CostRow(l.ten, l.donVi, l.soLuong.stripTrailingZeros().toPlainString(),
                        fmt(l.gia), funding != null ? fmt(funding.giaBaoHiem()) : bhRate > 0 ? fmt(l.gia) : "0",
                        "100", fmt(soTien), String.valueOf(funding == null ? bhRate : funding.mucHuong()),
                        fmt(baoHiem), fmt(baoHiem), fmt(dongChiTietDongChiTra), fmt(dongChiTietGiamGia), fmt(dongChiTietBanThanThanhToan), false, 1));
            }
            cacDong.add(new CostRow(banGhi.getKey(), "", "", "", "", "", fmt(tongNhom), "", fmt(nhomBaoHiem),
                    fmt(nhomBaoHiem), fmt(nhomDongChiTra), fmt(nhomGiamGia), fmt(nhomBanThanThanhToan), true, 0));
            cacDong.addAll(chiTiet);
        }
        cacDong.add(new CostRow("Cộng", "", "", "", "", "", fmt(totalAmt), "", fmt(bhytAmt), fmt(bhytAmt),
                fmt(dongChiTra), fmt(giamGia), fmt(banThanThanhToan), true, 0));
        return cacDong;
    }

    private static BigDecimal hasPay(RawLine line) {
        return line.nguonKinhPhi() != null && line.nguonKinhPhi().hasPay() ? nz(line.nguonKinhPhi().benhNhan()) : BigDecimal.ZERO;
    }

    private static BigDecimal discount(RawLine line) {
        return line.nguonKinhPhi() == null ? BigDecimal.ZERO : nz(line.nguonKinhPhi().giamGia());
    }

    private static String fmt(BigDecimal value) {
        return TIEN_DINH_DANG.get().format(nz(value));
    }

    public static String safe(String value) {
        return value == null ? "" : value.trim();
    }

    public static BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
