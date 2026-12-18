package vn.clinicmanagement.infrastructure.persistence.reception;

import vn.clinicmanagement.application.appointment.LichHenTiepDonDTO.DatHen;
import vn.clinicmanagement.application.appointment.LichHenTiepDonDTO.LichHen;
import vn.clinicmanagement.application.appointment.LichHenTiepDonDTO.TiepDon;
import vn.clinicmanagement.infrastructure.persistence.SqlConnection;

import java.sql.*;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

public final class LichHenTiepDonRepository {
    private static final ZoneId PHONG_KHAM_MUI_GIO = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final String SUA_DUOC_LICH_HEN = " AND trangThai IN ('CHO_XAC_NHAN', 'DA_XAC_NHAN')";
    private static final String DA_CU_LICH_HEN = "Lịch hẹn đã đổi trạng thái hoặc nằm ngoài cơ sở đang làm việc.";

    private static final String HOAT_DONG_CAC_BAC_SI = """
            FROM dbo.NhanVien nv
            JOIN dbo.NhanVienVaiTro nvt ON nvt.maNhanVien = nv.id AND nvt.isDeleted = 0
            JOIN dbo.VaiTro vt ON vt.id = nvt.maVaiTro AND vt.isDeleted = 0
            JOIN dbo.PhanQuyenCoSo pq ON pq.maNhanVien = nv.id AND pq.isDeleted = 0
            WHERE nv.isDeleted = 0 AND nv.hoatDong = 1 AND vt.tenVaiTro = 'DOCTOR' AND pq.maCoSo = ?
            """;

    private LichHenTiepDonRepository() {}

    public static int save(DatHen draft, int facilityId, int deptId, int empId) throws SQLException {
        try (var ketNoi = SqlConnection.getConnection()) {
            ketNoi.setAutoCommit(false);
            requireActiveDoctor(ketNoi, facilityId, draft.idBacSi());
            if (draft.idLichHenDangSua() != null) {
                try (var lenhTruyVan = ketNoi.prepareStatement(
                        "UPDATE dbo.LichHen SET maBacSi = ?, thoiGianBatDau = ?, thoiGianKetThuc = ?, nguonDat = ?, lyDo = ?, updatedAt = SYSDATETIME(), updatedBy = ? WHERE id = ? AND maCoSo = ? AND isDeleted = 0"
                                + SUA_DUOC_LICH_HEN)) {
                    lenhTruyVan.setInt(1, draft.idBacSi());
                    lenhTruyVan.setTimestamp(2, java.sql.Timestamp.valueOf(draft.thoiDiemBatDau()));
                    lenhTruyVan.setTimestamp(3, java.sql.Timestamp.valueOf(draft.thoiDiemBatDau().plusMinutes(30)));
                    lenhTruyVan.setString(4, draft.nguon());
                    lenhTruyVan.setString(5, draft.lyDo());
                    lenhTruyVan.setInt(6, empId);
                    lenhTruyVan.setInt(7, draft.idLichHenDangSua());
                    lenhTruyVan.setInt(8, facilityId);
                    requireUpdatedAppointment(lenhTruyVan);
                }
                ketNoi.commit();
                return draft.idLichHenDangSua();
            } else {
                Integer maBenhNhan2 = draft.idBenhNhan();
                if (maBenhNhan2 == null && !draft.maBenhNhan().isBlank()) {
                    try (var lenhTruyVan = ketNoi.prepareStatement("SELECT TOP 1 id FROM dbo.BenhNhan WHERE maBenhNhanFormat = ? AND isDeleted = 0")) {
                        lenhTruyVan.setString(1, draft.maBenhNhan());
                        try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) { if (ketQuaTruyVan.next()) maBenhNhan2 = ketQuaTruyVan.getInt(1); }
                    }
                }
                if (maBenhNhan2 == null) {
                    LocalDate ngaySinh2 = requireBirthDateForNewPatient(draft.ngaySinh(), LocalDate.now(PHONG_KHAM_MUI_GIO));
                    String dayDu = draft.hoTen();
                    int sp = dayDu.lastIndexOf(' ');
                    String ho = sp > 0 ? dayDu.substring(0, sp).trim() : "";
                    String ten = sp > 0 ? dayDu.substring(sp + 1).trim() : dayDu;
                    String maMoi = !draft.maBenhNhan().isBlank() ? draft.maBenhNhan()
                            : "BN-" + java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.BASIC_ISO_DATE)
                            + "-" + String.format("%04d", (int) (System.currentTimeMillis() % 10000));
                    try (var lenhTruyVan = ketNoi.prepareStatement(
                            "INSERT INTO dbo.BenhNhan (maBenhNhanFormat, ho, ten, ngaySinh, gioiTinh, dienThoai, soCCCD, diaChi, createdAt, createdBy) VALUES (?, ?, ?, ?, ?, ?, ?, ?, SYSDATETIME(), ?)",
                            java.sql.Statement.RETURN_GENERATED_KEYS)) {
                        lenhTruyVan.setString(1, maMoi);
                        lenhTruyVan.setString(2, ho);
                        lenhTruyVan.setString(3, ten);
                        lenhTruyVan.setDate(4, Date.valueOf(ngaySinh2));
                        lenhTruyVan.setString(5, draft.maGioiTinh());
                        lenhTruyVan.setString(6, draft.soDienThoai());
                        lenhTruyVan.setString(7, draft.cccd());
                        lenhTruyVan.setString(8, draft.diaChi());
                        lenhTruyVan.setInt(9, empId);
                        lenhTruyVan.executeUpdate();
                        try (var cacKhoa = lenhTruyVan.getGeneratedKeys()) { cacKhoa.next(); maBenhNhan2 = cacKhoa.getInt(1); }
                    }
                    try (var lenhTruyVan = ketNoi.prepareStatement("INSERT INTO dbo.BenhNhanCoSo (maBenhNhan, maCoSo, ngayDangKy, createdAt, createdBy) VALUES (?, ?, SYSDATETIME(), SYSDATETIME(), ?)")) {
                        lenhTruyVan.setInt(1, maBenhNhan2); lenhTruyVan.setInt(2, facilityId); lenhTruyVan.setInt(3, empId);
                        lenhTruyVan.executeUpdate();
                    }
                }
                int apptId;
                try (var lenhTruyVan = ketNoi.prepareStatement(
                        "INSERT INTO dbo.LichHen (maBenhNhan, maBacSi, maCoSo, maKhoa, thoiGianBatDau, thoiGianKetThuc, trangThai, lyDo, nguonDat, createdAt, createdBy) VALUES (?, ?, ?, ?, ?, ?, 'CHO_XAC_NHAN', ?, ?, SYSDATETIME(), ?)",
                        java.sql.Statement.RETURN_GENERATED_KEYS)) {
                    lenhTruyVan.setInt(1, maBenhNhan2);
                    lenhTruyVan.setInt(2, draft.idBacSi());
                    lenhTruyVan.setInt(3, facilityId);
                    lenhTruyVan.setInt(4, deptId);
                    lenhTruyVan.setTimestamp(5, java.sql.Timestamp.valueOf(draft.thoiDiemBatDau()));
                    lenhTruyVan.setTimestamp(6, java.sql.Timestamp.valueOf(draft.thoiDiemBatDau().plusMinutes(30)));
                    lenhTruyVan.setString(7, draft.lyDo());
                    lenhTruyVan.setString(8, draft.nguon());
                    lenhTruyVan.setInt(9, empId);
                    lenhTruyVan.executeUpdate();
                    try (var cacKhoa = lenhTruyVan.getGeneratedKeys()) { cacKhoa.next(); apptId = cacKhoa.getInt(1); }
                }
                ketNoi.commit();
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
        List<LichHen> ketQua = new ArrayList<>();
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement lenhTruyVan = ketNoi.prepareStatement(sql)) {
            lenhTruyVan.setInt(1, facilityId);
            lenhTruyVan.setDate(2, Date.valueOf(from));
            lenhTruyVan.setDate(3, Date.valueOf(to));
            if (statusFilter != null) lenhTruyVan.setString(4, statusFilter);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    Timestamp ts = ketQuaTruyVan.getTimestamp("thoiGianBatDau");
                    Date sqlNgaySinh = ketQuaTruyVan.getDate("ngaySinh");
                    ketQua.add(new LichHen(
                            ketQuaTruyVan.getInt("id"), ketQuaTruyVan.getInt("maBenhNhan"), ketQuaTruyVan.getString("maBenhNhanFormat"),
                            ketQuaTruyVan.getString("tenBN"), sqlNgaySinh != null ? sqlNgaySinh.toLocalDate() : null,
                            ketQuaTruyVan.getString("gioiTinh"), ketQuaTruyVan.getString("sdt"), ketQuaTruyVan.getString("cccd"),
                            ketQuaTruyVan.getString("diaChi"), ketQuaTruyVan.getInt("maBacSi"), ketQuaTruyVan.getInt("maCoSo"),
                            ketQuaTruyVan.getInt("maKhoa"), ts != null ? ts.toLocalDateTime() : null,
                            ketQuaTruyVan.getString("nguonDat"), ketQuaTruyVan.getString("trangThai"), ketQuaTruyVan.getString("lyDo"),
                            ketQuaTruyVan.getString("tenBS"), ketQuaTruyVan.getString("ghiChuHuy")));
                }
            }
        }
        return ketQua;
    }

    public static void confirm(int appointmentId, int facilityId, int employeeId) throws SQLException {
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement lenhTruyVan = ketNoi.prepareStatement(
                     "UPDATE dbo.LichHen SET trangThai = 'DA_XAC_NHAN', updatedAt = SYSDATETIME(), updatedBy = ? "
                             + "WHERE id = ? AND maCoSo = ? AND isDeleted = 0 AND trangThai = 'CHO_XAC_NHAN'")) {
            lenhTruyVan.setInt(1, employeeId);
            lenhTruyVan.setInt(2, appointmentId);
            lenhTruyVan.setInt(3, facilityId);
            requireUpdatedAppointment(lenhTruyVan);
        }
    }

    public static void cancel(int appointmentId, int facilityId, int employeeId, String reason) throws SQLException {
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Lý do hủy lịch hẹn không được để trống.");
        }
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement lenhTruyVan = ketNoi.prepareStatement(
                     "UPDATE dbo.LichHen SET trangThai = 'DA_HUY', ghiChuHuy = ?, updatedAt = SYSDATETIME(), updatedBy = ? "
                             + "WHERE id = ? AND maCoSo = ? AND isDeleted = 0" + SUA_DUOC_LICH_HEN)) {
            lenhTruyVan.setString(1, reason.trim());
            lenhTruyVan.setInt(2, employeeId);
            lenhTruyVan.setInt(3, appointmentId);
            lenhTruyVan.setInt(4, facilityId);
            requireUpdatedAppointment(lenhTruyVan);
        }
    }

    private static void requireUpdatedAppointment(PreparedStatement statement) throws SQLException {
        if (statement.executeUpdate() != 1) {
            throw new IllegalStateException(DA_CU_LICH_HEN);
        }
    }

    public static TiepDon checkIn(int appointmentId, int patientId, int doctorId, int facilityId,
                                 int departmentId, int roomId, int serviceId, String reason,
                                 int empId, LocalDate today) throws SQLException {
        try (Connection ketNoi = SqlConnection.getConnection()) {
            ketNoi.setAutoCommit(false);
            requireActiveRoom(ketNoi, roomId, departmentId, facilityId);
            // Claim the appointment in the same transaction as the visit and its price snapshot.
            try (PreparedStatement lenhTruyVan = ketNoi.prepareStatement(
                    "UPDATE dbo.LichHen SET trangThai = 'HOAN_THANH', maKhoa = ?, updatedAt = SYSDATETIME(), updatedBy = ? "
                            + "WHERE id = ? AND maCoSo = ? AND maBenhNhan = ? AND maBacSi = ? "
                            + "AND (maKhoa = ? OR maKhoa IS NULL) AND isDeleted = 0" + SUA_DUOC_LICH_HEN)) {
                lenhTruyVan.setInt(1, departmentId);
                lenhTruyVan.setInt(2, empId);
                lenhTruyVan.setInt(3, appointmentId);
                lenhTruyVan.setInt(4, facilityId);
                lenhTruyVan.setInt(5, patientId);
                lenhTruyVan.setInt(6, doctorId);
                lenhTruyVan.setInt(7, departmentId);
                requireUpdatedAppointment(lenhTruyVan);
            }
            int keTiepHangDoi = TiepDonHangDoiRepository.nextQueueNumber(ketNoi, roomId, today);
            int maLuotKham2;
            try (PreparedStatement lenhTruyVan = ketNoi.prepareStatement(
                    "INSERT INTO dbo.LuotKham (maBenhNhan, maBacSi, maLichHen, maCoSo, maKhoa, maPhongKham, hinhThucDieuTri, trangThai, soThuTu, soThuTuDisplay, ngayKham, thoiGianTiepNhan, lyDoKham, doiTuongKham, maDichVuKham, createdAt, createdBy) "
                            + "VALUES (?, ?, ?, ?, ?, ?, 'NGOAI_TRU', 'CHO_KHAM', ?, ?, ?, SYSDATETIME(), ?, 'THU_PHI', ?, SYSDATETIME(), ?)",
                    Statement.RETURN_GENERATED_KEYS)) {
                lenhTruyVan.setInt(1, patientId); lenhTruyVan.setInt(2, doctorId); lenhTruyVan.setInt(3, appointmentId);
                lenhTruyVan.setInt(4, facilityId); lenhTruyVan.setInt(5, departmentId); lenhTruyVan.setInt(6, roomId);
                lenhTruyVan.setInt(7, keTiepHangDoi); lenhTruyVan.setString(8, keTiepHangDoi < 10 ? "0" + keTiepHangDoi : String.valueOf(keTiepHangDoi));
                lenhTruyVan.setDate(9, Date.valueOf(today));
                lenhTruyVan.setString(10, (reason == null || reason.isBlank()) ? "Tiếp đón từ lịch hẹn #" + appointmentId : reason);
                lenhTruyVan.setInt(11, serviceId); lenhTruyVan.setInt(12, empId);
                lenhTruyVan.executeUpdate();
                try (ResultSet cacKhoa = lenhTruyVan.getGeneratedKeys()) { cacKhoa.next(); maLuotKham2 = cacKhoa.getInt(1); }
            }
            try (PreparedStatement lenhTruyVan = ketNoi.prepareStatement("""
                    INSERT INTO dbo.DangKyKhamGia (maLuotKham, maDichVu, tenDichVu, soLuong, donGia, createdAt, createdBy)
                    SELECT ?, id, tenDichVu, 1, donGia, SYSDATETIME(), ?
                    FROM dbo.DanhMucDichVu WITH (HOLDLOCK)
                    WHERE id = ? AND hoatDong = 1 AND isDeleted = 0 AND loaiDichVu IN ('KHAM','KHAM_BENH')
                    """)) {
                lenhTruyVan.setInt(1, maLuotKham2);
                lenhTruyVan.setInt(2, empId);
                lenhTruyVan.setInt(3, serviceId);
                if (lenhTruyVan.executeUpdate() != 1) {
                    ketNoi.rollback();
                    throw new IllegalStateException("Dịch vụ khám đã thay đổi. Vui lòng chọn lại dịch vụ.");
                }
            }
            ketNoi.commit();
            return new TiepDon(maLuotKham2, keTiepHangDoi);
        }
    }

    private static void requireActiveRoom(Connection connection, int roomId, int departmentId, int facilityId)
            throws SQLException {
        try (PreparedStatement cauLenh = connection.prepareStatement("""
                SELECT 1 FROM dbo.PhongKham p WITH (HOLDLOCK)
                JOIN dbo.Khoa k WITH (HOLDLOCK) ON k.id = p.maKhoa
                WHERE p.id = ? AND p.maKhoa = ? AND k.maCoSo = ?
                  AND p.hoatDong = 1 AND p.isDeleted = 0 AND k.hoatDong = 1 AND k.isDeleted = 0
                """)) {
            cauLenh.setInt(1, roomId);
            cauLenh.setInt(2, departmentId);
            cauLenh.setInt(3, facilityId);
            try (ResultSet ketQua = cauLenh.executeQuery()) {
                if (!ketQua.next()) {
                    throw new IllegalStateException("Phòng khám không hoạt động hoặc nằm ngoài khoa/cơ sở của lịch hẹn.");
                }
            }
        }
    }

    private static void requireActiveDoctor(Connection connection, int facilityId, int doctorId) throws SQLException {
        try (PreparedStatement lenhTruyVan = connection.prepareStatement("SELECT 1 " + HOAT_DONG_CAC_BAC_SI + " AND nv.id = ?")) {
            lenhTruyVan.setInt(1, facilityId);
            lenhTruyVan.setInt(2, doctorId);
            try (ResultSet ketQua = lenhTruyVan.executeQuery()) {
                if (!ketQua.next()) throw new IllegalStateException("Bác sĩ không hoạt động tại cơ sở đang làm việc.");
            }
        }
    }

    public record BacSi(int id, String code, String name) {}

    public static List<BacSi> loadDoctors(int facilityId) throws SQLException {
        List<BacSi> cacBacSi = new ArrayList<>();
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement lenhTruyVan = ketNoi.prepareStatement(
                     "SELECT DISTINCT nv.id, nv.maNhanVien, LTRIM(RTRIM(CONCAT(nv.ho, N' ', nv.ten))) AS fullName "
                             + HOAT_DONG_CAC_BAC_SI + " ORDER BY nv.id")) {
            lenhTruyVan.setInt(1, facilityId);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    cacBacSi.add(new BacSi(ketQuaTruyVan.getInt("id"), ketQuaTruyVan.getString("maNhanVien"), ketQuaTruyVan.getString("fullName")));
                }
            }
        }
        return cacBacSi;
    }
}
