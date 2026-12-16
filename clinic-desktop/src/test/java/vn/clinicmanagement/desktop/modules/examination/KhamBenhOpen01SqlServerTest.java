package vn.clinicmanagement.desktop.modules.examination;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.clinicmanagement.application.audit.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.KiemToanWriteConnection;
import vn.clinicmanagement.application.audit.YTeRecordKiemToanNhapLieu;
import vn.clinicmanagement.application.auth.DaHoanTatDangNhapPhien;
import vn.clinicmanagement.application.auth.DaXacThucNguoiDung;
import vn.clinicmanagement.application.cls.cancel.CancelDichVuYeuCauCommand;
import vn.clinicmanagement.application.cls.get.GetDichVuTheoLuotKhamQuery;
import vn.clinicmanagement.application.cls.request.YeuCauDichVuCommand;
import vn.clinicmanagement.application.reception.TiepDonHangDoiMatHang;
import vn.clinicmanagement.application.reception.get.GetBacSiHangDoiQuery;
import vn.clinicmanagement.application.reception.get.GetPhieuDangKyKhamQuery;
import vn.clinicmanagement.application.session.PhienHetGioChinhSach;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.desktop.core.session.PhienVongDoiDichVu;
import vn.clinicmanagement.desktop.modules.doctor.BacSiCompositionRoot;
import vn.clinicmanagement.desktop.modules.doctor.BacSiTramDesktop;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhDesktop.MucLuotKham;
import vn.clinicmanagement.desktop.modules.reception.TiepDonCompositionRoot;
import vn.clinicmanagement.infrastructure.persistence.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.reception.TiepDonThongTinRepository;

import javax.swing.JButton;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.text.JTextComponent;
import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfSystemProperty(named = "clinic.qa.open01.sql", matches = "true")
class KhamBenhOpen01SqlServerTest {
    private static final LocalDate VISIT_DATE = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")).minusDays(1);
    private static final String VERIFIED = "Đã đối chiếu CCCD / VNeID";
    private static final String VERIFICATION_NOTE = "QA đã đối chiếu giấy tờ của lượt thứ hai.";
    private static final String FEE_LABEL = "Công khám QA đã chốt";
    private static final String XRAY_LABEL = "X-quang QA";
    private static final String ULTRASOUND_LABEL = "Siêu âm QA";
    private static final String XRAY_RESULT = "Kết luận X-quang tổng hợp";
    private static final String PATIENT_KEY = "QA-OPEN01-" + UUID.randomUUID().toString().substring(0, 8);
    private static final Clock CLOCK = Clock.systemUTC();

    private static int facilityA, facilityB, departmentA1, departmentA2, departmentB1;
    private static int doctor, roleId, patient, oldVisit, visit, otherDepartmentVisit, otherFacilityVisit;
    private static int xrayService;
    private PhienVongDoiDichVu lifecycle;
    private KhamBenhCompositionRoot.Services services;
    private TiepDonCompositionRoot reception;
    private KhamBenhDesktop examination;
    private BacSiTramDesktop station;

    @BeforeAll
    static void prepareSyntheticVisits() throws Exception {
        assertTrue(GraphicsEnvironment.isHeadless());
        try (var c = SqlConnection.getConnection()) {
            assertTrue(c.getCatalog().startsWith("clinic_qa_open01_"), "Chỉ ghi fixture vào database OPEN-01 QA");
            c.setAutoCommit(false);
            facilityA = queryInt(c, "INSERT CoSo (tenCoSo) OUTPUT INSERTED.id VALUES (N'Cơ sở QA A')");
            facilityB = queryInt(c, "INSERT CoSo (tenCoSo) OUTPUT INSERTED.id VALUES (N'Cơ sở QA B')");
            departmentA1 = department(c, facilityA, "Khoa QA A1");
            departmentA2 = department(c, facilityA, "Khoa QA A2");
            departmentB1 = department(c, facilityB, "Khoa QA B1");
            int roomA1 = room(c, departmentA1, "Phòng QA A1");
            int roomA2 = room(c, departmentA2, "Phòng QA A2");
            int roomB1 = room(c, departmentB1, "Phòng QA B1");
            roleId = queryInt(c, "SELECT id FROM VaiTro WHERE tenVaiTro='DOCTOR' AND isDeleted=0");
            doctor = queryInt(c, """
                    INSERT NhanVien (maNhanVien, ho, ten, username)
                    OUTPUT INSERTED.id VALUES (?, N'Bác sĩ', N'QA', ?)
                    """, PATIENT_KEY + "-BS", PATIENT_KEY + "-BS");
            write(c, "INSERT NhanVienVaiTro (maNhanVien, maVaiTro) VALUES (?, ?)", doctor, roleId);
            for (int facility : List.of(facilityA, facilityB)) {
                write(c, "INSERT PhanQuyenCoSo (maNhanVien, maCoSo) VALUES (?, ?)", doctor, facility);
            }
            for (int department : List.of(departmentA1, departmentA2, departmentB1)) {
                write(c, "INSERT NhanVienKhoa (maNhanVien, maKhoa) VALUES (?, ?)", doctor, department);
            }
            patient = queryInt(c, """
                    INSERT BenhNhan (maBenhNhanFormat, ho, ten, ngaySinh, soCCCD, ngayCapCCCD, noiCapCCCD)
                    OUTPUT INSERTED.id VALUES (?, N'Bệnh nhân', N'QA', '1990-01-01', ?, '2024-03-12', N'Nơi cấp QA')
                    """, PATIENT_KEY, PATIENT_KEY);
            write(c, """
                    INSERT BaoHiem (maBenhNhan, soBaoHiem, ngayHetHan) VALUES (?, 'QA-OPEN01-BHYT', ?)
                    """, patient, VISIT_DATE.plusYears(1));
            write(c, """
                    INSERT BaoHiem (maBenhNhan, soBaoHiem, ngayHetHan) VALUES (?, 'QA-BHYT-CU', ?)
                    """, patient, VISIT_DATE.minusYears(1));

            int feeService = service(c, "-FEE", FEE_LABEL, "KHAM", 124500);
            oldVisit = visit(c, facilityA, departmentA1, roomA1, feeService, 1);
            visit = visit(c, facilityA, departmentA1, roomA1, feeService, 2);
            otherDepartmentVisit = visit(c, facilityA, departmentA2, roomA2, feeService, 1);
            otherFacilityVisit = visit(c, facilityB, departmentB1, roomB1, feeService, 1);
            write(c, """
                    INSERT DangKyKhamGia (maLuotKham, maDichVu, tenDichVu, soLuong, donGia, createdBy)
                    VALUES (?, ?, ?, 2, 124500, ?)
                    """, visit, feeService, FEE_LABEL, doctor);
            write(c, "UPDATE DanhMucDichVu SET donGia=300000, tenDichVu=N'Công khám QA giá danh mục' WHERE id=?", feeService);

            write(c, """
                    INSERT HoaDon (soHoaDon, maLuotKham, maBenhNhan, maCoSo, createdBy) VALUES (?, ?, ?, ?, ?)
                    """, PATIENT_KEY + "-HD", oldVisit, patient, facilityA, doctor);
            xrayService = service(c, "-XR", XRAY_LABEL, "CDHA", 320000);
            int ultrasound = service(c, "-US", ULTRASOUND_LABEL, "CHAN_DOAN_HINH_ANH", 185000);
            int lab = service(c, "-LAB", "Xét nghiệm QA", "XET_NGHIEM", 95000);
            order(c, visit, xrayService, 310000, "DA_CO_KET_QUA", XRAY_RESULT);
            order(c, visit, ultrasound, 185000, "DA_CHI_DINH", null);
            order(c, visit, xrayService, 310000, "DA_HUY", null);
            order(c, visit, lab, 95000, "DA_CHI_DINH", null);
            order(c, otherDepartmentVisit, ultrasound, 185000, "DA_CHI_DINH", null);
            order(c, otherFacilityVisit, xrayService, 310000, "DA_CHI_DINH", null);
            c.commit();
        }
        TiepDonThongTinRepository.saveVerification(visit, VERIFIED, VERIFICATION_NOTE);
    }

    @BeforeEach
    void signInForScopeA1() {
        var audit = new KiemToanWriteConnection() {
            @Override public void appendInCurrentTransaction(HeThongKiemToanNhapLieu entry) {}
            @Override public void appendIndependently(HeThongKiemToanNhapLieu entry) {}
            @Override public void appendMedicalRecordInCurrentTransaction(YTeRecordKiemToanNhapLieu entry) {}
            @Override public void appendMedicalRecordIndependently(YTeRecordKiemToanNhapLieu entry) {}
        };
        lifecycle = new PhienVongDoiDichVu(NguoiDungPhien.getInstance(),
                new PhienHetGioChinhSach(Duration.ofMinutes(15), Duration.ofHours(12)), CLOCK, audit, Runnable::run);
        selectScope(facilityA, departmentA1);
        services = KhamBenhCompositionRoot.createProduction();
        reception = new TiepDonCompositionRoot(lifecycle);
    }

    @AfterEach
    void closePanelsAndSession() throws Exception {
        onEdt(() -> {
            if (station != null) station.onHide();
            if (examination != null) examination.onHide();
            if (lifecycle != null) lifecycle.clear();
            return null;
        });
    }

    @Test
    void displaysConfirmedConsultationPriceAndKeepsLegacyVisitUnpriced() throws Exception {
        var data = reception.getPrintSlipHandler().handle(feeQuery(visit)).valueOrThrow();
        assertEquals("Phòng QA A1", data.roomName());
        assertEquals(FEE_LABEL, data.services().get(0).name());
        assertEquals(new BigDecimal("249000.0000"), data.total());

        openVisit(visit, MucLuotKham.CONG_KHAM);
        JTable table = onEdt(() -> component(examination, "examination.consultation.price", JTable.class));
        await(() -> table.getRowCount() == 1);
        onEdt(() -> {
            assertEquals(List.of(FEE_LABEL, "2", "124,500", "249,000"), row(table, 0, 4));
            assertFalse(table.isCellEditable(0, 2));
            return null;
        });

        openVisit(oldVisit, MucLuotKham.CONG_KHAM);
        await(() -> table.getRowCount() == 1 && "Chưa chốt giá".equals(table.getValueAt(0, 2)));
        assertNull(reception.getPrintSlipHandler().handle(feeQuery(oldVisit)).valueOrThrow().total());
    }

    @Test
    void showsOnlyImagingOrdersAndTheirSavedResults() throws Exception {
        var response = services.getServicesByVisit().handle(clsQuery(visit)).valueOrThrow();
        assertEquals(4, response.size());
        var xray = response.stream().filter(o -> XRAY_RESULT.equals(o.conclusion())).findFirst().orElseThrow();
        assertEquals("CHAN_DOAN_HINH_ANH", xray.serviceType());
        assertEquals(new BigDecimal("310000.00"), xray.unitPrice());
        assertEquals("DA_CO_KET_QUA", xray.status());

        openVisit(visit, MucLuotKham.XU_TRI);
        await(() -> examination.getClinicalTabs().indexOfTab("CĐHA(2)") >= 0);
        onEdt(() -> {
            var tabs = examination.getClinicalTabs();
            tabs.setSelectedIndex(tabs.indexOfTab("CĐHA(2)"));
            JTable table = firstComponent(tabs.getSelectedComponent(), JTable.class);
            assertEquals(3, table.getRowCount());
            assertTrue(List.of(table.getValueAt(1, 0), table.getValueAt(2, 0)).containsAll(List.of(XRAY_LABEL, ULTRASOUND_LABEL)));
            assertTrue(List.of(table.getValueAt(1, 4), table.getValueAt(2, 4)).contains(XRAY_RESULT));
            return null;
        });
        openVisit(oldVisit, MucLuotKham.XU_TRI);
        await(() -> examination.getClinicalTabs().indexOfTab("CĐHA(0)") >= 0
                && examination.getTreatmentResolutionTabPanel().getCurrentVisitId() == oldVisit);
    }

    @Test
    void createsAndCancelsAnImagingOrderWithItsMatchingCharge() throws Exception {
        var auth = lifecycle.currentAuthorizationContext().orElseThrow();
        var actor = lifecycle.currentAuditActorContext().orElseThrow();
        assertTrue(services.getServicesByVisit().handle(clsQuery(oldVisit)).valueOrThrow().isEmpty());
        var ordered = services.orderService().handle(new YeuCauDichVuCommand(
                oldVisit, xrayService, BigDecimal.ONE, null, "Chỉ định QA", auth, actor)).valueOrThrow();

        var xray = services.getServicesByVisit().handle(clsQuery(oldVisit)).valueOrThrow().get(0);
        assertEquals(ordered.orderId(), xray.orderId());
        assertEquals("CHAN_DOAN_HINH_ANH", xray.serviceType());
        assertEquals("DA_CHI_DINH", xray.status());
        assertEquals(new BigDecimal("320000.00"), xray.unitPrice());
        try (var c = SqlConnection.getConnection()) {
            assertEquals(1, queryInt(c, """
                    SELECT COUNT(*) FROM ChiTietHoaDon d JOIN HoaDon h ON h.id=d.maHoaDon
                    WHERE h.maLuotKham=? AND d.maDoiTuong=? AND d.donGia=320000 AND d.isDeleted=0
                    """, oldVisit, ordered.orderId()));
        }

        var cancelled = services.cancelServiceOrder().handle(new CancelDichVuYeuCauCommand(
                ordered.orderId(), "Hủy chỉ định tổng hợp QA", auth, actor));
        assertTrue(cancelled.isSuccess(), () -> cancelled.getError().toString());
        assertEquals("DA_HUY", services.getServicesByVisit().handle(clsQuery(oldVisit))
                .valueOrThrow().get(0).status());
        try (var c = SqlConnection.getConnection()) {
            assertEquals(0, queryInt(c, """
                    SELECT COUNT(*) FROM ChiTietHoaDon d JOIN HoaDon h ON h.id=d.maHoaDon
                    WHERE h.maLuotKham=? AND d.maDoiTuong=? AND d.isDeleted=0
                    """, oldVisit, ordered.orderId()));
        }
    }

    @Test
    void showsSameVerificationAsReceptionAndClearsNotesForOlderVisit() throws Exception {
        var saved = TiepDonThongTinRepository.loadContext(patient, visit, "QA");
        assertEquals(VERIFIED, saved.authStatus());
        assertEquals(VERIFICATION_NOTE, saved.authNote());
        assertEquals("QA-OPEN01-BHYT", saved.bhyt());
        assertTrue(TiepDonThongTinRepository.loadPatients().stream()
                .anyMatch(row -> PATIENT_KEY.equals(row[1]) && saved.bhyt().equals(row[7])));

        openVisit(visit, MucLuotKham.XU_TRI);
        await(() -> VERIFIED.equals(verification("status").getText()));
        onEdt(() -> {
            assertEquals(VERIFICATION_NOTE, verification("note").getText());
            assertEquals(PATIENT_KEY, verification("cccd").getText());
            assertEquals("2024-03-12", verification("issueDate").getText());
            assertEquals("Nơi cấp QA", verification("issuePlace").getText());
            assertEquals(saved.bhyt(), verification("insurance").getText());
            assertFalse(verification("note").isEditable());
            return null;
        });
        openVisit(oldVisit, MucLuotKham.XU_TRI);
        await(() -> "Chưa xác thực".equals(verification("status").getText()));
        assertEquals("", onEdt(() -> verification("note").getText()));
    }

    @Test
    void rejectsFeeAndImagingOutsideChosenFacilityOrDepartment() {
        assertTrue(reception.getPrintSlipHandler().handle(feeQuery(visit)).isSuccess());
        assertTrue(services.getServicesByVisit().handle(clsQuery(visit)).isSuccess());
        for (int outside : List.of(otherDepartmentVisit, otherFacilityVisit)) {
            assertTrue(reception.getPrintSlipHandler().handle(feeQuery(outside)).isFailure());
            assertTrue(services.getServicesByVisit().handle(clsQuery(outside)).isFailure(),
                    "Chỉ định ngoài cơ sở hoặc khoa phải bị từ chối");
        }
        selectScope(facilityA, departmentA2);
        assertTrue(services.getServicesByVisit().handle(clsQuery(otherDepartmentVisit)).isSuccess());
        selectScope(facilityB, departmentB1);
        assertTrue(services.getServicesByVisit().handle(clsQuery(otherFacilityVisit)).isSuccess());
    }

    @Test
    void doctorOpensExactVisitUsingScheduledDateAndCannotOpenOtherScopes() throws Exception {
        var doctorServices = BacSiCompositionRoot.create(lifecycle);
        var a1Queue = doctorServices.doctorQueue().handle(queueQuery()).valueOrThrow();
        assertEquals(List.of(oldVisit, visit), a1Queue.stream().map(TiepDonHangDoiMatHang::visitId).sorted().toList());
        assertTrue(a1Queue.stream().allMatch(item -> VISIT_DATE.equals(item.visitDate())
                && VISIT_DATE.minusDays(1).equals(item.registeredAt().toLocalDate())));
        onEdt(() -> {
            makeExamination();
            station = new BacSiTramDesktop(doctorServices, lifecycle,
                    (entry, section) -> examination.openVisit(entry.getVisitId(), entry.getVisitDate(), section));
            station.onShow();
            return null;
        });
        await(() -> station.getQueueSidebar().getPatients().size() == 2);
        onEdt(() -> {
            var patients = station.getQueueSidebar().getPatients();
            station.getQueueSidebar().selectPatient(patients.get(0).getVisitId() == visit ? 0 : 1);
            component(station, "doctor.open.XU_TRI", JButton.class).doClick(0);
            return null;
        });
        await(() -> examination.getTreatmentResolutionTabPanel().getCurrentVisitId() == visit);

        for (int outside : List.of(otherDepartmentVisit, otherFacilityVisit)) {
            openVisit(outside, MucLuotKham.THUOC);
            await(() -> examination.getTabPatientsTextForTest().contains("(2)"));
            assertFalse(onEdt(() -> examination.getClinicalTabs().isVisible()));
            assertEquals(0, onEdt(() -> examination.getTreatmentResolutionTabPanel().getCurrentVisitId()));
        }

        selectScope(facilityA, departmentA2);
        assertEquals(List.of(otherDepartmentVisit), doctorServices.doctorQueue().handle(queueQuery())
                .valueOrThrow().stream().map(TiepDonHangDoiMatHang::visitId).toList());
        openVisit(otherDepartmentVisit, MucLuotKham.THUOC);
        await(() -> examination.getTreatmentResolutionTabPanel().getCurrentVisitId() == otherDepartmentVisit);
        selectScope(facilityB, departmentB1);
        assertEquals(List.of(otherFacilityVisit), doctorServices.doctorQueue().handle(queueQuery())
                .valueOrThrow().stream().map(TiepDonHangDoiMatHang::visitId).toList());
        openVisit(otherFacilityVisit, MucLuotKham.CONG_KHAM);
        await(() -> examination.getTreatmentResolutionTabPanel().getCurrentVisitId() == otherFacilityVisit);
    }

    private void makeExamination() {
        if (examination == null) examination = new KhamBenhDesktop(services, reception.getPrintSlipHandler());
    }

    private void openVisit(int id, MucLuotKham section) throws Exception {
        onEdt(() -> {
            makeExamination();
            examination.openVisit(id, VISIT_DATE, section);
            return null;
        });
    }

    private void selectScope(int facility, int department) {
        lifecycle.startSession(new DaHoanTatDangNhapPhien(doctor, PATIENT_KEY + "-BS", "Bác sĩ QA",
                new DaXacThucNguoiDung.RoleChoice(roleId, "DOCTOR", "Bác sĩ"),
                new DaXacThucNguoiDung.WorkScopeChoice(facility, "Cơ sở QA", department, "Khoa QA"),
                UUID.randomUUID(), CLOCK.instant()));
    }

    private GetPhieuDangKyKhamQuery feeQuery(int id) {
        return new GetPhieuDangKyKhamQuery(id, lifecycle.currentAuthorizationContext().orElseThrow(),
                lifecycle.currentAuditActorContext().orElseThrow());
    }

    private GetDichVuTheoLuotKhamQuery clsQuery(int id) {
        return new GetDichVuTheoLuotKhamQuery(id, lifecycle.currentAuthorizationContext().orElseThrow(),
                lifecycle.currentAuditActorContext().orElseThrow());
    }

    private GetBacSiHangDoiQuery queueQuery() {
        return new GetBacSiHangDoiQuery(VISIT_DATE, lifecycle.currentAuthorizationContext().orElseThrow(),
                lifecycle.currentAuditActorContext().orElseThrow());
    }

    private JTextComponent verification(String name) {
        return component(examination, "examination.verification." + name, JTextComponent.class);
    }

    private static List<Object> row(JTable table, int index, int columns) {
        return java.util.stream.IntStream.range(0, columns).mapToObj(col -> table.getValueAt(index, col)).toList();
    }

    private static <T extends Component> T component(Component root, String name, Class<T> type) {
        return descendants(root).filter(child -> name.equals(child.getName())).filter(type::isInstance)
                .map(type::cast).findFirst().orElseThrow();
    }

    private static <T extends Component> T firstComponent(Component root, Class<T> type) {
        return descendants(root).filter(type::isInstance).map(type::cast).findFirst().orElseThrow();
    }

    private static java.util.stream.Stream<Component> descendants(Component root) {
        return root instanceof Container container
                ? java.util.stream.Stream.concat(java.util.stream.Stream.of(root),
                        java.util.Arrays.stream(container.getComponents()).flatMap(KhamBenhOpen01SqlServerTest::descendants))
                : java.util.stream.Stream.of(root);
    }

    private static void await(BooleanSupplier ready) throws Exception {
        long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        while (System.nanoTime() < deadline) {
            if (onEdt(ready::getAsBoolean)) return;
            Thread.sleep(25);
        }
        assertTrue(onEdt(ready::getAsBoolean), "Chưa nhận được trạng thái tải từ SQL Server QA");
    }

    private static <T> T onEdt(Callable<T> operation) throws Exception {
        FutureTask<T> task = new FutureTask<>(operation);
        SwingUtilities.invokeAndWait(task);
        return task.get();
    }

    private static int department(Connection c, int facility, String name) throws SQLException {
        return queryInt(c, "INSERT Khoa (maCoSo, tenKhoa) OUTPUT INSERTED.id VALUES (?, ?)", facility, name);
    }

    private static int room(Connection c, int department, String name) throws SQLException {
        return queryInt(c, "INSERT PhongKham (maKhoa, tenPhong) OUTPUT INSERTED.id VALUES (?, ?)", department, name);
    }

    private static int visit(Connection c, int facility, int department, int room, int service, int sequence)
            throws SQLException {
        return queryInt(c, """
                INSERT LuotKham (maBenhNhan, maBacSi, maCoSo, maKhoa, maPhongKham, maDichVuKham,
                                 ngayKham, thoiGianTiepNhan, soThuTu, soThuTuDisplay, trangThai)
                OUTPUT INSERTED.id VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'CHO_KHAM')
                """, patient, doctor, facility, department, room, service, VISIT_DATE,
                VISIT_DATE.minusDays(1).atTime(9, sequence), sequence, Integer.toString(sequence));
    }

    private static int service(Connection c, String suffix, String name, String type, int price) throws SQLException {
        return queryInt(c, """
                INSERT DanhMucDichVu (maDichVu, tenDichVu, loaiDichVu, donGia)
                OUTPUT INSERTED.id VALUES (?, ?, ?, ?)
                """, PATIENT_KEY + suffix, name, type, price);
    }

    private static void order(Connection c, int visitId, int service, int price, String status, String result)
            throws SQLException {
        write(c, """
                INSERT ChiDinhDichVu (maLuotKham, maDichVu, maBacSiChiDinh, donGia, trangThai, ketLuan, thoiGianChiDinh)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """, visitId, service, doctor, price, status, result, VISIT_DATE.atTime(10, 0));
    }

    private static int queryInt(Connection c, String sql, Object... values) throws SQLException {
        try (var ps = c.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) ps.setObject(i + 1, values[i]);
            try (var rs = ps.executeQuery()) {
                assertTrue(rs.next());
                return rs.getInt(1);
            }
        }
    }

    private static void write(Connection c, String sql, Object... values) throws SQLException {
        try (var ps = c.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) ps.setObject(i + 1, values[i]);
            assertEquals(1, ps.executeUpdate());
        }
    }
}
