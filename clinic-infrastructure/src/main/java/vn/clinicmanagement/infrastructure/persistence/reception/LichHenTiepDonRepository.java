package vn.clinicmanagement.infrastructure.persistence.reception;

import vn.clinicmanagement.application.appointment.LichHenTiepDonDuLieu.DatHen;
import vn.clinicmanagement.application.appointment.LichHenTiepDonDuLieu.LichHen;
import vn.clinicmanagement.application.appointment.LichHenTiepDonDuLieu.TiepDon;
import vn.clinicmanagement.infrastructure.persistence.CoSoDuLieuKetNoi;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public final class LichHenTiepDonRepository {
    private LichHenTiepDonRepository() {}

    public static int save(DatHen draft, int facilityId, int deptId, int empId) throws SQLException {
        try (var conn = CoSoDuLieuKetNoi.getConnection()) {
            conn.setAutoCommit(false);
            if (draft.editingAppointmentId() != null) {
                try (var ps = conn.prepareStatement(
                        "UPDATE dbo.LichHen SET maBacSi = ?, thoiGianBatDau = ?, thoiGianKetThuc = ?, nguonDat = ?, lyDo = ?, updatedAt = SYSDATETIME(), updatedBy = ? WHERE id = ? AND isDeleted = 0")) {
                    ps.setInt(1, draft.doctorId());
                    ps.setTimestamp(2, java.sql.Timestamp.valueOf(draft.startAt()));
                    ps.setTimestamp(3, java.sql.Timestamp.valueOf(draft.startAt().plusMinutes(30)));
                    ps.setString(4, draft.source());
                    ps.setString(5, draft.reason());
                    ps.setInt(6, empId);
                    ps.setInt(7, draft.editingAppointmentId());
                    ps.executeUpdate();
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
                        if (draft.dob() != null) ps.setDate(4, java.sql.Date.valueOf(draft.dob()));
                        else ps.setDate(4, java.sql.Date.valueOf(java.time.LocalDate.of(1995, 1, 1)));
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

    public static List<LichHen> load(LocalDate from, LocalDate to, String statusFilter) throws SQLException {
        String sql = "SELECT lh.id, lh.maBenhNhan, lh.maBacSi, lh.maCoSo, ISNULL(lh.maKhoa, 1) AS maKhoa, "
                + "lh.thoiGianBatDau, lh.trangThai, ISNULL(lh.nguonDat, 'LE_TAN') AS nguonDat, "
                + "ISNULL(lh.lyDo, N'') AS lyDo, ISNULL(lh.ghiChuHuy, N'') AS ghiChuHuy, "
                + "bn.maBenhNhanFormat, LTRIM(RTRIM(ISNULL(bn.ho, N'') + N' ' + ISNULL(bn.ten, N''))) AS tenBN, "
                + "bn.ngaySinh, ISNULL(bn.gioiTinh, 'M') AS gioiTinh, "
                + "ISNULL(bn.dienThoai, '') AS sdt, ISNULL(bn.soCCCD, '') AS cccd, ISNULL(bn.diaChi, N'') AS diaChi, "
                + "LTRIM(RTRIM(ISNULL(nv.ho, N'') + N' ' + ISNULL(nv.ten, N''))) AS tenBS "
                + "FROM dbo.LichHen lh "
                + "JOIN dbo.BenhNhan bn ON bn.id = lh.maBenhNhan "
                + "LEFT JOIN dbo.NhanVien nv ON nv.id = lh.maBacSi "
                + "WHERE lh.isDeleted = 0 AND CAST(lh.thoiGianBatDau AS DATE) BETWEEN ? AND ? "
                + (statusFilter != null ? "AND lh.trangThai = ? " : "")
                + "ORDER BY lh.thoiGianBatDau DESC, lh.id DESC";
        List<LichHen> result = new ArrayList<>();
        try (Connection conn = CoSoDuLieuKetNoi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(from));
            ps.setDate(2, Date.valueOf(to));
            if (statusFilter != null) ps.setString(3, statusFilter);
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

    public static void confirm(int appointmentId) throws SQLException {
        try (Connection conn = CoSoDuLieuKetNoi.getConnection();
             PreparedStatement ps = conn.prepareStatement("UPDATE dbo.LichHen SET trangThai = 'DA_XAC_NHAN', updatedAt = SYSDATETIME() WHERE id = ? AND isDeleted = 0")) {
            ps.setInt(1, appointmentId); ps.executeUpdate();
        }
    }

    public static void cancel(int appointmentId, String reason) throws SQLException {
        try (Connection conn = CoSoDuLieuKetNoi.getConnection();
             PreparedStatement ps = conn.prepareStatement("UPDATE dbo.LichHen SET trangThai = 'DA_HUY', ghiChuHuy = ?, updatedAt = SYSDATETIME() WHERE id = ? AND isDeleted = 0")) {
            ps.setString(1, reason); ps.setInt(2, appointmentId); ps.executeUpdate();
        }
    }

    public static TiepDon checkIn(int appointmentId, int patientId, int doctorId, int facilityId,
                                 int departmentId, String reason, int empId, LocalDate today) throws SQLException {
        try (Connection conn = CoSoDuLieuKetNoi.getConnection()) {
            conn.setAutoCommit(false);
            int roomId = 9, svcId = 2;
            String svcName = "Khám Nội tổng quát";
            BigDecimal svcPrice = new BigDecimal("100000");
            try (PreparedStatement ps = conn.prepareStatement("SELECT TOP 1 id, tenDichVu, donGia FROM dbo.DanhMucDichVu WHERE maDichVu = 'DV_KHAM_NOI' AND isDeleted = 0");
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) { svcId = rs.getInt(1); svcName = rs.getString(2); svcPrice = rs.getBigDecimal(3); }
            }
            int nextQueue = 1;
            try (PreparedStatement ps = conn.prepareStatement("SELECT ISNULL(MAX(soThuTu), 0) + 1 FROM dbo.LuotKham WITH (UPDLOCK, HOLDLOCK) WHERE maPhongKham = ? AND ngayKham = ?")) {
                ps.setInt(1, roomId); ps.setDate(2, Date.valueOf(today));
                try (ResultSet rs = ps.executeQuery()) { if (rs.next()) nextQueue = rs.getInt(1); }
            }
            int visitId;
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO dbo.LuotKham (maBenhNhan, maBacSi, maLichHen, maCoSo, maKhoa, maPhongKham, hinhThucDieuTri, trangThai, soThuTu, soThuTuDisplay, ngayKham, thoiGianTiepNhan, lyDoKham, doiTuongKham, maDichVuKham, createdAt, createdBy) "
                            + "VALUES (?, ?, ?, ?, ?, ?, 'NGOAI_TRU', 'CHO_KHAM', ?, ?, ?, SYSDATETIME(), ?, 'THU_PHI', ?, SYSDATETIME(), ?)",
                    Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, patientId); ps.setInt(2, doctorId); ps.setInt(3, appointmentId);
                ps.setInt(4, facilityId); ps.setInt(5, departmentId); ps.setInt(6, roomId);
                ps.setInt(7, nextQueue); ps.setString(8, nextQueue < 10 ? "0" + nextQueue : String.valueOf(nextQueue));
                ps.setDate(9, Date.valueOf(today));
                ps.setString(10, reason.isBlank() ? "Tiếp đón từ lịch hẹn #" + appointmentId : reason);
                ps.setInt(11, svcId); ps.setInt(12, empId);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) { keys.next(); visitId = keys.getInt(1); }
            }
            try (PreparedStatement ps = conn.prepareStatement("INSERT INTO dbo.DangKyKhamGia (maLuotKham, maDichVu, tenDichVu, soLuong, donGia, createdAt, createdBy) VALUES (?, ?, ?, 1, ?, SYSDATETIME(), ?)")) {
                ps.setInt(1, visitId); ps.setInt(2, svcId); ps.setString(3, svcName); ps.setBigDecimal(4, svcPrice); ps.setInt(5, empId);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement("UPDATE dbo.LichHen SET trangThai = 'HOAN_THANH', updatedAt = SYSDATETIME(), updatedBy = ? WHERE id = ?")) {
                ps.setInt(1, empId); ps.setInt(2, appointmentId); ps.executeUpdate();
            }
            conn.commit();
            return new TiepDon(visitId, nextQueue);
        }
    }

    public record BacSi(int id, String code, String name) {}

    public static List<BacSi> loadDoctors() throws SQLException {
        List<BacSi> doctors = new ArrayList<>();
        try (var conn = CoSoDuLieuKetNoi.getConnection();
             var ps = conn.prepareStatement("SELECT DISTINCT nv.id, nv.maNhanVien, LTRIM(RTRIM(ISNULL(nv.ho,N'') + N' ' + ISNULL(nv.ten,N''))) FROM dbo.NhanVien nv JOIN dbo.NhanVienVaiTro nvt ON nvt.maNhanVien = nv.id JOIN dbo.VaiTro vt ON vt.id = nvt.maVaiTro WHERE nv.isDeleted = 0 AND nv.hoatDong = 1 AND vt.tenVaiTro = 'DOCTOR' ORDER BY nv.id");
             var rs = ps.executeQuery()) {
            while (rs.next()) {
                doctors.add(new BacSi(rs.getInt(1), rs.getString(2), rs.getString(3)));
            }
        }
        return doctors;
    }

}
