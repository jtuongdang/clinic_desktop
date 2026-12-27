package vn.clinicmanagement.desktop.modules.print.khambenh.xutri;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.print.PhieuInUi;
import vn.clinicmanagement.desktop.core.print.ThongTinCoSoIn;
import javax.swing.*;
import java.awt.*;
import java.awt.font.*;
import java.text.AttributedString;
import java.util.ArrayList;
import java.util.List;

/** Phiếu ghi nhận chỉ định chuyển tuyến; dữ liệu được lấy từ xử trí đã lưu. */
public final class InPhieuChiDinhChuyenTuyen {
    private InPhieuChiDinhChuyenTuyen() {}

    public static void openHoTroInPhieuChuyenTuyen(Window owner, String code, String name, String diagnosis,
            String destination, String reason, String instructions) {
        if (GraphicsEnvironment.isHeadless()) return;
        var cacTrang = pages(code, name, diagnosis, destination, reason, instructions);
        String safeCode = safe(code).isBlank() ? "ChuyenTuyen" : safe(code).replaceAll("[^a-zA-Z0-9_-]", "_");
        vn.clinicmanagement.desktop.core.print.KhungXemTruocInChuan.openDialog(
                owner,
                "In — Phiếu chỉ định chuyển tuyến",
                vn.clinicmanagement.desktop.core.print.KhungXemTruocInChuan.componentsPrintable(cacTrang),
                Math.max(1, cacTrang.size()),
                "ChuyenTuyen_" + safeCode,
                "ChuyenTuyen_" + safeCode + ".pdf",
                false);
    }

    static List<JComponent> pages(String code, String name, String diagnosis,
            String destination, String reason, String instructions) {
        String vanBan = ThongTinCoSoIn.current().upperFacilityName() + "\n\nPHIẾU CHỈ ĐỊNH CHUYỂN TUYẾN\n\n"
                + "Mã người bệnh: " + safe(code) + "\nHọ tên: " + safe(name)
                + "\n\nCơ sở tiếp nhận: " + safe(destination) + "\n\nChẩn đoán: " + safe(diagnosis)
                + "\n\nLý do chuyển tuyến: " + safe(reason) + "\n\nLời dặn: " + safe(instructions)
                + "\n\nBÁC SĨ CHỈ ĐỊNH\n(Ký, ghi rõ họ tên)";
        Font kieuChu = UngDungPhongChu.printFont(Font.PLAIN, 15);
        var cacChiSo = new FontRenderContext(null, true, true);
        List<TextLayout> cacDongChiTiet = new ArrayList<>();
        for (String doanVan : vanBan.split("\\R", -1)) {
            var styled = new AttributedString(doanVan.isEmpty() ? " " : doanVan);
            styled.addAttribute(java.awt.font.TextAttribute.FONT, kieuChu);
            var boDo = new LineBreakMeasurer(styled.getIterator(), cacChiSo);
            while (boDo.getPosition() < styled.getIterator().getEndIndex()) cacDongChiTiet.add(boDo.nextLayout(662));
        }
        List<JComponent> cacTrang = new ArrayList<>();
        for (int doLech = 0; doLech < cacDongChiTiet.size(); doLech += 43) {
            var cacDongChiTietTuoiBenhNhan = List.copyOf(cacDongChiTiet.subList(doLech, Math.min(cacDongChiTiet.size(), doLech + 43)));
            int soTuoiBenhNhan = cacTrang.size() + 1;
            JComponent cmpInKhamBenhPhieuChiDinhChuyenTuoiBenhNhan = new JPanel() {
                @Override protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    var g2 = (Graphics2D) g.create();
                    g2.setColor(Color.BLACK);
                    g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                    float baseline = 64;
                    for (TextLayout dongChiTiet : cacDongChiTietTuoiBenhNhan) { dongChiTiet.draw(g2, 44, baseline); baseline += 22; }
                    g2.setFont(kieuChu.deriveFont(11f));
                    g2.drawString("Trang " + soTuoiBenhNhan, 650, 1020);
                    g2.dispose();
                }
            };
            cmpInKhamBenhPhieuChiDinhChuyenTuoiBenhNhan.setBackground(Color.WHITE);
            cmpInKhamBenhPhieuChiDinhChuyenTuoiBenhNhan.setPreferredSize(new Dimension(750, 1061));
            cmpInKhamBenhPhieuChiDinhChuyenTuoiBenhNhan.setSize(cmpInKhamBenhPhieuChiDinhChuyenTuoiBenhNhan.getPreferredSize());
            cmpInKhamBenhPhieuChiDinhChuyenTuoiBenhNhan.setMinimumSize(cmpInKhamBenhPhieuChiDinhChuyenTuoiBenhNhan.getPreferredSize());
            cmpInKhamBenhPhieuChiDinhChuyenTuoiBenhNhan.setMaximumSize(cmpInKhamBenhPhieuChiDinhChuyenTuoiBenhNhan.getPreferredSize());
            cacTrang.add(cmpInKhamBenhPhieuChiDinhChuyenTuoiBenhNhan);
        }
        return cacTrang;
    }
    private static String safe(String value) { return value == null ? "" : value; }
}
