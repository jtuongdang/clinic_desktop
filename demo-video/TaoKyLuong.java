import java.sql.Connection;
import java.time.YearMonth;
import java.time.ZoneId;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.nhansu.tienluong.QuanLyKyLuongRepository;

/** Tạo kỳ lương tháng trước và tháng này bằng chính phần tính lương của ứng dụng. Chỉ chạy trên database demo. */
public class TaoKyLuong {
    public static void main(String[] args) throws Exception {
        try (Connection c = SqlConnection.getConnection()) {
            if (!"clinicDb_VideoDemo".equals(c.getCatalog())) throw new IllegalStateException("Không phải database demo.");
        }
        var giaoDich = new JdbcGiaoDichQuanLy();
        var kho = new QuanLyKyLuongRepository(new JdbcConnectionProvider(giaoDich));
        var thang = YearMonth.now(ZoneId.of("Asia/Ho_Chi_Minh"));
        for (var t : new YearMonth[]{thang.minusMonths(1), thang}) {
            var ketQua = giaoDich.inTransaction(() -> kho.createKyLuong(t, 1));
            if (ketQua.isFailure()) throw new IllegalStateException(t + ": " + ketQua.getError().orElseThrow().thongDiep());
        }
        System.out.println("Đã tính lương tháng " + thang.minusMonths(1) + " và " + thang);
    }
}
