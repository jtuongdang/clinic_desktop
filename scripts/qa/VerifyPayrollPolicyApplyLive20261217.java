package vn.clinicmanagement.desktop.core.session;

import vn.clinicmanagement.infrastructure.persistence.hethong.HeThongRepository;
import vn.clinicmanagement.infrastructure.persistence.hethong.KiemToanRepository;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.nhansu.NhanSuQueryRepository;
import vn.clinicmanagement.infrastructure.persistence.nhansu.NhanVienRepository;
import vn.clinicmanagement.infrastructure.persistence.nhansu.tienluong.CauHinhThamSoLuongRepository;
import vn.clinicmanagement.infrastructure.persistence.nhansu.tienluong.GhiKyLuongRepository;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;

import vn.clinicmanagement.application.payroll.dto.CauHinhThamSoLuongDTO;
import vn.clinicmanagement.application.payroll.period.GhiKyLuongHandler;
import vn.clinicmanagement.application.payroll.policy.CauHinhThamSoLuongHandler;

import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanRepository;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;

import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.desktop.modules.hr.NhanSuCompositionRoot;
import vn.clinicmanagement.desktop.modules.system.views.CauHinhThamSoLuongDieuKhien;

import javax.swing.*;
import javax.swing.table.*;
import java.math.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.sql.*;
import java.time.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.atomic.*;
import java.util.function.*;

/** Real Swing save + real SQL Server recalculation. Every write MUST roll back. */
public final class VerifyPayrollPolicyApplyLive20261217 {
    private static final List<String> CAC_BANG = List.of("CauHinhThamSoLuong", "BangLuong", "KyLuong", "NhanVien",
            "NhanVienVaiTro", "NhanVienKhoa", "ChamCong", "LichLamViec", "CaTruc", "LuotKham");
    private static final List<String> cacKiemTraThanhVien = new ArrayList<>(), cacGhiChuThanhVien = new ArrayList<>();
    private static final List<HeThongKiemToanNhapLieu> kiemToanCacSuKien = new ArrayList<>();
    private record Amounts(BigDecimal allowance, BigDecimal commission, BigDecimal deduction, BigDecimal net) {}
    private static final class Attendance {
        int soLuongThanhVien, vang, soCaDem;
        BigDecimal soGioThanhVien = BigDecimal.ZERO, muonThanhVien = BigDecimal.ZERO;
    }
    private static CauHinhThamSoLuongDieuKhien khungHienThiThanhVien;
    private static JTable bangThanhVien;
    private static final AtomicInteger cacTacVuNenThanhVien = new AtomicInteger();
    private static final AtomicReference<CauHinhThamSoLuongDieuKhien.LoadState> trangThaiThanhVien = new AtomicReference<>();

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        Path baoCao = Path.of("reports/payroll-policy-live-2026-12-17/result.md");
        Files.createDirectories(baoCao.getParent());
        Map<String, String> truoc;
        try (var c = SqlConnection.getConnection()) {
            require("clinicDb".equals(c.getCatalog()), "Wrong database");
            truoc = fingerprint(c);
        }
        var giaoDich = new JdbcGiaoDichQuanLy();
        var cp = new JdbcConnectionProvider(giaoDich);
        var cacNhanVien = new NhanVienRepository(cp);
        var doc = new NhanSuQueryRepository(cp);
        var chinhSachKhoLuuTru = new CauHinhThamSoLuongRepository(cp);
        var thucKiemToan = new KiemToanRepository(cp, SqlConnection::getConnection);
        IKiemToanRepository kiemToan = new IKiemToanRepository() {
            public void recordTrongGiaoDichHienTai(HeThongKiemToanNhapLieu e) { thucKiemToan.recordTrongGiaoDichHienTai(e); kiemToanCacSuKien.add(e); }
            public void recordDocLap(HeThongKiemToanNhapLieu e) { throw new AssertionError("Independent write forbidden"); }
            public void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu e) { throw new AssertionError("Medical write forbidden"); }
            public void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu e) { throw new AssertionError("Medical write forbidden"); }
        };
        var auth = new PhanQuyenDichVu(KhamBenhPhienNguCanh::findActiveSession, cacNhanVien, new HeThongRepository(cp));
        var chinhSach = new CauHinhThamSoLuongHandler(chinhSachKhoLuuTru, auth, kiemToan, giaoDich);
        var bangLuong = new GhiKyLuongHandler(new GhiKyLuongRepository(cp), auth, kiemToan, giaoDich);
        var nguoi = cacNhanVien.findTheoTenDangNhap("admin").orElseThrow();
        var vaiTro = cacNhanVien.getVaiTroDaPhanCong(nguoi.getId()).stream().filter(r -> "ADMIN".equals(r.getTenVaiTro())).findFirst().orElseThrow();
        var phamVi = cacNhanVien.getPhamViLamViecDaPhanCong(nguoi.getId()).get(0);
        SwingUtilities.invokeAndWait(() -> {
            var hienTai = Instant.now(); var phien = NguoiDungPhien.getInstance();
            phien.setSession(nguoi.getId(), nguoi.getUsername(), nguoi.getHoTen(),
                    new DaXacThucNguoiDung.RoleChoice(vaiTro.getId(), vaiTro.getTenVaiTro(), vaiTro.getTenVaiTro()),
                    new DaXacThucNguoiDung.WorkScopeChoice(phamVi.maCoSo(), phamVi.tenCoSo(), phamVi.maKhoa(), phamVi.tenKhoa()));
            phien.setLifecycleMetadata(UUID.randomUUID().toString(), hienTai, hienTai, hienTai.plusSeconds(600));
            try {
                bangThanhVien = new JTable();
                var hamKhoiTao = CauHinhThamSoLuongDieuKhien.class.getDeclaredConstructor(java.awt.Component.class, JTable.class,
                        JTableHeader.class, AtomicInteger.class, BiConsumer.class, Consumer.class, Supplier.class);
                hamKhoiTao.setAccessible(true);
                Supplier<NhanSuCompositionRoot.Services> boTao = () -> new NhanSuCompositionRoot.Services(null, null, null, doc, bangLuong, chinhSach);
                khungHienThiThanhVien = hamKhoiTao.newInstance(new JPanel(), bangThanhVien, bangThanhVien.getTableHeader(), cacTacVuNenThanhVien,
                        (BiConsumer<DefaultTableModel, TableRowSorter<DefaultTableModel>>)(m, s) -> {},
                        (Consumer<CauHinhThamSoLuongDieuKhien.LoadState>)trangThaiThanhVien::set, boTao);
                khungHienThiThanhVien.loadHeThongCauHinhThamSoLuong();
            } catch (Exception ex) { throw new RuntimeException(ex); }
        });
        waitWorkers();
        require(trangThaiThanhVien.get().status() == CauHinhThamSoLuongDieuKhien.LoadStatus.READY, "UI initial load failed");
        pass("Màn hình Swing tải cấu hình thật qua handler/repository sản xuất");
        var thatBai = new AtomicReference<Throwable>();
        var ketQuaThamChieu = new AtomicReference<KetQua<Object>>();
        SwingUtilities.invokeAndWait(() -> ketQuaThamChieu.set(giaoDich.inTransaction(() -> {
            try (var phienMuonKetNoi = cp.acquire()) {
                var c = phienMuonKetNoi.connection();
                try (var cauLenh = c.createStatement()) { cauLenh.execute("SET LOCK_TIMEOUT 5000"); }
                var nguoiThucHien = Objects.requireNonNull(KhamBenhPhienNguCanh.current());
                require(chinhSach.canManage(nguoiThucHien) && bangLuong.canAccess(nguoiThucHien), "Real admin assignment rejected");
                var cacChinhSach = chinhSach.listAll();
                require(cacChinhSach.size() == 1 && cacChinhSach.get(0).idVaiTro() == null && cacChinhSach.get(0).idKhoa() == null,
                        "This acceptance scenario requires the actual single default policy");
                var banGoc = cacChinhSach.get(0);
                var cacKy = doc.getTongHopCacKyLuong();
                var mo = cacKy.stream().filter(p -> !p.daChot()).max(Comparator.comparingInt(p -> p.nam() * 12 + p.thang())).orElseThrow();
                var thang = YearMonth.of(mo.nam(), mo.thang());
                cacGhiChuThanhVien.add("Kỳ thử: " + mo.thang() + "/" + mo.nam() + " (ID " + mo.id() + "), ban đầu " + mo.soNhanVien() + " dòng lương.");
                require(success(bangLuong.calculate(mo.thang(), mo.nam(), nguoiThucHien)) == mo.id(), "Wrong payroll period");
                verifyAmounts(c, mo.id(), thang, banGoc);
                pass("Tính lại kỳ đang mở trên dữ liệu hiện có, đối chiếu độc lập phụ cấp/thù lao/khấu trừ/thực lĩnh");

                // Test only: switch all current-period amounts to automatic calculation. The outer transaction restores all flags.
                // The adjustment UI deliberately treats a supplied deduction as manual. Clear flags only as a rollback test fixture.
                update(c, "UPDATE dbo.BangLuong SET phuCapThuCong=0,thuLaoKhamThuCong=0,khauTruThuCong=0 WHERE maKyLuong=? AND isDeleted=0", mo.id());
                createAttendanceCases(c, thang);
                success(bangLuong.calculate(mo.thang(), mo.nam(), nguoiThucHien));
                verifyAmounts(c, mo.id(), thang, banGoc);
                pass("Dữ liệu thử trong giao dịch bao phủ vắng mặt, muộn/sớm, OT, trực đêm và chuyên cần; không tạo hồ sơ khám");
                var changed = new CauHinhThamSoLuongDTO(banGoc.id(), null, banGoc.tenVaiTro(), null, banGoc.tenKhoa(),
                        n("45000"), n("20"), n("80"), n("2"), n("120000"), n("250000"), n("0.0875"), true);
                String cacKhoanLuongTruocLuu = digest(c, "SELECT * FROM dbo.BangLuong ORDER BY id");
                int daChon = -1;
                for (int r = 0; r < bangThanhVien.getRowCount(); r++) if (Objects.equals(bangThanhVien.getValueAt(r, 0), banGoc.tenVaiTro())) daChon = r;
                require(daChon >= 0, "No policy selected in actual UI");
                bangThanhVien.setRowSelectionInterval(daChon, daChon);
                String[] entered = {"45,000", "20", "80", "2", "120,000", "250,000", "8.75"};
                for (int col = 2; col <= 8; col++) bangThanhVien.setValueAt(entered[col - 2], daChon, col);
                khungHienThiThanhVien.saveHeThongThamSoLuongDaChon();
                var daLuu = chinhSach.listAll().get(0);
                equalPolicy(changed, daLuu);
                pass("Sửa 7 ô rồi gọi nút Lưu Cấu Hình của màn hình thật: CSDL lưu đúng toàn bộ giá trị");
                require(daLuu.tyLeBaoHiemXaHoi().compareTo(n("0.0875")) == 0, "UI insurance percent conversion failed");
                pass("BHXH nhập 8,75% trên giao diện được lưu thành 0,0875 trong CSDL");
                require(cacKhoanLuongTruocLuu.equals(digest(c, "SELECT * FROM dbo.BangLuong ORDER BY id")), "Saving policy changed wages without recalculation");
                pass("Lưu cấu hình chưa tự sửa bảng lương; phải tính lại kỳ đang mở");
                require(success(bangLuong.calculate(mo.thang(), mo.nam(), nguoiThucHien)) == mo.id(), "Recalculation changed period");
                var baseline = verifyAmounts(c, mo.id(), thang, changed);
                int hoatDong2 = scalar(c, "SELECT COUNT(*) FROM dbo.NhanVien WHERE isDeleted=0 AND hoatDong=1");
                require(baseline.size() == hoatDong2, "Missing active staff");
                cacGhiChuThanhVien.add("Tính lại tạo/cập nhật đủ " + baseline.size() + " dòng cho " + hoatDong2 + " nhân sự hoạt động trong giao dịch thử.");
                pass("Tính lại dùng cấu hình vừa lưu; toàn bộ " + baseline.size() + " dòng khớp công thức tính độc lập bằng Java");

                String[] cacNhan = {"Đơn giá lượt khám", "Công chuẩn", "Giờ chuẩn", "Hệ số OT", "Phụ cấp trực", "Thưởng chuyên cần", "Tỷ lệ BHXH"};
                String[] cacBienThe = {"50000", "25", "40", "2.5", "150000", "300000", "0.09"};
                for (int i = 0; i < cacNhan.length; i++) {
                    var bienThe = variant(changed, i, cacBienThe[i]);
                    success(chinhSach.save(bienThe, nguoiThucHien));
                    equalPolicy(bienThe, chinhSach.listAll().get(0));
                    success(bangLuong.calculate(mo.thang(), mo.nam(), nguoiThucHien));
                    var thucTe = verifyAmounts(c, mo.id(), thang, bienThe);
                    int truong = i == 0 ? 1 : (i == 1 || i == 6 ? 2 : 0);
                    boolean soTienDaDoi = thucTe.entrySet().stream().anyMatch(e ->
                            component(e.getValue(), truong).compareTo(component(baseline.get(e.getKey()), truong)) != 0);
                    require(soTienDaDoi, "No financial effect observed for " + cacNhan[i]);
                    pass(cacNhan[i] + ": đổi riêng tham số, lưu/đọc lại/tính lại; khoản tiền thay đổi đúng công thức");
                    cacGhiChuThanhVien.add("- " + cacNhan[i] + ": " + policyValues(changed)[i].toPlainString() + " → " + cacBienThe[i] + " (giá trị trong CSDL), PASS.");
                }
                for (var p : cacKy) if (p.daChot()) {
                    String daDongBang = digest(c, "SELECT * FROM dbo.BangLuong WHERE maKyLuong=" + p.id() + " ORDER BY id");
                    var denied = bangLuong.calculate(p.thang(), p.nam(), nguoiThucHien);
                    require(denied.isFailure() && "PAYROLL_PERIOD_LOCKED".equals(denied.getErrorCode().orElse("")), "Closed period recalculated");
                    require(daDongBang.equals(digest(c, "SELECT * FROM dbo.BangLuong WHERE maKyLuong=" + p.id() + " ORDER BY id")), "Closed period changed");
                }
                pass("Các kỳ đã chốt không bị áp dụng lại cấu hình mới");
                for (var e : kiemToanCacSuKien) require(scalar(c, "SELECT COUNT(*) FROM dbo.NhatKyHeThong WHERE correlationId=?", e.maTuongQuan().toString()) == 1, "Missing transaction audit");
                pass("Lưu tham số và tính lại ghi nhật ký thật trong cùng giao dịch");
                return KetQua.failure("LIVE_TEST_ROLLBACK", "Mandatory rollback");
            } catch (Throwable ex) {
                thatBai.set(ex);
                return KetQua.failure("LIVE_TEST_FAILED", "Rollback failed test scenario");
            }
        })));
        // Any UI refresh started after saving reads on a separate connection; rollback releases its read lock.
        waitWorkers();
        try (var c = SqlConnection.getConnection()) {
            require(truoc.equals(fingerprint(c)), "Original data changed after rollback");
            for (var e : kiemToanCacSuKien) require(scalar(c, "SELECT COUNT(*) FROM dbo.NhatKyHeThong WHERE correlationId=?", e.maTuongQuan().toString()) == 0, "Test audit committed");
        }
        pass("Kết nối mới xác nhận rollback: tham số, bảng lương, lịch/chấm công, nhân sự và lượt khám giữ nguyên");
        SwingUtilities.invokeAndWait(() -> NguoiDungPhien.getInstance().clearSession());
        var cacDongChiTiet = new ArrayList<String>();
        cacDongChiTiet.add("# Thử lưu tham số lương và áp dụng khi tính lại — 17/12/2026\n");
        cacDongChiTiet.add("CSDL thật: clinicDb / SQL Server. Nút lưu Swing chạy trên EDT ở chế độ headless; dùng handler/repository/JDBC và phân công ADMIN thật. Phiên kiểm thử riêng, không dùng mật khẩu hay ghi phiên đăng nhập.\n");
        cacDongChiTiet.add("Mọi thay đổi nằm trong một giao dịch bắt buộc rollback, gồm cả dữ liệu chấm công thử và nhật ký. Không commit cấu hình hay bảng lương thử. Không xuất tên/mã nhân viên hoặc mức lương cá nhân. SQL Server có thể bỏ qua IDENTITY khi rollback.\n");
        cacDongChiTiet.add("Công thức đối chiếu tính riêng bằng Java từ dữ liệu nhân viên, từng bản ghi chấm công và lượt khám; không gọi lại SQL tính lương để lấy đáp án kỳ vọng. Lương cơ bản × hệ số + phụ cấp + thù lao − khấu trừ.\n");
        cacDongChiTiet.addAll(cacGhiChuThanhVien); cacDongChiTiet.add("");
        for (String kiemTra : cacKiemTraThanhVien) cacDongChiTiet.add("- PASS: " + kiemTra);
        if (thatBai.get() != null) cacDongChiTiet.add("\nFAILED: " + thatBai.get().getClass().getSimpleName() + ": " + thatBai.get().getMessage());
        cacDongChiTiet.add("\nKiểm tra đạt: " + cacKiemTraThanhVien.size() + ". Nhật ký giao dịch đã đối chiếu: " + kiemToanCacSuKien.size() + ".");
        Files.write(baoCao, cacDongChiTiet, StandardCharsets.UTF_8);
        if (thatBai.get() != null) throw new IllegalStateException("Verification failed; rollback verified", thatBai.get());
        require("LIVE_TEST_ROLLBACK".equals(ketQuaThamChieu.get().getErrorCode().orElse("")), "Mandatory rollback result missing");
        System.out.println("PASS " + cacKiemTraThanhVien.size() + " checks; all seven parameters affect real recalculation; rollbackVerified=true");
        System.out.println("Report: " + baoCao.toAbsolutePath());
    }

    private static void createAttendanceCases(Connection c, YearMonth month) throws Exception {
        String sql = "SELECT llv.maNhanVien,cc.id,llv.id AS scheduleId FROM dbo.ChamCong cc JOIN dbo.LichLamViec llv ON llv.id=cc.maLichLamViec WHERE cc.isDeleted=0 AND llv.isDeleted=0 AND llv.ngayLamViec>=? AND llv.ngayLamViec<? ORDER BY llv.maNhanVien,cc.id";
        Map<Integer,List<int[]>> theoNhanVien = new LinkedHashMap<>();
        try (var p = c.prepareStatement(sql)) {
            bindMonth(p, month);
            try (var r = p.executeQuery()) { while (r.next()) theoNhanVien.computeIfAbsent(r.getInt(1), k -> new ArrayList<>()).add(new int[]{r.getInt(2),r.getInt(3)}); }
        }
        var cacDong = theoNhanVien.values().stream().filter(r -> r.size() >= 12).findFirst().orElseThrow();
        int dem = scalar(c, "SELECT TOP 1 id FROM dbo.CaTruc WHERE isDeleted=0 AND (UPPER(tenCa) LIKE N'%ĐÊM%' OR UPPER(tenCa) LIKE N'%DEM%' OR UPPER(tenCa) LIKE N'%TRỰC%') ORDER BY id");
        require(update(c, "UPDATE dbo.ChamCong SET trangThai='VANG_MAT',soGioLam=0,soGioDiMuon=0,soGioVeSom=0 WHERE id=?", cacDong.get(0)[0]) == 1, "Absent fixture failed");
        require(update(c, "UPDATE dbo.ChamCong SET trangThai='DI_MUON_VE_SOM',soGioLam=8,soGioDiMuon=1.25,soGioVeSom=0.75 WHERE id=?", cacDong.get(1)[0]) == 1, "Late fixture failed");
        require(update(c, "UPDATE dbo.LichLamViec SET maCaTruc=? WHERE id=?", dem, cacDong.get(2)[1]) == 1, "Night fixture failed");
    }

    private static Map<Integer, Amounts> verifyAmounts(Connection c, int period, YearMonth month, CauHinhThamSoLuongDTO rule) throws Exception {
        Map<Integer, Amounts> ketQua = new LinkedHashMap<>();
        String sql = "SELECT bl.*,nv.luongCoBan AS employeeBase,nv.heSoLuong AS employeeFactor,nv.phuCap AS employeeAllowance FROM dbo.BangLuong bl JOIN dbo.NhanVien nv ON nv.id=bl.maNhanVien WHERE bl.maKyLuong=? AND bl.isDeleted=0 ORDER BY bl.id";
        try (var p = c.prepareStatement(sql)) {
            p.setInt(1, period);
            try (var r = p.executeQuery()) {
                while (r.next()) {
                    int nhanVien = r.getInt("maNhanVien"), id = r.getInt("id");
                    BigDecimal coSo = coalesce(r.getBigDecimal("employeeBase"), r.getBigDecimal("luongCoBan"), BigDecimal.ZERO);
                    BigDecimal heSo = coalesce(r.getBigDecimal("employeeFactor"), r.getBigDecimal("heSoLuong"), BigDecimal.ONE);
                    Attendance a = attendance(c, nhanVien, month);
                    BigDecimal tangCa = a.soGioThanhVien.subtract(rule.soGioCongChuan()).max(BigDecimal.ZERO);
                    BigDecimal theoGio = coSo.divide(rule.soGioCongChuan(), 15, RoundingMode.HALF_UP);
                    BigDecimal phuCap2 = nz(r.getBigDecimal("employeeAllowance"))
                            .add(round(tangCa.multiply(theoGio).multiply(rule.heSoTangCa())))
                            .add(rule.phuCapCaTruc().multiply(BigDecimal.valueOf(a.soCaDem)))
                            .add(a.soLuongThanhVien > 0 && a.vang == 0 && a.muonThanhVien.signum() == 0 ? rule.thuongChuyenCan() : BigDecimal.ZERO);
                    BigDecimal hoaHong = rule.tyLeKhamLuot().multiply(BigDecimal.valueOf(visits(c, nhanVien, month)));
                    BigDecimal khauTru = round(theoGio.multiply(a.muonThanhVien)
                            .add(coSo.divide(rule.soNgayCongChuan(), 15, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(a.vang)))
                            .add(coSo.multiply(rule.tyLeBaoHiemXaHoi())));
                    if (r.getBoolean("phuCapThuCong")) phuCap2 = r.getBigDecimal("tongPhuCap");
                    if (r.getBoolean("thuLaoKhamThuCong")) hoaHong = r.getBigDecimal("tongThuLaoKham");
                    if (r.getBoolean("khauTruThuCong")) khauTru = r.getBigDecimal("tongKhauTru");
                    BigDecimal thucLinh2 = coSo.multiply(heSo).add(phuCap2).add(hoaHong).subtract(khauTru);
                    equal(phuCap2,r.getBigDecimal("tongPhuCap"),"Allowance mismatch line " + id);
                    equal(hoaHong,r.getBigDecimal("tongThuLaoKham"),"Commission mismatch line " + id);
                    equal(khauTru,r.getBigDecimal("tongKhauTru"),"Deduction mismatch line " + id);
                    equal(thucLinh2,r.getBigDecimal("thucLinh"),"Net mismatch line " + id);
                    ketQua.put(id,new Amounts(phuCap2,hoaHong,khauTru,thucLinh2));
                }
            }
        }
        require(!ketQua.isEmpty(), "No wages verified");
        return ketQua;
    }

    private static Attendance attendance(Connection c, int employee, YearMonth month) throws SQLException {
        Attendance a = new Attendance();
        String sql = "SELECT cc.trangThai,cc.soGioLam,cc.soGioDiMuon,cc.soGioVeSom,ct.tenCa FROM dbo.ChamCong cc JOIN dbo.LichLamViec llv ON llv.id=cc.maLichLamViec LEFT JOIN dbo.CaTruc ct ON ct.id=llv.maCaTruc WHERE cc.isDeleted=0 AND llv.isDeleted=0 AND llv.maNhanVien=" + employee + " AND llv.ngayLamViec>=? AND llv.ngayLamViec<?";
        try (var p = c.prepareStatement(sql)) {
            bindMonth(p, month);
            try (var r = p.executeQuery()) { while (r.next()) {
                a.soLuongThanhVien++; String trangThai2 = r.getString(1);
                if ("VANG_MAT".equals(trangThai2) || "NGHI_KHONG_PHEP".equals(trangThai2)) { a.vang++; continue; }
                if (trangThai2 == null || "NGHI_PHEP".equals(trangThai2)) continue;
                a.soGioThanhVien = a.soGioThanhVien.add(nz(r.getBigDecimal(2)));
                a.muonThanhVien = a.muonThanhVien.add(nz(r.getBigDecimal(3))).add(nz(r.getBigDecimal(4)));
                String caTruc = Objects.toString(r.getString(5), "").toUpperCase(Locale.ROOT);
                if (caTruc.contains("TRỰC") || caTruc.contains("TRUC") || caTruc.contains("ĐÊM") || caTruc.contains("DEM")) a.soCaDem++;
            }}
        }
        return a;
    }
    private static int visits(Connection c,int employee,YearMonth month)throws SQLException {
        try (var p=c.prepareStatement("SELECT COUNT(*) FROM dbo.LuotKham WHERE isDeleted=0 AND maBacSi="+employee+" AND thoiGianTiepNhan>=? AND thoiGianTiepNhan<?")) {
            bindMonth(p,month); try(var r=p.executeQuery()){r.next();return r.getInt(1);}
        }
    }
    private static BigDecimal[] policyValues(CauHinhThamSoLuongDTO p) { return new BigDecimal[]{p.tyLeKhamLuot(),p.soNgayCongChuan(),p.soGioCongChuan(),p.heSoTangCa(),p.phuCapCaTruc(),p.thuongChuyenCan(),p.tyLeBaoHiemXaHoi()}; }
    private static CauHinhThamSoLuongDTO variant(CauHinhThamSoLuongDTO p,int field,String value) {
        var v=policyValues(p);v[field]=n(value);
        return new CauHinhThamSoLuongDTO(p.id(),p.idVaiTro(),p.tenVaiTro(),p.idKhoa(),p.tenKhoa(),v[0],v[1],v[2],v[3],v[4],v[5],v[6],p.dangHoatDong());
    }
    private static void equalPolicy(CauHinhThamSoLuongDTO expected,CauHinhThamSoLuongDTO actual) {
        var a=policyValues(expected);var b=policyValues(actual);for(int i=0;i<a.length;i++)equal(a[i],b[i],"Saved policy mismatch field "+i);
    }
    private static BigDecimal component(Amounts a,int field){return switch(field){case 0->a.allowance();case 1->a.commission();default->a.deduction();};}
    private static void waitWorkers()throws Exception {long ketThuc=System.currentTimeMillis()+20000;while(cacTacVuNenThanhVien.get()>0&&System.currentTimeMillis()<ketThuc)Thread.sleep(20);SwingUtilities.invokeAndWait(()->{});require(cacTacVuNenThanhVien.get()==0,"UI worker timeout");}
    private static void bindMonth(PreparedStatement p,YearMonth m)throws SQLException{p.setDate(1,java.sql.Date.valueOf(m.atDay(1)));p.setDate(2,java.sql.Date.valueOf(m.plusMonths(1).atDay(1)));}
    private static int update(Connection c,String sql,Object...args)throws SQLException{try(var p=c.prepareStatement(sql)){for(int i=0;i<args.length;i++)p.setObject(i+1,args[i]);return p.executeUpdate();}}
    private static int scalar(Connection c,String sql,Object...args)throws SQLException{try(var p=c.prepareStatement(sql)){for(int i=0;i<args.length;i++)p.setObject(i+1,args[i]);try(var r=p.executeQuery()){require(r.next(),"Missing scalar");return r.getInt(1);}}}
    private static int success(KetQua<Integer> r){require(r.isSuccess(),"Operation failed: "+r.getError().map(e->e.ma()+": "+e.thongDiep()).orElse("unknown"));return r.valueOrThrow();}
    private static void equal(BigDecimal a,BigDecimal b,String message){require(a!=null&&b!=null&&a.compareTo(b)==0,message+" expected="+a+" actual="+b);}
    private static BigDecimal n(String s){return new BigDecimal(s);}
    private static BigDecimal nz(BigDecimal a){return a==null?BigDecimal.ZERO:a;}
    private static BigDecimal coalesce(BigDecimal...v){for(var x:v)if(x!=null)return x;throw new IllegalStateException();}
    private static BigDecimal round(BigDecimal a){return a.setScale(0,RoundingMode.HALF_UP);}
    private static Map<String,String> fingerprint(Connection c)throws Exception{Map<String,String> dauRa=new LinkedHashMap<>();for(String t:CAC_BANG)dauRa.put(t,digest(c,"SELECT * FROM dbo."+t+" ORDER BY id"));return dauRa;}
    private static String digest(Connection c,String sql)throws Exception{var maBam=MessageDigest.getInstance("SHA-256");try(var p=c.prepareStatement(sql);var r=p.executeQuery()){int soLuong=r.getMetaData().getColumnCount();while(r.next())for(int i=1;i<=soLuong;i++){Object o=r.getObject(i);byte[] v=o==null?new byte[]{0}:String.valueOf(o).getBytes(StandardCharsets.UTF_8);maBam.update(java.nio.ByteBuffer.allocate(4).putInt(v.length).array());maBam.update(v);}}return HexFormat.of().formatHex(maBam.digest());}
    private static void require(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    private static void pass(String message){cacKiemTraThanhVien.add(message);System.out.println("PASS: "+message);}
}
