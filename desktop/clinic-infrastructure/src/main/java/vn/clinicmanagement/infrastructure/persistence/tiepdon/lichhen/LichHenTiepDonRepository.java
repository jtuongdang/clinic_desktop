package vn.clinicmanagement.infrastructure.persistence.tiepdon.lichhen;

import vn.clinicmanagement.infrastructure.persistence.tiepdon.hangdoi.TiepDonHangDoiRepository;
import vn.clinicmanagement.application.appointment.LichHenTiepDonDTO.DatHen;
import vn.clinicmanagement.application.appointment.LichHenTiepDonDTO.LichHen;
import vn.clinicmanagement.application.appointment.LichHenTiepDonDTO.TiepDon;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;

import java.sql.*;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

public final class LichHenTiepDonRepository {
    private static final ZoneId PHONG_KHAM_MUI_GIO = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final String SUA_DUOC_LICH_HEN = " AND trangThai IN ('CHO_XAC_NHAN', 'DA_XAC_NHAN')";
    /** Đến trễ trong ngày sau khi đã bị đánh dấu không đến thì vẫn tiếp nhận được. */
    private static final String TIEP_NHAN_DUOC = " AND (trangThai IN ('CHO_XAC_NHAN', 'DA_XAC_NHAN') OR (trangThai = 'KHONG_DEN' AND CAST(thoiGianBatDau AS DATE) = ?))";
    private static final String DA_CU_LICH_HEN = "Lịch hẹn đã đổi trạng thái hoặc nằm ngoài cơ sở đang làm việc.";

    private static final String HOAT_DONG_CAC_BAC_SI = """
            FROM dbo.NhanVien nv
            JOIN dbo.NhanVienVaiTro nvt ON nvt.maNhanVien = nv.id AND nvt.isDeleted = 0
            JOIN dbo.VaiTro vt ON vt.id = nvt.maVaiTro AND vt.isDeleted = 0
            JOIN dbo.PhanQuyenCoSo pq ON pq.maNhanVien = nv.id AND pq.isDeleted = 0
            WHERE nv.isDeleted = 0 AND nv.hoatDong = 1 AND vt.tenVaiTro = 'DOCTOR' AND pq.maCoSo = ?
            """;

    private LichHenTiepDonRepository() {}

    public static int luu(DatHen draft, int facilityId, int deptId, int empId) throws SQLException {
        return luu(draft, facilityId, deptId, empId, false);
    }

    public static int luu(DatHen draft, int facilityId, int deptId, int empId, boolean scoped) throws SQLException {
        return luu(draft, facilityId, deptId, empId, scoped, false);
    }

    public static int luu(DatHen draft, int facilityId, int deptId, int empId, boolean scoped, boolean theoBacSi) throws SQLException {
        if (theoBacSi && (draft.idBacSi() != empId || draft.idBenhNhan() == null)) {
            throw new SecurityException("Bác sĩ chỉ được đặt lịch của mình cho bệnh nhân đã có hồ sơ.");
        }
        try (var ketNoi = SqlConnection.getConnection()) {
            ketNoi.setAutoCommit(false);
            checkBacSiConHoatDong(ketNoi, facilityId, draft.idBacSi());
            if (vn.clinicmanagement.infrastructure.persistence.nhansu.NghiPhepRepository.dangNghi(ketNoi, draft.idBacSi(), draft.thoiDiemBatDau().toLocalDate())) {
                throw new IllegalStateException("Bác sĩ nghỉ phép ngày này, vui lòng chọn ngày hoặc bác sĩ khác.");
            }
            try (var department = ketNoi.prepareStatement("SELECT 1 FROM dbo.Khoa WHERE id=? AND maCoSo=? AND isDeleted=0 AND hoatDong=1")) {
                department.setInt(1, deptId); department.setInt(2, facilityId);
                try (var rows = department.executeQuery()) {
                    if (!rows.next()) throw new SecurityException("Khoa đặt lịch không thuộc cơ sở hiện tại.");
                }
            }
            if (draft.idLichHenDangSua() != null) {
                try (var lenhTruyVan = ketNoi.prepareStatement(
                        "UPDATE dbo.LichHen SET maBacSi = ?, thoiGianBatDau = ?, thoiGianKetThuc = ?, nguonDat = ?, lyDo = ?, updatedAt = SYSDATETIME(), updatedBy = ? WHERE id = ? AND maCoSo = ? AND isDeleted = 0"
                                + (scoped ? " AND maKhoa = ?" : "") + (theoBacSi ? " AND maBacSi = ?" : "") + SUA_DUOC_LICH_HEN)) {
                    lenhTruyVan.setInt(1, draft.idBacSi());
                    lenhTruyVan.setTimestamp(2, java.sql.Timestamp.valueOf(draft.thoiDiemBatDau()));
                    lenhTruyVan.setTimestamp(3, java.sql.Timestamp.valueOf(draft.thoiDiemBatDau().plusMinutes(30)));
                    lenhTruyVan.setString(4, draft.nguon());
                    lenhTruyVan.setString(5, draft.lyDo());
                    lenhTruyVan.setInt(6, empId);
                    lenhTruyVan.setInt(7, draft.idLichHenDangSua());
                    lenhTruyVan.setInt(8, facilityId);
                    if (scoped) lenhTruyVan.setInt(9, deptId);
                    if (theoBacSi) lenhTruyVan.setInt(scoped ? 10 : 9, empId);
                    checkLichHenDaCapNhat(lenhTruyVan);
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
                if (maBenhNhan2 != null) {
                    try (var lenh = ketNoi.prepareStatement("""
                            SELECT 1 FROM dbo.BenhNhanCoSo bc
                            JOIN dbo.BenhNhan bn ON bn.id=bc.maBenhNhan AND bn.isDeleted=0
                            WHERE bc.maBenhNhan=? AND bc.maCoSo=? AND bc.isDeleted=0
                            """)) {
                        lenh.setInt(1, maBenhNhan2);
                        lenh.setInt(2, facilityId);
                        try (var dong = lenh.executeQuery()) {
                            if (!dong.next()) throw new SecurityException("Bệnh nhân ngoài phạm vi cơ sở.");
                        }
                    }
                }
                if (theoBacSi) {
                    try (var lenh = ketNoi.prepareStatement("""
                            SELECT 1 FROM dbo.LuotKham
                            WHERE maBenhNhan=? AND maCoSo=? AND maBacSi=? AND isDeleted=0
                            """)) {
                        lenh.setInt(1, maBenhNhan2);
                        lenh.setInt(2, facilityId);
                        lenh.setInt(3, empId);
                        try (var dong = lenh.executeQuery()) {
                            if (!dong.next()) throw new SecurityException("Bệnh nhân ngoài phạm vi phân công.");
                        }
                    }
                }
                if (maBenhNhan2 == null) {
                    LocalDate ngaySinh2 = checkNgaySinhBenhNhanMoi(draft.ngaySinh(), LocalDate.now(PHONG_KHAM_MUI_GIO));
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

    static LocalDate checkNgaySinhBenhNhanMoi(LocalDate birthDate, LocalDate today) {
        if (birthDate == null || birthDate.isAfter(today)) {
            throw new IllegalStateException("Cần ngày sinh hợp lệ để tạo hồ sơ bệnh nhân mới.");
        }
        return birthDate;
    }

    public static List<LichHen> getDanhSachLichHen(LocalDate from, LocalDate to, String statusFilter, int facilityId) throws SQLException {
        return getDanhSachLichHen(from, to, statusFilter, facilityId, null);
    }

    public static List<LichHen> getDanhSachLichHen(LocalDate from, LocalDate to, String statusFilter, int facilityId, Integer department) throws SQLException {
        return getDanhSachLichHen(from, to, statusFilter, facilityId, department, null);
    }

    public static List<LichHen> getDanhSachLichHen(LocalDate from, LocalDate to, String statusFilter,
                                                  int facilityId, Integer department, Integer doctor) throws SQLException {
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
                + (department != null ? "AND lh.maKhoa = ? " : "")
                + (doctor != null ? "AND lh.maBacSi = ? " : "")
                + (statusFilter != null ? "AND lh.trangThai = ? " : "")
                + "ORDER BY lh.thoiGianBatDau DESC, lh.id DESC";
        List<LichHen> ketQua = new ArrayList<>();
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement lenhTruyVan = ketNoi.prepareStatement(sql)) {
            lenhTruyVan.setInt(1, facilityId);
            lenhTruyVan.setDate(2, Date.valueOf(from));
            lenhTruyVan.setDate(3, Date.valueOf(to));
            int index = 4;
            if (department != null) lenhTruyVan.setInt(index++, department);
            if (doctor != null) lenhTruyVan.setInt(index++, doctor);
            if (statusFilter != null) lenhTruyVan.setString(index, statusFilter);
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

    public static boolean isTrongPhamVi(int id, int facility, int department) throws SQLException {
        try (var connection = SqlConnection.getConnection();
             var statement = connection.prepareStatement("SELECT 1 FROM dbo.LichHen WHERE id=? AND maCoSo=? AND maKhoa=? AND isDeleted=0")) {
            statement.setInt(1, id); statement.setInt(2, facility); statement.setInt(3, department);
            try (var rows = statement.executeQuery()) { return rows.next(); }
        }
    }

    public static void xacNhanTrongPhamVi(int id, int facility, int department, int actor) throws SQLException {
        try (var connection = SqlConnection.getConnection();
             var statement = connection.prepareStatement("UPDATE dbo.LichHen SET trangThai='DA_XAC_NHAN', updatedAt=SYSDATETIME(), updatedBy=? WHERE id=? AND maCoSo=? AND maKhoa=? AND isDeleted=0 AND trangThai='CHO_XAC_NHAN'")) {
            statement.setInt(1, actor); statement.setInt(2, id); statement.setInt(3, facility); statement.setInt(4, department);
            checkLichHenDaCapNhat(statement);
        }
    }

    public static void huyTrongPhamVi(int id, int facility, int department, int actor, String reason) throws SQLException {
        if (reason == null || reason.isBlank()) throw new IllegalArgumentException("Cần nhập lý do hủy.");
        try (var connection = SqlConnection.getConnection();
             var statement = connection.prepareStatement("UPDATE dbo.LichHen SET trangThai='DA_HUY', ghiChuHuy=?, updatedAt=SYSDATETIME(), updatedBy=? WHERE id=? AND maCoSo=? AND maKhoa=? AND isDeleted=0" + SUA_DUOC_LICH_HEN)) {
            statement.setString(1, reason.trim()); statement.setInt(2, actor); statement.setInt(3, id);
            statement.setInt(4, facility); statement.setInt(5, department);
            checkLichHenDaCapNhat(statement);
        }
    }

    public static void xacNhan(int appointmentId, int facilityId, int employeeId) throws SQLException {
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement lenhTruyVan = ketNoi.prepareStatement(
                     "UPDATE dbo.LichHen SET trangThai = 'DA_XAC_NHAN', updatedAt = SYSDATETIME(), updatedBy = ? "
                             + "WHERE id = ? AND maCoSo = ? AND isDeleted = 0 AND trangThai = 'CHO_XAC_NHAN'")) {
            lenhTruyVan.setInt(1, employeeId);
            lenhTruyVan.setInt(2, appointmentId);
            lenhTruyVan.setInt(3, facilityId);
            checkLichHenDaCapNhat(lenhTruyVan);
        }
    }

    public static void huy(int appointmentId, int facilityId, int employeeId, String reason) throws SQLException {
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
            checkLichHenDaCapNhat(lenhTruyVan);
        }
    }

    /** Ghi nhận bệnh nhân không đến cho lịch đã qua giờ. {@code khoa} null là toàn cơ sở, {@code id} null là mọi lịch trước hôm nay. */
    public static int danhDauKhongDen(Integer id, int facilityId, Integer khoa, int employeeId) throws SQLException {
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement lenhTruyVan = ketNoi.prepareStatement(
                     "UPDATE dbo.LichHen SET trangThai = 'KHONG_DEN', ghiChuHuy = N'Bệnh nhân không đến khám', updatedAt = SYSDATETIME(), updatedBy = ? "
                             + "WHERE maCoSo = ? AND isDeleted = 0" + SUA_DUOC_LICH_HEN
                             + (id != null ? " AND id = ?" : "") + " AND thoiGianBatDau < ?"
                             + (khoa != null ? " AND maKhoa = ?" : ""))) {
            int i = 1;
            lenhTruyVan.setInt(i++, employeeId);
            lenhTruyVan.setInt(i++, facilityId);
            if (id != null) lenhTruyVan.setInt(i++, id);
            // So với giờ phòng khám, không dùng giờ máy chủ SQL vì máy chủ có thể chạy giờ UTC.
            var gio = java.time.LocalDateTime.now(PHONG_KHAM_MUI_GIO);
            lenhTruyVan.setTimestamp(i++, java.sql.Timestamp.valueOf(id != null ? gio : gio.toLocalDate().atStartOfDay()));
            if (khoa != null) lenhTruyVan.setInt(i, khoa);
            return lenhTruyVan.executeUpdate();
        }
    }

    private static void checkLichHenDaCapNhat(PreparedStatement statement) throws SQLException {
        if (statement.executeUpdate() != 1) {
            throw new IllegalStateException(DA_CU_LICH_HEN);
        }
    }

    public static TiepDon recordDenKham(int appointmentId, int patientId, int doctorId, int facilityId,
                                 int departmentId, int roomId, int serviceId, String reason,
                                 int empId, LocalDate today) throws SQLException {
        return recordDenKham(appointmentId, patientId, doctorId, facilityId, departmentId, roomId,
                serviceId, reason, empId, today, false);
    }

    public static TiepDon recordDenKham(int appointmentId, int patientId, int doctorId, int facilityId,
                                       int departmentId, int roomId, int serviceId, String reason,
                                       int empId, LocalDate today, boolean toanCoSo) throws SQLException {
        try (Connection ketNoi = SqlConnection.getConnection()) {
            ketNoi.setAutoCommit(false);
            checkPhongConHoatDong(ketNoi, roomId, departmentId, facilityId);
            // Claim the appointment in the same transaction as the visit and its price snapshot.
            try (PreparedStatement lenhTruyVan = ketNoi.prepareStatement(
                    "UPDATE dbo.LichHen SET trangThai = 'HOAN_THANH', maKhoa = ?, updatedAt = SYSDATETIME(), updatedBy = ? "
                            + "WHERE id = ? AND maCoSo = ? AND maBenhNhan = ? AND maBacSi = ? "
                            + (toanCoSo ? "" : "AND (maKhoa = ? OR maKhoa IS NULL) ")
                            + "AND isDeleted = 0" + TIEP_NHAN_DUOC)) {
                lenhTruyVan.setInt(1, departmentId);
                lenhTruyVan.setInt(2, empId);
                lenhTruyVan.setInt(3, appointmentId);
                lenhTruyVan.setInt(4, facilityId);
                lenhTruyVan.setInt(5, patientId);
                lenhTruyVan.setInt(6, doctorId);
                if (!toanCoSo) lenhTruyVan.setInt(7, departmentId);
                lenhTruyVan.setDate(toanCoSo ? 7 : 8, Date.valueOf(today));
                checkLichHenDaCapNhat(lenhTruyVan);
            }
            int keTiepHangDoi = TiepDonHangDoiRepository.calculateSoThuTuTiepTheo(ketNoi, roomId, today);
            int maLuotKham2;
            var gioTiepNhan = java.time.LocalDateTime.now(PHONG_KHAM_MUI_GIO);
            try (PreparedStatement lenhTruyVan = ketNoi.prepareStatement(
                    "INSERT INTO dbo.LuotKham (maBenhNhan, maBacSi, maLichHen, maCoSo, maKhoa, maPhongKham, hinhThucDieuTri, trangThai, soThuTu, soThuTuDisplay, ngayKham, thoiGianTiepNhan, lyDoKham, doiTuongKham, maDichVuKham, createdAt, createdBy) "
                            + "VALUES (?, ?, ?, ?, ?, ?, 'NGOAI_TRU', 'CHO_KHAM', ?, ?, ?, ?, ?, 'THU_PHI', ?, SYSDATETIME(), ?)",
                    Statement.RETURN_GENERATED_KEYS)) {
                lenhTruyVan.setInt(1, patientId); lenhTruyVan.setInt(2, doctorId); lenhTruyVan.setInt(3, appointmentId);
                lenhTruyVan.setInt(4, facilityId); lenhTruyVan.setInt(5, departmentId); lenhTruyVan.setInt(6, roomId);
                lenhTruyVan.setInt(7, keTiepHangDoi); lenhTruyVan.setString(8, keTiepHangDoi < 10 ? "0" + keTiepHangDoi : String.valueOf(keTiepHangDoi));
                lenhTruyVan.setDate(9, Date.valueOf(today));
                // Giờ phòng khám như đăng ký trực tiếp; máy chủ SQL có thể chạy giờ UTC.
                lenhTruyVan.setTimestamp(10, Timestamp.valueOf(gioTiepNhan));
                lenhTruyVan.setString(11, (reason == null || reason.isBlank()) ? "Tiếp đón từ lịch hẹn #" + appointmentId : reason);
                lenhTruyVan.setInt(12, serviceId); lenhTruyVan.setInt(13, empId);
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
            lapHoaDonPhiKham(ketNoi, maLuotKham2, patientId, facilityId, empId, gioTiepNhan);
            ketNoi.commit();
            return new TiepDon(maLuotKham2, keTiepHangDoi);
        }
    }

    /** Hóa đơn phí khám như đăng ký trực tiếp; thiếu nó thì không chỉ định cận lâm sàng hay kê đơn được. Lượt từ lịch hẹn là thu phí. */
    private static void lapHoaDonPhiKham(Connection c, int luotKham, int benhNhan, int coSo, int nguoiTao,
                                         java.time.LocalDateTime luc) throws SQLException {
        int hoaDon;
        try (PreparedStatement q = c.prepareStatement("""
                INSERT dbo.HoaDon (soHoaDon, maLuotKham, maBenhNhan, maCoSo, ngayLap, tongTien, soTienBenhNhanChiTra, trangThai, ghiChu, createdBy)
                OUTPUT INSERTED.id
                SELECT ?, g.maLuotKham, ?, ?, ?, g.donGia, g.donGia, CASE WHEN g.donGia > 0 THEN 'CHO_THANH_TOAN' ELSE 'DA_THANH_TOAN' END,
                       N'Phí dịch vụ khám đã chốt lúc tiếp nhận lịch hẹn; chưa ghi nhận thu tiền.', ?
                FROM dbo.DangKyKhamGia g WHERE g.maLuotKham = ?
                """)) {
            q.setString(1, "DK" + luc.format(java.time.format.DateTimeFormatter.ofPattern("yyMMdd")) + String.format("%08d", luotKham));
            q.setInt(2, benhNhan); q.setInt(3, coSo); q.setTimestamp(4, Timestamp.valueOf(luc));
            q.setInt(5, nguoiTao); q.setInt(6, luotKham);
            try (ResultSet r = q.executeQuery()) {
                if (!r.next()) throw new SQLException("Không lập được hóa đơn phí khám.");
                hoaDon = r.getInt(1);
            }
        }
        try (PreparedStatement q = c.prepareStatement("""
                INSERT dbo.ChiTietHoaDon (maHoaDon, loaiDoiTuong, maDoiTuong, moTa, soLuong, donGia, doiTuongThanhToan, soTienBenhNhan, createdBy)
                SELECT ?, 'DICH_VU_KHAM', g.maDichVu, g.tenDichVu, 1, g.donGia, N'THU_PHI', g.donGia, ?
                FROM dbo.DangKyKhamGia g WHERE g.maLuotKham = ?
                """)) {
            q.setInt(1, hoaDon); q.setInt(2, nguoiTao); q.setInt(3, luotKham);
            q.executeUpdate();
        }
        try (PreparedStatement q = c.prepareStatement("""
                INSERT dbo.CongNoBenhNhan (maHoaDon, maBenhNhan, soTienNo, hanThanhToan, trangThai, createdBy)
                SELECT id, maBenhNhan, soTienBenhNhanChiTra, ?, 'DANG_NO', ? FROM dbo.HoaDon WHERE id = ? AND soTienBenhNhanChiTra > 0
                """)) {
            q.setDate(1, Date.valueOf(luc.toLocalDate().plusDays(30))); q.setInt(2, nguoiTao); q.setInt(3, hoaDon);
            q.executeUpdate();
        }
    }

    private static void checkPhongConHoatDong(Connection connection, int roomId, int departmentId, int facilityId)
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

    private static void checkBacSiConHoatDong(Connection connection, int facilityId, int doctorId) throws SQLException {
        try (PreparedStatement lenhTruyVan = connection.prepareStatement("SELECT 1 " + HOAT_DONG_CAC_BAC_SI + " AND nv.id = ?")) {
            lenhTruyVan.setInt(1, facilityId);
            lenhTruyVan.setInt(2, doctorId);
            try (ResultSet ketQua = lenhTruyVan.executeQuery()) {
                if (!ketQua.next()) throw new IllegalStateException("Bác sĩ không hoạt động tại cơ sở đang làm việc.");
            }
        }
    }

    public record BacSi(int id, String code, String name) {}

    public static List<BacSi> getDanhSachBacSi(int facilityId) throws SQLException {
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
