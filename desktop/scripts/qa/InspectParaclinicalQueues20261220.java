import java.time.LocalDate;
import java.util.*;
import vn.clinicmanagement.application.authorization.interfaces.ITraCuuPhienHoatDong.ActiveSession;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.cls.handler.DanhSachChanDoanHinhAnhHandler;
import vn.clinicmanagement.application.cls.interfaces.IKiemTraPhamViGhiCanLamSang;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.*;
import vn.clinicmanagement.infrastructure.persistence.dichvu.xetnghiem.XetNghiemRepository;
import vn.clinicmanagement.infrastructure.persistence.hethong.HeThongRepository;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.*;
import vn.clinicmanagement.infrastructure.persistence.nhansu.NhanVienRepository;

/** Read-only verification against the configured database. Never creates a login or writes clinical data. */
class InspectParaclinicalQueues20261220 {
    private static final LocalDate FROM = LocalDate.of(2026, 11, 21), TO = LocalDate.of(2026, 12, 20);
    @FunctionalInterface interface Read { int get() throws Exception; }

    public static void main(String[] args) throws Exception {
        var transactions = new JdbcGiaoDichQuanLy();
        var connections = new JdbcConnectionProvider(transactions);
        var employees = new NhanVienRepository(connections);
        var employee = employees.findTheoTenDangNhap("admin").orElseThrow();
        var role = employees.getVaiTroDaPhanCong(employee.getId()).stream()
                .filter(r -> "ADMIN".equals(r.getTenVaiTro())).findFirst().orElseThrow();
        var work = employees.getPhamViLamViecDaPhanCong(employee.getId()).get(0);
        var context = new PhanQuyenNguCanh(employee.getId(), role.getId(), role.getTenVaiTro(),
                work.maCoSo(), work.maKhoa(), UUID.randomUUID());
        // The in-memory active session is confined to this verification process.
        var permissions = new PhanQuyenDichVu(id -> context.idPhien().equals(id)
                ? Optional.of(new ActiveSession(id, context.idNhanVien(), context.idVaiTro(), context.maVaiTro(),
                        context.idCoSo(), context.idKhoa(), true, true, true)) : Optional.empty(),
                employees, new HeThongRepository(connections));
        var scope = new KiemTraPhamViGhiCanLamSang(connections, permissions);
        var lab = new XetNghiemRepository(true, connections, transactions, scope);
        var imaging = new DanhSachChanDoanHinhAnhHandler(new DanhSachChanDoanHinhAnhRepository(connections));
        imaging.ganPhanQuyen(permissions); imaging.ganPhamViCanLamSang(scope);
        try (var c = SqlConnection.getConnection(); var q = c.createStatement();
             var r = q.executeQuery("SELECT DB_NAME()")) {
            r.next(); System.out.println("database=" + r.getString(1));
        }
        System.out.println("adminDepartment=" + context.idKhoa());
        System.out.println("permission=" + permissions.getPhamViDuLieu(context, "CAN_LAM_SANG", HanhDongQuyen.XEM));
        System.out.println("resolvedScope=" + scope.getPhamViXemDanhSach(context));
        measure("adminLab", () -> lab.getDanhSachPhieuXetNghiem(context, FROM, TO, 0).size());
        measure("adminImaging", () -> imaging.docDanhSach(context, FROM, TO, false, null).size());

        // Fixed department workload for comparing SQL performance before and after indexes.
        var benchmarkContext = new PhanQuyenNguCanh(6, 6, "LAB_TECH", work.maCoSo(), 4, UUID.randomUUID());
        var fixedScope = new IKiemTraPhamViGhiCanLamSang() {
            public Optional<PhamViXemDanhSach> getPhamViXemDanhSach(PhanQuyenNguCanh c) {
                return Optional.of(new PhamViXemDanhSach(c.idCoSo(), c.idKhoa(), null));
            }
            public boolean hasQuyenChiDinhDichVu(PhanQuyenNguCanh c, int id, Integer room) { return false; }
            public boolean hasQuyenHuyChiDinhDichVu(PhanQuyenNguCanh c, int id) { return false; }
            public boolean hasQuyenGhiNhanKetQuaDichVu(PhanQuyenNguCanh c, int id) { return false; }
        };
        var benchmarkLab = new XetNghiemRepository(true, connections, transactions, fixedScope);
        var benchmarkImaging = new DanhSachChanDoanHinhAnhRepository(connections);
        measure("departmentLabSql", () -> benchmarkLab.getDanhSachPhieuXetNghiem(benchmarkContext, FROM, TO, 0).size());
        measure("departmentImagingSql", () -> benchmarkImaging.docDanhSach(work.maCoSo(),
                fixedScope.getPhamViXemDanhSach(benchmarkContext).orElseThrow(), FROM, TO, false, null).size());
        if (args.length > 0 && "verify".equals(args[0])) {
            if (lab.getDanhSachPhieuXetNghiem(context, FROM, TO, 0).size() != 179
                    || imaging.docDanhSach(context, FROM, TO, false, null).size() != 90)
                throw new AssertionError("Unexpected queue counts");
            var first = lab.getDanhSachPhieuXetNghiem(context, FROM, TO, 0).get(0);
            if (!scope.hasQuyenXem(context, first.idChiDinh())) throw new AssertionError("Detail read denied");
            var details = new ChiDinhDichVuRepository(connections).getChiTietXetNghiem(
                    first.xetNghiem().stream().map(d -> d.idChiDinh()).toList(), scope.getPhamViXemDanhSach(context).orElseThrow());
            if (details.size() != first.xetNghiem().size()) throw new AssertionError("Missing result details");
            System.out.println("PASS admin queues and result details across departments");
            verifyOperations(transactions, connections, permissions, context, scope, lab);
        }
    }

    private static void verifyOperations(JdbcGiaoDichQuanLy transactions, JdbcConnectionProvider connections,
            PhanQuyenDichVu permissions, PhanQuyenNguCanh context, KiemTraPhamViGhiCanLamSang scope,
            XetNghiemRepository lab) throws Exception {
        var grants = new HeThongRepository(connections).getMaTranQuyenTheoVaiTro(context.idVaiTro());
        int checked = 0;
        for (var grant : grants) {
            if (grant.isDeleted() || !grant.isDuocPhep()) continue;
            String module = vn.clinicmanagement.domain.common.enums.MaPhanHeQuyen.chuanHoa(grant.getPhanHe());
            if (!grant.getHanhDong().apDungCho(module)) continue;
            if (permissions.getPhamViDuLieu(context, module, grant.getHanhDong())
                    .filter(vn.clinicmanagement.domain.common.enums.PhamViDuLieu.CO_SO::equals).isEmpty())
                throw new AssertionError("Missing facility permission " + grant.getPhanHe() + "/" + grant.getHanhDong());
            checked++;
        }
        System.out.println("PASS " + checked + " actual admin permission grants resolve to facility scope");
        var queue = new vn.clinicmanagement.infrastructure.persistence.khambenh.hangdoi.KhamBenhHangDoiRepository(connections);
        var visits = queue.getHangDoiTheoCoSo(context.idCoSo(), 0, 0, TO, TO);
        var differentVisit = visits.stream().filter(v -> queue.getChiTietLuotKham(v.idLuotKham())
                .orElseThrow().getMaKhoa() != context.idKhoa()).findFirst().orElseThrow();
        int visitId = differentVisit.idLuotKham();
        var visit = queue.getChiTietLuotKham(visitId).orElseThrow();
        if (vn.clinicmanagement.infrastructure.persistence.baocao.PhieuInLamSangRepository
                .getBenhAnTrongPhamVi(visitId, context.idCoSo(), 0) == null)
            throw new AssertionError("Cross-department medical record missing");
        if (vn.clinicmanagement.infrastructure.persistence.baocao.PhieuInLamSangRepository
                .getBenhAnTrongPhamVi(visitId, context.idCoSo(), context.idKhoa()) != null)
            throw new AssertionError("Department isolation lost");
        if (queue.getLichSuTrongPhamVi(visit.getMaBenhNhan(), context.idCoSo(), 0).isEmpty())
            throw new AssertionError("Cross-department history missing");
        var actions = new vn.clinicmanagement.application.examination.handler.ThaoTacHangDoiKhamBenhHandler(
                new vn.clinicmanagement.infrastructure.persistence.khambenh.hangdoi.KhamBenhThaoTacHangDoiRepository(connections));
        actions.ganPhanQuyen(permissions); actions.ganNguCanhHienTai(() -> context);
        actions.getGhiChuLuotKham(visitId);
        actions.getLichSuTaiKham(visit.getMaBenhNhan(), context.idCoSo());
        var preview = new vn.clinicmanagement.application.reports.print.BaoCaoMau("QA", "Khám bệnh", "Khám bệnh", "Phiếu khám", "", "", "");
        if (vn.clinicmanagement.infrastructure.persistence.baocao.BaoCaoXemTruocRepository
                .getDuLieuXemTruoc(preview, TO, TO, context.idCoSo(), 0).rows().isEmpty())
            throw new AssertionError("Facility report missing");
        if (vn.clinicmanagement.infrastructure.persistence.hethong.HeThongBangQuanTriRepository
                .getDuLieuChamCong(context.idCoSo(), 0).isEmpty()) throw new AssertionError("Attendance overview missing");
        System.out.println("PASS cross-department visit, history, medical record, preview and attendance reads");

        var audit = new vn.clinicmanagement.infrastructure.persistence.hethong.KiemToanWriteRepository(connections, SqlConnection::getConnection);
        var intake = new vn.clinicmanagement.infrastructure.persistence.khambenh.dieutri.TiepNhanDieuTriRepository(connections, transactions, audit);
        var pending = intake.getDanhSachTiepNhanDieuTri(context).stream()
                .filter(d -> d.idLuotKhamDichDen() == null && d.idKhoaDich() != context.idKhoa()).findFirst().orElseThrow();
        var sample = lab.getDanhSachPhieuXetNghiem(context, TO, TO, 0).stream()
                .filter(d -> d.statusEnum().isWaitingForCollection()).findFirst().orElseThrow();
        var tables = List.of("ChiDinhDichVu", "LuotKham", "TiepNhanDieuTri", "ChanDoan", "NhatKyHeThong");
        var before = snapshot(tables);
        var result = transactions.inTransaction(() -> {
            // Both mutations join the outer transaction and are always rolled back.
            if (!scope.hasQuyenChiDinhDichVu(context, visitId, null))
                throw new AssertionError("Creating an order in another department denied");
            if (!lab.markDaLayMau(sample.idLuotKham(), sample.maVach(), sample.idChiDinh(), context))
                throw new AssertionError("Cross-department sample collection denied");
            var received = intake.tiepNhanDieuTri(pending.idLuotKhamNguon(), null, context).valueOrThrow();
            if (queue.getChiTietLuotKham(received.idLuotKham()).orElseThrow().getMaKhoa() != pending.idKhoaDich())
                throw new AssertionError("Received visit belongs to the wrong department");
            actions.updateGhiChuLuotKham(visitId, "QA rollback verification", context.idNhanVien());
            System.out.println("PASS cross-department sample collection, intake into target department and visit update");
            return vn.clinicmanagement.application.common.KetQua.failure("QA_ROLLBACK", "Rollback verification changes");
        });
        if (!result.isFailure() || !"QA_ROLLBACK".equals(result.getError().orElseThrow().ma()))
            throw new AssertionError("Verification transaction did not finish as expected");
        if (!before.equals(snapshot(tables))) throw new AssertionError("Clinical data changed after rollback");
        System.out.println("PASS all modified clinical rows and audit rows restored after rollback");
    }

    private static Map<String, String> snapshot(List<String> tables) throws Exception {
        var result = new LinkedHashMap<String, String>();
        try (var c = SqlConnection.getConnection()) {
            for (String table : tables) {
                try (var q = c.createStatement(); var r = q.executeQuery("SELECT * FROM dbo.[" + table + "] ORDER BY " + ("TiepNhanDieuTri".equals(table) ? "maLuotKhamNguon" : "id") + " FOR JSON PATH, INCLUDE_NULL_VALUES")) {
                    var json = new StringBuilder();
                    while (r.next()) json.append(r.getString(1));
                    result.put(table, json.toString());
                }
            }
        }
        return result;
    }

    private static void measure(String label, Read read) throws Exception {
        int count = read.get();
        long[] times = new long[7];
        for (int i = 0; i < times.length; i++) {
            long start = System.nanoTime();
            if (read.get() != count) throw new AssertionError("Queue changed during measurement");
            times[i] = (System.nanoTime() - start) / 1_000_000;
        }
        long[] sorted = times.clone(); Arrays.sort(sorted);
        System.out.println(label + " rows=" + count + " medianMs=" + sorted[3] + " samplesMs=" + Arrays.toString(times));
    }
}
