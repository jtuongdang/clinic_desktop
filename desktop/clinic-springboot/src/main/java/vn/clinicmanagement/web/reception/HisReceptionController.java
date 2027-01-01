package vn.clinicmanagement.web.reception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;
import vn.clinicmanagement.application.appointment.LichHenTiepDonDTO.DatHen;
import vn.clinicmanagement.application.appointment.LichHenTiepDonDTO.LichHen;
import vn.clinicmanagement.application.appointment.LichHenTiepDonDTO.TiepDon;
import vn.clinicmanagement.application.appointment.handler.LichHenTiepDonHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.reception.get.GetHoatDongTiepDonPhongHandler;
import vn.clinicmanagement.application.reception.get.GetHoatDongTiepDonPhongQuery;
import vn.clinicmanagement.application.reception.get.GetPhieuDangKyKhamHandler;
import vn.clinicmanagement.application.reception.get.GetPhieuDangKyKhamQuery;
import vn.clinicmanagement.application.reception.print.PhieuDangKyKhamDTO;
import vn.clinicmanagement.application.reception.register.DangKyBienNhan;
import vn.clinicmanagement.application.reception.register.RegisterBenhNhanCommand;
import vn.clinicmanagement.application.reception.register.RegisterBenhNhanHandler;
import vn.clinicmanagement.application.reception.search.BenhNhanSearchMatHang;
import vn.clinicmanagement.application.reception.search.SearchBenhNhanHandler;
import vn.clinicmanagement.application.reception.search.SearchBenhNhanQuery;
import vn.clinicmanagement.domain.common.enums.DoiTuongKham;
import vn.clinicmanagement.domain.common.enums.GioiTinh;
import vn.clinicmanagement.domain.facility.PhongKham;
import vn.clinicmanagement.domain.patient.BaoHiem;
import vn.clinicmanagement.domain.patient.BenhNhan;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.tiepdon.TiepDonThongTinRepository;
import vn.clinicmanagement.infrastructure.persistence.tiepdon.hangdoi.TiepDonBangTheoDoiRepository;
import vn.clinicmanagement.web.common.ApiException;
import vn.clinicmanagement.web.security.HisAuthFilter;
import vn.clinicmanagement.web.security.HisSessionPrincipal;
import vn.clinicmanagement.web.security.QuyenWeb;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

@RestController
@RequestMapping("/api/his/reception")
public class HisReceptionController {

    public record RoomDto(
            int id, String maPhong, String tenPhong, int maKhoa,
            Integer dutyDoctorId, String dutyDoctorName, String dutyShift, boolean onDuty) {}
    private record RoomDutyInfo(int roomId, String roomName, int doctorId, String doctorName, String shiftText) {}
    public record ExamServiceDto(int id, String maDichVu, String tenDichVu, BigDecimal donGia, BigDecimal giaBHYT) {}
    public record PatientRowDto(
            int id, String maBN, String hoTen, String ngaySinh, String gioiTinh,
            String cccd, String sdt, String bhyt, String diaChi,
            String nguoiLienHeTen, String nguoiLienHeSdt, int soLuot) {}

    /** Hồ sơ đổ vào biểu mẫu tiếp đón; không trả nguyên thực thể bệnh nhân ra ngoài. */
    public record LookupPatientDto(
            int id, String maBenhNhan, String hoTen, String ngaySinh, String gioiTinh, String soCCCD, String dienThoai,
            String diaChi, String soTheBHYT, String bhytTuNgay, String bhytDenNgay, String maNoiDangKyKCB, String noiDangKyKCB) {
        static LookupPatientDto tu(BenhNhanSearchMatHang m) {
            BenhNhan b = m.benhNhan();
            BaoHiem t = m.baoHiemMoiNhat();
            return new LookupPatientDto(b.getId(), safe(b.getMaBenhNhanFormat()), b.getHoTen(), Objects.toString(b.getNgaySinh(), ""),
                    Objects.toString(b.getGioiTinh(), ""), safe(b.getSoCCCD()), safe(b.getDienThoai()), safe(b.getDiaChi()),
                    t == null ? "" : safe(t.getSoBaoHiem()), t == null ? "" : Objects.toString(t.getNgayBatDau(), ""),
                    t == null ? "" : Objects.toString(t.getNgayHetHan(), ""), t == null ? "" : safe(t.getMaNoiDangKyKCB()),
                    t == null ? "" : safe(t.getNoiDangKyKCB()));
        }
    }

    public record UpdateContactRequest(String phone, String address, String contactName, String contactPhone) {}

    public record VitalsDto(
            String pulse, String temp, String sys, String dia, String resp,
            String weight, String height, String bmi, String spo2) {}

    public record RegisterRequest(
            Integer patientId,
            String hoTen,
            String ngaySinh,
            String gioiTinh,
            String dienThoai,
            String soCCCD,
            String diaChi,
            String soNhaThonPho,
            String ngheNghiep,
            String danToc,
            String quocTich,
            String email,
            String nguoiLienHeTen,
            String nguoiLienHeDienThoai,
            String doiTuong,
            String soBaoHiem,
            String bhytTuNgay,
            String bhytDenNgay,
            String noiDangKyKCB,
            String maNoiDangKyKCB,
            Integer mucHuong,
            Boolean dungTuyen,
            int roomId,
            Integer serviceId,
            String registrationType,
            String reason,
            String receptionNote,
            boolean priority,
            VitalsDto vitals) {}

    public record CancelAppointmentRequest(String reason) {}
    public record CheckInAppointmentRequest(
            int patientId, int doctorId, int departmentId, int roomId, int serviceId, String reason) {}

    public record CreateAppointmentRequest(
            Integer patientId,
            String maBenhNhan,
            String hoTen,
            String gioiTinh,
            String ngaySinh,
            String soDienThoai,
            String cccd,
            String diaChi,
            int doctorId,
            Integer departmentId,
            String date,
            String time,
            String reason,
            String source) {}

    private final GetHoatDongTiepDonPhongHandler roomsHandler;
    private final SearchBenhNhanHandler searchPatientsHandler;
    private final RegisterBenhNhanHandler registerHandler;
    private final GetPhieuDangKyKhamHandler slipHandler;
    private final LichHenTiepDonHandler appointmentHandler;
    private final QuyenWeb quyen;

    public HisReceptionController(
            GetHoatDongTiepDonPhongHandler roomsHandler,
            SearchBenhNhanHandler searchPatientsHandler,
            RegisterBenhNhanHandler registerHandler,
            GetPhieuDangKyKhamHandler slipHandler,
            LichHenTiepDonHandler appointmentHandler,
            QuyenWeb quyen) {
        this.quyen = quyen;
        this.roomsHandler = roomsHandler;
        this.searchPatientsHandler = searchPatientsHandler;
        this.registerHandler = registerHandler;
        this.slipHandler = slipHandler;
        this.appointmentHandler = appointmentHandler;
    }

    @GetMapping("/init")
    public Map<String, Object> init(HttpServletRequest req) throws SQLException {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        Map<Integer, RoomDutyInfo> dutyByRoom = loadTodayRoomDuties(p.facilityId());
        KetQua<List<PhongKham>> roomsRes = roomsHandler.handle(
                new GetHoatDongTiepDonPhongQuery(p.toPhanQuyenNguCanh(), p.toKiemToanTacNhanNguCanh()));
        List<RoomDto> rooms = roomsRes.isSuccess()
                ? roomsRes.valueOrThrow().stream()
                        .map(r -> {
                            RoomDutyInfo d = dutyByRoom.get(r.getId());
                            return new RoomDto(
                                    r.getId(), safe(r.getMaPhong()), safe(r.getTenPhong()), r.getMaKhoa(),
                                    d != null ? d.doctorId() : null,
                                    d != null ? d.doctorName() : "",
                                    d != null ? d.shiftText() : "",
                                    d != null);
                        })
                        .sorted((a, b) -> {
                            int cmp = Boolean.compare(b.onDuty(), a.onDuty());
                            return cmp != 0 ? cmp : a.tenPhong().compareToIgnoreCase(b.tenPhong());
                        })
                        .toList()
                : List.of();
        List<ExamServiceDto> services = loadExamServices();
        var doctors = appointmentHandler.getDanhSachBacSi(p.facilityId());
        return Map.of(
                "rooms", rooms,
                "services", services,
                "doctors", doctors,
                "facilityName", p.facilityName(),
                "departmentName", p.departmentName()
        );
    }

    @GetMapping("/patients/lookup")
    public List<LookupPatientDto> lookupPatients(
            HttpServletRequest req,
            @RequestParam(defaultValue = "") String keyword) {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        if (keyword.isBlank()) return List.of();
        KetQua<List<BenhNhanSearchMatHang>> res = searchPatientsHandler.handle(
                new SearchBenhNhanQuery(keyword.trim(), p.toPhanQuyenNguCanh(), p.toKiemToanTacNhanNguCanh()));
        if (res.isFailure()) {
            var err = res.getError().orElseThrow();
            throw new ApiException(400, err.ma(), err.thongDiep());
        }
        return res.valueOrThrow().stream().map(LookupPatientDto::tu).toList();
    }

    @GetMapping("/patients")
    public Map<String, Object> listPatients(
            HttpServletRequest req,
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "50") int pageSize) throws SQLException {
        quyen.yeuCauNgoaiPhanCong("BENH_NHAN", HanhDongQuyen.XEM_HANH_CHINH);
        int safePage = Math.max(1, page);
        int safeSize = Math.max(1, Math.min(200, pageSize));
        var paged = TiepDonThongTinRepository.getDanhSachBenhNhanPhanTrang(keyword, safePage, safeSize, HisAuthFilter.requirePrincipal(req).facilityId());
        List<PatientRowDto> items = paged.rows().stream().map(r -> new PatientRowDto(
                (int) r[0], Objects.toString(r[1], ""), Objects.toString(r[2], ""),
                Objects.toString(r[3], ""), Objects.toString(r[4], ""), Objects.toString(r[5], ""),
                Objects.toString(r[6], ""), Objects.toString(r[7], ""), Objects.toString(r[8], ""),
                Objects.toString(r[9], ""), Objects.toString(r[10], ""), (int) r[11]
        )).toList();
        int totalPages = Math.max(1, (int) Math.ceil((double) paged.total() / safeSize));
        return Map.of(
                "items", items,
                "total", paged.total(),
                "page", safePage,
                "pageSize", safeSize,
                "totalPages", totalPages
        );
    }

    @PatchMapping("/patients/{id}/contact")
    public Map<String, Object> updatePatientContact(
            HttpServletRequest http,
            @PathVariable int id,
            @RequestBody UpdateContactRequest req) throws SQLException {
        quyen.yeuCauNgoaiPhanCong("BENH_NHAN", HanhDongQuyen.SUA);
        if (id <= 0 || req == null) {
            throw new ApiException(400, "INVALID_REQUEST", "Thông tin cập nhật liên hệ không hợp lệ.");
        }
        if (!TiepDonThongTinRepository.isBenhNhanTrongCoSo(id, HisAuthFilter.requirePrincipal(http).facilityId())) {
            throw new ApiException(404, "PATIENT_NOT_FOUND", "Không tìm thấy bệnh nhân tại cơ sở này.");
        }
        TiepDonThongTinRepository.saveThongTinLienHe(
                id, safe(req.phone()), safe(req.address()), safe(req.contactName()), safe(req.contactPhone()));
        return Map.of("ok", true, "id", id);
    }

    @PostMapping("/register")
    public DangKyBienNhan register(HttpServletRequest req, @RequestBody RegisterRequest body) throws SQLException {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        if (body == null || body.hoTen() == null || body.hoTen().isBlank()) {
            throw new ApiException(400, "MISSING_NAME", "Vui lòng nhập họ và tên bệnh nhân.");
        }
        if (body.roomId() <= 0) {
            throw new ApiException(400, "MISSING_ROOM", "Vui lòng chọn phòng khám.");
        }

        BenhNhan bn = new BenhNhan();
        if (body.patientId() != null && body.patientId() > 0) {
            bn.setId(body.patientId());
        }
        String fullName = body.hoTen().trim();
        int lastSpace = fullName.lastIndexOf(' ');
        if (lastSpace > 0) {
            bn.setHo(fullName.substring(0, lastSpace).trim());
            bn.setTen(fullName.substring(lastSpace + 1).trim());
        } else {
            bn.setHo("");
            bn.setTen(fullName);
        }
        if (body.ngaySinh() != null && !body.ngaySinh().isBlank()) {
            bn.setNgaySinh(LocalDate.parse(body.ngaySinh().trim()));
        }
        bn.setGioiTinh(parseGender(body.gioiTinh()));
        bn.setDienThoai(emptyToNull(body.dienThoai()));
        bn.setSoCCCD(emptyToNull(body.soCCCD()));
        bn.setDiaChi(emptyToNull(body.diaChi()));
        bn.setSoNhaThonPho(emptyToNull(body.soNhaThonPho()));
        bn.setNgheNghiep(emptyToNull(body.ngheNghiep()));
        bn.setDanToc(emptyToNull(body.danToc()));
        bn.setQuocTich(emptyToNull(body.quocTich()));
        bn.setEmail(emptyToNull(body.email()));
        bn.setNguoiLienHeTen(emptyToNull(body.nguoiLienHeTen()));
        bn.setNguoiLienHeDienThoai(emptyToNull(body.nguoiLienHeDienThoai()));

        DoiTuongKham payer = "BHYT".equalsIgnoreCase(body.doiTuong())
                ? DoiTuongKham.BHYT
                : DoiTuongKham.THU_PHI;

        BaoHiem bh = null;
        if (payer == DoiTuongKham.BHYT && body.soBaoHiem() != null && !body.soBaoHiem().isBlank()) {
            bh = new BaoHiem();
            bh.setSoBaoHiem(body.soBaoHiem().trim().toUpperCase(Locale.ROOT));
            if (body.bhytTuNgay() != null && !body.bhytTuNgay().isBlank()) {
                bh.setNgayBatDau(LocalDate.parse(body.bhytTuNgay().trim()));
            }
            if (body.bhytDenNgay() != null && !body.bhytDenNgay().isBlank()) {
                bh.setNgayHetHan(LocalDate.parse(body.bhytDenNgay().trim()));
            }
            bh.setNoiDangKyKCB(emptyToNull(body.noiDangKyKCB()));
            bh.setMaNoiDangKyKCB(emptyToNull(body.maNoiDangKyKCB()));
            bh.setMucHuong(body.mucHuong() != null ? body.mucHuong() : 80);
            bh.setDungTuyen(body.dungTuyen() == null || body.dungTuyen());
        }

        String regType = (body.registrationType() == null || body.registrationType().isBlank())
                ? "KHAM_MOI" : body.registrationType().trim();
        RegisterBenhNhanCommand cmd = new RegisterBenhNhanCommand(
                bn, bh, body.roomId(), body.serviceId(), regType,
                safe(body.reason()), payer, body.priority(), p.userId(),
                p.toPhanQuyenNguCanh(), p.toKiemToanTacNhanNguCanh());

        KetQua<DangKyBienNhan> res = registerHandler.handle(cmd);
        if (res.isFailure()) {
            var err = res.getError().orElseThrow();
            throw new ApiException(400, err.ma(), err.thongDiep());
        }
        DangKyBienNhan receipt = res.valueOrThrow();

        // Tự động gán bác sĩ đang trực phòng khám hôm nay vào lượt khám (nếu chưa có bác sĩ)
        Map<Integer, RoomDutyInfo> dutyByRoom = loadTodayRoomDuties(p.facilityId());
        RoomDutyInfo roomDuty = dutyByRoom.get(body.roomId());
        if (roomDuty != null && roomDuty.doctorId() > 0) {
            try (Connection conn = SqlConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(
                         "UPDATE dbo.LuotKham SET maBacSi = ? WHERE id = ? AND maBacSi IS NULL AND isDeleted = 0")) {
                ps.setInt(1, roomDuty.doctorId());
                ps.setInt(2, receipt.idLuotKham());
                ps.executeUpdate();
            }
        }

        // Lưu ghi chú tiếp đón & ưu tiên
        if ((body.receptionNote() != null && !body.receptionNote().isBlank()) || body.priority()) {
            TiepDonThongTinRepository.saveGhiChuVaUuTienTiepDon(
                    receipt.idLuotKham(), safe(body.receptionNote()), body.priority());
        }
        // Lưu sinh hiệu nếu có nhập
        if (body.vitals() != null && hasAnyVital(body.vitals())) {
            VitalsDto v = body.vitals();
            TiepDonThongTinRepository.saveSinhHieu(
                    receipt.idLuotKham(), v.pulse(), v.temp(), v.sys(), v.dia(),
                    v.resp(), v.weight(), v.height(), v.bmi(), v.spo2());
        }
        return receipt;
    }

    @GetMapping("/queue")
    public Map<String, Object> queue(
            HttpServletRequest req,
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "50") int pageSize) throws SQLException {
        quyen.yeuCau("TIEP_DON", HanhDongQuyen.XEM);
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        LocalDate fromDate = (from == null || from.isBlank()) ? LocalDate.now() : LocalDate.parse(from);
        LocalDate toDate = (to == null || to.isBlank()) ? LocalDate.now() : LocalDate.parse(to);
        LocalDateTime fromTs = fromDate.atStartOfDay();
        LocalDateTime toTs = toDate.plusDays(1).atStartOfDay();
        String st = (status == null || status.isBlank() || "ALL".equalsIgnoreCase(status)) ? null : status.trim();

        var allVisits = TiepDonBangTheoDoiRepository.getLuotKhamTheoKhoangThoiGian(p.facilityId(), fromTs, toTs, st);
        String kw = keyword.trim().toLowerCase(Locale.ROOT);
        var filtered = kw.isEmpty() ? allVisits : allVisits.stream().filter(v ->
                (safe(v.code()) + " " + safe(v.patientCode()) + " " + safe(v.patientName())
                        + " " + safe(v.phone()) + " " + safe(v.room()) + " " + safe(v.note()))
                        .toLowerCase(Locale.ROOT).contains(kw)).toList();

        int safePage = Math.max(1, page);
        int safeSize = Math.max(1, Math.min(200, pageSize));
        int fromIdx = Math.min((safePage - 1) * safeSize, filtered.size());
        int toIdx = Math.min(fromIdx + safeSize, filtered.size());
        var rawBoard = TiepDonBangTheoDoiRepository.getBangTheoDoiTiepDon(p.facilityId());
        Map<Integer, RoomDutyInfo> dutyByRoom = loadTodayRoomDuties(p.facilityId());
        Map<String, RoomDutyInfo> dutyByName = new HashMap<>();
        for (RoomDutyInfo d : dutyByRoom.values()) {
            dutyByName.put(d.roomName().toLowerCase(Locale.ROOT), d);
        }
        List<Map<String, Object>> roomBoard = new ArrayList<>();
        for (var rb : rawBoard) {
            RoomDutyInfo d = dutyByName.get(safe(rb.roomName()).toLowerCase(Locale.ROOT));
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("roomId", d != null ? d.roomId() : 0);
            m.put("roomName", safe(rb.roomName()));
            m.put("currentServing", safe(rb.currentServing()));
            m.put("waitingList", rb.waitingList() == null ? List.of() : rb.waitingList());
            m.put("onDuty", d != null);
            m.put("dutyDoctorName", d != null ? d.doctorName() : "");
            m.put("dutyShift", d != null ? d.shiftText() : "");
            roomBoard.add(m);
        }
        roomBoard.sort((a, b) -> {
            int cmp = Boolean.compare((Boolean) b.get("onDuty"), (Boolean) a.get("onDuty"));
            if (cmp != 0) return cmp;
            int wA = ((List<?>) a.get("waitingList")).size();
            int wB = ((List<?>) b.get("waitingList")).size();
            if (wA != wB) return Integer.compare(wB, wA);
            return String.valueOf(a.get("roomName")).compareToIgnoreCase(String.valueOf(b.get("roomName")));
        });
        return Map.of(
                "visits", filtered.subList(fromIdx, toIdx),
                "roomBoard", roomBoard,
                "total", filtered.size(),
                "page", safePage,
                "pageSize", safeSize
        );
    }

    @GetMapping("/appointments")
    public Map<String, Object> appointments(
            HttpServletRequest req,
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "50") int pageSize) throws SQLException {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        LocalDate fromDate = (from == null || from.isBlank()) ? LocalDate.now().minusDays(7) : LocalDate.parse(from);
        LocalDate toDate = (to == null || to.isBlank()) ? LocalDate.now().plusDays(14) : LocalDate.parse(to);
        String st = (status == null || status.isBlank() || "ALL".equalsIgnoreCase(status)) ? null : status.trim();

        List<LichHen> all = appointmentHandler.getDanhSachLichHen(fromDate, toDate, st, p.facilityId());
        String kw = keyword.trim().toLowerCase(Locale.ROOT);
        List<LichHen> filtered = kw.isEmpty() ? all : all.stream().filter(a ->
                (safe(a.maBenhNhan()) + " " + safe(a.hoTen()) + " " + safe(a.soDienThoai()) + " " + safe(a.tenBacSi()) + " " + safe(a.lyDo()))
                        .toLowerCase(Locale.ROOT).contains(kw)).toList();

        int safePage = Math.max(1, page);
        int safeSize = Math.max(1, Math.min(200, pageSize));
        int fromIdx = Math.min((safePage - 1) * safeSize, filtered.size());
        int toIdx = Math.min(fromIdx + safeSize, filtered.size());
        int totalPages = Math.max(1, (int) Math.ceil((double) filtered.size() / safeSize));

        return Map.of(
                "items", filtered.subList(fromIdx, toIdx),
                "total", filtered.size(),
                "page", safePage,
                "pageSize", safeSize,
                "totalPages", totalPages
        );
    }

    @PostMapping("/appointments")
    public Map<String, Object> createAppointment(
            HttpServletRequest req,
            @RequestBody CreateAppointmentRequest body) throws SQLException {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        if (body == null || body.hoTen() == null || body.hoTen().isBlank()) {
            throw new ApiException(400, "MISSING_NAME", "Vui lòng nhập họ tên bệnh nhân.");
        }
        if (body.doctorId() <= 0) {
            throw new ApiException(400, "MISSING_DOCTOR", "Vui lòng chọn bác sĩ khám.");
        }
        if (body.date() == null || body.date().isBlank() || body.time() == null || body.time().isBlank()) {
            throw new ApiException(400, "MISSING_TIME", "Vui lòng chọn ngày và giờ hẹn.");
        }
        LocalDate apptDate = LocalDate.parse(body.date().trim());
        LocalTime apptTime = LocalTime.parse(body.time().trim().length() == 5 ? body.time().trim() + ":00" : body.time().trim());
        LocalDateTime startAt = LocalDateTime.of(apptDate, apptTime);
        LocalDate dob = (body.ngaySinh() != null && !body.ngaySinh().isBlank())
                ? LocalDate.parse(body.ngaySinh().trim()) : LocalDate.of(1995, 1, 1);
        String gender = (body.gioiTinh() != null && !body.gioiTinh().isBlank())
                ? body.gioiTinh().trim().toUpperCase(Locale.ROOT) : "M";
        String source = (body.source() != null && !body.source().isBlank())
                ? body.source().trim().toUpperCase(Locale.ROOT) : "TAI_QUAY";
        int deptId = (body.departmentId() != null && body.departmentId() > 0) ? body.departmentId() : p.departmentId();

        DatHen cmd = new DatHen(
                null,
                body.patientId() != null && body.patientId() > 0 ? body.patientId() : null,
                safe(body.maBenhNhan()),
                body.hoTen().trim(),
                gender,
                dob,
                safe(body.soDienThoai()),
                safe(body.cccd()),
                safe(body.diaChi()),
                body.reason() == null || body.reason().isBlank() ? "Đặt hẹn khám tại quầy" : body.reason().trim(),
                startAt,
                body.doctorId(),
                source
        );
        int newId = appointmentHandler.saveLichHen(cmd, p.facilityId(), deptId, p.userId());
        return Map.of("ok", true, "id", newId);
    }

    @GetMapping("/doctors/{doctorId}/slots")
    public Map<String, Object> getDoctorSlots(
            HttpServletRequest req,
            @PathVariable int doctorId,
            @RequestParam String date) throws SQLException {
        quyen.yeuCau("LICH_HEN", HanhDongQuyen.XEM);
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        LocalDate workDate = LocalDate.parse(date.trim());
        List<Map<String, Object>> slots = new ArrayList<>();
        Set<String> bookedTimes = new HashSet<>();

        try (Connection conn = SqlConnection.getConnection()) {
            // Existing booked slots for this doctor on workDate
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT CONVERT(VARCHAR(5), thoiGianBatDau, 108) AS hhmm FROM dbo.LichHen "
                            + "WHERE isDeleted = 0 AND maCoSo = ? AND maBacSi = ? "
                            + "AND CAST(thoiGianBatDau AS DATE) = ? AND ISNULL(trangThai,'') NOT IN ('DA_HUY','KHONG_DEN')")) {
                ps.setInt(1, p.facilityId());
                ps.setInt(2, doctorId);
                ps.setDate(3, java.sql.Date.valueOf(workDate));
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String hhmm = rs.getString(1);
                        if (hhmm != null) bookedTimes.add(hhmm);
                    }
                }
            }

            boolean onLeave = vn.clinicmanagement.infrastructure.persistence.nhansu.NghiPhepRepository.dangNghi(conn, doctorId, workDate);
            // Real duty shifts from LichLamViec + CaTruc
            List<String[]> shiftRanges = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT CONVERT(VARCHAR(5), ca.gioBatDau, 108), CONVERT(VARCHAR(5), ca.gioKetThuc, 108), ISNULL(ca.tenCa, N'Ca trực') "
                            + "FROM dbo.LichLamViec l JOIN dbo.CaTruc ca ON ca.id = l.maCaTruc "
                            + "WHERE l.isDeleted = 0 AND l.maCoSo = ? AND l.maNhanVien = ? AND l.ngayLamViec = ? "
                            + "ORDER BY ca.gioBatDau ASC")) {
                ps.setInt(1, p.facilityId());
                ps.setInt(2, doctorId);
                ps.setDate(3, java.sql.Date.valueOf(workDate));
                try (ResultSet rs = ps.executeQuery()) {
                    while (!onLeave && rs.next()) {
                        shiftRanges.add(new String[]{ safe(rs.getString(1)), safe(rs.getString(2)), safe(rs.getString(3)) });
                    }
                }
            }

            Set<String> seen = new LinkedHashSet<>();
            for (String[] r : shiftRanges) {
                if (r[0].length() < 5 || r[1].length() < 5) continue;
                LocalTime cur = LocalTime.parse(r[0]);
                LocalTime end = LocalTime.parse(r[1]);
                while (cur.isBefore(end)) {
                    String hhmm = cur.toString().substring(0, 5);
                    if (seen.add(hhmm)) {
                        slots.add(Map.of("time", hhmm, "shiftName", r[2], "booked", bookedTimes.contains(hhmm)));
                    }
                    cur = cur.plusMinutes(30);
                }
            }

            return Map.of(
                    "doctorId", doctorId,
                    "date", workDate.toString(),
                    "hasShift", !shiftRanges.isEmpty(),
                    "onLeave", onLeave,
                    "slots", slots
            );
        }
    }

    @GetMapping("/appointments/{id}")
    public Map<String, Object> getAppointmentDetail(HttpServletRequest req, @PathVariable int id) throws SQLException {
        quyen.yeuCau("LICH_HEN", HanhDongQuyen.XEM);
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        String sql = "SELECT lh.id, lh.maBenhNhan, lh.maBacSi, lh.maKhoa, lh.thoiGianBatDau, lh.thoiGianKetThuc, "
                + "ISNULL(lh.trangThai, '') AS trangThai, ISNULL(lh.lyDo, N'') AS lyDo, ISNULL(lh.nguonDat, '') AS nguonDat, "
                + "ISNULL(lh.chiPhiGiuCho, 0) AS chiPhiGiuCho, ISNULL(lh.daThanhToanGiuCho, 0) AS daThanhToanGiuCho, "
                + "ISNULL(lh.soPhieuThu, '') AS soPhieuThu, lh.ngayThanhToan, ISNULL(lh.ghiChuHuy, N'') AS ghiChuHuy, "
                + "ISNULL(k.tenKhoa, N'') AS tenKhoa, "
                + "LTRIM(RTRIM(CONCAT(ISNULL(bs.ho, N''), N' ', ISNULL(bs.ten, N'')))) AS tenBacSi, "
                + "ISNULL(bn.maBenhNhanFormat, CAST(bn.id AS VARCHAR(20))) AS maBN, "
                + "LTRIM(RTRIM(CONCAT(ISNULL(bn.ho, N''), N' ', ISNULL(bn.ten, N'')))) AS hoTen, "
                + "bn.ngaySinh, ISNULL(bn.gioiTinh, 'M') AS gioiTinh, ISNULL(bn.dienThoai, '') AS dienThoai, "
                + "ISNULL(bn.soCCCD, '') AS soCCCD, ISNULL(bn.diaChi, N'') AS diaChi, "
                + "ISNULL(bn.soNhaThonPho, N'') AS soNhaThonPho, ISNULL(bn.ngheNghiep, N'') AS ngheNghiep, "
                + "ISNULL(bn.danToc, N'Kinh') AS danToc, ISNULL(bn.quocTich, N'Việt nam') AS quocTich, "
                + "ISNULL(bn.email, '') AS email, ISNULL(bn.nguoiLienHeTen, N'') AS nguoiLienHeTen, "
                + "ISNULL(bn.nguoiLienHeDienThoai, '') AS nguoiLienHeDienThoai, "
                + "ISNULL(bh.soBaoHiem, '') AS soBaoHiem, bh.ngayBatDau AS bhTuNgay, bh.ngayHetHan AS bhDenNgay, "
                + "ISNULL(bh.maNoiDangKyKCB, '') AS maNoiDangKyKCB, ISNULL(bh.noiDangKyKCB, N'') AS noiDangKyKCB, "
                + "ISNULL(bh.mucHuong, 80) AS mucHuong "
                + "FROM dbo.LichHen lh "
                + "JOIN dbo.BenhNhan bn ON bn.id = lh.maBenhNhan "
                + "LEFT JOIN dbo.NhanVien bs ON bs.id = lh.maBacSi "
                + "LEFT JOIN dbo.Khoa k ON k.id = lh.maKhoa "
                + "OUTER APPLY (SELECT TOP 1 * FROM dbo.BaoHiem b WHERE b.maBenhNhan = bn.id AND b.isDeleted = 0 ORDER BY b.id DESC) bh "
                + "WHERE lh.id = ? AND lh.maCoSo = ? AND lh.isDeleted = 0";
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.setInt(2, p.facilityId());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new ApiException(404, "APPOINTMENT_NOT_FOUND", "Không tìm thấy lịch hẹn #" + id);
                }
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", rs.getInt("id"));
                m.put("patientId", rs.getInt("maBenhNhan"));
                m.put("doctorId", rs.getInt("maBacSi"));
                m.put("departmentId", rs.getInt("maKhoa"));
                m.put("tenKhoa", safe(rs.getString("tenKhoa")));
                m.put("tenBacSi", safe(rs.getString("tenBacSi")));
                var startTs = rs.getTimestamp("thoiGianBatDau");
                var endTs = rs.getTimestamp("thoiGianKetThuc");
                m.put("thoiGianBatDau", startTs == null ? "" : startTs.toLocalDateTime().toString().replace('T', ' ').substring(0, 16));
                m.put("thoiGianKetThuc", endTs == null ? "" : endTs.toLocalDateTime().toString().replace('T', ' ').substring(0, 16));
                m.put("trangThai", safe(rs.getString("trangThai")));
                m.put("lyDo", safe(rs.getString("lyDo")));
                m.put("nguonDat", safe(rs.getString("nguonDat")));
                m.put("chiPhiGiuCho", rs.getBigDecimal("chiPhiGiuCho"));
                m.put("daThanhToanGiuCho", rs.getBoolean("daThanhToanGiuCho"));
                m.put("soPhieuThu", safe(rs.getString("soPhieuThu")));
                var payTs = rs.getTimestamp("ngayThanhToan");
                m.put("ngayThanhToan", payTs == null ? "" : payTs.toLocalDateTime().toString().replace('T', ' ').substring(0, 16));
                m.put("ghiChuHuy", safe(rs.getString("ghiChuHuy")));

                m.put("maBN", safe(rs.getString("maBN")));
                m.put("hoTen", safe(rs.getString("hoTen")));
                var dob = rs.getDate("ngaySinh");
                m.put("ngaySinh", dob == null ? "" : dob.toString());
                m.put("gioiTinh", safe(rs.getString("gioiTinh")));
                m.put("dienThoai", safe(rs.getString("dienThoai")));
                m.put("soCCCD", safe(rs.getString("soCCCD")));
                m.put("diaChi", safe(rs.getString("diaChi")));
                m.put("soNhaThonPho", safe(rs.getString("soNhaThonPho")));
                m.put("ngheNghiep", safe(rs.getString("ngheNghiep")));
                m.put("danToc", safe(rs.getString("danToc")));
                m.put("quocTich", safe(rs.getString("quocTich")));
                m.put("email", safe(rs.getString("email")));
                m.put("nguoiLienHeTen", safe(rs.getString("nguoiLienHeTen")));
                m.put("nguoiLienHeDienThoai", safe(rs.getString("nguoiLienHeDienThoai")));
                m.put("soBaoHiem", safe(rs.getString("soBaoHiem")));
                var bhTu = rs.getDate("bhTuNgay");
                var bhDen = rs.getDate("bhDenNgay");
                m.put("bhytTuNgay", bhTu == null ? "" : bhTu.toString());
                m.put("bhytDenNgay", bhDen == null ? "" : bhDen.toString());
                m.put("maNoiDangKyKCB", safe(rs.getString("maNoiDangKyKCB")));
                m.put("noiDangKyKCB", safe(rs.getString("noiDangKyKCB")));
                m.put("mucHuong", rs.getInt("mucHuong"));
                return m;
            }
        }
    }

    @PostMapping("/appointments/{id}/confirm")
    public Map<String, Object> confirmAppointment(HttpServletRequest req, @PathVariable int id) throws SQLException {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        appointmentHandler.confirmLichHen(id, p.facilityId(), p.userId());
        return Map.of("ok", true, "id", id);
    }

    @PostMapping("/appointments/{id}/no-show")
    public Map<String, Object> markNoShow(HttpServletRequest req, @PathVariable int id) throws SQLException {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        appointmentHandler.recordKhongDen(id, p.facilityId(), p.userId());
        return Map.of("ok", true, "id", id);
    }

    @PostMapping("/appointments/no-show-overdue")
    public Map<String, Object> markOverdueNoShow(HttpServletRequest req) throws SQLException {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        return Map.of("ok", true, "updated", appointmentHandler.recordKhongDen(null, p.facilityId(), p.userId()));
    }

    @PostMapping("/appointments/{id}/cancel")
    public Map<String, Object> cancelAppointment(
            HttpServletRequest req,
            @PathVariable int id,
            @RequestBody(required = false) CancelAppointmentRequest body) throws SQLException {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        String reason = (body != null && body.reason() != null && !body.reason().isBlank())
                ? body.reason().trim() : "Hủy tại quầy tiếp đón";
        appointmentHandler.cancelLichHen(id, p.facilityId(), p.userId(), reason);
        return Map.of("ok", true, "id", id);
    }

    @PostMapping("/appointments/{id}/check-in")
    public TiepDon checkInAppointment(
            HttpServletRequest req,
            @PathVariable int id,
            @RequestBody CheckInAppointmentRequest body) throws SQLException {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        if (body == null || body.roomId() <= 0 || body.serviceId() <= 0) {
            throw new ApiException(400, "INVALID_CHECKIN", "Vui lòng chọn phòng khám và dịch vụ khám.");
        }
        int deptId = body.departmentId() > 0 ? body.departmentId() : p.departmentId();
        return appointmentHandler.recordDenKham(
                id, body.patientId(), body.doctorId(), p.facilityId(), deptId,
                body.roomId(), body.serviceId(), safe(body.reason()), p.userId(), LocalDate.now());
    }

    @GetMapping("/visits/{visitId}/slip")
    public PhieuDangKyKhamDTO getRegistrationSlip(HttpServletRequest req, @PathVariable int visitId) {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        KetQua<PhieuDangKyKhamDTO> res = slipHandler.handle(
                new GetPhieuDangKyKhamQuery(visitId, p.toPhanQuyenNguCanh(), p.toKiemToanTacNhanNguCanh()));
        if (res.isFailure()) {
            var err = res.getError().orElseThrow();
            throw new ApiException(404, err.ma(), err.thongDiep());
        }
        return res.valueOrThrow();
    }

    private static Map<Integer, RoomDutyInfo> loadTodayRoomDuties(int facilityId) throws SQLException {
        Map<Integer, RoomDutyInfo> map = new LinkedHashMap<>();
        String sql = "SELECT l.maPhongKham, ISNULL(pk.tenPhong, N'') AS tenPhong, l.maNhanVien, "
                + "LTRIM(RTRIM(CONCAT(ISNULL(nv.ho, N''), N' ', ISNULL(nv.ten, N'')))) AS hoTen, "
                + "ISNULL(ca.tenCa, N'Ca trực') AS tenCa, "
                + "CONVERT(VARCHAR(5), ca.gioBatDau, 108) AS sTime, "
                + "CONVERT(VARCHAR(5), ca.gioKetThuc, 108) AS eTime "
                + "FROM dbo.LichLamViec l "
                + "JOIN dbo.PhongKham pk ON pk.id = l.maPhongKham "
                + "JOIN dbo.NhanVien nv ON nv.id = l.maNhanVien "
                + "LEFT JOIN dbo.CaTruc ca ON ca.id = l.maCaTruc "
                + "WHERE l.isDeleted = 0 AND l.maCoSo = ? AND l.maPhongKham IS NOT NULL "
                + "AND l.ngayLamViec = CAST(GETDATE() AS DATE) "
                + "ORDER BY ca.gioBatDau ASC, l.id ASC";
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, facilityId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int rId = rs.getInt("maPhongKham");
                    String shift = safe(rs.getString("tenCa"));
                    String st = safe(rs.getString("sTime"));
                    String et = safe(rs.getString("eTime"));
                    if (!st.isEmpty() && !et.isEmpty()) shift = shift + " (" + st + "-" + et + ")";
                    map.putIfAbsent(rId, new RoomDutyInfo(
                            rId, safe(rs.getString("tenPhong")), rs.getInt("maNhanVien"),
                            safe(rs.getString("hoTen")), shift));
                }
            }
        }
        return map;
    }

    private static List<ExamServiceDto> loadExamServices() throws SQLException {
        List<ExamServiceDto> list = new ArrayList<>();
        String sql = "SELECT id, maDichVu, tenDichVu, ISNULL(donGia, 0) AS donGia, ISNULL(giaBHYT, 0) AS giaBHYT "
                + "FROM dbo.DanhMucDichVu WHERE hoatDong = 1 AND isDeleted = 0 AND loaiDichVu = 'KHAM_BENH' "
                + "ORDER BY tenDichVu";
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new ExamServiceDto(
                        rs.getInt("id"),
                        rs.getString("maDichVu"),
                        rs.getString("tenDichVu"),
                        rs.getBigDecimal("donGia"),
                        rs.getBigDecimal("giaBHYT")));
            }
        }
        return list;
    }

    private static GioiTinh parseGender(String raw) {
        if (raw == null) return GioiTinh.M;
        return switch (raw.trim().toUpperCase(Locale.ROOT)) {
            case "F", "NU", "NỮ" -> GioiTinh.F;
            case "O", "KHAC", "KHÁC" -> GioiTinh.O;
            default -> GioiTinh.M;
        };
    }

    private static boolean hasAnyVital(VitalsDto v) {
        return !safe(v.pulse()).isEmpty() || !safe(v.temp()).isEmpty() || !safe(v.sys()).isEmpty()
                || !safe(v.dia()).isEmpty() || !safe(v.resp()).isEmpty() || !safe(v.weight()).isEmpty()
                || !safe(v.height()).isEmpty() || !safe(v.spo2()).isEmpty();
    }

    private static String safe(String s) { return s == null ? "" : s.trim(); }
    private static String emptyToNull(String s) { return (s == null || s.isBlank()) ? null : s.trim(); }
}
