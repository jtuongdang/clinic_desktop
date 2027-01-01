package vn.clinicmanagement.application.billing.sync;

import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.billing.ChiTietHoaDon;
import vn.clinicmanagement.domain.billing.HoaDon;
import vn.clinicmanagement.domain.common.enums.TrangThaiHoaDon;
import vn.clinicmanagement.domain.prescription.ChiTietDonThuoc;
import vn.clinicmanagement.domain.prescription.DonThuoc;
import vn.clinicmanagement.domain.repositories.IHoaDonRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/** Dong bo vien phi don thuoc va kiem tra thanh toan truoc khi xuat kho. */
public final class DonThuocVienPhiDongBo {
    // Ma loai dong hoa don dai dien cho don thuoc.
    public static final String DON_THUOC_DONG_CHI_TIET = "DON_THUOC";

    // Cong truy cap va luu hoa don.
    private final IHoaDonRepository cacHoaDonThanhVien;

    // Tao bo dong bo voi cong hoa don bat buoc.
    public DonThuocVienPhiDongBo(IHoaDonRepository invoices) {
        this.cacHoaDonThanhVien = Objects.requireNonNull(invoices, "invoices");
    }

    // Them chi phi don thuoc vao hoa don voi muc huong mac dinh.
    public KetQua<HoaDon> syncPrescriptionCharges(DonThuoc prescription, int employeeId, int facilityId) {
        return syncPrescriptionCharges(prescription, false, 0, employeeId, facilityId);
    }

    // Them chi phi thuoc vao hoa don va ap dung muc huong BHYT neu du dieu kien.
    public KetQua<HoaDon> syncPrescriptionCharges(DonThuoc prescription, boolean visitIsBhyt, int bhytRate,
                                                  int employeeId, int facilityId) {
        if (prescription == null || prescription.getId() == null || prescription.getId() <= 0) {
            throw new IllegalStateException("Đơn thuốc phải được lưu trước khi ghi nhận chi phí viện phí.");
        }
        var timThay = editableInvoice(prescription.getMaLuotKham(), facilityId);
        if (timThay.isFailure()) return timThay;
        HoaDon hoaDon = timThay.valueOrThrow();

        if (hoaDon.getChiTietHoaDons().stream().anyMatch(line -> isChiTietHoaDonTuongUng(line, prescription))) {
            return KetQua.success(hoaDon);
        }

        List<ChiTietDonThuoc> cacChiTiet = prescription.getChiTietDonThuocs();
        if (cacChiTiet == null || cacChiTiet.isEmpty()) {
            return KetQua.success(hoaDon);
        }

        int tyLeHieuLuc = calculateTyLeHuongBaoHiem(hoaDon, visitIsBhyt, bhytRate);
        boolean daThem = false;
        for (ChiTietDonThuoc chiTiet : cacChiTiet) {
            if (chiTiet == null || chiTiet.isDeleted()) continue;
            BigDecimal qty = chiTiet.getSoLuongKe() != null ? chiTiet.getSoLuongKe() : BigDecimal.ZERO;
            if (qty.signum() <= 0) continue;
            BigDecimal donGia = chiTiet.getDonGiaKe();
            if ((donGia == null || donGia.signum() < 0) && chiTiet.getItem() != null) {
                donGia = chiTiet.getItem().getGiaBanMacDinh();
            }
            if (donGia == null || donGia.signum() < 0) {
                donGia = BigDecimal.ZERO;
            }
            String desc = createMoTaChiTietDonThuoc(chiTiet);
            ChiTietHoaDon dongChiTiet = new ChiTietHoaDon();
            dongChiTiet.setLoaiDoiTuong(DON_THUOC_DONG_CHI_TIET);
            dongChiTiet.setMaDoiTuong(prescription.getId());
            dongChiTiet.setMoTa(desc);
            dongChiTiet.setSoLuong(qty);
            dongChiTiet.setDonGia(donGia);
            dongChiTiet.setCreatedBy(employeeId);
            boolean phanTuCacHoTroBhyt = chiTiet.getItem() != null && chiTiet.getItem().isThuocBHYT();
            if (visitIsBhyt && phanTuCacHoTroBhyt && tyLeHieuLuc > 0 && donGia.signum() > 0) {
                dongChiTiet.applyPayerRule("BHYT", donGia, donGia, tyLeHieuLuc);
            } else {
                dongChiTiet.applyPayerRule("THU_PHI", donGia, BigDecimal.ZERO, 0);
            }
            hoaDon.addChiTiet(dongChiTiet);
            daThem = true;
        }
        if (daThem) {
            persist(hoaDon, employeeId);
        }
        return KetQua.success(hoaDon);
    }

    // Chon muc huong BHYT tu yeu cau, dong hoa don cu hoac gia tri mac dinh.
    private int calculateTyLeHuongBaoHiem(HoaDon invoice, boolean visitIsBhyt, int requestedRate) {
        if (!visitIsBhyt) return 0;
        if (requestedRate > 0) return requestedRate;
        if (invoice != null && invoice.getChiTietHoaDons() != null) {
            for (ChiTietHoaDon existing : invoice.getChiTietHoaDons()) {
                if (existing != null && !existing.isDeleted() && existing.getTyLeHuong() > 0) {
                    return existing.getTyLeHuong();
                }
            }
        }
        // Không đoán khi biết thẻ: hết hạn thì không hưởng, còn hạn thì hưởng đúng mức ghi trên thẻ.
        int theoThe = invoice == null ? -1 : cacHoaDonThanhVien.getMucHuongTheoThe(invoice.getMaBenhNhan(),
                invoice.getNgayLap() == null ? null : invoice.getNgayLap().toLocalDate());
        if (theoThe >= 0) return theoThe;
        return 80;
    }

    // Xoa mem cac dong thuoc cua don khoi hoa don khi huy don.
    public KetQua<HoaDon> cancelCacKhoanPhiDonThuoc(DonThuoc prescription, int employeeId, int facilityId) {
        if (prescription == null || prescription.getId() == null || prescription.getId() <= 0) {
            return KetQua.failure("VALIDATION_ERROR", "Đơn thuốc không hợp lệ.");
        }
        var timThay = editableInvoice(prescription.getMaLuotKham(), facilityId);
        if (timThay.isFailure()) return timThay;
        HoaDon hoaDon = timThay.valueOrThrow();

        List<ChiTietHoaDon> matched = hoaDon.getChiTietHoaDons().stream()
                .filter(line -> isChiTietHoaDonTuongUng(line, prescription))
                .toList();
        if (matched.isEmpty()) {
            return KetQua.success(hoaDon);
        }

        BigDecimal tongKeTiep = hoaDon.getChiTietHoaDons().stream()
                .filter(item -> !item.isDeleted() && !matched.contains(item))
                .map(item -> item.getSoLuong().multiply(item.getDonGia()).setScale(2, RoundingMode.HALF_UP))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (hoaDon.patientAmountFor(tongKeTiep).compareTo(hoaDon.getDaThanhToan()) < 0) {
            return KetQua.failure("REFUND_REQUIRED",
                    "Không thể hủy đơn thuốc vì tiền đã thu vượt quá chi phí còn lại. Vui lòng liên hệ Thu Ngân để hoàn tiền.");
        }
        for (ChiTietHoaDon dongChiTiet : matched) {
            dongChiTiet.softDelete(employeeId);
        }
        persist(hoaDon, employeeId);
        return KetQua.success(hoaDon);
    }

    // Kiem tra hoa don da duoc thanh toan du truoc khi xuat thuoc.
    public KetQua<Void> confirmDonThuocDaThanhToanDeCapPhat(DonThuoc prescription, int facilityId) {
        if (prescription == null || prescription.getMaLuotKham() <= 0) {
            return KetQua.failure("VALIDATION_ERROR", "Thông tin lượt khám của đơn thuốc không hợp lệ.");
        }
        var timThay = cacHoaDonThanhVien.getHoaDonTheoLuotKham(prescription.getMaLuotKham());
        if (timThay.isEmpty()) {
            return KetQua.failure("UNPAID_PRESCRIPTION",
                    "Lượt khám chưa có hóa đơn thanh toán tại Thu Ngân. Vui lòng hướng dẫn bệnh nhân quay lại quầy Thu Ngân.");
        }
        HoaDon hoaDon = timThay.get();
        if (hoaDon.getMaCoSo() != facilityId) {
            return KetQua.failure("AUTH_ACCESS_DENIED", "Hóa đơn không thuộc cơ sở đang làm việc.");
        }
        if (hoaDon.getTrangThai() == TrangThaiHoaDon.DA_HUY) {
            return KetQua.failure("INVOICE_CANCELLED", "Hóa đơn của lượt khám đã bị hủy, không thể xuất thuốc.");
        }
        BigDecimal copay = hoaDon.getSoTienBenhNhanChiTra() != null ? hoaDon.getSoTienBenhNhanChiTra() : BigDecimal.ZERO;
        BigDecimal paid = hoaDon.getDaThanhToan() != null ? hoaDon.getDaThanhToan() : BigDecimal.ZERO;
        BigDecimal remaining = copay.subtract(paid);
        if (remaining.signum() > 0) {
            String formatted = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN")).format(remaining);
            return KetQua.failure("UNPAID_PRESCRIPTION",
                    "Bệnh nhân chưa thanh toán đủ viện phí/tiền thuốc (còn nợ " + formatted
                            + "đ). Vui lòng hướng dẫn bệnh nhân quay lại Thu Ngân thanh toán trước khi xuất kho.");
        }
        return KetQua.success(null);
    }

    // Tim va kiem tra hoa don co the cap nhat tai co so hien tai.
    private KetQua<HoaDon> editableInvoice(int visitId, int facilityId) {
        var timThay = cacHoaDonThanhVien.getHoaDonTheoLuotKham(visitId);
        if (timThay.isEmpty()) {
            return KetQua.failure("INVOICE_NOT_FOUND",
                    "Lượt khám chưa có hóa đơn. Vui lòng lập hóa đơn tại Thu Ngân trước khi kê đơn thuốc.");
        }
        HoaDon hoaDon = timThay.get();
        if (hoaDon.getMaCoSo() != facilityId) {
            return KetQua.failure("AUTH_ACCESS_DENIED", "Hóa đơn không thuộc cơ sở đang làm việc.");
        }
        if (hoaDon.getTrangThai() == TrangThaiHoaDon.DA_HUY) {
            return KetQua.failure("INVOICE_CANCELLED", "Hóa đơn lượt khám đã hủy.");
        }
        if (hoaDon.getSoHoaDonDienTu() != null && !hoaDon.getSoHoaDonDienTu().isBlank()) {
            return KetQua.failure("INVOICE_FINALIZED",
                    "Hóa đơn đã phát hành điện tử. Vui lòng liên hệ Thu Ngân để điều chỉnh.");
        }
        BigDecimal tongPhieuThu = cacHoaDonThanhVien.getPhieuThuTheoHoaDon(hoaDon.getId()).stream()
                .map(vn.clinicmanagement.domain.billing.PhieuThu::getSoTien)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal tongHoanTra = cacHoaDonThanhVien.getPhieuHoanTraTheoHoaDon(hoaDon.getId()).stream()
                .map(vn.clinicmanagement.domain.billing.PhieuHoanTra::getSoTien)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (tongPhieuThu.subtract(tongHoanTra).compareTo(hoaDon.getDaThanhToan()) != 0) {
            return KetQua.failure("BILLING_BALANCE_MISMATCH",
                    "Số đã thu chưa khớp lịch sử phiếu thu. Vui lòng đối soát tại Thu Ngân.");
        }
        return KetQua.success(hoaDon);
    }

    // Xac dinh dong hoa don co thuoc ve don thuoc da cho.
    private static boolean isChiTietHoaDonTuongUng(ChiTietHoaDon line, DonThuoc prescription) {
        return !line.isDeleted()
                && DON_THUOC_DONG_CHI_TIET.equals(line.getLoaiDoiTuong())
                && Objects.equals(line.getMaDoiTuong(), prescription.getId());
    }

    // Tao mo ta dong hoa don tu thong tin thuoc.
    private static String createMoTaChiTietDonThuoc(ChiTietDonThuoc detail) {
        if (detail.getItem() != null && detail.getItem().getTenItem() != null && !detail.getItem().getTenItem().isBlank()) {
            String donVi = detail.getItem().getDonViCoBan();
            String ten = detail.getItem().getTenItem().trim();
            return (donVi != null && !donVi.isBlank()) ? ten + " (" + donVi.trim() + ")" : ten;
        }
        return "Thuốc #" + detail.getMaItem();
    }

    // Tinh lai tien, cap nhat va luu hoa don cung cong no.
    private void persist(HoaDon invoice, int employeeId) {
        invoice.recalculateCharges();
        invoice.markAsUpdated(employeeId);
        cacHoaDonThanhVien.luu(invoice);
        ClsVienPhiDongBo.synchronizeDebt(cacHoaDonThanhVien, invoice, employeeId, null);
    }
}
