package vn.clinicmanagement.web.examination;

import jakarta.servlet.http.HttpServletRequest;
import vn.clinicmanagement.application.cls.request.YeuCauDichVuHandler;
import vn.clinicmanagement.application.cls.request.YeuCauDichVuCommand;
import vn.clinicmanagement.application.cls.cancel.CancelDichVuYeuCauHandler;
import vn.clinicmanagement.application.cls.cancel.CancelDichVuYeuCauCommand;
import vn.clinicmanagement.application.prescription.prescribe.PrescribeThuocHandler;
import vn.clinicmanagement.application.prescription.prescribe.PrescribeThuocCommand;
import vn.clinicmanagement.application.prescription.DonThuocMatHangDauVao;
import vn.clinicmanagement.application.prescription.approve.ApproveDonThuocHandler;
import vn.clinicmanagement.application.prescription.approve.ApproveDonThuocCommand;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.examination.complete.CompleteKhamHandler;
import vn.clinicmanagement.application.examination.complete.CompleteKhamCommand;
import vn.clinicmanagement.domain.common.enums.KetQuaDieuTri;
import org.springframework.web.bind.annotation.*;
import vn.clinicmanagement.application.examination.interfaces.IKhamBenhThaoTacHangDoiRepository;
import vn.clinicmanagement.application.examination.queue.KhamBenhHangDoiMatHang;
import vn.clinicmanagement.domain.common.enums.HuongXuTri;
import vn.clinicmanagement.domain.common.enums.LoaiMatHang;
import vn.clinicmanagement.domain.common.enums.TrangThaiDonThuoc;
import vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham;
import vn.clinicmanagement.domain.inventory.MatHang;
import vn.clinicmanagement.domain.inventory.TonKho;
import vn.clinicmanagement.domain.prescription.ChiTietDonThuoc;
import vn.clinicmanagement.domain.prescription.DonThuoc;
import vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.DanhMucDichVuRepository;
import vn.clinicmanagement.infrastructure.persistence.donthuoc.DonThuocRepository;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.khambenh.LuotKhamRepository;
import vn.clinicmanagement.infrastructure.persistence.khambenh.hangdoi.KhamBenhHangDoiRepository;
import vn.clinicmanagement.infrastructure.persistence.benhnhan.BenhNhanRepository;
import vn.clinicmanagement.infrastructure.persistence.hethong.KiemToanWriteRepository;
import vn.clinicmanagement.infrastructure.persistence.vienphi.hoadon.HoaDonRepository;
import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.billing.payer.ChangeChiTietHoaDonDoiTuongCommand;
import vn.clinicmanagement.application.examination.cancel.CancelLuotKhamCommand;
import vn.clinicmanagement.application.examination.interfaces.IMoLaiBenhAnRepository;
import vn.clinicmanagement.application.examination.lock.KhoaEMRCommand;
import vn.clinicmanagement.application.examination.start.StartKhamCommand;
import vn.clinicmanagement.application.examination.transfer.TransferLuotKhamCommand;
import vn.clinicmanagement.domain.examination.TransferLyDoMa;
import vn.clinicmanagement.infrastructure.persistence.kho.tonkho.KhoRepository;
import vn.clinicmanagement.infrastructure.persistence.tiepdon.TiepDonThongTinRepository;
import vn.clinicmanagement.web.common.ApiException;
import vn.clinicmanagement.web.security.HisAuthFilter;
import vn.clinicmanagement.web.security.HisSessionPrincipal;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/his/examination")
public class HisExaminationController {

    public record IcdItem(int id, String code, String name) {}

    public record MedicineOption(
            int id, String maItem, String tenItem, String hoatChat, String hamLuong,
            String donViCoBan, String quyCach, String duongDung, String bietDuoc,
            String maThuocBHYT, String maATC, String maVach,
            BigDecimal giaBan, BigDecimal tonKho, String huongDanMacDinh) {}

    public record VitalsPayload(
            String pulse, String temp, String sys, String dia, String resp,
            String weight, String height, String bmi, String spo2) {}

    public record SaveClinicalRequest(
            String quaTrinhBenhLy,
            String tienSuBanThan,
            String tienSuGiaDinh,
            String khamToanThan,
            String khamBoPhan,
            String tomTatBenhAn,
            String huongDieuTri,
            String loiDanBacSi,
            Integer primaryIcdId,
            String primaryDiagnosisText,
            String secondaryDiagnosisText,
            String huongXuTri,
            String ngayHenTaiKham,
            VitalsPayload vitals,
            String ketQuaDieuTri, Integer departmentId, String referralDestination, String referralReason) {}

    /** {@code roomId}: null thì lấy phòng đã dùng gần nhất cho dịch vụ này, 0 là làm tại khoa của lượt khám. */
    public record AddOrderRequest(int serviceId, String note, Integer roomId) {}

    public record RxLineInput(
            int itemId,
            BigDecimal soLuongKe,
            String duongDung,
            BigDecimal sang,
            BigDecimal trua,
            BigDecimal chieu,
            BigDecimal toi,
            Integer soNgay,
            String huongDan,
            BigDecimal donGiaKe) {}

    public record SavePrescriptionRequest(String ghiChu, String loiDan, List<RxLineInput> lines, boolean confirmWarnings) {}

    private final KhamBenhHangDoiRepository queueRepo;
    private final LuotKhamHandlers luot;
    private final BenhNhanRepository patientRepo;
    private final KiemToanWriteRepository audit;
    private final HoaDonRepository invoiceRepo;
    private final LuotKhamRepository visitRepo;
    private final DonThuocRepository rxRepo;
    private final KhoRepository khoRepo;
    private final JdbcGiaoDichQuanLy txManager;
    private final YeuCauDichVuHandler orderHandler;
    private final CancelDichVuYeuCauHandler cancelOrderHandler;
    private final PrescribeThuocHandler prescribeHandler;
    private final ApproveDonThuocHandler approveRxHandler;
    private final CompleteKhamHandler completeHandler;

    public HisExaminationController(
            KhamBenhHangDoiRepository queueRepo,
            JdbcConnectionProvider connections,
            LuotKhamRepository visitRepo,
            DonThuocRepository rxRepo,
            KhoRepository khoRepo,
            JdbcGiaoDichQuanLy txManager,
            YeuCauDichVuHandler orderHandler,
            CancelDichVuYeuCauHandler cancelOrderHandler,
            PrescribeThuocHandler prescribeHandler, ApproveDonThuocHandler approveRxHandler, CompleteKhamHandler completeHandler,
            LuotKhamHandlers luot, KiemToanWriteRepository audit, HoaDonRepository invoiceRepo) {
        this.queueRepo = queueRepo;
        this.luot = luot;
        this.audit = audit;
        this.invoiceRepo = invoiceRepo;
        this.patientRepo = new BenhNhanRepository(connections);
        this.visitRepo = visitRepo;
        this.rxRepo = rxRepo;
        this.khoRepo = khoRepo;
        this.txManager = txManager;
        this.orderHandler = orderHandler;
        this.cancelOrderHandler = cancelOrderHandler;
        this.prescribeHandler = prescribeHandler;
        this.approveRxHandler = approveRxHandler;
        this.completeHandler = completeHandler;
    }

    @GetMapping("/queue")
    public Map<String, Object> queue(
            HttpServletRequest req,
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to,
            @RequestParam(defaultValue = "ALL") String status,
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "50") int pageSize) {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        LocalDate fromDate = (from == null || from.isBlank()) ? LocalDate.now().minusDays(3) : LocalDate.parse(from);
        LocalDate toDate = (to == null || to.isBlank()) ? LocalDate.now() : LocalDate.parse(to);

        String effectiveRole = "ADMIN".equalsIgnoreCase(p.roleCode()) ? "ADMIN" : "DOCTOR";
        List<KhamBenhHangDoiMatHang> raw = queueRepo.getHangDoiKhamBenhTheoTieuChi(
                p.facilityId(), p.userId(), effectiveRole, p.departmentId(), 0, fromDate, toDate);
        if ("DOCTOR".equalsIgnoreCase(p.roleCode())) {
            // Lượt tiếp đón chưa gán bác sĩ phải hiện cho bác sĩ cùng khoa, nếu không sẽ không ai gọi khám.
            raw = new ArrayList<>(raw);
            queueRepo.getHangDoiTrongPhamVi(p.facilityId(), p.userId(), p.departmentId(), 0, fromDate, toDate, true).stream()
                    .filter(item -> item.hangCho() != null && item.hangCho().idBacSi() == 0 && "CHO_KHAM".equals(item.trangThaiLuotKham()))
                    .forEach(raw::add);
        }

        String kw = keyword.trim().toLowerCase(Locale.ROOT);
        List<KhamBenhHangDoiMatHang> filtered = raw.stream().filter(item -> {
            if (!"ALL".equalsIgnoreCase(status) && item.trangThaiLuotKham() != null
                    && !item.trangThaiLuotKham().equalsIgnoreCase(status)) {
                return false;
            }
            if (!kw.isEmpty()) {
                String hay = (safe(item.maBenhNhan()) + " " + safe(item.hoTen()) + " "
                        + safe(item.tenPhongKham()) + " " + safe(item.lyDo())).toLowerCase(Locale.ROOT);
                return hay.contains(kw);
            }
            return true;
        }).toList();

        int safePage = Math.max(1, page);
        int safeSize = Math.max(1, Math.min(200, pageSize));
        int fromIdx = Math.min((safePage - 1) * safeSize, filtered.size());
        int toIdx = Math.min(fromIdx + safeSize, filtered.size());

        return Map.of(
                "items", filtered.subList(fromIdx, toIdx),
                "total", filtered.size(),
                "page", safePage,
                "pageSize", safeSize
        );
    }

    @GetMapping("/visits/{visitId}")
    public Map<String, Object> getVisitDetail(HttpServletRequest req, @PathVariable int visitId) throws SQLException {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        luot.thaoTac().yeuCauXemBenhAn();
        Map<String, Object> visit = loadVisitRow(visitId, p.facilityId());
        if (visit == null) {
            throw new ApiException(404, "VISIT_NOT_FOUND", "Không tìm thấy lượt khám #" + visitId);
        }
        var diagnoses = loadDiagnoses(visitId);
        var vitals = loadLatestVitals(visitId);
        var orders = loadOrders(visitId);
        var prescriptions = loadPrescriptions(visitId);

        return Map.of(
                "visit", visit,
                "diagnoses", diagnoses,
                "vitals", vitals,
                "orders", orders,
                "prescriptions", prescriptions,
                "allergies", patientRepo.getDiUngDaBiet(resolvePatientId(visitId, p.facilityId()))
        );
    }

    @PostMapping("/visits/{visitId}/start")
    public Map<String, Object> startVisit(HttpServletRequest req, @PathVariable int visitId) throws SQLException {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        startIfWaiting(p, visitId);
        return getVisitDetail(req, visitId);
    }

    @PutMapping("/visits/{visitId}/clinical")
    public Map<String, Object> saveClinical(
            HttpServletRequest req,
            @PathVariable int visitId,
            @RequestBody SaveClinicalRequest body) throws SQLException {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        if (body == null) throw new ApiException(400, "INVALID_BODY", "Thiếu dữ liệu khám lâm sàng.");
        var current = visitRepo.findTheoId(visitId).filter(visit -> visit.getMaCoSo() == p.facilityId())
                .orElseThrow(() -> new ApiException(404, "VISIT_NOT_FOUND", "Không tìm thấy lượt khám."));
        if (current.isEmrLocked() || current.getTrangThai() == TrangThaiLuotKham.HOAN_THANH
                || current.getTrangThai() == TrangThaiLuotKham.DA_HUY) {
            throw new ApiException(409, "VISIT_NOT_EDITABLE", "Cần mở lại lượt khám trước khi sửa bệnh án.");
        }
        if (current.getTrangThai() == TrangThaiLuotKham.CHO_KHAM) startIfWaiting(p, visitId);
        luot.thaoTac().yeuCauSuaBenhAn(visitId);

        String outcomeCode = current.getKetQuaDieuTri() == null ? null : current.getKetQuaDieuTri().name();
        if (body.ketQuaDieuTri() != null && !body.ketQuaDieuTri().isBlank()) {
            try { outcomeCode = KetQuaDieuTri.valueOf(body.ketQuaDieuTri()).name(); }
            catch (IllegalArgumentException error) { throw new ApiException(400, "INVALID_OUTCOME", "Kết quả điều trị không hợp lệ."); }
        }
        try (Connection conn = SqlConnection.getConnection()) {
            String sql = "UPDATE dbo.LuotKham SET maBacSi = COALESCE(maBacSi, ?), "
                    + "trangThai = CASE WHEN trangThai = 'CHO_KHAM' THEN 'DANG_KHAM' ELSE trangThai END, "
                    + "thoiGianBatDauKham = COALESCE(thoiGianBatDauKham, GETDATE()), "
                    + "quaTrinhBenhLy = ?, tienSuBanThan = ?, tienSuGiaDinh = ?, "
                    + "khamToanThan = ?, khamBoPhan = ?, tomTatBenhAn = ?, "
                    + "huongDieuTri = ?, loiDanBacSi = ?, huongXuTri = ?, ngayHenTaiKham = ?, ketQuaDieuTri = ?, "
                    + "updatedAt = GETDATE() WHERE id = ? AND maCoSo = ? AND isDeleted = 0";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, p.userId());
                ps.setString(2, body.quaTrinhBenhLy());
                ps.setString(3, body.tienSuBanThan());
                ps.setString(4, body.tienSuGiaDinh());
                ps.setString(5, body.khamToanThan());
                ps.setString(6, body.khamBoPhan());
                ps.setString(7, body.tomTatBenhAn());
                ps.setString(8, body.huongDieuTri());
                ps.setString(9, body.loiDanBacSi());
                ps.setString(10, parseDisposition(body.huongXuTri()));
                if (body.ngayHenTaiKham() != null && !body.ngayHenTaiKham().isBlank()) {
                    ps.setDate(11, java.sql.Date.valueOf(LocalDate.parse(body.ngayHenTaiKham().trim())));
                } else {
                    ps.setNull(11, java.sql.Types.DATE);
                }
                ps.setString(12, outcomeCode);
                ps.setInt(13, visitId);
                ps.setInt(14, p.facilityId());
                if (ps.executeUpdate() == 0) {
                    throw new ApiException(404, "VISIT_NOT_FOUND", "Không tìm thấy lượt khám #" + visitId);
                }
            }

            // Upsert primary diagnosis
            if (body.primaryDiagnosisText() != null && !body.primaryDiagnosisText().isBlank()) {
                upsertDiagnosis(conn, visitId, body.primaryIcdId(), body.primaryDiagnosisText().trim(), true, p.userId());
            }
            if (body.secondaryDiagnosisText() != null && !body.secondaryDiagnosisText().isBlank()) {
                upsertDiagnosis(conn, visitId, null, body.secondaryDiagnosisText().trim(), false, p.userId());
            }
        }

        if (body.vitals() != null) {
            VitalsPayload v = body.vitals();
            if (!safe(v.pulse()).isEmpty() || !safe(v.temp()).isEmpty() || !safe(v.sys()).isEmpty()
                    || !safe(v.dia()).isEmpty() || !safe(v.resp()).isEmpty() || !safe(v.weight()).isEmpty()
                    || !safe(v.height()).isEmpty() || !safe(v.spo2()).isEmpty()) {
                TiepDonThongTinRepository.saveSinhHieu(
                        visitId, v.pulse(), v.temp(), v.sys(), v.dia(), v.resp(), v.weight(), v.height(), v.bmi(), v.spo2());
            }
        }
        ghiNhatKy(p, KiemToanHanhDongMa.EMR_UPDATED, visitId);
        return getVisitDetail(req, visitId);
    }

    @PostMapping("/visits/{visitId}/complete")
    public Map<String, Object> completeVisit(
            HttpServletRequest req,
            @PathVariable int visitId,
            @RequestBody(required = false) SaveClinicalRequest body) throws SQLException {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        if (body != null) {
            saveClinical(req, visitId, body);
        }
        var visit = visitRepo.findTheoId(visitId).filter(row -> row.getMaCoSo() == p.facilityId())
                .orElseThrow(() -> new ApiException(404, "VISIT_NOT_FOUND", "Không tìm thấy lượt khám."));
        KetQuaDieuTri outcome = visit.getKetQuaDieuTri() == null ? KetQuaDieuTri.DO_GIAM : visit.getKetQuaDieuTri();
        if (body != null && body.ketQuaDieuTri() != null && !body.ketQuaDieuTri().isBlank()) {
            try { outcome = KetQuaDieuTri.valueOf(body.ketQuaDieuTri()); }
            catch (IllegalArgumentException error) { throw new ApiException(400, "INVALID_OUTCOME", "Kết quả điều trị không hợp lệ."); }
        }
        var command = new CompleteKhamCommand(visitId, visit.getMaBacSi() == null ? p.userId() : visit.getMaBacSi(),
                outcome, visit.getHuongXuTri(), visit.getLoiDanBacSi(), visit.getNgayHenTaiKham(),
                null, visit.getHinhThucDieuTri(), visit.getHuongDieuTri(), null,
                p.toPhanQuyenNguCanh(), p.toKiemToanTacNhanNguCanh());
        if (body != null) command = command.withDestination(body.departmentId(), body.referralDestination(), body.referralReason());
        var result = completeHandler.handle(command);
        if (result.isFailure()) {
            var error = result.getError().orElseThrow();
            throw new ApiException(400, error.ma(), error.thongDiep());
        }
        return getVisitDetail(req, visitId);
    }

    @GetMapping("/catalog/treatment-departments")
    public List<?> treatmentDepartments(HttpServletRequest request) {
        return queueRepo.getDanhSachKhoaDieuTri(HisAuthFilter.requirePrincipal(request).facilityId());
    }

    @GetMapping("/catalog/icd")
    public List<IcdItem> searchIcd(@RequestParam(defaultValue = "") String keyword) throws SQLException {
        String kw = keyword.trim();
        String sql = kw.isEmpty()
                ? "SELECT TOP 40 id, maICD, tenBenh FROM dbo.ICD WHERE isDeleted = 0 ORDER BY maICD"
                : "SELECT TOP 40 id, maICD, tenBenh FROM dbo.ICD WHERE isDeleted = 0 AND (maICD LIKE ? OR tenBenh LIKE ?) ORDER BY maICD";
        List<IcdItem> list = new ArrayList<>();
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (!kw.isEmpty()) {
                String like = "%" + kw + "%";
                ps.setString(1, like);
                ps.setString(2, like);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new IcdItem(rs.getInt(1), safe(rs.getString(2)), safe(rs.getString(3))));
                }
            }
        }
        return list;
    }

    @GetMapping("/catalog/services")
    public List<?> listClsServices(@RequestParam(defaultValue = "") String keyword) throws SQLException {
        var all = DanhMucDichVuRepository.getDanhMuc();
        String kw = normalize(keyword);
        if (kw.isEmpty()) return all;
        return all.stream()
                .filter(s -> normalize(s.code() + " " + s.name() + " " + s.group()).contains(kw))
                .toList();
    }

    @GetMapping("/catalog/medicines")
    public List<MedicineOption> searchMedicines(@RequestParam(defaultValue = "") String keyword) {
        List<MatHang> items = khoRepo.findMatHang(null, Boolean.TRUE);
        String[] tokens = normalize(keyword).isEmpty() ? new String[0] : normalize(keyword).split("\\s+");
        List<MedicineOption> result = new ArrayList<>();
        for (MatHang mh : items) {
            if (mh.getLoaiItem() != LoaiMatHang.THUOC || !mh.isHoatDong()) continue;
            if (tokens.length > 0) {
                String hay = normalize(safe(mh.getMaItem()) + " " + safe(mh.getTenItem()) + " "
                        + safe(mh.getHoatChat()) + " " + safe(mh.getBietDuoc()) + " "
                        + safe(mh.getMaThuocBHYT()) + " " + safe(mh.getMaATC()) + " " + safe(mh.getMaVach()));
                boolean allMatch = true;
                for (String tk : tokens) {
                    if (!hay.contains(tk)) { allMatch = false; break; }
                }
                if (!allMatch) continue;
            }
            BigDecimal stock = BigDecimal.ZERO;
            if (mh.getTonKhos() != null) {
                for (TonKho tk : mh.getTonKhos()) {
                    if (tk != null && tk.getSoLuongTon() != null) stock = stock.add(tk.getSoLuongTon());
                }
            }
            result.add(new MedicineOption(
                    mh.getId() != null ? mh.getId() : 0,
                    safe(mh.getMaItem()), safe(mh.getTenItem()), safe(mh.getHoatChat()),
                    safe(mh.getHamLuong()), safe(mh.getDonViCoBan()), safe(mh.getQuyCachDongGoi()),
                    safe(mh.getDuongDung()), safe(mh.getBietDuoc()), safe(mh.getMaThuocBHYT()),
                    safe(mh.getMaATC()), safe(mh.getMaVach()),
                    mh.getGiaBanMacDinh() != null ? mh.getGiaBanMacDinh() : BigDecimal.ZERO,
                    stock,
                    ""
            ));
            if (result.size() >= 60) break;
        }
        return result;
    }

    @PostMapping("/visits/{visitId}/orders")
    public Map<String, Object> addClsOrder(
            HttpServletRequest req,
            @PathVariable int visitId,
            @RequestBody AddOrderRequest body) throws SQLException {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        if (body == null || body.serviceId() <= 0) {
            throw new ApiException(400, "INVALID_SERVICE", "Vui lòng chọn dịch vụ cận lâm sàng.");
        }
        Integer phong = body.roomId() == null ? phongGanNhat(body.serviceId(), p.facilityId()) : body.roomId() > 0 ? body.roomId() : null;
        var result = orderHandler.handle(new YeuCauDichVuCommand(visitId, body.serviceId(),
                BigDecimal.ONE, phong, safe(body.note()), p.toPhanQuyenNguCanh(), p.toKiemToanTacNhanNguCanh()));
        if (result.isFailure()) {
            var error = result.getError().orElseThrow();
            throw new ApiException(400, error.ma(), error.thongDiep());
        }
        return Map.of("ok", true, "orders", loadOrders(visitId));
    }

    /** Thiếu phòng thực hiện thì chỉ kỹ thuật viên cùng khoa với lượt khám thấy phiếu. */
    private static Integer phongGanNhat(int serviceId, int facilityId) throws SQLException {
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT TOP 1 cd.maPhongThucHien FROM dbo.ChiDinhDichVu cd "
                     + "JOIN dbo.PhongKham p ON p.id = cd.maPhongThucHien AND p.isDeleted = 0 AND p.hoatDong = 1 "
                     + "JOIN dbo.Khoa k ON k.id = p.maKhoa AND k.isDeleted = 0 AND k.hoatDong = 1 AND k.maCoSo = ? "
                     + "WHERE cd.maDichVu = ? AND cd.isDeleted = 0 ORDER BY cd.id DESC")) {
            ps.setInt(1, facilityId);
            ps.setInt(2, serviceId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? rs.getInt(1) : null; }
        }
    }

    @DeleteMapping("/visits/{visitId}/orders/{orderId}")
    public Map<String, Object> cancelClsOrder(
            HttpServletRequest req,
            @PathVariable int visitId,
            @PathVariable int orderId) throws SQLException {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        var order = loadOrders(visitId).stream().filter(row -> Objects.equals(row.get("id"), orderId)).findFirst();
        if (loadVisitRow(visitId, p.facilityId()) == null || order.isEmpty()) {
            throw new ApiException(404, "ORDER_NOT_FOUND", "Không tìm thấy chỉ định của lượt khám.");
        }
        var result = cancelOrderHandler.handle(new CancelDichVuYeuCauCommand(orderId, "Hủy chỉ định trên Web HIS",
                p.toPhanQuyenNguCanh(), p.toKiemToanTacNhanNguCanh()));
        if (result.isFailure()) {
            var error = result.getError().orElseThrow();
            throw new ApiException(400, error.ma(), error.thongDiep());
        }
        return Map.of("ok", true, "orders", loadOrders(visitId));
    }

    @PostMapping("/visits/{visitId}/prescriptions")
    public Map<String, Object> savePrescription(
            HttpServletRequest req,
            @PathVariable int visitId,
            @RequestBody SavePrescriptionRequest body) throws SQLException {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        if (body == null || body.lines() == null || body.lines().isEmpty()) {
            throw new ApiException(400, "EMPTY_RX", "Đơn thuốc phải có ít nhất 1 thuốc.");
        }
        var lines = body.lines().stream().map(line -> new DonThuocMatHangDauVao(
                line.itemId(), line.soLuongKe(), line.donGiaKe(), "", safe(line.duongDung()), "",
                line.soNgay(), line.sang(), line.trua(), line.chieu(), line.toi(), safe(line.huongDan()))).toList();
        var result = txManager.inTransaction(() -> {
            var prescribed = prescribeHandler.handle(new PrescribeThuocCommand(visitId, p.userId(), p.facilityId(),
                    null, safe(body.ghiChu()), safe(body.loiDan()), body.confirmWarnings(), lines,
                    p.toPhanQuyenNguCanh(), p.toKiemToanTacNhanNguCanh()));
            if (prescribed.isFailure()) {
                var error = prescribed.getError().orElseThrow();
                return KetQua.<Integer>failure(error.ma(), error.thongDiep());
            }
            int prescriptionId = prescribed.valueOrThrow().idDonThuoc();
            var approved = approveRxHandler.handle(new ApproveDonThuocCommand(prescriptionId, p.userId(),
                    p.toPhanQuyenNguCanh(), p.toKiemToanTacNhanNguCanh()));
            if (approved.isFailure()) {
                var error = approved.getError().orElseThrow();
                return KetQua.<Integer>failure(error.ma(), error.thongDiep());
            }
            return KetQua.success(prescriptionId);
        });
        if (result.isFailure()) {
            var error = result.getError().orElseThrow();
            // 409: đơn hợp lệ nhưng cần bác sĩ đọc cảnh báo và xác nhận rồi gửi lại.
            boolean canhBao = error.ma().endsWith("_WARNING");
            throw new ApiException(canhBao ? 409 : 400, error.ma(), error.thongDiep());
        }
        return Map.of("ok", true, "prescriptionId", result.valueOrThrow(),
                "prescriptions", loadPrescriptions(visitId));
    }

    @PostMapping("/visits/{visitId}/lock-emr")
    public Map<String, Object> lockEmr(HttpServletRequest req, @PathVariable int visitId) throws SQLException {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        String sig = "EMR-" + visitId + "-" + p.fullName() + "-" + LocalDateTime.now().toString().substring(0, 19);
        orThrow(luot.lock().handle(new KhoaEMRCommand(visitId, p.userId(), sig, p.toPhanQuyenNguCanh(), p.toKiemToanTacNhanNguCanh())));
        return getVisitDetail(req, visitId);
    }

    // ---- Patient Queue Right-Click Context Menu Endpoints (1:1 Swing BenhNhanHangDoiNguCanhMenu) ----

    @GetMapping("/rooms")
    public List<Map<String, Object>> listActiveRooms(HttpServletRequest req) throws SQLException {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        List<Map<String, Object>> list = new ArrayList<>();
        String sql = "SELECT pk.id, pk.tenPhong, pk.maKhoa, ISNULL(k.tenKhoa, N'') AS tenKhoa "
                + "FROM dbo.PhongKham pk JOIN dbo.Khoa k ON k.id = pk.maKhoa "
                + "WHERE k.maCoSo = ? AND pk.isDeleted = 0 AND ISNULL(pk.hoatDong, 1) = 1 "
                + "AND pk.tenPhong NOT LIKE N'%VIP 88%' "
                + "ORDER BY k.tenKhoa, pk.tenPhong";
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, p.facilityId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", rs.getInt("id"));
                    m.put("maPhong", "PK-" + rs.getInt("id"));
                    m.put("tenPhong", safe(rs.getString("tenPhong")));
                    m.put("maKhoa", rs.getInt("maKhoa"));
                    m.put("tenKhoa", safe(rs.getString("tenKhoa")));
                    list.add(m);
                }
            }
        }
        return list;
    }

    @PostMapping("/visits/{visitId}/call")
    public Map<String, Object> callPatientIntoRoom(HttpServletRequest req, @PathVariable int visitId) {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        orThrow(nhanRoi(visitId, () -> {
            luot.thaoTac().callBenhNhanVaoPhong(visitId, p.facilityId(), p.userId());
            return KetQua.success(visitId);
        }));
        return Map.of("ok", true, "visitId", visitId);
    }

    @GetMapping("/visits/{visitId}/history")
    public List<Map<String, Object>> visitHistory(HttpServletRequest req, @PathVariable int visitId) throws SQLException {
        luot.thaoTac().yeuCauXemBenhAn();
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        int patientId = resolvePatientId(visitId, p.facilityId());
        var rows = luot.thaoTac().getLichSuTaiKham(patientId, p.facilityId());
        List<Map<String, Object>> out = new ArrayList<>();
        for (var r : rows) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("idLuotKham", r.idLuotKham());
            m.put("maLuotKham", safe(r.maLuotKham()));
            m.put("thoiDiemKham", r.thoiDiemKham() != null ? r.thoiDiemKham().toString().replace('T', ' ').substring(0, 16) : "");
            m.put("tenPhong", safe(r.tenPhong()));
            m.put("chanDoan", safe(r.chanDoan()));
            m.put("trangThai", safe(r.trangThai()));
            out.add(m);
        }
        return out;
    }

    private static <T> T orThrow(KetQua<T> result) {
        if (result.isFailure()) {
            var error = result.getError().orElseThrow();
            boolean tuChoi = Set.of("AUTHORIZATION_DENIED", "AUTH_ACCESS_DENIED", "SCOPE_MISMATCH", "DOCTOR_MISMATCH").contains(error.ma());
            throw new ApiException(tuChoi ? 403 : 400, error.ma(), error.thongDiep());
        }
        return result.valueOrThrow();
    }

    /** Lượt chờ khám chưa có bác sĩ thì người mở nhận lượt đó trước khi bắt đầu. */
    private void startIfWaiting(HisSessionPrincipal p, int visitId) {
        var visit = visitRepo.findTheoId(visitId).filter(v -> v.getMaCoSo() == p.facilityId())
                .orElseThrow(() -> new ApiException(404, "VISIT_NOT_FOUND", "Không tìm thấy lượt khám #" + visitId));
        if (visit.getTrangThai() != TrangThaiLuotKham.CHO_KHAM) return;
        int doctorId = visit.getMaBacSi() == null ? p.userId() : visit.getMaBacSi();
        orThrow(nhanRoi(visitId, () -> luot.start().handle(
                new StartKhamCommand(visitId, doctorId, p.toPhanQuyenNguCanh(), p.toKiemToanTacNhanNguCanh()))));
    }

    /** Nhận lượt chưa có bác sĩ và làm việc tiếp theo trong một giao dịch; việc sau lỗi thì trả lượt về cho cả khoa. */
    private <T> KetQua<T> nhanRoi(int visitId, java.util.function.Supplier<KetQua<T>> viec) {
        return txManager.inTransaction(() -> {
            try {
                luot.thaoTac().nhanLuotChuaPhanCong(visitId);
                return viec.get();
            } catch (SecurityException ex) {
                return KetQua.failure("AUTHORIZATION_DENIED", ex.getMessage());
            } catch (IllegalStateException | IllegalArgumentException ex) {
                if (ex.getCause() != null) throw ex;
                return KetQua.failure("VISIT_ACTION_FAILED", ex.getMessage());
            }
        });
    }

    private void ghiNhatKy(HisSessionPrincipal p, KiemToanHanhDongMa action, int visitId) {
        vn.clinicmanagement.application.audit.support.GhiNhatKyKiemToan.appendIndependent(audit, p.toPhanQuyenNguCanh(), p.toKiemToanTacNhanNguCanh(),
                action, KiemToanTaiNguyenLoai.VISIT, visitId, vn.clinicmanagement.application.audit.model.KiemToanKetQua.SUCCESS, null);
    }

    /** Nối vào ghiChuTiepDon (tối đa 500 ký tự), bỏ phần cũ nhất khi tràn. */
    private static void appendReceptionNote(int visitId, HisSessionPrincipal p, String note) throws SQLException {
        String text = note.length() > 500 ? note.substring(0, 500) : note;
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "UPDATE dbo.LuotKham SET ghiChuTiepDon = RIGHT(CASE WHEN ISNULL(LTRIM(RTRIM(ghiChuTiepDon)), N'') = N'' THEN ? ELSE ghiChuTiepDon + N' | ' + ? END, 500) "
                             + "WHERE id = ? AND maCoSo = ? AND isDeleted = 0")) {
            ps.setString(1, text);
            ps.setString(2, text);
            ps.setInt(3, visitId);
            ps.setInt(4, p.facilityId());
            ps.executeUpdate();
        }
    }

    /** Đổi đối tượng lượt khám thì các dòng đã lên hóa đơn phải tính lại theo đối tượng mới. */
    private KetQua<Integer> repriceInvoice(int visitId, HisSessionPrincipal p, String payer) {
        int count = 0;
        for (var invoice : invoiceRepo.getHoaDonTheoLuotKham(visitId).stream().toList()) {
            for (var line : List.copyOf(invoice.getChiTietHoaDons())) {
                if (line == null || line.isDeleted() || line.getId() == null || payer.equals(line.getDoiTuongThanhToan())) continue;
                var changed = luot.payer().handle(new ChangeChiTietHoaDonDoiTuongCommand(invoice.getId(), line.getId(), payer,
                        p.toPhanQuyenNguCanh(), p.toKiemToanTacNhanNguCanh()));
                if (changed.isFailure()) {
                    var error = changed.getError().orElseThrow();
                    // Dịch vụ không có giá BHYT vẫn do bệnh nhân tự trả, không chặn việc đổi đối tượng.
                    if ("BHYT_PRICE_MISSING".equals(error.ma())) continue;
                    return KetQua.failure(error.ma(), error.thongDiep());
                }
                count++;
            }
        }
        return KetQua.success(count);
    }

    @PostMapping("/visits/{visitId}/transfer-room")
    public Map<String, Object> transferRoom(
            HttpServletRequest req,
            @PathVariable int visitId,
            @RequestBody Map<String, Object> body) throws SQLException {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        int targetRoomId = body.get("roomId") instanceof Number n ? n.intValue() : 0;
        String note = body.get("note") != null ? body.get("note").toString().trim() : "";
        if (targetRoomId <= 0) {
            throw new ApiException(400, "INVALID_ROOM", "Vui lòng chọn phòng khám đích.");
        }
        orThrow(nhanRoi(visitId, () -> luot.transfer().handle(new TransferLuotKhamCommand(visitId, targetRoomId, TransferLyDoMa.CLINIC_LOAD_BALANCING,
                note.isEmpty() ? null : note, p.toPhanQuyenNguCanh(), p.toKiemToanTacNhanNguCanh()))));
        String newRoomName = "", newDeptName = "";
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT pk.tenPhong, k.tenKhoa FROM dbo.PhongKham pk JOIN dbo.Khoa k ON k.id = pk.maKhoa WHERE pk.id = ?")) {
            ps.setInt(1, targetRoomId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) { newRoomName = safe(rs.getString(1)); newDeptName = safe(rs.getString(2)); }
            }
        }
        appendReceptionNote(visitId, p, "[Chuyển phòng → " + newRoomName + (note.isEmpty() ? "" : ": " + note) + "]");
        return Map.of("ok", true, "visitId", visitId, "newRoomName", newRoomName, "newDeptName", newDeptName);
    }

    @PostMapping("/visits/{visitId}/move-today")
    public Map<String, Object> moveVisitToToday(HttpServletRequest req, @PathVariable int visitId) {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        try {
            var res = luot.thaoTac().moveLuotKhamVeHomNay(visitId, p.facilityId(), p.userId());
            return Map.of(
                    "ok", true,
                    "alreadyToday", res.daThucHienHomNay(),
                    "newDate", res.ngayKhamMoi() != null ? res.ngayKhamMoi().toString() : LocalDate.now().toString(),
                    "newQueueNo", safe(res.hienThiHangDoiMoi()));
        } catch (SecurityException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new ApiException(400, "MOVE_TODAY_FAILED", ex.getMessage());
        }
    }

    @PostMapping("/visits/{visitId}/book-reexam")
    public Map<String, Object> bookReexam(
            HttpServletRequest req,
            @PathVariable int visitId,
            @RequestBody Map<String, Object> body) throws SQLException {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        int patientId = resolvePatientId(visitId, p.facilityId());
        String dateStr = body.get("date") != null ? body.get("date").toString().trim() : "";
        String reason = body.get("reason") != null ? body.get("reason").toString().trim() : "Tái khám";
        if (dateStr.isEmpty()) {
            throw new ApiException(400, "INVALID_DATE", "Vui lòng chọn ngày hẹn tái khám.");
        }
        LocalDate d = LocalDate.parse(dateStr);
        try {
            luot.thaoTac().bookLichTaiKham(visitId, patientId, p.userId(), p.facilityId(), d.atTime(8, 0), reason);
            return Map.of("ok", true, "date", dateStr);
        } catch (SecurityException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new ApiException(400, "BOOK_REEXAM_FAILED", ex.getMessage());
        }
    }

    @GetMapping("/visits/{visitId}/guardian")
    public Map<String, Object> getGuardian(HttpServletRequest req, @PathVariable int visitId) throws SQLException {
        luot.thaoTac().yeuCauXemBenhAn();
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        int patientId = resolvePatientId(visitId, p.facilityId());
        var g = luot.thaoTac().getThongTinNguoiGiamHo(patientId);
        return Map.of(
                "tenNguoiLienHe", g != null ? safe(g.tenNguoiLienHe()) : "",
                "soDienThoaiLienHe", g != null ? safe(g.soDienThoaiLienHe()) : "");
    }

    @PutMapping("/visits/{visitId}/guardian")
    public Map<String, Object> updateGuardian(
            HttpServletRequest req,
            @PathVariable int visitId,
            @RequestBody Map<String, String> body) throws SQLException {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        int patientId = resolvePatientId(visitId, p.facilityId());
        var info = new IKhamBenhThaoTacHangDoiRepository.GuardianInfo(
                safe(body.get("tenNguoiLienHe")).trim(),
                safe(body.get("soDienThoaiLienHe")).trim());
        luot.thaoTac().updateThongTinNguoiGiamHo(patientId, info, p.userId());
        return Map.of("ok", true);
    }

    @GetMapping("/visits/{visitId}/note")
    public Map<String, Object> getVisitNote(HttpServletRequest req, @PathVariable int visitId) {
        luot.thaoTac().yeuCauXemBenhAn();
        HisAuthFilter.requirePrincipal(req);
        String note = luot.thaoTac().getGhiChuLuotKham(visitId);
        return Map.of("note", safe(note));
    }

    @PutMapping("/visits/{visitId}/note")
    public Map<String, Object> updateVisitNote(
            HttpServletRequest req,
            @PathVariable int visitId,
            @RequestBody Map<String, String> body) {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        luot.thaoTac().updateGhiChuLuotKham(visitId, safe(body.get("note")).trim(), p.userId());
        return Map.of("ok", true);
    }

    @PostMapping("/visits/{visitId}/reopen")
    public Map<String, Object> reopenVisit(HttpServletRequest req, @PathVariable int visitId,
            @RequestBody(required = false) Map<String, String> body) throws SQLException {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        String reason = body == null ? "" : safe(body.get("reason"));
        if (reason.isEmpty()) {
            throw new ApiException(400, "REASON_REQUIRED", "Vui lòng nhập lý do mở lại bệnh án.");
        }
        switch (luot.reopen().reopenBenhAn(visitId, p.toPhanQuyenNguCanh(), IMoLaiBenhAnRepository.CheDo.XU_TRI_LAI)) {
            case DA_MO -> {
                ghiNhatKy(p, KiemToanHanhDongMa.EMR_REOPENED, visitId);
                appendReceptionNote(visitId, p, "[Mở lại bệnh án: " + reason + "]");
            }
            case DA_TIEP_NHAN_DIEU_TRI -> throw new ApiException(409, "INTAKE_ALREADY_ACCEPTED", "Khoa điều trị đã tiếp nhận, không thể mở lại lượt khám nguồn.");
            default -> throw new ApiException(409, "REOPEN_FAILED", "Lượt khám chưa hoàn thành hoặc nằm ngoài khoa đang làm việc.");
        }
        return Map.of("ok", true, "visitId", visitId);
    }

    @PostMapping("/visits/{visitId}/cancel-reception")
    public Map<String, Object> cancelReception(
            HttpServletRequest req,
            @PathVariable int visitId,
            @RequestBody Map<String, String> body) throws SQLException {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        String reason = safe(body.get("reason")).trim();
        if (reason.isEmpty()) {
            throw new ApiException(400, "REASON_REQUIRED", "Vui lòng nhập lý do hủy tiếp đón.");
        }
        orThrow(luot.cancel().handle(new CancelLuotKhamCommand(visitId, reason, p.toPhanQuyenNguCanh(), p.toKiemToanTacNhanNguCanh())));
        return Map.of("ok", true, "visitId", visitId);
    }

    @GetMapping("/visits/{visitId}/card")
    public Map<String, Object> getPatientCard(HttpServletRequest req, @PathVariable int visitId) {
        luot.thaoTac().yeuCauXemBenhAn();
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        var d = luot.thaoTac().getThongTinTheBenhNhan(visitId, p.facilityId());
        if (d == null) {
            throw new ApiException(404, "CARD_NOT_FOUND", "Không tìm thấy thông tin thẻ khám bệnh.");
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("maBenhNhan", safe(d.maBenhNhan()));
        m.put("maLuotKham", safe(d.maLuotKham()));
        m.put("tenBenhNhan", safe(d.tenBenhNhan()));
        m.put("gioiTinh", safe(d.gioiTinh()));
        m.put("ngaySinh", d.ngaySinh() != null ? d.ngaySinh().toString() : "");
        m.put("tenKhoa", safe(d.tenKhoa()));
        m.put("tenPhong", safe(d.tenPhong()));
        m.put("loaiDoiTuong", safe(d.loaiDoiTuong()));
        m.put("soTheBHYT", safe(d.soTheBHYT()));
        m.put("diaChi", safe(d.diaChi()));
        return m;
    }

    @PostMapping("/visits/{visitId}/change-subject")
    public Map<String, Object> changeSubject(
            HttpServletRequest req,
            @PathVariable int visitId,
            @RequestBody Map<String, String> body) {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        String subjectType = safe(body.get("subjectType")).trim().toUpperCase(Locale.ROOT);
        if (!List.of("BHYT", "THU_PHI", "YEU_CAU").contains(subjectType)) {
            throw new ApiException(400, "INVALID_SUBJECT", "Đối tượng khám phải là BHYT, THU_PHI hoặc YEU_CAU.");
        }
        orThrow(txManager.inTransaction(() -> {
            try {
                luot.thaoTac().changeDoiTuongLuotKham(visitId, subjectType, p.userId());
                return repriceInvoice(visitId, p, "BHYT".equals(subjectType) ? "BHYT" : "THU_PHI");
            } catch (SecurityException ex) {
                return KetQua.<Integer>failure("AUTHORIZATION_DENIED", ex.getMessage());
            } catch (IllegalStateException ex) {
                return KetQua.<Integer>failure("CHANGE_SUBJECT_FAILED", ex.getMessage());
            }
        }));
        return Map.of("ok", true, "subjectType", subjectType);
    }

    @GetMapping("/inpatient-beds")
    public List<Map<String, Object>> listInpatientBeds(HttpServletRequest req) {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        var rows = luot.thaoTac().getDanhSachLuotNhapVien(p.facilityId());
        List<Map<String, Object>> out = new ArrayList<>();
        for (var r : rows) {
            String[] parsed = parseBedAssignment(r.phanCongGiuong());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("idLuotKham", r.idLuotKham());
            m.put("maLuotKham", safe(r.maLuotKham()));
            m.put("maBenhNhan", safe(r.maBenhNhan()));
            m.put("tenBenhNhan", safe(r.tenBenhNhan()));
            m.put("gioiTinh", safe(r.gioiTinh()));
            m.put("tenKhoa", safe(r.tenKhoa()));
            m.put("huongDieuTri", safe(r.huongDieuTri()));
            m.put("phanCongGiuong", safe(r.phanCongGiuong()));
            m.put("tenBuong", parsed[0]);
            m.put("maGiuong", parsed[1]);
            m.put("ghiChu", parsed[2]);
            m.put("thoiDiemNhapVien", r.thoiDiemNhapVien() != null ? r.thoiDiemNhapVien().toString() : "");
            out.add(m);
        }
        return out;
    }

    @PutMapping("/visits/{visitId}/bed")
    public Map<String, Object> assignInpatientBed(
            HttpServletRequest req,
            @PathVariable int visitId,
            @RequestBody Map<String, String> body) {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        String wardName = safe(body.get("wardName")).trim();
        String bedCode = safe(body.get("bedCode")).trim();
        String note = safe(body.get("note")).trim();
        try {
            luot.thaoTac().setGiuongNoiTru(visitId, p.facilityId(), wardName, bedCode, note, p.userId());
            return Map.of("ok", true, "visitId", visitId);
        } catch (IllegalArgumentException ex) {
            throw new ApiException(400, "INVALID_BED_INPUT", ex.getMessage());
        } catch (IllegalStateException ex) {
            throw new ApiException(409, "BED_ASSIGN_FAILED", ex.getMessage());
        }
    }

    @DeleteMapping("/visits/{visitId}/bed")
    public Map<String, Object> releaseInpatientBed(
            HttpServletRequest req,
            @PathVariable int visitId) {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        try {
            luot.thaoTac().releaseGiuongNoiTru(visitId, p.facilityId(), p.userId());
            return Map.of("ok", true, "visitId", visitId);
        } catch (IllegalArgumentException ex) {
            throw new ApiException(400, "INVALID_BED_RELEASE", ex.getMessage());
        } catch (IllegalStateException ex) {
            throw new ApiException(409, "BED_RELEASE_FAILED", ex.getMessage());
        }
    }

    private static String[] parseBedAssignment(String raw) {
        if (raw == null || raw.isBlank()) return new String[]{"", "", ""};
        String text = raw.trim();
        String sep = " | Giường: ";
        int idx = text.indexOf(sep);
        if (!text.startsWith("Buồng: ") || idx < 7) {
            return new String[]{"", "", text};
        }
        String ward = text.substring(7, idx).trim();
        String rest = text.substring(idx + sep.length()).trim();
        String bed = rest;
        String note = "";
        int noteStart = rest.indexOf(" (");
        if (noteStart > 0 && rest.endsWith(")")) {
            bed = rest.substring(0, noteStart).trim();
            note = rest.substring(noteStart + 2, rest.length() - 1).trim();
        }
        return new String[]{ward, bed, note};
    }

    private int resolvePatientId(int visitId, int facilityId) throws SQLException {
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT maBenhNhan FROM dbo.LuotKham WHERE id = ? AND maCoSo = ? AND isDeleted = 0")) {
            ps.setInt(1, visitId);
            ps.setInt(2, facilityId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        throw new ApiException(404, "VISIT_NOT_FOUND", "Không tìm thấy lượt khám #" + visitId);
    }

    // ---- Internal JDBC read helpers ----
    private Map<String, Object> loadVisitRow(int visitId, int facilityId) throws SQLException {
        String sql = "SELECT l.id, CONCAT('LK-', l.id) AS maLuotKham, l.maBenhNhan, l.trangThai, l.thoiGianTiepNhan, l.thoiGianBatDauKham, "
                + "l.thoiGianKetThucKham, l.lyDoKham, l.quaTrinhBenhLy, l.tienSuBanThan, l.tienSuGiaDinh, "
                + "l.khamToanThan, l.khamBoPhan, l.tomTatBenhAn, l.huongDieuTri, l.loiDanBacSi, l.huongXuTri, l.ngayHenTaiKham, l.ketQuaDieuTri, "
                + "ISNULL(b.maBenhNhanFormat, CAST(b.id AS VARCHAR(20))) AS maBN, ISNULL(b.ho + N' ' + b.ten, N'') AS hoTen, "
                + "b.ngaySinh, b.gioiTinh, ISNULL(b.dienThoai, '') AS sdt, ISNULL(b.diaChi, N'') AS diaChi, "
                + "ISNULL(pk.tenPhong, N'') AS tenPhong, ISNULL(k.tenKhoa, N'') AS tenKhoa, l.doiTuongKham, "
                + "ISNULL(l.emrLocked, 0) AS emrLocked, ISNULL(l.emrSignature, N'') AS emrSignature, l.emrLockedAt, "
                + "LTRIM(RTRIM(CONCAT(ISNULL(bs.ho, N''), N' ', ISNULL(bs.ten, N'')))) AS tenBacSi "
                + "FROM dbo.LuotKham l JOIN dbo.BenhNhan b ON b.id = l.maBenhNhan "
                + "LEFT JOIN dbo.PhongKham pk ON pk.id = l.maPhongKham LEFT JOIN dbo.Khoa k ON k.id = l.maKhoa "
                + "LEFT JOIN dbo.NhanVien bs ON bs.id = l.maBacSi "
                + "WHERE l.id = ? AND l.maCoSo = ? AND l.isDeleted = 0";
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, visitId);
            ps.setInt(2, facilityId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", rs.getInt("id"));
                m.put("maLuotKham", safe(rs.getString("maLuotKham")));
                m.put("maBenhNhan", safe(rs.getString("maBN")));
                m.put("hoTen", safe(rs.getString("hoTen")));
                var dob = rs.getDate("ngaySinh");
                m.put("ngaySinh", dob == null ? "" : dob.toString());
                m.put("gioiTinh", safe(rs.getString("gioiTinh")));
                m.put("sdt", safe(rs.getString("sdt")));
                m.put("diaChi", safe(rs.getString("diaChi")));
                m.put("tenPhong", safe(rs.getString("tenPhong")));
                m.put("tenKhoa", safe(rs.getString("tenKhoa")));
                m.put("doiTuongKham", safe(rs.getString("doiTuongKham")));
                m.put("trangThai", safe(rs.getString("trangThai")));
                m.put("lyDoKham", safe(rs.getString("lyDoKham")));
                m.put("quaTrinhBenhLy", safe(rs.getString("quaTrinhBenhLy")));
                m.put("tienSuBanThan", safe(rs.getString("tienSuBanThan")));
                m.put("tienSuGiaDinh", safe(rs.getString("tienSuGiaDinh")));
                m.put("khamToanThan", safe(rs.getString("khamToanThan")));
                m.put("khamBoPhan", safe(rs.getString("khamBoPhan")));
                m.put("tomTatBenhAn", safe(rs.getString("tomTatBenhAn")));
                m.put("huongDieuTri", safe(rs.getString("huongDieuTri")));
                m.put("loiDanBacSi", safe(rs.getString("loiDanBacSi")));
                m.put("huongXuTri", safe(rs.getString("huongXuTri")));
                m.put("ketQuaDieuTri", safe(rs.getString("ketQuaDieuTri")));
                var nextDate = rs.getDate("ngayHenTaiKham");
                m.put("ngayHenTaiKham", nextDate == null ? "" : nextDate.toString());
                m.put("emrLocked", rs.getBoolean("emrLocked"));
                m.put("emrSignature", safe(rs.getString("emrSignature")));
                var lockedTs = rs.getTimestamp("emrLockedAt");
                m.put("emrLockedAt", lockedTs == null ? "" : lockedTs.toLocalDateTime().toString().replace('T', ' ').substring(0, 16));
                var recvTs = rs.getTimestamp("thoiGianTiepNhan");
                m.put("thoiGianTiepNhan", recvTs == null ? "" : recvTs.toLocalDateTime().toString().replace('T', ' ').substring(0, 16));
                m.put("tenBacSi", safe(rs.getString("tenBacSi")));
                return m;
            }
        }
    }

    private List<Map<String, Object>> loadDiagnoses(int visitId) throws SQLException {
        List<Map<String, Object>> list = new ArrayList<>();
        String sql = "SELECT cd.id, cd.maICD, icd.maICD AS icdCode, icd.tenBenh AS tenICD, cd.chanDoanText, cd.laChinh "
                + "FROM dbo.ChanDoan cd LEFT JOIN dbo.ICD icd ON icd.id = cd.maICD "
                + "WHERE cd.maLuotKham = ? AND cd.isDeleted = 0 ORDER BY cd.laChinh DESC, cd.id ASC";
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, visitId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", rs.getInt("id"));
                    m.put("icdId", rs.getObject("maICD"));
                    m.put("icdCode", safe(rs.getString("icdCode")));
                    m.put("icdName", safe(rs.getString("tenICD")));
                    m.put("text", safe(rs.getString("chanDoanText")));
                    m.put("primary", rs.getBoolean("laChinh"));
                    list.add(m);
                }
            }
        }
        return list;
    }

    private Map<String, Object> loadLatestVitals(int visitId) throws SQLException {
        String sql = "SELECT TOP 1 mach, nhietDo, huyetApTamThu, huyetApTamTruong, nhipTho, canNang, chieuCao, bmi, spo2 "
                + "FROM dbo.SinhHieu WHERE maLuotKham = ? AND isDeleted = 0 ORDER BY id DESC";
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, visitId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Map.of();
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("pulse", strObj(rs.getObject(1)));
                m.put("temp", strObj(rs.getObject(2)));
                m.put("sys", strObj(rs.getObject(3)));
                m.put("dia", strObj(rs.getObject(4)));
                m.put("resp", strObj(rs.getObject(5)));
                m.put("weight", strObj(rs.getObject(6)));
                m.put("height", strObj(rs.getObject(7)));
                m.put("bmi", strObj(rs.getObject(8)));
                m.put("spo2", strObj(rs.getObject(9)));
                return m;
            }
        }
    }

    private List<Map<String, Object>> loadOrders(int visitId) throws SQLException {
        List<Map<String, Object>> list = new ArrayList<>();
        String sql = "SELECT cd.id, d.maDichVu, d.tenDichVu, d.loaiDichVu, cd.soLuong, cd.donGia, (cd.soLuong * cd.donGia) AS thanhTien, "
                + "cd.trangThai, ISNULL(cd.ghiChuChiDinh, N'') AS ghiChu, ISNULL(cd.ketQua, N'') AS ketQua, "
                + "ISNULL(cd.ketLuan, N'') AS ketLuan, ISNULL(cd.danhSachHinhAnhUrl, '') AS danhSachHinhAnhUrl, "
                + "cd.thoiGianTraKetQua, LTRIM(RTRIM(CONCAT(ISNULL(th.ho, N''), N' ', ISNULL(th.ten, N'')))) AS bacSiThucHien "
                + "FROM dbo.ChiDinhDichVu cd JOIN dbo.DanhMucDichVu d ON d.id = cd.maDichVu "
                + "LEFT JOIN dbo.NhanVien th ON th.id = cd.bacSiThucHien "
                + "WHERE cd.maLuotKham = ? AND cd.isDeleted = 0 ORDER BY cd.id DESC";
        try (Connection conn = SqlConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, visitId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", rs.getInt("id"));
                    m.put("maDichVu", safe(rs.getString("maDichVu")));
                    m.put("tenDichVu", safe(rs.getString("tenDichVu")));
                    m.put("loaiDichVu", safe(rs.getString("loaiDichVu")));
                    m.put("soLuong", rs.getInt("soLuong"));
                    m.put("donGia", rs.getBigDecimal("donGia"));
                    m.put("thanhTien", rs.getBigDecimal("thanhTien"));
                    m.put("trangThai", safe(rs.getString("trangThai")));
                    m.put("ghiChu", safe(rs.getString("ghiChu")));
                    m.put("ketQua", safe(rs.getString("ketQua")));
                    m.put("ketLuan", safe(rs.getString("ketLuan")));
                    m.put("bacSiThucHien", safe(rs.getString("bacSiThucHien")));
                    var ts = rs.getTimestamp("thoiGianTraKetQua");
                    m.put("thoiGianTraKetQua", ts == null ? "" : ts.toLocalDateTime().toString().replace('T', ' ').substring(0, 16));
                    m.put("imageUrls", vn.clinicmanagement.web.paraclinical.HisParaclinicalController.parseImageUrls(rs.getString("danhSachHinhAnhUrl")));
                    list.add(m);
                }
            }
        }
        return list;
    }

    private List<Map<String, Object>> loadPrescriptions(int visitId) {
        List<DonThuoc> rxs = rxRepo.getDanhSachDonThuocTheoLuotKham(visitId);
        List<Map<String, Object>> list = new ArrayList<>();
        for (DonThuoc rx : rxs) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", rx.getId());
            m.put("ngayKe", rx.getNgayKe());
            m.put("trangThai", rx.getTrangThai() != null ? rx.getTrangThai().name() : "");
            m.put("ghiChu", safe(rx.getGhiChu()));
            m.put("loiDan", safe(rx.getLoiDanDonThuoc()));
            List<Map<String, Object>> lines = new ArrayList<>();
            if (rx.getChiTietDonThuocs() != null) {
                for (ChiTietDonThuoc ct : rx.getChiTietDonThuocs()) {
                    Map<String, Object> lm = new LinkedHashMap<>();
                    lm.put("id", ct.getId());
                    lm.put("maItem", ct.getMaItem());
                    lm.put("tenThuoc", ct.getItem() != null ? safe(ct.getItem().getTenItem()) : ("Thuốc #" + ct.getMaItem()));
                    lm.put("donVi", ct.getItem() != null ? safe(ct.getItem().getDonViCoBan()) : "");
                    lm.put("soLuongKe", ct.getSoLuongKe());
                    lm.put("duongDung", safe(ct.getDuongDung()));
                    lm.put("sang", ct.getSang());
                    lm.put("trua", ct.getTrua());
                    lm.put("chieu", ct.getChieu());
                    lm.put("toi", ct.getToi());
                    lm.put("soNgay", ct.getSoNgay());
                    lm.put("huongDan", safe(ct.getHuongDan()));
                    lm.put("donGiaKe", ct.getDonGiaKe());
                    lines.add(lm);
                }
            }
            m.put("lines", lines);
            list.add(m);
        }
        return list;
    }

    private static void upsertDiagnosis(Connection conn, int visitId, Integer icdId, String text, boolean primary, int actorId) throws SQLException {
        Integer existingId = null;
        try (PreparedStatement chk = conn.prepareStatement(
                "SELECT TOP 1 id FROM dbo.ChanDoan WHERE maLuotKham = ? AND laChinh = ? AND isDeleted = 0 ORDER BY id DESC")) {
            chk.setInt(1, visitId);
            chk.setBoolean(2, primary);
            try (ResultSet rs = chk.executeQuery()) {
                if (rs.next()) existingId = rs.getInt(1);
            }
        }
        if (existingId != null) {
            try (PreparedStatement upd = conn.prepareStatement(
                    "UPDATE dbo.ChanDoan SET maICD = ?, chanDoanText = ?, updatedAt = GETDATE() WHERE id = ?")) {
                upd.setObject(1, icdId, java.sql.Types.INTEGER);
                upd.setString(2, text);
                upd.setInt(3, existingId);
                upd.executeUpdate();
            }
        } else {
            try (PreparedStatement ins = conn.prepareStatement(
                    "INSERT INTO dbo.ChanDoan (maLuotKham, maICD, chanDoanText, laChinh, loaiChanDoan, createdBy) VALUES (?, ?, ?, ?, ?, ?)")) {
                ins.setInt(1, visitId);
                ins.setObject(2, icdId, java.sql.Types.INTEGER);
                ins.setString(3, text);
                ins.setBoolean(4, primary);
                ins.setString(5, primary ? "CHINH" : "KEM_THEO");
                ins.setInt(6, actorId);
                ins.executeUpdate();
            }
        }
    }

    static String parseDisposition(String raw) {
        if (raw == null || raw.isBlank()) return null;
        String code = raw.trim().toUpperCase(Locale.ROOT);
        code = switch (code) {
            case "CHO_VE" -> "CHO_VE_TOA";
            case "NHAP_VIEN" -> "NHAP_VIEN_NOI_TRU";
            case "CHUYEN_TUYEN" -> "CHUYEN_TUYEN_TREN";
            default -> code;
        };
        try {
            return HuongXuTri.valueOf(code).name();
        } catch (IllegalArgumentException error) {
            throw new ApiException(400, "VALIDATION_ERROR", "Hướng xử trí không hợp lệ.");
        }
    }

    private static String normalize(String s) {
        if (s == null || s.isBlank()) return "";
        String n = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return n.replace('đ', 'd').replace('Đ', 'D').toLowerCase(Locale.ROOT).trim();
    }

    private static String safe(String s) { return s == null ? "" : s.trim(); }
    private static String strObj(Object o) { return o == null ? "" : o.toString(); }
}
