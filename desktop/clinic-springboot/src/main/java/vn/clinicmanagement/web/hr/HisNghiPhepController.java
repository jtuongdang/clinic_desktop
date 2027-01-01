package vn.clinicmanagement.web.hr;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;
import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.support.GhiNhatKyKiemToan;
import vn.clinicmanagement.domain.common.enums.LoaiNghiPhep;
import vn.clinicmanagement.infrastructure.persistence.hethong.KiemToanWriteRepository;
import vn.clinicmanagement.infrastructure.persistence.nhansu.NghiPhepRepository;
import vn.clinicmanagement.web.common.ApiException;
import vn.clinicmanagement.web.security.HisAuthFilter;
import vn.clinicmanagement.web.security.HisSessionPrincipal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Map;

/** Mọi nhân viên tự nộp và rút đơn nghỉ của mình; quản trị viên duyệt, từ chối hoặc lập hộ. */
@RestController
@RequestMapping("/api/his/hr/leaves")
public class HisNghiPhepController {
    public record LeaveRequest(Integer employeeId, String type, String from, String to, String reason) {}
    public record DecisionRequest(boolean approve, String note) {}

    private final KiemToanWriteRepository audit;
    public HisNghiPhepController(KiemToanWriteRepository audit) { this.audit = audit; }

    @GetMapping
    public Map<String, Object> list(HttpServletRequest req, @RequestParam(required = false) String status) throws SQLException {
        var p = HisAuthFilter.requirePrincipal(req);
        boolean quanLy = laQuanLy(p);
        var ds = NghiPhepRepository.danhSach(p.facilityId(), quanLy ? null : p.userId(), status == null || status.isBlank() ? null : status);
        return Map.of("items", ds, "total", ds.size(), "isAdmin", quanLy);
    }

    /** Dữ liệu để in đơn: nhân viên chỉ in được đơn của mình. */
    @GetMapping("/{id}")
    public NghiPhepRepository.DonIn detail(HttpServletRequest req, @PathVariable int id) throws SQLException {
        var p = HisAuthFilter.requirePrincipal(req);
        return NghiPhepRepository.chiTiet(id, p.facilityId(), laQuanLy(p) ? null : p.userId())
                .orElseThrow(() -> new ApiException(404, "LEAVE_NOT_FOUND", "Không tìm thấy đơn nghỉ phép."));
    }

    @PostMapping
    public Map<String, Object> create(HttpServletRequest req, @RequestBody LeaveRequest body) throws SQLException {
        var p = HisAuthFilter.requirePrincipal(req);
        boolean quanLy = laQuanLy(p);
        int nhanVien = body.employeeId() == null || body.employeeId() <= 0 ? p.userId() : body.employeeId();
        if (!quanLy && nhanVien != p.userId()) throw new ApiException(403, "FORBIDDEN", "Chỉ được nộp đơn cho chính mình.");
        int id = NghiPhepRepository.tao(nhanVien, p.facilityId(), loai(body.type()), ngay(body.from()), ngay(body.to()), body.reason(), p.userId(), quanLy);
        return Map.of("ok", true, "id", id);
    }

    @PostMapping("/{id}/decision")
    public Map<String, Object> decide(HttpServletRequest req, @PathVariable int id, @RequestBody DecisionRequest body) throws SQLException {
        var p = HisAuthFilter.requirePrincipal(req);
        if (!laQuanLy(p)) throw new ApiException(403, "FORBIDDEN", "Chỉ quản trị viên được duyệt đơn nghỉ.");
        var kq = NghiPhepRepository.duyet(id, p.facilityId(), body.approve(), body.note(), p.userId());
        if (kq.soCaDaChamPhep() > 0) ghiNhatKy(p);
        return Map.of("ok", true, "leaveShifts", kq.soCaDaChamPhep(), "appointmentsToMove", kq.soLichHenCanDoi());
    }

    @PostMapping("/{id}/cancel")
    public Map<String, Object> cancel(HttpServletRequest req, @PathVariable int id) throws SQLException {
        var p = HisAuthFilter.requirePrincipal(req);
        NghiPhepRepository.huy(id, p.facilityId(), p.userId(), laQuanLy(p));
        ghiNhatKy(p);
        return Map.of("ok", true);
    }

    private void ghiNhatKy(HisSessionPrincipal p) {
        GhiNhatKyKiemToan.appendIndependent(audit, p.toPhanQuyenNguCanh(), p.toKiemToanTacNhanNguCanh(),
                KiemToanHanhDongMa.ATTENDANCE_ADJUSTED, KiemToanTaiNguyenLoai.ATTENDANCE, null, KiemToanKetQua.SUCCESS, null);
    }
    private static boolean laQuanLy(HisSessionPrincipal p) { return "ADMIN".equalsIgnoreCase(p.roleCode()); }
    private static LoaiNghiPhep loai(String ma) {
        try { return LoaiNghiPhep.valueOf(ma); }
        catch (IllegalArgumentException | NullPointerException ex) { throw new ApiException(400, "INVALID_TYPE", "Loại nghỉ phép không hợp lệ."); }
    }
    private static LocalDate ngay(String s) {
        try { return LocalDate.parse(s); }
        catch (java.time.DateTimeException | NullPointerException ex) { throw new ApiException(400, "INVALID_DATE", "Ngày nghỉ không hợp lệ."); }
    }
}
