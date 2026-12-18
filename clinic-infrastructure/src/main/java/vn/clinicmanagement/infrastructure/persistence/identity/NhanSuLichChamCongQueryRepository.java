package vn.clinicmanagement.infrastructure.persistence.identity;

import vn.clinicmanagement.application.hr.ports.NhanSuLichChamCongPort.AttendanceRow;
import vn.clinicmanagement.application.hr.ports.NhanSuLichChamCongPort.RoomOption;
import vn.clinicmanagement.application.hr.ports.NhanSuLichChamCongPort.ScheduleRow;
import vn.clinicmanagement.application.hr.ports.NhanSuLichChamCongPort.ShiftDetail;
import vn.clinicmanagement.application.hr.ports.NhanSuLichChamCongPort.ShiftOption;
import vn.clinicmanagement.application.hr.ports.NhanSuLichChamCongPort.ShiftTypeOption;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Date;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Clock;
import java.time.ZoneId;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import static vn.clinicmanagement.infrastructure.persistence.identity.NhanSuQueryRepository.*;

/** Truy vấn và cập nhật ca trực, lịch làm việc và chấm công. */
final class NhanSuLichChamCongQueryRepository {
    private final JdbcConnectionProvider nguonKetNoiThanhVien;
    private final Clock dongHoThanhVien;

    NhanSuLichChamCongQueryRepository(JdbcConnectionProvider connections) {
        this(connections, Clock.system(ZoneId.of("Asia/Ho_Chi_Minh")));
    }

    NhanSuLichChamCongQueryRepository(JdbcConnectionProvider connections, Clock clock) {
        this.nguonKetNoiThanhVien = connections;
        this.dongHoThanhVien = clock;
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
        List<AttendanceRow> cacDong = new ArrayList<>();
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setInt(1, facilityId);
            lenhTruyVan.setInt(2, month);
            lenhTruyVan.setInt(3, year);
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    Date d = ketQuaTruyVan.getDate("ngayLamViec");
                    cacDong.add(new AttendanceRow(
                            ketQuaTruyVan.getInt("id"), text(ketQuaTruyVan, "maNhanVien"), text(ketQuaTruyVan, "fullName"),
                            d != null ? d.toLocalDate() : LocalDate.now(), text(ketQuaTruyVan, "tenCa"),
                            ts(ketQuaTruyVan, "thoiGianCheckIn"), ts(ketQuaTruyVan, "thoiGianCheckOut"),
                            text(ketQuaTruyVan, "trangThai"), money(ketQuaTruyVan, "soGioLam"), money(ketQuaTruyVan, "soGioDiMuon")));
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải bảng chấm công.", ex);
        }
        return List.copyOf(cacDong);
    }

    void recordCheckInOrOut(int employeeId, int facilityId, boolean checkOut, int actorId) {
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire()) {
            var c = phienMuonKetNoi.connection();
            LocalDateTime hienTai = LocalDateTime.now(dongHoThanhVien);
            LocalDate homNay = hienTai.toLocalDate();
            LocalDate ngayLamViec2 = homNay;
            Integer maLichLamViec2 = null;
            LocalTime caTrucBatDau = LocalTime.of(7, 30);
            LocalTime caTrucKetThuc = LocalTime.of(17, 0);
            try (var lenhTruyVan = c.prepareStatement(
                    "SELECT TOP 1 llv.id, llv.ngayLamViec, ct.gioBatDau, ct.gioKetThuc FROM dbo.LichLamViec llv "
                            + "JOIN dbo.CaTruc ct ON ct.id = llv.maCaTruc "
                            + "WHERE llv.maNhanVien = ? AND llv.maCoSo = ? AND llv.isDeleted = 0 "
                            + "AND (llv.ngayLamViec = ? OR (? = 1 AND llv.ngayLamViec = ? AND ct.gioKetThuc < ct.gioBatDau)) "
                            + "ORDER BY CASE WHEN ? = 1 AND EXISTS (SELECT 1 FROM dbo.ChamCong cc "
                            + "WHERE cc.maLichLamViec = llv.id AND cc.isDeleted = 0 AND cc.thoiGianCheckIn IS NOT NULL "
                            + "AND cc.thoiGianCheckOut IS NULL) THEN 0 ELSE 1 END, llv.ngayLamViec DESC, llv.id DESC")) {
                lenhTruyVan.setInt(1, employeeId);
                lenhTruyVan.setInt(2, facilityId);
                lenhTruyVan.setDate(3, Date.valueOf(homNay));
                lenhTruyVan.setInt(4, checkOut ? 1 : 0);
                lenhTruyVan.setDate(5, Date.valueOf(homNay.minusDays(1)));
                lenhTruyVan.setInt(6, checkOut ? 1 : 0);
                try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                    if (ketQuaTruyVan.next()) {
                        maLichLamViec2 = ketQuaTruyVan.getInt("id");
                        ngayLamViec2 = ketQuaTruyVan.getDate("ngayLamViec").toLocalDate();
                        Time st = ketQuaTruyVan.getTime("gioBatDau");
                        Time et = ketQuaTruyVan.getTime("gioKetThuc");
                        if (st != null) caTrucBatDau = st.toLocalTime();
                        if (et != null) caTrucKetThuc = et.toLocalTime();
                    }
                }
            }
            if (maLichLamViec2 == null) {
                if (checkOut) throw new IllegalStateException("Chưa có Check-in cho ca làm việc hôm nay.");
                Integer maCaTruc2 = null;
                try (var lenhTruyVan = c.prepareStatement("SELECT TOP 1 id, gioBatDau, gioKetThuc FROM dbo.CaTruc WHERE isDeleted = 0 AND hoatDong = 1 ORDER BY id")) {
                    try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                        if (ketQuaTruyVan.next()) {
                            maCaTruc2 = ketQuaTruyVan.getInt("id");
                            Time st = ketQuaTruyVan.getTime("gioBatDau");
                            Time et = ketQuaTruyVan.getTime("gioKetThuc");
                            if (st != null) caTrucBatDau = st.toLocalTime();
                            if (et != null) caTrucKetThuc = et.toLocalTime();
                        }
                    }
                }
                if (maCaTruc2 == null) throw new IllegalStateException("Chưa có ca trực hoạt động trong bảng CaTruc.");
                try (var lenhTruyVan = c.prepareStatement(
                        "INSERT INTO dbo.LichLamViec (maNhanVien, maCaTruc, maCoSo, ngayLamViec, trangThai, createdBy) OUTPUT INSERTED.id VALUES (?, ?, ?, ?, 'DA_DIEM_DANH', ?)")) {
                    lenhTruyVan.setInt(1, employeeId);
                    lenhTruyVan.setInt(2, maCaTruc2);
                    lenhTruyVan.setInt(3, facilityId);
                    lenhTruyVan.setDate(4, Date.valueOf(homNay));
                    lenhTruyVan.setInt(5, actorId);
                    try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                        if (ketQuaTruyVan.next()) maLichLamViec2 = ketQuaTruyVan.getInt(1);
                    }
                }
            }

            if (!checkOut) {
                LocalDateTime caTrucBatDauNgayGio = LocalDateTime.of(ngayLamViec2, caTrucBatDau);
                long muonSoPhut = Math.max(0L, Duration.between(caTrucBatDauNgayGio, hienTai).toMinutes());
                BigDecimal soGioDiMuon2 = muonSoPhut > 5
                        ? BigDecimal.valueOf(muonSoPhut / 60.0).setScale(2, RoundingMode.HALF_UP)
                        : BigDecimal.ZERO;
                String trangThai2 = muonSoPhut > 5 ? "DI_MUON" : "DUNG_GIO";
                try (var lenhTruyVan = c.prepareStatement(
                        "IF NOT EXISTS (SELECT 1 FROM dbo.ChamCong WHERE maLichLamViec = ? AND isDeleted = 0) "
                                + "INSERT INTO dbo.ChamCong (maLichLamViec, thoiGianCheckIn, trangThai, soGioDiMuon, createdBy) VALUES (?, ?, ?, ?, ?)")) {
                    lenhTruyVan.setInt(1, maLichLamViec2);
                    lenhTruyVan.setInt(2, maLichLamViec2);
                    lenhTruyVan.setTimestamp(3, Timestamp.valueOf(hienTai));
                    lenhTruyVan.setString(4, trangThai2);
                    lenhTruyVan.setBigDecimal(5, soGioDiMuon2);
                    lenhTruyVan.setInt(6, actorId);
                    lenhTruyVan.executeUpdate();
                }
            } else {
                LocalDateTime thoiGianGioVao = null;
                Integer ccId = null;
                String trangThaiHienCo = "DUNG_GIO";
                try (var lenhTruyVan = c.prepareStatement(
                        "SELECT TOP 1 id, thoiGianCheckIn, trangThai FROM dbo.ChamCong WHERE maLichLamViec = ? AND isDeleted = 0 ORDER BY id DESC")) {
                    lenhTruyVan.setInt(1, maLichLamViec2);
                    try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                        if (ketQuaTruyVan.next()) {
                            ccId = ketQuaTruyVan.getInt("id");
                            thoiGianGioVao = ts(ketQuaTruyVan, "thoiGianCheckIn");
                            String st = text(ketQuaTruyVan, "trangThai");
                            if (!st.isBlank()) trangThaiHienCo = st;
                        }
                    }
                }
                if (ccId == null || thoiGianGioVao == null) {
                    throw new IllegalStateException("Chưa có Check-in cho ca làm việc hôm nay.");
                }
                if (hienTai.isBefore(thoiGianGioVao)) {
                    throw new IllegalStateException("Giờ Check-out không thể trước giờ Check-in.");
                }
                BigDecimal soGio = BigDecimal.valueOf(Duration.between(thoiGianGioVao, hienTai).toMinutes() / 60.0)
                        .setScale(2, RoundingMode.HALF_UP);
                LocalDateTime caTrucKetThucNgayGio = shiftEndAt(ngayLamViec2, caTrucBatDau, caTrucKetThuc);
                long somSoPhut = Math.max(0L, Duration.between(hienTai, caTrucKetThucNgayGio).toMinutes());
                BigDecimal soGioVeSom2 = somSoPhut > 5
                        ? BigDecimal.valueOf(somSoPhut / 60.0).setScale(2, RoundingMode.HALF_UP)
                        : BigDecimal.ZERO;
                String trangThaiKeTiep = somSoPhut > 5
                        ? ("DI_MUON".equals(trangThaiHienCo) ? "DI_MUON_VE_SOM" : "VE_SOM")
                        : trangThaiHienCo;
                try (var lenhTruyVan = c.prepareStatement(
                        "UPDATE dbo.ChamCong SET thoiGianCheckOut = ?, soGioLam = ?, soGioVeSom = ?, "
                                + "trangThai = ?, updatedAt = SYSUTCDATETIME(), updatedBy = ? "
                                + "WHERE id = ? AND isDeleted = 0 AND thoiGianCheckOut IS NULL")) {
                    lenhTruyVan.setTimestamp(1, Timestamp.valueOf(hienTai));
                    lenhTruyVan.setBigDecimal(2, soGio);
                    lenhTruyVan.setBigDecimal(3, soGioVeSom2);
                    lenhTruyVan.setString(4, trangThaiKeTiep);
                    lenhTruyVan.setInt(5, actorId);
                    lenhTruyVan.setInt(6, ccId);
                    if (lenhTruyVan.executeUpdate() != 1) {
                        throw new IllegalStateException("Ca làm việc đã được Check-out hoặc đã thay đổi.");
                    }
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể ghi nhận chấm công.", ex);
        }
    }

    void adjustAttendance(int attendanceId, LocalDateTime checkIn, LocalDateTime checkOut, String status, int actorId) {
        if (checkOut != null && checkIn == null) {
            throw new IllegalArgumentException("Phải có Check-in trước khi nhập Check-out.");
        }
        if (checkIn != null && checkOut != null && checkOut.isBefore(checkIn)) {
            throw new IllegalArgumentException("Thời gian Check-out không thể trước Check-in.");
        }
        BigDecimal soGio = (checkIn != null && checkOut != null)
                ? BigDecimal.valueOf(Duration.between(checkIn, checkOut).toMinutes() / 60.0).setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        String sql = """
                UPDATE dbo.ChamCong
                SET thoiGianCheckIn = ?, thoiGianCheckOut = ?, soGioLam = ?, trangThai = ?,
                    soGioDiMuon = ?, soGioVeSom = ?,
                    updatedAt = SYSUTCDATETIME(), updatedBy = ?
                WHERE id = ? AND isDeleted = 0
                """;
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire()) {
            AttendanceTimes cacLan;
            try (var caTruc = phienMuonKetNoi.connection().prepareStatement("""
                    SELECT llv.ngayLamViec, ct.gioBatDau, ct.gioKetThuc
                    FROM dbo.ChamCong cc JOIN dbo.LichLamViec llv ON llv.id = cc.maLichLamViec
                    JOIN dbo.CaTruc ct ON ct.id = llv.maCaTruc
                    WHERE cc.id = ? AND cc.isDeleted = 0 AND llv.isDeleted = 0
                    """)) {
                caTruc.setInt(1, attendanceId);
                try (var ketQuaTruyVan = caTruc.executeQuery()) {
                    if (!ketQuaTruyVan.next()) throw new IllegalStateException("Không tìm thấy chấm công hoặc ca làm việc.");
                    cacLan = attendanceTimes(ketQuaTruyVan.getDate("ngayLamViec").toLocalDate(),
                            ketQuaTruyVan.getTime("gioBatDau").toLocalTime(), ketQuaTruyVan.getTime("gioKetThuc").toLocalTime(), checkIn, checkOut);
                }
            }
            try (var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
                lenhTruyVan.setObject(1, checkIn != null ? Timestamp.valueOf(checkIn) : null);
                lenhTruyVan.setObject(2, checkOut != null ? Timestamp.valueOf(checkOut) : null);
                lenhTruyVan.setBigDecimal(3, soGio);
                lenhTruyVan.setString(4, "NGHI_PHEP".equals(status) ? status : cacLan.status());
                lenhTruyVan.setBigDecimal(5, cacLan.lateHours());
                lenhTruyVan.setBigDecimal(6, cacLan.earlyHours());
                lenhTruyVan.setInt(7, actorId);
                lenhTruyVan.setInt(8, attendanceId);
                if (lenhTruyVan.executeUpdate() != 1) throw new IllegalStateException("Chấm công đã thay đổi. Vui lòng tải lại.");
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể điều chỉnh chấm công.", ex);
        }
    }

    static LocalDateTime shiftEndAt(LocalDate date, LocalTime start, LocalTime end) {
        return LocalDateTime.of(end.isBefore(start) ? date.plusDays(1) : date, end);
    }

    record AttendanceTimes(BigDecimal lateHours, BigDecimal earlyHours, String status) {}

    static AttendanceTimes attendanceTimes(LocalDate date, LocalTime start, LocalTime end,
                                           LocalDateTime checkIn, LocalDateTime checkOut) {
        long muon = checkIn == null ? 0 : Math.max(0, Duration.between(LocalDateTime.of(date, start), checkIn).toMinutes());
        long som = checkOut == null ? 0 : Math.max(0, Duration.between(checkOut, shiftEndAt(date, start, end)).toMinutes());
        BigDecimal soGioDiMuon2 = muon > 5 ? BigDecimal.valueOf(muon).divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        BigDecimal soGioVeSom2 = som > 5 ? BigDecimal.valueOf(som).divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        String trangThai2 = checkIn == null ? "CHUA_CHAM_CONG" : muon > 5
                ? (som > 5 ? "DI_MUON_VE_SOM" : "DI_MUON") : som > 5 ? "VE_SOM" : "DUNG_GIO";
        return new AttendanceTimes(soGioDiMuon2, soGioVeSom2, trangThai2);
    }

    List<ShiftOption> listShifts() {
        String sql = "SELECT id, tenCa, gioBatDau, gioKetThuc FROM dbo.CaTruc WHERE isDeleted = 0 AND hoatDong = 1 ORDER BY gioBatDau, id";
        List<ShiftOption> danhSach = new ArrayList<>();
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql);
             var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
            while (ketQuaTruyVan.next()) {
                Time st = ketQuaTruyVan.getTime("gioBatDau");
                Time et = ketQuaTruyVan.getTime("gioKetThuc");
                danhSach.add(new ShiftOption(
                        ketQuaTruyVan.getInt("id"), text(ketQuaTruyVan, "tenCa"),
                        st != null ? st.toLocalTime() : LocalTime.of(7, 30),
                        et != null ? et.toLocalTime() : LocalTime.of(17, 0)));
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải danh sách ca trực.", ex);
        }
        return List.copyOf(danhSach);
    }

    List<ShiftTypeOption> listShiftTypes() {
        String sql = "SELECT id, tenLoaiCa FROM dbo.LoaiCa WHERE isDeleted = 0 ORDER BY id";
        List<ShiftTypeOption> danhSach = new ArrayList<>();
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql);
             var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
            while (ketQuaTruyVan.next()) danhSach.add(new ShiftTypeOption(ketQuaTruyVan.getInt("id"), text(ketQuaTruyVan, "tenLoaiCa")));
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải loại ca trực.", ex);
        }
        return List.copyOf(danhSach);
    }

    List<ShiftDetail> listAllShifts() {
        String sql = """
                SELECT ct.id, ct.maLoaiCa, ISNULL(lc.tenLoaiCa, N'') tenLoaiCa, ct.tenCa, ct.gioBatDau, ct.gioKetThuc, ct.hoatDong
                FROM dbo.CaTruc ct
                LEFT JOIN dbo.LoaiCa lc ON lc.id = ct.maLoaiCa AND lc.isDeleted = 0
                WHERE ct.isDeleted = 0
                ORDER BY ct.gioBatDau, ct.id
                """;
        List<ShiftDetail> danhSach = new ArrayList<>();
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql);
             var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
            while (ketQuaTruyVan.next()) {
                Time st = ketQuaTruyVan.getTime("gioBatDau");
                Time et = ketQuaTruyVan.getTime("gioKetThuc");
                danhSach.add(new ShiftDetail(
                        ketQuaTruyVan.getInt("id"), ketQuaTruyVan.getInt("maLoaiCa"), text(ketQuaTruyVan, "tenLoaiCa"), text(ketQuaTruyVan, "tenCa"),
                        st != null ? st.toLocalTime() : LocalTime.of(7, 30),
                        et != null ? et.toLocalTime() : LocalTime.of(17, 0),
                        ketQuaTruyVan.getBoolean("hoatDong")));
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải danh mục ca trực.", ex);
        }
        return List.copyOf(danhSach);
    }

    void saveShift(ShiftDetail shift, int actorId) {
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire()) {
            var c = phienMuonKetNoi.connection();
            if (shift.id() <= 0) {
                String sql = "INSERT INTO dbo.CaTruc (maLoaiCa, tenCa, gioBatDau, gioKetThuc, hoatDong, createdBy) VALUES (?, ?, ?, ?, ?, ?)";
                try (var lenhTruyVan = c.prepareStatement(sql)) {
                    lenhTruyVan.setInt(1, shift.idLoaiCaTruc());
                    lenhTruyVan.setString(2, shift.ten());
                    lenhTruyVan.setTime(3, Time.valueOf(shift.gioBatDau()));
                    lenhTruyVan.setTime(4, Time.valueOf(shift.gioKetThuc()));
                    lenhTruyVan.setBoolean(5, shift.dangHoatDong());
                    lenhTruyVan.setInt(6, actorId);
                    lenhTruyVan.executeUpdate();
                }
            } else {
                String sql = "UPDATE dbo.CaTruc SET maLoaiCa = ?, tenCa = ?, gioBatDau = ?, gioKetThuc = ?, hoatDong = ?, updatedAt = SYSUTCDATETIME(), updatedBy = ? WHERE id = ? AND isDeleted = 0";
                try (var lenhTruyVan = c.prepareStatement(sql)) {
                    lenhTruyVan.setInt(1, shift.idLoaiCaTruc());
                    lenhTruyVan.setString(2, shift.ten());
                    lenhTruyVan.setTime(3, Time.valueOf(shift.gioBatDau()));
                    lenhTruyVan.setTime(4, Time.valueOf(shift.gioKetThuc()));
                    lenhTruyVan.setBoolean(5, shift.dangHoatDong());
                    lenhTruyVan.setInt(6, actorId);
                    lenhTruyVan.setInt(7, shift.id());
                    lenhTruyVan.executeUpdate();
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
        List<RoomOption> danhSach = new ArrayList<>();
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setInt(1, facilityId);
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) danhSach.add(new RoomOption(ketQuaTruyVan.getInt("id"), ketQuaTruyVan.getInt("maKhoa"), text(ketQuaTruyVan, "tenPhong")));
            }
        } catch (SQLException ex) {
            return List.of();
        }
        return List.copyOf(danhSach);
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
        List<ScheduleRow> cacDong = new ArrayList<>();
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setInt(1, facilityId);
            lenhTruyVan.setInt(2, month);
            lenhTruyVan.setInt(3, year);
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    Date d = ketQuaTruyVan.getDate("ngayLamViec");
                    Time st = ketQuaTruyVan.getTime("gioBatDau");
                    Time et = ketQuaTruyVan.getTime("gioKetThuc");
                    cacDong.add(new ScheduleRow(
                            ketQuaTruyVan.getInt("id"), ketQuaTruyVan.getInt("maNhanVien"), text(ketQuaTruyVan, "maNv"), text(ketQuaTruyVan, "fullName"),
                            ketQuaTruyVan.getInt("maCaTruc"), text(ketQuaTruyVan, "tenCa"),
                            st != null ? st.toLocalTime() : LocalTime.of(7, 30),
                            et != null ? et.toLocalTime() : LocalTime.of(17, 0),
                            text(ketQuaTruyVan, "tenKhoa"), text(ketQuaTruyVan, "tenPhong"),
                            d != null ? d.toLocalDate() : LocalDate.now(),
                            text(ketQuaTruyVan, "trangThai"), text(ketQuaTruyVan, "ghiChu")));
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải lịch làm việc.", ex);
        }
        return List.copyOf(cacDong);
    }

    void createSchedule(int employeeId, int shiftId, int facilityId, Integer departmentId, Integer roomId,
                        LocalDate workDate, String note, int actorId) {
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire()) {
            var c = phienMuonKetNoi.connection();
            try (var trung = c.prepareStatement(
                    "SELECT COUNT(*) FROM dbo.LichLamViec WHERE maNhanVien = ? AND maCaTruc = ? AND ngayLamViec = ? AND isDeleted = 0")) {
                trung.setInt(1, employeeId);
                trung.setInt(2, shiftId);
                trung.setDate(3, Date.valueOf(workDate));
                try (var ketQuaTruyVan = trung.executeQuery()) {
                    if (ketQuaTruyVan.next() && ketQuaTruyVan.getInt(1) > 0) {
                        throw new IllegalStateException("Nhân viên đã được xếp ca này trong ngày " + workDate + ".");
                    }
                }
            }
            String sql = """
                    INSERT INTO dbo.LichLamViec (maNhanVien, maCaTruc, maCoSo, maKhoa, maPhongKham, ngayLamViec, trangThai, nguonLich, ghiChu, createdBy)
                    VALUES (?, ?, ?, ?, ?, ?, 'CHUA_DIEM_DANH', 'QUAN_LY', ?, ?)
                    """;
            try (var lenhTruyVan = c.prepareStatement(sql)) {
                lenhTruyVan.setInt(1, employeeId);
                lenhTruyVan.setInt(2, shiftId);
                lenhTruyVan.setInt(3, facilityId);
                lenhTruyVan.setObject(4, departmentId, java.sql.Types.INTEGER);
                lenhTruyVan.setObject(5, roomId, java.sql.Types.INTEGER);
                lenhTruyVan.setDate(6, Date.valueOf(workDate));
                lenhTruyVan.setString(7, note != null ? note : "");
                lenhTruyVan.setInt(8, actorId);
                lenhTruyVan.executeUpdate();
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
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire()) {
            var c = phienMuonKetNoi.connection();
            String sqlTrung = "SELECT COUNT(*) FROM dbo.LichLamViec WHERE maNhanVien = ? AND maCaTruc = ? AND ngayLamViec = ? AND isDeleted = 0";
            String sqlBaoHiem = "INSERT INTO dbo.LichLamViec (maNhanVien, maCaTruc, maCoSo, maKhoa, maPhongKham, ngayLamViec, trangThai, nguonLich, ghiChu, createdBy) VALUES (?, ?, ?, ?, ?, ?, 'CHUA_DIEM_DANH', 'QUAN_LY', ?, ?)";
            try (var trung = c.prepareStatement(sqlTrung); var baoHiem = c.prepareStatement(sqlBaoHiem)) {
                LocalDate d = fromDate;
                while (!d.isAfter(toDate)) {
                    if (!skipSundays || d.getDayOfWeek() != java.time.DayOfWeek.SUNDAY) {
                        trung.setInt(1, employeeId);
                        trung.setInt(2, shiftId);
                        trung.setDate(3, Date.valueOf(d));
                        boolean tonTai = false;
                        try (var ketQuaTruyVan = trung.executeQuery()) {
                            if (ketQuaTruyVan.next() && ketQuaTruyVan.getInt(1) > 0) tonTai = true;
                        }
                        if (!tonTai) {
                            baoHiem.setInt(1, employeeId);
                            baoHiem.setInt(2, shiftId);
                            baoHiem.setInt(3, facilityId);
                            baoHiem.setObject(4, departmentId, java.sql.Types.INTEGER);
                            baoHiem.setObject(5, roomId, java.sql.Types.INTEGER);
                            baoHiem.setDate(6, Date.valueOf(d));
                            baoHiem.setString(7, note != null ? note : "");
                            baoHiem.setInt(8, actorId);
                            baoHiem.addBatch();
                            created++;
                        }
                    }
                    d = d.plusDays(1);
                }
                if (created > 0) baoHiem.executeBatch();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể xếp lịch hàng loạt.", ex);
        }
        return created;
    }

    void deleteSchedule(int scheduleId, int actorId) {
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire()) {
            var c = phienMuonKetNoi.connection();
            try (var chk = c.prepareStatement("SELECT COUNT(*) FROM dbo.ChamCong WHERE maLichLamViec = ? AND isDeleted = 0")) {
                chk.setInt(1, scheduleId);
                try (var ketQuaTruyVan = chk.executeQuery()) {
                    if (ketQuaTruyVan.next() && ketQuaTruyVan.getInt(1) > 0) {
                        throw new IllegalStateException("Lịch trực đã có dữ liệu chấm công, không thể xóa.");
                    }
                }
            }
            try (var lenhTruyVan = c.prepareStatement(
                    "UPDATE dbo.LichLamViec SET isDeleted = 1, deletedAt = SYSUTCDATETIME(), deletedBy = ? WHERE id = ? AND isDeleted = 0")) {
                lenhTruyVan.setInt(1, actorId);
                lenhTruyVan.setInt(2, scheduleId);
                lenhTruyVan.executeUpdate();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể xóa lịch làm việc.", ex);
        }
    }
}
