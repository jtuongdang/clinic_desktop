package vn.clinicmanagement.desktop.modules.paraclinical.support;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Mẫu báo cáo gợi ý cho các dịch vụ CĐHA và thăm dò chức năng.
 * Các ngưỡng phụ thuộc tuổi/giới/protocol được ghi rõ thay vì tự áp một ngưỡng người lớn
 * cho toàn bộ bệnh nhân của cơ sở.
 */
public final class ChanDoanHinhAnhKetQuaMau {
    public record DongMau(String ten, String binhThuong, String thamChieu, String donVi) {}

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

    /** level: 0 = mẫu bình thường, 1 = bất thường nhẹ, 2 = bất thường nặng. */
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
        return "Mẫu gợi ý: đối chiếu ảnh thật, tuổi và quy trình của cơ sở trước khi trả kết quả.";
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
        String thamChieu2 = "Không có ngưỡng số chung; đối chiếu chỉ định, kỹ thuật chụp và phim cũ nếu có.";
        return List.of(
                row("Kỹ thuật / chất lượng phim", "Đủ điều kiện đánh giá theo khảo sát", "Đánh giá tư thế, trường chụp và yếu tố hạn chế", ""),
                row("Nhu mô phổi", "Chưa thấy đám mờ khu trú rõ trên phim", thamChieu2, ""),
                row("Màng phổi", "Chưa thấy tràn dịch hoặc tràn khí rõ", thamChieu2, ""),
                row("Tim - trung thất", "Chưa thấy bất thường rõ trên phim", "Đánh giá theo tư thế và kỹ thuật chụp", ""),
                row("Xương và mô mềm", "Chưa thấy bất thường rõ trên vùng khảo sát", thamChieu2, "")
        );
    }

    private static List<DongMau> sieuAmBung() {
        String thamChieu2 = "Theo tuổi, thể trạng, mặt phẳng đo và protocol của cơ sở; không có một ngưỡng chung.";
        return List.of(
                row("Gan", "Chưa ghi nhận bất thường rõ trên khảo sát", thamChieu2, "mm / cm"),
                row("Túi mật - đường mật", "Chưa ghi nhận bất thường rõ trên khảo sát", thamChieu2, "mm / cm"),
                row("Tụy", "Chưa ghi nhận bất thường ở phần quan sát được", thamChieu2, "mm / cm"),
                row("Lách", "Chưa ghi nhận bất thường rõ trên khảo sát", thamChieu2, "mm / cm"),
                row("Thận - hệ tiết niệu", "Chưa ghi nhận bất thường rõ trên khảo sát", thamChieu2, "mm / cm"),
                row("Ổ bụng / dịch tự do", "Chưa ghi nhận dịch tự do ổ bụng", "Đánh giá toàn bộ vùng khảo sát theo chỉ định", "")
        );
    }

    private static List<DongMau> sieuAmTim() {
        String thamChieu2 = "Theo tuổi, giới, diện tích da cơ thể (BSA), phương pháp đo và protocol cơ sở.";
        return List.of(
                row("Buồng tim", "Chưa ghi nhận bất thường rõ theo khảo sát", thamChieu2, "mm"),
                row("EF / chức năng thất trái", "", "Nhập trị số đo thực tế; đối chiếu tuổi, phương pháp và protocol cơ sở", "%"),
                row("Chức năng thất phải", "Đánh giá theo protocol của cơ sở", thamChieu2, ""),
                row("Van tim / Doppler", "Chưa ghi nhận bất thường đáng kể theo khảo sát", "Mô tả van, mức độ và vận tốc đo thực tế", ""),
                row("Màng ngoài tim", "Chưa ghi nhận dịch màng ngoài tim", "Mô tả nếu có dịch hoặc dấu hiệu chèn ép", "")
        );
    }

    private static List<DongMau> dienTim() {
        return List.of(
                row("Tần số tim", "", "Theo tuổi; trẻ em cần dùng bảng tham chiếu theo lứa tuổi", "lần/phút"),
                row("Nhịp", "Nhịp xoang", "Đánh giá hình thái P, QRS và quan hệ P-QRS", ""),
                row("Trục QRS", "", "Theo tuổi; người lớn thường −30° đến +90°", "°"),
                row("Khoảng PR", "", "Người lớn thường 120–200 ms; trẻ em dùng chuẩn theo tuổi", "ms"),
                row("QRS", "", "Người lớn <120 ms; trẻ em dùng chuẩn theo tuổi", "ms"),
                row("QT / QTc", "", "Theo tuổi, giới và công thức hiệu chỉnh; người lớn QTc >450 ms nam / >460 ms nữ thường được xem là kéo dài", "ms"),
                row("ST-T", "Chưa thấy biến đổi ST-T đáng kể", "Đọc theo từng chuyển đạo và bối cảnh lâm sàng", "")
        );
    }

    private static List<DongMau> chung() {
        String thamChieu2 = "Theo chỉ định, protocol kỹ thuật và tiêu chuẩn chuyên môn của cơ sở; đối chiếu khảo sát cũ nếu có.";
        return List.of(
                row("Kỹ thuật / chất lượng khảo sát", "Đủ điều kiện đánh giá theo khảo sát", "Ghi nhận hạn chế kỹ thuật nếu có", ""),
                row("Vùng khảo sát / cấu trúc", "Chưa ghi nhận bất thường đáng kể trên vùng khảo sát", thamChieu2, ""),
                row("So sánh hình ảnh trước", "Chưa có / không áp dụng", "Ghi rõ lần khảo sát và thay đổi nếu có", ""),
                row("Ghi chú", "", "Mô tả phát hiện, vị trí, kích thước và giới hạn khảo sát", "")
        );
    }

    private static DongMau row(String name, String normal, String reference, String unit) {
        return new DongMau(name, normal, reference, unit);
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
                .replace('ý','y').replace('ỳ','y').replace('ỷ','y').replace('ỹ','y').replace('ỵ','y').replace('đ','d');
    }
}
