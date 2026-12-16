package vn.clinicmanagement.infrastructure.persistence.identity;

import vn.clinicmanagement.application.hr.NhanSuLichChamCongPort.AttendanceRow;
import vn.clinicmanagement.application.hr.NhanSuLichChamCongPort.RoomOption;
import vn.clinicmanagement.application.hr.NhanSuLichChamCongPort.ScheduleRow;
import vn.clinicmanagement.application.hr.NhanSuLichChamCongPort.ShiftDetail;
import vn.clinicmanagement.application.hr.NhanSuLichChamCongPort.ShiftOption;
import vn.clinicmanagement.application.hr.NhanSuLichChamCongPort.ShiftTypeOption;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Date;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import static vn.clinicmanagement.infrastructure.persistence.identity.NhanSuQueryRepository.*;

/** Truy vấn và cập nhật ca trực, lịch làm việc và chấm công. */
final class NhanSuLichChamCongQueryRepository {
    private final JdbcConnectionProvider connections;

    NhanSuLichChamCongQueryRepository(JdbcConnectionProvider connections) {
        this.connections = connections;
    }

    List<AttendanceRow> listAttendance(int facilityId, int month, int year) {
        String sql = """
                SELECT cc.id, ISNULL(nv.maNhanVien, N'') maNhanVien,
                       LTRIM(RTRIM(CONCAT(ISNULL(nv.ho, N''), N' ', ISNULL(nv.ten, N'')))) fullName,
                       llv.ngayLamViec, ISNULL(ct.tenCa, N'Ca hành chính') tenCa,
                       cc.thoiGianCheckIn, cc.thoiGianCheckOut,
                       ISNULL(cc.trangThai, N'DUNG_GIO') trangThai,
                       ISNULL(cc.soGioLam, 0) soGioLam,
                       ISNULL(cc.soGioDiMuon, 0) soGioDiMuon
                FROM dbo.ChamCong cc
                JOIN dbo.LichLamViec llv ON llv.id = cc.maLichLamViec
                JOIN dbo.NhanVien nv ON nv.id = llv.maNhanVien
                LEFT JOIN dbo.CaTruc ct ON ct.id = llv.maCaTruc
                WHERE cc.isDeleted = 0 AND llv.isDeleted = 0
                  AND llv.maCoSo = ? AND MONTH(llv.ngayLamViec) = ? AND YEAR(llv.ngayLamViec) = ?
                ORDER BY llv.ngayLamViec DESC, cc.id DESC
                """;
        List<AttendanceRow> rows = new ArrayList<>();
        try (var lease = connections.acquire();
             var ps = lease.connection().prepareStatement(sql)) {
            ps.setInt(1, facilityId);
            ps.setInt(2, month);
            ps.setInt(3, year);
            try (var rs = ps.executeQuery()) {
                while (rs.next()) {
                    Date d = rs.getDate("ngayLamViec");
                    rows.add(new AttendanceRow(
                            rs.getInt("id"), text(rs, "maNhanVien"), text(rs, "fullName"),
                            d != null ? d.toLocalDate() : LocalDate.now(), text(rs, "tenCa"),
                            ts(rs, "thoiGianCheckIn"), ts(rs, "thoiGianCheckOut"),
                            text(rs, "trangThai"), money(rs, "soGioLam"), money(rs, "soGioDiMuon")));
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải bảng chấm công.", ex);
        }
        return List.copyOf(rows);
    }

    void recordCheckInOrOut(int employeeId, int facilityId, boolean checkOut, int actorId) {
        try (var lease = connections.acquire()) {
            var c = lease.connection();
            LocalDateTime now = LocalDateTime.now();
            LocalDate today = now.toLocalDate();
            Integer scheduleId = null;
            LocalTime shiftStart = LocalTime.of(7, 30);
            LocalTime shiftEnd = LocalTime.of(17, 0);
            try (var ps = c.prepareStatement(
                    "SELECT TOP 1 llv.id, ct.gioBatDau, ct.gioKetThuc FROM dbo.LichLamViec llv "
                            + "JOIN dbo.CaTruc ct ON ct.id = llv.maCaTruc "
                            + "WHERE llv.maNhanVien = ? AND llv.maCoSo = ? AND llv.ngayLamViec = ? AND llv.isDeleted = 0 ORDER BY llv.id DESC")) {
                ps.setInt(1, employeeId);
                ps.setInt(2, facilityId);
                ps.setDate(3, Date.valueOf(today));
                try (var rs = ps.executeQuery()) {
                    if (rs.next()) {
                        scheduleId = rs.getInt("id");
                        Time st = rs.getTime("gioBatDau");
                        Time et = rs.getTime("gioKetThuc");
                        if (st != null) shiftStart = st.toLocalTime();
                        if (et != null) shiftEnd = et.toLocalTime();
                    }
                }
            }
            if (scheduleId == null) {
                if (checkOut) throw new IllegalStateException("Chưa có Check-in cho ca làm việc hôm nay.");
                Integer shiftId = null;
                try (var ps = c.prepareStatement("SELECT TOP 1 id, gioBatDau, gioKetThuc FROM dbo.CaTruc WHERE isDeleted = 0 AND hoatDong = 1 ORDER BY id")) {
                    try (var rs = ps.executeQuery()) {
                        if (rs.next()) {
                            shiftId = rs.getInt("id");
                            Time st = rs.getTime("gioBatDau");
                            Time et = rs.getTime("gioKetThuc");
                            if (st != null) shiftStart = st.toLocalTime();
                            if (et != null) shiftEnd = et.toLocalTime();
                        }
                    }
                }
                if (shiftId == null) throw new IllegalStateException("Chưa có ca trực hoạt động trong bảng CaTruc.");
                try (var ps = c.prepareStatement(
                        "INSERT INTO dbo.LichLamViec (maNhanVien, maCaTruc, maCoSo, ngayLamViec, trangThai, createdBy) OUTPUT INSERTED.id VALUES (?, ?, ?, ?, 'DA_DIEM_DANH', ?)")) {
                    ps.setInt(1, employeeId);
                    ps.setInt(2, shiftId);
                    ps.setInt(3, facilityId);
                    ps.setDate(4, Date.valueOf(today));
                    ps.setInt(5, actorId);
                    try (var rs = ps.executeQuery()) {
                        if (rs.next()) scheduleId = rs.getInt(1);
                    }
                }
            }

            if (!checkOut) {
                LocalDateTime shiftStartDt = LocalDateTime.of(today, shiftStart);
                long lateMins = Math.max(0L, Duration.between(shiftStartDt, now).toMinutes());
                BigDecimal lateHours = lateMins > 5
                        ? BigDecimal.valueOf(lateMins / 60.0).setScale(2, RoundingMode.HALF_UP)
                        : BigDecimal.ZERO;
                String status = lateMins > 5 ? "DI_MUON" : "DUNG_GIO";
                try (var ps = c.prepareStatement(
                        "IF NOT EXISTS (SELECT 1 FROM dbo.ChamCong WHERE maLichLamViec = ? AND isDeleted = 0) "
                                + "INSERT INTO dbo.ChamCong (maLichLamViec, thoiGianCheckIn, trangThai, soGioDiMuon, createdBy) VALUES (?, ?, ?, ?, ?)")) {
                    ps.setInt(1, scheduleId);
                    ps.setInt(2, scheduleId);
                    ps.setTimestamp(3, Timestamp.valueOf(now));
                    ps.setString(4, status);
                    ps.setBigDecimal(5, lateHours);
                    ps.setInt(6, actorId);
                    ps.executeUpdate();
                }
            } else {
                LocalDateTime checkInTime = null;
                Integer ccId = null;
                String existingStatus = "DUNG_GIO";
                try (var ps = c.prepareStatement(
                        "SELECT TOP 1 id, thoiGianCheckIn, trangThai FROM dbo.ChamCong WHERE maLichLamViec = ? AND isDeleted = 0 ORDER BY id DESC")) {
                    ps.setInt(1, scheduleId);
                    try (var rs = ps.executeQuery()) {
                        if (rs.next()) {
                            ccId = rs.getInt("id");
                            checkInTime = ts(rs, "thoiGianCheckIn");
                            String st = text(rs, "trangThai");
                            if (!st.isBlank()) existingStatus = st;
                        }
                    }
                }
                if (ccId == null || checkInTime == null) {
                    throw new IllegalStateException("Chưa có Check-in cho ca làm việc hôm nay.");
                }
                if (now.isBefore(checkInTime)) {
                    throw new IllegalStateException("Giờ Check-out không thể trước giờ Check-in.");
                }
                BigDecimal hours = BigDecimal.valueOf(Duration.between(checkInTime, now).toMinutes() / 60.0)
                        .setScale(2, RoundingMode.HALF_UP);
                LocalDateTime shiftEndDt = LocalDateTime.of(today, shiftEnd);
                long earlyMins = Math.max(0L, Duration.between(now, shiftEndDt).toMinutes());
                BigDecimal earlyHours = earlyMins > 5
                        ? BigDecimal.valueOf(earlyMins / 60.0).setScale(2, RoundingMode.HALF_UP)
                        : BigDecimal.ZERO;
                String nextStatus = earlyMins > 5
                        ? ("DI_MUON".equals(existingStatus) ? "DI_MUON_VE_SOM" : "VE_SOM")
                        : existingStatus;
                try (var ps = c.prepareStatement(
                        "UPDATE dbo.ChamCong SET thoiGianCheckOut = ?, soGioLam = ?, soGioVeSom = ?, "
                                + "trangThai = ?, updatedAt = SYSUTCDATETIME(), updatedBy = ? "
                                + "WHERE id = ? AND isDeleted = 0 AND thoiGianCheckOut IS NULL")) {
                    ps.setTimestamp(1, Timestamp.valueOf(now));
                    ps.setBigDecimal(2, hours);
                    ps.setBigDecimal(3, earlyHours);
                    ps.setString(4, nextStatus);
                    ps.setInt(5, actorId);
                    ps.setInt(6, ccId);
                    if (ps.executeUpdate() != 1) {
                        throw new IllegalStateException("Ca làm việc đã được Check-out hoặc đã thay đổi.");
                    }
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể ghi nhận chấm công.", ex);
        }
    }

    void adjustAttendance(int attendanceId, LocalDateTime checkIn, LocalDateTime checkOut, String status, int actorId) {
        if (checkIn != null && checkOut != null && checkOut.isBefore(checkIn)) {
            throw new IllegalArgumentException("Thời gian Check-out không thể trước Check-in.");
        }
        BigDecimal hours = (checkIn != null && checkOut != null)
                ? BigDecimal.valueOf(Duration.between(checkIn, checkOut).toMinutes() / 60.0).setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        String sql = """
                UPDATE dbo.ChamCong
                SET thoiGianCheckIn = ?, thoiGianCheckOut = ?, soGioLam = ?, trangThai = ?,
                    updatedAt = SYSUTCDATETIME(), updatedBy = ?
                WHERE id = ? AND isDeleted = 0
                """;
        try (var lease = connections.acquire();
             var ps = lease.connection().prepareStatement(sql)) {
            ps.setObject(1, checkIn != null ? Timestamp.valueOf(checkIn) : null);
            ps.setObject(2, checkOut != null ? Timestamp.valueOf(checkOut) : null);
            ps.setBigDecimal(3, hours);
            ps.setString(4, status != null && !status.isBlank() ? status : "DUNG_GIO");
            ps.setInt(5, actorId);
            ps.setInt(6, attendanceId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể điều chỉnh chấm công.", ex);
        }
    }

    List<ShiftOption> listShifts() {
        String sql = "SELECT id, tenCa, gioBatDau, gioKetThuc FROM dbo.CaTruc WHERE isDeleted = 0 AND hoatDong = 1 ORDER BY gioBatDau, id";
        List<ShiftOption> list = new ArrayList<>();
        try (var lease = connections.acquire();
             var ps = lease.connection().prepareStatement(sql);
             var rs = ps.executeQuery()) {
            while (rs.next()) {
                Time st = rs.getTime("gioBatDau");
                Time et = rs.getTime("gioKetThuc");
                list.add(new ShiftOption(
                        rs.getInt("id"), text(rs, "tenCa"),
                        st != null ? st.toLocalTime() : LocalTime.of(7, 30),
                        et != null ? et.toLocalTime() : LocalTime.of(17, 0)));
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải danh sách ca trực.", ex);
        }
        return List.copyOf(list);
    }

    List<ShiftTypeOption> listShiftTypes() {
        String sql = "SELECT id, tenLoaiCa FROM dbo.LoaiCa WHERE isDeleted = 0 ORDER BY id";
        List<ShiftTypeOption> list = new ArrayList<>();
        try (var lease = connections.acquire();
             var ps = lease.connection().prepareStatement(sql);
             var rs = ps.executeQuery()) {
            while (rs.next()) list.add(new ShiftTypeOption(rs.getInt("id"), text(rs, "tenLoaiCa")));
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải loại ca trực.", ex);
        }
        return List.copyOf(list);
    }

    List<ShiftDetail> listAllShifts() {
        String sql = """
                SELECT ct.id, ct.maLoaiCa, ISNULL(lc.tenLoaiCa, N'') tenLoaiCa, ct.tenCa, ct.gioBatDau, ct.gioKetThuc, ct.hoatDong
                FROM dbo.CaTruc ct
                LEFT JOIN dbo.LoaiCa lc ON lc.id = ct.maLoaiCa AND lc.isDeleted = 0
                WHERE ct.isDeleted = 0
                ORDER BY ct.gioBatDau, ct.id
                """;
        List<ShiftDetail> list = new ArrayList<>();
        try (var lease = connections.acquire();
             var ps = lease.connection().prepareStatement(sql);
             var rs = ps.executeQuery()) {
            while (rs.next()) {
                Time st = rs.getTime("gioBatDau");
                Time et = rs.getTime("gioKetThuc");
                list.add(new ShiftDetail(
                        rs.getInt("id"), rs.getInt("maLoaiCa"), text(rs, "tenLoaiCa"), text(rs, "tenCa"),
                        st != null ? st.toLocalTime() : LocalTime.of(7, 30),
                        et != null ? et.toLocalTime() : LocalTime.of(17, 0),
                        rs.getBoolean("hoatDong")));
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải danh mục ca trực.", ex);
        }
        return List.copyOf(list);
    }

    void saveShift(ShiftDetail shift, int actorId) {
        try (var lease = connections.acquire()) {
            var c = lease.connection();
            if (shift.id() <= 0) {
                String sql = "INSERT INTO dbo.CaTruc (maLoaiCa, tenCa, gioBatDau, gioKetThuc, hoatDong, createdBy) VALUES (?, ?, ?, ?, ?, ?)";
                try (var ps = c.prepareStatement(sql)) {
                    ps.setInt(1, shift.shiftTypeId());
                    ps.setString(2, shift.name());
                    ps.setTime(3, Time.valueOf(shift.startTime()));
                    ps.setTime(4, Time.valueOf(shift.endTime()));
                    ps.setBoolean(5, shift.active());
                    ps.setInt(6, actorId);
                    ps.executeUpdate();
                }
            } else {
                String sql = "UPDATE dbo.CaTruc SET maLoaiCa = ?, tenCa = ?, gioBatDau = ?, gioKetThuc = ?, hoatDong = ?, updatedAt = SYSUTCDATETIME(), updatedBy = ? WHERE id = ? AND isDeleted = 0";
                try (var ps = c.prepareStatement(sql)) {
                    ps.setInt(1, shift.shiftTypeId());
                    ps.setString(2, shift.name());
                    ps.setTime(3, Time.valueOf(shift.startTime()));
                    ps.setTime(4, Time.valueOf(shift.endTime()));
                    ps.setBoolean(5, shift.active());
                    ps.setInt(6, actorId);
                    ps.setInt(7, shift.id());
                    ps.executeUpdate();
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể lưu ca trực.", ex);
        }
    }

    List<RoomOption> listRooms(int facilityId) {
        String sql = """
                SELECT pk.id, pk.maKhoa, pk.tenPhong
                FROM dbo.PhongKham pk
                JOIN dbo.Khoa k ON k.id = pk.maKhoa
                WHERE k.maCoSo = ? AND pk.isDeleted = 0 AND pk.hoatDong = 1 AND k.isDeleted = 0
                ORDER BY pk.tenPhong
                """;
        List<RoomOption> list = new ArrayList<>();
        try (var lease = connections.acquire();
             var ps = lease.connection().prepareStatement(sql)) {
            ps.setInt(1, facilityId);
            try (var rs = ps.executeQuery()) {
                while (rs.next()) list.add(new RoomOption(rs.getInt("id"), rs.getInt("maKhoa"), text(rs, "tenPhong")));
            }
        } catch (SQLException ex) {
            return List.of();
        }
        return List.copyOf(list);
    }

    List<ScheduleRow> listSchedules(int facilityId, int month, int year) {
        String sql = """
                SELECT llv.id, llv.maNhanVien, ISNULL(nv.maNhanVien, N'') maNv,
                       LTRIM(RTRIM(CONCAT(ISNULL(nv.ho, N''), N' ', ISNULL(nv.ten, N'')))) fullName,
                       llv.maCaTruc, ISNULL(ct.tenCa, N'') tenCa, ct.gioBatDau, ct.gioKetThuc,
                       ISNULL(k.tenKhoa, N'') tenKhoa, ISNULL(pk.tenPhong, N'') tenPhong,
                       llv.ngayLamViec, ISNULL(llv.trangThai, '') trangThai, ISNULL(llv.ghiChu, N'') ghiChu
                FROM dbo.LichLamViec llv
                JOIN dbo.NhanVien nv ON nv.id = llv.maNhanVien
                JOIN dbo.CaTruc ct ON ct.id = llv.maCaTruc
                LEFT JOIN dbo.Khoa k ON k.id = llv.maKhoa AND k.isDeleted = 0
                LEFT JOIN dbo.PhongKham pk ON pk.id = llv.maPhongKham AND pk.isDeleted = 0
                WHERE llv.maCoSo = ? AND MONTH(llv.ngayLamViec) = ? AND YEAR(llv.ngayLamViec) = ? AND llv.isDeleted = 0
                ORDER BY llv.ngayLamViec DESC, ct.gioBatDau, nv.ten
                """;
        List<ScheduleRow> rows = new ArrayList<>();
        try (var lease = connections.acquire();
             var ps = lease.connection().prepareStatement(sql)) {
            ps.setInt(1, facilityId);
            ps.setInt(2, month);
            ps.setInt(3, year);
            try (var rs = ps.executeQuery()) {
                while (rs.next()) {
                    Date d = rs.getDate("ngayLamViec");
                    Time st = rs.getTime("gioBatDau");
                    Time et = rs.getTime("gioKetThuc");
                    rows.add(new ScheduleRow(
                            rs.getInt("id"), rs.getInt("maNhanVien"), text(rs, "maNv"), text(rs, "fullName"),
                            rs.getInt("maCaTruc"), text(rs, "tenCa"),
                            st != null ? st.toLocalTime() : LocalTime.of(7, 30),
                            et != null ? et.toLocalTime() : LocalTime.of(17, 0),
                            text(rs, "tenKhoa"), text(rs, "tenPhong"),
                            d != null ? d.toLocalDate() : LocalDate.now(),
                            text(rs, "trangThai"), text(rs, "ghiChu")));
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải lịch làm việc.", ex);
        }
        return List.copyOf(rows);
    }

    void createSchedule(int employeeId, int shiftId, int facilityId, Integer departmentId, Integer roomId,
                        LocalDate workDate, String note, int actorId) {
        try (var lease = connections.acquire()) {
            var c = lease.connection();
            try (var dup = c.prepareStatement(
                    "SELECT COUNT(*) FROM dbo.LichLamViec WHERE maNhanVien = ? AND maCaTruc = ? AND ngayLamViec = ? AND isDeleted = 0")) {
                dup.setInt(1, employeeId);
                dup.setInt(2, shiftId);
                dup.setDate(3, Date.valueOf(workDate));
                try (var rs = dup.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        throw new IllegalStateException("Nhân viên đã được xếp ca này trong ngày " + workDate + ".");
                    }
                }
            }
            String sql = """
                    INSERT INTO dbo.LichLamViec (maNhanVien, maCaTruc, maCoSo, maKhoa, maPhongKham, ngayLamViec, trangThai, nguonLich, ghiChu, createdBy)
                    VALUES (?, ?, ?, ?, ?, ?, 'CHUA_DIEM_DANH', 'QUAN_LY', ?, ?)
                    """;
            try (var ps = c.prepareStatement(sql)) {
                ps.setInt(1, employeeId);
                ps.setInt(2, shiftId);
                ps.setInt(3, facilityId);
                ps.setObject(4, departmentId, java.sql.Types.INTEGER);
                ps.setObject(5, roomId, java.sql.Types.INTEGER);
                ps.setDate(6, Date.valueOf(workDate));
                ps.setString(7, note != null ? note : "");
                ps.setInt(8, actorId);
                ps.executeUpdate();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể xếp lịch làm việc.", ex);
        }
    }

    int createScheduleBatch(int employeeId, int shiftId, int facilityId, Integer departmentId, Integer roomId,
                            LocalDate fromDate, LocalDate toDate, boolean skipSundays, String note, int actorId) {
        if (fromDate == null || toDate == null || toDate.isBefore(fromDate)) {
            throw new IllegalArgumentException("Khoảng ngày không hợp lệ.");
        }
        int created = 0;
        try (var lease = connections.acquire()) {
            var c = lease.connection();
            String dupSql = "SELECT COUNT(*) FROM dbo.LichLamViec WHERE maNhanVien = ? AND maCaTruc = ? AND ngayLamViec = ? AND isDeleted = 0";
            String insSql = "INSERT INTO dbo.LichLamViec (maNhanVien, maCaTruc, maCoSo, maKhoa, maPhongKham, ngayLamViec, trangThai, nguonLich, ghiChu, createdBy) VALUES (?, ?, ?, ?, ?, ?, 'CHUA_DIEM_DANH', 'QUAN_LY', ?, ?)";
            try (var dup = c.prepareStatement(dupSql); var ins = c.prepareStatement(insSql)) {
                LocalDate d = fromDate;
                while (!d.isAfter(toDate)) {
                    if (!skipSundays || d.getDayOfWeek() != java.time.DayOfWeek.SUNDAY) {
                        dup.setInt(1, employeeId);
                        dup.setInt(2, shiftId);
                        dup.setDate(3, Date.valueOf(d));
                        boolean exists = false;
                        try (var rs = dup.executeQuery()) {
                            if (rs.next() && rs.getInt(1) > 0) exists = true;
                        }
                        if (!exists) {
                            ins.setInt(1, employeeId);
                            ins.setInt(2, shiftId);
                            ins.setInt(3, facilityId);
                            ins.setObject(4, departmentId, java.sql.Types.INTEGER);
                            ins.setObject(5, roomId, java.sql.Types.INTEGER);
                            ins.setDate(6, Date.valueOf(d));
                            ins.setString(7, note != null ? note : "");
                            ins.setInt(8, actorId);
                            ins.addBatch();
                            created++;
                        }
                    }
                    d = d.plusDays(1);
                }
                if (created > 0) ins.executeBatch();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể xếp lịch hàng loạt.", ex);
        }
        return created;
    }

    void deleteSchedule(int scheduleId, int actorId) {
        try (var lease = connections.acquire()) {
            var c = lease.connection();
            try (var chk = c.prepareStatement("SELECT COUNT(*) FROM dbo.ChamCong WHERE maLichLamViec = ? AND isDeleted = 0")) {
                chk.setInt(1, scheduleId);
                try (var rs = chk.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        throw new IllegalStateException("Lịch trực đã có dữ liệu chấm công, không thể xóa.");
                    }
                }
            }
            try (var ps = c.prepareStatement(
                    "UPDATE dbo.LichLamViec SET isDeleted = 1, deletedAt = SYSUTCDATETIME(), deletedBy = ? WHERE id = ? AND isDeleted = 0")) {
                ps.setInt(1, actorId);
                ps.setInt(2, scheduleId);
                ps.executeUpdate();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể xóa lịch làm việc.", ex);
        }
    }
}
