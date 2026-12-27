package vn.clinicmanagement.infrastructure.persistence.dicu;

import java.sql.Connection;
import java.sql.SQLException;

public final class SqlKichBanKiemThu {
    private SqlKichBanKiemThu() {}

    public static void chay(Connection ketNoi, String kichBan) throws SQLException {
        CoSoDuLieuDiCuChay.executeSqlScript(ketNoi, kichBan);
    }
}
