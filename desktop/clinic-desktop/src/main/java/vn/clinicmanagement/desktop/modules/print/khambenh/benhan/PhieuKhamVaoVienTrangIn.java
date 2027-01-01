package vn.clinicmanagement.desktop.modules.print.khambenh.benhan;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.print.ThongTinCoSoIn;
import vn.clinicmanagement.desktop.modules.print.khambenh.benhan.PhieuKhamVaoVienXemTruocKhung.AdmissionFormData;

import javax.swing.*;
import java.awt.*;
import java.awt.font.*;
import java.text.AttributedString;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Các trang A4 dùng chung cho xem trước, in và xuất PDF của phiếu vào viện. */
final class PhieuKhamVaoVienTrangIn {
    static final int CHIEU_RONG_TUOI_BENH_NHAN = 750, CHIEU_CAO_TUOI_BENH_NHAN = 1061;
    private static final int LE = 32, CHIEU_RONG_NOI_DUNG = CHIEU_RONG_TUOI_BENH_NHAN - LE * 2;
    private static final Font THAN = UngDungPhongChu.printFont(Font.PLAIN, 13);
    private static final Font DAM = UngDungPhongChu.printFont(Font.BOLD, 13);
    private static final Font TIEU_DE = UngDungPhongChu.printFont(Font.BOLD, 18);
    private static final Font NGHIENG = UngDungPhongChu.printFont(Font.ITALIC, 13);
    private static final FontRenderContext CAC_CHI_SO = new FontRenderContext(null, true, true);

    private record Text(TextLayout layout, String content, float x, float baseline) {}
    private record Block(List<Text> text, float height, Rectangle frame) {}
    private record Positioned(Block block, float y) {}

    private PhieuKhamVaoVienTrangIn() {}

    static List<JComponent> pages(AdmissionFormData d) {
        List<Block> cacKhoi = new ArrayList<>();
        var coSo = ThongTinCoSoIn.current();
        var trai = wrap(safe(coSo.upperGoverningBody()) + "\n" + safe(coSo.upperFacilityName()), DAM, 420);
        var phai = wrap("Mã BN: " + safe(d.patientCode()) + "\nMS: 43BV-01\nSố vào viện: " + safe(d.visitId()), THAN, 245);
        addColumns(cacKhoi, trai, phai, CHIEU_RONG_NOI_DUNG - 245);
        addText(cacKhoi, "PHIẾU KHÁM BỆNH VÀO VIỆN", TIEU_DE, true);
        addText(cacKhoi, "BUỒNG KHÁM BỆNH: " + safe(d.clinicRoom()), DAM, true);
        space(cacKhoi, 10);

        addText(cacKhoi, "I. HÀNH CHÍNH", DAM, false);
        field(cacKhoi, "1. Họ và tên (rõ hoa): ", d.patientName(), DAM);
        field(cacKhoi, "2. Sinh ngày: ", birthDate(d.birthDateDigits()) + "     Tuổi: " + safe(d.ageText()), THAN);
        boolean nam = "Nam".equalsIgnoreCase(d.gender());
        boolean nu = "Nữ".equalsIgnoreCase(d.gender());
        pair(cacKhoi, "3. Giới:  1. Nam [" + (nam ? "X" : " ") + "]   2. Nữ [" + (nu ? "X" : " ") + "]",
                "4. Nghề nghiệp: " + safe(d.occupation()));
        pair(cacKhoi, "5. Dân tộc: " + safe(d.ethnicity()), "6. Ngoại kiều: " + safe(d.nationality()));
        field(cacKhoi, "7. Địa chỉ: ", d.address(), THAN);
        field(cacKhoi, "8. Nơi làm việc: ", d.workplace(), THAN);
        String doiTuong = safe(d.subjectType()).toUpperCase(Locale.ROOT);
        boolean baoHiem = doiTuong.contains("BH") || doiTuong.contains("BẢO HIỂM");
        boolean trong = safe(d.subjectType()).toUpperCase(Locale.ROOT).contains("MIỄN");
        boolean phi = !baoHiem && !trong && (safe(d.subjectType()).toUpperCase(Locale.ROOT).contains("PHÍ")
                || safe(d.subjectType()).equalsIgnoreCase("THU_PHI"));
        addText(cacKhoi, "9. Đối tượng:  1. BHYT [" + mark(baoHiem) + "]   2. Thu phí [" + mark(phi)
                + "]   3. Miễn [" + mark(trong) + "]   4. Khác [" + mark(!baoHiem && !trong && !phi) + "]", THAN, false);
        pair(cacKhoi, "10. BHYT giá trị đến: " + safe(d.bhytExpiry()), "Số thẻ BHYT: " + safe(d.bhytNumber()));
        field(cacKhoi, "11. Họ tên, địa chỉ người nhà khi cần báo tin: ", d.relativeInfo(), THAN);
        field(cacKhoi, "12. Đến khám bệnh lúc ", d.arrivalTimeText(), THAN);
        field(cacKhoi, "13. Chẩn đoán của nơi giới thiệu: ", d.referralDiagnosis(), THAN);
        space(cacKhoi, 8);
        field(cacKhoi, "II. LÝ DO VÀO VIỆN: ", d.admissionReason(), DAM);
        space(cacKhoi, 6);
        addText(cacKhoi, "III. HỎI BỆNH", DAM, false);
        field(cacKhoi, "1. Quá trình bệnh lý: ", d.diseaseProgress(), THAN);
        addText(cacKhoi, "2. Tiền sử bệnh:", THAN, false);
        field(cacKhoi, "    • Bản thân: ", d.personalHistory(), THAN);
        field(cacKhoi, "    • Gia đình: ", d.familyHistory(), THAN);
        space(cacKhoi, 8);
        addText(cacKhoi, "IV. KHÁM XÉT", DAM, false);
        examination(cacKhoi, d);
        space(cacKhoi, 6);
        field(cacKhoi, "3. Tóm tắt kết quả cận lâm sàng: ", d.clsSummary(), THAN);
        field(cacKhoi, "4. Chẩn đoán ban đầu: ", d.initialDiagnosis(), DAM);
        field(cacKhoi, "5. Đã xử lý (thuốc, chăm sóc...): ", d.treatedSummary(), THAN);
        field(cacKhoi, "6. Cho vào điều trị tại khoa: ", d.targetDepartment(), DAM);
        space(cacKhoi, 20);

        var hienTai = LocalDate.now();
        var chuKy = new ArrayList<Text>();
        chuKy.addAll(offset(wrap(String.format("Ngày %02d tháng %02d năm %d", hienTai.getDayOfMonth(), hienTai.getMonthValue(), hienTai.getYear()),
                NGHIENG, 280), CHIEU_RONG_NOI_DUNG - 280, 0));
        chuKy.addAll(offset(wrap("BÁC SĨ KHÁM BỆNH", DAM, 280), CHIEU_RONG_NOI_DUNG - 280, 23));
        cacKhoi.add(new Block(chuKy, 100, null));

        var noiDungTuoiBenhNhan = new ArrayList<List<Positioned>>();
        var hienTai2 = new ArrayList<Positioned>();
        float y = LE;
        for (var khoi : cacKhoi) {
            if (y + khoi.height() > CHIEU_CAO_TUOI_BENH_NHAN - 40 && !hienTai2.isEmpty()) {
                noiDungTuoiBenhNhan.add(List.copyOf(hienTai2));
                hienTai2.clear();
                y = 65;
            }
            hienTai2.add(new Positioned(khoi, y));
            y += khoi.height();
        }
        noiDungTuoiBenhNhan.add(List.copyOf(hienTai2));
        var cacTrang = new ArrayList<JComponent>();
        for (int chiSo = 0; chiSo < noiDungTuoiBenhNhan.size(); chiSo++) {
            cacTrang.add(new Paper(d, noiDungTuoiBenhNhan.get(chiSo), chiSo + 1, noiDungTuoiBenhNhan.size()));
        }
        return List.copyOf(cacTrang);
    }

    private static String mark(boolean value) { return value ? "X" : " "; }
    private static String safe(String text) { return text == null ? "" : text.strip(); }

    private static String birthDate(String digits) {
        String giaTri = safe(digits);
        if (!giaTri.matches("\\d{8}")) return "…… / …… / …………";
        return giaTri.substring(0, 2) + "/" + giaTri.substring(2, 4) + "/" + giaTri.substring(4);
    }

    private static List<Text> wrap(String text, Font font, int width) {
        var ketQua = new ArrayList<Text>();
        float y = 0;
        for (String doanVan : text.split("\\R", -1)) {
            String noiDung = doanVan.isEmpty() ? " " : doanVan;
            var attributed = new AttributedString(noiDung);
            attributed.addAttribute(TextAttribute.FONT, font);
            var boDo = new LineBreakMeasurer(attributed.getIterator(), CAC_CHI_SO);
            while (boDo.getPosition() < noiDung.length()) {
                int batDau = boDo.getPosition();
                var boCuc = boDo.nextLayout(width);
                ketQua.add(new Text(boCuc, noiDung.substring(batDau, boDo.getPosition()), 0, y + boCuc.getAscent()));
                y += lineHeight(boCuc);
            }
        }
        return ketQua;
    }

    private static float lineHeight(TextLayout layout) {
        return layout.getAscent() + layout.getDescent() + layout.getLeading() + 5;
    }

    private static float height(List<Text> lines) {
        if (lines.isEmpty()) return 0;
        var cuoi = lines.get(lines.size() - 1);
        return cuoi.baseline() + cuoi.layout().getDescent() + cuoi.layout().getLeading() + 5;
    }

    private static List<Text> offset(List<Text> lines, float x, float y) {
        return lines.stream().map(line -> new Text(line.layout(), line.content(), line.x() + x, line.baseline() + y)).toList();
    }

    private static void space(List<Block> blocks, int height) { blocks.add(new Block(List.of(), height, null)); }

    private static void addText(List<Block> blocks, String text, Font font, boolean centered) {
        for (var dongChiTiet : wrap(text, font, CHIEU_RONG_NOI_DUNG)) {
            float x = centered ? (CHIEU_RONG_NOI_DUNG - dongChiTiet.layout().getAdvance()) / 2 : 0;
            blocks.add(new Block(List.of(new Text(dongChiTiet.layout(), dongChiTiet.content(), x, dongChiTiet.layout().getAscent())), lineHeight(dongChiTiet.layout()), null));
        }
    }

    private static void field(List<Block> blocks, String prefix, String value, Font font) {
        addText(blocks, prefix + safe(value), font, false);
    }

    private static void pair(List<Block> blocks, String left, String right) {
        addColumns(blocks, wrap(left, THAN, 330), wrap(right, THAN, CHIEU_RONG_NOI_DUNG - 350), 350);
    }

    private static void addColumns(List<Block> blocks, List<Text> left, List<Text> right, int rightX) {
        int soLuong = Math.max(left.size(), right.size());
        for (int chiSo = 0; chiSo < soLuong; chiSo++) {
            var dong = new ArrayList<Text>();
            float chieuCaoDong = 0;
            if (chiSo < left.size()) {
                var dongChiTiet = left.get(chiSo);
                dong.add(new Text(dongChiTiet.layout(), dongChiTiet.content(), 0, dongChiTiet.layout().getAscent()));
                chieuCaoDong = lineHeight(dongChiTiet.layout());
            }
            if (chiSo < right.size()) {
                var dongChiTiet = right.get(chiSo);
                dong.add(new Text(dongChiTiet.layout(), dongChiTiet.content(), rightX, dongChiTiet.layout().getAscent()));
                chieuCaoDong = Math.max(chieuCaoDong, lineHeight(dongChiTiet.layout()));
            }
            blocks.add(new Block(dong, chieuCaoDong, null));
        }
    }

    private static void examination(List<Block> blocks, AdmissionFormData d) {
        var trai = new ArrayList<Text>(wrap("1. Toàn thân: " + safe(d.fullBodyExam()), THAN, 410));
        trai.addAll(offset(wrap("2. Các bộ phận: " + safe(d.organExam()), THAN, 410), 0, height(trai) + 6));
        var vanBan = new ArrayList<Text>();
        String[] cacNhan = {"Mạch:", "Nhiệt độ:", "Huyết áp:", "Nhịp thở:", "Cân nặng:", "Chỉ số BMI:"};
        String[] cacGiaTri = {safe(d.mach()) + " lần/ph", safe(d.nhietDo()) + " °C", safe(d.huyetAp()) + " mmHg",
                safe(d.nhipTho()) + " lần/ph", safe(d.canNang()) + " kg", safe(d.bmi())};
        float sinhHieuY = 8;
        for (int dong = 0; dong < cacNhan.length; dong++) {
            var nhan = wrap(cacNhan[dong], NGHIENG, 94);
            var giaTri = wrap(cacGiaTri[dong], THAN, 135);
            vanBan.addAll(offset(nhan, 442, sinhHieuY));
            vanBan.addAll(offset(giaTri, 540, sinhHieuY));
            sinhHieuY += Math.max(height(nhan), height(giaTri)) + 2;
        }
        float chieuCaoHop = sinhHieuY + 8;
        int cacDongChiTietDauTien = 0;
        for (var dongChiTiet : trai) {
            if (dongChiTiet.baseline() + dongChiTiet.layout().getDescent() > chieuCaoHop) break;
            vanBan.add(dongChiTiet);
            cacDongChiTietDauTien++;
        }
        blocks.add(new Block(vanBan, chieuCaoHop, new Rectangle(432, 0, CHIEU_RONG_NOI_DUNG - 432, (int) Math.ceil(chieuCaoHop))));
        for (int chiSo = cacDongChiTietDauTien; chiSo < trai.size(); chiSo++) {
            var dongChiTiet = trai.get(chiSo);
            blocks.add(new Block(List.of(new Text(dongChiTiet.layout(), dongChiTiet.content(), 0, dongChiTiet.layout().getAscent())), lineHeight(dongChiTiet.layout()), null));
        }
    }

    private static final class Paper extends JPanel {
        private final List<Positioned> cacKhoiThanhVien;
        private final String benhNhanThanhVien;
        private final int tuoiBenhNhanThanhVien, soLuongThanhVien;

        Paper(AdmissionFormData data, List<Positioned> blocks, int page, int count) {
            this.cacKhoiThanhVien = blocks;
            this.benhNhanThanhVien = "Mã bệnh nhân: " + safe(data.patientCode());
            this.tuoiBenhNhanThanhVien = page;
            this.soLuongThanhVien = count;
            var kichThuoc = new Dimension(CHIEU_RONG_TUOI_BENH_NHAN, CHIEU_CAO_TUOI_BENH_NHAN);
            setPreferredSize(kichThuoc); setMinimumSize(kichThuoc); setMaximumSize(kichThuoc); setSize(kichThuoc);
            setBackground(Color.WHITE);
            getAccessibleContext().setAccessibleName("Phiếu khám bệnh vào viện - Trang " + page + "/" + count);
            getAccessibleContext().setAccessibleDescription(blocks.stream().flatMap(b -> b.block().text().stream()).map(Text::content)
                    .collect(java.util.stream.Collectors.joining("\n")));
        }

        @Override protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                g.setColor(Color.BLACK);
                g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                if (tuoiBenhNhanThanhVien > 1) {
                    for (var dongChiTiet : wrap(benhNhanThanhVien, THAN, CHIEU_RONG_NOI_DUNG)) dongChiTiet.layout().draw(g, LE, 20 + dongChiTiet.baseline());
                }
                for (var daDatViTri : cacKhoiThanhVien) {
                    var khoi = daDatViTri.block();
                    if (khoi.frame() != null) {
                        var r = khoi.frame();
                        g.drawRect(LE + r.x, (int) daDatViTri.y() + r.y, r.width, r.height);
                    }
                    for (var dongChiTiet : khoi.text()) dongChiTiet.layout().draw(g, LE + dongChiTiet.x(), daDatViTri.y() + dongChiTiet.baseline());
                }
                g.setFont(THAN);
                String chanTrang = "Trang " + tuoiBenhNhanThanhVien + "/" + soLuongThanhVien;
                g.drawString(chanTrang, CHIEU_RONG_TUOI_BENH_NHAN - LE - g.getFontMetrics().stringWidth(chanTrang), CHIEU_CAO_TUOI_BENH_NHAN - 18);
            } finally { g.dispose(); }
        }
    }
}
