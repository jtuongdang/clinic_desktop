package vn.clinicmanagement.desktop.modules.billing.print;

import vn.clinicmanagement.application.billing.sync.DonThuocVienPhiDongBo;
import vn.clinicmanagement.application.billing.dto.BienNhanDTO;
import vn.clinicmanagement.application.billing.dto.BienNhanHoanTraDTO;
import vn.clinicmanagement.application.billing.dto.HoaDonDongDTO;
import vn.clinicmanagement.application.billing.dto.HoaDonDTO;
import vn.clinicmanagement.application.billing.interfaces.IThongTinVienPhiTheoLuotKhamRepository;
import vn.clinicmanagement.application.reports.interfaces.IPhieuBaoCaoRepository;
import vn.clinicmanagement.application.reports.print.PhieuInVienPhiDTO.BillingSlipData;
import vn.clinicmanagement.desktop.core.print.KhungXemTruocInChuan;
import vn.clinicmanagement.desktop.modules.billing.dialogs.DanhSachPhieuThuKhung;
import vn.clinicmanagement.desktop.modules.print.thungan.thanhtoan.PhieuTaiChinhTrangIn;
import vn.clinicmanagement.desktop.modules.print.thungan.thanhtoan.PhieuThanhToanThuocXemTruocKhung;
import vn.clinicmanagement.desktop.modules.print.thungan.bangke.BangKeChiPhiKhamChuaBenhXemTruocKhung;
import vn.clinicmanagement.desktop.modules.print.thungan.bangke.BangKeChiPhiKhamChuaBenhInHopThoai;

import javax.swing.*;
import java.awt.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static vn.clinicmanagement.desktop.modules.billing.components.VienPhiHoaDonUi.safeMoney;

/**
 * Điều phối in phiếu viện phí, phiếu thanh toán thuốc và mở hộp thoại lịch sử phiếu thu.
 */
public final class InPhieuVienPhi {
    private InPhieuVienPhi() {}

    // Hiển thị phiếu thu lịch sử
    public static void showReceiptHistory(Component parent, DanhSachPhieuThuKhung cmpThuNganVienPhiInPhieuKhung) {
        if (GraphicsEnvironment.isHeadless()) return;
        JDialog hopThoai = new JDialog(SwingUtilities.getWindowAncestor(parent), "Danh Sách Phiếu Thu", Dialog.ModalityType.MODELESS);
        hopThoai.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        hopThoai.setContentPane(cmpThuNganVienPhiInPhieuKhung);
        hopThoai.pack();
        hopThoai.setLocationRelativeTo(parent);
        hopThoai.setVisible(true);
    }

    // Mở bảng kê chi phí khám chữa bệnh đầy đủ (Mẫu 01/KCCB)
    public static void openBillingSlip(
            Component parent,
            HoaDonDTO invoice,
            Map<Integer, IThongTinVienPhiTheoLuotKhamRepository.ThongTin> visitDetails,
            Map<Integer, String> patientNamesByVisitId) {
        if (GraphicsEnvironment.isHeadless() || invoice == null) return;
        var info = visitDetails.get(invoice.idLuotKham());
        Window chuSoHuu = SwingUtilities.getWindowAncestor(parent);
        new SwingWorker<BillingSlipData, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected BillingSlipData doInBackground() {
                return BangKeChiPhiKhamChuaBenhXemTruocKhung.fromInvoice(invoice, info);
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try {
                    var duLieu = get();
                    if (duLieu != null) {
                        new BangKeChiPhiKhamChuaBenhInHopThoai(chuSoHuu, duLieu).setVisible(true);
                    }
                } catch (Exception ignored) {}
            }
        }.execute();
    }

    // Kiểm tra có tồn tại thuốc các dòng
    public static boolean hasDrugLines(HoaDonDTO invoice) {
        if (invoice == null || invoice.cacDong() == null) return false;
        return invoice.cacDong().stream().anyMatch(l ->
                DonThuocVienPhiDongBo.DON_THUOC_DONG_CHI_TIET.equalsIgnoreCase(l.loaiMatHang())
                        || "THUOC".equalsIgnoreCase(l.loaiMatHang()));
    }

    // Mở thuốc thanh toán tính tiền
    public static void openDrugPaymentBill(
            Component parent,
            HoaDonDTO invoice,
            Map<Integer, IThongTinVienPhiTheoLuotKhamRepository.ThongTin> visitDetails,
            Map<Integer, String> patientNamesByVisitId) {
        if (invoice == null || invoice.cacDong() == null) return;
        var info = visitDetails.get(invoice.idLuotKham());
        BigDecimal tongHoaDon = safeMoney(invoice.tongSoTien());
        BigDecimal hoaDonBaoHiem = safeMoney(invoice.soTienBaoHiemDaTra());
        boolean coBaoHiem = hoaDonBaoHiem.signum() > 0 && tongHoaDon.signum() > 0;

        List<PhieuThanhToanThuocXemTruocKhung.DrugBillLine> cacDongChiTietHoaDon = new ArrayList<>();
        BigDecimal tongTong = BigDecimal.ZERO;
        BigDecimal tongBaoHiem = BigDecimal.ZERO;
        BigDecimal tongBenhNhan = BigDecimal.ZERO;
        for (HoaDonDongDTO dongChiTiet : invoice.cacDong()) {
            if (!DonThuocVienPhiDongBo.DON_THUOC_DONG_CHI_TIET.equalsIgnoreCase(dongChiTiet.loaiMatHang())
                    && !"THUOC".equalsIgnoreCase(dongChiTiet.loaiMatHang())) {
                continue;
            }
            String thoMoTa = Objects.toString(dongChiTiet.moTa(), "").trim();
            String tenThuoc = thoMoTa;
            String donVi = "Viên";
            int lp = thoMoTa.lastIndexOf('(');
            int rp = thoMoTa.lastIndexOf(')');
            if (lp > 0 && rp == thoMoTa.length() - 1 && rp > lp + 1) {
                tenThuoc = thoMoTa.substring(0, lp).trim();
                donVi = thoMoTa.substring(lp + 1, rp).trim();
            }
            BigDecimal thanhTien = safeMoney(dongChiTiet.thanhTienDong());
            BigDecimal baoHiemPhan = coBaoHiem
                    ? thanhTien.multiply(hoaDonBaoHiem).divide(tongHoaDon, 0, RoundingMode.HALF_UP).min(thanhTien)
                    : BigDecimal.ZERO;
            BigDecimal benhNhanPhan = thanhTien.subtract(baoHiemPhan).max(BigDecimal.ZERO);
            cacDongChiTietHoaDon.add(new PhieuThanhToanThuocXemTruocKhung.DrugBillLine(
                    tenThuoc, donVi, safeMoney(dongChiTiet.soLuong()), safeMoney(dongChiTiet.donGia()),
                    thanhTien, baoHiemPhan, benhNhanPhan));
            tongTong = tongTong.add(thanhTien);
            tongBaoHiem = tongBaoHiem.add(baoHiemPhan);
            tongBenhNhan = tongBenhNhan.add(benhNhanPhan);
        }
        if (cacDongChiTietHoaDon.isEmpty()) return;

        String pid = info != null && info.maBenhNhan() != null && !info.maBenhNhan().isBlank()
                ? info.maBenhNhan() : String.valueOf(invoice.idBenhNhan());
        String tenBenhNhan = info != null && info.tenBenhNhan() != null && !info.tenBenhNhan().isBlank()
                ? info.tenBenhNhan() : patientNamesByVisitId.getOrDefault(invoice.idLuotKham(), "Bệnh nhân #" + invoice.idBenhNhan());
        String namSinh = info != null && info.ngaySinh() != null ? String.valueOf(info.ngaySinh().getYear()) : "";
        String gioiTinh = info == null ? "" : ("M".equalsIgnoreCase(info.gioiTinh()) ? "Nam" : "F".equalsIgnoreCase(info.gioiTinh()) ? "Nữ" : Objects.toString(info.gioiTinh(), ""));
        String diaChi = info != null ? Objects.toString(info.diaChi(), "") : "";
        String doiTuong = info != null && "BHYT".equalsIgnoreCase(info.doiTuong()) ? "Bảo hiểm" : "Viện phí";
        String bhytNo = info != null ? Objects.toString(info.soTheBHYT(), "") : "";
        LocalDate bhytExp = info != null ? info.ngayHetHanBHYT() : null;
        String khoaPhong = info != null
                ? (Objects.toString(info.phong(), "").isBlank() ? Objects.toString(info.khoa(), "") : info.phong())
                : "";
        String chanDoan = info != null ? Objects.toString(info.chanDoan(), "") : "";
        String coSo = info != null ? Objects.toString(info.tenCoSo(), "") : "";

        var hoaDonDuLieu = new PhieuThanhToanThuocXemTruocKhung.DrugBillData(
                coSo, pid, tenBenhNhan, namSinh, gioiTinh, diaChi, doiTuong,
                bhytNo, bhytExp, khoaPhong, chanDoan, LocalDateTime.now(),
                cacDongChiTietHoaDon, tongTong, tongBaoHiem, tongBenhNhan);
        PhieuThanhToanThuocXemTruocKhung.openXemTruocPhieuThanhToanThuoc(parent, hoaDonDuLieu);
    }

    /** Mở xem trước & in Phiếu Thu Tiền (dùng chung KhungXemTruocInChuan, ruột giấy là PhieuTaiChinhTrangIn). */
    public static void openPaymentReceipt(
            Component parent,
            HoaDonDTO invoice,
            BienNhanDTO receipt,
            String cashierName,
            Map<Integer, IThongTinVienPhiTheoLuotKhamRepository.ThongTin> visitDetails,
            Map<Integer, String> patientNamesByVisitId) {
        if (GraphicsEnvironment.isHeadless() || invoice == null || receipt == null) return;
        var info = visitDetails.get(invoice.idLuotKham());
        String maPhieu = "PT-" + receipt.id();
        String tenBN = info != null && info.tenBenhNhan() != null && !info.tenBenhNhan().isBlank()
                ? info.tenBenhNhan() : patientNamesByVisitId.getOrDefault(invoice.idLuotKham(), "Bệnh nhân #" + invoice.idBenhNhan());
        String maBN = info != null && info.maBenhNhan() != null && !info.maBenhNhan().isBlank()
                ? info.maBenhNhan() : String.valueOf(invoice.idBenhNhan());
        String khoa = info != null ? Objects.toString(info.khoa(), "") : "";
        String coSo = info != null && info.tenCoSo() != null && !info.tenCoSo().isBlank() ? info.tenCoSo() : "PHÒNG KHÁM CẦN THƠ";
        String method = receipt.phuongThucThanhToan() != null ? receipt.phuongThucThanhToan().name() : "TIEN_MAT";
        Map<String, String> chiTiet = new java.util.LinkedHashMap<>();
        chiTiet.put("Số hóa đơn", Objects.toString(invoice.soHoaDon(), "HD-" + invoice.id()));
        chiTiet.put("Ghi chú", Objects.toString(receipt.ghiChu(), "Thu tiền tại quầy thu ngân"));

        String sdt = info != null ? Objects.toString(info.soDienThoai(), "") : "";
        var phieu = new IPhieuBaoCaoRepository.Phieu(
                IPhieuBaoCaoRepository.Loai.PHIEU_THU,
                receipt.id(),
                invoice.idLuotKham(),
                maPhieu,
                receipt.thoiDiemThanhToan() != null ? receipt.thoiDiemThanhToan() : LocalDateTime.now(),
                method,
                maBN,
                tenBN,
                sdt,
                khoa,
                Objects.toString(cashierName, ""),
                safeMoney(invoice.tongSoTien()),
                safeMoney(receipt.soTien()),
                chiTiet);
        var data = new IPhieuBaoCaoRepository.PhieuTaiChinhIn(phieu, coSo);
        KhungXemTruocInChuan.openDialog(
                parent,
                "In — Phiếu thu tiền (" + maPhieu + ")",
                new PhieuTaiChinhTrangIn(data),
                1,
                "PhieuThu_" + maPhieu,
                "PhieuThu_" + maPhieu + ".pdf",
                false);
    }

    /** Mở xem trước & in Phiếu Hoàn Tiền (dùng chung KhungXemTruocInChuan, ruột giấy là PhieuTaiChinhTrangIn). */
    public static void openRefundReceipt(
            Component parent,
            HoaDonDTO invoice,
            BienNhanHoanTraDTO refund,
            String cashierName,
            Map<Integer, IThongTinVienPhiTheoLuotKhamRepository.ThongTin> visitDetails,
            Map<Integer, String> patientNamesByVisitId) {
        if (GraphicsEnvironment.isHeadless() || invoice == null || refund == null) return;
        var info = visitDetails.get(invoice.idLuotKham());
        String maPhieu = "PHT-" + refund.id();
        String tenBN = info != null && info.tenBenhNhan() != null && !info.tenBenhNhan().isBlank()
                ? info.tenBenhNhan() : patientNamesByVisitId.getOrDefault(invoice.idLuotKham(), "Bệnh nhân #" + invoice.idBenhNhan());
        String maBN = info != null && info.maBenhNhan() != null && !info.maBenhNhan().isBlank()
                ? info.maBenhNhan() : String.valueOf(invoice.idBenhNhan());
        String sdt = info != null ? Objects.toString(info.soDienThoai(), "") : "";
        String khoa = info != null ? Objects.toString(info.khoa(), "") : "";
        String coSo = info != null && info.tenCoSo() != null && !info.tenCoSo().isBlank() ? info.tenCoSo() : "PHÒNG KHÁM CẦN THƠ";
        String method = refund.phuongThucThanhToan() != null ? refund.phuongThucThanhToan().name() : "TIEN_MAT";
        Map<String, String> chiTiet = new java.util.LinkedHashMap<>();
        chiTiet.put("Số hóa đơn", Objects.toString(invoice.soHoaDon(), "HD-" + invoice.id()));
        chiTiet.put("Lý do", Objects.toString(refund.lyDo(), "Hoàn tiền chênh lệch viện phí"));

        var phieu = new IPhieuBaoCaoRepository.Phieu(
                IPhieuBaoCaoRepository.Loai.PHIEU_HOAN_TRA,
                refund.id(),
                invoice.idLuotKham(),
                maPhieu,
                refund.thoiDiemHoanTien() != null ? refund.thoiDiemHoanTien() : LocalDateTime.now(),
                method,
                maBN,
                tenBN,
                sdt,
                khoa,
                Objects.toString(cashierName, ""),
                safeMoney(invoice.tongSoTien()),
                safeMoney(refund.soTien()),
                chiTiet);
        var data = new IPhieuBaoCaoRepository.PhieuTaiChinhIn(phieu, coSo);
        KhungXemTruocInChuan.openDialog(
                parent,
                "In — Phiếu hoàn tiền (" + maPhieu + ")",
                new PhieuTaiChinhTrangIn(data),
                1,
                "PhieuHoanTien_" + maPhieu,
                "PhieuHoanTien_" + maPhieu + ".pdf",
                false);
    }
}
