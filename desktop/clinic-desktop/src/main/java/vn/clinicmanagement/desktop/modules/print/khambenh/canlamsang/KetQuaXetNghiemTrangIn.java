package vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.print.ThongTinCoSoIn;

import javax.swing.*;
import java.awt.*;
import java.awt.font.FontRenderContext;
import java.awt.font.LineBreakMeasurer;
import java.awt.font.TextAttribute;
import java.awt.print.PageFormat;
import java.awt.print.Paper;
import java.awt.print.Printable;
import java.text.AttributedString;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang.PhieuChiDinhCanLamSangXemTruocKhung.safeStr;

/**
 * Trang in A4 cho Phiếu Kết Quả Xét Nghiệm — đồng bộ khung, phông chữ và mã vạch
 * với {@link PhieuChiDinhCanLamSangTrangIn}, chừa khoảng trống ký tay trực tiếp sau khi in.
 */
public final class KetQuaXetNghiemTrangIn extends JPanel implements Printable {
    public static final int CHIEU_RONG_THANH_VIEN = 858, CHIEU_CAO = 1214, KHOANG_CACH = 18;
    private static final int X = 43, CHIEU_RONG_BANG = 767, DONG_CHI_TIET = 24, TOI_DA_DUOI = 980;
    private static final int[] COT = {275, 125, 82, 140, 145};
    private static final Font VAN_BAN = UngDungPhongChu.VAN_BAN_CLS,
            DAM = UngDungPhongChu.CLS_DAM,
            NGHIENG = UngDungPhongChu.CLS_NGHIENG;
    private static final FontRenderContext NGU_CANH_VE_CHU = new FontRenderContext(null, true, true);
    private static final Color MAU_BAT_THUONG = new Color(185, 25, 25);

    public record LabResultRow(
            String groupName,
            String indicatorName,
            String resultValue,
            String unit,
            String referenceRange,
            String evaluation,
            boolean abnormal) {}

    public record LabResultSlipData(
            String orderCode,
            String barcode,
            String patientCode,
            String patientName,
            String birthYear,
            String age,
            String gender,
            String bhytNumber,
            String subjectBadge,
            String address,
            String departmentName,
            String doctorName,
            String diagnosis,
            String medicalRecordCode,
            String invoiceCode,
            String orderedDateTime,
            String returnedDateTime,
            String performerName,
            String conclusion,
            List<LabResultRow> rows) {}

    private record Row(int kind, List<List<String>> cells, int height, boolean abnormal) {}
    private record Page(List<Row> rows) {}

    private final LabResultSlipData duLieuThanhVien;
    private final List<Page> cacTrangThanhVien = new ArrayList<>();
    private final List<String> cacDongChiTietBenhNhan = new ArrayList<>();
    private final int bangTren, benhNhanTren;
    private double hienThiTyLe = 1;

    public KetQuaXetNghiemTrangIn(LabResultSlipData data) {
        this.duLieuThanhVien = data;
        setOpaque(false);
        setName("labResult.paper");
        if (data != null) {
            cacDongChiTietBenhNhan.addAll(wrap("- Địa chỉ: " + safeStr(data.address()), VAN_BAN, CHIEU_RONG_BANG));
            String doiTuongDongChiTiet = "- Đối tượng: " + subject();
            if (!safeStr(data.bhytNumber()).isEmpty()) {
                doiTuongDongChiTiet += "          Số thẻ BHYT: " + safeStr(data.bhytNumber());
            }
            cacDongChiTietBenhNhan.addAll(wrap(doiTuongDongChiTiet, VAN_BAN, CHIEU_RONG_BANG));
            String khoaDongChiTiet = "- Nơi chỉ định: " + safeStr(data.departmentName());
            if (!safeStr(data.doctorName()).isEmpty()) {
                khoaDongChiTiet += "          Người chỉ định: " + safeStr(data.doctorName());
            }
            cacDongChiTietBenhNhan.addAll(wrap(khoaDongChiTiet, VAN_BAN, CHIEU_RONG_BANG));
            cacDongChiTietBenhNhan.addAll(wrap("- Chẩn đoán: " + safeStr(data.diagnosis()), VAN_BAN, CHIEU_RONG_BANG));
            String phieuDongChiTiet = "- Mã phiếu: " + safeStr(data.orderCode());
            if (!safeStr(data.orderedDateTime()).isEmpty()) {
                phieuDongChiTiet += "          Ngày chỉ định: " + safeStr(data.orderedDateTime());
            }
            cacDongChiTietBenhNhan.addAll(wrap(phieuDongChiTiet, VAN_BAN, CHIEU_RONG_BANG));
        }
        int cacDongChiTietDauTien = data == null ? 1 : Math.max(
                wrap("- Họ tên người bệnh: " + safeStr(data.patientName()), DAM, 310).size(),
                Math.max(
                        wrap("NS: " + safeStr(data.birthYear()) + " (" + safeStr(data.age()) + " tuổi)", VAN_BAN, 175).size(),
                        wrap("Giới tính: " + safeStr(data.gender()), VAN_BAN, 205).size()));
        benhNhanTren = 239 + Math.max(0, cacDongChiTietDauTien - 1) * DONG_CHI_TIET;
        bangTren = benhNhanTren + cacDongChiTietBenhNhan.size() * DONG_CHI_TIET;
        paginate();
    }

    // Xử lý subject
    public String subject() {
        if (duLieuThanhVien == null) return "";
        String huyHieu = safeStr(duLieuThanhVien.subjectBadge());
        if (huyHieu.toUpperCase(Locale.ROOT).contains("BHYT") || huyHieu.equalsIgnoreCase("Viện phí")) {
            return huyHieu;
        }
        return safeStr(duLieuThanhVien.bhytNumber()).isEmpty() ? "Viện phí" : "BHYT";
    }

    // Xử lý trang số lượng
    public int pageCount() { return cacTrangThanhVien.size(); }

    // Gán display scale
    public void setDisplayScale(double value) {
        if (hienThiTyLe != value) {
            hienThiTyLe = value;
            revalidate();
        }
    }

    // Trả về kích thước hiển thị mặc định
    @Override
    public Dimension getPreferredSize() {
        return new Dimension(
                (int) Math.round(CHIEU_RONG_THANH_VIEN * hienThiTyLe),
                (int) Math.round((CHIEU_CAO * cacTrangThanhVien.size() + KHOANG_CACH * (cacTrangThanhVien.size() - 1)) * hienThiTyLe));
    }

    // Xử lý paginate
    private void paginate() {
        List<Row> cacDong = new ArrayList<>();
        if (duLieuThanhVien != null && duLieuThanhVien.rows() != null) {
            Map<String, List<LabResultRow>> daNhom = new LinkedHashMap<>();
            for (LabResultRow phanTu : duLieuThanhVien.rows()) {
                String grp = safeStr(phanTu.groupName()).isEmpty() ? "XÉT NGHIỆM" : safeStr(phanTu.groupName());
                daNhom.computeIfAbsent(grp, k -> new ArrayList<>()).add(phanTu);
            }
            int grpIdx = 0;
            for (var banGhi : daNhom.entrySet()) {
                String tieuDe = roman(++grpIdx) + ". " + banGhi.getKey();
                cacDong.add(merged(0, tieuDe));
                int i = 0;
                for (LabResultRow phanTu : banGhi.getValue()) {
                    String[] vanBan = {
                            (++i) + ". " + safeStr(phanTu.indicatorName()),
                            safeStr(phanTu.resultValue()),
                            safeStr(phanTu.unit()),
                            safeStr(phanTu.referenceRange()),
                            safeStr(phanTu.evaluation())
                    };
                    List<List<String>> cacO = new ArrayList<>();
                    int cacDongChiTiet = 1;
                    for (int c = 0; c < 5; c++) {
                        Font f = c == 1 ? DAM : VAN_BAN;
                        List<String> daBao = wrap(vanBan[c], f, COT[c] - 12);
                        cacO.add(daBao);
                        cacDongChiTiet = Math.max(cacDongChiTiet, daBao.size());
                    }
                    for (int doLech = 0; doLech < cacDongChiTiet; doLech += 12) {
                        List<List<String>> doan = new ArrayList<>();
                        int soLuong = Math.min(12, cacDongChiTiet - doLech);
                        for (List<String> o : cacO) {
                            doan.add(doLech >= o.size() ? List.of() : List.copyOf(o.subList(doLech, Math.min(o.size(), doLech + soLuong))));
                        }
                        cacDong.add(new Row(2, doan, soLuong * DONG_CHI_TIET + 6, phanTu.abnormal()));
                    }
                }
            }
        }

        List<Row> hienTai = new ArrayList<>();
        int y = bangTren + 56;
        for (int i = 0; i < cacDong.size(); i++) {
            Row dong = cacDong.get(i);
            int required = dong.height();
            if (dong.kind() < 2) {
                for (int j = i + 1; j < cacDong.size(); j++) {
                    required += cacDong.get(j).height();
                    if (cacDong.get(j).kind() == 2) break;
                }
            }
            if (y + required > TOI_DA_DUOI && !hienTai.isEmpty()) {
                cacTrangThanhVien.add(new Page(List.copyOf(hienTai)));
                hienTai.clear();
                y = bangTren + 56;
            }
            hienTai.add(dong);
            y += dong.height();
        }
        cacTrangThanhVien.add(new Page(List.copyOf(hienTai)));
    }

    // Xử lý merged
    private static Row merged(int kind, String text) {
        List<String> cacDongChiTiet = wrap(text, DAM, CHIEU_RONG_BANG - 14);
        return new Row(kind, List.of(cacDongChiTiet), cacDongChiTiet.size() * DONG_CHI_TIET + 6, false);
    }

    // Bọc giao diện
    static List<String> wrap(String text, Font font, int width) {
        List<String> cacDongChiTiet = new ArrayList<>();
        for (String doanVan : safeStr(text).split("\\R", -1)) {
            if (doanVan.isEmpty()) {
                cacDongChiTiet.add("");
                continue;
            }
            AttributedString attributed = new AttributedString(doanVan);
            attributed.addAttribute(TextAttribute.FONT, font);
            LineBreakMeasurer boNgat = new LineBreakMeasurer(attributed.getIterator(), NGU_CANH_VE_CHU);
            int ketThuc = doanVan.length();
            while (boNgat.getPosition() < ketThuc) {
                int batDau = boNgat.getPosition();
                boNgat.nextLayout(Math.max(1, width));
                cacDongChiTiet.add(doanVan.substring(batDau, boNgat.getPosition()).stripTrailing());
            }
        }
        return cacDongChiTiet;
    }

    // Vẽ giao diện thành phần
    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.scale(hienThiTyLe, hienThiTyLe);
        for (int i = 0; i < cacTrangThanhVien.size(); i++) {
            Graphics2D tuoiBenhNhan = (Graphics2D) g.create();
            tuoiBenhNhan.translate(0, i * (CHIEU_CAO + KHOANG_CACH));
            render(tuoiBenhNhan, i, true);
            tuoiBenhNhan.dispose();
        }
        g.dispose();
    }

    // Hiển thị
    private void render(Graphics2D g, int page, boolean preview) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, CHIEU_RONG_THANH_VIEN, CHIEU_CAO);
        g.setColor(Color.BLACK);

        if (duLieuThanhVien == null) {
            center(g, "Chưa chọn phiếu kết quả xét nghiệm", DAM, 0, CHIEU_RONG_THANH_VIEN, 220);
            return;
        }

        var coSo = ThongTinCoSoIn.current();
        center(g, coSo.upperFacilityName(), DAM, X, 540, 74);
        List<String> diaChiLines = wrap(coSo.address(), VAN_BAN, 520);
        for (int i = 0; i < Math.min(2, diaChiLines.size()); i++) {
            center(g, diaChiLines.get(i), VAN_BAN, X, 540, 98 + i * 22);
        }
        String giaTriMaVach = !safeStr(duLieuThanhVien.barcode()).isEmpty() ? safeStr(duLieuThanhVien.barcode()) : safeStr(duLieuThanhVien.patientCode());
        center(g, "PID: " + safeStr(duLieuThanhVien.patientCode()), VAN_BAN, 625, 185, 40);
        ClsMaVach.draw(g, giaTriMaVach, 638, 51, 158, 33);
        String phaiPhu = !safeStr(duLieuThanhVien.medicalRecordCode()).isEmpty()
                ? "Số BA: " + safeStr(duLieuThanhVien.medicalRecordCode())
                : "Mã phiếu: " + safeStr(duLieuThanhVien.orderCode());
        center(g, phaiPhu, VAN_BAN, 610, 210, 112);

        center(g, "PHIẾU KẾT QUẢ XÉT NGHIỆM", UngDungPhongChu.TIEU_DE_CLS, 0, CHIEU_RONG_THANH_VIEN, 172);

        List<String> ten = wrap("- Họ tên người bệnh: " + safeStr(duLieuThanhVien.patientName()), DAM, 310);
        drawLines(g, ten, DAM, X, 204);
        drawLines(g, wrap("NS: " + safeStr(duLieuThanhVien.birthYear()) + " (" + safeStr(duLieuThanhVien.age()) + " tuổi)", VAN_BAN, 175), VAN_BAN, 368, 204);
        drawLines(g, wrap("Giới tính: " + safeStr(duLieuThanhVien.gender()), VAN_BAN, 205), VAN_BAN, 547, 204);
        drawLines(g, cacDongChiTietBenhNhan, VAN_BAN, X, benhNhanTren);

        int y = bangTren;
        g.setStroke(new BasicStroke(1.3f));
        int x = X;
        String[] cacTieuDe = {"Tên xét nghiệm / Chỉ số", "Kết quả", "Đơn vị", "Khoảng\ntham chiếu", "Đánh giá /\nGhi chú"};
        for (int c = 0; c < 5; c++) {
            g.drawRect(x, y, COT[c], 56);
            List<String> cacDongChiTiet = List.of(cacTieuDe[c].split("\n"));
            for (int dongChiTiet = 0; dongChiTiet < cacDongChiTiet.size(); dongChiTiet++) {
                center(g, cacDongChiTiet.get(dongChiTiet), DAM, x, COT[c], y + (56 - cacDongChiTiet.size() * DONG_CHI_TIET) / 2 + 20 + dongChiTiet * DONG_CHI_TIET);
            }
            x += COT[c];
        }
        y += 56;

        for (Row dong : cacTrangThanhVien.get(page).rows()) {
            if (dong.kind() < 2) {
                g.setColor(new Color(243, 246, 250));
                g.fillRect(X, y, CHIEU_RONG_BANG, dong.height());
                g.setColor(Color.BLACK);
                g.drawRect(X, y, CHIEU_RONG_BANG, dong.height());
                drawLines(g, dong.cells().get(0), DAM, X + 7, y + 3);
            } else {
                x = X;
                for (int c = 0; c < 5; c++) {
                    g.setColor(Color.BLACK);
                    g.drawRect(x, y, COT[c], dong.height());
                    List<String> cacDongChiTiet = dong.cells().get(c);
                    if (c == 1) {
                        g.setColor(dong.abnormal() ? MAU_BAT_THUONG : Color.BLACK);
                        for (int i = 0; i < cacDongChiTiet.size(); i++) {
                            center(g, cacDongChiTiet.get(i), DAM, x, COT[c], y + (dong.height() - cacDongChiTiet.size() * DONG_CHI_TIET) / 2 + 20 + i * DONG_CHI_TIET);
                        }
                    } else if (c == 2 || c == 3) {
                        for (int i = 0; i < cacDongChiTiet.size(); i++) {
                            center(g, cacDongChiTiet.get(i), VAN_BAN, x, COT[c], y + (dong.height() - cacDongChiTiet.size() * DONG_CHI_TIET) / 2 + 20 + i * DONG_CHI_TIET);
                        }
                    } else {
                        if (c == 4 && dong.abnormal()) g.setColor(MAU_BAT_THUONG);
                        drawLines(g, cacDongChiTiet, VAN_BAN, x + 6, y + 3);
                    }
                    x += COT[c];
                }
                g.setColor(Color.BLACK);
            }
            y += dong.height();
        }

        if (page == cacTrangThanhVien.size() - 1) {
            if (!safeStr(duLieuThanhVien.conclusion()).isEmpty()) {
                List<String> cacDongKetLuan = wrap("Kết luận: " + safeStr(duLieuThanhVien.conclusion()), DAM, CHIEU_RONG_BANG);
                drawLines(g, cacDongKetLuan, DAM, X, y + 12);
                y += cacDongKetLuan.size() * DONG_CHI_TIET + 16;
            }
            String thoiGianKy = !safeStr(duLieuThanhVien.returnedDateTime()).isEmpty()
                    ? safeStr(duLieuThanhVien.returnedDateTime())
                    : safeStr(duLieuThanhVien.orderedDateTime());
            center(g, "NGƯỜI THỰC HIỆN", DAM, X, 320, y + 72);
            center(g, "(Ký, ghi rõ họ tên)", NGHIENG, X, 320, y + 96);
            if (!safeStr(duLieuThanhVien.performerName()).isEmpty()) {
                center(g, safeStr(duLieuThanhVien.performerName()), VAN_BAN, X, 320, y + 172);
            }
            center(g, thoiGianKy, NGHIENG, 444, 357, y + 44);
            center(g, "TRƯỞNG KHOA XÉT NGHIỆM", DAM, 444, 357, y + 72);
            center(g, "(Ký, ghi rõ họ tên)", NGHIENG, 444, 357, y + 96);
        }

        if (cacTrangThanhVien.size() > 1) {
            g.setColor(Color.BLACK);
            center(g, "Trang " + (page + 1) + " / " + cacTrangThanhVien.size(), VAN_BAN, 0, CHIEU_RONG_THANH_VIEN, CHIEU_CAO - 24);
        }
    }

    // Vẽ các dòng
    private static void drawLines(Graphics2D g, List<String> lines, Font font, int x, int y) {
        g.setFont(font);
        for (int i = 0; i < lines.size(); i++) {
            g.drawString(lines.get(i), x, y + 20 + i * DONG_CHI_TIET);
        }
    }

    // Căn giữa
    private static void center(Graphics2D g, String text, Font font, int x, int width, int baseline) {
        g.setFont(font);
        g.drawString(text, x + (width - g.getFontMetrics().stringWidth(text)) / 2, baseline);
    }

    // Xử lý roman
    private static String roman(int n) {
        return n < 11 ? new String[]{"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"}[n] : String.valueOf(n);
    }

    // Xử lý trang format
    public PageFormat pageFormat() {
        Paper giay = new Paper();
        giay.setSize(595.28, 841.89);
        giay.setImageableArea(0, 0, 595.28, 841.89);
        PageFormat dinhDang = new PageFormat();
        dinhDang.setPaper(giay);
        return dinhDang;
    }

    // Vẽ nội dung trang khi thực hiện in
    @Override
    public int print(Graphics graphics, PageFormat format, int index) {
        if (index < 0 || index >= cacTrangThanhVien.size()) return NO_SUCH_PAGE;
        Graphics2D g = (Graphics2D) graphics.create();
        g.translate(format.getImageableX(), format.getImageableY());
        double vuaKhung = Math.min(format.getImageableWidth() / CHIEU_RONG_THANH_VIEN, format.getImageableHeight() / CHIEU_CAO);
        g.scale(vuaKhung, vuaKhung);
        render(g, index, false);
        g.dispose();
        return PAGE_EXISTS;
    }
}
