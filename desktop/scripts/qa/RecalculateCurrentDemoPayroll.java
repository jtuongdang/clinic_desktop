import java.nio.file.*;
import java.sql.*;
import java.time.*;
import java.util.*;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.*;
import vn.clinicmanagement.infrastructure.persistence.nhansu.tienluong.QuanLyKyLuongRepository;

/** Recalculate only the current, already-open demo period. Preview rolls back. */
class RecalculateCurrentDemoPayroll {
    static String json(Connection c, String select) throws SQLException {
        var value = new StringBuilder();
        try (var q = c.createStatement(); var rows = q.executeQuery(select + " FOR JSON PATH,INCLUDE_NULL_VALUES")) {
            while (rows.next()) value.append(rows.getString(1));
        }
        return value.toString();
    }

    public static void main(String[] args) throws Exception {
        if (args.length < 1 || args.length > 2) throw new IllegalArgumentException("config.properties [--apply]");
        boolean apply = args.length == 2 && "--apply".equals(args[1]);
        if (args.length == 2 && !apply) throw new IllegalArgumentException("Unknown option");
        Properties properties = new Properties();
        try (var in = Files.newInputStream(Path.of(args[0]))) { properties.load(in); }
        SqlConnection.configure(properties.getProperty("db.url"), properties.getProperty("db.username"), properties.getProperty("db.password"));
        var month = YearMonth.now(ZoneId.of("Asia/Ho_Chi_Minh"));
        var transactions = new JdbcGiaoDichQuanLy();
        var connections = new JdbcConnectionProvider(transactions);
        var payroll = new QuanLyKyLuongRepository(connections);
        var result = transactions.inTransaction(() -> {
            try (var lease = connections.acquire()) {
                var c = lease.connection();
                if (!"clinicDb_Demo".equals(c.getCatalog())) throw new IllegalStateException("Demo database required");
                int period;
                try (var q = c.prepareStatement("SELECT id,daChot FROM dbo.KyLuong WITH(UPDLOCK,HOLDLOCK) WHERE nam=? AND thang=? AND isDeleted=0")) {
                    q.setInt(1, month.getYear()); q.setInt(2, month.getMonthValue());
                    try (var rows = q.executeQuery()) {
                        if (!rows.next() || rows.getBoolean("daChot")) throw new IllegalStateException("Current period must already be open");
                        period = rows.getInt("id");
                        if (rows.next()) throw new IllegalStateException("Duplicate payroll period");
                    }
                }
                var queries = List.of(
                    "SELECT * FROM dbo.KyLuong ORDER BY id",
                    "SELECT * FROM dbo.BangLuong WHERE maKyLuong<>" + period + " ORDER BY id",
                    "SELECT * FROM dbo.LichLamViec ORDER BY id",
                    "SELECT * FROM dbo.ChamCong ORDER BY id",
                    "SELECT id,phuCapThuCong,thuLaoKhamThuCong,khauTruThuCong,CASE WHEN phuCapThuCong=1 THEN tongPhuCap END allowance,CASE WHEN thuLaoKhamThuCong=1 THEN tongThuLaoKham END fees,CASE WHEN khauTruThuCong=1 THEN tongKhauTru END deductions FROM dbo.BangLuong WHERE maKyLuong=" + period + " AND isDeleted=0 ORDER BY id");
                var before = new ArrayList<String>();
                for (String query : queries) before.add(json(c, query));
                var calculated = payroll.calculateKyLuong(month, 1);
                if (calculated.isFailure()) throw new IllegalStateException(calculated.getErrorCode().orElse("PAYROLL_FAILED"));
                if (calculated.valueOrThrow() != period) throw new IllegalStateException("Unexpected target period");
                for (int i = 0; i < queries.size(); i++) {
                    if (!before.get(i).equals(json(c, queries.get(i)))) throw new IllegalStateException("Protected data changed in check " + i);
                }
                try (var q = c.createStatement(); var rows = q.executeQuery("SELECT COUNT(*) employees,SUM(thucLinh) netTotal,MIN(thucLinh) minimumNet FROM dbo.BangLuong WHERE maKyLuong=" + period + " AND isDeleted=0")) {
                    rows.next();
                    if (rows.getBigDecimal("minimumNet").signum() < 0) throw new IllegalStateException("Negative salary");
                    System.out.println("PAYROLL_SUMMARY | " + month + " | " + period + " | " + rows.getInt("employees") + " | " + rows.getBigDecimal("netTotal") + " | OPEN");
                }
                try (var q = c.createStatement(); var rows = q.executeQuery("SELECT n.username,b.luongCoBan,b.heSoLuong,b.thucLinh-b.tongPhuCap-b.tongThuLaoKham+b.tongKhauTru earned,b.tongPhuCap,b.tongThuLaoKham,b.tongKhauTru,b.thucLinh FROM dbo.BangLuong b JOIN dbo.NhanVien n ON n.id=b.maNhanVien WHERE b.maKyLuong=" + period + " AND b.isDeleted=0 ORDER BY n.id")) {
                    while (rows.next()) {
                        var values = new ArrayList<String>();
                        values.add("PAYROLL_LINE"); values.add(rows.getString(1));
                        values.add(Integer.toString(month.getMonthValue())); values.add(Integer.toString(month.getYear()));
                        for (int i = 2; i <= 8; i++) values.add(rows.getString(i));
                        System.out.println(String.join(" | ", values));
                    }
                }
                System.out.println("PASS current period stays open; other periods, attendance, roster and manual amounts unchanged");
                return apply ? KetQua.success(period) : KetQua.failure("PREVIEW_ROLLBACK", "Verified preview");
            } catch (Exception error) {
                error.printStackTrace(System.err);
                return KetQua.<Integer>failure("RECALC_FAILED", error.getMessage());
            }
        });
        if (apply && result.isSuccess()) System.out.println("APPLIED current payroll; period remains OPEN");
        else if (!apply && "PREVIEW_ROLLBACK".equals(result.getErrorCode().orElse(""))) System.out.println("PREVIEW PASSED; changes rolled back");
        else throw new IllegalStateException("Recalculation rolled back: " + result.getErrorCode().orElse("unknown"));
    }
}
