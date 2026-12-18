package vn.clinicmanagement.infrastructure.persistence.examination;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.infrastructure.persistence.*;
import java.lang.reflect.Field;
import java.sql.Connection;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

/** Đọc/ghi lượt khám thật và rollback toàn bộ dữ liệu kiểm thử. */
class LuotKhamRepositorySQLTest {
    @Test void readWriteRollback() throws Exception {
        org.junit.jupiter.api.Assumptions.assumeTrue(Boolean.getBoolean("clinic.examination.sql"),
                "Bật clinic.examination.sql để chạy với SQL Server đã chuẩn bị dữ liệu.");
        try (Connection ketNoi = SqlConnection.getConnection()) {
            ketNoi.setAutoCommit(false);
            int id;
            try (var cauLenh = ketNoi.createStatement();
                 var ketQua = cauLenh.executeQuery("SELECT TOP 1 id FROM LuotKham WHERE isDeleted=0 AND id>0 ORDER BY id DESC")) {
                assertTrue(ketQua.next()); id = ketQua.getInt(1);
            }
            var quanLyGiaoDich = new JdbcGiaoDichQuanLy();
            Field truong = JdbcGiaoDichQuanLy.class.getDeclaredField("hienTaiKetNoi");
            truong.setAccessible(true);
            @SuppressWarnings("unchecked") ThreadLocal<Connection> hienTai = (ThreadLocal<Connection>) truong.get(quanLyGiaoDich);
            hienTai.set(ketNoi);
            try {
                var khoLuuTru = new LuotKhamRepository(new JdbcConnectionProvider(quanLyGiaoDich));
                var luotKham = khoLuuTru.getById(id).orElseThrow();
                String banGoc = luotKham.getQuaTrinhBenhLy();
                String dauDanhDau = "ROLLBACK-" + UUID.randomUUID();
                luotKham.setQuaTrinhBenhLy(dauDanhDau);
                khoLuuTru.update(luotKham);
                assertEquals(dauDanhDau, khoLuuTru.getById(id).orElseThrow().getQuaTrinhBenhLy());
                ketNoi.rollback();
                assertEquals(banGoc, khoLuuTru.getById(id).orElseThrow().getQuaTrinhBenhLy());
            } finally { ketNoi.rollback(); hienTai.remove(); }
        }
    }
}
