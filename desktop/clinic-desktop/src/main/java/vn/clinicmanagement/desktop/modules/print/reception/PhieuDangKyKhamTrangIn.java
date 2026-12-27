package vn.clinicmanagement.desktop.modules.print.reception;

import vn.clinicmanagement.application.reception.print.PhieuDangKyKhamDTO;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import java.awt.*;
import java.awt.print.*;
import java.awt.image.BufferedImage;
import java.text.DecimalFormat;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;

/** màng hình xem trước In phiếu dk kham xem trước, máy in và PDF. */
public final class PhieuDangKyKhamTrangIn implements Printable {
    public static final int CHIEU_RONG_THANH_VIEN = 821, CHIEU_CAO = 1166;
    private final PhieuDangKyKhamDTO duLieuThanhVien;
    public PhieuDangKyKhamTrangIn(PhieuDangKyKhamDTO data) { this.duLieuThanhVien = Objects.requireNonNull(data); }
    // Xử lý dữ liệu
    public PhieuDangKyKhamDTO data() { return duLieuThanhVien; }
    // Xử lý trang số lượng
    public int pageCount() { return Math.max(1, (duLieuThanhVien.cacDichVu().size() + 5) / 6); }
    // Lấy giá trị an toàn
    private static String safe(String value) { return value == null ? "" : value; }
    // Xử lý phông chữ
    private static Font font(int style, int size) { return UngDungPhongChu.printFont(style, size); }
    // Căn vừa
    private static void fit(Graphics2D g, String text, int x, int y, int width, int style, int size, boolean center) {
        text = safe(text); Font f = font(style, size); int thucTe = g.getFontMetrics(f).stringWidth(text);
        if (thucTe > width) f = f.deriveFont(java.awt.geom.AffineTransform.getScaleInstance(width / (double) thucTe, 1));
        g.setFont(f); g.drawString(text, center ? x + (width - g.getFontMetrics().stringWidth(text)) / 2 : x, y);
    }
    // Bọc giao diện
    private static List<String> wrap(Graphics2D g, String value, int width) {
        List<String> cacDongChiTiet = new ArrayList<>(); String hienTai = "";
        for (String tu : safe(value).split("\\s+")) {
            if (!hienTai.isEmpty() && g.getFontMetrics().stringWidth(hienTai + " " + tu) > width) { cacDongChiTiet.add(hienTai); hienTai = tu; }
            else hienTai = hienTai.isEmpty() ? tu : hienTai + " " + tu;
        }
        if (!hienTai.isEmpty()) cacDongChiTiet.add(hienTai);
        return cacDongChiTiet;
    }
    // Xử lý tiền
    public static String money(java.math.BigDecimal value) {
        if (value == null) return "Chưa chốt giá";
        return new DecimalFormat("#,##0.##", java.text.DecimalFormatSymbols.getInstance(Locale.US)).format(value);
    }
    // Vẽ hiển thị thành phần trên giao diện
    public void paint(Graphics2D original, int page) {
        Graphics2D g = (Graphics2D) original.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(Color.WHITE); g.fillRect(0, 0, CHIEU_RONG_THANH_VIEN, CHIEU_CAO); g.setColor(Color.BLACK);
            fit(g, safe(duLieuThanhVien.tenCoSo()).toUpperCase(new Locale("vi", "VN")), 60, 150, 701, Font.BOLD, 30, true);
            fit(g, duLieuThanhVien.diaChiCoSo(), 60, 184, 701, Font.PLAIN, 28, true);
            fit(g, duLieuThanhVien.soDienThoaiCoSo(), 60, 216, 701, Font.PLAIN, 28, true);
            fit(g, "Họ và tên:", 60, 284, 132, Font.PLAIN, 30, false);
            fit(g, safe(duLieuThanhVien.tenBenhNhan()).toUpperCase(new Locale("vi", "VN")), 193, 284, 285, Font.BOLD, 30, false);
            fit(g, "NS: " + (duLieuThanhVien.ngaySinh() == null ? "" : duLieuThanhVien.ngaySinh().format(DateTimeFormatter.ofPattern("dd/MM/uuuu"))), 552, 284, 235, Font.BOLD, 29, false);
            fit(g, "Giới tính: " + safe(duLieuThanhVien.gioiTinh()), 552, 334, 235, Font.PLAIN, 30, false);
            g.setFont(font(Font.PLAIN, 30));
            List<String> addresses = wrap(g, "Địa chỉ: " + safe(duLieuThanhVien.diaChi()), 480);
            while (addresses.size() > 3 && g.getFont().getSize() > 20) { g.setFont(font(Font.PLAIN, g.getFont().getSize() - 1)); addresses = wrap(g, "Địa chỉ: " + safe(duLieuThanhVien.diaChi()), 480); }
            int y = 324;
            for (String dongChiTiet : addresses) { fit(g, dongChiTiet, 60, y, 480, Font.PLAIN, g.getFont().getSize(), false); y += 36; }
            int bangY = Math.max(395, y - 12), trai = 60, phai = 791, viTriVachChia = 508;
            g.setColor(new Color(216, 216, 216)); g.fillRect(trai, bangY, phai - trai, 39); g.setColor(Color.BLACK);
            g.setStroke(new BasicStroke(1.6f));
            fit(g, "Tên dịch vụ", trai, bangY + 29, viTriVachChia - trai, Font.PLAIN, 30, true);
            fit(g, "Giá tiền", viTriVachChia, bangY + 29, phai - viTriVachChia, Font.PLAIN, 30, true);
            g.drawLine(trai, bangY, phai, bangY); g.drawLine(trai, bangY + 39, phai, bangY + 39); g.drawLine(viTriVachChia, bangY, viTriVachChia, bangY + 39);
            y = bangY + 39;
            fit(g, "Phòng khám: " + safe(duLieuThanhVien.tenPhong()), trai + 13, y + 30, 705, Font.BOLD, 30, false);
            y += 40; g.drawLine(trai, y, phai, y);
            int batDau = page * 6, ketThuc = Math.min(batDau + 6, duLieuThanhVien.cacDichVu().size());
            for (int i = batDau; i < ketThuc; i++) {
                var dongChiTiet = duLieuThanhVien.cacDichVu().get(i);
                int chieuCaoDong = 40;
                fit(g, dongChiTiet.ten(), trai + 13, y + 29, 420, Font.PLAIN, 30, false);
                fit(g, money(dongChiTiet.donGia() == null ? null : dongChiTiet.donGia().multiply(dongChiTiet.soLuong())), viTriVachChia + 14, y + 29, 255, Font.PLAIN, 30, false);
                g.drawLine(viTriVachChia, y, viTriVachChia, y + chieuCaoDong); y += chieuCaoDong; g.drawLine(trai, y, phai, y);
            }
            fit(g, page == pageCount() - 1 ? "Tổng tiền" : "Còn tiếp…", trai + 13, y + 29, 420, Font.PLAIN, 30, false);
            if (page == pageCount() - 1) fit(g, money(duLieuThanhVien.total()), viTriVachChia + 14, y + 29, 255, Font.PLAIN, 30, false);
            y += 40; g.drawLine(trai, y, phai, y); g.drawLine(trai, bangY, trai, y); g.drawLine(phai, bangY, phai, y);
            if (page == pageCount() - 1) {
                fit(g, "Bằng chữ: " + SoTienBangChu.read(duLieuThanhVien.total()), trai, y + 52, 731, Font.PLAIN, 30, false);
                int chanTrang = Math.max(670, y + 120);
                if (duLieuThanhVien.thoiDiemThuMau() != null) fit(g, duLieuThanhVien.thoiDiemThuMau().format(DateTimeFormatter.ofPattern("HH:mm, 'ngày' dd 'tháng' MM 'năm' uuuu")), 260, chanTrang, 490, Font.ITALIC, 28, true);
                fit(g, "Người thu", 380, chanTrang + 36, 270, Font.PLAIN, 30, true);
                fit(g, duLieuThanhVien.tenNguoiThuMau(), 275, chanTrang + 176, 440, Font.PLAIN, 30, true);
            }
        } finally { g.dispose(); }
    }
    // Xử lý hình ảnh
    public BufferedImage image(int page, int width) {
        BufferedImage hinhAnh = new BufferedImage(width, (int)Math.round(width * CHIEU_CAO / (double)CHIEU_RONG_THANH_VIEN), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = hinhAnh.createGraphics(); g.scale(width / (double)CHIEU_RONG_THANH_VIEN, width / (double)CHIEU_RONG_THANH_VIEN); paint(g, page); g.dispose(); return hinhAnh;
    }
    @Override public int print(Graphics graphics, PageFormat format, int page) {
        if (page < 0 || page >= pageCount()) return NO_SUCH_PAGE;
        Graphics2D g = (Graphics2D) graphics.create();
        // Đặt A5 thật vào giữa phần in được, tuyệt đối không kéo giãn nội dung theo A4.
        double tyLe = Math.min(148 / 25.4 * 72 / CHIEU_RONG_THANH_VIEN, Math.min(format.getImageableWidth() / CHIEU_RONG_THANH_VIEN, format.getImageableHeight() / CHIEU_CAO));
        g.translate(format.getImageableX() + (format.getImageableWidth() - CHIEU_RONG_THANH_VIEN * tyLe) / 2, format.getImageableY());
        g.scale(tyLe, tyLe); paint(g, page); g.dispose(); return PAGE_EXISTS;
    }
}
