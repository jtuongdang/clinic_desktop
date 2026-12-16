package vn.clinicmanagement.infrastructure.persistence.reception;

import vn.clinicmanagement.application.appointment.LichHenTiepDonDuLieu.DatHen;
import vn.clinicmanagement.application.appointment.LichHenTiepDonDuLieu.LichHen;
import vn.clinicmanagement.application.appointment.LichHenTiepDonDuLieu.TiepDon;
import vn.clinicmanagement.infrastructure.persistence.SqlConnection;

import java.sql.*;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

public final class LichHenTiepDonRepository {
    private static final ZoneId CLINIC_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final String EDITABLE_APPOINTMENT = " AND trangThai IN ('CHO_XAC_NHAN', 'DA_XAC_NHAN')";
    private static final String STALE_APPOINTMENT = "Lịch hẹn đã đổi trạng thái hoặc nằm ngoài cơ sở đang làm việc.";

    private static final String ACTIVE_DOCTORS = """
            FROM dbo.NhanVien nv
            JOIN dbo.NhanVienVaiTro nvt ON nvt.maNhanVien = nv.id AND nvt.isDeleted = 0
            JOIN dbo.VaiTro vt ON vt.id = nvt.maVaiTro AND vt.isDeleted = 0
            JOIN dbo.PhanQuyenCoSo pq ON pq.maNhanVien = nv.id AND pq.isDeleted = 0
            WHERE nv.isDeleted = 0 AND nv.hoatDong = 1 AND vt.tenVaiTro = 'DOCTOR' AND pq.maCoSo = ?
            """;

    private LichHenTiepDonRepository() {}

    public static int save(DatHen draft, int facilityId, int deptId, int empId) throws SQLException {
        try (var conn = SqlConnection.getConnection()) {
            conn.setAutoCommit(false);
            requireActiveDoctor(conn, facilityId, draft.doctorId());
            if (draft.editingAppointmentId() != null) {
                try (var ps = conn.prepareStatement(
                        "UPDATE dbo.LichHen SET maBacSi = ?, thoiGianBatDau = ?, thoiGianKetThuc = ?, nguonDat = ?, lyDo = ?, updatedAt = SYSDATETIME(), updatedBy = ? WHERE id = ? AND maCoSo = ? AND isDeleted = 0"
                                + EDITABLE_APPOINTMENT)) {
                    ps.setInt(1, draft.doctorId());
                    ps.setTimestamp(2, java.sql.Timestamp.valueOf(draft.startAt()));
                    ps.setTimestamp(3, java.sql.Timestamp.valueOf(draft.startAt().plusMinutes(30)));
                    ps.setString(4, draft.source());
                    ps.setString(5, draft.reason());
                    ps.setInt(6, empId);
                    ps.setInt(7, draft.editingAppointmentId());
                    ps.setInt(8, facilityId);
                    requireUpdatedAppointment(ps);
                }
                conn.commit();
                return draft.editingAppointmentId();
            } else {
                Integer patId = draft.patientId();
                if (patId == null && !draft.patientCode().isBlank()) {
                    try (var ps = conn.prepareStatement("SELECT TOP 1 id FROM dbo.BenhNhan WHERE maBenhNhanFormat = ? AND isDeleted = 0")) {
                        ps.setString(1, draft.patientCode());
                        try (var rs = ps.executeQuery()) { if (rs.next()) patId = rs.getInt(1); }
                    }
                }
                if (patId == null) {
                    LocalDate birthDate = requireBirthDateForNewPatient(draft.dob(), LocalDate.now(CLINIC_ZONE));
                    String full = draft.fullName();
                    int sp = full.lastIndexOf(' ');
                    String ho = sp > 0 ? full.substring(0, sp).trim() : "";
                    String ten = sp > 0 ? full.substring(sp + 1).trim() : full;
                    String newCode = !draft.patientCode().isBlank() ? draft.patientCode()
                            : "BN-" + java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.BASIC_ISO_DATE)
                            + "-" + String.format("%04d", (int) (System.currentTimeMillis() % 10000));
                    try (var ps = conn.prepareStatement(
                            "INSERT INTO dbo.BenhNhan (maBenhNhanFormat, ho, ten, ngaySinh, gioiTinh, dienThoai, soCCCD, diaChi, createdAt, createdBy) VALUES (?, ?, ?, ?, ?, ?, ?, ?, SYSDATETIME(), ?)",
                            java.sql.Statement.RETURN_GENERATED_KEYS)) {
                        ps.setString(1, newCode);
                        ps.setString(2, ho);
                        ps.setString(3, ten);
                        ps.setDate(4, Date.valueOf(birthDate));
                        ps.setString(5, draft.genderCode());
                        ps.setString(6, draft.phone());
                        ps.setString(7, draft.cccd());
                        ps.setString(8, draft.address());
                        ps.setInt(9, empId);
                        ps.executeUpdate();
                        try (var keys = ps.getGeneratedKeys()) { keys.next(); patId = keys.getInt(1); }
                    }
                    try (var ps = conn.prepareStatement("INSERT INTO dbo.BenhNhanCoSo (maBenhNhan, maCoSo, ngayDangKy, createdAt, createdBy) VALUES (?, ?, SYSDATETIME(), SYSDATETIME(), ?)")) {
                        ps.setInt(1, patId); ps.setInt(2, facilityId); ps.setInt(3, empId);
                        ps.executeUpdate();
                    }
                }
                int apptId;
                try (var ps = conn.prepareStatement(
                        "INSERT INTO dbo.LichHen (maBenhNhan, maBacSi, maCoSo, maKhoa, thoiGianBatDau, thoiGianKetThuc, trangThai, lyDo, nguonDat, createdAt, createdBy) VALUES (?, ?, ?, ?, ?, ?, 'CHO_XAC_NHAN', ?, ?, SYSDATETIME(), ?)",
                        java.sql.Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, patId);
                    ps.setInt(2, draft.doctorId());
                    ps.setInt(3, facilityId);
                    ps.setInt(4, deptId);
                    ps.setTimestamp(5, java.sql.Timestamp.valueOf(draft.startAt()));
                    ps.setTimestamp(6, java.sql.Timestamp.valueOf(draft.startAt().plusMinutes(30)));
                    ps.setString(7, draft.reason());
                    ps.setString(8, draft.source());
                    ps.setInt(9, empId);
                    ps.executeUpdate();
                    try (var keys = ps.getGeneratedKeys()) { keys.next(); apptId = keys.getInt(1); }
                }
                conn.commit();
                return apptId;
            }
        }
    }

    static LocalDate requireBirthDateForNewPatient(LocalDate birthDate, LocalDate today) {
        if (birthDate == null || birthDate.isAfter(today)) {
            throw new IllegalStateException("Cần ngày sinh hợp lệ để tạo hồ sơ bệnh nhân mới.");
        }
        return birthDate;
    }

    public static List<LichHen> load(LocalDate from, LocalDate to, String statusFilter, int facilityId) throws SQLException {
        String sql = "SELECT lh.id, lh.maBenhNhan, lh.maBacSi, lh.maCoSo, lh.maKhoa, "
                + "lh.thoiGianBatDau, lh.trangThai, ISNULL(lh.nguonDat, 'LE_TAN') AS nguonDat, "
                + "ISNULL(lh.lyDo, N'') AS lyDo, ISNULL(lh.ghiChuHuy, N'') AS ghiChuHuy, "
                + "bn.maBenhNhanFormat, LTRIM(RTRIM(ISNULL(bn.ho, N'') + N' ' + ISNULL(bn.ten, N''))) AS tenBN, "
                + "bn.ngaySinh, ISNULL(bn.gioiTinh, 'M') AS gioiTinh, "
                + "ISNULL(bn.dienThoai, '') AS sdt, ISNULL(bn.soCCCD, '') AS cccd, ISNULL(bn.diaChi, N'') AS diaChi, "
                + "LTRIM(RTRIM(ISNULL(nv.ho, N'') + N' ' + ISNULL(nv.ten, N''))) AS tenBS "
                + "FROM dbo.LichHen lh "
                + "JOIN dbo.BenhNhan bn ON bn.id = lh.maBenhNhan "
                + "LEFT JOIN dbo.NhanVien nv ON nv.id = lh.maBacSi "
                + "WHERE lh.isDeleted = 0 AND lh.maCoSo = ? AND CAST(lh.thoiGianBatDau AS DATE) BETWEEN ? AND ? "
                + (statusFilter != null ? "AND lh.trangThai = ? " : "")
                + "ORDER BY lh.thoiGianBatDau DESC, lh.id DESC";
        List<LichHen> result = new ArrayList<>();
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, facilityId);
            ps.setDate(2, Date.valueOf(from));
            ps.setDate(3, Date.valueOf(to));
            if (statusFilter != null) ps.setString(4, statusFilter);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp ts = rs.getTimestamp("thoiGianBatDau");
                    Date dobSql = rs.getDate("ngaySinh");
                    result.add(new LichHen(
                            rs.getInt("id"), rs.getInt("maBenhNhan"), rs.getString("maBenhNhanFormat"),
                            rs.getString("tenBN"), dobSql != null ? dobSql.toLocalDate() : null,
                            rs.getString("gioiTinh"), rs.getString("sdt"), rs.getString("cccd"),
                            rs.getString("diaChi"), rs.getInt("maBacSi"), rs.getInt("maCoSo"),
                            rs.getInt("maKhoa"), ts != null ? ts.toLocalDateTime() : null,
                            rs.getString("nguonDat"), rs.getString("trangThai"), rs.getString("lyDo"),
                            rs.getString("tenBS"), rs.getString("ghiChuHuy")));
                }
            }
        }
        return result;
    }

    public static void confirm(int appointmentId, int facilityId, int employeeId) throws SQLException {
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "UPDATE dbo.LichHen SET trangThai = 'DA_XAC_NHAN', updatedAt = SYSDATETIME(), updatedBy = ? "
                             + "WHERE id = ? AND maCoSo = ? AND isDeleted = 0 AND trangThai = 'CHO_XAC_NHAN'")) {
            ps.setInt(1, employeeId);
            ps.setInt(2, appointmentId);
            ps.setInt(3, facilityId);
            requireUpdatedAppointment(ps);
        }
    }

    public static void cancel(int appointmentId, int facilityId, int employeeId, String reason) throws SQLException {
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Lý do hủy lịch hẹn không được để trống.");
        }
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "UPDATE dbo.LichHen SET trangThai = 'DA_HUY', ghiChuHuy = ?, updatedAt = SYSDATETIME(), updatedBy = ? "
                             + "WHERE id = ? AND maCoSo = ? AND isDeleted = 0" + EDITABLE_APPOINTMENT)) {
            ps.setString(1, reason.trim());
            ps.setInt(2, employeeId);
            ps.setInt(3, appointmentId);
            ps.setInt(4, facilityId);
            requireUpdatedAppointment(ps);
        }
    }

    private static void requireUpdatedAppointment(PreparedStatement statement) throws SQLException {
        if (statement.executeUpdate() != 1) {
            throw new IllegalStateException(STALE_APPOINTMENT);
        }
    }

    public static TiepDon checkIn(int appointmentId, int patientId, int doctorId, int facilityId,
                                 int departmentId, int roomId, int serviceId, String reason,
                                 int empId, LocalDate today) throws SQLException {
        try (Connection conn = SqlConnection.getConnection()) {
            conn.setAutoCommit(false);
            requireActiveRoom(conn, roomId, departmentId, facilityId);
            // Claim the appointment in the same transaction as the visit and its price snapshot.
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE dbo.LichHen SET trangThai = 'HOAN_THANH', maKhoa = ?, updatedAt = SYSDATETIME(), updatedBy = ? "
                            + "WHERE id = ? AND maCoSo = ? AND maBenhNhan = ? AND maBacSi = ? "
                            + "AND (maKhoa = ? OR maKhoa IS NULL) AND isDeleted = 0" + EDITABLE_APPOINTMENT)) {
                ps.setInt(1, departmentId);
                ps.setInt(2, empId);
                ps.setInt(3, appointmentId);
                ps.setInt(4, facilityId);
                ps.setInt(5, patientId);
                ps.setInt(6, doctorId);
                ps.setInt(7, departmentId);
                requireUpdatedAppointment(ps);
            }
            int nextQueue = TiepDonHangDoiRepository.nextQueueNumber(conn, roomId, today);
            int visitId;
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO dbo.LuotKham (maBenhNhan, maBacSi, maLichHen, maCoSo, maKhoa, maPhongKham, hinhThucDieuTri, trangThai, soThuTu, soThuTuDisplay, ngayKham, thoiGianTiepNhan, lyDoKham, doiTuongKham, maDichVuKham, createdAt, createdBy) "
                            + "VALUES (?, ?, ?, ?, ?, ?, 'NGOAI_TRU', 'CHO_KHAM', ?, ?, ?, SYSDATETIME(), ?, 'THU_PHI', ?, SYSDATETIME(), ?)",
                    Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, patientId); ps.setInt(2, doctorId); ps.setInt(3, appointmentId);
                ps.setInt(4, facilityId); ps.setInt(5, departmentId); ps.setInt(6, roomId);
                ps.setInt(7, nextQueue); ps.setString(8, nextQueue < 10 ? "0" + nextQueue : String.valueOf(nextQueue));
                ps.setDate(9, Date.valueOf(today));
                ps.setString(10, (reason == null || reason.isBlank()) ? "Tiếp đón từ lịch hẹn #" + appointmentId : reason);
                ps.setInt(11, serviceId); ps.setInt(12, empId);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) { keys.next(); visitId = keys.getInt(1); }
            }
            try (PreparedStatement ps = conn.prepareStatement("""
                    INSERT INTO dbo.DangKyKhamGia (maLuotKham, maDichVu, tenDichVu, soLuong, donGia, createdAt, createdBy)
                    SELECT ?, id, tenDichVu, 1, donGia, SYSDATETIME(), ?
                    FROM dbo.DanhMucDichVu WITH (HOLDLOCK)
                    WHERE id = ? AND hoatDong = 1 AND isDeleted = 0 AND loaiDichVu IN ('KHAM','KHAM_BENH')
                    """)) {
                ps.setInt(1, visitId);
                ps.setInt(2, empId);
                ps.setInt(3, serviceId);
                if (ps.executeUpdate() != 1) {
                    conn.rollback();
                    throw new IllegalStateException("Dịch vụ khám đã thay đổi. Vui lòng chọn lại dịch vụ.");
                }
            }
            conn.commit();
            return new TiepDon(visitId, nextQueue);
        }
    }

    private static void requireActiveRoom(Connection connection, int roomId, int departmentId, int facilityId)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT 1 FROM dbo.PhongKham p WITH (HOLDLOCK)
                JOIN dbo.Khoa k WITH (HOLDLOCK) ON k.id = p.maKhoa
                WHERE p.id = ? AND p.maKhoa = ? AND k.maCoSo = ?
                  AND p.hoatDong = 1 AND p.isDeleted = 0 AND k.hoatDong = 1 AND k.isDeleted = 0
                """)) {
            statement.setInt(1, roomId);
            statement.setInt(2, departmentId);
            statement.setInt(3, facilityId);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new IllegalStateException("Phòng khám không hoạt động hoặc nằm ngoài khoa/cơ sở của lịch hẹn.");
                }
            }
        }
    }

    private static void requireActiveDoctor(Connection connection, int facilityId, int doctorId) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement("SELECT 1 " + ACTIVE_DOCTORS + " AND nv.id = ?")) {
            ps.setInt(1, facilityId);
            ps.setInt(2, doctorId);
            try (ResultSet result = ps.executeQuery()) {
                if (!result.next()) throw new IllegalStateException("Bác sĩ không hoạt động tại cơ sở đang làm việc.");
            }
        }
    }

    public record BacSi(int id, String code, String name) {}

    public static List<BacSi> loadDoctors(int facilityId) throws SQLException {
        List<BacSi> doctors = new ArrayList<>();
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT DISTINCT nv.id, nv.maNhanVien, LTRIM(RTRIM(CONCAT(nv.ho, N' ', nv.ten))) AS fullName "
                             + ACTIVE_DOCTORS + " ORDER BY nv.id")) {
            ps.setInt(1, facilityId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    doctors.add(new BacSi(rs.getInt("id"), rs.getString("maNhanVien"), rs.getString("fullName")));
                }
            }
        }
        return doctors;
    }
}
