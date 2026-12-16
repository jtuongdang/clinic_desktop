package vn.clinicmanagement.desktop.modules.paraclinical;
import vn.clinicmanagement.desktop.modules.paraclinical.support.XetNghiemDuLieuNguon;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.clinicmanagement.application.audit.*;
import vn.clinicmanagement.application.auth.DaHoanTatDangNhapPhien;
import vn.clinicmanagement.application.auth.DaXacThucNguoiDung;
import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.billing.record.RecordThanhToanCommand;
import vn.clinicmanagement.application.billing.refund.RecordHoanTraCommand;
import vn.clinicmanagement.application.cls.LuuChiDinhDichVuHandler;
import vn.clinicmanagement.application.cls.XetNghiemKetQuaMatHangDauVao;
import vn.clinicmanagement.application.cls.record.LuuKetQuaXetNghiemHandler;
import vn.clinicmanagement.application.cls.record.RecordDichVuKetQuaCommand;
import vn.clinicmanagement.application.cls.request.YeuCauDichVuCommand;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.inventory.TieuHaoDichVuConnection.SoLuongThucTe;
import vn.clinicmanagement.application.inventory.dispense.DispenseDonThuocCommand;
import vn.clinicmanagement.application.prescription.DonThuocMatHangDauVao;
import vn.clinicmanagement.application.prescription.approve.ApproveDonThuocCommand;
import vn.clinicmanagement.application.prescription.prescribe.PrescribeThuocCommand;
import vn.clinicmanagement.application.session.PhienHetGioChinhSach;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.desktop.core.session.PhienVongDoiDichVu;
import vn.clinicmanagement.desktop.modules.billing.VienPhiCompositionRoot;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhCompositionRoot;
import vn.clinicmanagement.desktop.modules.pharmacy.NhaThuocCompositionRoot;
import vn.clinicmanagement.domain.common.enums.PhuongThucThanhToan;
import vn.clinicmanagement.infrastructure.persistence.*;
import vn.clinicmanagement.infrastructure.persistence.billing.HoaDonRepository;
import vn.clinicmanagement.infrastructure.persistence.examination.LuotKhamRepository;
import vn.clinicmanagement.infrastructure.persistence.service.XetNghiemRepository;
import vn.clinicmanagement.infrastructure.persistence.system.JdbcKiemToanRepository;

import java.awt.GraphicsEnvironment;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfSystemProperty(named = "clinic.qa.cls.sql", matches = "true")
class CanLamSangDenCapThuocSqlServerTest {
    private static final String TAG = "QA-CLS-" + UUID.randomUUID().toString().substring(0, 8);
    private static final Clock CLOCK = Clock.systemUTC();
    private static int facilityA, facilityB, clinicA, labA, clinicB, labRoomA, roomB;
    private static int patient, warehouse, cabinet, drug, material, service, drugLot, materialLot;
    private static final Map<String, Account> ACCOUNTS = new HashMap<>();
    private PhienVongDoiDichVu lifecycle;
    private KhamBenhCompositionRoot.Services examination;
    private CanLamSangCompositionRoot.Services cls;
    private XetNghiemRepository specimens;
    private VienPhiCompositionRoot.Services billing;
    private NhaThuocCompositionRoot.Services pharmacy;

    private record Account(int employee, int role, String code) {}
    private record Visit(int id, int invoice) {}

    @BeforeAll
    static void seedQa() throws Exception {
        assertTrue(GraphicsEnvironment.isHeadless());
        try (var c = SqlConnection.getConnection()) {
            assertTrue(c.getCatalog().startsWith("clinic_qa_cls_"), "Chỉ ghi vào database QA CLS riêng");
            c.setAutoCommit(false);
            facilityA = id(c, "INSERT CoSo(tenCoSo) OUTPUT inserted.id VALUES(N'Cơ sở CLS QA A')");
            facilityB = id(c, "INSERT CoSo(tenCoSo) OUTPUT inserted.id VALUES(N'Cơ sở CLS QA B')");
            clinicA = department(c, facilityA, "Khám QA A");
            labA = department(c, facilityA, "Xét nghiệm QA A");
            clinicB = department(c, facilityB, "Khám QA B");
            labRoomA = id(c, "INSERT PhongKham(maKhoa,tenPhong) OUTPUT inserted.id VALUES(?,N'Phòng xét nghiệm QA A')", labA);
            roomB = id(c, "INSERT PhongKham(maKhoa,tenPhong) OUTPUT inserted.id VALUES(?,N'Phòng QA B')", clinicB);
            for (String code : List.of("DOCTOR", "LAB_TECH", "CASHIER", "PHARMACIST")) {
                int role = id(c, "SELECT id FROM VaiTro WHERE tenVaiTro=? AND isDeleted=0", code);
                int employee = id(c, "INSERT NhanVien(maNhanVien,ho,ten,username) OUTPUT inserted.id VALUES(?,N'Nhân viên',?,?)",
                        TAG + code, code, TAG + code);
                ACCOUNTS.put(code, new Account(employee, role, code));
                write(c, "INSERT NhanVienVaiTro(maNhanVien,maVaiTro) VALUES(?,?)", employee, role);
                for (int facility : List.of(facilityA, facilityB)) {
                    write(c, "INSERT PhanQuyenCoSo(maNhanVien,maCoSo) VALUES(?,?)", employee, facility);
                }
                for (int dept : List.of(clinicA, labA, clinicB)) {
                    write(c, "INSERT NhanVienKhoa(maNhanVien,maKhoa) VALUES(?,?)", employee, dept);
                }
            }
            patient = id(c, """
                    INSERT BenhNhan(maBenhNhanFormat,ho,ten,ngaySinh) OUTPUT inserted.id VALUES(?,N'Bệnh nhân',N'CLS QA','1990-01-01')
                    """, TAG);
            service = id(c, """
                    INSERT DanhMucDichVu(maDichVu,tenDichVu,loaiDichVu,donGia) OUTPUT inserted.id
                    VALUES(?,N'Xét nghiệm tổng hợp QA','XET_NGHIEM',80000)
                    """, TAG + "-XN");
            warehouse = id(c, "INSERT Kho(maCoSo,tenKho,loaiKho) OUTPUT inserted.id VALUES(?,N'Nhà thuốc QA','KHO_LE')", facilityA);
            cabinet = id(c, "INSERT Kho(maCoSo,tenKho,loaiKho) OUTPUT inserted.id VALUES(?,N'Tủ xét nghiệm QA','TU_TRUC_XET_NGHIEM')", facilityA);
            write(c, "INSERT TuTrucKhoKhoa(maCoSo,maKhoa,maKho) VALUES(?,?,?)", facilityA, labA, cabinet);
            drug = item(c, "THUOC");
            material = item(c, "VAT_TU");
            drugLot = lot(c, warehouse, drug, 10, 12000, 20000);
            materialLot = lot(c, cabinet, material, 10, 1000, 0);
            int definition = id(c, """
                    INSERT DichVuVatTuHaoPhi(maDichVu,maCoSo,maKhoa,maKho,stage,updatedBy)
                    OUTPUT inserted.id VALUES(?,?,?,?,'RESULT',?)
                    """, service, facilityA, labA, cabinet, ACCOUNTS.get("LAB_TECH").employee());
            write(c, """
                    INSERT DichVuVatTuHaoPhiDong(maCauHinh,maItem,soLuongDinhMuc,donVi) VALUES(?,?,2,N'Cái')
                    """, definition, material);
            c.commit();
        }
    }

    @BeforeEach
    void wireProductionHandlers() {
        var tx = new JdbcGiaoDichQuanLy();
        var connections = new JdbcConnectionProvider(tx);
        var jdbcAudit = new JdbcKiemToanRepository(connections, SqlConnection::getConnection);
        var sessionAudit = new KiemToanWriteConnection() {
            @Override public void appendInCurrentTransaction(HeThongKiemToanNhapLieu entry) {}
            @Override public void appendIndependently(HeThongKiemToanNhapLieu entry) {}
            @Override public void appendMedicalRecordInCurrentTransaction(YTeRecordKiemToanNhapLieu entry) {}
            @Override public void appendMedicalRecordIndependently(YTeRecordKiemToanNhapLieu entry) {}
        };
        lifecycle = new PhienVongDoiDichVu(NguoiDungPhien.getInstance(), new PhienHetGioChinhSach(
                Duration.ofMinutes(15), Duration.ofHours(12)), CLOCK, sessionAudit, Runnable::run);
        examination = KhamBenhCompositionRoot.createProduction(lifecycle);
        cls = CanLamSangCompositionRoot.createProduction(lifecycle);
        specimens = XetNghiemDuLieuNguon.create(true, lifecycle);
        billing = VienPhiCompositionRoot.create(new HoaDonRepository(connections),
                new LuotKhamRepository(connections), jdbcAudit, tx);
        pharmacy = NhaThuocCompositionRoot.createProduction();
    }

    @AfterEach
    void closeSession() {
        lifecycle.clear();
    }

    @Test
    void rejectsOrderWritesOutsideCurrentFacilityOrDepartment() throws Exception {
        var fromA = signIn("DOCTOR", facilityA, clinicA);
        Visit otherDept = visit(facilityA, labA, labRoomA);
        Visit otherFacility = visit(facilityB, clinicB, roomB);
        Visit sameDept = visit(facilityA, clinicA, null);

        assertAll(
                () -> assertDenied(order(otherDept, labRoomA, fromA)),
                () -> assertDenied(order(otherFacility, roomB, fromA)),
                () -> assertDenied(order(sameDept, roomB, fromA)));
        try (var c = SqlConnection.getConnection()) {
            assertEquals(0, id(c, "SELECT COUNT(*) FROM ChiDinhDichVu WHERE maLuotKham IN (?,?,?)",
                    otherDept.id(), otherFacility.id(), sameDept.id()));
            money(50000, amount(c, "SELECT tongTien FROM HoaDon WHERE id=?", otherDept.invoice()));
        }
    }

    @Test
    void rejectsDraftResultWritesOutsidePerformingDepartmentOrFacility() throws Exception {
        Visit encounter = visit(facilityA, clinicA, null);
        int order = order(encounter, labRoomA, signIn("DOCTOR", facilityA, clinicA)).valueOrThrow().orderId();
        var lab = signIn("LAB_TECH", facilityA, labA);
        assertTrue(specimens.markSampleCollected(encounter.id(), barcode(order), order, lab));
        assertTrue(specimens.markExecuting(encounter.id(), barcode(order), order, lab));
        var wrongDept = signIn("LAB_TECH", facilityA, clinicA);
        var deniedDept = cls.recordResult().handle(draft(order, wrongDept));
        var wrongFacility = signIn("LAB_TECH", facilityB, clinicB);
        var deniedFacility = cls.recordResult().handle(draft(order, wrongFacility));
        assertAll(() -> assertDenied(deniedDept), () -> assertDenied(deniedFacility),
                () -> assertDenied(cls.recordResult().handle(draft(order, lab))));
        var cashier = signIn("CASHIER", facilityA, labA);
        assertDenied(cls.recordResult().handle(draft(order, cashier)));
        try (var c = SqlConnection.getConnection()) {
            assertEquals(0, id(c, "SELECT COUNT(*) FROM ChiTietKetQuaXetNghiem WHERE maChiDinhDichVu=?", order));
        }
    }

    @Test
    void rejectsReleaseBeforeApproval() throws Exception {
        Visit encounter = visit(facilityA, clinicA, null);
        int order = order(encounter, labRoomA, signIn("DOCTOR", facilityA, clinicA)).valueOrThrow().orderId();
        var lab = signIn("LAB_TECH", facilityA, labA);
        assertFalse(specimens.releaseApprovedResult(encounter.id(), barcode(order), order, lab));
        assertEquals("DA_CHI_DINH", status(order));
    }

    @Test
    void specimenBarcodeGroupWritesOnlyLinesBelongingToThePerformingDepartment() throws Exception {
        Visit encounter = visit(facilityA, clinicA, null);
        var doctor = signIn("DOCTOR", facilityA, clinicA);
        int first = order(encounter, labRoomA, doctor).valueOrThrow().orderId();
        int second = order(encounter, labRoomA, doctor).valueOrThrow().orderId();
        int otherDepartment = order(encounter, null, doctor).valueOrThrow().orderId();
        String barcode = barcode(first);
        assertEquals(barcode, barcode(second));
        assertEquals(barcode, barcode(otherDepartment));

        var sameFacilityWrongDept = signIn("LAB_TECH", facilityA, clinicA);
        assertFalse(specimens.markSampleCollected(encounter.id(), barcode, first, sameFacilityWrongDept));
        var otherFacility = signIn("LAB_TECH", facilityB, clinicB);
        assertFalse(specimens.markSampleCollected(encounter.id(), barcode, first, otherFacility));
        var lab = signIn("LAB_TECH", facilityA, labA);
        assertFalse(specimens.markSampleCollected(encounter.id(), "QA-khong-khop", first, lab));
        assertTrue(specimens.markSampleCollected(encounter.id(), barcode, first, lab));
        assertFalse(specimens.markSampleCollected(encounter.id(), barcode, first, lab));
        assertEquals("DA_LAY_MAU", status(first));
        assertEquals("DA_LAY_MAU", status(second));
        assertEquals("DA_CHI_DINH", status(otherDepartment));
        assertTrue(specimens.markExecuting(encounter.id(), barcode, first, lab));
        assertEquals("DANG_THUC_HIEN", status(second));
        assertEquals("DA_CHI_DINH", status(otherDepartment));
        var orders = specimens.loadCollectedForLab(lab, LocalDate.now().minusDays(2), LocalDate.now().plusDays(2), 0);
        var group = orders.stream().filter(row -> row.visitId() == encounter.id()).findFirst().orElseThrow();
        assertEquals(List.of(first, second), group.tests().stream().map(row -> row.orderId()).sorted().toList());
    }

    @Test
    void verifiesCancellationAgainstTheRequestingDepartment() throws Exception {
        Visit encounter = visit(facilityA, clinicA, null);
        var assigned = signIn("DOCTOR", facilityA, clinicA);
        int orderId = order(encounter, labRoomA, assigned).valueOrThrow().orderId();
        var bad = signIn("DOCTOR", facilityA, labA);
        var request = new vn.clinicmanagement.application.cls.cancel.CancelDichVuYeuCauCommand(
                orderId, "Hủy QA", bad, actor(bad));
        assertDenied(examination.cancelServiceOrder().handle(request));
        assertEquals("DA_CHI_DINH", status(orderId));
        var doctor = signIn("DOCTOR", facilityA, clinicA);
        examination.cancelServiceOrder().handle(new vn.clinicmanagement.application.cls.cancel.CancelDichVuYeuCauCommand(
                orderId, "Hủy QA", doctor, actor(doctor))).valueOrThrow();
        assertEquals("DA_HUY", status(orderId));
        try (var c = SqlConnection.getConnection()) {
            money(50000, amount(c, "SELECT tongTien FROM HoaDon WHERE id=?", encounter.invoice()));
        }
    }

    @Test
    void reportsPendingConsumptionWithoutDecrementWhenCabinetStockIsInsufficient() throws Exception {
        Visit encounter = visit(facilityA, clinicA, null);
        int orderId = order(encounter, labRoomA, signIn("DOCTOR", facilityA, clinicA)).valueOrThrow().orderId();
        var lab = signIn("LAB_TECH", facilityA, labA);
        String barcode = barcode(orderId);
        assertTrue(specimens.markSampleCollected(encounter.id(), barcode, orderId, lab));
        assertTrue(specimens.markExecuting(encounter.id(), barcode, orderId, lab));
        try (var c = SqlConnection.getConnection()) {
            var before = amount(c, "SELECT soLuongTon FROM TonKho WHERE id=?", materialLot);
            var actual = List.of(new SoLuongThucTe(material, cabinet, BigDecimal.valueOf(99)));
            var approved = LuuKetQuaXetNghiemHandler.saveBatch(cls.recordResult(),
                    Map.of(orderId, List.of(resultLine())), Map.of(), "Kết luận QA", lab, true,
                    Map.of(orderId, actual), new HashMap<>());
            assertEquals(1, approved.savedCount());
            assertTrue(approved.notices().stream().anyMatch(note -> note.contains("chờ bổ sung tồn")));
            assertEquals("PENDING", text(c, "SELECT trangThai FROM TuTrucTieuHao WHERE maChiDinhDichVu=?", orderId));
            assertEquals(before, amount(c, "SELECT soLuongTon FROM TonKho WHERE id=?", materialLot));
            assertEquals(0, id(c, """
                    SELECT COUNT(*) FROM InventoryTransaction x JOIN TuTrucTieuHao t
                    ON x.maChungTu=CONCAT('TH-',t.id) WHERE t.maChiDinhDichVu=?
                    """, orderId));
            assertEquals("DA_DUYET_KET_QUA", status(orderId));
        }
    }

    @Test
    void linksSamplingResultConsumptionPaymentAndDispensingOnOneVisit() throws Exception {
        Visit encounter = visit(facilityA, clinicA, null);
        var dr = signIn("DOCTOR", facilityA, clinicA);
        var saved = LuuChiDinhDichVuHandler.save(examination.orderService(), examination.getServicesByVisit(),
                ignored -> service, encounter.id(), dr.employeeId(), dr, "Chỉ định QA", labRoomA,
                List.of(new LuuChiDinhDichVuHandler.DongChiDinh(service, TAG + "-XN", "Xét nghiệm tổng hợp QA",
                        "XET_NGHIEM", 1, BigDecimal.valueOf(80000)))).valueOrThrow();
        int order = saved.savedOrders().get(0).orderId();
        assertEquals(labRoomA, saved.savedOrders().get(0).roomId());
        assertEquals("DA_CHI_DINH", status(order));

        var lab = signIn("LAB_TECH", facilityA, labA);
        String barcode = barcode(order);
        assertTrue(specimens.markSampleCollected(encounter.id(), barcode, order, lab));
        assertEquals("DA_LAY_MAU", status(order));
        assertTrue(specimens.markExecuting(encounter.id(), barcode, order, lab));
        assertEquals("DANG_THUC_HIEN", status(order));
        var items = Map.of(order, List.of(resultLine()));
        var operationKeys = new HashMap<Integer, UUID>();
        var draft = LuuKetQuaXetNghiemHandler.saveBatch(cls.recordResult(), items, Map.of(), "",
                lab, false, Map.of(), operationKeys);
        assertEquals(1, draft.savedCount(), () -> draft.notices().toString());
        var approved = LuuKetQuaXetNghiemHandler.saveBatch(cls.recordResult(), items, Map.of(), "Kết luận QA",
                lab, true, Map.of(order, List.of(new SoLuongThucTe(material, cabinet, BigDecimal.valueOf(2)))), operationKeys);
        assertEquals(1, approved.savedCount(), () -> approved.notices().toString());
        assertEquals("DA_DUYET_KET_QUA", status(order));
        try (var c = SqlConnection.getConnection()) {
            assertEquals("CHO_CLS", text(c, "SELECT trangThai FROM LuotKham WHERE id=?", encounter.id()));
            assertEquals(0, id(c, "SELECT COUNT(*) FROM ChiDinhDichVu WHERE id=? AND thoiGianTraKetQua IS NOT NULL", order));
        }
        assertTrue(specimens.releaseApprovedResult(encounter.id(), barcode, order, lab));
        assertFalse(specimens.releaseApprovedResult(encounter.id(), barcode, order, lab));
        assertTrue(specimens.unapproveToExecuting(encounter.id(), barcode, order, lab));
        assertEquals("DANG_THUC_HIEN", status(order));
        var reapproved = LuuKetQuaXetNghiemHandler.saveBatch(cls.recordResult(), items, Map.of(), "Kết luận QA đã chỉnh",
                lab, true, Map.of(order, List.of(new SoLuongThucTe(material, cabinet, BigDecimal.valueOf(2)))),
                new HashMap<>());
        assertEquals(1, reapproved.savedCount(), () -> reapproved.notices().toString());
        assertTrue(specimens.releaseApprovedResult(encounter.id(), barcode, order, lab));
        assertEquals("DA_CO_KET_QUA", status(order));
        try (var c = SqlConnection.getConnection()) {
            assertEquals("DANG_KHAM", text(c, "SELECT trangThai FROM LuotKham WHERE id=?", encounter.id()));
            assertEquals("POSTED", text(c, "SELECT trangThai FROM TuTrucTieuHao WHERE maChiDinhDichVu=?", order));
            assertEquals(1, id(c, "SELECT COUNT(*) FROM ChiTietKetQuaXetNghiem WHERE maChiDinhDichVu=? AND isDeleted=0", order));
            money(8, amount(c, "SELECT soLuongTon FROM TonKho WHERE id=?", materialLot));
            money(-2, amount(c, "SELECT soLuongThayDoi FROM InventoryTransaction WHERE maTonKho=? AND loaiGiaoDich='TU_TRUC_TIEU_HAO'", materialLot));
        }

        dr = signIn("DOCTOR", facilityA, clinicA);
        var rx = examination.prescribeMedication().handle(new PrescribeThuocCommand(encounter.id(), dr.employeeId(),
                facilityA, warehouse, "", "", false, List.of(new DonThuocMatHangDauVao(drug, BigDecimal.valueOf(2),
                        BigDecimal.valueOf(20000), "1 viên", "Uống", "Mỗi ngày", 2,
                        BigDecimal.ONE, null, null, null, "")), dr)).valueOrThrow();
        pharmacy.approvePrescription().handle(new ApproveDonThuocCommand(rx.prescriptionId(), dr.employeeId(), dr)).valueOrThrow();

        var ph = signIn("PHARMACIST", facilityA, clinicA);
        var dispense = new DispenseDonThuocCommand(rx.prescriptionId(), ph.employeeId(), warehouse, ph);
        assertTrue(pharmacy.dispensePrescription().handle(dispense).isFailure());
        var cashier = signIn("CASHIER", facilityA, clinicA);
        var partial = new RecordThanhToanCommand(encounter.invoice(), BigDecimal.valueOf(70000), PhuongThucThanhToan.TIEN_MAT,
                null, "Thu một phần QA", cashier, actor(cashier));
        billing.recordPayment().handle(partial).valueOrThrow();
        billing.recordPayment().handle(partial).valueOrThrow();
        ph = signIn("PHARMACIST", facilityA, clinicA);
        assertTrue(pharmacy.dispensePrescription().handle(new DispenseDonThuocCommand(
                rx.prescriptionId(), ph.employeeId(), warehouse, ph)).isFailure());
        cashier = signIn("CASHIER", facilityA, clinicA);
        billing.recordPayment().handle(new RecordThanhToanCommand(encounter.invoice(), BigDecimal.valueOf(100000),
                PhuongThucThanhToan.TIEN_MAT, null, "Thu đủ QA", cashier, actor(cashier))).valueOrThrow();
        var noExcessRefund = billing.recordRefund().handle(new RecordHoanTraCommand(
                encounter.invoice(), BigDecimal.valueOf(20000), PhuongThucThanhToan.TIEN_MAT,
                "Thử hoàn khi không có tiền dư QA", cashier, actor(cashier)));
        assertEquals("NO_REFUND_DUE", noExcessRefund.getError().orElseThrow().code());
        ph = signIn("PHARMACIST", facilityA, clinicA);
        dispense = new DispenseDonThuocCommand(rx.prescriptionId(), ph.employeeId(), warehouse, ph);
        pharmacy.dispensePrescription().handle(dispense).valueOrThrow();
        assertTrue(pharmacy.dispensePrescription().handle(dispense).isFailure());
        try (var c = SqlConnection.getConnection()) {
            money(170000, amount(c, "SELECT tongTien FROM HoaDon WHERE id=?", encounter.invoice()));
            money(170000, amount(c, "SELECT SUM(soTien) FROM PhieuThu WHERE maHoaDon=? AND isDeleted=0", encounter.invoice()));
            assertEquals(0, id(c, "SELECT COUNT(*) FROM PhieuHoanTra WHERE maHoaDon=? AND isDeleted=0", encounter.invoice()));
            money(170000, amount(c, "SELECT daThanhToan FROM HoaDon WHERE id=?", encounter.invoice()));
            assertEquals(2, id(c, "SELECT COUNT(*) FROM PhieuThu WHERE maHoaDon=? AND isDeleted=0", encounter.invoice()));
            assertEquals(1, id(c, "SELECT COUNT(*) FROM PhieuXuatKho WHERE maDonThuoc=? AND isDeleted=0", rx.prescriptionId()));
            money(8, amount(c, "SELECT soLuongTon FROM TonKho WHERE id=?", drugLot));
        }
    }

    private PhanQuyenNguCanh signIn(String role, int facility, int dept) {
        Account account = ACCOUNTS.get(role);
        lifecycle.startSession(new DaHoanTatDangNhapPhien(account.employee(), TAG + role, "QA " + role,
                new DaXacThucNguoiDung.RoleChoice(account.role(), account.code(), account.code()),
                new DaXacThucNguoiDung.WorkScopeChoice(facility, "Cơ sở QA", dept, "Khoa QA"),
                UUID.randomUUID(), CLOCK.instant()));
        return lifecycle.currentAuthorizationContext().orElseThrow();
    }

    private static KiemToanTacNhanNguCanh actor(PhanQuyenNguCanh ctx) {
        return new KiemToanTacNhanNguCanh(ctx.employeeId(), ctx.roleId(), ctx.roleCode(), ctx.facilityId(),
                ctx.departmentId(), "QA", UUID.randomUUID());
    }

    private KetQua<vn.clinicmanagement.application.cls.request.YeuCauDichVuBienNhan> order(
            Visit visit, Integer room, PhanQuyenNguCanh ctx) {
        return examination.orderService().handle(new YeuCauDichVuCommand(visit.id(), service,
                BigDecimal.ONE, room, "Chỉ định QA", ctx, actor(ctx)));
    }

    private static RecordDichVuKetQuaCommand draft(int order, PhanQuyenNguCanh ctx) {
        return new RecordDichVuKetQuaCommand(order, "", "Kết quả QA", "", List.of(resultLine()),
                ctx, actor(ctx), List.of(), UUID.randomUUID(), false);
    }

    private static XetNghiemKetQuaMatHangDauVao resultLine() {
        return new XetNghiemKetQuaMatHangDauVao("Chỉ số QA", "5.2", "mmol/L", "4–6", "Trong khoảng");
    }

    private static void assertDenied(KetQua<?> result) {
        assertTrue(result.isFailure());
        assertEquals("AUTH_ACCESS_DENIED", result.getError().orElseThrow().code());
    }

    private static Visit visit(int facility, int dept, Integer room) throws SQLException {
        try (var c = SqlConnection.getConnection()) {
            int visit = id(c, """
                    INSERT LuotKham(maBenhNhan,maBacSi,maCoSo,maKhoa,maPhongKham,trangThai,thoiGianBatDauKham)
                    OUTPUT inserted.id VALUES(?,?,?,?,?,'DANG_KHAM',SYSDATETIME())
                    """, patient, ACCOUNTS.get("DOCTOR").employee(), facility, dept, room);
            int invoice = id(c, """
                    INSERT HoaDon(soHoaDon,maLuotKham,maBenhNhan,maCoSo,tongTien,soTienBenhNhanChiTra)
                    OUTPUT inserted.id VALUES(?,?,?,?,50000,50000)
                    """, TAG + "-" + visit, visit, patient, facility);
            write(c, """
                    INSERT ChiTietHoaDon(maHoaDon,loaiDoiTuong,maDoiTuong,moTa,soLuong,donGia)
                    VALUES(?,'KHAM',?,N'Công khám QA',1,50000)
                    """, invoice, visit);
            return new Visit(visit, invoice);
        }
    }

    private static int department(Connection c, int facility, String name) throws SQLException {
        return id(c, "INSERT Khoa(maCoSo,tenKhoa) OUTPUT inserted.id VALUES(?,?)", facility, name);
    }

    private static int item(Connection c, String type) throws SQLException {
        return id(c, "INSERT Item(maItem,tenItem,loaiItem,donViCoBan) OUTPUT inserted.id VALUES(?,?,?,N'Cái')",
                TAG + type, "Mặt hàng " + type + " QA", type);
    }

    private static int lot(Connection c, int warehouse, int itemId, int qty, int price, int sellPrice) throws SQLException {
        return id(c, """
                INSERT TonKho(maKho,maItem,soLo,hanSuDung,soLuongTon,giaNhap,giaBan)
                OUTPUT inserted.id VALUES(?,?,?,?,?,?,?)
                """, warehouse, itemId, TAG, LocalDate.now().plusYears(1), qty, price, sellPrice);
    }

    private static String status(int order) throws SQLException {
        try (var c = SqlConnection.getConnection()) {
            return text(c, "SELECT trangThai FROM ChiDinhDichVu WHERE id=?", order);
        }
    }

    private static String barcode(int order) throws SQLException {
        try (var c = SqlConnection.getConnection()) {
            String barcode = text(c, "SELECT soBarcode FROM ChiDinhDichVu WHERE id=?", order);
            assertNotNull(barcode);
            assertFalse(barcode.isBlank());
            return barcode;
        }
    }

    private static void money(int expected, BigDecimal actual) {
        assertNotNull(actual);
        assertEquals(0, BigDecimal.valueOf(expected).compareTo(actual), () -> "Số thực tế " + actual);
    }

    private static int id(Connection c, String sql, Object... args) throws SQLException {
        return amount(c, sql, args).intValueExact();
    }

    private static BigDecimal amount(Connection c, String sql, Object... args) throws SQLException {
        try (var ps = query(c, sql, args); var result = ps.executeQuery()) {
            assertTrue(result.next());
            return result.getBigDecimal(1);
        }
    }

    private static String text(Connection c, String sql, Object... args) throws SQLException {
        try (var ps = query(c, sql, args); var result = ps.executeQuery()) {
            assertTrue(result.next());
            return result.getString(1);
        }
    }

    private static void write(Connection c, String sql, Object... args) throws SQLException {
        try (var ps = query(c, sql, args)) {
            assertEquals(1, ps.executeUpdate());
        }
    }

    private static PreparedStatement query(Connection c, String sql, Object... args) throws SQLException {
        var ps = c.prepareStatement(sql);
        try {
            for (int i = 0; i < args.length; i++) ps.setObject(i + 1, args[i]);
            return ps;
        } catch (SQLException error) {
            ps.close();
            throw error;
        }
    }
}
