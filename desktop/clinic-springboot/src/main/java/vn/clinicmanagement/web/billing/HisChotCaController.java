package vn.clinicmanagement.web.billing;

import org.springframework.web.bind.annotation.*;
import vn.clinicmanagement.application.billing.shift.ChotCaThuNganHandler;
import vn.clinicmanagement.application.billing.shift.IChotCaThuNganRepository.BienBan;
import vn.clinicmanagement.web.common.ApiException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

/** Chốt ca thu ngân. Quyền và người thực hiện lấy từ phiên đăng nhập trong handler. */
@RestController
@RequestMapping("/api/his/billing/shift-closings")
public class HisChotCaController {
    public record CloseRequest(String date, int receiptCount, BigDecimal countedCash, String note) {}

    private final ChotCaThuNganHandler handler;
    public HisChotCaController(ChotCaThuNganHandler handler) { this.handler = handler; }

    @GetMapping("/open")
    public Map<String, Object> open() { return Map.of("items", handler.getNgayChuaChot()); }

    @GetMapping
    public Map<String, Object> closed(@RequestParam(required = false) String from, @RequestParam(required = false) String to) {
        LocalDate den = to == null || to.isBlank() ? LocalDate.now() : LocalDate.parse(to);
        LocalDate tu = from == null || from.isBlank() ? den.minusDays(30) : LocalDate.parse(from);
        return Map.of("items", handler.getBienBan(tu, den));
    }

    @PostMapping
    public BienBan close(@RequestBody CloseRequest body) {
        try {
            return handler.chot(body.date() == null ? null : LocalDate.parse(body.date()), body.receiptCount(), body.countedCash(), body.note());
        } catch (IllegalStateException ex) {
            if (ex.getCause() != null) throw ex;
            throw new ApiException(409, "SHIFT_CHANGED", ex.getMessage());
        }
    }
}
