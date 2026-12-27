package vn.clinicmanagement.desktop.modules.print.thungan.bangke;

import vn.clinicmanagement.application.reports.print.PhieuInVienPhiDTO.BillingSlipData;
import vn.clinicmanagement.desktop.core.print.KhungXemTruocInChuan;

import javax.swing.*;
import java.awt.*;

/**
 * Cửa sổ Xem và In: "BẢNG KÊ CHI PHÍ KHÁM BỆNH" (Mẫu 01/KCCB chuẩn Bộ Y Tế).
 * Dùng chung KhungXemTruocInChuan đồng bộ với tất cả mẫu phiếu thu của Thu ngân.
 */
public class BangKeChiPhiKhamChuaBenhInHopThoai extends JDialog {
    public static final String TEN_PHIEU = "Bảng Kê Chi Phí Khám Chữa Bệnh";

    private final BangKeChiPhiKhamChuaBenhXemTruocKhung cmpInThuNganBangKeChiPhiVienPhiPhieu;

    public BangKeChiPhiKhamChuaBenhInHopThoai(Window owner) {
        this(owner, null);
    }

    public BangKeChiPhiKhamChuaBenhInHopThoai(Window owner, BillingSlipData data) {
        super(owner,
                data != null && data.tenBenhNhan() != null && !data.tenBenhNhan().isBlank()
                        ? "In — " + TEN_PHIEU + " (01/KCCB) — " + data.tenBenhNhan() + " | Mã VP: " + data.maPhi()
                        : "In — " + TEN_PHIEU + " (Mẫu 01/KCCB)",
                ModalityType.MODELESS);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        this.cmpInThuNganBangKeChiPhiVienPhiPhieu = new BangKeChiPhiKhamChuaBenhXemTruocKhung(data);
        String code = data != null && data.maPhi() != null && !data.maPhi().isBlank()
                ? data.maPhi().replaceAll("[^A-Za-z0-9_-]", "_") : "01_KCCB";
        KhungXemTruocInChuan khung = new KhungXemTruocInChuan(
                cmpInThuNganBangKeChiPhiVienPhiPhieu.toPrintable(),
                cmpInThuNganBangKeChiPhiVienPhiPhieu.getPaperPageCount(),
                "BangKe_01_KCCB_" + code,
                "BangKe_01_KCCB_" + code + ".pdf",
                false,
                null);
        setContentPane(khung);
        setBounds(KhungXemTruocInChuan.usableBounds(owner));
        SwingUtilities.invokeLater(khung::refreshPreview);
    }

    // Lấy viện phí phiếu khung
    public BangKeChiPhiKhamChuaBenhXemTruocKhung getBillingSlipPanel() {
        return cmpInThuNganBangKeChiPhiVienPhiPhieu;
    }
}
