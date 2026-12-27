package vn.clinicmanagement.desktop.modules.paraclinical.support;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Mẫu báo cáo & khoảng tham chiếu gợi ý cho các dịch vụ CĐHA và thăm dò chức năng.
 * Hỗ trợ điền nhanh theo 3 mức: Mức bình thường (0), Bất thường nhẹ (1), Bất thường nặng (2).
 */
public final class ChanDoanHinhAnhKetQuaMau {
    public record DongMau(
            String ten,
            String binhThuong,
            String batThuongNhe,
            String batThuongNang,
            String thamChieu,
            String donVi) {}

    private enum Nhom { X_QUANG, SIEU_AM_BUNG, SIEU_AM_TIM, DIEN_TIM, CHUNG }

    private ChanDoanHinhAnhKetQuaMau() {}

    public static boolean hoTro(String serviceName) {
        String ten2 = normalize(serviceName);
        return ten2.contains("cdha") || ten2.contains("chan doan hinh anh")
                || ten2.contains("x-quang") || ten2.contains("x quang") || ten2.contains("xray")
                || ten2.contains("sieu am") || ten2.contains("doppler")
                || ten2.contains("dien tam do") || ten2.contains("ecg") || ten2.contains("e.k.g")
                || ten2.contains("ct scanner") || ten2.contains("chup ct") || ten2.contains("mri")
                || ten2.contains("chup cong huong tu") || ten2.contains("noi soi");
    }

    public static List<Object[]> dongTrong(String serviceName) {
        return rowsFor(serviceName).stream()
                .map(row -> new Object[]{row.ten(), "", row.thamChieu(), row.donVi(), ""})
                .toList();
    }

    /** level: 0 = Mức bình thường, 1 = Bất thường nhẹ, 2 = Bất thường nặng. */
    public static List<Object[]> mau(String serviceName, int level) {
        List<Object[]> ketQua = new ArrayList<>();
        for (DongMau dong : rowsFor(serviceName)) {
            String giaTri = level == 0 ? dong.binhThuong() : "";
            // Mức độ chung nằm ở phần kết luận; không gán nặng/nhẹ cho mọi cơ quan khảo sát.
            String danhGia = level == 0 && !giaTri.isBlank() ? "Bình thường" : "";
            ketQua.add(new Object[]{dong.ten(), giaTri, dong.thamChieu(), dong.donVi(), danhGia});
        }
        return List.copyOf(ketQua);
    }

    public static String tieuDeBang() {
        return "Cấu trúc / thông số khảo sát";
    }

    public static String tieuDeKhung() {
        return "Mô tả hình ảnh & kết luận chuyên khoa";
    }

    public static String recordChuMau() {
        return "Chọn mức mẫu nhanh (Bình thường / Bất thường nhẹ / Bất thường nặng) rồi đối chiếu & chỉnh sửa theo ảnh thực tế.";
    }

    public static String openTaMau(String serviceName, int level) {
        String dichVu = serviceName == null || serviceName.isBlank() ? "khảo sát" : serviceName.trim();
        if (level == 0) {
            return "Mẫu bình thường cho " + dichVu
                    + " — [Xác nhận và chỉnh mô tả theo hình ảnh thực tế trước khi trả kết quả].";
        }
        String mucDo = level == 1 ? "bất thường nhẹ" : "bất thường nặng";
        return "Mẫu " + mucDo + " cho " + dichVu
                + " — [Mô tả phát hiện thực tế: vị trí, đặc điểm, kích thước/mức độ và so sánh phim cũ nếu có].";
    }

    public static String ketLuanMau(int level) {
        return switch (level) {
            case 0 -> "Chưa ghi nhận bất thường đáng kể trên khảo sát. [Xác nhận theo ảnh thực tế].";
            case 1 -> "Bất thường nhẹ — [Nhập kết luận chuyên khoa và hướng theo dõi phù hợp].";
            default -> "Bất thường nặng — [Nhập kết luận cụ thể; báo bác sĩ chỉ định theo quy trình cơ sở].";
        };
    }

    public static boolean conNoiDungCho(String value) {
        String vanBan = normalize(value);
        return vanBan.contains("[nhap") || vanBan.contains("[mo ta") || vanBan.contains("[xac nhan")
                || vanBan.contains("[dien") || vanBan.contains("[kiem tra") || vanBan.contains("[chinh sua");
    }

    public static boolean canCoPhatHien(int level) {
        return level > 0;
    }

    public static Optional<String> loiTruocKhiLuu(int level, String summary, String conclusion,
                                                   List<String> findingValues) {
        if (conNoiDungCho(summary) || conNoiDungCho(conclusion)
                || findingValues.stream().anyMatch(ChanDoanHinhAnhKetQuaMau::conNoiDungCho)) {
            return Optional.of("Hãy thay các phần hướng dẫn trong ngoặc bằng mô tả và kết luận đã đối chiếu với hình ảnh thực tế.");
        }
        if (canCoPhatHien(level) && findingValues.stream().noneMatch(value -> value != null && !value.isBlank())) {
            return Optional.of("Mẫu bất thường cần có ít nhất một phát hiện thực tế trong bảng trước khi lưu/trả kết quả.");
        }
        if (summary == null || summary.isBlank() || conclusion == null || conclusion.isBlank()) {
            return Optional.of("CĐHA cần có mô tả hình ảnh và kết luận chuyên khoa trước khi lưu/trả kết quả.");
        }
        return Optional.empty();
    }

    private static List<DongMau> rowsFor(String serviceName) {
        return switch (groupFor(serviceName)) {
            case X_QUANG -> xQuang();
            case SIEU_AM_BUNG -> sieuAmBung();
            case SIEU_AM_TIM -> sieuAmTim();
            case DIEN_TIM -> dienTim();
            case CHUNG -> chung();
        };
    }

    private static Nhom groupFor(String serviceName) {
        String ten2 = normalize(serviceName);
        if (ten2.contains("dien tam do") || ten2.contains("ecg") || ten2.contains("e.k.g")) return Nhom.DIEN_TIM;
        if (ten2.contains("sieu am") && (ten2.contains("tim") || ten2.contains("van tim"))) return Nhom.SIEU_AM_TIM;
        if (ten2.contains("sieu am") && (ten2.contains("bung") || ten2.contains("gan") || ten2.contains("tiet nieu"))) return Nhom.SIEU_AM_BUNG;
        if (ten2.contains("x-quang") || ten2.contains("x quang") || ten2.contains("xray")) return Nhom.X_QUANG;
        return Nhom.CHUNG;
    }

    private static List<DongMau> xQuang() {
        return List.of(
                row("Nhu mô phổi",
                        "Hai trường phổi sáng đều, không đám mờ khu trú",
                        "Tăng đậm vân phế quản vùng rốn phổi và đáy phổi",
                        "Đám mờ đông đặc thùy dưới phổi, nghi viêm phổi nặng",
                        "Sáng đều, không đám mờ / nốt khu trú", ""),
                row("Màng phổi",
                        "Góc sườn hoành hai bên nhọn, không tràn dịch/khí",
                        "Dày dính nhẹ màng phổi đáy, góc sườn hoành hơi tù",
                        "Tràn dịch màng phổi lượng vừa-nhiều, mờ góc sườn hoành",
                        "Góc sườn hoành nhọn, không dịch/khí", ""),
                row("Tim - trung thất",
                        "Chỉ số tim/ngực 0.46, trung thất cân đối",
                        "Chỉ số tim/ngực 0.52, cung thất trái hơi đậm",
                        "Bóng tim to (chỉ số tim/ngực 0.62), trung thất rộng",
                        "Chỉ số tim/ngực < 0.50", "tỷ lệ"),
                row("Xương và mô mềm",
                        "Khung xương lồng ngực và mô mềm bình thường",
                        "Thoái hóa nhẹ đốt sống ngực",
                        "Gãy cung xương sườn / tổn thương tiêu xương",
                        "Nguyên vẹn, không gãy/khuyết xương", ""),
                row("Kỹ thuật chụp",
                        "Phim chụp đúng tư thế, hít sâu đạt chuẩn",
                        "Phim hơi xoay nhẹ, vẫn đủ điều kiện đọc",
                        "Bệnh nhân khó hít sâu do đau ngực/khó thở",
                        "Đủ tiêu chuẩn chẩn đoán", "")
        );
    }

    private static List<DongMau> sieuAmBung() {
        return List.of(
                row("Gan",
                        "KT 122 mm, bờ đều, nhu mô đồng nhất, không khối khu trú",
                        "KT 148 mm, nhu mô tăng âm nhẹ lan tỏa (gan nhiễm mỡ độ I)",
                        "KT 168 mm, nhu mô thô, có khối giảm âm khu trú Ø 32 mm",
                        "KT < 140 mm, bờ đều, nhu mô đồng nhất", "mm"),
                row("Túi mật - đường mật",
                        "Thành mỏng 2 mm, dịch mật trong, OMC 4 mm, không sỏi",
                        "Thành dày nhẹ 3.5 mm, có bùn mật / sỏi nhỏ Ø 5 mm",
                        "Thành dày 6 mm, sỏi kẹt cổ túi mật Ø 14 mm, giãn OMC 9 mm",
                        "Thành < 3 mm, OMC < 6 mm, không sỏi", "mm"),
                row("Tụy",
                        "KT bình thường (đầu tụy 22 mm), nhu mô đều, ống tụy không giãn",
                        "Nhu mô tăng âm nhẹ không đều, chưa thấy khối khu trú",
                        "Tụy phù nề to (đầu 36 mm), thâm nhiễm & dịch quanh tụy",
                        "Đầu < 30 mm, thân < 25 mm, ống tụy < 2 mm", "mm"),
                row("Lách",
                        "KT 95 mm, nhu mô đồng nhất, không tổn thương khu trú",
                        "KT 126 mm, hơi to nhẹ, nhu mô đồng nhất",
                        "Lách to 152 mm, có vùng giảm âm khu trú",
                        "KT < 120 mm, nhu mô đồng nhất", "mm"),
                row("Thận - hệ tiết niệu",
                        "Thận P 104 mm, Thận T 106 mm, nhu mô đều, không sỏi, không ứ nước",
                        "Thận P có sỏi nhỏ Ø 4 mm, chưa giãn đài bể thận",
                        "Sỏi thận/niệu quản Ø 12 mm gây ứ nước độ II-III",
                        "KT 90 - 120 mm, không sỏi, không ứ nước", "mm"),
                row("Ổ bụng / dịch tự do",
                        "Không thấy dịch tự do ổ bụng",
                        "Ít dịch tự do túi cùng Douglas lớp mỏng ~8 mm",
                        "Dịch tự do ổ bụng lượng vừa-nhiều (lớp dịch > 30 mm)",
                        "Không có dịch tự do ổ bụng", "mm")
        );
    }

    private static List<DongMau> sieuAmTim() {
        return List.of(
                row("EF / chức năng thất trái",
                        "64",
                        "52",
                        "38",
                        "55 - 70 %", "%"),
                row("Buồng tim (LVIDd)",
                        "46 mm, các buồng tim không giãn",
                        "54 mm, giãn nhẹ buồng nhĩ trái",
                        "62 mm, giãn rõ thất trái và nhĩ trái",
                        "39 - 53 mm (nữ) / 42 - 58 mm (nam)", "mm"),
                row("Van tim / Doppler",
                        "Các van tim mềm mại, đóng mở tốt, không hở/hẹp bệnh lý",
                        "Hở van hai lá / van ba lá mức độ nhẹ (1/4)",
                        "Hở van hai lá mức độ vừa-nặng (3/4), tăng áp ĐM phổi",
                        "Không hẹp, hở sinh lý ≤ 1/4", ""),
                row("Chức năng thất phải (TAPSE)",
                        "21 mm, chức năng thất phải bình thường",
                        "16 mm, giảm nhẹ chức năng thất phải",
                        "12 mm, suy giảm chức năng thất phải",
                        "≥ 17 mm", "mm"),
                row("Màng ngoài tim",
                        "Không có dịch màng ngoài tim",
                        "Ít dịch màng ngoài tim lớp mỏng 4 mm",
                        "Tràn dịch màng ngoài tim lượng vừa-nhiều (> 15 mm)",
                        "Không có dịch màng ngoài tim", "mm")
        );
    }

    private static List<DongMau> dienTim() {
        return List.of(
                row("Tần số tim", "74", "104", "132", "60 - 100 lần/phút", "lần/phút"),
                row("Nhịp", "Nhịp xoang đều", "Nhịp xoang nhanh nhẹ / NTT nhĩ thưa", "Rung nhĩ đáp ứng thất nhanh", "Nhịp xoang đều", ""),
                row("Trục QRS", "+45", "-20", "-45 (lệch trái)", "-30° đến +90°", "°"),
                row("Khoảng PR", "156", "210", "240 (block AV)", "Người lớn thường 120–200 ms; trẻ em dùng chuẩn theo tuổi", "ms"),
                row("Phức bộ QRS", "86", "108", "136 (block nhánh)", "Người lớn thường < 120 ms; trẻ em dùng chuẩn theo tuổi", "ms"),
                row("QTc", "412", "455", "495 (kéo dài)", "< 450 ms (nam) / < 460 ms (nữ)", "ms"),
                row("Đoạn ST - sóng T", "Đẳng điện, không biến đổi bệnh lý", "Sóng T dẹt nhẹ không đặc hiệu", "ST chênh lên > 2 mm chuyển đạo trước tim", "ST đẳng điện, sóng T dương bình thường", "")
        );
    }

    private static List<DongMau> chung() {
        return List.of(
                row("Vùng khảo sát / cấu trúc",
                        "Cấu trúc vùng khảo sát bình thường, không tổn thương khu trú",
                        "Ghi nhận biến đổi / viêm nhẹ tại vùng khảo sát",
                        "Tổn thương khu trú rõ tại vùng khảo sát, cần đánh giá chuyên sâu",
                        "Cấu trúc bình thường, không tổn thương khu trú", ""),
                row("Mạch máu / dịch bất thường",
                        "Không thấy tụ dịch hay tăng sinh mạch bất thường",
                        "Ít dịch lớp mỏng khu trú",
                        "Tụ dịch / tăng sinh mạch bất thường rõ",
                        "Không tụ dịch bất thường", ""),
                row("Kỹ thuật / chất lượng hình ảnh",
                        "Hình ảnh rõ nét, đủ điều kiện chẩn đoán",
                        "Đủ điều kiện đánh giá theo chỉ định",
                        "Hạn chế nhẹ nhưng thấy rõ tổn thương chính",
                        "Đạt chuẩn chẩn đoán", "")
        );
    }

    private static DongMau row(String name, String normal, String mild, String severe, String reference, String unit) {
        return new DongMau(name, normal, mild, severe, reference, unit);
    }

    private static String normalize(String value) {
        if (value == null) return "";
        return value.trim().toLowerCase(Locale.ROOT)
                .replace('á','a').replace('à','a').replace('ả','a').replace('ã','a').replace('ạ','a')
                .replace('ă','a').replace('ắ','a').replace('ằ','a').replace('ẳ','a').replace('ẵ','a').replace('ặ','a')
                .replace('â','a').replace('ấ','a').replace('ầ','a').replace('ẩ','a').replace('ẫ','a').replace('ậ','a')
                .replace('é','e').replace('è','e').replace('ẻ','e').replace('ẽ','e').replace('ẹ','e')
                .replace('ê','e').replace('ế','e').replace('ề','e').replace('ể','e').replace('ễ','e').replace('ệ','e')
                .replace('í','i').replace('ì','i').replace('ỉ','i').replace('ĩ','i').replace('ị','i')
                .replace('ó','o').replace('ò','o').replace('ỏ','o').replace('õ','o').replace('ọ','o')
                .replace('ô','o').replace('ố','o').replace('ồ','o').replace('ổ','o').replace('ỗ','o').replace('ộ','o')
                .replace('ơ','o').replace('ớ','o').replace('ờ','o').replace('ở','o').replace('ỡ','o').replace('ợ','o')
                .replace('ú','u').replace('ù','u').replace('ủ','u').replace('ũ','u').replace('ụ','u')
                .replace('ư','u').replace('ứ','u').replace('ừ','u').replace('ử','u').replace('ữ','u').replace('ự','u')
                .replace('ý','y').replace('ỳ','y').replace('ỷ','y').replace('ỹ','y').replace('ỵ','y')
                .replace('đ','d');
    }
}
