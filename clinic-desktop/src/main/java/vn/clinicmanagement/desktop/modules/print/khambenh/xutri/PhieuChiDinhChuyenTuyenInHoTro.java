package vn.clinicmanagement.desktop.modules.print.khambenh.xutri;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.print.PhieuInKhungHoTro;
import vn.clinicmanagement.desktop.core.print.ThongTinCoSoIn;
import javax.swing.*;
import java.awt.*;
import java.awt.font.*;
import java.text.AttributedString;
import java.util.ArrayList;
import java.util.List;

/** Phiếu ghi nhận chỉ định chuyển tuyến; dữ liệu được lấy từ xử trí đã lưu. */
public final class PhieuChiDinhChuyenTuyenInHoTro {
    private PhieuChiDinhChuyenTuyenInHoTro() {}

    public static void moHoTroInPhieuChuyenTuyen(Window owner, String code, String name, String diagnosis,
            String destination, String reason, String instructions) {
        if (GraphicsEnvironment.isHeadless()) return;
        var cacTrang = pages(code, name, diagnosis, destination, reason, instructions);
        var hopThoai = new JDialog(owner, "In — Phiếu chỉ định chuyển tuyến", Dialog.ModalityType.MODELESS);
        hopThoai.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        var pnlInKhamBenhPhieuChiDinhChuyenNoiDung = new JPanel(new BorderLayout());
        var pnlInKhamBenhPhieuChiDinhChuyenCongCu = PhieuInKhungHoTro.createPreviewToolbar("Phiếu chỉ định chuyển tuyến", "In",
                () -> PhieuInKhungHoTro.printPages(hopThoai, cacTrang, "ChuyenTuyen_" + code, hopThoai::isDisplayable), hopThoai::dispose);
        var btnInKhamBenhPhieuChiDinhChuyenXuatPDF = new JButton("Xuất PDF");
        btnInKhamBenhPhieuChiDinhChuyenXuatPDF.addActionListener(e -> PhieuInKhungHoTro.exportPagesAsPdf(hopThoai, cacTrang, "ChuyenTuyen_" + code + ".pdf"));
        var pnlInKhamBenhPhieuChiDinhChuyenHanhDong = (JPanel) ((BorderLayout) pnlInKhamBenhPhieuChiDinhChuyenCongCu.getLayout()).getLayoutComponent(BorderLayout.EAST);
        pnlInKhamBenhPhieuChiDinhChuyenHanhDong.add(btnInKhamBenhPhieuChiDinhChuyenXuatPDF, 1);
        pnlInKhamBenhPhieuChiDinhChuyenNoiDung.add(pnlInKhamBenhPhieuChiDinhChuyenCongCu, BorderLayout.NORTH);
        var pnlInKhamBenhPhieuChiDinhChuyenNganXep = new JPanel();
        pnlInKhamBenhPhieuChiDinhChuyenNganXep.setLayout(new BoxLayout(pnlInKhamBenhPhieuChiDinhChuyenNganXep, BoxLayout.Y_AXIS));
        pnlInKhamBenhPhieuChiDinhChuyenNganXep.setBackground(new Color(115, 120, 128));
        for (JComponent cmpInKhamBenhPhieuChiDinhChuyenTuoiBenhNhan2 : cacTrang) { pnlInKhamBenhPhieuChiDinhChuyenNganXep.add(cmpInKhamBenhPhieuChiDinhChuyenTuoiBenhNhan2); pnlInKhamBenhPhieuChiDinhChuyenNganXep.add(Box.createVerticalStrut(12)); }
        pnlInKhamBenhPhieuChiDinhChuyenNoiDung.add(new JScrollPane(pnlInKhamBenhPhieuChiDinhChuyenNganXep), BorderLayout.CENTER);
        hopThoai.setContentPane(pnlInKhamBenhPhieuChiDinhChuyenNoiDung);
        hopThoai.setSize(850, 820);
        hopThoai.setLocationRelativeTo(owner);
        hopThoai.setVisible(true);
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
