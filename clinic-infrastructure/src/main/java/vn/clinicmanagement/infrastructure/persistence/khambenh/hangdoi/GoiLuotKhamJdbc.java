package vn.clinicmanagement.infrastructure.persistence.khambenh.hangdoi;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.examination.interfaces.IKhamBenhThaoTacHangDoiRepository.BacSiHangDoi;
import vn.clinicmanagement.application.examination.interfaces.IKhamBenhThaoTacHangDoiRepository.LuotDuocGoi;
import vn.clinicmanagement.application.examination.queue.HangDoiUuTienCauHinh;
import vn.clinicmanagement.application.audit.support.GhiNhatKyKiemToan;
import vn.clinicmanagement.application.audit.model.*;
import vn.clinicmanagement.domain.examination.HangDoiUuTienChinhSach;
import vn.clinicmanagement.domain.examination.HangDoiUuTienChinhSach.UngVien;
import vn.clinicmanagement.infrastructure.persistence.hethong.KiemToanWriteRepository;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;

import java.sql.*;
import java.time.*;
import java.util.*;

/** Chọn và nhận lượt trong cùng transaction. Không tải hồ sơ bệnh án khi chọn hàng chờ. */
public final class GoiLuotKhamJdbc {
    private final JdbcConnectionProvider connections;
    private final Clock clock;
    public GoiLuotKhamJdbc(JdbcConnectionProvider connections) {
        this(connections, Clock.system(ZoneId.of("Asia/Ho_Chi_Minh")));
    }
    public GoiLuotKhamJdbc(JdbcConnectionProvider connections, Clock clock) {
        this.connections = Objects.requireNonNull(connections);
        this.clock = Objects.requireNonNull(clock);
    }
    public List<BacSiHangDoi> bacSi(int facility, int department, int room) {
        try (var lease = connections.acquire()) { return bacSi(lease.connection(),facility,department,room); }
        catch (SQLException ex) { throw new IllegalStateException("Không tải được bác sĩ của phòng khám.",ex); }
    }
    private static List<BacSiHangDoi> bacSi(Connection c, int facility, int department, int room) throws SQLException {
        String sql = """
                SELECT DISTINCT nv.id, CONCAT(nv.ho,N' ',nv.ten) AS ten
                FROM dbo.NhanVien nv
                JOIN dbo.NhanVienVaiTro nvt ON nvt.maNhanVien=nv.id AND nvt.isDeleted=0
                JOIN dbo.VaiTro vt ON vt.id=nvt.maVaiTro AND vt.isDeleted=0 AND vt.tenVaiTro='DOCTOR'
                JOIN dbo.PhanQuyenCoSo pq ON pq.maNhanVien=nv.id AND pq.maCoSo=? AND pq.isDeleted=0
                JOIN dbo.NhanVienKhoa nk ON nk.maNhanVien=nv.id AND (?=0 OR nk.maKhoa=?) AND nk.isDeleted=0
                JOIN dbo.Khoa k ON k.id=nk.maKhoa AND k.maCoSo=pq.maCoSo AND k.isDeleted=0 AND k.hoatDong=1
                JOIN dbo.PhongKham p ON p.maKhoa=k.id AND p.id=? AND p.isDeleted=0 AND p.hoatDong=1
                WHERE nv.isDeleted=0 AND nv.hoatDong=1 ORDER BY ten,nv.id
                """;
        try (var q = c.prepareStatement(sql)) {
            q.setInt(1,facility); q.setInt(2,department); q.setInt(3,department); q.setInt(4,room);
            List<BacSiHangDoi> result = new ArrayList<>();
            try (var rows = q.executeQuery()) {
                while (rows.next()) result.add(new BacSiHangDoi(rows.getInt("id"), rows.getString("ten")));
            }
            return List.copyOf(result);
        }
    }
    private record Row(UngVien candidate, long version, String display, String name) {}

    public Optional<LuotDuocGoi> tiepTheo(PhanQuyenNguCanh auth, int room, int doctor, boolean assignedOnly, int allowedDepartment) {
        return giaoDich(c -> {
            HangDoiKhamDieuPhoiJdbc.khoa(c, doctor, room);
            int department;
            try (var q = c.prepareStatement("SELECT p.maKhoa FROM dbo.PhongKham p JOIN dbo.Khoa k ON k.id=p.maKhoa WHERE p.id=? AND k.maCoSo=? AND (?=0 OR p.maKhoa=?) AND p.hoatDong=1 AND p.isDeleted=0 AND k.hoatDong=1 AND k.isDeleted=0")) {
                q.setInt(1,room); q.setInt(2,auth.idCoSo()); q.setInt(3,allowedDepartment); q.setInt(4,allowedDepartment);
                try (var rows = q.executeQuery()) {
                    if (!rows.next()) throw new SecurityException("Phòng khám ngoài phạm vi được phép.");
                    department=rows.getInt(1);
                }
            }
            if (bacSi(c,auth.idCoSo(), department, room).stream().noneMatch(d -> d.id()==doctor))
                throw new SecurityException("Bác sĩ hoặc phòng khám không còn thuộc phạm vi được phép.");
            HangDoiKhamDieuPhoiJdbc.checkRanh(c, doctor, room, 0);
            LocalDateTime now = LocalDateTime.now(clock);
            var policy = HangDoiUuTienCauHinh.hienTai();
            var order = policy.thuTu(now);
            Row best = null;
            String sql = """
                    SELECT l.id,l.soThuTu,l.soThuTuDisplay,l.thoiGianTiepNhan,l.version,
                           h.thoiGianBatDau AS gioHen,CONCAT(b.ho,N' ',b.ten) AS ten
                    FROM dbo.LuotKham l
                    JOIN dbo.BenhNhan b ON b.id=l.maBenhNhan AND b.isDeleted=0
                    LEFT JOIN dbo.LichHen h ON h.id=l.maLichHen AND h.isDeleted=0
                    WHERE l.maCoSo=? AND l.maKhoa=? AND l.maPhongKham=? AND l.ngayKham=?
                      AND l.isDeleted=0 AND l.trangThai='CHO_KHAM'
                      AND (l.maBacSi=? OR (?=0 AND l.maBacSi IS NULL))
                    """;
            try (var q = c.prepareStatement(sql)) {
                q.setInt(1,auth.idCoSo()); q.setInt(2,department); q.setInt(3,room);
                q.setObject(4,now.toLocalDate()); q.setInt(5,doctor); q.setBoolean(6,assignedOnly);
                q.setFetchSize(64);
                try (var rows = q.executeQuery()) {
                    while (rows.next()) {
                        Timestamp appointment = rows.getTimestamp("gioHen");
                        var u = new UngVien(rows.getInt("id"), rows.getInt("soThuTu"),
                                rows.getTimestamp("thoiGianTiepNhan").toLocalDateTime(),
                                appointment == null ? null : appointment.toLocalDateTime());
                        if (policy.nhom(u,now) == HangDoiUuTienChinhSach.Nhom.CHUA_DEN_GIO) continue;
                        if (best == null || order.compare(u,best.candidate()) < 0)
                            best = new Row(u,rows.getLong("version"),rows.getString("soThuTuDisplay"),rows.getString("ten"));
                    }
                }
            }
            if (best == null) return Optional.empty();
            nhan(c,best,auth.idCoSo(),department,room,doctor,auth.idNhanVien(),now);
            audit(c,auth,best.candidate().idLuotKham());
            return Optional.of(new LuotDuocGoi(best.candidate().idLuotKham(),best.display(),best.name(),
                    policy.nhom(best.candidate(),now).moTa()));
        });
    }
    public void daChon(int id, int facility, int actor, PhanQuyenNguCanh auth) {
        giaoDich(c -> {
            int doctor,room,department;
            long version;
            String status;
            try (var q = c.prepareStatement("SELECT maBacSi,maPhongKham,maKhoa,version,trangThai FROM dbo.LuotKham WHERE id=? AND maCoSo=? AND isDeleted=0")) {
                q.setInt(1,id); q.setInt(2,facility);
                try (var rows = q.executeQuery()) {
                    if (!rows.next()) throw new IllegalStateException("Không tìm thấy lượt khám.");
                    doctor=rows.getInt("maBacSi"); room=rows.getInt("maPhongKham"); department=rows.getInt("maKhoa");
                    version=rows.getLong("version"); status=rows.getString("trangThai");
                }
            }
            if (doctor<=0) doctor=actor;
            if (room<=0) throw new IllegalStateException("Cần chọn phòng khám trước khi gọi bệnh nhân.");
            HangDoiKhamDieuPhoiJdbc.khoa(c,doctor,room);
            HangDoiKhamDieuPhoiJdbc.checkRanh(c,doctor,room,id);
            if (!"CHO_KHAM".equals(status))
                throw new IllegalStateException("Chỉ gọi được lượt đang chờ khám. Vui lòng tải lại hàng chờ.");
            final int doctorId=doctor;
            if (bacSi(c,facility,department,room).stream().noneMatch(d -> d.id()==doctorId))
                throw new IllegalStateException("Cần phân công bác sĩ đang hoạt động trong khoa.");
            var now=LocalDateTime.now(clock);
            nhan(c,new Row(new UngVien(id,0,now,null),version,"",""),facility,department,room,doctor,actor,now);
            if (auth != null) audit(c,auth,id);
            return null;
        });
    }
    private static void nhan(Connection c, Row row, int facility, int department, int room, int doctor,
                             int actor, LocalDateTime now) throws SQLException {
        try (var q = c.prepareStatement("""
                UPDATE dbo.LuotKham SET trangThai='DANG_KHAM',maBacSi=?,thoiGianBatDauKham=?,
                    updatedBy=?,updatedAt=SYSUTCDATETIME(),version=version+1
                WHERE id=? AND version=? AND maCoSo=? AND maKhoa=? AND maPhongKham=?
                  AND trangThai='CHO_KHAM' AND isDeleted=0 AND (maBacSi=? OR maBacSi IS NULL)
                """)) {
            q.setInt(1,doctor); q.setObject(2,now); q.setInt(3,actor); q.setInt(4,row.candidate().idLuotKham());
            q.setLong(5,row.version()); q.setInt(6,facility); q.setInt(7,department); q.setInt(8,room); q.setInt(9,doctor);
            if (q.executeUpdate()!=1) throw new IllegalStateException("Lượt khám đã thay đổi. Vui lòng gọi lại từ hàng chờ mới.");
        }
    }
    private static void audit(Connection c, PhanQuyenNguCanh auth, int id) throws SQLException {
        KiemToanWriteRepository.recordTrongKetNoi(c,GhiNhatKyKiemToan.buildEntry(auth,null,
                KiemToanHanhDongMa.EMR_STARTED,KiemToanTaiNguyenLoai.VISIT,id,KiemToanKetQua.SUCCESS,null));
    }
    @FunctionalInterface private interface Operation<T> { T run(Connection c) throws SQLException; }
    private <T> T giaoDich(Operation<T> operation) {
        try (var lease=connections.acquire()) {
            Connection c=lease.connection();
            boolean own=c.getAutoCommit();
            Savepoint savepoint=null;
            if (own) c.setAutoCommit(false); else savepoint=c.setSavepoint();
            try {
                T result=operation.run(c);
                if (own) c.commit();
                return result;
            } catch (SQLException | RuntimeException ex) {
                try { if (own) c.rollback(); else c.rollback(savepoint); }
                catch (SQLException rollback) { ex.addSuppressed(rollback); }
                throw ex;
            } finally { if (own) c.setAutoCommit(true); }
        } catch (SQLException ex) { throw new IllegalStateException("Không thể gọi lượt khám. Vui lòng thử lại.",ex); }
    }
}
