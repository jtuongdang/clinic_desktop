package vn.clinicmanagement.infrastructure.persistence.khambenh.hangdoi;

import java.sql.Connection;
import java.sql.SQLException;

/** Khóa transaction dùng chung cho mọi đường bắt đầu khám, kể cả hai máy khác nhau. */
public final class HangDoiKhamDieuPhoiJdbc {
    private HangDoiKhamDieuPhoiJdbc() {}

    public static void khoa(Connection c, int doctor, Integer room) throws SQLException {
        if (c.getAutoCommit()) throw new IllegalStateException("Gọi bệnh nhân phải nằm trong giao dịch.");
        if (doctor <= 0) throw new IllegalStateException("Cần phân công bác sĩ trước khi gọi khám.");
        khoaTaiNguyen(c, "clinic.exam.doctor." + doctor);
        if (room != null && room > 0) khoaTaiNguyen(c, "clinic.exam.room." + room);
    }
    private static void khoaTaiNguyen(Connection c, String resource) throws SQLException {
        try (var q = c.prepareStatement("""
                IF @@TRANCOUNT=0 BEGIN TRANSACTION;
                DECLARE @result int;
                EXEC @result = sys.sp_getapplock @Resource=?, @LockMode='Exclusive',
                     @LockOwner='Transaction', @LockTimeout=5000;
                SELECT @result;
                """)) {
            q.setQueryTimeout(8);
            q.setString(1, resource);
            try (var rs = q.executeQuery()) {
                if (!rs.next() || rs.getInt(1) < 0)
                    throw new IllegalStateException("Hàng chờ đang được cập nhật. Vui lòng thử lại.");
            }
        }
    }
    public static void checkRanh(Connection c, int doctor, Integer room, int excludeVisit) throws SQLException {
        try (var q = c.prepareStatement("""
                SELECT TOP(1) id FROM dbo.LuotKham
                WHERE isDeleted=0 AND trangThai='DANG_KHAM' AND id<>?
                  AND (maBacSi=? OR (? IS NOT NULL AND maPhongKham=?))
                """)) {
            q.setInt(1, excludeVisit); q.setInt(2, doctor);
            q.setObject(3, room, java.sql.Types.INTEGER); q.setObject(4, room, java.sql.Types.INTEGER);
            try (var rs = q.executeQuery()) {
                if (rs.next()) throw new IllegalStateException("Bác sĩ hoặc phòng đang khám bệnh nhân khác. Hoàn tất lượt hiện tại trước khi gọi tiếp.");
            }
        }
    }
}
