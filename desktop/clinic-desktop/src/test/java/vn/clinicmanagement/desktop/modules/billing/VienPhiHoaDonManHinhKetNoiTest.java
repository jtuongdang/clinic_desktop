package vn.clinicmanagement.desktop.modules.billing;

import vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktopFixture;

import vn.clinicmanagement.application.billing.interfaces.IThongTinVienPhiTheoLuotKhamRepository;
import vn.clinicmanagement.application.reception.interfaces.ITiepDonHangDoiRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.billing.create.CreateHoaDonHandler;
import vn.clinicmanagement.application.billing.get.GetHoaDonTheoLuotKhamHandler;
import vn.clinicmanagement.application.billing.get.GetBenhNhanCongNoHandler;
import vn.clinicmanagement.application.billing.record.RecordThanhToanHandler;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.domain.billing.ChiTietHoaDon;
import vn.clinicmanagement.domain.billing.CongNoBenhNhan;
import vn.clinicmanagement.domain.billing.HoaDon;
import vn.clinicmanagement.domain.common.enums.TrangThaiCongNo;
import vn.clinicmanagement.domain.common.enums.TrangThaiHoaDon;
import vn.clinicmanagement.domain.examination.LuotKham;

import javax.swing.*;
import javax.swing.table.TableModel;
import java.awt.Component;
import java.awt.Container;
import java.lang.reflect.InvocationTargetException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Kiểm thử đấu nối (Wiring Test) cho BillingInvoicePanel & BillingCompositionRoot.
 * Khẳng định phủ định dứt điểm: không chứa bất kỳ chuỗi dữ liệu mẫu tĩnh HD26-0001,
 * HD26-0002, HD26-0003, HD26-0004.
 * 100% in-memory, tuân thủ Hợp đồng Cách ly 18847587.
 */
@org.junit.jupiter.api.extension.ExtendWith(vn.clinicmanagement.desktop.core.authorization.PhanQuyenGiaoDienExtension.class)
class VienPhiHoaDonManHinhKetNoiTest {

    private VienPhiCompositionRoot.InMemoryInvoiceRepository hoaDonKhoLuuTruThanhVien;
    private VienPhiCompositionRoot.InMemoryVisitRepository luotKhamKhoLuuTruThanhVien;
    private RecordingAuditPort congKiemToanThanhVien;
    private VienPhiCompositionRoot.Services cacDichVuThanhVien;

    @BeforeEach
    void setUp() {
        vn.clinicmanagement.desktop.core.session.PhienThuNganKiemThu.login("CASHIER");
        hoaDonKhoLuuTruThanhVien = new VienPhiCompositionRoot.InMemoryInvoiceRepository();
        luotKhamKhoLuuTruThanhVien = new VienPhiCompositionRoot.InMemoryVisitRepository();
        congKiemToanThanhVien = new RecordingAuditPort();

        CreateHoaDonHandler taoHoaDon = PhanQuyenDesktopFixture.gan(new CreateHoaDonHandler(hoaDonKhoLuuTruThanhVien, luotKhamKhoLuuTruThanhVien, congKiemToanThanhVien));
        GetHoaDonTheoLuotKhamHandler layHoaDonTheoLuotKham = PhanQuyenDesktopFixture.gan(new GetHoaDonTheoLuotKhamHandler(hoaDonKhoLuuTruThanhVien, new VienPhiCompositionRoot.InMemoryVisitRepository(), congKiemToanThanhVien));
        RecordThanhToanHandler banGhiThanhToan = PhanQuyenDesktopFixture.gan(new RecordThanhToanHandler(hoaDonKhoLuuTruThanhVien, congKiemToanThanhVien));
        GetBenhNhanCongNoHandler benhNhanCongNo = PhanQuyenDesktopFixture.gan(new GetBenhNhanCongNoHandler(hoaDonKhoLuuTruThanhVien, congKiemToanThanhVien));

        cacDichVuThanhVien = new VienPhiCompositionRoot.Services(taoHoaDon, layHoaDonTheoLuotKham, banGhiThanhToan, benhNhanCongNo);
    }

    @AfterEach
    void tearDown() {
        NguoiDungPhien.getInstance().clearSession();
    }

    @Test
    void loadsCompleteInvoicesInBoundedGroupsWithoutSingleInvoiceReads() throws Exception {
        var groups = new java.util.concurrent.CopyOnWriteArrayList<Integer>();
        var reader = new IThongTinVienPhiTheoLuotKhamRepository() {
            public java.util.Optional<ThongTin> getHoaDonTheoLuotKham(int id, int facility) {
                throw new AssertionError("Unexpected single metadata read");
            }
            public java.util.Optional<List<HoaDonDaTai>> taiNhieuHoaDon(List<Integer> ids, int facility,
                                                                        Integer department, Integer doctor) {
                groups.add(ids.size());
                return java.util.Optional.of(ids.stream().map(id -> {
                    var invoice = new HoaDon(); invoice.setId(id); invoice.setSoHoaDon("BATCH-" + id);
                    invoice.setMaLuotKham(id); invoice.setMaBenhNhan(id); invoice.setMaCoSo(facility);
                    invoice.setNgayLap(LocalDateTime.now()); invoice.setTongTien(BigDecimal.TEN);
                    invoice.setSoTienBenhNhanChiTra(BigDecimal.TEN); invoice.setTrangThai(TrangThaiHoaDon.CHO_THANH_TOAN);
                    var line = new ChiTietHoaDon(); line.setId(id); line.setSoLuong(BigDecimal.ONE);
                    line.setDonGia(BigDecimal.TEN); line.setMoTa("Khám bệnh"); invoice.addChiTiet(line);
                    var info = new ThongTin("BN" + id, "Bệnh nhân " + id, LocalDate.of(1990, 1, 1),
                            "M", "", "", "Khoa Khám", "Phòng 1", "THU_PHI", "DANG_KHAM",
                            LocalDateTime.now(), null, java.util.Map.of());
                    return new HoaDonDaTai(vn.clinicmanagement.application.billing.dto.AnhXaHoaDonDTO.chuyen(
                            invoice, List.of(), List.of()), info);
                }).toList());
            }
        };
        var panel = new DanhSachVienPhiManHinh[1];
        runOnEdtAndWait(() -> {
            panel[0] = new DanhSachVienPhiManHinh(cacDichVuThanhVien.withScreenRead(reader));
            panel[0].setVisitIds(java.util.stream.IntStream.rangeClosed(1, 130).boxed().toList());
        });
        waitForSwingWorkers(panel[0], 5000);
        runOnEdtAndWait(() -> {
            assertEquals(List.of(25, 100, 5), groups);
            assertEquals(130, panel[0].getCurrentInvoices().size());
            assertEquals(50, panel[0].getInvoiceTableModel().getRowCount());
            var next = descendantsOfType(panel[0], JButton.class).stream()
                    .filter(button -> "Trang sau".equals(button.getToolTipText())).findFirst().orElseThrow();
            var seen = new java.util.HashSet<>(panel[0].getDisplayedInvoices());
            next.doClick();
            assertEquals(50, panel[0].getInvoiceTableModel().getRowCount());
            seen.addAll(panel[0].getDisplayedInvoices());
            next.doClick();
            assertEquals(30, panel[0].getInvoiceTableModel().getRowCount());
            seen.addAll(panel[0].getDisplayedInvoices());
            assertEquals(130, seen.size(), "Every loaded invoice must be reachable through pagination");
            assertFalse(next.isEnabled());
            assertEquals(1, panel[0].getDetailTableModel().getRowCount());
            assertEquals(BigDecimal.TEN, panel[0].getDisplayedInvoices().get(0).soTienConLai());
        });
    }

    @Test
    void displaysTheFirstInvoiceWhileLaterInvoicesAreStillLoading() throws Exception {
        for(int id:List.of(1,2)) {
            var invoice=new HoaDon();invoice.setId(id);invoice.setSoHoaDon("LOAD-"+id);
            invoice.setMaLuotKham(id);invoice.setMaBenhNhan(id);invoice.setMaCoSo(1);
            invoice.setTongTien(BigDecimal.TEN);invoice.setSoTienBenhNhanChiTra(BigDecimal.TEN);
            invoice.setTrangThai(TrangThaiHoaDon.CHO_THANH_TOAN);
            hoaDonKhoLuuTruThanhVien.luu(invoice);
        }
        var waiting=new java.util.concurrent.CountDownLatch(1);
        var release=new java.util.concurrent.CountDownLatch(1);
        var slow=(vn.clinicmanagement.domain.repositories.IHoaDonRepository)java.lang.reflect.Proxy.newProxyInstance(
                getClass().getClassLoader(),new Class[]{vn.clinicmanagement.domain.repositories.IHoaDonRepository.class},(proxy,method,args)->{
                    if(method.getName().equals("getHoaDonTheoLuotKham") && java.util.Objects.equals(args[0],2)) {
                        waiting.countDown();
                        if(!release.await(5,java.util.concurrent.TimeUnit.SECONDS)) throw new IllegalStateException("Test timed out");
                    }
                    return method.invoke(hoaDonKhoLuuTruThanhVien,args);
                });
        var handler=PhanQuyenDesktopFixture.gan(new GetHoaDonTheoLuotKhamHandler(slow,luotKhamKhoLuuTruThanhVien,congKiemToanThanhVien));
        var services=new VienPhiCompositionRoot.Services(cacDichVuThanhVien.createInvoice(),handler,
                cacDichVuThanhVien.recordPayment(),cacDichVuThanhVien.patientDebt());
        var panel=new DanhSachVienPhiManHinh[1];
        runOnEdtAndWait(()->{panel[0]=new DanhSachVienPhiManHinh(services);panel[0].setVisitIds(List.of(1,2));});
        try {
            assertTrue(waiting.await(2,java.util.concurrent.TimeUnit.SECONDS));
            for(int i=0;i<50 && panel[0].getDisplayedInvoices().isEmpty();i++){Thread.sleep(20);runOnEdtAndWait(()->{});}
            runOnEdtAndWait(()->{
                assertEquals(1,panel[0].getInvoiceTableModel().getRowCount());
                assertTrue(panel[0].getInFlightWorkersCount()>0);
            });
        } finally {release.countDown();}
        waitForSwingWorkers(panel[0],2000);
        runOnEdtAndWait(()->assertEquals(2,panel[0].getInvoiceTableModel().getRowCount()));
    }

    @Test
    void departmentFilterCombinesWithPatientSearchAndSurvivesReload() throws Exception {
        for (int id : List.of(1, 2, 3)) {
            var hoaDon = new HoaDon();
            hoaDon.setId(id);
            hoaDon.setSoHoaDon("HD-KHOA-" + id);
            hoaDon.setMaLuotKham(id);
            hoaDon.setMaBenhNhan(id);
            hoaDon.setMaCoSo(1);
            hoaDon.setTongTien(BigDecimal.TEN);
            hoaDon.setSoTienBenhNhanChiTra(BigDecimal.TEN);
            hoaDon.setTrangThai(TrangThaiHoaDon.CHO_THANH_TOAN);
            hoaDonKhoLuuTruThanhVien.luu(hoaDon);
        }
        var manHinhCacDichVu = cacDichVuThanhVien.withScreenRead((visitId, facilityId) -> {
            if (visitId == 3) return java.util.Optional.empty();
            return java.util.Optional.of(new IThongTinVienPhiTheoLuotKhamRepository.ThongTin(
                    "BN" + visitId, visitId == 1 ? "NGUYỄN AN" : "TRẦN BÌNH", LocalDate.of(1990, 1, 1),
                    "M", "", "", visitId == 1 ? "Khoa Dược" : "Khoa Khám Bệnh", "Phòng 1",
                    "THU_PHI", "DANG_KHAM", LocalDateTime.now(), null, java.util.Map.of()));
        });
        var boChua = new DanhSachVienPhiManHinh[1];
        runOnEdtAndWait(() -> {
            boChua[0] = new DanhSachVienPhiManHinh(manHinhCacDichVu);
            boChua[0].setVisitIds(List.of(1, 2, 3));
        });
        var bangDieuKhien = boChua[0];
        waitForSwingWorkers(bangDieuKhien, 1000);
        runOnEdtAndWait(() -> {
            assertEquals(3, bangDieuKhien.getDisplayedInvoices().size());
            bangDieuKhien.locThuNganDanhSachVienPhiTheoKhoa("Khoa Dược");
            assertEquals(1, bangDieuKhien.getDisplayedInvoices().size());
            assertEquals(1, bangDieuKhien.getDisplayedInvoices().get(0).idLuotKham());
            bangDieuKhien.getTxtSearch().setText("NGUYỄN AN");
            bangDieuKhien.locThuNganDanhSachVienPhiTheoKhoa("Khoa Khám Bệnh");
            assertEquals("NGUYỄN AN", bangDieuKhien.getTxtSearch().getText());
            assertTrue(bangDieuKhien.getDisplayedInvoices().isEmpty());
            bangDieuKhien.locThuNganDanhSachVienPhiTheoKhoa("Khoa Dược");
            assertEquals(1, bangDieuKhien.getDisplayedInvoices().size());
            bangDieuKhien.setVisitIds(List.of(1, 2, 3));
        });
        waitForSwingWorkers(bangDieuKhien, 1000);
        runOnEdtAndWait(() -> {
            assertEquals(1, bangDieuKhien.getDisplayedInvoices().size());
            bangDieuKhien.getTxtSearch().setText("");
            bangDieuKhien.locThuNganDanhSachVienPhiTheoKhoa("Khoa Khám Bệnh");
            assertEquals(1, bangDieuKhien.getDisplayedInvoices().size());
            assertEquals(2, bangDieuKhien.getDisplayedInvoices().get(0).idLuotKham());
            bangDieuKhien.locThuNganDanhSachVienPhiTheoKhoa("");
            assertEquals(3, bangDieuKhien.getDisplayedInvoices().size());
        });
    }

    @Test
    @DisplayName("BillingCompositionRoot assembles billing handlers cleanly")
    void billingCompositionRootAssemblesBillingHandlersCleanly() {
        VienPhiCompositionRoot goc = new VienPhiCompositionRoot(hoaDonKhoLuuTruThanhVien, luotKhamKhoLuuTruThanhVien, congKiemToanThanhVien);
        assertNotNull(goc.getCreateInvoiceHandler());
        assertNotNull(goc.getGetInvoiceByVisitHandler());
        assertNotNull(goc.getRecordPaymentHandler());
        assertNotNull(goc.getGetPatientDebtHandler());
        assertNotNull(goc.getServices());

        VienPhiCompositionRoot.Services macDinhCacDichVu = VienPhiCompositionRoot.createDefault();
        assertNotNull(macDinhCacDichVu);
        assertNotNull(macDinhCacDichVu.createInvoice());
        assertNotNull(macDinhCacDichVu.getInvoiceByVisit());
        assertNotNull(macDinhCacDichVu.recordPayment());
        assertNotNull(macDinhCacDichVu.patientDebt());
    }

    @Test
    @DisplayName("BillingInvoicePanel initializes cleanly without hardcoded sample strings HD26-0001 to HD26-0004")
    void initializesWithoutHardcodedSampleData() throws Exception {
        DanhSachVienPhiManHinh[] bangDieuKhienBoChua = new DanhSachVienPhiManHinh[1];
        runOnEdtAndWait(() -> bangDieuKhienBoChua[0] = new DanhSachVienPhiManHinh());
        DanhSachVienPhiManHinh bangDieuKhien = bangDieuKhienBoChua[0];
        assertNotNull(bangDieuKhien);

        // Kiểm tra tất cả text trong các JLabel của panel
        List<JLabel> cacNhan = descendantsOfType(bangDieuKhien, JLabel.class);
        for (JLabel lbl : cacNhan) {
            String vanBan = lbl.getText();
            if (vanBan != null) {
                assertFalse(vanBan.contains("HD26-0001"), "Must not contain HD26-0001: " + vanBan);
                assertFalse(vanBan.contains("HD26-0002"), "Must not contain HD26-0002: " + vanBan);
                assertFalse(vanBan.contains("HD26-0003"), "Must not contain HD26-0003: " + vanBan);
                assertFalse(vanBan.contains("HD26-0004"), "Must not contain HD26-0004: " + vanBan);
            }
        }

        // Kiểm tra tất cả các ô trong bảng hóa đơn và chi tiết
        TableModel moHinhHoaDon = bangDieuKhien.getInvoiceTableModel();
        for (int dong = 0; dong < moHinhHoaDon.getRowCount(); dong++) {
            for (int col = 0; col < moHinhHoaDon.getColumnCount(); col++) {
                Object val = moHinhHoaDon.getValueAt(dong, col);
                if (val != null) {
                    String str = val.toString();
                    assertFalse(str.contains("HD26-0001"), "Invoice table cell must not contain HD26-0001: " + str);
                    assertFalse(str.contains("HD26-0002"), "Invoice table cell must not contain HD26-0002: " + str);
                    assertFalse(str.contains("HD26-0003"), "Invoice table cell must not contain HD26-0003: " + str);
                    assertFalse(str.contains("HD26-0004"), "Invoice table cell must not contain HD26-0004: " + str);
                }
            }
        }

        TableModel moHinhChiTiet = bangDieuKhien.getDetailTableModel();
        for (int dong = 0; dong < moHinhChiTiet.getRowCount(); dong++) {
            for (int col = 0; col < moHinhChiTiet.getColumnCount(); col++) {
                Object val = moHinhChiTiet.getValueAt(dong, col);
                if (val != null) {
                    String str = val.toString();
                    assertFalse(str.contains("HD26-0001"));
                    assertFalse(str.contains("HD26-0002"));
                }
            }
        }
    }

    @Test
    @DisplayName("Loads real invoice data asynchronously via SwingWorker and populates tables & footer")
    void loadsRealInvoiceDataAsynchronouslyViaSwingWorker() throws Exception {
        int maLuotKham = 101;
        int maBenhNhan = 2001;
        String soThucHoaDon = "HD-REAL-2026-9999";

        // Khởi tạo hóa đơn thực tế và lưu vào in-memory repo
        HoaDon hoaDon = new HoaDon();
        hoaDon.setId(1);
        hoaDon.setSoHoaDon(soThucHoaDon);
        hoaDon.setMaLuotKham(maLuotKham);
        hoaDon.setMaBenhNhan(maBenhNhan);
        hoaDon.setMaCoSo(1);
        hoaDon.setNgayLap(LocalDateTime.of(2026, 11, 7, 9, 30));
        hoaDon.setTongTien(new BigDecimal("500000"));
        hoaDon.setSoTienBaoHiemChiTra(new BigDecimal("100000"));
        hoaDon.setSoTienTamUng(BigDecimal.ZERO);
        hoaDon.setSoTienGiamGia(BigDecimal.ZERO);
        hoaDon.setSoTienBenhNhanChiTra(new BigDecimal("400000"));
        hoaDon.setDaThanhToan(new BigDecimal("100000"));
        hoaDon.setTrangThai(TrangThaiHoaDon.THANH_TOAN_MOT_PHAN);

        ChiTietHoaDon dongChiTiet1 = new ChiTietHoaDon();
        dongChiTiet1.setLoaiDoiTuong("KHAM_BENH");
        dongChiTiet1.setMaDoiTuong(1);
        dongChiTiet1.setMoTa("Khám chuyên khoa Tim Mạch");
        dongChiTiet1.setSoLuong(BigDecimal.ONE);
        dongChiTiet1.setDonGia(new BigDecimal("150000"));
        hoaDon.addChiTiet(dongChiTiet1);

        ChiTietHoaDon dongChiTiet2 = new ChiTietHoaDon();
        dongChiTiet2.setLoaiDoiTuong("DICH_VU_CLS");
        dongChiTiet2.setMaDoiTuong(2);
        dongChiTiet2.setMoTa("Điện tâm đồ ECG");
        dongChiTiet2.setSoLuong(BigDecimal.ONE);
        dongChiTiet2.setDonGia(new BigDecimal("100000"));
        hoaDon.addChiTiet(dongChiTiet2);

        ChiTietHoaDon dongChiTiet3 = new ChiTietHoaDon();
        dongChiTiet3.setLoaiDoiTuong("THUOC");
        dongChiTiet3.setMaDoiTuong(3);
        dongChiTiet3.setMoTa("Thuốc Amlodipine 5mg");
        dongChiTiet3.setSoLuong(new BigDecimal("10"));
        dongChiTiet3.setDonGia(new BigDecimal("25000"));
        hoaDon.addChiTiet(dongChiTiet3);

        hoaDonKhoLuuTruThanhVien.luu(hoaDon);

        DanhSachVienPhiManHinh[] bangDieuKhienBoChua = new DanhSachVienPhiManHinh[1];
        runOnEdtAndWait(() -> bangDieuKhienBoChua[0] = new DanhSachVienPhiManHinh(cacDichVuThanhVien));
        DanhSachVienPhiManHinh bangDieuKhien = bangDieuKhienBoChua[0];

        // Tải hóa đơn theo lượt khám 101
        runOnEdtAndWait(() -> bangDieuKhien.loadInvoiceByVisit(maLuotKham));
        waitForSwingWorkers(bangDieuKhien, 1000);

        // Khẳng định dữ liệu đã nạp vào bảng hóa đơn
        assertEquals(1, bangDieuKhien.getInvoiceTableModel().getRowCount());
        assertEquals(soThucHoaDon, bangDieuKhien.getInvoiceTableModel().getValueAt(0, 1));
        assertEquals(String.valueOf(maBenhNhan), bangDieuKhien.getInvoiceTableModel().getValueAt(0, 2));
        assertEquals("500,000 VNĐ", bangDieuKhien.getInvoiceTableModel().getValueAt(0, 6));
        assertEquals("100,000 VNĐ", bangDieuKhien.getInvoiceTableModel().getValueAt(0, 7));
        assertEquals("400,000 VNĐ", bangDieuKhien.getInvoiceTableModel().getValueAt(0, 8));
        assertEquals("100,000 VNĐ", bangDieuKhien.getInvoiceTableModel().getValueAt(0, 9));
        assertEquals("300,000 VNĐ", bangDieuKhien.getInvoiceTableModel().getValueAt(0, 10));
        assertEquals("Thanh toán một phần", bangDieuKhien.getInvoiceTableModel().getValueAt(0, 11));

        // Khẳng định dữ liệu chi tiết hóa đơn (3 dòng)
        assertEquals(3, bangDieuKhien.getDetailTableModel().getRowCount());
        assertEquals("Khám chuyên khoa Tim Mạch", bangDieuKhien.getDetailTableModel().getValueAt(0, 0));
        assertEquals("Điện tâm đồ ECG", bangDieuKhien.getDetailTableModel().getValueAt(1, 0));
        assertEquals("Thuốc Amlodipine 5mg", bangDieuKhien.getDetailTableModel().getValueAt(2, 0));

        // Khẳng định thanh tổng kết footer được cập nhật chính xác
        assertTrue(bangDieuKhien.getLblTotalAmount().getText().contains("500,000đ"));
        assertTrue(bangDieuKhien.getLblPaidAmount().getText().contains("100,000đ"));
        assertTrue(bangDieuKhien.getLblUnpaidAmount().getText().contains("300,000đ"));
    }

    @Test
    @DisplayName("Records payment via background SwingWorker and updates invoice row & footer")
    void recordsPaymentViaBackgroundSwingWorkerAndUpdatesUi() throws Exception {
        int maLuotKham = 102;
        int maBenhNhan = 2002;
        String soHoaDon = "HD-REAL-PAY-002";

        HoaDon hoaDon = new HoaDon();
        hoaDon.setId(2);
        hoaDon.setSoHoaDon(soHoaDon);
        hoaDon.setMaLuotKham(maLuotKham);
        hoaDon.setMaBenhNhan(maBenhNhan);
        hoaDon.setMaCoSo(1);
        hoaDon.setNgayLap(LocalDateTime.of(2026, 11, 7, 10, 0));
        hoaDon.setTongTien(new BigDecimal("300000"));
        hoaDon.setSoTienBaoHiemChiTra(BigDecimal.ZERO);
        hoaDon.setSoTienBenhNhanChiTra(new BigDecimal("300000"));
        hoaDon.setDaThanhToan(BigDecimal.ZERO);
        hoaDon.setTrangThai(TrangThaiHoaDon.CHO_THANH_TOAN);

        ChiTietHoaDon dongChiTiet = new ChiTietHoaDon();
        dongChiTiet.setLoaiDoiTuong("KHAM_BENH");
        dongChiTiet.setMoTa("Khám tổng quát");
        dongChiTiet.setSoLuong(BigDecimal.ONE);
        dongChiTiet.setDonGia(new BigDecimal("300000"));
        hoaDon.addChiTiet(dongChiTiet);

        hoaDonKhoLuuTruThanhVien.luu(hoaDon);

        DanhSachVienPhiManHinh[] bangDieuKhienBoChua = new DanhSachVienPhiManHinh[1];
        runOnEdtAndWait(() -> bangDieuKhienBoChua[0] = new DanhSachVienPhiManHinh(cacDichVuThanhVien));
        DanhSachVienPhiManHinh bangDieuKhien = bangDieuKhienBoChua[0];

        runOnEdtAndWait(() -> bangDieuKhien.loadInvoiceByVisit(maLuotKham));
        waitForSwingWorkers(bangDieuKhien, 1000);

        assertEquals(1, bangDieuKhien.getInvoiceTableModel().getRowCount());
        assertEquals("300,000 VNĐ", bangDieuKhien.getInvoiceTableModel().getValueAt(0, 10));
        assertEquals("Chưa thanh toán", bangDieuKhien.getInvoiceTableModel().getValueAt(0, 11));

        // Chọn dòng và thực hiện thu tiền (F2)
        runOnEdtAndWait(() -> {
            bangDieuKhien.getInvoiceTable().setRowSelectionInterval(0, 0);
            bangDieuKhien.xuLyThuNganDanhSachVienPhiThuTien();
        });
        waitForSwingWorkers(bangDieuKhien, 1000);

        // Khẳng định cập nhật cả bảng, displayedInvoices/currentInvoices và footer sau khi worker hoàn tất
        assertEquals("300,000 VNĐ", bangDieuKhien.getInvoiceTableModel().getValueAt(0, 9)); // Đã thu
        assertEquals("0 VNĐ", bangDieuKhien.getInvoiceTableModel().getValueAt(0, 10)); // Còn nợ
        assertEquals("Đã thanh toán", bangDieuKhien.getInvoiceTableModel().getValueAt(0, 11)); // Trạng thái

        assertEquals(0, new BigDecimal("300000").compareTo(bangDieuKhien.getDisplayedInvoices().get(0).soTienDaThanhToan()));
        assertEquals(0, BigDecimal.ZERO.compareTo(bangDieuKhien.getDisplayedInvoices().get(0).soTienConLai()));
        assertEquals(TrangThaiHoaDon.DA_THANH_TOAN, bangDieuKhien.getDisplayedInvoices().get(0).trangThai());

        assertTrue(bangDieuKhien.getLblPaidAmount().getText().contains("300,000đ"));
        assertTrue(bangDieuKhien.getLblUnpaidAmount().getText().contains("0đ"));
    }

    @Test
    @DisplayName("Partial payment updates UI and a second collection creates a separate receipt")
    void partialPaymentsCreateSeparateReceiptsAndIgnoreRepeatedClicks() throws Exception {
        int maLuotKham = 102;
        int maBenhNhan = 2002;
        String soHoaDon = "HD-REAL-PAY-002";

        HoaDon hoaDon = new HoaDon();
        hoaDon.setId(2);
        hoaDon.setSoHoaDon(soHoaDon);
        hoaDon.setMaLuotKham(maLuotKham);
        hoaDon.setMaBenhNhan(maBenhNhan);
        hoaDon.setMaCoSo(1);
        hoaDon.setNgayLap(LocalDateTime.of(2026, 11, 7, 10, 0));
        hoaDon.setTongTien(new BigDecimal("300000"));
        hoaDon.setSoTienBaoHiemChiTra(BigDecimal.ZERO);
        hoaDon.setSoTienBenhNhanChiTra(new BigDecimal("300000"));
        hoaDon.setDaThanhToan(BigDecimal.ZERO);
        hoaDon.setTrangThai(TrangThaiHoaDon.CHO_THANH_TOAN);

        ChiTietHoaDon dongChiTiet = new ChiTietHoaDon();
        dongChiTiet.setLoaiDoiTuong("KHAM_BENH");
        dongChiTiet.setMoTa("Khám tổng quát");
        dongChiTiet.setSoLuong(BigDecimal.ONE);
        dongChiTiet.setDonGia(new BigDecimal("300000"));
        hoaDon.addChiTiet(dongChiTiet);

        hoaDonKhoLuuTruThanhVien.luu(hoaDon);

        DanhSachVienPhiManHinh[] bangDieuKhienBoChua = new DanhSachVienPhiManHinh[1];
        runOnEdtAndWait(() -> bangDieuKhienBoChua[0] = new DanhSachVienPhiManHinh(cacDichVuThanhVien) {
            @Override protected BigDecimal requestPaymentAmount(BigDecimal remaining) {
                return remaining.min(new BigDecimal("150000"));
            }
        });
        DanhSachVienPhiManHinh bangDieuKhien = bangDieuKhienBoChua[0];

        runOnEdtAndWait(() -> bangDieuKhien.loadInvoiceByVisit(maLuotKham));
        waitForSwingWorkers(bangDieuKhien, 1000);

        assertEquals(1, bangDieuKhien.getInvoiceTableModel().getRowCount());
        assertEquals("300,000 VNĐ", bangDieuKhien.getInvoiceTableModel().getValueAt(0, 10));
        assertEquals("Chưa thanh toán", bangDieuKhien.getInvoiceTableModel().getValueAt(0, 11));

        // Chọn dòng và thực hiện thu tiền (F2)
        runOnEdtAndWait(() -> {
            bangDieuKhien.getInvoiceTable().setRowSelectionInterval(0, 0);
            bangDieuKhien.xuLyThuNganDanhSachVienPhiThuTien();
            bangDieuKhien.xuLyThuNganDanhSachVienPhiThuTien();
        });
        waitForSwingWorkers(bangDieuKhien, 1000);

        assertEquals("150,000 VNĐ", bangDieuKhien.getInvoiceTableModel().getValueAt(0, 10));
        assertEquals(TrangThaiHoaDon.THANH_TOAN_MOT_PHAN, bangDieuKhien.getDisplayedInvoices().get(0).trangThai());
        assertEquals(1, hoaDonKhoLuuTruThanhVien.getPhieuThuTheoHoaDon(2).size());
        runOnEdtAndWait(bangDieuKhien::xuLyThuNganDanhSachVienPhiThuTien);
        waitForSwingWorkers(bangDieuKhien, 1000);
        assertEquals("0 VNĐ", bangDieuKhien.getInvoiceTableModel().getValueAt(0, 10));
        assertEquals(TrangThaiHoaDon.DA_THANH_TOAN, bangDieuKhien.getDisplayedInvoices().get(0).trangThai());
        assertEquals(2, hoaDonKhoLuuTruThanhVien.getPhieuThuTheoHoaDon(2).size());
    }

    @Test
    @DisplayName("Wires GetPatientDebtHandler via SwingWorker and populates latest patient debts")
    void wiresPatientDebtHandlerViaSwingWorker() throws Exception {
        int maBenhNhan = 3001;

        CongNoBenhNhan congNo = new CongNoBenhNhan();
        congNo.setId(1);
        congNo.setMaBenhNhan(maBenhNhan);
        congNo.setMaHoaDon(10);
        congNo.setSoTienNo(new BigDecimal("250000"));
        congNo.setSoTienDaTra(BigDecimal.ZERO);
        congNo.setHanThanhToan(LocalDate.of(2026, 12, 1));
        congNo.setTrangThai(TrangThaiCongNo.DANG_NO);
        HoaDon invoice = new HoaDon(); invoice.setId(10); invoice.setMaBenhNhan(maBenhNhan); invoice.setMaCoSo(1);
        hoaDonKhoLuuTruThanhVien.luu(invoice);
        hoaDonKhoLuuTruThanhVien.saveCongNo(congNo);

        DanhSachVienPhiManHinh[] bangDieuKhienBoChua = new DanhSachVienPhiManHinh[1];
        runOnEdtAndWait(() -> bangDieuKhienBoChua[0] = new DanhSachVienPhiManHinh(cacDichVuThanhVien));
        DanhSachVienPhiManHinh bangDieuKhien = bangDieuKhienBoChua[0];

        runOnEdtAndWait(() -> bangDieuKhien.loadThuNganDanhSachVienPhiCongNoBenhNhanDaChon(maBenhNhan));
        waitForSwingWorkers(bangDieuKhien, 1000);

        assertNotNull(bangDieuKhien.getLatestPatientDebts());
        assertEquals(1, bangDieuKhien.getLatestPatientDebts().size());
        assertEquals(maBenhNhan, bangDieuKhien.getLatestPatientDebts().get(0).idBenhNhan());
        assertEquals(new BigDecimal("250000"), bangDieuKhien.getLatestPatientDebts().get(0).tongNo());
    }

    @Test
    @DisplayName("Handles empty visit gracefully without crashing or showing dummy data")
    void handlesEmptyStateGracefully() throws Exception {
        DanhSachVienPhiManHinh[] bangDieuKhienBoChua = new DanhSachVienPhiManHinh[1];
        runOnEdtAndWait(() -> bangDieuKhienBoChua[0] = new DanhSachVienPhiManHinh(cacDichVuThanhVien));
        DanhSachVienPhiManHinh bangDieuKhien = bangDieuKhienBoChua[0];

        runOnEdtAndWait(() -> bangDieuKhien.loadInvoiceByVisit(999999));
        waitForSwingWorkers(bangDieuKhien, 1000);

        assertEquals(0, bangDieuKhien.getInvoiceTableModel().getRowCount());
        assertEquals(0, bangDieuKhien.getDetailTableModel().getRowCount());
        assertTrue(bangDieuKhien.getLblTotalAmount().getText().contains("0đ"));
        assertTrue(bangDieuKhien.getLblPaidAmount().getText().contains("0đ"));
        assertTrue(bangDieuKhien.getLblUnpaidAmount().getText().contains("0đ"));
    }

    @Test
    @DisplayName("CASHIER from another department still loads facility-wide visits onShow and shows patient names")
    void cashierLoadsFacilityWideVisitsAcrossDepartments() throws Exception {
        int maLuotKham = 505;
        int maBenhNhan = 6005;
        HoaDon hoaDon = new HoaDon();
        hoaDon.setId(55);
        hoaDon.setSoHoaDon("DK26111800000505");
        hoaDon.setMaLuotKham(maLuotKham);
        hoaDon.setMaBenhNhan(maBenhNhan);
        hoaDon.setMaCoSo(1);
        hoaDon.setNgayLap(LocalDateTime.of(2026, 11, 18, 9, 0));
        hoaDon.setTongTien(new BigDecimal("150000"));
        hoaDon.setSoTienBaoHiemChiTra(BigDecimal.ZERO);
        hoaDon.setSoTienBenhNhanChiTra(new BigDecimal("150000"));
        hoaDon.setDaThanhToan(BigDecimal.ZERO);
        hoaDon.setTrangThai(TrangThaiHoaDon.CHO_THANH_TOAN);
        ChiTietHoaDon dongChiTiet = new ChiTietHoaDon();
        dongChiTiet.setLoaiDoiTuong("DICH_VU_KHAM");
        dongChiTiet.setMoTa("Khám nhi");
        dongChiTiet.setSoLuong(BigDecimal.ONE);
        dongChiTiet.setDonGia(new BigDecimal("150000"));
        hoaDon.addChiTiet(dongChiTiet);
        hoaDonKhoLuuTruThanhVien.luu(hoaDon);

        var vongDoi = new vn.clinicmanagement.desktop.core.session.PhienVongDoiDichVu(
                NguoiDungPhien.getInstance(),
                new vn.clinicmanagement.application.session.PhienHetGioChinhSach(
                        java.time.Duration.ofMinutes(15), java.time.Duration.ofHours(12)),
                java.time.Clock.systemUTC(),
                congKiemToanThanhVien,
                Runnable::run);
        vongDoi.startSession(new vn.clinicmanagement.application.auth.model.DaHoanTatDangNhapPhien(
                50,
                "CASHIER-01",
                "Thu ngân tài chính",
                new vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung.RoleChoice(5, "CASHIER", "Thu ngân"),
                new vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung.WorkScopeChoice(1, "Cơ sở 1", 9, "Phòng Tài chính"),
                UUID.randomUUID(),
                java.time.Instant.now()));

        ITiepDonHangDoiRepository congCoSoHangDoi =
                new ITiepDonHangDoiRepository() {
                    @Override
                    public LuotKham dangKyLuotKham(int pId, int fId, int dId, int rId, String rt, String rs,
                                                  vn.clinicmanagement.domain.common.enums.DoiTuongKham pt, boolean pr, int cb) {
                        return null;
                    }

                    @Override
                    public List<vn.clinicmanagement.application.reception.queue.TiepDonHangDoiMatHang> getHangDoiTiepDon(
                            LocalDate date, int facilityId, int departmentId) {
                        return List.of(); // Phòng tài chính (dept 9) không có lượt khám trực tiếp
                    }

                    @Override
                    public List<vn.clinicmanagement.application.reception.queue.TiepDonHangDoiMatHang> getHangDoiVienPhiToanCoSo(
                            LocalDate date, int facilityId) {
                        assertEquals(1, facilityId);
                        return List.of(new vn.clinicmanagement.application.reception.queue.TiepDonHangDoiMatHang(
                                maLuotKham, maBenhNhan, "BN260505", "TRẦN MINH KHÔI",
                                1, "PK Nhi 1", 1, "01", "CHO_KHAM", LocalDateTime.now()));
                    }

                    @Override
                    public List<vn.clinicmanagement.application.reception.queue.PhongKhamPhongHangDoiTongHop> getTongHopPhongKhamTheoNgay(
                            LocalDate date, int facilityId, int departmentId) {
                        return List.of();
                    }
                };

        DanhSachVienPhiManHinh[] bangDieuKhienBoChua = new DanhSachVienPhiManHinh[1];
        runOnEdtAndWait(() -> bangDieuKhienBoChua[0] = new DanhSachVienPhiManHinh(cacDichVuThanhVien, null, congCoSoHangDoi));
        DanhSachVienPhiManHinh bangDieuKhien = bangDieuKhienBoChua[0];

        runOnEdtAndWait(bangDieuKhien::onShow);
        waitForSwingWorkers(bangDieuKhien, 1000);

        assertEquals(1, bangDieuKhien.getInvoiceTableModel().getRowCount());
        assertEquals("TRẦN MINH KHÔI", bangDieuKhien.getInvoiceTableModel().getValueAt(0, 3));
        assertTrue(bangDieuKhien.getLblUnpaidAmount().getText().contains("150,000đ"));
    }

    @Test
    @DisplayName("Toolbar checkboxes filter invoices, detail search converts view row indices safely, and missing screenRead metadata does not fail refresh")
    void toolbarFiltersAndServiceSearchWorkSafelyWithMissingVisitMetadata() throws Exception {
        HoaDon phiHoaDon = new HoaDon();
        phiHoaDon.setId(21);
        phiHoaDon.setSoHoaDon("HD-FILTER-01");
        phiHoaDon.setMaLuotKham(501);
        phiHoaDon.setMaBenhNhan(601);
        phiHoaDon.setMaCoSo(1);
        phiHoaDon.setTongTien(new BigDecimal("205000"));
        phiHoaDon.setSoTienBaoHiemChiTra(BigDecimal.ZERO);
        phiHoaDon.setSoTienBenhNhanChiTra(new BigDecimal("205000"));
        phiHoaDon.setDaThanhToan(BigDecimal.ZERO);
        phiHoaDon.setTrangThai(TrangThaiHoaDon.CHO_THANH_TOAN);

        ChiTietHoaDon dongTienKham = new ChiTietHoaDon();
        dongTienKham.setLoaiDoiTuong("DICH_VU_KHAM");
        dongTienKham.setMoTa("Khám Nhi chuyên khoa");
        dongTienKham.setSoLuong(BigDecimal.ONE);
        dongTienKham.setDonGia(new BigDecimal("120000"));
        phiHoaDon.addChiTiet(dongTienKham);

        ChiTietHoaDon clsDongChiTiet = new ChiTietHoaDon();
        clsDongChiTiet.setLoaiDoiTuong("DICH_VU_CLS");
        clsDongChiTiet.setMoTa("Tổng phân tích tế bào máu");
        clsDongChiTiet.setSoLuong(BigDecimal.ONE);
        clsDongChiTiet.setDonGia(new BigDecimal("85000"));
        phiHoaDon.addChiTiet(clsDongChiTiet);
        hoaDonKhoLuuTruThanhVien.luu(phiHoaDon);

        HoaDon bhytHoaDon = new HoaDon();
        bhytHoaDon.setId(22);
        bhytHoaDon.setSoHoaDon("HD-FILTER-02");
        bhytHoaDon.setMaLuotKham(502);
        bhytHoaDon.setMaBenhNhan(602);
        bhytHoaDon.setMaCoSo(1);
        bhytHoaDon.setTongTien(new BigDecimal("100000"));
        bhytHoaDon.setSoTienBaoHiemChiTra(new BigDecimal("80000"));
        bhytHoaDon.setSoTienBenhNhanChiTra(new BigDecimal("20000"));
        bhytHoaDon.setDaThanhToan(BigDecimal.ZERO);
        bhytHoaDon.setTrangThai(TrangThaiHoaDon.CHO_THANH_TOAN);
        ChiTietHoaDon bhytDongChiTiet = new ChiTietHoaDon();
        bhytDongChiTiet.setLoaiDoiTuong("DICH_VU_KHAM");
        bhytDongChiTiet.setMoTa("Khám Nội tổng quát");
        bhytDongChiTiet.setSoLuong(BigDecimal.ONE);
        bhytDongChiTiet.setDonGia(new BigDecimal("100000"));
        bhytHoaDon.addChiTiet(bhytDongChiTiet);
        hoaDonKhoLuuTruThanhVien.luu(bhytHoaDon);

        var cacDichVuVoiManHinhDoc = cacDichVuThanhVien.withScreenRead((visitId, facilityId) -> {
            if (visitId == 501) {
                return java.util.Optional.of(new IThongTinVienPhiTheoLuotKhamRepository.ThongTin(
                        "BN501", "NGUYỄN VĂN A", LocalDate.of(1995, 1, 1), "M", "Bắc Ninh", "0900000001",
                        "Khoa Khám Bệnh", "PK 1", "THU_PHI", "DANG_KHAM", LocalDateTime.now(), null, java.util.Map.of()));
            }
            return java.util.Optional.empty(); // Mô phỏng thiếu metadata cho visit 502
        });

        DanhSachVienPhiManHinh[] boChua = new DanhSachVienPhiManHinh[1];
        runOnEdtAndWait(() -> boChua[0] = new DanhSachVienPhiManHinh(cacDichVuVoiManHinhDoc));
        DanhSachVienPhiManHinh bangDieuKhien = boChua[0];

        runOnEdtAndWait(() -> bangDieuKhien.setVisitIds(List.of(501, 502)));
        waitForSwingWorkers(bangDieuKhien, 1000);

        assertEquals(2, bangDieuKhien.getDisplayedInvoices().size());

        // Lọc theo từ khóa dịch vụ CLS -> renderer phải chuyển đổi view index sang model index để hiện nhóm Cận lâm sàng
        runOnEdtAndWait(() -> {
            List<JTextField> cacTruong = descendantsOfType(bangDieuKhien, JTextField.class);
            JTextField dichVuTimKiem = cacTruong.stream()
                    .filter(f -> "Tìm kiếm dịch vụ".equals(f.getClientProperty("JTextField.placeholderText")))
                    .findFirst().orElseThrow();
            dichVuTimKiem.setText("tế bào máu");
            assertEquals(1, bangDieuKhien.getDetailTable().getRowCount());
            var comp = bangDieuKhien.getDetailTable().prepareRenderer(
                    bangDieuKhien.getDetailTable().getCellRenderer(0, 0), 0, 0);
            assertTrue(((JLabel) comp).getText().contains("Cận lâm sàng"));
        });

        // Bỏ chọn checkbox "Viện phí" -> chỉ giữ lại hóa đơn BHYT
        runOnEdtAndWait(() -> {
            JCheckBox phiHop = descendantsOfType(bangDieuKhien, JCheckBox.class).stream()
                    .filter(cb -> "Viện phí".equals(cb.getText()))
                    .findFirst().orElseThrow();
            phiHop.doClick();
            assertEquals(1, bangDieuKhien.getDisplayedInvoices().size());
            assertEquals("HD-FILTER-02", bangDieuKhien.getDisplayedInvoices().get(0).soHoaDon());
        });
    }

    private static void runOnEdtAndWait(Runnable action) throws InterruptedException, InvocationTargetException {
        if (SwingUtilities.isEventDispatchThread()) {
            action.run();
        } else {
            SwingUtilities.invokeAndWait(action);
        }
    }

    private static void waitForSwingWorkers(DanhSachVienPhiManHinh panel, int timeoutMs) throws InterruptedException, InvocationTargetException {
        long batDau = System.currentTimeMillis();
        Thread.sleep(40);
        while (panel.getInFlightWorkersCount() > 0 && System.currentTimeMillis() - batDau < timeoutMs) {
            Thread.sleep(20);
        }
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeAndWait(() -> {});
        }
        Thread.sleep(40);
    }

    private static <T extends Component> List<T> descendantsOfType(Container root, Class<T> type) {
        List<T> matches = new ArrayList<>();
        for (Component thanhPhan : root.getComponents()) {
            if (type.isInstance(thanhPhan)) {
                matches.add(type.cast(thanhPhan));
            }
            if (thanhPhan instanceof Container) {
                matches.addAll(descendantsOfType((Container) thanhPhan, type));
            }
        }
        return matches;
    }

    private static class RecordingAuditPort implements IKiemToanWriteRepository {
        final List<HeThongKiemToanNhapLieu> heThongCacBanGhi = new ArrayList<>();

        @Override
        public void recordTrongGiaoDichHienTai(HeThongKiemToanNhapLieu entry) {
            heThongCacBanGhi.add(entry);
        }

        @Override
        public void recordDocLap(HeThongKiemToanNhapLieu entry) {
            heThongCacBanGhi.add(entry);
        }

        @Override
        public void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu entry) {}

        @Override
        public void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu entry) {}
    }
}
