package vn.clinicmanagement.desktop.core.session;

import vn.clinicmanagement.application.audit.handler.GhiNhatKyKiemToanHandler;
import vn.clinicmanagement.application.authorization.interfaces.ITraCuuPhienHoatDong;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung;
import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung.RoleChoice;
import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung.WorkScopeChoice;
import vn.clinicmanagement.application.auth.model.DaHoanTatDangNhapPhien;
import vn.clinicmanagement.application.session.PhienHetGioChinhSach;

import javax.swing.SwingUtilities;
import java.time.Clock;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.logging.Logger;
import java.util.regex.Pattern;

/**
 * Chuyển trạng thái phiên desktop theo thời gian nhàn rỗi và thời hạn tuyệt đối do đồng hồ điều khiển.
 */
public final class PhienVongDoiDichVu implements ITraCuuPhienHoatDong {
    public enum State { ACTIVE, LOCKED_IDLE, LOCKED_ABSOLUTE, LOGGED_OUT }

    @FunctionalInterface
    public interface SessionListener {
        void onSessionChanged();
    }

    private static final Logger BO_GHI_NHAT_KY = Logger.getLogger(PhienVongDoiDichVu.class.getName());
    private static volatile PhienVongDoiDichVu phienHienTai;

    /** Tra cứu qua bộ quản lý đã khởi tạo phiên để áp dụng đúng chính sách hết hạn. */
    public static Optional<ActiveSession> findCurrentActiveSession(UUID sessionId) {
        PhienVongDoiDichVu lifecycle = phienHienTai;
        return lifecycle == null ? Optional.empty() : lifecycle.findPhienDangHoatDong(sessionId);
    }
    private static final Pattern MA_VAI_TRO_MAU = Pattern.compile("[A-Z][A-Z0-9_]{0,49}");
    private static final Pattern MAY_TRAM_ID_MAU = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._:-]{0,99}");
    private static final Executor MAC_DINH_KIEM_TOAN_BO_THUC_THI = Executors.newSingleThreadExecutor(runnable -> {
        Thread luong = new Thread(runnable, "clinic-session-audit");
        luong.setDaemon(true);
        return luong;
    });

    private final NguoiDungPhien phienThanhVien;
    private final PhienHetGioChinhSach chinhSachThanhVien;
    private final Clock dongHoThanhVien;
    private final IKiemToanWriteRepository congGhiKiemToanThanhVien;
    private final Executor kiemToanBoThucThi;
    private final Consumer<String> chanDoanBoTiepNhan;
    private final java.util.concurrent.CopyOnWriteArrayList<SessionListener> cacBoLangNghe =
            new java.util.concurrent.CopyOnWriteArrayList<>();
    private volatile String cuoiKiemToanChanDoan = "";

    public PhienVongDoiDichVu(
            NguoiDungPhien session,
            PhienHetGioChinhSach policy,
            Clock clock,
            IKiemToanWriteRepository auditWritePort) {
        this(session, policy, clock, auditWritePort, MAC_DINH_KIEM_TOAN_BO_THUC_THI, null);
    }

    public PhienVongDoiDichVu(
            NguoiDungPhien session,
            PhienHetGioChinhSach policy,
            Clock clock,
            IKiemToanWriteRepository auditWritePort,
            Executor auditExecutor) {
        this(session, policy, clock, auditWritePort, auditExecutor, null);
    }

    public PhienVongDoiDichVu(
            NguoiDungPhien session,
            PhienHetGioChinhSach policy,
            Clock clock,
            IKiemToanWriteRepository auditWritePort,
            Executor auditExecutor,
            Consumer<String> diagnosticConsumer) {
        this.phienThanhVien = Objects.requireNonNull(session, "session");
        this.chinhSachThanhVien = Objects.requireNonNull(policy, "policy");
        this.dongHoThanhVien = Objects.requireNonNull(clock, "clock");
        this.congGhiKiemToanThanhVien = Objects.requireNonNull(auditWritePort, "auditWritePort");
        this.kiemToanBoThucThi = Objects.requireNonNull(auditExecutor, "auditExecutor");
        this.chanDoanBoTiepNhan = diagnosticConsumer;
    }

    // Xử lý cho hiện tại phiên làm việc
    public static PhienVongDoiDichVu forCurrentSession(
            PhienHetGioChinhSach policy,
            IKiemToanWriteRepository auditWritePort) {
        return new PhienVongDoiDichVu(
                NguoiDungPhien.getInstance(), policy, Clock.systemUTC(), auditWritePort);
    }

    // Thêm phiên làm việc bộ lắng nghe sự kiện
    public void addSessionListener(SessionListener listener) {
        Objects.requireNonNull(listener, "listener");
        cacBoLangNghe.addIfAbsent(listener);
    }

    // Xóa phiên làm việc bộ lắng nghe sự kiện
    public void removeSessionListener(SessionListener listener) {
        if (listener != null) {
            cacBoLangNghe.remove(listener);
        }
    }

    // Thông báo các bộ lắng nghe sự kiện
    private void notifyListeners() {
        for (SessionListener boLangNghe : cacBoLangNghe) {
            try {
                boLangNghe.onSessionChanged();
            } catch (RuntimeException ex) {
                BO_GHI_NHAT_KY.warning("Session listener failed; session authority remains unchanged.");
            }
        }
    }

    private String maPhienSoHuu;
    private final java.util.Set<java.util.concurrent.CompletableFuture<Void>> dangChoCacKiemToan =
            java.util.concurrent.ConcurrentHashMap.newKeySet();

    // Bắt đầu phiên làm việc
    public void startSession(DaHoanTatDangNhapPhien completed) {
        Objects.requireNonNull(completed, "completed");
        synchronized (phienThanhVien) {
            Instant issued = completed.thoiDiemDangNhapUTC();
            Instant hienTai = dongHoThanhVien.instant();
            if (issued.isAfter(hienTai) || !hienTai.isBefore(issued.plus(chinhSachThanhVien.thoiGianPhienToiDa()))) {
                throw new IllegalArgumentException("Completed session is outside its bounded lifetime.");
            }
            phienThanhVien.setSession(completed.idNguoiDung(), completed.tenTaiKhoan(), completed.hoTen(),
                    completed.vaiTro(), completed.phamViLamViec());
            maPhienSoHuu = completed.maTuongQuan().toString();
            phienThanhVien.setLifecycleMetadata(maPhienSoHuu, issued, issued, issued.plus(chinhSachThanhVien.thoiGianPhienToiDa()));
            phienHienTai = this;
        }
        notifyListeners();
        evaluate();
    }

    // Xử lý evaluate
    public State evaluate() {
        boolean transitioned = false;
        State ketQua;
        HeThongKiemToanNhapLieu kiemToanBanGhi = null;
        synchronized (phienThanhVien) {
            if (!ownsSession() || !phienThanhVien.isLoggedOn()) return State.LOGGED_OUT;
            if (!hasValidBoundedSession()) {
                phienThanhVien.clearSession();
                transitioned = true;
                ketQua = State.LOGGED_OUT;
            } else {
                Instant hienTai = dongHoThanhVien.instant();
                if (phienThanhVien.isLocked()) {
                    if (!phienThanhVien.isAbsoluteExpiryPending() && !hienTai.isBefore(phienThanhVien.getAbsoluteExpiresAt())) {
                        phienThanhVien.setLocked(true, true);
                        kiemToanBanGhi = buildSessionAuditEntry(
                                KiemToanHanhDongMa.AUTH_SESSION_EXPIRED_ABSOLUTE,
                                KiemToanKetQua.SUCCESS,
                                null,
                                hienTai);
                        transitioned = true;
                        ketQua = State.LOCKED_ABSOLUTE;
                    } else {
                        ketQua = phienThanhVien.isAbsoluteExpiryPending() ? State.LOCKED_ABSOLUTE : State.LOCKED_IDLE;
                    }
                } else if (!hienTai.isBefore(phienThanhVien.getAbsoluteExpiresAt())) {
                    phienThanhVien.setLocked(true, true);
                    kiemToanBanGhi = buildSessionAuditEntry(
                            KiemToanHanhDongMa.AUTH_SESSION_EXPIRED_ABSOLUTE,
                            KiemToanKetQua.SUCCESS,
                            null,
                            hienTai);
                    transitioned = true;
                    ketQua = State.LOCKED_ABSOLUTE;
                } else if (!hienTai.isBefore(phienThanhVien.getLastActivityAt().plus(chinhSachThanhVien.thoiGianChoKhongHoatDong()))) {
                    phienThanhVien.setLocked(true, false);
                    kiemToanBanGhi = buildSessionAuditEntry(
                            KiemToanHanhDongMa.AUTH_SESSION_LOCKED_IDLE,
                            KiemToanKetQua.SUCCESS,
                            null,
                            hienTai);
                    transitioned = true;
                    ketQua = State.LOCKED_IDLE;
                } else {
                    ketQua = State.ACTIVE;
                }
            }
        }
        if (kiemToanBanGhi != null) {
            dispatchAudit(kiemToanBanGhi);
        }
        if (transitioned) {
            notifyListeners();
        }
        return ketQua;
    }

    /** Cố ý bỏ qua hoạt động khi phiên đang khóa. */
    public State recordActivity() {
        State trangThai = evaluate();
        synchronized (phienThanhVien) {
            if (evaluate() == State.ACTIVE) phienThanhVien.setLastActivityAt(dongHoThanhVien.instant());
        }
        return trangThai;
    }

    /**
     * Chỉ mở khóa hoặc khởi động lại khi danh tính đã xác thực và các phân công đang hiệu lực khớp hoàn toàn.
     */
    public boolean reauthenticate(DaXacThucNguoiDung authenticated) {
        if (SwingUtilities.isEventDispatchThread()) throw new IllegalStateException("Reauthentication requires a worker.");
        final String banGocMaPhien;
        final RoleChoice vaiTroDaChon;
        final WorkScopeChoice phamViDaChon;
        final HeThongKiemToanNhapLieu thanhCongBanGhi;
        final Instant hienTai;
        final State banGocKhoaTrangThai;
        synchronized (phienThanhVien) {
            State khoaTrangThai = evaluate();
            if (khoaTrangThai != State.LOCKED_IDLE && khoaTrangThai != State.LOCKED_ABSOLUTE) return false;
            banGocKhoaTrangThai = khoaTrangThai;
            hienTai = dongHoThanhVien.instant();
            if (authenticated == null) {
                dispatchAudit(buildSessionAuditEntry(KiemToanHanhDongMa.AUTH_REAUTH_FAILED,
                        KiemToanKetQua.FAILURE, KiemToanLyDoMa.AUTH_INVALID, hienTai));
                return false;
            }
            if (authenticated.idNguoiDung() != phienThanhVien.getUserId()
                    || !authenticated.tenTaiKhoan().equals(phienThanhVien.getUsername())) {
                dispatchAudit(buildSessionAuditEntry(KiemToanHanhDongMa.AUTH_REAUTH_FAILED,
                        KiemToanKetQua.DENIED, KiemToanLyDoMa.AUTH_FORBIDDEN, hienTai));
                return false;
            }
            vaiTroDaChon = authenticated.cacVaiTro().stream()
                    .filter(r -> r.id() == phienThanhVien.getRoleId()
                            && r.ma().equals(phienThanhVien.getRoleCode()))
                    .findFirst().orElse(null);
            if (vaiTroDaChon == null) {
                dispatchAudit(buildSessionAuditEntry(KiemToanHanhDongMa.AUTH_REAUTH_FAILED,
                        KiemToanKetQua.DENIED, KiemToanLyDoMa.ACCOUNT_REVOKED, hienTai));
                return false;
            }
            phamViDaChon = authenticated.cacPhamViLamViec().stream()
                    .filter(s -> s.idCoSo() == phienThanhVien.getFacilityId()
                            && s.idKhoa() == phienThanhVien.getDepartmentId())
                    .findFirst().orElse(null);
            if (phamViDaChon == null) {
                dispatchAudit(buildSessionAuditEntry(KiemToanHanhDongMa.AUTH_REAUTH_FAILED,
                        KiemToanKetQua.DENIED, KiemToanLyDoMa.SCOPE_MISMATCH, hienTai));
                return false;
            }
            banGocMaPhien = phienThanhVien.getSessionId();
            thanhCongBanGhi = buildSessionAuditEntry(KiemToanHanhDongMa.AUTH_REAUTH_SUCCESS,
                    KiemToanKetQua.SUCCESS, null, hienTai);
        }

        // Ghi cơ sở dữ liệu bên ngoài monitor của dịch vụ để bộ hẹn giờ Swing không chặn EDT.
        try {
            new GhiNhatKyKiemToanHandler(congGhiKiemToanThanhVien).recordDocLap(thanhCongBanGhi);
        } catch (RuntimeException ex) {
            reportAuditFailure(KiemToanHanhDongMa.AUTH_REAUTH_SUCCESS);
            return false;
        }

        boolean thongBao = false;
        synchronized (phienThanhVien) {
            if (!Objects.equals(banGocMaPhien, phienThanhVien.getSessionId())) return false;
            State hienTaiKhoaTrangThai = evaluate();
            if (hienTaiKhoaTrangThai != banGocKhoaTrangThai) return false;
            if (!dongHoThanhVien.instant().isBefore(hienTai.plus(chinhSachThanhVien.thoiGianChoKhongHoatDong()))
                    || !dongHoThanhVien.instant().isBefore(hienTai.plus(chinhSachThanhVien.thoiGianPhienToiDa()))) return false;
            String maGiuLaiTram = phienThanhVien.getStationId();
            String maGiuLaiMayTram = phienThanhVien.getWorkstationId();
            if (hienTaiKhoaTrangThai == State.LOCKED_ABSOLUTE) {
                startSession(new DaHoanTatDangNhapPhien(authenticated.idNguoiDung(), authenticated.tenTaiKhoan(),
                        authenticated.hoTen(), vaiTroDaChon, phamViDaChon, UUID.randomUUID(), hienTai));
                if (maGiuLaiTram != null && !maGiuLaiTram.isEmpty()) phienThanhVien.setStationId(maGiuLaiTram);
                if (maGiuLaiMayTram != null && !maGiuLaiMayTram.isEmpty()) {
                    phienThanhVien.setWorkstationId(maGiuLaiMayTram);
                }
            } else {
                phienThanhVien.setLocked(false, false);
                phienThanhVien.setLastActivityAt(hienTai);
                thongBao = true;
            }
        }
        if (thongBao) {
            notifyListeners();
        }
        return true;
    }

    // Xử lý đăng xuất
    public void logout() {
        clear();
    }

    // Xóa trắng
    public void clear() {
        boolean daCoPhien;
        HeThongKiemToanNhapLieu dangXuatBanGhi = null;
        synchronized (phienThanhVien) {
            if (!ownsSession()) return;
            daCoPhien = hasValidBoundedSession() || phienThanhVien.isLoggedOn();
            if (hasValidBoundedSession()) {
                dangXuatBanGhi = buildSessionAuditEntry(
                        KiemToanHanhDongMa.AUTH_LOGOUT,
                        KiemToanKetQua.SUCCESS,
                        null,
                        dongHoThanhVien.instant());
            }
            phienThanhVien.clearSession();
            maPhienSoHuu = null;
        }
        if (dangXuatBanGhi != null) {
            dispatchAudit(dangXuatBanGhi);
        }
        if (daCoPhien) {
            notifyListeners();
        }
    }

    // Xử lý trạng thái
    public State state() {
        return evaluate();
    }

    // Tìm đang hoạt động phiên làm việc
    @Override
    public Optional<ActiveSession> findPhienDangHoatDong(UUID requestedSessionId) {
        synchronized (phienThanhVien) {
            State hienTaiTrangThai = evaluate();
            if (!ownsSession()) return Optional.empty();
            UUID hienTaiMaPhien = parseSessionId(phienThanhVien.getSessionId());
            if (hienTaiMaPhien == null || !hienTaiMaPhien.equals(requestedSessionId)) {
                return Optional.empty();
            }
            Instant hienTai = dongHoThanhVien.instant();
            boolean chuaHetHan = phienThanhVien.getAbsoluteExpiresAt() != null
                    && hienTai.isBefore(phienThanhVien.getAbsoluteExpiresAt());
            return Optional.of(new ActiveSession(
                    hienTaiMaPhien,
                    phienThanhVien.getUserId(),
                    phienThanhVien.getRoleId(),
                    phienThanhVien.getRoleCode(),
                    phienThanhVien.getFacilityId(),
                    phienThanhVien.getDepartmentId(),
                    hienTaiTrangThai == State.ACTIVE,
                    !phienThanhVien.isLocked(),
                    chuaHetHan));
        }
    }

    // Lấy thông tin hiện tại authorization ngữ cảnh
    public Optional<PhanQuyenNguCanh> currentAuthorizationContext() {
        synchronized (phienThanhVien) {
            if (evaluate() != State.ACTIVE) return Optional.empty();
            UUID hienTaiMaPhien = parseSessionId(phienThanhVien.getSessionId());
            if (hienTaiMaPhien == null) return Optional.empty();
            PhanQuyenNguCanh nguCanh = new PhanQuyenNguCanh(
                    phienThanhVien.getUserId(), phienThanhVien.getRoleId(), phienThanhVien.getRoleCode(),
                    phienThanhVien.getFacilityId(), phienThanhVien.getDepartmentId(), hienTaiMaPhien);
            return nguCanh.isValid() ? Optional.of(nguCanh) : Optional.empty();
        }
    }

    /**
     * Tạo siêu dữ liệu kiểm toán riêng cho từng thao tác, không dùng lại mã tương quan của phiên.
     */
    public Optional<KiemToanTacNhanNguCanh> currentAuditActorContext() {
        synchronized (phienThanhVien) {
            if (evaluate() != State.ACTIVE) return Optional.empty();
            UUID maPhien = parseSessionId(phienThanhVien.getSessionId());
            if (maPhien == null || phienThanhVien.getUserId() <= 0 || phienThanhVien.getRoleId() <= 0
                    || phienThanhVien.getFacilityId() <= 0 || phienThanhVien.getDepartmentId() <= 0) return Optional.empty();
            String maVaiTro = normalizeRoleCode(phienThanhVien.getRoleCode());
            if (maVaiTro == null) return Optional.empty();
            return Optional.of(new KiemToanTacNhanNguCanh(phienThanhVien.getUserId(), phienThanhVien.getRoleId(), maVaiTro,
                    phienThanhVien.getFacilityId(), phienThanhVien.getDepartmentId(),
                    normalizeWorkstationId(phienThanhVien.getWorkstationId(), phienThanhVien.getStationId()), UUID.randomUUID()));
        }
    }

    // Xử lý cuối cùng kiểm toán diagnostic
    public String lastAuditDiagnostic() {
        return cuoiKiemToanChanDoan;
    }

    // Xử lý owns phiên làm việc
    private boolean ownsSession() {
        return maPhienSoHuu != null && maPhienSoHuu.equals(phienThanhVien.getSessionId());
    }

    // Kiểm tra có tồn tại hợp lệ bounded phiên làm việc
    private boolean hasValidBoundedSession() {
        return ownsSession() && phienThanhVien.isLoggedOn()
                && phienThanhVien.getSessionId() != null
                && parseSessionId(phienThanhVien.getSessionId()) != null
                && phienThanhVien.getUserId() > 0 && phienThanhVien.getRoleId() > 0
                && normalizeRoleCode(phienThanhVien.getRoleCode()) != null
                && phienThanhVien.getFacilityId() > 0 && phienThanhVien.getDepartmentId() > 0
                && phienThanhVien.getIssuedAt() != null
                && phienThanhVien.getLastActivityAt() != null
                && phienThanhVien.getAbsoluteExpiresAt() != null;
    }

    // Dựng phiên làm việc kiểm toán entry
    private HeThongKiemToanNhapLieu buildSessionAuditEntry(
            KiemToanHanhDongMa actionCode,
            KiemToanKetQua outcome,
            KiemToanLyDoMa reasonCode,
            Instant occurredAtUtc) {
        Integer maNguoiThucHien = phienThanhVien.getUserId() > 0 ? phienThanhVien.getUserId() : null;
        Integer maVaiTro2 = phienThanhVien.getRoleId() > 0 ? phienThanhVien.getRoleId() : null;
        String maVaiTro = normalizeRoleCode(phienThanhVien.getRoleCode());
        if (maVaiTro2 == null || maVaiTro == null) {
            maVaiTro2 = null;
            maVaiTro = null;
        }
        Integer maCoSo = phienThanhVien.getFacilityId() > 0 ? phienThanhVien.getFacilityId() : null;
        Integer maKhoa = phienThanhVien.getDepartmentId() > 0 ? phienThanhVien.getDepartmentId() : null;
        KiemToanTaiNguyenLoai loaiTaiNguyen = maNguoiThucHien != null ? KiemToanTaiNguyenLoai.EMPLOYEE : null;
        Integer maTaiNguyen = maNguoiThucHien;
        String maMayTram = normalizeWorkstationId(phienThanhVien.getWorkstationId(), phienThanhVien.getStationId());
        UUID maLienKet = parseOrGenerateCorrelationId(phienThanhVien.getSessionId());
        return new HeThongKiemToanNhapLieu(
                maNguoiThucHien,
                maVaiTro2,
                maVaiTro,
                maCoSo,
                maKhoa,
                actionCode,
                loaiTaiNguyen,
                maTaiNguyen,
                outcome,
                reasonCode,
                occurredAtUtc != null ? occurredAtUtc : dongHoThanhVien.instant(),
                maMayTram,
                maLienKet);
    }

    // Điều phối kiểm toán
    private void dispatchAudit(HeThongKiemToanNhapLieu entry) {
        if (entry == null) return;
        java.util.concurrent.CompletableFuture<Void> dangCho = new java.util.concurrent.CompletableFuture<>();
        dangChoCacKiemToan.add(dangCho);
        Runnable ghiTacVu = () -> {
            try {
                new GhiNhatKyKiemToanHandler(congGhiKiemToanThanhVien).recordDocLap(entry);
            } catch (RuntimeException ex) {
                reportAuditFailure(entry.maHanhDong());
            } finally {
                dangCho.complete(null);
                dangChoCacKiemToan.remove(dangCho);
            }
        };
        try {
            kiemToanBoThucThi.execute(() -> {
                if (SwingUtilities.isEventDispatchThread()) {
                    MAC_DINH_KIEM_TOAN_BO_THUC_THI.execute(ghiTacVu);
                } else {
                    ghiTacVu.run();
                }
            });
        } catch (RuntimeException ex) {
            reportAuditFailure(entry.maHanhDong());
            dangCho.complete(null);
            dangChoCacKiemToan.remove(dangCho);
        }
    }

    /** Chờ tác vụ kết thúc trong thời hạn giới hạn; quyền truy cập đã bị thu hồi trước khi chờ. */
    public boolean awaitPendingAudits(java.time.Duration timeout) {
        if (SwingUtilities.isEventDispatchThread()) throw new IllegalStateException("Audit drain requires a worker.");
        try {
            java.util.concurrent.CompletableFuture.allOf(
                    dangChoCacKiemToan.toArray(java.util.concurrent.CompletableFuture[]::new))
                    .get(timeout.toMillis(), java.util.concurrent.TimeUnit.MILLISECONDS);
            return true;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        } catch (java.util.concurrent.ExecutionException | java.util.concurrent.TimeoutException ex) {
            reportAuditFailure(KiemToanHanhDongMa.AUTH_LOGOUT);
        }
        return false;
    }

    // Xử lý báo cáo kiểm toán failure
    private void reportAuditFailure(KiemToanHanhDongMa actionCode) {
        String hopLeChanDoan = "Không thể ghi nhật ký phiên làm việc cho sự kiện " + actionCode.name() + ".";
        this.cuoiKiemToanChanDoan = hopLeChanDoan;
        if (chanDoanBoTiepNhan != null) {
            try {
                chanDoanBoTiepNhan.accept(hopLeChanDoan);
            } catch (RuntimeException ignored) {
                // Keep session transition unaffected even if diagnostic listener fails.
            }
        }
        BO_GHI_NHAT_KY.warning(hopLeChanDoan);
    }

    // Chuẩn hóa vai trò mã
    private static String normalizeRoleCode(String roleCode) {
        if (roleCode == null || roleCode.isBlank()) return null;
        String ungVien = roleCode.trim().toUpperCase(Locale.ROOT);
        return MA_VAI_TRO_MAU.matcher(ungVien).matches() ? ungVien : null;
    }

    // Chuẩn hóa workstation mã định danh
    private static String normalizeWorkstationId(String workstationId, String stationId) {
        String tho = (workstationId != null && !workstationId.isBlank()) ? workstationId : stationId;
        if (tho == null || tho.isBlank()) return null;
        String ungVien = tho.trim();
        return MAY_TRAM_ID_MAU.matcher(ungVien).matches() ? ungVien : null;
    }

    // Phân tích hoặc generate correlation mã định danh
    private static UUID parseOrGenerateCorrelationId(String sessionId) {
        if (sessionId == null || sessionId.isBlank()) return UUID.randomUUID();
        try {
            return UUID.fromString(sessionId.trim());
        } catch (IllegalArgumentException ignored) {
            return UUID.randomUUID();
        }
    }

    // Phân tích phiên làm việc mã định danh
    private static UUID parseSessionId(String sessionId) {
        if (sessionId == null || sessionId.isBlank()) return null;
        try {
            return UUID.fromString(sessionId.trim());
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }
}
