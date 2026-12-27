package vn.clinicmanagement.desktop.modules.print.khambenh.benhan;

import vn.clinicmanagement.application.reports.interfaces.IDocBenhAnDienTu.RecordData;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import javax.swing.JComponent;
import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.font.LineBreakMeasurer;
import java.awt.font.TextAttribute;
import java.awt.font.TextLayout;
import java.text.AttributedString;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Bố cục A4 của Bệnh án ngoại trú cho bản xem theo lượt đã lưu. */
public final class BenhAnNgoaiTruTrangIn {
    private static final int CHIEU_RONG_TUOI_BENH_NHAN = 750;
    private static final int CHIEU_CAO_TUOI_BENH_NHAN = 1061;
    private static final int LE = 35;
    private static final int THAN_TREN = 121;
    private static final int THAN_DUOI = CHIEU_CAO_TUOI_BENH_NHAN - 52;
    private static final Font THAN = UngDungPhongChu.printFont(Font.PLAIN, 13);
    private static final Font MUC = UngDungPhongChu.printFont(Font.BOLD, 13);
    private static final Font TIEU_DE = UngDungPhongChu.printFont(Font.BOLD, 19);
    private static final FontRenderContext CAC_CHI_SO = new FontRenderContext(null, true, true);

    private BenhAnNgoaiTruTrangIn() {}

    // Xử lý các trang
    public static List<JComponent> pages(RecordData record) {
        var d = record.chungTu();
        List<Line> cacDongChiTiet = new ArrayList<>();
        append(cacDongChiTiet, "I. HÀNH CHÍNH", MUC);
        append(cacDongChiTiet, "Họ tên người bệnh: " + d.tenBenhNhan(), THAN);
        append(cacDongChiTiet, "Mã bệnh nhân: " + d.maBenhNhan() + "    Năm sinh: " + d.namSinh()
                + "    Giới tính: " + d.gioiTinh(), THAN);
        field(cacDongChiTiet, "Địa chỉ", d.diaChi());
        field(cacDongChiTiet, "Số thẻ BHYT", d.bhyt());
        append(cacDongChiTiet, "II. LÝ DO ĐẾN KHÁM VÀ BỆNH SỬ", MUC);
        field(cacDongChiTiet, "Lý do đến khám", d.lyDo());
        field(cacDongChiTiet, "Quá trình bệnh lý", d.tienSuBenh());
        field(cacDongChiTiet, "Tiền sử bản thân", d.tienSuBanThan());
        field(cacDongChiTiet, "Tiền sử gia đình", d.tienSuGiaDinh());
        append(cacDongChiTiet, "III. KHÁM BỆNH VÀ CHẨN ĐOÁN", MUC);
        field(cacDongChiTiet, "Khám lâm sàng", d.khamBenh());
        field(cacDongChiTiet, "Chẩn đoán", d.chanDoan());
        field(cacDongChiTiet, "Tóm tắt bệnh án", d.tomTat());
        field(cacDongChiTiet, "Hướng điều trị và lời dặn", d.keHoachDieuTri());

        List<List<Line>> noiDung = new ArrayList<>();
        List<Line> tuoiBenhNhan = new ArrayList<>();
        float y = THAN_TREN;
        for (Line dongChiTiet : cacDongChiTiet) {
            if (y + dongChiTiet.height() > THAN_DUOI && !tuoiBenhNhan.isEmpty()) {
                noiDung.add(List.copyOf(tuoiBenhNhan));
                tuoiBenhNhan.clear();
                y = THAN_TREN;
            }
            tuoiBenhNhan.add(dongChiTiet);
            y += dongChiTiet.height();
        }
        noiDung.add(List.copyOf(tuoiBenhNhan));

        List<JComponent> cacTrang = new ArrayList<>();
        for (int i = 0; i < noiDung.size(); i++) {
            cacTrang.add(new Paper(record, noiDung.get(i), i + 1, noiDung.size()));
        }
        return List.copyOf(cacTrang);
    }

    // Tạo ô nhập
    private static void field(List<Line> lines, String label, String value) {
        append(lines, label + ": " + (value == null || value.isBlank() ? "—" : value), THAN);
    }

    // Thêm
    private static void append(List<Line> lines, String text, Font font) {
        for (String doanVan : text.split("\\R", -1)) {
            String rendered = doanVan.isEmpty() ? " " : doanVan;
            var attributed = new AttributedString(rendered);
            attributed.addAttribute(TextAttribute.FONT, font);
            var boDo = new LineBreakMeasurer(attributed.getIterator(), CAC_CHI_SO);
            while (boDo.getPosition() < rendered.length()) {
                int batDau = boDo.getPosition();
                TextLayout boCuc = boDo.nextLayout(CHIEU_RONG_TUOI_BENH_NHAN - 2 * LE);
                lines.add(new Line(boCuc, rendered.substring(batDau, boDo.getPosition())));
            }
        }
    }

    private record Line(TextLayout layout, String text) {
        // Xử lý chiều cao
        float height() { return layout.getAscent() + layout.getDescent() + layout.getLeading() + 5; }
    }

    private static final class Paper extends JPanel {
        private final RecordData banGhiThanhVien;
        private final List<Line> cacDongChiTietThanhVien;
        private final String chanTrangThanhVien;

        private Paper(RecordData record, List<Line> lines, int page, int count) {
            this.banGhiThanhVien = record;
            this.cacDongChiTietThanhVien = lines;
            this.chanTrangThanhVien = "Trang " + page + "/" + count;
            var kichThuoc = new Dimension(CHIEU_RONG_TUOI_BENH_NHAN, CHIEU_CAO_TUOI_BENH_NHAN);
            setPreferredSize(kichThuoc);
            setMinimumSize(kichThuoc);
            setMaximumSize(kichThuoc);
            setSize(kichThuoc);
            setBackground(Color.WHITE);
            getAccessibleContext().setAccessibleName(record.chungTu().soBenhAn() + " " + chanTrangThanhVien + " "
                    + String.join("\n", lines.stream().map(Line::text).toList()));
        }

        // Vẽ giao diện thành phần
        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g.setColor(Color.BLACK);
                g.setFont(MUC);
                g.drawString(banGhiThanhVien.tenCoSo().toUpperCase(Locale.ROOT), LE, 32);
                String tieuDe = banGhiThanhVien.ngoaiTru() ? "BỆNH ÁN NGOẠI TRÚ" : "HỒ SƠ KHÁM BỆNH";
                g.setFont(TIEU_DE);
                g.drawString(tieuDe, (CHIEU_RONG_TUOI_BENH_NHAN - g.getFontMetrics().stringWidth(tieuDe)) / 2, 68);
                g.setFont(THAN);
                String so = "Số hồ sơ: " + banGhiThanhVien.chungTu().soBenhAn();
                g.drawString(so, (CHIEU_RONG_TUOI_BENH_NHAN - g.getFontMetrics().stringWidth(so)) / 2, 91);
                g.drawLine(LE, 104, CHIEU_RONG_TUOI_BENH_NHAN - LE, 104);
                float y = THAN_TREN;
                for (Line dongChiTiet : cacDongChiTietThanhVien) {
                    dongChiTiet.layout().draw(g, LE, y + dongChiTiet.layout().getAscent());
                    y += dongChiTiet.height();
                }
                g.drawString(chanTrangThanhVien, CHIEU_RONG_TUOI_BENH_NHAN - LE - g.getFontMetrics().stringWidth(chanTrangThanhVien), CHIEU_CAO_TUOI_BENH_NHAN - 27);
            } finally {
                g.dispose();
            }
        }
    }
}
