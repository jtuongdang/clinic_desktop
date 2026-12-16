package vn.clinicmanagement.desktop.modules.print.billing;

import vn.clinicmanagement.application.reports.PhieuInVienPhiDuLieu.BillingSlipData;


import vn.clinicmanagement.desktop.modules.print.examination.*;
import javax.swing.*;
import java.awt.*;

/**
 * Cửa sổ Xem và In: "BẢNG KÊ CHI PHÍ KHÁM BỆNH" (Mẫu 01/KCCB chuẩn Bộ Y Tế).
 * Kích hoạt khi nhấn vào mục "Đăng Ký Khám Bệnh, Chữa Bệnh" từ Menu In.
 * Khớp 100% chi tiết trong ảnh chụp mẫu với cỡ chữ nâng cấp to rõ.
 */
public class YTeVienPhiPhieuHopThoai extends JDialog {

    private final YTeVienPhiPhieuDesktop billingSlipPanel;

    public YTeVienPhiPhieuHopThoai(Window owner) {
        this(owner, null);
    }

    public YTeVienPhiPhieuHopThoai(Window owner, BillingSlipData data) {
        super(owner,
                data != null && data.patientName() != null && !data.patientName().isBlank()
                        ? "Bảng kê chi phí khám bệnh, chữa bệnh (01/KCCB) — " + data.patientName() + " | Mã VP: " + data.feeCode()
                        : "Bảng kê chi phí khám bệnh, chữa bệnh (Mẫu 01/KCCB)",
                ModalityType.MODELESS);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int width = Math.min(1260, Math.max(960, (int) Math.round(screen.width * 0.86)));
        int height = Math.min(860, Math.max(660, (int) Math.round(screen.height * 0.88)));
        setSize(width, height);
        setMinimumSize(new Dimension(920, 620));
        setLocationRelativeTo(owner);
        this.billingSlipPanel = new YTeVienPhiPhieuDesktop(data);
        setContentPane(billingSlipPanel);
    }

    // Lấy viện phí phiếu khung
    public YTeVienPhiPhieuDesktop getBillingSlipPanel() {
        return billingSlipPanel;
    }
}
