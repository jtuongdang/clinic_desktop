#!/usr/bin/env bash
set -euo pipefail

DIR="$(cd "$(dirname "$0")" && pwd)"
JAR="$DIR/../clinic-desktop/target/clinic-desktop-1.0.0-SNAPSHOT.jar"
SQL_FILES=(
  "$DIR/sql-phu/V60_extend_item_pharmacy_fields.sql"
  "$DIR/sql-phu/V61_enrich_item_pharmacy_data.sql"
)

for sql_file in "${SQL_FILES[@]}"; do
  if [ ! -r "$sql_file" ]; then
    printf 'Thiếu file SQL bảo trì hoặc không đọc được: %s\n' "$sql_file" >&2
    exit 1
  fi
done

if [ ! -f "$JAR" ]; then
  echo "Chưa có file JAR. Đang build clinic-desktop..."
  (cd "$DIR/.." && mvn -pl clinic-desktop -am -DskipTests package)
fi

TMP_JAVA="$(mktemp /tmp/ApplyItemEnrichment.XXXXXX.java)"
trap 'rm -f "$TMP_JAVA"' EXIT

cat <<'JAVA' > "$TMP_JAVA"
import java.io.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.sql.*;
import java.util.*;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.kho.nhathuoc.NhaThuocDanhSachRepository;

public class ApplyItemEnrichment {
    private static final Map<String, String> HUONG_DAN = Map.ofEntries(
            Map.entry("THUOC001", "Uống trực tiếp hoặc pha loãng với nước vào buổi sáng, liều theo cân nặng/chỉ định bác sĩ."),
            Map.entry("THUOC002", "Bôi lớp mỏng lên vùng da tổn thương 5 lần/ngày cách nhau 4 giờ trong 5 ngày."),
            Map.entry("THUOC003", "Uống khi sốt >= 38.5°C hoặc đau, cách nhau tối thiểu 4-6 giờ, tối đa 4g/ngày ở người lớn."),
            Map.entry("THUOC004", "Pha 1 gói với nửa ly nước, uống trước bữa ăn hoặc khi đau thượng vị."),
            Map.entry("THUOC005", "Pha với nước đun sôi để nguội, uống ngay đầu bữa ăn, dùng đủ liệu trình 5-7 ngày theo đơn."),
            Map.entry("THUOC006", "Hòa tan viên trong nước hoặc uống nguyên viên ngay đầu bữa ăn, ngày 2-3 lần theo đơn."),
            Map.entry("THUOC007", "Lắc kỹ trước khi dùng, uống 1 lần/ngày theo cân nặng trong 3-5 ngày theo đơn bác sĩ."),
            Map.entry("THUOC008", "Hòa tan gói cốm trong nửa ly nước, uống sau ăn; tránh dùng ngay trước khi đi ngủ."),
            Map.entry("THUOC009", "Uống sau bữa ăn kèm nhiều nước để tăng tác dụng long đờm, liều theo tuổi."),
            Map.entry("THUOC010", "Pha cốm với 15ml nước, khuấy đều để 2-3 phút rồi uống trước bữa ăn sáng 30 phút."),
            Map.entry("THUOC011", "Uống trước bữa ăn 15-30 phút, dùng ngắn ngày theo chỉ định bác sĩ."),
            Map.entry("THUOC012", "Pha đúng 1 gói với 200ml nước đun sôi để nguội, uống từng ngụm nhỏ bù nước điện giải."),
            Map.entry("THUOC013", "Xịt 1-2 nhát mỗi bên mũi, 2-6 lần/ngày để vệ sinh và làm ẩm niêm mạc mũi."),
            Map.entry("THUOC014", "Uống trực tiếp trong hoặc ngay sau bữa ăn để tăng hấp thu và giảm kích ứng dạ dày."),
            Map.entry("THUOC015", "Nhai hoặc uống với nước trong bữa ăn; liều tẩy giun theo chỉ định bác sĩ."),
            Map.entry("THUOC016", "Lắc kỹ bình xịt, xịt 1-2 nhát khi khó thở/co thắt phế quản theo hướng dẫn bác sĩ."),
            Map.entry("THUOC017", "Uống 1 gói/ngày vào buổi tối; có thể trộn với thức ăn mềm nguội."),
            Map.entry("THUOC018", "Ngậm dưới lưỡi cho tan dần hoặc uống với nhiều nước, ngày 2-3 lần theo đơn."),
            Map.entry("THUOC019", "Uống sau ăn sáng để giảm kích ứng dạ dày; không tự ý ngưng thuốc đột ngột."),
            Map.entry("THUOC020", "Uống 1 viên/ngày vào buổi tối; thận trọng khi lái xe hoặc vận hành máy móc."),
            Map.entry("THUOC021", "Uống 1 lần/ngày theo liều tuổi, có thể uống cùng hoặc không cùng bữa ăn."),
            Map.entry("THUOC022", "Làm ấm lọ trong lòng bàn tay, nhỏ tai 3-6 giọt x 2 lần/ngày theo đơn bác sĩ."),
            Map.entry("THUOC023", "Nhỏ 1-2 giọt mỗi bên mũi khi nghẹt mũi, không dùng liên tục quá 5-7 ngày."),
            Map.entry("THUOC024", "Uống sau bữa ăn no để bảo vệ dạ dày, cách nhau 6-8 giờ khi đau hoặc sốt."),
            Map.entry("THUOC025", "Uống 1 viên/ngày sau ăn sáng; tránh uống vào buổi tối muộn.")
    );

    public static void main(String[] args) throws Exception {
        try (Connection c = SqlConnection.getConnection()) {
            try (Statement st = c.createStatement()) {
                for (String path : args) {
                    System.out.println("Running: " + path);
                    st.execute(Files.readString(Path.of(path)));
                }
            }

            // Đồng bộ các trường XML trong thongTinThuoc (huongDan, giaBHYT, giaVienPhi, vatBan) cho toàn bộ thuốc
            int xmlUpdated = 0;
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT id, maItem, giaBanMacDinh, thuocBHYT, ISNULL(duongDung, N'Uống') AS duongDung, thongTinThuoc "
                  + "FROM dbo.Item WHERE isDeleted=0 AND loaiItem='THUOC'");
                 ResultSet rs = ps.executeQuery();
                 PreparedStatement upd = c.prepareStatement("UPDATE dbo.Item SET thongTinThuoc=? WHERE id=?")) {
                while (rs.next()) {
                    int id = rs.getInt("id");
                    String code = rs.getString("maItem");
                    BigDecimal giaBan = rs.getBigDecimal("giaBanMacDinh");
                    if (giaBan == null) giaBan = BigDecimal.ZERO;
                    Boolean bhyt = (Boolean) rs.getObject("thuocBHYT");
                    String duongDung = rs.getString("duongDung");
                    Map<String, String> meta = new LinkedHashMap<>(NhaThuocDanhSachRepository.giaiMaBieuMauThuoc(rs.getString("thongTinThuoc")));

                    if (meta.getOrDefault("huongDan", "").isBlank()) {
                        meta.put("huongDan", HUONG_DAN.getOrDefault(code, "Dùng đường " + duongDung.toLowerCase() + " theo đúng liều chỉ định của bác sĩ."));
                    }
                    if (isBlankOrZero(meta.get("giaVienPhi")) && giaBan.signum() > 0) {
                        meta.put("giaVienPhi", giaBan.stripTrailingZeros().toPlainString());
                    }
                    if (isBlankOrZero(meta.get("giaBHYT")) && Boolean.TRUE.equals(bhyt) && giaBan.signum() > 0) {
                        meta.put("giaBHYT", giaBan.stripTrailingZeros().toPlainString());
                    }
                    if (isBlankOrZero(meta.get("vatBan"))) {
                        meta.put("vatBan", "5");
                    }
                    if ("THUOC025".equals(code) && meta.getOrDefault("thucPhamChucNang", "").isBlank()) {
                        meta.put("thucPhamChucNang", "false");
                    }

                    Properties props = new Properties();
                    props.putAll(meta);
                    try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                        props.storeToXML(out, "Thông tin bổ sung danh mục thuốc", StandardCharsets.UTF_8);
                        upd.setString(1, out.toString(StandardCharsets.UTF_8));
                        upd.setInt(2, id);
                        upd.executeUpdate();
                        xmlUpdated++;
                    }
                }
            }
            System.out.println("Synced XML thongTinThuoc (huongDan, giaBHYT, giaVienPhi, vatBan) for " + xmlUpdated + " drugs.");

            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery(
                    "SELECT loaiItem, COUNT(*) total, "
                  + "SUM(CASE WHEN maThuocBHYT IS NOT NULL AND maThuocBHYT <> N'' THEN 1 ELSE 0 END) hasBhyt, "
                  + "SUM(CASE WHEN maVach IS NOT NULL AND maVach <> N'' THEN 1 ELSE 0 END) hasBarcode, "
                  + "SUM(CASE WHEN maTuongDuong IS NOT NULL AND maTuongDuong <> N'' THEN 1 ELSE 0 END) hasEq, "
                  + "SUM(CASE WHEN canhBaoHSD > 0 THEN 1 ELSE 0 END) hasHsd "
                  + "FROM dbo.Item WHERE isDeleted=0 GROUP BY loaiItem ORDER BY loaiItem")) {
                System.out.println("=== Kết quả sau khi bổ sung dữ liệu ===");
                while (rs.next()) {
                    System.out.printf("  %-10s | Tổng: %2d | Mã BHYT: %2d | Mã vạch: %2d | Mã TĐ: %2d | Cảnh báo HSD: %2d%n",
                            rs.getString(1), rs.getInt(2), rs.getInt(3), rs.getInt(4), rs.getInt(5), rs.getInt(6));
                }
            }
        }
    }

    private static boolean isBlankOrZero(String s) {
        if (s == null || s.isBlank()) return true;
        try { return new BigDecimal(s.trim()).signum() == 0; }
        catch (Exception e) { return false; }
    }
}
JAVA

java -cp "$JAR" "$TMP_JAVA" "${SQL_FILES[@]}"
