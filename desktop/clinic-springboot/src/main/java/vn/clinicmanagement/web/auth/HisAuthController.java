package vn.clinicmanagement.web.auth;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;
import vn.clinicmanagement.application.auth.authenticate.AuthenticateNguoiDungCommand;
import vn.clinicmanagement.application.auth.authenticate.AuthenticateNguoiDungHandler;
import vn.clinicmanagement.application.auth.complete.CompleteDangNhapPhienCommand;
import vn.clinicmanagement.application.auth.complete.CompleteDangNhapPhienHandler;
import vn.clinicmanagement.application.auth.model.DaHoanTatDangNhapPhien;
import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung;
import vn.clinicmanagement.application.authorization.navigation.DieuHuongQuyenHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.web.common.ApiException;
import vn.clinicmanagement.web.security.HisAuthFilter;
import vn.clinicmanagement.web.security.HisJwtService;
import vn.clinicmanagement.web.security.HisSessionPrincipal;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/api/his")
public class HisAuthController {

    private record PendingAuth(DaXacThucNguoiDung user, Instant expiresAt) {}

    public record LoginRequest(String username, String password) {}
    public record SelectScopeRequest(String preAuthToken, int roleId, int facilityId, int departmentId) {}

    private final AuthenticateNguoiDungHandler authenticateHandler;
    private final CompleteDangNhapPhienHandler completeHandler;
    private final DieuHuongQuyenHandler navigationHandler;
    private final HisJwtService jwtService;
    private final Map<String, PendingAuth> pendingLogins = new ConcurrentHashMap<>();

    public HisAuthController(
            AuthenticateNguoiDungHandler authenticateHandler,
            CompleteDangNhapPhienHandler completeHandler,
            DieuHuongQuyenHandler navigationHandler,
            HisJwtService jwtService) {
        this.authenticateHandler = authenticateHandler;
        this.completeHandler = completeHandler;
        this.navigationHandler = navigationHandler;
        this.jwtService = jwtService;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of("status", "ok", "service", "clinic-springboot", "timestamp", Instant.now().toString());
    }

    @PostMapping("/auth/login")
    public Map<String, Object> login(@RequestBody LoginRequest req) {
        if (req == null || req.username() == null || req.username().isBlank()
                || req.password() == null || req.password().isEmpty()) {
            throw new ApiException(400, "INVALID_CREDENTIALS", "Vui lòng nhập đầy đủ tên đăng nhập và mật khẩu.");
        }
        KetQua<DaXacThucNguoiDung> authRes = authenticateHandler.handle(
                new AuthenticateNguoiDungCommand(req.username().trim(), req.password().toCharArray()));
        if (authRes.isFailure()) {
            var err = authRes.getError().orElseThrow();
            int status = "AUTH_UNAVAILABLE".equals(err.ma()) ? 503 : 401;
            throw new ApiException(status, err.ma(), err.thongDiep());
        }
        DaXacThucNguoiDung user = authRes.valueOrThrow();
        List<DaXacThucNguoiDung.WorkScopeChoice> distinctFacilities = new ArrayList<>();
        Set<Integer> seenFacilities = new LinkedHashSet<>();
        for (DaXacThucNguoiDung.WorkScopeChoice sc : user.cacPhamViLamViec()) {
            if (seenFacilities.add(sc.idCoSo())) {
                distinctFacilities.add(sc);
            }
        }
        // Tự động lấy vai trò mặc định; nếu chỉ có 1 cơ sở thì vào thẳng phiên làm việc luôn không cần hỏi
        if (!user.cacVaiTro().isEmpty() && distinctFacilities.size() == 1) {
            return completeAndIssue(user, user.cacVaiTro().get(0), distinctFacilities.get(0));
        }
        cleanupExpiredPending();
        String preAuthToken = UUID.randomUUID().toString();
        pendingLogins.put(preAuthToken, new PendingAuth(user, Instant.now().plusSeconds(300)));
        return Map.of(
                "step", "SELECT_SCOPE",
                "preAuthToken", preAuthToken,
                "user", Map.of(
                        "id", user.idNguoiDung(),
                        "username", user.tenTaiKhoan(),
                        "fullName", user.hoTen()),
                "roles", user.cacVaiTro(),
                "workScopes", distinctFacilities
        );
    }

    @PostMapping("/auth/select-scope")
    public Map<String, Object> selectScope(@RequestBody SelectScopeRequest req) {
        if (req == null || req.preAuthToken() == null || req.preAuthToken().isBlank()) {
            throw new ApiException(400, "INVALID_PREAUTH", "Phiên chọn phạm vi làm việc không hợp lệ.");
        }
        String tokenKey = req.preAuthToken().trim();
        PendingAuth pending = pendingLogins.get(tokenKey);
        if (pending == null || pending.expiresAt().isBefore(Instant.now())) {
            pendingLogins.remove(tokenKey);
            throw new ApiException(401, "PREAUTH_EXPIRED", "Phiên chọn cơ sở đã hết hạn. Vui lòng đăng nhập lại.");
        }
        DaXacThucNguoiDung user = pending.user();
        DaXacThucNguoiDung.RoleChoice role = req.roleId() > 0
                ? user.cacVaiTro().stream()
                    .filter(r -> r.id() == req.roleId())
                    .findFirst()
                    .orElseGet(() -> user.cacVaiTro().isEmpty() ? null : user.cacVaiTro().get(0))
                : (user.cacVaiTro().isEmpty() ? null : user.cacVaiTro().get(0));
        if (role == null) {
            throw new ApiException(400, "INVALID_ROLE", "Tài khoản chưa được gán vai trò hợp lệ.");
        }
        DaXacThucNguoiDung.WorkScopeChoice scope = user.cacPhamViLamViec().stream()
                .filter(s -> s.idCoSo() == req.facilityId()
                        && (req.departmentId() <= 0 || s.idKhoa() == req.departmentId()))
                .findFirst()
                .or(() -> user.cacPhamViLamViec().stream()
                        .filter(s -> s.idCoSo() == req.facilityId())
                        .findFirst())
                .orElseThrow(() -> new ApiException(400, "INVALID_SCOPE", "Cơ sở được chọn không hợp lệ."));
        pendingLogins.remove(tokenKey);
        return completeAndIssue(user, role, scope);
    }

    @GetMapping("/auth/me")
    public Map<String, Object> me(HttpServletRequest request) {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(request);
        List<String> modules = resolveAllowedModules(p.roleId(), p.roleCode());
        return Map.of(
                "session", p,
                "allowedModules", modules
        );
    }

    @PostMapping("/auth/logout")
    public Map<String, Object> logout() {
        return Map.of("ok", true);
    }

    private Map<String, Object> completeAndIssue(
            DaXacThucNguoiDung user,
            DaXacThucNguoiDung.RoleChoice role,
            DaXacThucNguoiDung.WorkScopeChoice scope) {
        KetQua<DaHoanTatDangNhapPhien> doneRes = completeHandler.handle(
                new CompleteDangNhapPhienCommand(user, role, scope, "WEB-HIS", UUID.randomUUID()));
        if (doneRes.isFailure()) {
            var err = doneRes.getError().orElseThrow();
            throw new ApiException(403, err.ma(), err.thongDiep());
        }
        DaHoanTatDangNhapPhien done = doneRes.valueOrThrow();
        List<String> modules = resolveAllowedModules(done.vaiTro().id(), done.vaiTro().ma());
        HisSessionPrincipal principal = new HisSessionPrincipal(
                done.idNguoiDung(),
                done.tenTaiKhoan(),
                done.hoTen(),
                done.vaiTro().id(),
                done.vaiTro().ma(),
                done.vaiTro().ten(),
                done.phamViLamViec().idCoSo(),
                done.phamViLamViec().tenCoSo(),
                done.phamViLamViec().idKhoa(),
                done.phamViLamViec().tenKhoa(),
                done.maTuongQuan().toString(),
                0L);
        String token = jwtService.issue(principal);
        return Map.of(
                "step", "AUTHENTICATED",
                "token", token,
                "session", principal,
                "allowedModules", modules
        );
    }

    private List<String> resolveAllowedModules(int roleId, String roleCode) {
        KetQua<Set<String>> nav = navigationHandler.handle(roleId, roleCode);
        if (nav.isFailure()) {
            return List.of("TRANG_CHU");
        }
        List<String> list = new ArrayList<>(nav.valueOrThrow());
        Collections.sort(list);
        return list;
    }

    private void cleanupExpiredPending() {
        Instant now = Instant.now();
        pendingLogins.entrySet().removeIf(e -> e.getValue().expiresAt().isBefore(now));
    }
}
