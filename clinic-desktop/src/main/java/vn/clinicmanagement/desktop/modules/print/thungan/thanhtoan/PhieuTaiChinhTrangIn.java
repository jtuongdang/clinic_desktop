package vn.clinicmanagement.desktop.modules.print.thungan.thanhtoan;

import vn.clinicmanagement.application.reports.interfaces.IPhieuBaoCaoRepository.Loai;
import vn.clinicmanagement.application.reports.interfaces.IPhieuBaoCaoRepository.PhieuTaiChinhIn;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.print.reception.SoTienBangChu;
import vn.clinicmanagement.domain.common.enums.PhuongThucThanhToan;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.LineBreakMeasurer;
import java.awt.font.TextAttribute;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.awt.print.PageFormat;
import java.awt.print.Paper;
import java.awt.print.Printable;
import java.text.AttributedString;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/** Một bố cục dùng chung cho bản xem trước và dữ liệu gửi máy in. */
public final class PhieuTaiChinhTrangIn implements Printable {
    private static final int CHIEU_RONG_GIAY = 420;
    private static final int CHIEU_CAO_GIAY = 595;
    private static final int LE = 27;
    private static final int CHIEU_RONG_THANH_VIEN = CHIEU_RONG_GIAY - 2 * LE;
    private static final Color TIEU_DE_BANG = new Color(216, 216, 216);
    private static final Font THAN = UngDungPhongChu.printFont(Font.PLAIN, 12);
    private static final Font NHAN_THANH_VIEN = THAN.deriveFont(Font.BOLD);
    private static final Font TIEU_DE = NHAN_THANH_VIEN.deriveFont(18f);
    private static final Font NGAY_KIEU_CHU = THAN.deriveFont(Font.ITALIC, 11f);
    private static final Locale TIENG_VIET = Locale.forLanguageTag("vi-VN");
    private static final DateTimeFormatter NGAY_THANH_VIEN2 = DateTimeFormatter.ofPattern(
            "HH:mm:ss, 'ngày' dd 'tháng' MM 'năm' uuuu", TIENG_VIET);

    record Field(String label, String value) {}
    private final String tieuDeThanhVien;
    private final String maThanhVien;
    private final String ngayThanhVien;
    private final String coSoThanhVien;
    private final String khoaThanhVien;
    private final List<Field> cacTruongThanhVien;
    private final Field ghiChuThanhVien;
    private final Field soTienThanhVien;
    private final String soTienInCacTu;
    private final String vaiTroBenChiTra;
    private final String vaiTroNhanSu;
    private final String nhanSuThanhVien;

    public PhieuTaiChinhTrangIn(PhieuTaiChinhIn data) {
        var phieu2 = data.phieu();
        boolean phieuThu = phieu2.loai() == Loai.PHIEU_THU;
        if (!phieuThu && phieu2.loai() != Loai.PHIEU_HOAN_TRA) {
            throw new IllegalArgumentException("Loại phiếu tài chính không hợp lệ.");
        }
        tieuDeThanhVien = phieuThu ? "PHIẾU THU TIỀN" : "PHIẾU HOÀN TIỀN";
        maThanhVien = "Mã phiếu: " + phieu2.ma();
        ngayThanhVien = phieu2.ngay().format(NGAY_THANH_VIEN2);
        coSoThanhVien = display(data.tenCoSo()).toUpperCase(TIENG_VIET);
        khoaThanhVien = display(phieu2.khoa());
        vaiTroNhanSu = phieuThu ? "Người thu tiền" : "Người hoàn tiền";
        vaiTroBenChiTra = phieuThu ? "Người nộp tiền" : "Người nhận tiền";
        nhanSuThanhVien = display(phieu2.nguoiTao());
        ghiChuThanhVien = new Field(phieuThu ? "Ghi chú" : "Lý do hoàn",
                display(phieu2.chiTiet().get(phieuThu ? "Ghi chú" : "Lý do")));
        cacTruongThanhVien = List.of(
                new Field("Họ và tên", display(phieu2.tenBenhNhan())),
                new Field("Mã người bệnh", display(phieu2.maBenhNhan())),
                new Field("Số hóa đơn", display(phieu2.chiTiet().get("Số hóa đơn"))),
                new Field("Mã lượt khám", Integer.toString(phieu2.idLuotKham())),
                new Field("Hình thức", method(phieu2.trangThai())),
                new Field(vaiTroNhanSu, nhanSuThanhVien));
        NumberFormat tien = NumberFormat.getNumberInstance(TIENG_VIET);
        tien.setMinimumFractionDigits(2);
        tien.setMaximumFractionDigits(2);
        soTienThanhVien = new Field(phieuThu ? "Số tiền thu" : "Số tiền hoàn", tien.format(phieu2.daThanhToan()) + " ₫");
        soTienInCacTu = SoTienBangChu.read(phieu2.daThanhToan());
    }

    // Xử lý tiêu đề
    String title() { return tieuDeThanhVien; }
    // Xử lý mã
    String code() { return maThanhVien; }
    // Xử lý ngày
    String date() { return ngayThanhVien; }
    // Xử lý các ô nhập
    List<Field> fields() { return cacTruongThanhVien; }
    // Xử lý ghi chú
    Field note() { return ghiChuThanhVien; }
    // Xử lý số tiền
    Field amount() { return soTienThanhVien; }
    // Xử lý số tiền trong words
    String amountInWords() { return soTienInCacTu; }

    // Xử lý trang format
    static PageFormat pageFormat() {
        Paper giay = new Paper();
        giay.setSize(CHIEU_RONG_GIAY, CHIEU_CAO_GIAY);
        giay.setImageableArea(LE, LE, CHIEU_RONG_THANH_VIEN, CHIEU_CAO_GIAY - 2 * LE);
        PageFormat dinhDang = new PageFormat();
        dinhDang.setPaper(giay);
        return dinhDang;
    }

    // Vẽ nội dung trang khi thực hiện in
    @Override
    public int print(Graphics graphics, PageFormat format, int pageIndex) {
        if (pageIndex != 0 || format.getImageableWidth() <= 0 || format.getImageableHeight() <= 0) {
            return NO_SUCH_PAGE;
        }
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            double chieuCao = layout(g, false);
            double tyLe = Math.min(1, Math.min(format.getImageableWidth() / CHIEU_RONG_THANH_VIEN, format.getImageableHeight() / chieuCao));
            g.translate(format.getImageableX() + (format.getImageableWidth() - CHIEU_RONG_THANH_VIEN * tyLe) / 2,
                    format.getImageableY());
            g.scale(tyLe, tyLe);
            layout(g, true);
        } finally {
            g.dispose();
        }
        return PAGE_EXISTS;
    }

    // Xem trước
    BufferedImage preview(double scale) {
        var hinhAnh = new BufferedImage((int) Math.ceil(CHIEU_RONG_GIAY * scale),
                (int) Math.ceil(CHIEU_CAO_GIAY * scale), BufferedImage.TYPE_INT_RGB);
        var doHoa = hinhAnh.createGraphics();
        try {
            doHoa.setColor(Color.WHITE);
            doHoa.fillRect(0, 0, hinhAnh.getWidth(), hinhAnh.getHeight());
            doHoa.scale(scale, scale);
            print(doHoa, pageFormat(), 0);
        } finally {
            doHoa.dispose();
        }
        return hinhAnh;
    }

    // Sắp xếp bố cục
    private float layout(Graphics2D g, boolean paint) {
        int chieuRongMa = 128;
        float tieuDe = text(g, coSoThanhVien, NHAN_THANH_VIEN, 0, 6, CHIEU_RONG_THANH_VIEN - chieuRongMa - 10, Align.LEFT, paint);
        tieuDe = text(g, khoaThanhVien, THAN, 0, tieuDe, CHIEU_RONG_THANH_VIEN - chieuRongMa - 10, Align.LEFT, paint);
        float maDuoi = text(g, maThanhVien, NHAN_THANH_VIEN, CHIEU_RONG_THANH_VIEN - chieuRongMa, 6, chieuRongMa, Align.RIGHT, paint);
        float y = text(g, tieuDeThanhVien, TIEU_DE, 0, Math.max(tieuDe, maDuoi) + 10, CHIEU_RONG_THANH_VIEN, Align.CENTER, paint) + 13;

        for (int chiSo = 0; chiSo < cacTruongThanhVien.size(); chiSo++) {
            Field truong = cacTruongThanhVien.get(chiSo);
            float nhanDuoi = text(g, truong.label() + ":", THAN, 0, y, 96, Align.LEFT, paint);
            Font giaTriKieuChu = chiSo == 0 ? NHAN_THANH_VIEN : THAN;
            float giaTriDuoi = text(g, truong.value(), giaTriKieuChu, 100, y, CHIEU_RONG_THANH_VIEN - 100, Align.LEFT, paint);
            y = Math.max(nhanDuoi, giaTriDuoi) + 3;
        }

        y = drawAmountTable(g, y + 7, paint);
        y = text(g, "Bằng chữ: " + soTienInCacTu, THAN, 0, y + 9, CHIEU_RONG_THANH_VIEN, Align.LEFT, paint) + 15;

        int cot = CHIEU_RONG_THANH_VIEN / 2;
        float ngayDuoi = text(g, ngayThanhVien, NGAY_KIEU_CHU, cot - 30, y, cot + 30, Align.CENTER, paint);
        float trai = text(g, vaiTroBenChiTra, NHAN_THANH_VIEN, 0, ngayDuoi + 1, cot, Align.CENTER, paint);
        float phai = text(g, vaiTroNhanSu, NHAN_THANH_VIEN, cot, ngayDuoi + 1, cot, Align.CENTER, paint);
        y = Math.max(trai, phai);
        text(g, "(Ký, ghi rõ họ tên)", NGAY_KIEU_CHU, 0, y, cot, Align.CENTER, paint);
        y = text(g, "(Ký, ghi rõ họ tên)", NGAY_KIEU_CHU, cot, y, cot, Align.CENTER, paint) + 33;
        return text(g, nhanSuThanhVien, THAN, cot, y, cot, Align.CENTER, paint) + 2;
    }

    // Vẽ số tiền bảng
    private float drawAmountTable(Graphics2D g, float top, boolean paint) {
        int vachNgan = 244;
        float tieuDeDuoi = top + 25;
        if (paint) {
            g.setColor(TIEU_DE_BANG);
            g.fill(new Rectangle2D.Float(0, top, CHIEU_RONG_THANH_VIEN, tieuDeDuoi - top));
        }
        text(g, "Nội dung", NHAN_THANH_VIEN, 0, top + 4, vachNgan, Align.CENTER, paint);
        text(g, soTienThanhVien.label(), NHAN_THANH_VIEN, vachNgan, top + 4, CHIEU_RONG_THANH_VIEN - vachNgan, Align.CENTER, paint);
        float ghiChuDuoi = text(g, ghiChuThanhVien.label() + ": " + ghiChuThanhVien.value(), THAN, 7, tieuDeDuoi + 5,
                vachNgan - 14, Align.LEFT, paint);
        int chieuRongSoTien = CHIEU_RONG_THANH_VIEN - vachNgan - 14;
        double tamUng = NHAN_THANH_VIEN.getStringBounds(soTienThanhVien.value(), g.getFontRenderContext()).getWidth();
        Font soTienKieuChu = NHAN_THANH_VIEN.deriveFont((float) (NHAN_THANH_VIEN.getSize2D() * Math.min(1, (chieuRongSoTien - 1) / tamUng)));
        float soTienDuoi = text(g, soTienThanhVien.value(), soTienKieuChu, vachNgan + 7, tieuDeDuoi + 5,
                chieuRongSoTien, Align.RIGHT, paint);
        float duoi = Math.max(ghiChuDuoi, soTienDuoi) + 5;
        if (paint) {
            g.setColor(Color.BLACK);
            g.draw(new Rectangle2D.Float(0, top, CHIEU_RONG_THANH_VIEN, duoi - top));
            g.draw(new Line2D.Float(0, tieuDeDuoi, CHIEU_RONG_THANH_VIEN, tieuDeDuoi));
            g.draw(new Line2D.Float(vachNgan, top, vachNgan, duoi));
        }
        return duoi;
    }

    private enum Align { LEFT, CENTER, RIGHT }

    // Xử lý chuỗi hiển thị
    private static float text(Graphics2D g, String text, Font font, int x, float y, int width,
                              Align align, boolean paint) {
        g.setColor(Color.BLACK);
        for (String doanVan : text.split("\\R", -1)) {
            if (doanVan.isBlank()) {
                y += font.getSize2D();
                continue;
            }
            var attributed = new AttributedString(doanVan);
            attributed.addAttribute(TextAttribute.FONT, font);
            var cacDongChiTiet = new LineBreakMeasurer(attributed.getIterator(), g.getFontRenderContext());
            while (cacDongChiTiet.getPosition() < doanVan.length()) {
                var dongChiTiet = cacDongChiTiet.nextLayout(width);
                y += dongChiTiet.getAscent();
                if (paint) {
                    float doLech = switch (align) {
                        case LEFT -> 0;
                        case CENTER -> (width - dongChiTiet.getAdvance()) / 2;
                        case RIGHT -> width - dongChiTiet.getAdvance();
                    };
                    dongChiTiet.draw(g, x + doLech, y);
                }
                y += dongChiTiet.getDescent() + dongChiTiet.getLeading() + 2;
            }
        }
        return y;
    }

    // Xử lý method
    private static String method(String code) {
        if (code == null || code.isBlank()) return "—";
        try {
            return PhuongThucThanhToan.valueOf(code).getDescription();
        } catch (IllegalArgumentException ex) {
            return code;
        }
    }

    // Hiển thị
    private static String display(String value) {
        return value == null || value.isBlank() ? "—" : value.strip();
    }
}
