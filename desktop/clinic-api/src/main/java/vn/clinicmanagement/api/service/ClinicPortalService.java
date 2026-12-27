package vn.clinicmanagement.api.service;

import vn.clinicmanagement.api.model.ApiModels.*;
import vn.clinicmanagement.api.security.PasswordHasher;
import vn.clinicmanagement.api.security.TokenService;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;

import java.sql.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Pattern;

/**
 * Dịch vụ nghiệp vụ cổng bệnh nhân (đặt lịch, tra cứu, hủy lịch, đăng ký/đăng nhập tài khoản)
 * kết nối trực tiếp vào SQL Server chung với Clinic Desktop.
 */
public final class ClinicPortalService {
    private static final ZoneId CLINIC_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final Pattern VN_PHONE = Pattern.compile("^0[35789]\\d{8}$");
    private static final List<String> SHIFTS = List.of(
            "07:30", "08:00", "08:30", "09:00", "09:30", "10:00", "10:30", "11:00",
            "13:30", "14:00", "14:30", "15:00", "15:30", "16:00", "16:30"
    );

    private final int facilityId;
    private final PasswordHasher passwordHasher;
    private final TokenService tokenService;

    /** Khởi tạo dịch vụ cho một cơ sở phòng khám cụ thể và các thành phần hỗ trợ xác thực. */
    public ClinicPortalService(int facilityId, PasswordHasher passwordHasher, TokenService tokenService) {
        this.facilityId = facilityId;
        this.passwordHasher = passwordHasher;
        this.tokenService = tokenService;
    }

    /** Ngoại lệ nghiệp vụ kèm mã HTTP và mã lỗi để controller xử lý phản hồi. */
    public static final class ApiException extends RuntimeException {
        private final int status;
        private final String code;

        /** Tạo ngoại lệ với mã HTTP, mã lỗi nghiệp vụ và thông điệp tiếng Việt. */
        public ApiException(int status, String code, String message) {
            super(message);
            this.status = status;
            this.code = code;
        }

        /** Trả về mã trạng thái HTTP. */
        public int status() { return status; }
        /** Trả về mã lỗi nghiệp vụ. */
        public String code() { return code; }
    }

    // ==================== CATALOG ====================

    /** Lấy danh sách khoa đang hoạt động của cơ sở, bỏ qua khoa Dược. */
    public List<DepartmentDto> getDepartments() throws SQLException {
        List<DepartmentDto> list = new ArrayList<>();
        String sql = """
                SELECT id, tenKhoa
                FROM dbo.Khoa
                WHERE maCoSo = ? AND isDeleted = 0 AND hoatDong = 1
                  AND tenKhoa NOT LIKE N'%Dược%'
                ORDER BY id
                """;
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, facilityId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new DepartmentDto(String.valueOf(rs.getInt("id")), rs.getString("tenKhoa")));
                }
            }
        }
        return list;
    }

    /** Lấy danh sách bác sĩ đang hoạt động và khoa phụ trách trong cơ sở hiện tại. */
    public List<DoctorDto> getDoctors() throws SQLException {
        List<DoctorDto> list = new ArrayList<>();
        String sql = """
                SELECT nv.id,
                       LTRIM(RTRIM(CONCAT(ISNULL(nv.ho, N''), N' ', ISNULL(nv.ten, N'')))) AS hoTen,
                       ISNULL(nv.chungChiHanhNghe, N'Đang cập nhật') AS chungChi,
                       nv.ngayVaoLam,
                       MIN(nvk.maKhoa) AS khoaId,
                       MIN(k.tenKhoa) AS tenKhoa
                FROM dbo.NhanVien nv
                JOIN dbo.NhanVienVaiTro nvt ON nvt.maNhanVien = nv.id AND nvt.isDeleted = 0
                JOIN dbo.VaiTro vt ON vt.id = nvt.maVaiTro AND vt.isDeleted = 0
                JOIN dbo.PhanQuyenCoSo pq ON pq.maNhanVien = nv.id AND pq.isDeleted = 0
                LEFT JOIN dbo.NhanVienKhoa nvk ON nvk.maNhanVien = nv.id AND nvk.isDeleted = 0
                LEFT JOIN dbo.Khoa k ON k.id = nvk.maKhoa AND k.isDeleted = 0
                WHERE nv.isDeleted = 0 AND nv.hoatDong = 1
                  AND vt.tenVaiTro = 'DOCTOR'
                  AND pq.maCoSo = ?
                GROUP BY nv.id, nv.ho, nv.ten, nv.chungChiHanhNghe, nv.ngayVaoLam
                ORDER BY nv.id
                """;
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, facilityId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int id = rs.getInt("id");
                    int khoaId = rs.getInt("khoaId");
                    if (khoaId <= 0) continue;
                    String tenKhoa = rs.getString("tenKhoa");
                    java.sql.Date start = rs.getDate("ngayVaoLam");
                    int years = 8;
                    if (start != null) {
                        years = Math.max(3, Period.between(start.toLocalDate(), LocalDate.now(CLINIC_ZONE)).getYears());
                    }
                    List<Integer> workingDays = loadDoctorWorkingWeekdays(conn, id);
                    list.add(new DoctorDto(
                            String.valueOf(id),
                            String.valueOf(khoaId),
                            rs.getString("hoTen"),
                            "BS.",
                            years,
                            rs.getString("chungChi"),
                            "Khám và tư vấn chuyên sâu " + (tenKhoa != null ? tenKhoa : "Đa khoa"),
                            workingDays
                    ));
                }
            }
        }
        return list;
    }

    /** Tạo danh sách gói khám mẫu, ánh xạ khoa phù hợp theo tên khoa thực tế. */
    public List<PackageDto> getPackages() throws SQLException {
        List<DepartmentDto> depts = getDepartments();
        String defaultDeptId = depts.isEmpty() ? "1" : depts.get(0).id();
        String nhiDeptId = depts.stream().filter(d -> d.name().toLowerCase(Locale.ROOT).contains("nhi"))
                .map(DepartmentDto::id).findFirst().orElse(defaultDeptId);
        String sanDeptId = depts.stream().filter(d -> d.name().toLowerCase(Locale.ROOT).contains("sản"))
                .map(DepartmentDto::id).findFirst().orElse(defaultDeptId);
        String clsDeptId = depts.stream().filter(d -> d.name().toLowerCase(Locale.ROOT).contains("cận lâm sàng"))
                .map(DepartmentDto::id).findFirst().orElse(defaultDeptId);

        return List.of(
                new PackageDto("G1", defaultDeptId, "Gói khám sức khỏe tổng quát tiêu chuẩn",
                        List.of("Khám Nội tổng quát", "Tổng phân tích tế bào máu", "Đường huyết, mỡ máu, chức năng gan thận", "Siêu âm bụng tổng quát"),
                        60, 1_450_000L),
                new PackageDto("G2", defaultDeptId, "Gói tầm soát tim mạch & chuyển hóa",
                        List.of("Khám Nội - Tim mạch", "Điện tâm đồ ECG", "Xét nghiệm Lipid máu toàn phần", "Đường huyết lúc đói & HbA1c"),
                        45, 1_250_000L),
                new PackageDto("G3", nhiDeptId, "Gói khám tổng quát và dinh dưỡng Nhi",
                        List.of("Khám chuyên khoa Nhi", "Đánh giá tăng trưởng & dinh dưỡng", "Xét nghiệm vi chất cơ bản", "Tư vấn lịch tiêm chủng"),
                        45, 890_000L),
                new PackageDto("G4", sanDeptId, "Gói khám Phụ sản & tầm soát định kỳ",
                        List.of("Khám chuyên khoa Phụ sản", "Siêu âm phụ khoa", "Tầm soát tế bào cổ tử cung", "Tư vấn sức khỏe sinh sản"),
                        50, 1_350_000L),
                new PackageDto("G5", clsDeptId, "Gói xét nghiệm sinh hóa & chẩn đoán hình ảnh",
                        List.of("Xét nghiệm công thức máu & sinh hóa 12 chỉ số", "Siêu âm ổ bụng tổng quát", "Chụp X-quang tim phổi thẳng"),
                        40, 1_100_000L)
        );
    }

    /** Trả về danh sách trang thiết bị tiêu biểu được hiển thị tại cổng bệnh nhân. */
    public List<EquipmentDto> getEquipment() {
        return List.of(
                new EquipmentDto("EQ1", "Hệ thống siêu âm màu 4D", 0, "Phân khu Chẩn đoán hình ảnh",
                        "Hỗ trợ siêu âm ổ bụng, tim mạch, mạch máu và sản phụ khoa với độ phân giải cao.",
                        "An toàn không bức xạ ion hóa, sử dụng gel y tế vô khuẩn dùng một lần.",
                        Map.of("Đầu dò", "Đa tần số 2-12 MHz", "Chế độ", "2D / Doppler màu / 4D"),
                        List.of(List.of("Độ nét cao", "Hỗ trợ phát hiện sớm tổn thương mô mềm"),
                                List.of("Trả kết quả nhanh", "Kết nối trực tiếp hệ thống bệnh án điện tử"))),
                new EquipmentDto("EQ2", "Máy xét nghiệm sinh hóa - huyết học tự động", 1, "Phân khu Xét nghiệm",
                        "Phân tích nhanh công thức máu, đường huyết, mỡ máu, men gan và chức năng thận.",
                        "Kiểm chuẩn nội kiểm hằng ngày, ống mẫu mã vạch riêng từng bệnh nhân.",
                        Map.of("Công suất", "400 mẫu/giờ", "Mã hóa mẫu", "Barcode tự động"),
                        List.of(List.of("Chính xác", "Giảm sai sót nhập liệu thủ công"),
                                List.of("Đồng bộ hồ sơ", "Bác sĩ xem kết quả ngay trên phần mềm phòng khám"))),
                new EquipmentDto("EQ3", "Hệ thống X-quang kỹ thuật số DR", 2, "Phân khu Chẩn đoán hình ảnh",
                        "Chụp X-quang phổi, xương khớp nhanh chóng với liều tia thấp.",
                        "Phòng chì đạt chuẩn an toàn bức xạ, áo chì bảo vệ vùng nhạy cảm.",
                        Map.of("Công nghệ", "Tấm nhận ảnh phẳng DR", "Thời gian xử lý", "< 5 giây"),
                        List.of(List.of("Liều tia thấp", "Tối ưu an toàn cho người bệnh"),
                                List.of("Ảnh kỹ thuật số", "Lưu trữ lâu dài theo mã bệnh nhân")))
        );
    }

    // ==================== SLOTS & BOOKING ====================

    /**
     * Tính các khung giờ khám khả dụng theo khoa, bác sĩ và ngày.
     * Loại trừ giờ đã qua, thời gian ngoài ca trực và khung giờ đã được đặt.
     */
    public List<SlotDto> getSlots(String departmentIdStr, String doctorIdStr, String dateStr) throws SQLException {
        int deptId = parsePositiveInt(departmentIdStr, "Chuyên khoa không hợp lệ.");
        Integer requestedDoctorId = (doctorIdStr != null && !doctorIdStr.isBlank())
                ? parsePositiveInt(doctorIdStr, "Bác sĩ không hợp lệ.")
                : null;
        LocalDate date = parseDate(dateStr, "Ngày khám không hợp lệ.");

        try (Connection conn = SqlConnection.getConnection()) {
            List<Integer> candidateDoctors = findCandidateDoctors(conn, deptId, requestedDoctorId);
            if (candidateDoctors.isEmpty()) {
                return List.of();
            }

            Map<Integer, List<LocalTime[]>> shiftWindowsByDoctor = loadEffectiveShiftWindows(conn, candidateDoctors, date);
            TreeSet<LocalTime> allCandidateTimes = new TreeSet<>();
            for (List<LocalTime[]> windows : shiftWindowsByDoctor.values()) {
                for (LocalTime[] w : windows) {
                    LocalTime t = w[0];
                    while (!t.plusMinutes(30).isAfter(w[1])) {
                        allCandidateTimes.add(t);
                        t = t.plusMinutes(30);
                    }
                }
            }
            if (allCandidateTimes.isEmpty()) {
                return List.of();
            }

            Map<Integer, List<LocalDateTime[]>> bookedByDoctor = loadBookedIntervals(conn, candidateDoctors, date);
            LocalDateTime nowClinic = LocalDateTime.now(CLINIC_ZONE);
            DateTimeFormatter fmt = DateTimeFormatter.ofPattern("HH:mm");

            List<SlotDto> slots = new ArrayList<>();
            for (LocalTime slotTime : allCandidateTimes) {
                LocalDateTime start = LocalDateTime.of(date, slotTime);
                LocalDateTime end = start.plusMinutes(30);
                boolean available = start.isAfter(nowClinic) && candidateDoctors.stream().anyMatch(docId ->
                        isWithinAnyWindow(shiftWindowsByDoctor.getOrDefault(docId, List.of()), slotTime, slotTime.plusMinutes(30))
                                && isDoctorFree(bookedByDoctor.getOrDefault(docId, List.of()), start, end));
                slots.add(new SlotDto(slotTime.format(fmt), available));
            }
            return slots;
        }
    }

    /**
     * Đặt lịch khám trong giao dịch SQL, khóa kiểm tra trùng lịch của bác sĩ
     * rồi tạo hồ sơ bệnh nhân nếu chưa tồn tại.
     */
    public AppointmentDto bookAppointment(AppointmentRequest req, Integer authenticatedPatientId) throws SQLException {
        if (req == null) throw new ApiException(400, "VALIDATION_ERROR", "Thiếu dữ liệu đặt lịch.");
        int deptId = parsePositiveInt(req.departmentId(), "Vui lòng chọn chuyên khoa.");
        Integer requestedDoctorId = (req.doctorId() != null && !req.doctorId().isBlank())
                ? parsePositiveInt(req.doctorId(), "Mã bác sĩ không hợp lệ.")
                : null;
        LocalDate date = parseDate(req.date(), "Ngày khám không hợp lệ.");
        LocalTime time = parseTime(req.time(), "Giờ khám không hợp lệ.");
        LocalDateTime start = LocalDateTime.of(date, time);
        LocalDateTime end = start.plusMinutes(30);
        if (!start.isAfter(LocalDateTime.now(CLINIC_ZONE))) {
            throw new ApiException(400, "VALIDATION_ERROR", "Khung giờ đã qua. Vui lòng chọn giờ khác.");
        }

        String fullName = requireText(req.fullName(), "Vui lòng nhập họ tên người khám.");
        String phone = normalizePhone(req.phone());
        LocalDate birthDate = parseDate(req.birthDate(), "Ngày sinh không hợp lệ.");
        String genderCode = toDbGender(req.gender());
        String reason = requireText(req.reason(), "Vui lòng nhập lý do khám.");
        String email = req.email() != null && !req.email().isBlank() ? req.email().trim() : null;

        StringBuilder fullReason = new StringBuilder(reason);
        if (req.packageId() != null && !req.packageId().isBlank()) {
            fullReason.append(" [Gói: ").append(req.packageId().trim()).append("]");
        }
        if ("BHYT".equalsIgnoreCase(req.payment()) && req.insuranceNumber() != null && !req.insuranceNumber().isBlank()) {
            fullReason.append(" [BHYT: ").append(req.insuranceNumber().trim()).append("]");
        }

        try (Connection conn = SqlConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                List<Integer> candidates = findCandidateDoctors(conn, deptId, requestedDoctorId);
                if (candidates.isEmpty()) {
                    throw new ApiException(400, "DOCTOR_NOT_FOUND", "Không tìm thấy bác sĩ khả dụng cho chuyên khoa này.");
                }

                Map<Integer, List<LocalTime[]>> shiftWindows = loadEffectiveShiftWindows(conn, candidates, date);
                List<Integer> onDutyCandidates = candidates.stream()
                        .filter(docId -> isWithinAnyWindow(shiftWindows.getOrDefault(docId, List.of()), time, time.plusMinutes(30)))
                        .toList();
                if (onDutyCandidates.isEmpty()) {
                    throw new ApiException(409, "DOCTOR_OFF_DUTY",
                            "Bác sĩ không có lịch trực trong khung giờ này. Vui lòng chọn ngày hoặc giờ khác.");
                }

                Integer chosenDoctorId = null;
                for (Integer docId : onDutyCandidates) {
                    if (countOverlapLocked(conn, docId, start, end) == 0) {
                        chosenDoctorId = docId;
                        break;
                    }
                }
                if (chosenDoctorId == null) {
                    throw new ApiException(409, "SLOT_UNAVAILABLE", "Khung giờ vừa được đặt. Hãy chọn giờ khác.");
                }

                int patientId = resolveOrCreatePatient(conn, authenticatedPatientId, fullName, phone, birthDate, genderCode, email);
                ensurePatientFacilityLink(conn, patientId);

                int appointmentId;
                String insertSql = """
                        INSERT INTO dbo.LichHen
                            (maBenhNhan, maBacSi, maCoSo, maKhoa, thoiGianBatDau, thoiGianKetThuc,
                             trangThai, lyDo, nguonDat, chiPhiGiuCho, daThanhToanGiuCho, createdAt)
                        VALUES (?, ?, ?, ?, ?, ?, 'CHO_XAC_NHAN', ?, 'WEB', 0, 0, SYSDATETIME())
                        """;
                try (PreparedStatement ps = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, patientId);
                    ps.setInt(2, chosenDoctorId);
                    ps.setInt(3, facilityId);
                    ps.setInt(4, deptId);
                    ps.setTimestamp(5, Timestamp.valueOf(start));
                    ps.setTimestamp(6, Timestamp.valueOf(end));
                    ps.setString(7, fullReason.toString());
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("Không nhận được ID lịch hẹn.");
                        appointmentId = keys.getInt(1);
                    }
                }

                conn.commit();
                return new AppointmentDto(
                        formatAppointmentCode(appointmentId),
                        "PENDING",
                        null,
                        String.valueOf(deptId),
                        String.valueOf(chosenDoctorId),
                        date.toString(),
                        req.packageId(),
                        time.format(DateTimeFormatter.ofPattern("HH:mm")),
                        req.payment() != null ? req.payment() : "Viện phí",
                        email,
                        req.international(),
                        fullName,
                        phone,
                        birthDate.toString(),
                        fromDbGender(genderCode),
                        req.insuranceNumber(),
                        reason,
                        null,
                        null
                );
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            }
        }
    }

    /** Kết quả phân trang chứa dữ liệu, tổng số bản ghi và thông tin trang. */
    public record PagedResult<T>(List<T> items, int total, int page, int pageSize, int totalPages) {}

    /**
     * Tra cứu lịch hẹn theo mã hoặc số điện thoại với phân trang.
     * Ưu tiên lọc theo mã nếu cả hai tiêu chí đều được cung cấp.
     */
    public PagedResult<AppointmentDto> lookupAppointmentsPaged(String code, String phone, int page, int pageSize) throws SQLException {
        int safePage = Math.max(1, page);
        int safeSize = Math.max(1, Math.min(100, pageSize));
        int offset = (safePage - 1) * safeSize;
        boolean hasCode = code != null && !code.isBlank();
        boolean hasPhone = phone != null && !phone.isBlank();
        if (!hasCode && !hasPhone) {
            return new PagedResult<>(List.of(), 0, safePage, safeSize, 1);
        }
        String fromWhere = """
                FROM dbo.LichHen lh
                JOIN dbo.BenhNhan bn ON bn.id = lh.maBenhNhan AND bn.isDeleted = 0
                LEFT JOIN dbo.Khoa k ON k.id = lh.maKhoa AND k.isDeleted = 0
                LEFT JOIN dbo.NhanVien nv ON nv.id = lh.maBacSi AND nv.isDeleted = 0
                WHERE lh.isDeleted = 0 AND lh.maCoSo = ?
                """;
        String selectCols = """
                SELECT lh.id, lh.maKhoa, lh.maBacSi, lh.thoiGianBatDau, lh.trangThai, lh.lyDo, lh.ghiChuHuy,
                       bn.ho, bn.ten, bn.dienThoai, bn.email, bn.ngaySinh, bn.gioiTinh,
                       ISNULL(k.tenKhoa, N'') AS departmentName,
                       LTRIM(RTRIM(CONCAT(ISNULL(nv.ho, N''), N' ', ISNULL(nv.ten, N'')))) AS doctorName
                """;
        try (Connection conn = SqlConnection.getConnection()) {
            if (hasCode) {
                Integer id = parseAppointmentCode(code);
                if (id == null) return new PagedResult<>(List.of(), 0, safePage, safeSize, 1);
                String filter = fromWhere + " AND lh.id = ?";
                int total = countAppointments(conn, "SELECT COUNT(*) " + filter, ps -> {
                    ps.setInt(1, facilityId);
                    ps.setInt(2, id);
                });
                try (PreparedStatement ps = conn.prepareStatement(
                        selectCols + filter + " ORDER BY lh.thoiGianBatDau DESC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY")) {
                    ps.setInt(1, facilityId);
                    ps.setInt(2, id);
                    ps.setInt(3, offset);
                    ps.setInt(4, safeSize);
                    List<AppointmentDto> items = mapAppointments(ps);
                    int totalPages = Math.max(1, (int) Math.ceil((double) total / safeSize));
                    return new PagedResult<>(items, total, safePage, safeSize, totalPages);
                }
            } else {
                String normalized = phone.trim();
                String filter = fromWhere + " AND bn.dienThoai = ?";
                int total = countAppointments(conn, "SELECT COUNT(*) " + filter, ps -> {
                    ps.setInt(1, facilityId);
                    ps.setString(2, normalized);
                });
                try (PreparedStatement ps = conn.prepareStatement(
                        selectCols + filter + " ORDER BY lh.thoiGianBatDau DESC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY")) {
                    ps.setInt(1, facilityId);
                    ps.setString(2, normalized);
                    ps.setInt(3, offset);
                    ps.setInt(4, safeSize);
                    List<AppointmentDto> items = mapAppointments(ps);
                    int totalPages = Math.max(1, (int) Math.ceil((double) total / safeSize));
                    return new PagedResult<>(items, total, safePage, safeSize, totalPages);
                }
            }
        }
    }

    /** Tra cứu tối đa 100 lịch hẹn theo mã hoặc số điện thoại. */
    public List<AppointmentDto> lookupAppointments(String code, String phone) throws SQLException {
        return lookupAppointmentsPaged(code, phone, 1, 100).items();
    }

    /** Hủy lịch hẹn công khai bằng mã; chỉ cho hủy khi lịch đang chờ xác nhận hoặc đã xác nhận. */
    public AppointmentDto cancelAppointment(String code, String reason) throws SQLException {
        Integer id = parseAppointmentCode(code);
        if (id == null) {
            throw new ApiException(404, "NOT_FOUND", "Không tìm thấy mã lịch hẹn.");
        }
        String cleanReason = (reason != null && !reason.isBlank()) ? reason.trim() : "Bệnh nhân hủy qua cổng trực tuyến";
        try (Connection conn = SqlConnection.getConnection()) {
            String sql = """
                    UPDATE dbo.LichHen
                    SET trangThai = 'DA_HUY', ghiChuHuy = ?, updatedAt = SYSDATETIME()
                    WHERE id = ? AND maCoSo = ? AND isDeleted = 0
                      AND trangThai IN ('CHO_XAC_NHAN', 'DA_XAC_NHAN')
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, cleanReason);
                ps.setInt(2, id);
                ps.setInt(3, facilityId);
                int updated = ps.executeUpdate();
                if (updated == 0) {
                    throw new ApiException(409, "CANNOT_CANCEL", "Lịch hẹn không tồn tại hoặc đã được tiếp nhận/hủy trước đó.");
                }
            }
        }
        List<AppointmentDto> found = lookupAppointments(formatAppointmentCode(id), null);
        if (found.isEmpty()) {
            throw new ApiException(404, "NOT_FOUND", "Không tìm thấy lịch hẹn sau khi cập nhật.");
        }
        return found.get(0);
    }

    /** Hủy lịch hẹn chỉ khi lịch thuộc về bệnh nhân đang đăng nhập. */
    public AppointmentDto cancelMyAppointment(int patientId, String code, String reason) throws SQLException {
        Integer id = parseAppointmentCode(code);
        if (id == null) throw new ApiException(404, "NOT_FOUND", "Không tìm thấy mã lịch hẹn.");
        String cleanReason = (reason != null && !reason.isBlank())
                ? reason.trim() : "Bệnh nhân hủy qua ứng dụng";
        try (Connection conn = SqlConnection.getConnection()) {
            String sql = """
                    UPDATE dbo.LichHen
                    SET trangThai = 'DA_HUY', ghiChuHuy = ?, updatedAt = SYSDATETIME(), version = version + 1
                    WHERE id = ? AND maCoSo = ? AND maBenhNhan = ? AND isDeleted = 0
                      AND trangThai IN ('CHO_XAC_NHAN', 'DA_XAC_NHAN')
                    """;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, cleanReason);
                ps.setInt(2, id);
                ps.setInt(3, facilityId);
                ps.setInt(4, patientId);
                if (ps.executeUpdate() == 0) {
                    throw new ApiException(409, "CANNOT_CANCEL", "Lịch hẹn không tồn tại hoặc không thể hủy.");
                }
            }
            String select = """
                    SELECT lh.id, lh.maKhoa, lh.maBacSi, lh.thoiGianBatDau, lh.trangThai, lh.lyDo, lh.ghiChuHuy,
                           bn.ho, bn.ten, bn.dienThoai, bn.email, bn.ngaySinh, bn.gioiTinh,
                           ISNULL(k.tenKhoa, N'') AS departmentName,
                           LTRIM(RTRIM(CONCAT(ISNULL(nv.ho, N''), N' ', ISNULL(nv.ten, N'')))) AS doctorName
                    FROM dbo.LichHen lh
                    JOIN dbo.BenhNhan bn ON bn.id = lh.maBenhNhan AND bn.isDeleted = 0
                    LEFT JOIN dbo.Khoa k ON k.id = lh.maKhoa AND k.isDeleted = 0
                    LEFT JOIN dbo.NhanVien nv ON nv.id = lh.maBacSi AND nv.isDeleted = 0
                    WHERE lh.id = ? AND lh.maCoSo = ? AND lh.maBenhNhan = ? AND lh.isDeleted = 0
                    """;
            try (PreparedStatement ps = conn.prepareStatement(select)) {
                ps.setInt(1, id);
                ps.setInt(2, facilityId);
                ps.setInt(3, patientId);
                List<AppointmentDto> items = mapAppointments(ps);
                if (items.isEmpty()) throw new ApiException(404, "NOT_FOUND", "Không tìm thấy lịch hẹn.");
                return items.get(0);
            }
        }
    }

    // ==================== PATIENT AUTH ====================

    /**
     * Đăng ký tài khoản cổng bệnh nhân bằng số điện thoại.
     * Tái sử dụng hồ sơ bệnh nhân cũ nếu đã có số điện thoại, hoặc tạo hồ sơ mới.
     */
    public AuthResponse register(RegisterRequest req) throws SQLException {
        if (req == null) throw new ApiException(400, "VALIDATION_ERROR", "Thiếu thông tin đăng ký.");
        String fullName = requireText(req.fullName(), "Vui lòng nhập họ và tên.");
        String phone = normalizePhone(req.phone());
        if (req.password() == null || req.password().length() < 6) {
            throw new ApiException(400, "VALIDATION_ERROR", "Mật khẩu cần tối thiểu 6 ký tự.");
        }
        LocalDate birthDate = parseDate(req.birthDate(), "Ngày sinh không hợp lệ.");
        String genderCode = toDbGender(req.gender());
        String email = (req.email() != null && !req.email().isBlank()) ? req.email().trim() : null;
        String hash = passwordHasher.hash(req.password());

        try (Connection conn = SqlConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                // Kiểm tra đã có tài khoản với SĐT này chưa
                Integer existingId = null;
                String existingHash = null;
                String existingCode = null;
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT TOP 1 id, maBenhNhanFormat, passwordHash FROM dbo.BenhNhan WHERE (username = ? OR dienThoai = ?) AND isDeleted = 0 ORDER BY id")) {
                    ps.setString(1, phone);
                    ps.setString(2, phone);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            existingId = rs.getInt("id");
                            existingCode = rs.getString("maBenhNhanFormat");
                            existingHash = rs.getString("passwordHash");
                        }
                    }
                }
                if (existingId != null && existingHash != null && !existingHash.isBlank()) {
                    throw new ApiException(409, "ACCOUNT_EXISTS", "Số điện thoại này đã được đăng ký tài khoản. Vui lòng đăng nhập.");
                }

                String[] split = splitName(fullName);
                int patientId;
                String patientCode;
                if (existingId != null) {
                    // Liên kết tài khoản web với hồ sơ bệnh nhân đã có tại phòng khám
                    patientId = existingId;
                    patientCode = existingCode != null ? existingCode : ("BN-" + patientId);
                    try (PreparedStatement ps = conn.prepareStatement("""
                            UPDATE dbo.BenhNhan
                            SET username = ?, passwordHash = ?,
                                ho = CASE WHEN ho IS NULL OR LTRIM(RTRIM(ho)) = '' THEN ? ELSE ho END,
                                ten = CASE WHEN ten IS NULL OR LTRIM(RTRIM(ten)) = '' THEN ? ELSE ten END,
                                email = COALESCE(NULLIF(?, ''), email),
                                updatedAt = SYSDATETIME()
                            WHERE id = ?
                            """)) {
                        ps.setString(1, phone);
                        ps.setString(2, hash);
                        ps.setString(3, split[0]);
                        ps.setString(4, split[1]);
                        ps.setString(5, email);
                        ps.setInt(6, patientId);
                        ps.executeUpdate();
                    }
                } else {
                    patientCode = generatePatientCode();
                    try (PreparedStatement ps = conn.prepareStatement("""
                            INSERT INTO dbo.BenhNhan
                                (maBenhNhanFormat, ho, ten, ngaySinh, gioiTinh, dienThoai, email, username, passwordHash, createdAt)
                            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, SYSDATETIME())
                            """, Statement.RETURN_GENERATED_KEYS)) {
                        ps.setString(1, patientCode);
                        ps.setString(2, split[0]);
                        ps.setString(3, split[1]);
                        ps.setDate(4, java.sql.Date.valueOf(birthDate));
                        ps.setString(5, genderCode);
                        ps.setString(6, phone);
                        ps.setString(7, email);
                        ps.setString(8, phone);
                        ps.setString(9, hash);
                        ps.executeUpdate();
                        try (ResultSet keys = ps.getGeneratedKeys()) {
                            if (!keys.next()) throw new SQLException("Không tạo được hồ sơ bệnh nhân.");
                            patientId = keys.getInt(1);
                        }
                    }
                }

                ensurePatientFacilityLink(conn, patientId);
                conn.commit();

                PatientProfileDto profile = getProfile(patientId);
                String token = tokenService.issue(patientId, phone);
                return new AuthResponse(token, profile);
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            }
        }
    }

    /** Kiểm tra số điện thoại và mật khẩu, sau đó phát token đăng nhập cho bệnh nhân. */
    public AuthResponse login(LoginRequest req) throws SQLException {
        if (req == null || req.phone() == null || req.phone().isBlank() || req.password() == null || req.password().isEmpty()) {
            throw new ApiException(400, "VALIDATION_ERROR", "Vui lòng nhập số điện thoại và mật khẩu.");
        }
        String phone = req.phone().trim();
        String sql = """
                SELECT TOP 1 id, maBenhNhanFormat, ho, ten, dienThoai, email, ngaySinh, gioiTinh, passwordHash
                FROM dbo.BenhNhan
                WHERE (username = ? OR dienThoai = ?) AND passwordHash IS NOT NULL AND isDeleted = 0
                ORDER BY id
                """;
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, phone);
            ps.setString(2, phone);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new ApiException(401, "INVALID_CREDENTIALS", "Số điện thoại hoặc mật khẩu không đúng.");
                }
                String hash = rs.getString("passwordHash");
                if (!passwordHasher.verify(req.password(), hash)) {
                    throw new ApiException(401, "INVALID_CREDENTIALS", "Số điện thoại hoặc mật khẩu không đúng.");
                }
                PatientProfileDto profile = mapProfile(rs);
                String token = tokenService.issue(profile.id(), profile.phone());
                return new AuthResponse(token, profile);
            }
        }
    }

    /** Lấy hồ sơ bệnh nhân theo mã định danh tài khoản đã xác thực. */
    public PatientProfileDto getProfile(int patientId) throws SQLException {
        String sql = """
                SELECT id, maBenhNhanFormat, ho, ten, dienThoai, email, ngaySinh, gioiTinh
                FROM dbo.BenhNhan
                WHERE id = ? AND isDeleted = 0
                """;
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, patientId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new ApiException(404, "NOT_FOUND", "Không tìm thấy hồ sơ bệnh nhân.");
                }
                return mapProfile(rs);
            }
        }
    }

    /** Cập nhật họ tên, email, ngày sinh và giới tính của hồ sơ bệnh nhân. */
    public PatientProfileDto updateProfile(int patientId, ProfileUpdateRequest req) throws SQLException {
        if (req == null) throw new ApiException(400, "VALIDATION_ERROR", "Thiếu thông tin hồ sơ.");
        String fullName = requireText(req.fullName(), "Vui lòng nhập họ và tên.");
        if (fullName.length() > 200) throw new ApiException(400, "VALIDATION_ERROR", "Họ tên quá dài.");
        String[] split = splitName(fullName);
        String email = req.email() != null && !req.email().isBlank() ? req.email().trim() : null;
        if (email != null && email.length() > 100) {
            throw new ApiException(400, "VALIDATION_ERROR", "Email tối đa 100 ký tự.");
        }
        LocalDate birthDate = parseDate(req.birthDate(), "Ngày sinh không hợp lệ.");
        String genderCode = toDbGender(req.gender());
        String sql = """
                UPDATE dbo.BenhNhan
                SET ho = ?, ten = ?, email = ?, ngaySinh = ?, gioiTinh = ?,
                    updatedAt = SYSDATETIME(), version = version + 1
                WHERE id = ? AND isDeleted = 0
                """;
        try (Connection conn = SqlConnection.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, split[0]);
            ps.setString(2, split[1]);
            ps.setString(3, email);
            ps.setDate(4, java.sql.Date.valueOf(birthDate));
            ps.setString(5, genderCode);
            ps.setInt(6, patientId);
            if (ps.executeUpdate() == 0) throw new ApiException(404, "NOT_FOUND", "Không tìm thấy hồ sơ bệnh nhân.");
        }
        return getProfile(patientId);
    }

    /** Lấy danh sách lịch hẹn của bệnh nhân theo trang. */
    public PagedResult<AppointmentDto> getMyAppointmentsPaged(int patientId, int page, int pageSize) throws SQLException {
        int safePage = Math.max(1, page);
        int safeSize = Math.max(1, Math.min(100, pageSize));
        int offset = (safePage - 1) * safeSize;
        String filter = """
                FROM dbo.LichHen lh
                JOIN dbo.BenhNhan bn ON bn.id = lh.maBenhNhan AND bn.isDeleted = 0
                LEFT JOIN dbo.Khoa k ON k.id = lh.maKhoa AND k.isDeleted = 0
                LEFT JOIN dbo.NhanVien nv ON nv.id = lh.maBacSi AND nv.isDeleted = 0
                WHERE lh.isDeleted = 0 AND lh.maCoSo = ? AND lh.maBenhNhan = ?
                """;
        String sql = """
                SELECT lh.id, lh.maKhoa, lh.maBacSi, lh.thoiGianBatDau, lh.trangThai, lh.lyDo, lh.ghiChuHuy,
                       bn.ho, bn.ten, bn.dienThoai, bn.email, bn.ngaySinh, bn.gioiTinh,
                       ISNULL(k.tenKhoa, N'') AS departmentName,
                       LTRIM(RTRIM(CONCAT(ISNULL(nv.ho, N''), N' ', ISNULL(nv.ten, N'')))) AS doctorName
                """ + filter + " ORDER BY lh.thoiGianBatDau DESC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY";
        try (Connection conn = SqlConnection.getConnection()) {
            int total = countAppointments(conn, "SELECT COUNT(*) " + filter, ps -> {
                ps.setInt(1, facilityId);
                ps.setInt(2, patientId);
            });
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, facilityId);
                ps.setInt(2, patientId);
                ps.setInt(3, offset);
                ps.setInt(4, safeSize);
                List<AppointmentDto> items = mapAppointments(ps);
                int totalPages = Math.max(1, (int) Math.ceil((double) total / safeSize));
                return new PagedResult<>(items, total, safePage, safeSize, totalPages);
            }
        }
    }

    /** Lấy tối đa 100 lịch hẹn gần đây của bệnh nhân. */
    public List<AppointmentDto> getMyAppointments(int patientId) throws SQLException {
        return getMyAppointmentsPaged(patientId, 1, 100).items();
    }

    /** Lấy danh sách lượt khám của bệnh nhân theo trang. */
    public PagedResult<VisitSummaryDto> getMyVisitsPaged(int patientId, int page, int pageSize) throws SQLException {
        int safePage = Math.max(1, page);
        int safeSize = Math.max(1, Math.min(100, pageSize));
        int offset = (safePage - 1) * safeSize;
        String filter = "FROM dbo.LuotKham lk WHERE lk.isDeleted = 0 AND lk.maCoSo = ? "
                + "AND lk.maBenhNhan = ? AND ISNULL(lk.trangThai, '') <> 'DA_HUY'";
        String sql = """
                SELECT lk.id, CONCAT('LK-', lk.id) AS code,
                       CONVERT(VARCHAR(10), lk.ngayKham, 23) AS visitDate,
                       ISNULL(k.tenKhoa, N'') AS department,
                       LTRIM(RTRIM(CONCAT(ISNULL(nv.ho, N''), N' ', ISNULL(nv.ten, N'')))) AS doctor,
                       ISNULL(lk.loaiDangKyKham, N'Khám bệnh') AS visitType,
                       ISNULL(lk.trangThai, '') AS status,
                       CAST(CASE WHEN lk.maLichHen IS NULL THEN 0 ELSE 1 END AS BIT) AS appointmentLinked,
                       ISNULL((SELECT TOP 1 cd.chanDoanText
                               FROM dbo.ChanDoan cd
                               WHERE cd.maLuotKham = lk.id AND cd.isDeleted = 0
                               ORDER BY cd.laChinh DESC, cd.id DESC), N'') AS diagnosis
                FROM dbo.LuotKham lk
                LEFT JOIN dbo.Khoa k ON k.id = lk.maKhoa AND k.isDeleted = 0
                LEFT JOIN dbo.NhanVien nv ON nv.id = lk.maBacSi AND nv.isDeleted = 0
                WHERE lk.isDeleted = 0 AND lk.maCoSo = ?
                  AND lk.maBenhNhan = ? AND ISNULL(lk.trangThai, '') <> 'DA_HUY'
                ORDER BY lk.ngayKham DESC, lk.thoiGianTiepNhan DESC, lk.id DESC
                OFFSET ? ROWS FETCH NEXT ? ROWS ONLY
                """;
        try (Connection conn = SqlConnection.getConnection()) {
            int total = countAppointments(conn, "SELECT COUNT(*) " + filter, ps -> {
                ps.setInt(1, facilityId);
                ps.setInt(2, patientId);
            });
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, facilityId);
                ps.setInt(2, patientId);
                ps.setInt(3, offset);
                ps.setInt(4, safeSize);
                List<VisitSummaryDto> items = new ArrayList<>();
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        items.add(new VisitSummaryDto(
                                rs.getInt("id"), rs.getString("code"), rs.getString("visitDate"),
                                rs.getString("department"), rs.getString("doctor"), rs.getString("visitType"),
                                rs.getString("status"), rs.getBoolean("appointmentLinked"), rs.getString("diagnosis")));
                    }
                }
                int totalPages = Math.max(1, (int) Math.ceil((double) total / safeSize));
                return new PagedResult<>(items, total, safePage, safeSize, totalPages);
            }
        }
    }

    /**
     * Lấy chi tiết một lượt khám thuộc bệnh nhân đang đăng nhập.
     * Nội dung lâm sàng được hiển thị đầy đủ sau khi hồ sơ EMR được khóa/xác nhận.
     */
    public VisitDetailDto getMyVisitDetail(int patientId, int visitId) throws SQLException {
        String sql = """
                SELECT lk.id, CONCAT('LK-', lk.id) AS code,
                       CONVERT(VARCHAR(10), lk.ngayKham, 23) AS visitDate,
                       ISNULL(k.tenKhoa, N'') AS department,
                       LTRIM(RTRIM(CONCAT(ISNULL(nv.ho, N''), N' ', ISNULL(nv.ten, N'')))) AS doctor,
                       ISNULL(lk.loaiDangKyKham, N'Khám bệnh') AS visitType,
                       ISNULL(lk.trangThai, '') AS status,
                       CAST(CASE WHEN lk.maLichHen IS NULL THEN 0 ELSE 1 END AS BIT) AS appointmentLinked,
                       ISNULL((SELECT TOP 1 cd.chanDoanText FROM dbo.ChanDoan cd
                               WHERE cd.maLuotKham = lk.id AND cd.isDeleted = 0
                               ORDER BY cd.laChinh DESC, cd.id DESC), N'') AS diagnosis,
                       ISNULL(lk.lyDoKham, N'') AS reason,
                       ISNULL(lk.tomTatBenhAn, N'') AS clinicalSummary,
                       ISNULL(lk.huongDieuTri, N'') AS treatmentAdvice,
                       ISNULL(lk.loiDanBacSi, N'') AS doctorInstructions,
                       CONVERT(VARCHAR(10), lk.ngayHenTaiKham, 23) AS followUpDate,
                       lk.emrLocked
                FROM dbo.LuotKham lk
                LEFT JOIN dbo.Khoa k ON k.id = lk.maKhoa AND k.isDeleted = 0
                LEFT JOIN dbo.NhanVien nv ON nv.id = lk.maBacSi AND nv.isDeleted = 0
                WHERE lk.id = ? AND lk.maBenhNhan = ? AND lk.maCoSo = ?
                  AND lk.isDeleted = 0 AND ISNULL(lk.trangThai, '') <> 'DA_HUY'
                """;
        VisitSummaryDto summary;
        String reason;
        String clinicalSummary;
        String treatmentAdvice;
        String doctorInstructions;
        String followUpDate;
        boolean released;
        try (Connection conn = SqlConnection.getConnection(); PreparedStatement visitStatement = conn.prepareStatement(sql)) {
            visitStatement.setInt(1, visitId);
            visitStatement.setInt(2, patientId);
            visitStatement.setInt(3, facilityId);
            try (ResultSet rs = visitStatement.executeQuery()) {
                if (!rs.next()) throw new ApiException(404, "NOT_FOUND", "Không tìm thấy lượt khám.");
                summary = new VisitSummaryDto(rs.getInt("id"), rs.getString("code"), rs.getString("visitDate"),
                        rs.getString("department"), rs.getString("doctor"), rs.getString("visitType"),
                        rs.getString("status"), rs.getBoolean("appointmentLinked"), rs.getString("diagnosis"));
                reason = rs.getString("reason");
                clinicalSummary = rs.getString("clinicalSummary");
                treatmentAdvice = rs.getString("treatmentAdvice");
                doctorInstructions = rs.getString("doctorInstructions");
                followUpDate = rs.getString("followUpDate");
                released = rs.getBoolean("emrLocked");
            }
            if (!released) {
                return new VisitDetailDto(summary, reason, "", "", "", null, false,
                        List.of(), List.of(), List.of());
            }

            List<DiagnosisDto> diagnoses = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement("""
                    SELECT chanDoanText, laChinh FROM dbo.ChanDoan
                    WHERE maLuotKham = ? AND isDeleted = 0 ORDER BY laChinh DESC, id
                    """)) {
                ps.setInt(1, visitId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) diagnoses.add(new DiagnosisDto(rs.getString("chanDoanText"), rs.getBoolean("laChinh")));
                }
            }

            List<PrescriptionItemDto> prescriptions = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement("""
                    SELECT dt.ngayKe, dt.loiDanDonThuoc, i.tenItem, i.hamLuong,
                           ct.lieuDung, ct.tanSuat, ct.soNgay, ct.duongDung
                    FROM dbo.DonThuoc dt
                    JOIN dbo.ChiTietDonThuoc ct ON ct.maDonThuoc = dt.id AND ct.isDeleted = 0
                    JOIN dbo.Item i ON i.id = ct.maItem AND i.isDeleted = 0
                    WHERE dt.maLuotKham = ? AND dt.isDeleted = 0
                      AND dt.trangThai IN ('DA_DUYET', 'DA_XUAT_HET')
                    ORDER BY dt.ngayKe, ct.id
                    """)) {
                ps.setInt(1, visitId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Timestamp prescribedAt = rs.getTimestamp("ngayKe");
                        int count = rs.getInt("soNgay");
                        Integer daysValue = rs.wasNull() ? null : count;
                        prescriptions.add(new PrescriptionItemDto(
                                prescribedAt == null ? "" : prescribedAt.toLocalDateTime().toLocalDate().toString(),
                                rs.getString("loiDanDonThuoc"), rs.getString("tenItem"), rs.getString("hamLuong"),
                                rs.getString("lieuDung"), rs.getString("tanSuat"), daysValue, rs.getString("duongDung")));
                    }
                }
            }

            Map<Integer, ServiceResultDto> results = new LinkedHashMap<>();
            try (PreparedStatement ps = conn.prepareStatement("""
                    SELECT cd.id, dv.tenDichVu, cd.trangThai, cd.ketLuan, kq.tenChiSo, kq.giaTri,
                           kq.donViDo, kq.khoangThamChieu, kq.danhGia
                    FROM dbo.ChiDinhDichVu cd
                    JOIN dbo.DanhMucDichVu dv ON dv.id = cd.maDichVu AND dv.isDeleted = 0
                    LEFT JOIN dbo.ChiTietKetQuaXetNghiem kq ON kq.maChiDinhDichVu = cd.id AND kq.isDeleted = 0
                    WHERE cd.maLuotKham = ? AND cd.isDeleted = 0 AND cd.thoiGianTraKetQua IS NOT NULL
                    ORDER BY cd.thoiGianTraKetQua DESC, cd.id, kq.id
                    """)) {
                ps.setInt(1, visitId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        int orderId = rs.getInt("id");
                        ServiceResultDto current = results.get(orderId);
                        List<LabIndicatorDto> indicators = current == null ? new ArrayList<>() : new ArrayList<>(current.indicators());
                        String indicatorName = rs.getString("tenChiSo");
                        if (indicatorName != null) indicators.add(new LabIndicatorDto(indicatorName, rs.getString("giaTri"),
                                rs.getString("donViDo"), rs.getString("khoangThamChieu"), rs.getString("danhGia")));
                        results.put(orderId, new ServiceResultDto(rs.getString("tenDichVu"), rs.getString("trangThai"),
                                rs.getString("ketLuan"), indicators));
                    }
                }
            }
            return new VisitDetailDto(summary, reason, clinicalSummary, treatmentAdvice, doctorInstructions,
                    followUpDate, true, diagnoses, prescriptions, new ArrayList<>(results.values()));
        }
    }

    @FunctionalInterface
    private interface SqlSetter {
        /** Gắn các tham số vào câu truy vấn PreparedStatement. */
        void bind(PreparedStatement ps) throws SQLException;
    }

    /** Đếm tổng số bản ghi theo câu truy vấn SQL và gắn tham số bằng SqlSetter. */
    private int countAppointments(Connection conn, String sql, SqlSetter setter) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            setter.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    // ==================== HELPERS ====================

    /** Tìm các bác sĩ đang hoạt động thuộc khoa và cơ sở, có thể lọc theo bác sĩ được chọn. */
    private List<Integer> findCandidateDoctors(Connection conn, int deptId, Integer requestedDoctorId) throws SQLException {
        List<Integer> ids = new ArrayList<>();
        String sql = """
                SELECT DISTINCT nv.id
                FROM dbo.NhanVien nv
                JOIN dbo.NhanVienVaiTro nvt ON nvt.maNhanVien = nv.id AND nvt.isDeleted = 0
                JOIN dbo.VaiTro vt ON vt.id = nvt.maVaiTro AND vt.isDeleted = 0
                JOIN dbo.PhanQuyenCoSo pq ON pq.maNhanVien = nv.id AND pq.isDeleted = 0
                JOIN dbo.NhanVienKhoa nvk ON nvk.maNhanVien = nv.id AND nvk.isDeleted = 0
                WHERE nv.isDeleted = 0 AND nv.hoatDong = 1
                  AND vt.tenVaiTro = 'DOCTOR'
                  AND pq.maCoSo = ?
                  AND nvk.maKhoa = ?
                """ + (requestedDoctorId != null ? " AND nv.id = ?" : "") + " ORDER BY nv.id";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, facilityId);
            ps.setInt(2, deptId);
            if (requestedDoctorId != null) ps.setInt(3, requestedDoctorId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) ids.add(rs.getInt(1));
            }
        }
        return ids;
    }

    /** Tải các khoảng thời gian đã được đặt của bác sĩ trong một ngày. */
    private Map<Integer, List<LocalDateTime[]>> loadBookedIntervals(Connection conn, List<Integer> doctorIds, LocalDate date) throws SQLException {
        Map<Integer, List<LocalDateTime[]>> map = new HashMap<>();
        String placeholders = String.join(",", Collections.nCopies(doctorIds.size(), "?"));
        String sql = "SELECT maBacSi, thoiGianBatDau, thoiGianKetThuc FROM dbo.LichHen "
                + "WHERE maCoSo = ? AND isDeleted = 0 AND trangThai <> 'DA_HUY' "
                + "AND thoiGianBatDau >= ? AND thoiGianBatDau < ? "
                + "AND maBacSi IN (" + placeholders + ")";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, facilityId);
            ps.setTimestamp(2, Timestamp.valueOf(date.atStartOfDay()));
            ps.setTimestamp(3, Timestamp.valueOf(date.plusDays(1).atStartOfDay()));
            for (int i = 0; i < doctorIds.size(); i++) {
                ps.setInt(4 + i, doctorIds.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int docId = rs.getInt("maBacSi");
                    LocalDateTime s = rs.getTimestamp("thoiGianBatDau").toLocalDateTime();
                    LocalDateTime e = rs.getTimestamp("thoiGianKetThuc").toLocalDateTime();
                    map.computeIfAbsent(docId, k -> new ArrayList<>()).add(new LocalDateTime[]{s, e});
                }
            }
        }
        return map;
    }

    /** Kiểm tra khoảng thời gian cần đặt có trùng với lịch hẹn đã tồn tại hay không. */
    private boolean isDoctorFree(List<LocalDateTime[]> intervals, LocalDateTime start, LocalDateTime end) {
        for (LocalDateTime[] iv : intervals) {
            if (iv[0].isBefore(end) && iv[1].isAfter(start)) return false;
        }
        return true;
    }

    /** Lấy danh sách thứ làm việc thực tế (0=CN..6=T7) từ bảng LichLamViec trong 60 ngày tới; nếu chưa xếp ca thì mặc định T2-T7. */
    private List<Integer> loadDoctorWorkingWeekdays(Connection conn, int doctorId) {
        LocalDate from = LocalDate.now(CLINIC_ZONE);
        LocalDate to = from.plusDays(60);
        String sql = """
                SELECT DISTINCT llv.ngayLamViec
                FROM dbo.LichLamViec llv
                JOIN dbo.CaTruc ct ON ct.id = llv.maCaTruc AND ct.isDeleted = 0 AND ct.hoatDong = 1
                WHERE llv.maNhanVien = ? AND llv.maCoSo = ? AND llv.isDeleted = 0
                  AND ISNULL(llv.trangThai, '') NOT IN ('HUY', 'DA_HUY', 'NGHI_PHEP')
                  AND llv.ngayLamViec BETWEEN ? AND ?
                """;
        TreeSet<Integer> jsWeekdays = new TreeSet<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, doctorId);
            ps.setInt(2, facilityId);
            ps.setDate(3, java.sql.Date.valueOf(from));
            ps.setDate(4, java.sql.Date.valueOf(to));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    java.sql.Date d = rs.getDate(1);
                    if (d != null) {
                        int isoDow = d.toLocalDate().getDayOfWeek().getValue(); // 1=Mon..7=Sun
                        jsWeekdays.add(isoDow == 7 ? 0 : isoDow);
                    }
                }
            }
        } catch (SQLException ignored) {
            return List.of(1, 2, 3, 4, 5, 6);
        }
        return jsWeekdays.isEmpty() ? List.of(1, 2, 3, 4, 5, 6) : new ArrayList<>(jsWeekdays);
    }

    /**
     * Lấy khung giờ ca trực thực tế [gioBatDau, gioKetThuc] cho từng bác sĩ trong ngày.
     * - Nếu bác sĩ đã được xếp ca trong LichLamViec: chỉ lấy đúng các ca trực của ngày đó (không có ca -> trống).
     * - Nếu bác sĩ chưa có bất kỳ lịch trực tương lai nào trong LichLamViec: dùng giờ hành chính T2-T7 (07:30-11:30, 13:30-17:00).
     * - Loại trừ bác sĩ đang có đơn nghỉ phép đã duyệt trong bảng NghiPhep (nếu bảng tồn tại).
     */
    private Map<Integer, List<LocalTime[]>> loadEffectiveShiftWindows(
            Connection conn, List<Integer> doctorIds, LocalDate date) throws SQLException {
        Map<Integer, List<LocalTime[]>> result = new HashMap<>();
        Set<Integer> onLeave = loadDoctorsOnLeave(conn, doctorIds, date);
        Set<Integer> rosteredDoctors = loadDoctorsWithAnyUpcomingRoster(conn, doctorIds, LocalDate.now(CLINIC_ZONE));

        String placeholders = String.join(",", Collections.nCopies(doctorIds.size(), "?"));
        String sql = """
                SELECT llv.maNhanVien, ct.gioBatDau, ct.gioKetThuc
                FROM dbo.LichLamViec llv
                JOIN dbo.CaTruc ct ON ct.id = llv.maCaTruc AND ct.isDeleted = 0 AND ct.hoatDong = 1
                WHERE llv.maCoSo = ? AND llv.isDeleted = 0 AND llv.ngayLamViec = ?
                  AND ISNULL(llv.trangThai, '') NOT IN ('HUY', 'DA_HUY', 'NGHI_PHEP')
                  AND llv.maNhanVien IN (""" + placeholders + ") ORDER BY ct.gioBatDau";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, facilityId);
            ps.setDate(2, java.sql.Date.valueOf(date));
            for (int i = 0; i < doctorIds.size(); i++) ps.setInt(3 + i, doctorIds.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int docId = rs.getInt("maNhanVien");
                    if (onLeave.contains(docId)) continue;
                    Time s = rs.getTime("gioBatDau");
                    Time e = rs.getTime("gioKetThuc");
                    if (s != null && e != null && s.toLocalTime().isBefore(e.toLocalTime())) {
                        result.computeIfAbsent(docId, k -> new ArrayList<>())
                                .add(new LocalTime[]{s.toLocalTime(), e.toLocalTime()});
                    }
                }
            }
        }

        // Fallback cho bác sĩ chưa từng được phân ca trong LichLamViec (T2-T7: 07:30-11:30 & 13:30-17:00)
        if (date.getDayOfWeek() != DayOfWeek.SUNDAY) {
            for (Integer docId : doctorIds) {
                if (onLeave.contains(docId) || rosteredDoctors.contains(docId)) continue;
                result.put(docId, List.of(
                        new LocalTime[]{LocalTime.of(7, 30), LocalTime.of(11, 30)},
                        new LocalTime[]{LocalTime.of(13, 30), LocalTime.of(17, 0)}
                ));
            }
        }
        return result;
    }

    /** Tìm bác sĩ đã có ít nhất một ca trực trong tương lai để phân biệt với cấu hình fallback. */
    private Set<Integer> loadDoctorsWithAnyUpcomingRoster(Connection conn, List<Integer> doctorIds, LocalDate from) {
        Set<Integer> rostered = new HashSet<>();
        String placeholders = String.join(",", Collections.nCopies(doctorIds.size(), "?"));
        String sql = "SELECT DISTINCT maNhanVien FROM dbo.LichLamViec "
                + "WHERE maCoSo = ? AND isDeleted = 0 AND ngayLamViec >= ? "
                + "AND maNhanVien IN (" + placeholders + ")";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, facilityId);
            ps.setDate(2, java.sql.Date.valueOf(from));
            for (int i = 0; i < doctorIds.size(); i++) ps.setInt(3 + i, doctorIds.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) rostered.add(rs.getInt(1));
            }
        } catch (SQLException ignored) {
        }
        return rostered;
    }

    /** Tìm bác sĩ đang nằm trong đơn nghỉ phép đã duyệt trong ngày được yêu cầu. */
    private Set<Integer> loadDoctorsOnLeave(Connection conn, List<Integer> doctorIds, LocalDate date) {
        Set<Integer> onLeave = new HashSet<>();
        String placeholders = String.join(",", Collections.nCopies(doctorIds.size(), "?"));
        String sql = "SELECT DISTINCT maNhanVien FROM dbo.NghiPhep "
                + "WHERE isDeleted = 0 AND trangThai = 'DA_DUYET' AND tuNgay <= ? AND denNgay >= ? "
                + "AND maNhanVien IN (" + placeholders + ")";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, java.sql.Date.valueOf(date));
            ps.setDate(2, java.sql.Date.valueOf(date));
            for (int i = 0; i < doctorIds.size(); i++) ps.setInt(3 + i, doctorIds.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) onLeave.add(rs.getInt(1));
            }
        } catch (SQLException ignored) {
            // Bảng NghiPhep có thể chưa tồn tại ở một số DB cũ
        }
        return onLeave;
    }

    /** Kiểm tra khung giờ có nằm hoàn toàn trong ít nhất một ca trực hay không. */
    private static boolean isWithinAnyWindow(List<LocalTime[]> windows, LocalTime start, LocalTime end) {
        for (LocalTime[] w : windows) {
            if (!start.isBefore(w[0]) && !end.isAfter(w[1])) return true;
        }
        return false;
    }

    /** Đếm lịch trùng bằng khóa cập nhật để ngăn đặt cùng một khung giờ đồng thời. */
    private int countOverlapLocked(Connection conn, int doctorId, LocalDateTime start, LocalDateTime end) throws SQLException {
        String sql = """
                SELECT COUNT(*)
                FROM dbo.LichHen WITH (UPDLOCK, HOLDLOCK)
                WHERE maBacSi = ? AND isDeleted = 0 AND trangThai <> 'DA_HUY'
                  AND thoiGianBatDau < ? AND thoiGianKetThuc > ?
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, doctorId);
            ps.setTimestamp(2, Timestamp.valueOf(end));
            ps.setTimestamp(3, Timestamp.valueOf(start));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    /**
     * Giải quyết hồ sơ bệnh nhân: dùng tài khoản đăng nhập nếu hợp lệ,
     * hoặc tìm theo số điện thoại; tạo hồ sơ mới nếu chưa tồn tại.
     */
    private int resolveOrCreatePatient(
            Connection conn,
            Integer authenticatedPatientId,
            String fullName,
            String phone,
            LocalDate birthDate,
            String genderCode,
            String email) throws SQLException {
        if (authenticatedPatientId != null) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT id FROM dbo.BenhNhan WHERE id = ? AND isDeleted = 0")) {
                ps.setInt(1, authenticatedPatientId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) return authenticatedPatientId;
                }
            }
        }
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT TOP 1 id FROM dbo.BenhNhan WHERE dienThoai = ? AND isDeleted = 0 ORDER BY id")) {
            ps.setString(1, phone);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        String[] split = splitName(fullName);
        try (PreparedStatement ps = conn.prepareStatement("""
                INSERT INTO dbo.BenhNhan
                    (maBenhNhanFormat, ho, ten, ngaySinh, gioiTinh, dienThoai, email, createdAt)
                VALUES (?, ?, ?, ?, ?, ?, ?, SYSDATETIME())
                """, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, generatePatientCode());
            ps.setString(2, split[0]);
            ps.setString(3, split[1]);
            ps.setDate(4, java.sql.Date.valueOf(birthDate));
            ps.setString(5, genderCode);
            ps.setString(6, phone);
            ps.setString(7, email);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("Không tạo được hồ sơ bệnh nhân.");
                return keys.getInt(1);
            }
        }
    }

    /** Liên kết hồ sơ bệnh nhân với cơ sở hiện tại nếu liên kết chưa tồn tại. */
    private void ensurePatientFacilityLink(Connection conn, int patientId) throws SQLException {
        try (PreparedStatement check = conn.prepareStatement(
                "SELECT 1 FROM dbo.BenhNhanCoSo WHERE maBenhNhan = ? AND maCoSo = ? AND isDeleted = 0")) {
            check.setInt(1, patientId);
            check.setInt(2, facilityId);
            try (ResultSet rs = check.executeQuery()) {
                if (rs.next()) return;
            }
        }
        try (PreparedStatement ins = conn.prepareStatement(
                "INSERT INTO dbo.BenhNhanCoSo (maBenhNhan, maCoSo, ngayDangKy, createdAt) VALUES (?, ?, SYSDATETIME(), SYSDATETIME())")) {
            ins.setInt(1, patientId);
            ins.setInt(2, facilityId);
            ins.executeUpdate();
        }
    }

    /** Chuyển các dòng lịch hẹn SQL thành đối tượng DTO trả về API. */
    private List<AppointmentDto> mapAppointments(PreparedStatement ps) throws SQLException {
        List<AppointmentDto> result = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int id = rs.getInt("id");
                Timestamp startTs = rs.getTimestamp("thoiGianBatDau");
                LocalDateTime start = startTs.toLocalDateTime();
                String status = mapStatus(rs.getString("trangThai"));
                String ho = rs.getString("ho");
                String ten = rs.getString("ten");
                String fullName = ((ho != null ? ho : "") + " " + (ten != null ? ten : "")).trim();
                java.sql.Date dob = rs.getDate("ngaySinh");
                String lyDo = rs.getString("lyDo");
                result.add(new AppointmentDto(
                        formatAppointmentCode(id),
                        status,
                        rs.getString("ghiChuHuy"),
                        String.valueOf(rs.getInt("maKhoa")),
                        String.valueOf(rs.getInt("maBacSi")),
                        start.toLocalDate().toString(),
                        null,
                        start.toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm")),
                        (lyDo != null && lyDo.contains("[BHYT:")) ? "BHYT" : "Viện phí",
                        rs.getString("email"),
                        false,
                        fullName,
                        rs.getString("dienThoai"),
                        dob != null ? dob.toLocalDate().toString() : "",
                        fromDbGender(rs.getString("gioiTinh")),
                        null,
                        lyDo != null ? lyDo : "",
                        rs.getString("departmentName"),
                        rs.getString("doctorName")
                ));
            }
        }
        return result;
    }

    /** Chuyển một dòng dữ liệu hồ sơ bệnh nhân SQL thành DTO. */
    private PatientProfileDto mapProfile(ResultSet rs) throws SQLException {
        String ho = rs.getString("ho");
        String ten = rs.getString("ten");
        String fullName = ((ho != null ? ho : "") + " " + (ten != null ? ten : "")).trim();
        java.sql.Date dob = rs.getDate("ngaySinh");
        return new PatientProfileDto(
                rs.getInt("id"),
                rs.getString("maBenhNhanFormat"),
                fullName,
                rs.getString("dienThoai"),
                rs.getString("email"),
                dob != null ? dob.toLocalDate().toString() : "",
                fromDbGender(rs.getString("gioiTinh"))
        );
    }

    /** Định dạng mã lịch hẹn hiển thị cho người dùng, ví dụ LH-000123. */
    private static String formatAppointmentCode(int id) {
        return String.format("LH-%06d", id);
    }

    /** Phân tích mã LH-xxxx hoặc chuỗi số thành mã số lịch hẹn. */
    private static Integer parseAppointmentCode(String code) {
        if (code == null || code.isBlank()) return null;
        String cleaned = code.trim().toUpperCase(Locale.ROOT);
        if (cleaned.startsWith("LH-")) cleaned = cleaned.substring(3);
        try {
            int val = Integer.parseInt(cleaned);
            return val > 0 ? val : null;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    /** Quy đổi trạng thái lưu trong database sang trạng thái dùng cho cổng bệnh nhân. */
    private static String mapStatus(String dbStatus) {
        if (dbStatus == null) return "PENDING";
        return switch (dbStatus.trim().toUpperCase(Locale.ROOT)) {
            case "DA_HUY" -> "CANCELLED";
            case "DA_XAC_NHAN", "DA_DEN", "HOAN_THANH" -> "CONFIRMED";
            default -> "PENDING";
        };
    }

    /** Chuẩn hóa giá trị giới tính từ API sang mã giới tính lưu trong database. */
    private static String toDbGender(String gender) {
        if (gender == null) return "M";
        String g = gender.trim().toLowerCase(Locale.ROOT);
        if (g.equals("f") || g.contains("nữ") || g.contains("nu") || g.equals("female")) return "F";
        if (g.equals("o") || g.contains("khác") || g.contains("khac") || g.equals("other")) return "O";
        return "M";
    }

    /** Quy đổi mã giới tính trong database sang nhãn hiển thị tiếng Việt. */
    private static String fromDbGender(String dbGender) {
        if (dbGender == null) return "Nam";
        return switch (dbGender.trim().toUpperCase(Locale.ROOT)) {
            case "F" -> "Nữ";
            case "O" -> "Khác";
            default -> "Nam";
        };
    }

    /** Tách họ và tên: phần trước dấu cách cuối là họ, phần còn lại là tên. */
    private static String[] splitName(String fullName) {
        String trimmed = fullName.trim().replaceAll("\\s+", " ");
        int idx = trimmed.lastIndexOf(' ');
        if (idx <= 0) return new String[]{"", trimmed};
        return new String[]{trimmed.substring(0, idx).trim(), trimmed.substring(idx + 1).trim()};
    }

    /** Tạo mã hồ sơ web ngẫu nhiên theo ngày và số ngẫu nhiên bảo mật. */
    private static String generatePatientCode() {
        String datePart = LocalDate.now(CLINIC_ZONE).format(DateTimeFormatter.BASIC_ISO_DATE);
        int rand = 1000 + new java.security.SecureRandom().nextInt(9000);
        return "BN-W" + datePart + "-" + rand;
    }

    /** Kiểm tra và chuyển chuỗi sang số nguyên dương; trả lỗi validation khi không hợp lệ. */
    private static int parsePositiveInt(String val, String err) {
        if (val == null || val.isBlank()) throw new ApiException(400, "VALIDATION_ERROR", err);
        try {
            int n = Integer.parseInt(val.trim());
            if (n <= 0) throw new ApiException(400, "VALIDATION_ERROR", err);
            return n;
        } catch (NumberFormatException e) {
            throw new ApiException(400, "VALIDATION_ERROR", err);
        }
    }

    /** Kiểm tra và chuyển chuỗi sang LocalDate theo định dạng ISO yyyy-MM-dd. */
    private static LocalDate parseDate(String val, String err) {
        if (val == null || val.isBlank()) throw new ApiException(400, "VALIDATION_ERROR", err);
        try {
            return LocalDate.parse(val.trim());
        } catch (Exception e) {
            throw new ApiException(400, "VALIDATION_ERROR", err);
        }
    }

    /** Kiểm tra và chuyển chuỗi sang LocalTime theo định dạng ISO HH:mm hoặc HH:mm:ss. */
    private static LocalTime parseTime(String val, String err) {
        if (val == null || val.isBlank()) throw new ApiException(400, "VALIDATION_ERROR", err);
        try {
            return LocalTime.parse(val.trim());
        } catch (Exception e) {
            throw new ApiException(400, "VALIDATION_ERROR", err);
        }
    }

    /** Kiểm tra chuỗi bắt buộc và loại bỏ khoảng trắng hai đầu. */
    private static String requireText(String val, String err) {
        if (val == null || val.isBlank()) throw new ApiException(400, "VALIDATION_ERROR", err);
        return val.trim();
    }

    /** Chuẩn hóa số điện thoại và kiểm tra theo định dạng số di động Việt Nam. */
    private static String normalizePhone(String val) {
        String clean = val == null ? "" : val.replaceAll("[\\s.\\-]", "");
        if (!VN_PHONE.matcher(clean).matches()) {
            throw new ApiException(400, "VALIDATION_ERROR", "Số điện thoại Việt Nam không hợp lệ (10 chữ số, bắt đầu bằng 03/05/07/08/09).");
        }
        return clean;
    }
}
