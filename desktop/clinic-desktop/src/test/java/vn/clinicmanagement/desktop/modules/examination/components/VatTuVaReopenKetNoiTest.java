package vn.clinicmanagement.desktop.modules.examination.components;

import vn.clinicmanagement.desktop.modules.examination.components.tabs.KhamBenhThuocThe;
import vn.clinicmanagement.desktop.modules.examination.components.tabs.KhamBenhVatTuThe;

import vn.clinicmanagement.desktop.modules.examination.components.dialogs.MoLaiBenhAnBieuMau.ReopenRecordRequest;

import vn.clinicmanagement.desktop.modules.examination.components.dialogs.MoLaiBenhAnBieuMau;

import vn.clinicmanagement.desktop.modules.examination.components.dialogs.ChiDinhVatTuYTeBieuMau;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.prescription.DonThuocDTO;
import vn.clinicmanagement.application.prescription.DonThuocMatHangDTO;
import vn.clinicmanagement.application.prescription.prescribe.PrescribeThuocCommand;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhCompositionRoot;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhManHinh.AdminPatientItem;
import vn.clinicmanagement.domain.common.enums.LoaiMatHang;
import vn.clinicmanagement.domain.common.enums.TrangThaiDonThuoc;
import vn.clinicmanagement.domain.inventory.MatHang;
import vn.clinicmanagement.domain.inventory.TonKho;

import javax.swing.table.DefaultTableModel;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Integration Tests: Supplies & Reopen Record Wiring")
@org.junit.jupiter.api.extension.ExtendWith(vn.clinicmanagement.desktop.core.authorization.PhanQuyenGiaoDienExtension.class)
class VatTuVaReopenKetNoiTest {

    @BeforeAll
    static void setUpHeadless() {
        System.setProperty("java.awt.headless", "true");
    }

    private AdminPatientItem createTestPatient() {
        return new AdminPatientItem(
                "1",
                "NGUYỄN VĂN AN",
                "22001122",
                "Viện phí",
                "28 tuổi",
                false,
                "Nam",
                "1995",
                "28 tuổi",
                "28 tuổi",
                "15/05/1995",
                "123 Hoàng Quốc Việt, Cầu Giấy, Hà Nội",
                "Cầu Giấy, Hà Nội",
                "0987654321",
                "BA-9999",
                "08:30 15/10/2023",
                "PK Nội Tổng Hợp",
                "BS. Nguyễn Văn A",
                "K29-Viêm dạ dày tá tràng",
                "VP-105"
        );
    }

    @Test
    @DisplayName("KhamBenhVatTuThe: Khởi tạo và nạp phiếu vật tư thật từ DonThuocDTO")
    void testSuppliesOrderTabPanelPatientAndRealDataBinding() {
        AdminPatientItem benhNhan = createTestPatient();
        KhamBenhVatTuThe bangDieuKhien = new KhamBenhVatTuThe(benhNhan);
        bangDieuKhien.setSuppressDialogs(true);

        AtomicInteger soLuongVatTu = new AtomicInteger(-1);
        bangDieuKhien.setOnSupplyCountChanged(soLuongVatTu::set);

        assertNotNull(bangDieuKhien.getTableModel());
        assertNotNull(bangDieuKhien.getSuppliesTable());
        assertEquals("K29-Viêm dạ dày tá tràng", bangDieuKhien.getLblChanDoan().getText());
        assertEquals(benhNhan, bangDieuKhien.getPatient());

        // Phiếu thuốc thông thường không được hiển thị ở tab Vật Tư
        DonThuocDTO donThuocThuocDuyNhat = new DonThuocDTO(
                90, 105, 2, "BS. Nguyễn Văn A", 1, 1,
                TrangThaiDonThuoc.TAM, LocalDateTime.of(2026, 11, 18, 15, 5),
                "Kê đơn từ bàn khám", "", new BigDecimal("7500"),
                List.of(new DonThuocMatHangDTO(
                        1, 1, "THUOC001", "Lactulose 10g", "Gói",
                        BigDecimal.ONE, BigDecimal.ZERO, new BigDecimal("7500"), new BigDecimal("7500"),
                        "Uống", "1 gói", "", 1, BigDecimal.ONE, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, "",
                        LoaiMatHang.THUOC)));

        // Phiếu vật tư y tế phải hiển thị ở tab Vật Tư
        DonThuocDTO donThuocVatTu = new DonThuocDTO(
                91, 105, 2, "BS. Nguyễn Văn A", 1, 4,
                TrangThaiDonThuoc.TAM, LocalDateTime.of(2026, 11, 18, 15, 10),
                "[VAT_TU] Chỉ định vật tư y tế từ bàn khám", "", new BigDecimal("1470"),
                List.of(new DonThuocMatHangDTO(
                        2, 16, "VT001", "Bơm tiêm sử dụng một lần 5ml (Vinahankook)", "Cái",
                        new BigDecimal("2"), BigDecimal.ZERO, new BigDecimal("735"), new BigDecimal("1470"),
                        "Vật tư y tế", "Số lượng 2 Cái", "", 1, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                        "Xuất từ Kho Vật Tư Y Tế", LoaiMatHang.VAT_TU)));

        bangDieuKhien.applyLoadedSupplyOrders(List.of(donThuocThuocDuyNhat, donThuocVatTu));

        assertEquals(1, soLuongVatTu.get());
        assertEquals("VT-91", bangDieuKhien.getLblMaPhieu().getText());
        assertEquals("VT001", bangDieuKhien.getTableModel().getValueAt(0, 1));
        assertTrue(bangDieuKhien.getTableModel().getValueAt(0, 2).toString().contains("Bơm tiêm sử dụng một lần 5ml"));
        assertEquals("2", bangDieuKhien.getTableModel().getValueAt(0, 4));
        assertDoesNotThrow(bangDieuKhien::executePrint);

        // Ngược lại, KhamBenhThuocThe phải lọc bỏ phiếu VAT_TU
        KhamBenhThuocThe theThuoc = new KhamBenhThuocThe(KhamBenhCompositionRoot.createDefault());
        AtomicInteger soLuongThuoc = new AtomicInteger(-1);
        theThuoc.setOnPrescriptionCountChanged(soLuongThuoc::set);
        theThuoc.applyLoadedPrescriptions(List.of(donThuocThuocDuyNhat, donThuocVatTu));
        assertEquals(1, soLuongThuoc.get());
    }

    @Test
    @DisplayName("KhamBenhVatTuThe: Hủy phiếu cập nhật trạng thái và dòng bảng")
    void testSuppliesOrderTabPanelCancelFlow() {
        AdminPatientItem benhNhan = createTestPatient();
        KhamBenhVatTuThe bangDieuKhien = new KhamBenhVatTuThe(benhNhan);
        bangDieuKhien.setSuppressDialogs(true);

        List<Object[]> cacDong = new java.util.ArrayList<>();
        cacDong.add(new Object[]{"1", "VT001", "Bơm tiêm sử dụng một lần 5ml", "Cái", "2"});
        bangDieuKhien.setSupplies(cacDong);

        assertFalse(bangDieuKhien.isCancelled());
        bangDieuKhien.executeCancel();

        assertTrue(bangDieuKhien.isCancelled());
        assertTrue(bangDieuKhien.getLblTrangThai().getText().contains("ĐÃ HỦY PHIẾU"));

        DefaultTableModel moHinh = bangDieuKhien.getTableModel();
        String phanTuCot = (String) moHinh.getValueAt(0, 2);
        assertTrue(phanTuCot.contains("[Đã hủy]"), "Dòng vật tư phải có nhãn [Đã hủy]");
    }

    @Test
    @DisplayName("ChiDinhVatTuYTeBieuMau: Nạp danh mục VAT_TU từ IKhoRepository, thêm nháp và tạo PrescribeThuocCommand")
    void testMedicalSuppliesOrderPanelCatalogDraftAndCommand() {
        vn.clinicmanagement.desktop.core.session.PhienThuNganKiemThu.login("DOCTOR");
        KhamBenhCompositionRoot.Services cacDichVu = KhamBenhCompositionRoot.createDefault();
        MatHang ongTiem = new MatHang();
        ongTiem.setId(16);
        ongTiem.setMaItem("VT001");
        ongTiem.setTenItem("Bơm tiêm sử dụng một lần 5ml (Vinahankook)");
        ongTiem.setLoaiItem(LoaiMatHang.VAT_TU);
        ongTiem.setHoatChat("Vật tư tiêu hao");
        ongTiem.setDonViCoBan("Cái");
        ongTiem.setGiaBanMacDinh(new BigDecimal("735"));
        ongTiem.setHoatDong(true);
        TonKho tk = new TonKho();
        tk.setId(10);
        tk.setMaKho(4);
        tk.setMaItem(16);
        tk.setSoLuongTon(new BigDecimal("1000"));
        tk.setHanSuDung(LocalDate.of(2028, 12, 31));
        ongTiem.setTonKhos(List.of(tk));
        cacDichVu.inventoryRepository().saveMatHang(ongTiem);

        // Thuốc không được hiển thị trong danh mục Vật Tư
        MatHang thuoc = new MatHang();
        thuoc.setId(1);
        thuoc.setMaItem("THUOC001");
        thuoc.setTenItem("Paracetamol 500mg");
        thuoc.setLoaiItem(LoaiMatHang.THUOC);
        thuoc.setDonViCoBan("Viên");
        thuoc.setGiaBanMacDinh(new BigDecimal("1000"));
        thuoc.setHoatDong(true);
        cacDichVu.inventoryRepository().saveMatHang(thuoc);

        AdminPatientItem benhNhan = createTestPatient();
        ChiDinhVatTuYTeBieuMau bangDieuKhienChiDinh = new ChiDinhVatTuYTeBieuMau(() -> {}, cacDichVu);
        bangDieuKhienChiDinh.setSuppressDialogs(true);
        bangDieuKhienChiDinh.setVisitContext(105, 2, 1);
        bangDieuKhienChiDinh.setPatient(benhNhan);

        assertEquals(1, bangDieuKhienChiDinh.getAllSupplies().size());
        assertEquals("VT001", bangDieuKhienChiDinh.getAllSupplies().get(0).code());
        assertFalse(bangDieuKhienChiDinh.getTxtStore().getText().equals("Cái"), "Ô Tên kho không được hiển thị nhầm đơn vị Cái");

        bangDieuKhienChiDinh.getTxtQty().setText("3");
        bangDieuKhienChiDinh.confirmKhamBenhChiDinhVatTuNhap(bangDieuKhienChiDinh.getAllSupplies().get(0), new BigDecimal("3"));

        assertEquals(1, bangDieuKhienChiDinh.getDraftSupplyItems().size());
        assertEquals("2,205", bangDieuKhienChiDinh.getLblTotalCostVal().getText());

        PhanQuyenNguCanh auth = new PhanQuyenNguCanh(2, 1, "DOCTOR", 1, 1, UUID.randomUUID());
        PrescribeThuocCommand cmd = bangDieuKhienChiDinh.buildPrescribeCommand(auth);

        assertNotNull(bangDieuKhienChiDinh.getBtnClose());
        assertEquals(" Đóng", bangDieuKhienChiDinh.getBtnClose().getText());
        assertEquals(105, cmd.idLuotKham());
        assertEquals(4, cmd.idKho());
        assertTrue(cmd.ghiChu().startsWith("[VAT_TU]"));
        assertEquals(1, cmd.cacMatHang().size());
        assertEquals(16, cmd.cacMatHang().get(0).idMatHang());
        assertEquals(0, cmd.cacMatHang().get(0).soLuongKe().compareTo(new BigDecimal("3")));

        AtomicBoolean daDong = new AtomicBoolean(false);
        ChiDinhVatTuYTeBieuMau bangDieuKhienDongChiDinh = new ChiDinhVatTuYTeBieuMau(() -> daDong.set(true), cacDichVu);
        bangDieuKhienDongChiDinh.setSuppressDialogs(true);
        bangDieuKhienDongChiDinh.getBtnClose().doClick();
        assertTrue(daDong.get(), "Bấm Đóng phải quay lại màn hình Khám Bệnh mà không cần lưu");
    }

    @Test
    @DisplayName("Đấu nối callback nội bộ giữa ChiDinhVatTuYTeBieuMau và KhamBenhVatTuThe")
    void testSuppliesWiringEndToEndFallback() {
        AdminPatientItem benhNhan = createTestPatient();
        KhamBenhVatTuThe bangDieuKhienThe = new KhamBenhVatTuThe(benhNhan);
        bangDieuKhienThe.setSuppressDialogs(true);

        ChiDinhVatTuYTeBieuMau bangDieuKhienChiDinh = new ChiDinhVatTuYTeBieuMau();
        bangDieuKhienChiDinh.setSuppressDialogs(true);
        bangDieuKhienChiDinh.setPatient(benhNhan);
        bangDieuKhienChiDinh.loadSupplyCatalogItems(List.of(
                new ChiDinhVatTuYTeBieuMau.SupplyCatalogItem(
                        16, "VT001", "Bơm tiêm sử dụng một lần 5ml", "Cái", "Vật tư tiêu hao",
                        4, "Kho Vật Tư Y Tế", new BigDecimal("1000"), new BigDecimal("735"))));
        bangDieuKhienChiDinh.setOnSuppliesSavedCallback(bangDieuKhienThe::setSupplies);

        bangDieuKhienChiDinh.confirmKhamBenhChiDinhVatTuNhap(bangDieuKhienChiDinh.getAllSupplies().get(0), new BigDecimal("2"));
        bangDieuKhienChiDinh.executeSave();

        assertFalse(bangDieuKhienThe.isCancelled());
        DefaultTableModel moHinhThe = bangDieuKhienThe.getTableModel();
        assertEquals("VT001", moHinhThe.getValueAt(0, 1));
        assertTrue(moHinhThe.getValueAt(0, 2).toString().contains("Bơm tiêm sử dụng một lần 5ml"));
        assertEquals("2", moHinhThe.getValueAt(0, 4));
    }

    @Test
    @DisplayName("ReopenMedicalRecordPanel: Kiểm tra xác thực lý do và kích hoạt mở bệnh án")
    void testReopenMedicalRecordPanelFlow() {
        AdminPatientItem benhNhan = createTestPatient();
        AtomicReference<ReopenRecordRequest> yeuCauThamChieu = new AtomicReference<>();
        AtomicBoolean daDongThamChieu = new AtomicBoolean(false);

        MoLaiBenhAnBieuMau bangDieuKhienMoLai = new MoLaiBenhAnBieuMau(
                benhNhan,
                yeuCauThamChieu::set,
                () -> daDongThamChieu.set(true)
        );
        bangDieuKhienMoLai.setSuppressDialogs(true);

        bangDieuKhienMoLai.getTxtReason().setText("");
        bangDieuKhienMoLai.executeSave();
        assertNull(yeuCauThamChieu.get(), "Không được kích hoạt callback khi lý do trống");
        assertFalse(daDongThamChieu.get());

        bangDieuKhienMoLai.getTxtReason().setText("Bác sĩ yêu cầu bổ sung kết quả xét nghiệm");
        bangDieuKhienMoLai.executeSave();

        assertNotNull(yeuCauThamChieu.get(), "Callback phải nhận được request");
        assertEquals("22001122", yeuCauThamChieu.get().maBenhNhanThanhVien);
        assertEquals("NGUYỄN VĂN AN", yeuCauThamChieu.get().tenBenhNhanThanhVien);
        assertEquals("Bác sĩ yêu cầu bổ sung kết quả xét nghiệm", yeuCauThamChieu.get().lyDoThanhVien);
        assertTrue(daDongThamChieu.get(), "Hộp thoại phải được đóng lại sau khi lưu thành công");
    }
}
