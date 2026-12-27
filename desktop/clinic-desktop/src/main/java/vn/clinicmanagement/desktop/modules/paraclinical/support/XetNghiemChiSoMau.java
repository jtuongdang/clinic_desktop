package vn.clinicmanagement.desktop.modules.paraclinical.support;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Bộ chỉ số đo nghiệm nạp sẵn theo chuẩn lâm sàng cho toàn bộ 25 loại xét nghiệm:
 * - Điền sẵn giá trị ở mức Bình thường để KTV chỉ cần điều chỉnh các chỉ số không khớp.
 * - Hỗ trợ tự động đánh giá mức độ (Bình thường / Thấp nhẹ / Thấp nặng / Cao nhẹ / Cao nặng / Dương tính).
 */
public final class XetNghiemChiSoMau {
    private static final Pattern KHOANG_MAU = Pattern.compile("([0-9]+(?:\\.[0-9]+)?)\\s*[-–]\\s*([0-9]+(?:\\.[0-9]+)?)");
    private static final Pattern MAU_NHO_HON = Pattern.compile("<\\s*=?\\s*([0-9]+(?:\\.[0-9]+)?)");
    private static final Pattern MAU_LON_HON = Pattern.compile(">\\s*=?\\s*([0-9]+(?:\\.[0-9]+)?)");

    public static final String[] CAC_LUA_CHON_DANH_GIA = {
            "Bình thường",
            "Thấp nhẹ",
            "Thấp nặng (Nguy hiểm)",
            "Cao nhẹ",
            "Cao nặng (Nguy hiểm)",
            "Bất thường (Cần theo dõi)",
            "Âm tính",
            "Dương tính (+)",
            "Dương tính mạnh (+++)"
    };

    private XetNghiemChiSoMau() {}

    // Xử lý trống entry các dòng cho
    public static List<Object[]> blankEntryRowsFor(String serviceName, String fallbackRange, String fallbackUnit) {
        return defaultRowsFor(serviceName, fallbackRange, fallbackUnit).stream()
                .map(row -> new Object[]{row[0], "", row[2], row[3], ""})
                .toList();
    }

    // Lấy giá trị mặc định các dòng cho
    public static List<Object[]> defaultRowsFor(String serviceName, String fallbackRange, String fallbackUnit) {
        String s = serviceName == null ? "" : serviceName.toLowerCase(Locale.ROOT);

        // 1. Huyết học - Tổng phân tích tế bào máu ngoại vi (XN_CTM)
        if (s.contains("tế bào máu") || s.contains("huyết học") || s.contains("ctm")) {
            return List.of(
                    row("WBC (Bạch cầu)", "6.8", "4.0 - 10.0", "10^9/L", "Bình thường"),
                    row("RBC (Hồng cầu)", "4.65", "4.2 - 5.4", "10^12/L", "Bình thường"),
                    row("HGB (Huyết sắc tố)", "138", "120 - 160", "g/L", "Bình thường"),
                    row("HCT (Hematocrit)", "41.5", "37.0 - 47.0", "%", "Bình thường"),
                    row("MCV (Thể tích TB hồng cầu)", "88.0", "80 - 100", "fL", "Bình thường"),
                    row("MCH (Lượng HST TB hồng cầu)", "29.5", "27 - 32", "pg", "Bình thường"),
                    row("MCHC (Nồng độ HST TB hồng cầu)", "338", "320 - 360", "g/L", "Bình thường"),
                    row("PLT (Tiểu cầu)", "245", "150 - 400", "10^9/L", "Bình thường")
            );
        }
        // 2. Đông máu cơ bản (XN_DM_PT_APTT)
        if (s.contains("đông máu") || s.contains("pt, aptt")) {
            return List.of(
                    row("PT (Thời gian Prothrombin)", "12.4", "11.0 - 14.0", "giây", "Bình thường"),
                    row("PT (%)", "95", "70 - 140", "%", "Bình thường"),
                    row("INR", "1.02", "0.8 - 1.2", "", "Bình thường"),
                    row("APTT (Thời gian Thromboplastin)", "30.2", "25.0 - 36.0", "giây", "Bình thường"),
                    row("Fibrinogen", "3.1", "2.0 - 4.0", "g/L", "Bình thường")
            );
        }
        // 3. D-Dimer (XN_DM_DDIMER)
        if (s.contains("d-dimer")) {
            return single("D-Dimer định lượng", "210", "< 500", "ng/mL FEU", "Bình thường");
        }
        // 4. Tốc độ máu lắng (XN_HH_MAULANG)
        if (s.contains("máu lắng")) {
            return List.of(
                    row("Tốc độ máu lắng giờ 1 (VS 1h)", "8", "< 15", "mm/1h", "Bình thường"),
                    row("Tốc độ máu lắng giờ 2 (VS 2h)", "16", "< 30", "mm/2h", "Bình thường")
            );
        }
        // 5. Nhóm máu ABO, Rh(D) (XN_HH_NHOMMAU)
        if (s.contains("nhóm máu")) {
            return List.of(
                    row("Nhóm máu hệ ABO", "O", "A / B / AB / O", "", "Bình thường"),
                    row("Yếu tố Rh(D)", "Dương tính (+)", "Dương tính (+) / Âm tính (-)", "", "Bình thường")
            );
        }
        // 6. Bộ mỡ máu (XN_SH_LIPID)
        if (s.contains("bộ mỡ máu") || s.contains("hdl-c")) {
            return List.of(
                    row("Cholesterol toàn phần", "4.5", "< 5.2", "mmol/L", "Bình thường"),
                    row("Triglycerid", "1.2", "< 1.7", "mmol/L", "Bình thường"),
                    row("HDL-Cholesterol", "1.35", "> 1.0", "mmol/L", "Bình thường"),
                    row("LDL-Cholesterol", "2.6", "< 3.4", "mmol/L", "Bình thường")
            );
        }
        // 7. Glucose máu (XN_GLUCOSE)
        if (s.contains("glucose")) {
            return single("Glucose máu", "5.1", "3.9 - 6.4", "mmol/L", "Bình thường");
        }
        // 8. HbA1c (XN_SH_HBA1C)
        if (s.contains("hba1c")) {
            return single("HbA1c", "5.4", "4.0 - 6.4", "%", "Bình thường");
        }
        // 9. Ure máu (XN_HS_URE_CRE)
        if (s.contains("ure")) {
            return single("Ure máu", "4.8", "2.5 - 7.5", "mmol/L", "Bình thường");
        }
        // 10. Creatinin máu (XN_HS_CREATININ)
        if (s.contains("creatinin")) {
            return single("Creatinin máu", "76", "53 - 115", "µmol/L", "Bình thường");
        }
        // 11. AST / GOT (XN_HS_AST_GOT)
        if (s.contains("ast") || s.contains("got")) {
            return single("AST (GOT)", "24", "< 40", "U/L", "Bình thường");
        }
        // 12. ALT / GPT (XN_HS_ALT_GPT)
        if (s.contains("alt") || s.contains("gpt")) {
            return single("ALT (GPT)", "22", "< 40", "U/L", "Bình thường");
        }
        // 13. Cholesterol toàn phần (XN_HS_CHOLESTEROL)
        if (s.contains("cholesterol")) {
            return single("Cholesterol toàn phần", "4.6", "< 5.2", "mmol/L", "Bình thường");
        }
        // 14. Triglycerid máu (XN_HS_TRIGLYCERID)
        if (s.contains("triglycerid")) {
            return single("Triglycerid máu", "1.3", "< 1.7", "mmol/L", "Bình thường");
        }
        // 15. Điện giải đồ (XN_HS_DIENGIAI)
        if (s.contains("điện giải")) {
            return List.of(
                    row("Natri (Na+)", "140", "135 - 145", "mmol/L", "Bình thường"),
                    row("Kali (K+)", "4.1", "3.5 - 5.0", "mmol/L", "Bình thường"),
                    row("Clo (Cl-)", "102", "98 - 107", "mmol/L", "Bình thường")
            );
        }
        // 16. CRP / hs-CRP (XN_MD_CRP)
        if (s.contains("crp")) {
            return single("CRP định lượng (hs-CRP)", "2.1", "< 5.0", "mg/L", "Bình thường");
        }
        // 17. AMH (XN_MD_AMH)
        if (s.contains("amh")) {
            return single("AMH (Anti-Müllerian Hormone)", "2.5", "1.0 - 4.0", "ng/mL", "Bình thường");
        }
        // 18. HBsAg (XN_MD_HBSAG)
        if (s.contains("hbsag")) {
            return single("HBsAg (Kháng nguyên bề mặt viêm gan B)", "0.28", "Âm tính (< 1.0)", "S/CO", "Âm tính");
        }
        // 19. TSH (XN_MD_TSH)
        if (s.contains("tsh") || s.contains("tuyến giáp")) {
            return single("TSH (Hormon kích thích tuyến giáp)", "1.85", "0.27 - 4.20", "µIU/mL", "Bình thường");
        }
        // 20. Tổng phân tích nước tiểu 10 thông số (XN_NT_TONGPHANTICH)
        if (s.contains("nước tiểu")) {
            return List.of(
                    row("LEU (Bạch cầu)", "Âm tính", "Âm tính", "Leu/µL", "Âm tính"),
                    row("NIT (Nitrit)", "Âm tính", "Âm tính", "", "Âm tính"),
                    row("URO (Urobilinogen)", "3.2", "Bình thường (< 17)", "µmol/L", "Bình thường"),
                    row("PRO (Protein)", "Âm tính", "Âm tính", "g/L", "Âm tính"),
                    row("pH", "6.0", "5.0 - 7.5", "", "Bình thường"),
                    row("BLD (Hồng cầu)", "Âm tính", "Âm tính", "Ery/µL", "Âm tính"),
                    row("SG (Tỷ trọng)", "1.015", "1.005 - 1.030", "", "Bình thường"),
                    row("KET (Keton)", "Âm tính", "Âm tính", "mmol/L", "Âm tính"),
                    row("BIL (Bilirubin)", "Âm tính", "Âm tính", "µmol/L", "Âm tính"),
                    row("GLU (Glucose)", "Âm tính", "Âm tính", "mmol/L", "Âm tính")
            );
        }
        // 21. Tế bào học Liqui Prep (XN_TB_LIQUIPREP)
        if (s.contains("liqui prep") || s.contains("tế bào học")) {
            return List.of(
                    row("Chất lượng mẫu bệnh phẩm", "Đạt yêu cầu đánh giá", "Đạt yêu cầu đánh giá", "", "Bình thường"),
                    row("Phân loại tế bào học (Bethesda)", "NILM - Không có tổn thương nội biểu mô", "Không có tổn thương nội biểu mô (NILM)", "", "Bình thường")
            );
        }
        // 22. Mô bệnh học sinh thiết (XN_GP_SINHTHIET)
        if (s.contains("mô bệnh học") || s.contains("sinh thiết")) {
            return List.of(
                    row("Nhận xét đại thể", "Mẫu mô kích thước đều, màu sắc bình thường", "Mô tả kích thước, màu sắc mẫu mô", "", "Bình thường"),
                    row("Nhận xét vi thể", "Không thấy tế bào ác tính", "Mô tả cấu trúc tế bào học", "", "Bình thường")
            );
        }
        // 23. Nuôi cấy vi khuẩn & kháng sinh đồ (XN_VS_CAYMAU)
        if (s.contains("nuôi cấy") || s.contains("kháng sinh đồ")) {
            return List.of(
                    row("Định danh vi khuẩn", "Không mọc vi khuẩn gây bệnh sau 48h", "Âm tính / Không mọc vi khuẩn gây bệnh", "", "Âm tính"),
                    row("Kháng sinh đồ", "Không thực hiện (âm tính)", "Theo kết quả phân lập", "", "Bình thường")
            );
        }
        // 24. Soi tươi dịch tìm nấm / vi khuẩn (XN_VS_SOI_TUOI)
        if (s.contains("soi tươi dịch")) {
            return List.of(
                    row("Bạch cầu", "Ít (+)", "Ít (+)", "/vi trường", "Bình thường"),
                    row("Nấm men (Candida spp.)", "Âm tính", "Âm tính", "", "Âm tính"),
                    row("Trùng roi (Trichomonas vaginalis)", "Âm tính", "Âm tính", "", "Âm tính"),
                    row("Tế bào Clue cells / Vi khuẩn", "Âm tính", "Âm tính", "", "Âm tính")
            );
        }
        // 25. Soi tươi tìm vi khuẩn / ký sinh trùng (XN_VS_SOITUOIPHAN)
        if (s.contains("soi tươi")) {
            return List.of(
                    row("Bạch cầu", "Âm tính", "Âm tính", "/vi trường", "Âm tính"),
                    row("Hồng cầu", "Âm tính", "Âm tính", "/vi trường", "Âm tính"),
                    row("Ký sinh trùng / Trứng giun sán", "Âm tính", "Âm tính", "", "Âm tính"),
                    row("Nấm men / Vi khuẩn bất thường", "Âm tính", "Âm tính", "", "Âm tính")
            );
        }

        return single(
                serviceName == null ? "" : serviceName,
                "",
                fallbackRange == null ? "" : fallbackRange,
                fallbackUnit == null ? "" : fallbackUnit,
                "Bình thường"
        );
    }

    /**
     * Tự động đánh giá mức độ (Bình thường / Thấp nhẹ / Thấp nặng / Cao nhẹ / Cao nặng / Dương tính / Âm tính)
     * dựa trên giá trị KTV vừa nhập và Khoảng Tham Chiếu.
     */
    public static String evaluateResult(String rawValue, String refRange) {
        if (rawValue == null || rawValue.isBlank()) return "";
        String v = rawValue.trim();
        String duoiV = v.toLowerCase(Locale.ROOT);
        if (duoiV.contains("dương tính mạnh") || duoiV.contains("+++")) return "Dương tính mạnh (+++)";
        if (duoiV.contains("dương tính") || duoiV.equals("+") || duoiV.equals("++") || duoiV.contains("pos")) return "Dương tính (+)";
        if (duoiV.contains("âm tính") || duoiV.equals("-") || duoiV.contains("neg")) return "Âm tính";

        if (refRange == null || refRange.isBlank()) return "Bình thường";
        double num;
        try {
            num = Double.parseDouble(v.replace(",", "."));
        } catch (NumberFormatException ex) {
            return "Bình thường";
        }

        Matcher boKhopKhoangThamChieu = KHOANG_MAU.matcher(refRange);
        if (boKhopKhoangThamChieu.find()) {
            double min = Double.parseDouble(boKhopKhoangThamChieu.group(1));
            double max = Double.parseDouble(boKhopKhoangThamChieu.group(2));
            double khoang = Math.max(0.1, max - min);
            if (num < min) return (min - num) > khoang * 0.35 ? "Thấp nặng (Nguy hiểm)" : "Thấp nhẹ";
            if (num > max) return (num - max) > khoang * 0.35 ? "Cao nặng (Nguy hiểm)" : "Cao nhẹ";
            return "Bình thường";
        }

        Matcher mLt = MAU_NHO_HON.matcher(refRange);
        if (mLt.find()) {
            double max = Double.parseDouble(mLt.group(1));
            if (num >= max) return num >= max * 1.5 ? "Cao nặng (Nguy hiểm)" : "Cao nhẹ";
            return refRange.toLowerCase(Locale.ROOT).contains("âm tính") ? "Âm tính" : "Bình thường";
        }

        Matcher mGt = MAU_LON_HON.matcher(refRange);
        if (mGt.find()) {
            double min = Double.parseDouble(mGt.group(1));
            if (num <= min) return num <= min * 0.7 ? "Thấp nặng (Nguy hiểm)" : "Thấp nhẹ";
            return "Bình thường";
        }

        return "Bình thường";
    }

    /**
     * Sinh giá trị mẫu theo mức độ (0 = Bình thường, 1 = Bất thường nhẹ, 2 = Bất thường nặng)
     * dựa vào Khoảng Tham Chiếu để KTV chọn nhanh rồi chỉ điều chỉnh lại các chỉ số không khớp.
     */
    public static String sampleValueForLevel(String refRange, String normalValue, int level) {
        if (level <= 0) return normalValue == null ? "" : normalValue;
        String ref = refRange == null ? "" : refRange.trim();
        String duoiThamChieu = ref.toLowerCase(Locale.ROOT);
        if (duoiThamChieu.contains("âm tính") && !MAU_NHO_HON.matcher(ref).find()) {
            return level == 1 ? "Dương tính (+)" : "Dương tính mạnh (+++)";
        }
        Matcher boKhopKhoangThamChieu = KHOANG_MAU.matcher(ref);
        if (boKhopKhoangThamChieu.find()) {
            double min = Double.parseDouble(boKhopKhoangThamChieu.group(1));
            double max = Double.parseDouble(boKhopKhoangThamChieu.group(2));
            double khoang = Math.max(0.2, max - min);
            double v = level == 1 ? max + khoang * 0.2 : max + khoang * 0.6;
            return formatNum(v, boKhopKhoangThamChieu.group(2));
        }
        Matcher mLt = MAU_NHO_HON.matcher(ref);
        if (mLt.find()) {
            double max = Double.parseDouble(mLt.group(1));
            double v = level == 1 ? max * 1.25 : max * 2.0;
            return formatNum(v, mLt.group(1));
        }
        Matcher mGt = MAU_LON_HON.matcher(ref);
        if (mGt.find()) {
            double min = Double.parseDouble(mGt.group(1));
            double v = level == 1 ? min * 0.85 : min * 0.55;
            return formatNum(v, mGt.group(1));
        }
        return level == 1 ? "Bất thường nhẹ" : "Bất thường nặng";
    }

    // Định dạng num
    private static String formatNum(double value, String template) {
        int cacSoThapPhan = template.contains(".") ? Math.min(2, template.length() - template.indexOf('.') - 1) : 0;
        return String.format(Locale.US, "%." + cacSoThapPhan + "f", value);
    }

    // Xử lý đơn lẻ
    private static List<Object[]> single(String name, String defaultVal, String range, String unit, String eval) {
        return java.util.Collections.singletonList(row(name, defaultVal, range, unit, eval));
    }

    // Xử lý dòng
    private static Object[] row(String name, String defaultVal, String range, String unit, String eval) {
        return new Object[]{name, defaultVal, range, unit, eval};
    }
}
