package vn.clinicmanagement.desktop.modules.examination;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;
import vn.clinicmanagement.application.auth.model.DaHoanTatDangNhapPhien;
import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung;
import vn.clinicmanagement.application.cls.cancel.CancelDichVuYeuCauCommand;
import vn.clinicmanagement.application.cls.get.GetDichVuTheoLuotKhamQuery;
import vn.clinicmanagement.application.cls.request.YeuCauDichVuCommand;
import vn.clinicmanagement.application.reception.queue.TiepDonHangDoiMatHang;
import vn.clinicmanagement.application.reception.get.GetBacSiHangDoiQuery;
import vn.clinicmanagement.application.reception.get.GetPhieuDangKyKhamQuery;
import vn.clinicmanagement.application.session.PhienHetGioChinhSach;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.desktop.core.session.PhienVongDoiDichVu;
import vn.clinicmanagement.desktop.modules.doctor.BacSiCompositionRoot;
import vn.clinicmanagement.desktop.modules.doctor.BacSiDieuTriManHinh;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhManHinh.MucLuotKham;
import vn.clinicmanagement.desktop.modules.reception.TiepDonCompositionRoot;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.tiepdon.TiepDonThongTinRepository;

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
    private static final LocalDate NGAY_LUOT_KHAM = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")).minusDays(1);
    private static final String DA_XAC_MINH = "Đã đối chiếu CCCD / VNeID";
    private static final String GHI_CHU_XAC_MINH = "QA đã đối chiếu giấy tờ của lượt thứ hai.";
    private static final String NHAN_PHI = "Công khám QA đã chốt";
    private static final String NHAN_XQUANG = "X-quang QA";
    private static final String NHAN_SIEU_AM = "Siêu âm QA";
    private static final String KET_QUA_XQUANG = "Kết luận X-quang tổng hợp";
    private static final String KHOA_BENH_NHAN = "QA-OPEN01-" + UUID.randomUUID().toString().substring(0, 8);
    private static final Clock DONG_HO = Clock.systemUTC();

    private static int coSoA, coSoBThanhVien, khoaA1, khoaA2, khoaB1;
    private static int bacSiThanhVien, maVaiTroThanhVien, benhNhanThanhVien, cuLuotKhamThanhVien, luotKhamThanhVien, khacKhoaLuotKham, khacCoSoLuotKham;
    private static int xQuangDichVu;
    private PhienVongDoiDichVu vongDoiThanhVien;
    private KhamBenhCompositionRoot.Services cacDichVuThanhVien;
    private TiepDonCompositionRoot tiepDonThanhVien;
    private KhamBenhManHinh khamBenhThanhVien;
    private BacSiDieuTriManHinh tramThanhVien;

    @BeforeAll
    static void prepareSyntheticVisits() throws Exception {
        assertTrue(GraphicsEnvironment.isHeadless());
        try (var c = SqlConnection.getConnection()) {
            assertTrue(c.getCatalog().startsWith("clinic_qa_open01_"), "Chỉ ghi fixture vào database OPEN-01 QA");
            c.setAutoCommit(false);
            coSoA = queryInt(c, "INSERT CoSo (tenCoSo) OUTPUT INSERTED.id VALUES (N'Cơ sở QA A')");
            coSoBThanhVien = queryInt(c, "INSERT CoSo (tenCoSo) OUTPUT INSERTED.id VALUES (N'Cơ sở QA B')");
            khoaA1 = department(c, coSoA, "Khoa QA A1");
            khoaA2 = department(c, coSoA, "Khoa QA A2");
            khoaB1 = department(c, coSoBThanhVien, "Khoa QA B1");
            int maPhongA1 = room(c, khoaA1, "Phòng QA A1");
            int maPhongA2 = room(c, khoaA2, "Phòng QA A2");
            int maPhongB1 = room(c, khoaB1, "Phòng QA B1");
            maVaiTroThanhVien = queryInt(c, "SELECT id FROM VaiTro WHERE tenVaiTro='DOCTOR' AND isDeleted=0");
            bacSiThanhVien = queryInt(c, """
                    INSERT NhanVien (maNhanVien, ho, ten, username)
                    OUTPUT INSERTED.id VALUES (?, N'Bác sĩ', N'QA', ?)
                    """, KHOA_BENH_NHAN + "-BS", KHOA_BENH_NHAN + "-BS");
            write(c, "INSERT NhanVienVaiTro (maNhanVien, maVaiTro) VALUES (?, ?)", bacSiThanhVien, maVaiTroThanhVien);
            for (int coSo : List.of(coSoA, coSoBThanhVien)) {
                write(c, "INSERT PhanQuyenCoSo (maNhanVien, maCoSo) VALUES (?, ?)", bacSiThanhVien, coSo);
            }
            for (int khoa2 : List.of(khoaA1, khoaA2, khoaB1)) {
                write(c, "INSERT NhanVienKhoa (maNhanVien, maKhoa) VALUES (?, ?)", bacSiThanhVien, khoa2);
            }
            benhNhanThanhVien = queryInt(c, """
                    INSERT BenhNhan (maBenhNhanFormat, ho, ten, ngaySinh, soCCCD, ngayCapCCCD, noiCapCCCD)
                    OUTPUT INSERTED.id VALUES (?, N'Bệnh nhân', N'QA', '1990-01-01', ?, '2024-03-12', N'Nơi cấp QA')
                    """, KHOA_BENH_NHAN, KHOA_BENH_NHAN);
            write(c, """
                    INSERT BaoHiem (maBenhNhan, soBaoHiem, ngayHetHan) VALUES (?, 'QA-OPEN01-BHYT', ?)
                    """, benhNhanThanhVien, NGAY_LUOT_KHAM.plusYears(1));
            write(c, """
                    INSERT BaoHiem (maBenhNhan, soBaoHiem, ngayHetHan) VALUES (?, 'QA-BHYT-CU', ?)
                    """, benhNhanThanhVien, NGAY_LUOT_KHAM.minusYears(1));

            int phiDichVu = service(c, "-FEE", NHAN_PHI, "KHAM", 124500);
            cuLuotKhamThanhVien = visit(c, coSoA, khoaA1, maPhongA1, phiDichVu, 1);
            luotKhamThanhVien = visit(c, coSoA, khoaA1, maPhongA1, phiDichVu, 2);
            khacKhoaLuotKham = visit(c, coSoA, khoaA2, maPhongA2, phiDichVu, 1);
            khacCoSoLuotKham = visit(c, coSoBThanhVien, khoaB1, maPhongB1, phiDichVu, 1);
            write(c, """
                    INSERT DangKyKhamGia (maLuotKham, maDichVu, tenDichVu, soLuong, donGia, createdBy)
                    VALUES (?, ?, ?, 2, 124500, ?)
                    """, luotKhamThanhVien, phiDichVu, NHAN_PHI, bacSiThanhVien);
            write(c, "UPDATE DanhMucDichVu SET donGia=300000, tenDichVu=N'Công khám QA giá danh mục' WHERE id=?", phiDichVu);

            write(c, """
                    INSERT HoaDon (soHoaDon, maLuotKham, maBenhNhan, maCoSo, createdBy) VALUES (?, ?, ?, ?, ?)
                    """, KHOA_BENH_NHAN + "-HD", cuLuotKhamThanhVien, benhNhanThanhVien, coSoA, bacSiThanhVien);
            xQuangDichVu = service(c, "-XR", NHAN_XQUANG, "CDHA", 320000);
            int ultrasound = service(c, "-US", NHAN_SIEU_AM, "CHAN_DOAN_HINH_ANH", 185000);
            int xetNghiem = service(c, "-LAB", "Xét nghiệm QA", "XET_NGHIEM", 95000);
            order(c, luotKhamThanhVien, xQuangDichVu, 310000, "DA_CO_KET_QUA", KET_QUA_XQUANG);
            order(c, luotKhamThanhVien, ultrasound, 185000, "DA_CHI_DINH", null);
            order(c, luotKhamThanhVien, xQuangDichVu, 310000, "DA_HUY", null);
            order(c, luotKhamThanhVien, xetNghiem, 95000, "DA_CHI_DINH", null);
            order(c, khacKhoaLuotKham, ultrasound, 185000, "DA_CHI_DINH", null);
            order(c, khacCoSoLuotKham, xQuangDichVu, 310000, "DA_CHI_DINH", null);
            c.commit();
        }
        TiepDonThongTinRepository.saveTrangThaiXacThucLuotKham(luotKhamThanhVien, DA_XAC_MINH, GHI_CHU_XAC_MINH);
    }

    @BeforeEach
    void signInForScopeA1() {
        var kiemToan = new IKiemToanWriteRepository() {
            @Override public void recordTrongGiaoDichHienTai(HeThongKiemToanNhapLieu entry) {}
            @Override public void recordDocLap(HeThongKiemToanNhapLieu entry) {}
            @Override public void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu entry) {}
            @Override public void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu entry) {}
        };
        vongDoiThanhVien = new PhienVongDoiDichVu(NguoiDungPhien.getInstance(),
                new PhienHetGioChinhSach(Duration.ofMinutes(15), Duration.ofHours(12)), DONG_HO, kiemToan, Runnable::run);
        selectScope(coSoA, khoaA1);
        cacDichVuThanhVien = KhamBenhCompositionRoot.createProduction();
        tiepDonThanhVien = new TiepDonCompositionRoot(vongDoiThanhVien);
    }

    @AfterEach
    void closePanelsAndSession() throws Exception {
        onEdt(() -> {
            if (tramThanhVien != null) tramThanhVien.onHide();
            if (khamBenhThanhVien != null) khamBenhThanhVien.onHide();
            if (vongDoiThanhVien != null) vongDoiThanhVien.clear();
            return null;
        });
    }

    @Test
    void displaysConfirmedConsultationPriceAndKeepsLegacyVisitUnpriced() throws Exception {
        var duLieu = tiepDonThanhVien.getPrintSlipHandler().handle(feeQuery(luotKhamThanhVien)).valueOrThrow();
        assertEquals("Phòng QA A1", duLieu.tenPhong());
        assertEquals(NHAN_PHI, duLieu.cacDichVu().get(0).ten());
        assertEquals(new BigDecimal("249000.0000"), duLieu.total());

        moKhamBenhLuotKham(luotKhamThanhVien, MucLuotKham.CONG_KHAM);
        JTable bang = onEdt(() -> component(khamBenhThanhVien, "examination.consultation.price", JTable.class));
        await(() -> bang.getRowCount() == 1);
        onEdt(() -> {
            assertEquals(List.of(NHAN_PHI, "2", "124,500", "249,000"), row(bang, 0, 4));
            assertFalse(bang.isCellEditable(0, 2));
            return null;
        });

        moKhamBenhLuotKham(cuLuotKhamThanhVien, MucLuotKham.CONG_KHAM);
        await(() -> bang.getRowCount() == 1 && "Chưa chốt giá".equals(bang.getValueAt(0, 2)));
        assertNull(tiepDonThanhVien.getPrintSlipHandler().handle(feeQuery(cuLuotKhamThanhVien)).valueOrThrow().total());
    }

    @Test
    void showsOnlyImagingOrdersAndTheirSavedResults() throws Exception {
        var phanHoi = cacDichVuThanhVien.getServicesByVisit().handle(clsQuery(luotKhamThanhVien)).valueOrThrow();
        assertEquals(4, phanHoi.size());
        var xray = phanHoi.stream().filter(o -> KET_QUA_XQUANG.equals(o.ketLuan())).findFirst().orElseThrow();
        assertEquals("CHAN_DOAN_HINH_ANH", xray.loaiDichVu());
        assertEquals(new BigDecimal("310000.00"), xray.donGia());
        assertEquals("DA_CO_KET_QUA", xray.trangThai());

        moKhamBenhLuotKham(luotKhamThanhVien, MucLuotKham.XU_TRI);
        await(() -> khamBenhThanhVien.getClinicalTabs().indexOfTab("CĐHA(2)") >= 0);
        onEdt(() -> {
            var cacThe = khamBenhThanhVien.getClinicalTabs();
            cacThe.setSelectedIndex(cacThe.indexOfTab("CĐHA(2)"));
            JTable bang = firstComponent(cacThe.getSelectedComponent(), JTable.class);
            assertEquals(3, bang.getRowCount());
            assertTrue(List.of(bang.getValueAt(1, 0), bang.getValueAt(2, 0)).containsAll(List.of(NHAN_XQUANG, NHAN_SIEU_AM)));
            assertTrue(List.of(bang.getValueAt(1, 4), bang.getValueAt(2, 4)).contains(KET_QUA_XQUANG));
            return null;
        });
        moKhamBenhLuotKham(cuLuotKhamThanhVien, MucLuotKham.XU_TRI);
        await(() -> khamBenhThanhVien.getClinicalTabs().indexOfTab("CĐHA(0)") >= 0
                && khamBenhThanhVien.getTreatmentResolutionTabPanel().getCurrentVisitId() == cuLuotKhamThanhVien);
    }

    @Test
    void createsAndCancelsAnImagingOrderWithItsMatchingCharge() throws Exception {
        var auth = vongDoiThanhVien.currentAuthorizationContext().orElseThrow();
        var nguoiThucHien = vongDoiThanhVien.currentAuditActorContext().orElseThrow();
        assertTrue(cacDichVuThanhVien.getServicesByVisit().handle(clsQuery(cuLuotKhamThanhVien)).valueOrThrow().isEmpty());
        var daChiDinh = cacDichVuThanhVien.orderService().handle(new YeuCauDichVuCommand(
                cuLuotKhamThanhVien, xQuangDichVu, BigDecimal.ONE, null, "Chỉ định QA", auth, nguoiThucHien)).valueOrThrow();

        var xray = cacDichVuThanhVien.getServicesByVisit().handle(clsQuery(cuLuotKhamThanhVien)).valueOrThrow().get(0);
        assertEquals(daChiDinh.idChiDinh(), xray.idChiDinh());
        assertEquals("CHAN_DOAN_HINH_ANH", xray.loaiDichVu());
        assertEquals("DA_CHI_DINH", xray.trangThai());
        assertEquals(new BigDecimal("320000.00"), xray.donGia());
        try (var c = SqlConnection.getConnection()) {
            assertEquals(1, queryInt(c, """
                    SELECT COUNT(*) FROM ChiTietHoaDon d JOIN HoaDon h ON h.id=d.maHoaDon
                    WHERE h.maLuotKham=? AND d.maDoiTuong=? AND d.donGia=320000 AND d.isDeleted=0
                    """, cuLuotKhamThanhVien, daChiDinh.idChiDinh()));
        }

        var cancelled = cacDichVuThanhVien.cancelServiceOrder().handle(new CancelDichVuYeuCauCommand(
                daChiDinh.idChiDinh(), "Hủy chỉ định tổng hợp QA", auth, nguoiThucHien));
        assertTrue(cancelled.isSuccess(), () -> cancelled.getError().toString());
        assertEquals("DA_HUY", cacDichVuThanhVien.getServicesByVisit().handle(clsQuery(cuLuotKhamThanhVien))
                .valueOrThrow().get(0).trangThai());
        try (var c = SqlConnection.getConnection()) {
            assertEquals(0, queryInt(c, """
                    SELECT COUNT(*) FROM ChiTietHoaDon d JOIN HoaDon h ON h.id=d.maHoaDon
                    WHERE h.maLuotKham=? AND d.maDoiTuong=? AND d.isDeleted=0
                    """, cuLuotKhamThanhVien, daChiDinh.idChiDinh()));
        }
    }

    @Test
    void showsSameVerificationAsReceptionAndClearsNotesForOlderVisit() throws Exception {
        var daLuu = TiepDonThongTinRepository.getNguCanhTiepDon(benhNhanThanhVien, luotKhamThanhVien, "QA");
        assertEquals(DA_XAC_MINH, daLuu.authStatus());
        assertEquals(GHI_CHU_XAC_MINH, daLuu.authNote());
        assertEquals("QA-OPEN01-BHYT", daLuu.bhyt());
        assertTrue(TiepDonThongTinRepository.getDanhSachBenhNhan().stream()
                .anyMatch(row -> KHOA_BENH_NHAN.equals(row[1]) && daLuu.bhyt().equals(row[7])));

        moKhamBenhLuotKham(luotKhamThanhVien, MucLuotKham.XU_TRI);
        await(() -> DA_XAC_MINH.equals(verification("status").getText()));
        onEdt(() -> {
            assertEquals(GHI_CHU_XAC_MINH, verification("note").getText());
            assertEquals(KHOA_BENH_NHAN, verification("cccd").getText());
            assertEquals("2024-03-12", verification("issueDate").getText());
            assertEquals("Nơi cấp QA", verification("issuePlace").getText());
            assertEquals(daLuu.bhyt(), verification("insurance").getText());
            assertFalse(verification("note").isEditable());
            return null;
        });
        moKhamBenhLuotKham(cuLuotKhamThanhVien, MucLuotKham.XU_TRI);
        await(() -> "Chưa xác thực".equals(verification("status").getText()));
        assertEquals("", onEdt(() -> verification("note").getText()));
    }

    @Test
    void rejectsFeeAndImagingOutsideChosenFacilityOrDepartment() {
        assertTrue(tiepDonThanhVien.getPrintSlipHandler().handle(feeQuery(luotKhamThanhVien)).isSuccess());
        assertTrue(cacDichVuThanhVien.getServicesByVisit().handle(clsQuery(luotKhamThanhVien)).isSuccess());
        for (int benNgoai : List.of(khacKhoaLuotKham, khacCoSoLuotKham)) {
            assertTrue(tiepDonThanhVien.getPrintSlipHandler().handle(feeQuery(benNgoai)).isFailure());
            assertTrue(cacDichVuThanhVien.getServicesByVisit().handle(clsQuery(benNgoai)).isFailure(),
                    "Chỉ định ngoài cơ sở hoặc khoa phải bị từ chối");
        }
        selectScope(coSoA, khoaA2);
        assertTrue(cacDichVuThanhVien.getServicesByVisit().handle(clsQuery(khacKhoaLuotKham)).isSuccess());
        selectScope(coSoBThanhVien, khoaB1);
        assertTrue(cacDichVuThanhVien.getServicesByVisit().handle(clsQuery(khacCoSoLuotKham)).isSuccess());
    }

    @Test
    void doctorOpensExactVisitUsingScheduledDateAndCannotOpenOtherScopes() throws Exception {
        var bacSiCacDichVu = BacSiCompositionRoot.create(vongDoiThanhVien);
        var hangDoiKhoaA1 = bacSiCacDichVu.doctorQueue().handle(queueQuery()).valueOrThrow();
        assertEquals(List.of(cuLuotKhamThanhVien, luotKhamThanhVien), hangDoiKhoaA1.stream().map(TiepDonHangDoiMatHang::idLuotKham).sorted().toList());
        assertTrue(hangDoiKhoaA1.stream().allMatch(item -> NGAY_LUOT_KHAM.equals(item.ngayKham())
                && NGAY_LUOT_KHAM.minusDays(1).equals(item.thoiDiemDangKy().toLocalDate())));
        onEdt(() -> {
            makeExamination();
            tramThanhVien = new BacSiDieuTriManHinh(bacSiCacDichVu, vongDoiThanhVien,
                    (entry, section) -> khamBenhThanhVien.openKhamBenhLuotKham(entry.getVisitId(), entry.getVisitDate(), section));
            tramThanhVien.onShow();
            return null;
        });
        await(() -> tramThanhVien.getQueueSidebar().getPatients().size() == 2);
        onEdt(() -> {
            var cacBenhNhan = tramThanhVien.getQueueSidebar().getPatients();
            tramThanhVien.getQueueSidebar().selectBacSiBenhNhanTrongHangDoi(cacBenhNhan.get(0).getVisitId() == luotKhamThanhVien ? 0 : 1);
            component(tramThanhVien, "doctor.open.XU_TRI", JButton.class).doClick(0);
            return null;
        });
        await(() -> khamBenhThanhVien.getTreatmentResolutionTabPanel().getCurrentVisitId() == luotKhamThanhVien);

        for (int benNgoai : List.of(khacKhoaLuotKham, khacCoSoLuotKham)) {
            moKhamBenhLuotKham(benNgoai, MucLuotKham.THUOC);
            await(() -> khamBenhThanhVien.getTabPatientsTextForTest().contains("(2)"));
            assertFalse(onEdt(() -> khamBenhThanhVien.getClinicalTabs().isVisible()));
            assertEquals(0, onEdt(() -> khamBenhThanhVien.getTreatmentResolutionTabPanel().getCurrentVisitId()));
        }

        selectScope(coSoA, khoaA2);
        assertEquals(List.of(khacKhoaLuotKham), bacSiCacDichVu.doctorQueue().handle(queueQuery())
                .valueOrThrow().stream().map(TiepDonHangDoiMatHang::idLuotKham).toList());
        moKhamBenhLuotKham(khacKhoaLuotKham, MucLuotKham.THUOC);
        await(() -> khamBenhThanhVien.getTreatmentResolutionTabPanel().getCurrentVisitId() == khacKhoaLuotKham);
        selectScope(coSoBThanhVien, khoaB1);
        assertEquals(List.of(khacCoSoLuotKham), bacSiCacDichVu.doctorQueue().handle(queueQuery())
                .valueOrThrow().stream().map(TiepDonHangDoiMatHang::idLuotKham).toList());
        moKhamBenhLuotKham(khacCoSoLuotKham, MucLuotKham.CONG_KHAM);
        await(() -> khamBenhThanhVien.getTreatmentResolutionTabPanel().getCurrentVisitId() == khacCoSoLuotKham);
    }

    private void makeExamination() {
        if (khamBenhThanhVien == null) khamBenhThanhVien = new KhamBenhManHinh(cacDichVuThanhVien, tiepDonThanhVien.getPrintSlipHandler());
    }

    private void moKhamBenhLuotKham(int id, MucLuotKham section) throws Exception {
        onEdt(() -> {
            makeExamination();
            khamBenhThanhVien.openKhamBenhLuotKham(id, NGAY_LUOT_KHAM, section);
            return null;
        });
    }

    private void selectScope(int facility, int department) {
        vongDoiThanhVien.startSession(new DaHoanTatDangNhapPhien(bacSiThanhVien, KHOA_BENH_NHAN + "-BS", "Bác sĩ QA",
                new DaXacThucNguoiDung.RoleChoice(maVaiTroThanhVien, "DOCTOR", "Bác sĩ"),
                new DaXacThucNguoiDung.WorkScopeChoice(facility, "Cơ sở QA", department, "Khoa QA"),
                UUID.randomUUID(), DONG_HO.instant()));
    }

    private GetPhieuDangKyKhamQuery feeQuery(int id) {
        return new GetPhieuDangKyKhamQuery(id, vongDoiThanhVien.currentAuthorizationContext().orElseThrow(),
                vongDoiThanhVien.currentAuditActorContext().orElseThrow());
    }

    private GetDichVuTheoLuotKhamQuery clsQuery(int id) {
        return new GetDichVuTheoLuotKhamQuery(id, vongDoiThanhVien.currentAuthorizationContext().orElseThrow(),
                vongDoiThanhVien.currentAuditActorContext().orElseThrow());
    }

    private GetBacSiHangDoiQuery queueQuery() {
        return new GetBacSiHangDoiQuery(NGAY_LUOT_KHAM, vongDoiThanhVien.currentAuthorizationContext().orElseThrow(),
                vongDoiThanhVien.currentAuditActorContext().orElseThrow());
    }

    private JTextComponent verification(String name) {
        return component(khamBenhThanhVien, "examination.verification." + name, JTextComponent.class);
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
        return root instanceof Container khungChua
                ? java.util.stream.Stream.concat(java.util.stream.Stream.of(root),
                        java.util.Arrays.stream(khungChua.getComponents()).flatMap(KhamBenhOpen01SqlServerTest::descendants))
                : java.util.stream.Stream.of(root);
    }

    private static void await(BooleanSupplier ready) throws Exception {
        long hanChot = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        while (System.nanoTime() < hanChot) {
            if (onEdt(ready::getAsBoolean)) return;
            Thread.sleep(25);
        }
        assertTrue(onEdt(ready::getAsBoolean), "Chưa nhận được trạng thái tải từ SQL Server QA");
    }

    private static <T> T onEdt(Callable<T> operation) throws Exception {
        FutureTask<T> tacVu = new FutureTask<>(operation);
        SwingUtilities.invokeAndWait(tacVu);
        return tacVu.get();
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
                """, benhNhanThanhVien, bacSiThanhVien, facility, department, room, service, NGAY_LUOT_KHAM,
                NGAY_LUOT_KHAM.minusDays(1).atTime(9, sequence), sequence, Integer.toString(sequence));
    }

    private static int service(Connection c, String suffix, String name, String type, int price) throws SQLException {
        return queryInt(c, """
                INSERT DanhMucDichVu (maDichVu, tenDichVu, loaiDichVu, donGia)
                OUTPUT INSERTED.id VALUES (?, ?, ?, ?)
                """, KHOA_BENH_NHAN + suffix, name, type, price);
    }

    private static void order(Connection c, int visitId, int service, int price, String status, String result)
            throws SQLException {
        write(c, """
                INSERT ChiDinhDichVu (maLuotKham, maDichVu, maBacSiChiDinh, donGia, trangThai, ketLuan, thoiGianChiDinh)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """, visitId, service, bacSiThanhVien, price, status, result, NGAY_LUOT_KHAM.atTime(10, 0));
    }

    private static int queryInt(Connection c, String sql, Object... values) throws SQLException {
        try (var lenhTruyVan = c.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) lenhTruyVan.setObject(i + 1, values[i]);
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                assertTrue(ketQuaTruyVan.next());
                return ketQuaTruyVan.getInt(1);
            }
        }
    }

    private static void write(Connection c, String sql, Object... values) throws SQLException {
        try (var lenhTruyVan = c.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) lenhTruyVan.setObject(i + 1, values[i]);
            assertEquals(1, lenhTruyVan.executeUpdate());
        }
    }
}
