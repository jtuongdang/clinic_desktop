package vn.clinicmanagement.infrastructure.persistence.nhansu;

import vn.clinicmanagement.application.hr.interfaces.INhanSuLichChamCongRepository.AttendanceRow;
import vn.clinicmanagement.application.hr.interfaces.INhanSuLichChamCongRepository.RoomOption;
import vn.clinicmanagement.application.hr.interfaces.INhanSuLichChamCongRepository.ScheduleRow;
import vn.clinicmanagement.application.hr.interfaces.INhanSuLichChamCongRepository.ShiftDetail;
import vn.clinicmanagement.application.hr.interfaces.INhanSuLichChamCongRepository.ShiftOption;
import vn.clinicmanagement.application.hr.interfaces.INhanSuLichChamCongRepository.ShiftTypeOption;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;

import java.math.BigDecimal;
import java.math.RoundingMode;
import vn.clinicmanagement.application.hr.interfaces.INhanSuLichChamCongRepository.CaChamCong;
import vn.clinicmanagement.domain.attendance.QuyTacChamCongTheoCa;
import vn.clinicmanagement.infrastructure.persistence.nhansu.tienluong.DongBoLuongTheoChamCong;
import java.sql.Connection;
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

import static vn.clinicmanagement.infrastructure.persistence.nhansu.NhanSuRepository.*;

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

    List<AttendanceRow> getDanhSachChamCong(int facilityId, int month, int year) {
        String sql = """
                SELECT cc.id, ISNULL(nv.maNhanVien, N'') maNhanVien,
                       LTRIM(RTRIM(CONCAT(ISNULL(nv.ho, N''), N' ', ISNULL(nv.ten, N'')))) fullName,
                       llv.ngayLamViec, ct.gioBatDau, ct.gioKetThuc, ISNULL(ct.tenCa, N'Ca hành chính') tenCa,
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
                    LocalDate ngay = d != null ? d.toLocalDate() : LocalDate.now(dongHoThanhVien);
                    LocalDateTime vao = ts(ketQuaTruyVan, "thoiGianCheckIn");
                    LocalDateTime ra = ts(ketQuaTruyVan, "thoiGianCheckOut");
                    String trangThai = text(ketQuaTruyVan, "trangThai");
                    Time batDau = ketQuaTruyVan.getTime("gioBatDau"), ketThuc = ketQuaTruyVan.getTime("gioKetThuc");
                    if (coTheThieuCheckOut(trangThai) && batDau != null && ketThuc != null
                            && QuyTacChamCongTheoCa.thieuCheckOut(ngay, batDau.toLocalTime(), ketThuc.toLocalTime(),
                                    vao, ra, LocalDateTime.now(dongHoThanhVien))) {
                        trangThai = "THIEU_CHECK_OUT";
                    }
                    cacDong.add(new AttendanceRow(
                            ketQuaTruyVan.getInt("id"), text(ketQuaTruyVan, "maNhanVien"), text(ketQuaTruyVan, "fullName"),
                            ngay, text(ketQuaTruyVan, "tenCa"), vao, ra, trangThai, money(ketQuaTruyVan, "soGioLam"), money(ketQuaTruyVan, "soGioDiMuon")));
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải bảng chấm công.", ex);
        }
        return List.copyOf(cacDong);
    }

    private static boolean coTheThieuCheckOut(String trangThai) {
        return java.util.Set.of("DUNG_GIO", "DI_DUNG_GIO", "DI_MUON", "VE_SOM",
                "DI_MUON_VE_SOM", "THIEU_CHECK_OUT").contains(trangThai == null ? "" : trangThai);
    }

    private record LichChamCong(CaChamCong ca, Integer idChamCong, LocalDateTime vao,
                                 LocalDateTime ra, String trangThai) {}

    private List<LichChamCong> docLichChamCong(Connection c, int employeeId, int facilityId, LocalDateTime now)
            throws SQLException {
        String sql = """
                SELECT llv.id, llv.ngayLamViec, ct.tenCa, ct.gioBatDau, ct.gioKetThuc,
                       cc.id idChamCong, cc.thoiGianCheckIn, cc.thoiGianCheckOut, cc.trangThai
                FROM dbo.LichLamViec llv
                JOIN dbo.CaTruc ct ON ct.id = llv.maCaTruc
                OUTER APPLY (SELECT TOP 1 id, thoiGianCheckIn, thoiGianCheckOut, trangThai
                             FROM dbo.ChamCong WHERE maLichLamViec = llv.id AND isDeleted = 0
                             ORDER BY id DESC) cc
                WHERE llv.maNhanVien = ? AND llv.maCoSo = ? AND llv.isDeleted = 0
                  AND llv.ngayLamViec BETWEEN ? AND ?
                ORDER BY llv.ngayLamViec, ct.gioBatDau, llv.id
                """;
        List<LichChamCong> cacLich = new ArrayList<>();
        try (var q = c.prepareStatement(sql)) {
            q.setInt(1, employeeId);
            q.setInt(2, facilityId);
            q.setDate(3, Date.valueOf(now.toLocalDate().minusDays(1)));
            q.setDate(4, Date.valueOf(now.toLocalDate().plusDays(1)));
            try (var r = q.executeQuery()) {
                while (r.next()) {
                    Time start = r.getTime("gioBatDau"), end = r.getTime("gioKetThuc");
                    if (start == null || end == null) continue;
                    int id = r.getInt("idChamCong");
                    Integer attendanceId = r.wasNull() ? null : id;
                    var ca = new CaChamCong(r.getInt("id"), text(r, "tenCa"),
                            r.getDate("ngayLamViec").toLocalDate(), start.toLocalTime(), end.toLocalTime());
                    cacLich.add(new LichChamCong(ca, attendanceId, ts(r, "thoiGianCheckIn"),
                            ts(r, "thoiGianCheckOut"), text(r, "trangThai")));
                }
            }
        }
        return cacLich;
    }

    private static boolean phuHop(LichChamCong lich, boolean checkOut, LocalDateTime now) {
        var ca = lich.ca();
        if (checkOut) {
            return coTheThieuCheckOut(lich.trangThai()) && QuyTacChamCongTheoCa.duocCheckOut(
                    ca.ngay(), ca.batDau(), ca.ketThuc(), lich.vao(), lich.ra(), now);
        }
        if (lich.idChamCong() != null && (lich.vao() != null || lich.ra() != null
                || !java.util.Set.of("DUNG_GIO", "CHUA_CHAM_CONG").contains(lich.trangThai()))) return false;
        return QuyTacChamCongTheoCa.duocCheckIn(ca.ngay(), ca.batDau(), ca.ketThuc(), now);
    }

    List<CaChamCong> getCaCoTheChamCong(int employeeId, int facilityId, boolean checkOut) {
        try (var lease = nguonKetNoiThanhVien.acquire()) {
            var now = LocalDateTime.now(dongHoThanhVien);
            return docLichChamCong(lease.connection(), employeeId, facilityId, now).stream()
                    .filter(lich -> phuHop(lich, checkOut, now)).map(LichChamCong::ca).toList();
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải ca chấm công.", ex);
        }
    }

    private void danhDauThieuCheckOut(Connection c, int employeeId, int facilityId, int actorId,
                                      LocalDateTime now) throws SQLException {
        String sql = """
                SELECT cc.id, llv.ngayLamViec, ct.gioBatDau, ct.gioKetThuc,
                       cc.thoiGianCheckIn, cc.trangThai
                FROM dbo.ChamCong cc
                JOIN dbo.LichLamViec llv ON llv.id = cc.maLichLamViec
                JOIN dbo.CaTruc ct ON ct.id = llv.maCaTruc
                WHERE llv.maNhanVien = ? AND llv.maCoSo = ? AND llv.isDeleted = 0
                  AND cc.isDeleted = 0 AND cc.thoiGianCheckIn IS NOT NULL AND cc.thoiGianCheckOut IS NULL
                """;
        List<Integer> ids = new ArrayList<>();
        try (var q = c.prepareStatement(sql)) {
            q.setInt(1, employeeId);
            q.setInt(2, facilityId);
            try (var r = q.executeQuery()) {
                while (r.next()) {
                    Time start = r.getTime("gioBatDau"), end = r.getTime("gioKetThuc");
                    if (start != null && end != null && coTheThieuCheckOut(text(r, "trangThai"))
                            && QuyTacChamCongTheoCa.thieuCheckOut(r.getDate("ngayLamViec").toLocalDate(),
                            start.toLocalTime(), end.toLocalTime(), ts(r, "thoiGianCheckIn"), null, now)) {
                        ids.add(r.getInt("id"));
                    }
                }
            }
        }
        try (var q = c.prepareStatement("""
                UPDATE cc SET trangThai = 'THIEU_CHECK_OUT', soGioLam = 0,
                    updatedAt = SYSUTCDATETIME(), updatedBy = ?
                FROM dbo.ChamCong cc JOIN dbo.LichLamViec llv ON llv.id = cc.maLichLamViec
                WHERE cc.id = ? AND cc.isDeleted = 0 AND cc.thoiGianCheckOut IS NULL
                  AND cc.trangThai IN ('DUNG_GIO','DI_DUNG_GIO','DI_MUON','VE_SOM','DI_MUON_VE_SOM')
                  AND NOT EXISTS (SELECT 1 FROM dbo.KyLuong ky WHERE ky.isDeleted = 0 AND ky.daChot = 1
                                  AND ky.thang = MONTH(llv.ngayLamViec) AND ky.nam = YEAR(llv.ngayLamViec))
                """)) {
            for (int id : ids) {
                q.setInt(1, actorId);
                q.setInt(2, id);
                q.addBatch();
            }
            q.executeBatch();
        }
    }

    void recordVaoHoacRaCa(int employeeId, int facilityId, boolean checkOut, int actorId, Integer scheduleId) {
        try (var lease = nguonKetNoiThanhVien.acquire()) {
            var c = lease.connection();
            boolean tuQuanLy = !nguonKetNoiThanhVien.isTransactionActive();
            if (tuQuanLy) c.setAutoCommit(false);
            try {
                // Khóa nhân viên để hai lần bấm đồng thời không tạo hai bản ghi.
                try (var q = c.prepareStatement("SELECT id FROM dbo.NhanVien WITH (UPDLOCK, HOLDLOCK) WHERE id = ?")) {
                    q.setInt(1, employeeId);
                    try (var r = q.executeQuery()) {
                        if (!r.next()) throw new IllegalStateException("Không tìm thấy nhân viên.");
                    }
                }
                var now = LocalDateTime.now(dongHoThanhVien);
                var cacCa = docLichChamCong(c, employeeId, facilityId, now).stream()
                        .filter(lich -> phuHop(lich, checkOut, now)).toList();
                if (scheduleId != null) cacCa = cacCa.stream().filter(lich -> lich.ca().idLich() == scheduleId).toList();
                if (cacCa.isEmpty()) throw new IllegalStateException(checkOut
                        ? "Không có ca đang chấm công trong thời gian cho phép. Ca thiếu giờ ra cần nhân sự điều chỉnh."
                        : "Không có ca trong lịch phù hợp với giờ hiện tại.");
                if (cacCa.size() != 1) throw new IllegalStateException("Có nhiều ca phù hợp. Vui lòng chọn ca.");
                var lich = cacCa.get(0);
                var ca = lich.ca();
                danhDauThieuCheckOut(c, employeeId, facilityId, actorId, now);
                if (!checkOut) {
                    var ketQua = calculateKetQuaChamCong(ca.ngay(), ca.batDau(), ca.ketThuc(), now, null);
                    if (lich.idChamCong() == null) {
                        try (var q = c.prepareStatement("""
                                INSERT INTO dbo.ChamCong (maLichLamViec, thoiGianCheckIn, trangThai, soGioDiMuon, createdBy)
                                VALUES (?, ?, ?, ?, ?)
                                """)) {
                            q.setInt(1, ca.idLich());
                            q.setTimestamp(2, Timestamp.valueOf(now));
                            q.setString(3, ketQua.status());
                            q.setBigDecimal(4, ketQua.lateHours());
                            q.setInt(5, actorId);
                            q.executeUpdate();
                        }
                    } else {
                        try (var q = c.prepareStatement("""
                                UPDATE dbo.ChamCong SET thoiGianCheckIn = ?, trangThai = ?, soGioDiMuon = ?,
                                    updatedAt = SYSUTCDATETIME(), updatedBy = ?
                                WHERE id = ? AND isDeleted = 0 AND thoiGianCheckIn IS NULL AND thoiGianCheckOut IS NULL
                                """)) {
                            q.setTimestamp(1, Timestamp.valueOf(now));
                            q.setString(2, ketQua.status());
                            q.setBigDecimal(3, ketQua.lateHours());
                            q.setInt(4, actorId);
                            q.setInt(5, lich.idChamCong());
                            if (q.executeUpdate() != 1) throw new IllegalStateException("Chấm công đã thay đổi.");
                        }
                    }
                } else {
                    var ketQua = calculateKetQuaChamCong(ca.ngay(), ca.batDau(), ca.ketThuc(), lich.vao(), now);
                    var soGio = BigDecimal.valueOf(Duration.between(lich.vao(), now).toMinutes())
                            .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
                    try (var q = c.prepareStatement("""
                            UPDATE dbo.ChamCong SET thoiGianCheckOut = ?, soGioLam = ?, soGioVeSom = ?,
                                soGioDiMuon = ?, trangThai = ?, updatedAt = SYSUTCDATETIME(), updatedBy = ?
                            WHERE id = ? AND isDeleted = 0 AND thoiGianCheckOut IS NULL
                            """)) {
                        q.setTimestamp(1, Timestamp.valueOf(now));
                        q.setBigDecimal(2, soGio);
                        q.setBigDecimal(3, ketQua.earlyHours());
                        q.setBigDecimal(4, ketQua.lateHours());
                        q.setString(5, ketQua.status());
                        q.setInt(6, actorId);
                        q.setInt(7, lich.idChamCong());
                        if (q.executeUpdate() != 1) throw new IllegalStateException("Chấm công đã thay đổi.");
                    }
                }
                if (tuQuanLy) c.commit();
            } catch (SQLException | RuntimeException ex) {
                if (tuQuanLy) {
                    try { c.rollback(); } catch (SQLException rollback) { ex.addSuppressed(rollback); }
                }
                throw ex;
            } finally {
                if (tuQuanLy) c.setAutoCommit(true);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể ghi nhận chấm công.", ex);
        }
    }

    void adjustChamCong(int attendanceId, LocalDateTime checkIn, LocalDateTime checkOut, String status, int actorId) {
        if (checkOut != null && checkIn == null)
            throw new IllegalArgumentException("Phải có Check-in trước khi nhập Check-out.");
        if (checkOut != null && checkOut.isBefore(checkIn))
            throw new IllegalArgumentException("Thời gian Check-out không thể trước Check-in.");
        try (var lease = nguonKetNoiThanhVien.acquire()) {
            var c = lease.connection();
            boolean tuQuanLy = !nguonKetNoiThanhVien.isTransactionActive();
            if (tuQuanLy) c.setAutoCommit(false);
            try {
                LocalDate ngay;
                LocalTime batDau, ketThuc;
                int employeeId;
                try (var q = c.prepareStatement("""
                        SELECT llv.ngayLamViec, llv.maNhanVien, ct.gioBatDau, ct.gioKetThuc
                        FROM dbo.ChamCong cc JOIN dbo.LichLamViec llv ON llv.id = cc.maLichLamViec
                        JOIN dbo.CaTruc ct ON ct.id = llv.maCaTruc
                        WHERE cc.id = ? AND cc.isDeleted = 0 AND llv.isDeleted = 0
                        """)) {
                    q.setInt(1, attendanceId);
                    try (var r = q.executeQuery()) {
                        if (!r.next()) throw new IllegalStateException("Không tìm thấy chấm công hoặc ca làm việc.");
                        ngay = r.getDate("ngayLamViec").toLocalDate();
                        employeeId = r.getInt("maNhanVien");
                        batDau = r.getTime("gioBatDau").toLocalTime();
                        ketThuc = r.getTime("gioKetThuc").toLocalTime();
                    }
                }
                var cacKy = DongBoLuongTheoChamCong.khoaKyLuongDangMo(c, ngay,
                        QuyTacChamCongTheoCa.ketThuc(ngay, batDau, ketThuc));
                var cacLan = calculateKetQuaChamCong(ngay, batDau, ketThuc, checkIn, checkOut);
                BigDecimal soGio = checkIn != null && checkOut != null
                        ? BigDecimal.valueOf(Duration.between(checkIn, checkOut).toMinutes())
                            .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
                try (var q = c.prepareStatement("""
                        UPDATE dbo.ChamCong
                        SET thoiGianCheckIn = ?, thoiGianCheckOut = ?, soGioLam = ?, trangThai = ?,
                            soGioDiMuon = ?, soGioVeSom = ?, updatedAt = SYSUTCDATETIME(), updatedBy = ?
                        WHERE id = ? AND isDeleted = 0
                        """)) {
                    q.setObject(1, checkIn != null ? Timestamp.valueOf(checkIn) : null);
                    q.setObject(2, checkOut != null ? Timestamp.valueOf(checkOut) : null);
                    q.setBigDecimal(3, soGio);
                    q.setString(4, "NGHI_PHEP".equals(status) ? status : cacLan.status());
                    q.setBigDecimal(5, cacLan.lateHours());
                    q.setBigDecimal(6, cacLan.earlyHours());
                    q.setInt(7, actorId);
                    q.setInt(8, attendanceId);
                    if (q.executeUpdate() != 1) throw new IllegalStateException("Chấm công đã thay đổi. Vui lòng tải lại.");
                }
                DongBoLuongTheoChamCong.tinhLaiDongLuong(c, cacKy, employeeId, actorId, LocalDateTime.now(dongHoThanhVien));
                if (tuQuanLy) c.commit();
            } catch (SQLException | RuntimeException ex) {
                if (tuQuanLy) {
                    try { c.rollback(); } catch (SQLException rollback) { ex.addSuppressed(rollback); }
                }
                throw ex;
            } finally {
                if (tuQuanLy) c.setAutoCommit(true);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể điều chỉnh chấm công và tính lại lương.", ex);
        }
    }

    static LocalDateTime calculateThoiDiemKetThucCa(LocalDate date, LocalTime start, LocalTime end) {
        return QuyTacChamCongTheoCa.ketThuc(date, start, end);
    }

    record AttendanceTimes(BigDecimal lateHours, BigDecimal earlyHours, String status) {}

    // Tinh so gio di muon ve som va trang thai cham cong
    static AttendanceTimes calculateKetQuaChamCong(LocalDate date, LocalTime start, LocalTime end,
                                           LocalDateTime checkIn, LocalDateTime checkOut) {
        long muon = checkIn == null ? 0 : Math.max(0, Duration.between(LocalDateTime.of(date, start), checkIn).toMinutes());
        long som = checkOut == null ? 0 : Math.max(0, Duration.between(checkOut, calculateThoiDiemKetThucCa(date, start, end)).toMinutes());
        BigDecimal soGioDiMuon2 = muon > 5 ? BigDecimal.valueOf(muon).divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        BigDecimal soGioVeSom2 = som > 5 ? BigDecimal.valueOf(som).divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        String trangThai2 = checkIn == null ? "CHUA_CHAM_CONG" : muon > 5
                ? (som > 5 ? "DI_MUON_VE_SOM" : "DI_MUON") : som > 5 ? "VE_SOM" : "DUNG_GIO";
        return new AttendanceTimes(soGioDiMuon2, soGioVeSom2, trangThai2);
    }

    List<ShiftOption> getDanhSachCaLamViec() {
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

    List<ShiftTypeOption> getDanhSachLoaiCa() {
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

    List<ShiftDetail> getToanBoCaLamViec() {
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

    void saveCaLamViec(ShiftDetail shift, int actorId) {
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

    List<RoomOption> getDanhSachPhong(int facilityId) {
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

    List<ScheduleRow> getDanhSachLichTruc(int facilityId, int month, int year) {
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

    void createLichTruc(int employeeId, int shiftId, int facilityId, Integer departmentId, Integer roomId,
                        LocalDate workDate, String note, int actorId) {
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire()) {
            var c = phienMuonKetNoi.connection();
            if (NghiPhepRepository.dangNghi(c, employeeId, workDate)) {
                throw new IllegalStateException("Nhân viên đã được duyệt nghỉ phép ngày " + workDate + ".");
            }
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
                    VALUES (?, ?, ?, ?, ?, ?, 'LAM_VIEC', 'PHAT_SINH_THU_CONG', ?, ?)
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

    int createLichTrucHangLoat(int employeeId, int shiftId, int facilityId, Integer departmentId, Integer roomId,
                            LocalDate fromDate, LocalDate toDate, boolean skipSundays, String note, int actorId) {
        if (fromDate == null || toDate == null || toDate.isBefore(fromDate)) {
            throw new IllegalArgumentException("Khoảng ngày không hợp lệ.");
        }
        int created = 0;
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire()) {
            var c = phienMuonKetNoi.connection();
            var ngayNghi = NghiPhepRepository.ngayNghi(c, employeeId, fromDate, toDate);
            String sqlTrung = "SELECT COUNT(*) FROM dbo.LichLamViec WHERE maNhanVien = ? AND maCaTruc = ? AND ngayLamViec = ? AND isDeleted = 0";
            String sqlBaoHiem = "INSERT INTO dbo.LichLamViec (maNhanVien, maCaTruc, maCoSo, maKhoa, maPhongKham, ngayLamViec, trangThai, nguonLich, ghiChu, createdBy) VALUES (?, ?, ?, ?, ?, ?, 'LAM_VIEC', 'PHAT_SINH_THU_CONG', ?, ?)";
            try (var trung = c.prepareStatement(sqlTrung); var baoHiem = c.prepareStatement(sqlBaoHiem)) {
                LocalDate d = fromDate;
                while (!d.isAfter(toDate)) {
                    if (!ngayNghi.contains(d) && (!skipSundays || d.getDayOfWeek() != java.time.DayOfWeek.SUNDAY)) {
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

    List<LocalDate> getNgayNghiPhep(int employeeId, LocalDate fromDate, LocalDate toDate) {
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire()) {
            return NghiPhepRepository.ngayNghi(phienMuonKetNoi.connection(), employeeId, fromDate, toDate);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể đọc ngày nghỉ phép.", ex);
        }
    }

    void deleteLichTruc(int scheduleId, int actorId) {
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
