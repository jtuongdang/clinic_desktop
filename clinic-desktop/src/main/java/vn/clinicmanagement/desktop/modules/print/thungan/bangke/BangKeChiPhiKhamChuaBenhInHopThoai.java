package vn.clinicmanagement.desktop.modules.print.thungan.bangke;

import vn.clinicmanagement.application.reports.print.PhieuInVienPhiDTO.BillingSlipData;


import javax.swing.*;
import java.awt.*;

/**
 * Cửa sổ Xem và In: "BẢNG KÊ CHI PHÍ KHÁM BỆNH" (Mẫu 01/KCCB chuẩn Bộ Y Tế).
 * Kích hoạt khi nhấn vào mục "Đăng Ký Khám Bệnh, Chữa Bệnh" từ Menu In.
 * Khớp 100% chi tiết trong ảnh chụp mẫu với cỡ chữ nâng cấp to rõ.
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
        Rectangle manHinh = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int chieuRong = Math.min(1260, Math.max(960, (int) Math.round(manHinh.width * 0.86)));
        int chieuCao = Math.min(860, Math.max(660, (int) Math.round(manHinh.height * 0.88)));
        setSize(chieuRong, chieuCao);
        setMinimumSize(new Dimension(920, 620));
        setLocationRelativeTo(owner);
        this.cmpInThuNganBangKeChiPhiVienPhiPhieu = new BangKeChiPhiKhamChuaBenhXemTruocKhung(data);
        setContentPane(cmpInThuNganBangKeChiPhiVienPhiPhieu);
    }

    // Lấy viện phí phiếu khung
    public BangKeChiPhiKhamChuaBenhXemTruocKhung getBillingSlipPanel() {
        return cmpInThuNganBangKeChiPhiVienPhiPhieu;
    }
}
