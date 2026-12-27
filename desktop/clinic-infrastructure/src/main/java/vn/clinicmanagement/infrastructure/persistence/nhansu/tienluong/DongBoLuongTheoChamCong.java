package vn.clinicmanagement.infrastructure.persistence.nhansu.tienluong;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/** Tính lại dòng lương liên quan khi nhân sự sửa giờ công, trong cùng giao dịch. */
public final class DongBoLuongTheoChamCong {
    private DongBoLuongTheoChamCong() {}

    public record KyMo(int id, YearMonth thang) {}

    public static List<KyMo> khoaKyLuongDangMo(Connection c, LocalDate ngayCa,
                                                LocalDateTime ketThucCa) throws SQLException {
        YearMonth thang = YearMonth.from(ngayCa);
        YearMonth thangCuoi = YearMonth.from(ketThucCa.minusNanos(1));
        List<KyMo> cacKy = new ArrayList<>();
        try (var q = c.prepareStatement("""
                SELECT id, thang, nam FROM dbo.KyLuong WITH (UPDLOCK, HOLDLOCK)
                WHERE isDeleted = 0 AND daChot = 0
                  AND ((thang = ? AND nam = ?) OR (thang = ? AND nam = ?))
                ORDER BY nam, thang, id
                """)) {
            q.setInt(1, thang.getMonthValue());
            q.setInt(2, thang.getYear());
            q.setInt(3, thangCuoi.getMonthValue());
            q.setInt(4, thangCuoi.getYear());
            try (var r = q.executeQuery()) {
                while (r.next()) cacKy.add(new KyMo(r.getInt("id"),
                        YearMonth.of(r.getInt("nam"), r.getInt("thang"))));
            }
        }
        return cacKy;
    }

    public static void tinhLaiDongLuong(Connection c, List<KyMo> cacKy, int employeeId,
                                        int actorId, LocalDateTime now) throws SQLException {
        for (var ky : cacKy) {
            Integer idDong = null;
            try (var q = c.prepareStatement("""
                    SELECT id FROM dbo.BangLuong WITH (UPDLOCK, HOLDLOCK)
                    WHERE maKyLuong = ? AND maNhanVien = ? AND isDeleted = 0
                    """)) {
                q.setInt(1, ky.id());
                q.setInt(2, employeeId);
                try (var r = q.executeQuery()) {
                    if (r.next()) {
                        idDong = r.getInt(1);
                        if (r.next()) throw new SQLException("Nhân viên có nhiều dòng lương trong kỳ.");
                    }
                }
            }
            if (idDong != null) LuongTheoCongJdbc.update(c, ky.thang(), ky.id(), idDong, actorId, now, null);
        }
    }
}
