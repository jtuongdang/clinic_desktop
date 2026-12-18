package vn.clinicmanagement.desktop.modules.pharmacy;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.inventory.ports.NhaThuocBaoCaoReadPort;
import vn.clinicmanagement.application.inventory.ports.NhaThuocBaoCaoReadPort.BaoCaoKetQua;
import vn.clinicmanagement.application.inventory.ports.NhaThuocBaoCaoReadPort.LoaiBaoCao;
import vn.clinicmanagement.application.inventory.ports.NhaThuocBaoCaoReadPort.XuatNhapTonOptions;
import vn.clinicmanagement.application.inventory.ports.NhaThuocBaoCaoReadPort.XuatNhapTonPrintData;
import vn.clinicmanagement.application.inventory.ports.NhaThuocBaoCaoReadPort.XuatNhapTonPrintRow;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.desktop.core.session.PhienThuNganKiemThu;
import vn.clinicmanagement.desktop.modules.pharmacy.baocao.BaoCaoKhoThuocKhung;
import vn.clinicmanagement.desktop.modules.pharmacy.baocao.NhaThuocBaoCaoMenu;
import vn.clinicmanagement.desktop.modules.pharmacy.baocao.TuyChonBaoCaoXuatNhapTonThuocBieuMau;

import javax.swing.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class NhaThuocBaoCaoMenuTest {
    static {
        System.setProperty("java.awt.headless", "true");
    }

    @AfterEach
    void logout() {
        NguoiDungPhien.getInstance().clearSession();
    }

    @Test
    void menuMatchesReferenceAndDispatchesAllThirteenReports() {
        var daChon = new AtomicReference<LoaiBaoCao>();
        var trinhDon = new NhaThuocBaoCaoMenu(daChon::set);

        // 2 group headers ("Phiếu", "Báo Cáo") + 13 report items = 15 components
        assertEquals(15, trinhDon.getComponentCount());
        assertEquals("Phiếu", ((JLabel) trinhDon.getComponent(0)).getText());
        assertEquals("Báo Cáo", ((JLabel) trinhDon.getComponent(1)).getText());

        String[] mongDoiCacTieuDe = {
                "Báo Cáo Xuất Nhập Tồn",
                "Báo Cáo Doanh Thu Nhà Thuốc",
                "Báo Cáo Lợi Nhuận Nhà Thuốc",
                "Phiếu Hoàn Trả Thuốc",
                "Báo Cáo Nhập Trả Lẻ",
                "Báo Cáo Phiếu Nhập Nhà Cung Cấp",
                "Báo Cáo Thuốc Nhập Nhà Cung Cấp",
                "Báo Cáo Kiểm Nhập Thuốc Vật Tư (Ncc)",
                "Biên Bản Kiểm Nhập Thuốc Từ Nhà Cung Cấp",
                "Báo Cáo Xuất Thuốc Theo Phiếu",
                "Báo Cáo Mua Hàng Nhập Kho",
                "Báo Cáo Xuất Bán Hàng",
                "Báo Cáo Thu Hồi Khả Dụng"
        };

        for (int i = 0; i < mongDoiCacTieuDe.length; i++) {
            var phanTu = (JMenuItem) trinhDon.getComponent(i + 2);
            assertEquals(mongDoiCacTieuDe[i], phanTu.getText());
            phanTu.doClick();
            assertEquals(LoaiBaoCao.values()[i], daChon.get());
        }
    }

    @Test
    void pharmacyScreenLoadsReportViaPort() throws Exception {
        PhienThuNganKiemThu.login("PHARMACIST");
        NhaThuocBaoCaoReadPort congGiaLap = (type, facilityId, warehouseId, from, to) -> {
            assertEquals(1, facilityId);
            return new BaoCaoKetQua(
                    type.title(),
                    List.of("Mã thuốc", "Tên thuốc", "Tổng tiền"),
                    List.of(List.of("TH01", "Paracetamol", new BigDecimal("125000"))),
                    "Số dòng: 1   |   Tổng: 125,000"
            );
        };

        KhoNhaThuocManHinh[] manHinh = new KhoNhaThuocManHinh[1];
        SwingUtilities.invokeAndWait(() ->
                manHinh[0] = new KhoNhaThuocManHinh(NhaThuocCompositionRoot.createDefault(), null, congGiaLap));

        BaoCaoKhoThuocKhung[] bangDieuKhienHopThoai = new BaoCaoKhoThuocKhung[1];
        SwingUtilities.invokeAndWait(() ->
                bangDieuKhienHopThoai[0] = manHinh[0].createReportPanel(LoaiBaoCao.XUAT_NHAP_TON));

        for (int i = 0; i < 100; i++) {
            Thread.sleep(20);
            int[] cacDong = {0};
            SwingUtilities.invokeAndWait(() -> cacDong[0] = bangDieuKhienHopThoai[0].getTable().getRowCount());
            if (cacDong[0] == 1) {
                break;
            }
        }

        SwingUtilities.invokeAndWait(() -> {
            assertEquals(1, bangDieuKhienHopThoai[0].getTable().getRowCount());
            assertEquals("TH01", bangDieuKhienHopThoai[0].getTable().getValueAt(0, 0));
            assertEquals("Số dòng: 1   |   Tổng: 125,000", bangDieuKhienHopThoai[0].getLblSummary().getText());
        });
    }

    @Test
    void xuatNhapTonOptionsDialogDispatchesSelectedOptionsToPort() throws Exception {
        PhienThuNganKiemThu.login("PHARMACIST");
        var tuyChonDaGiu = new AtomicReference<XuatNhapTonOptions>();
        NhaThuocBaoCaoReadPort congGiaLap = new NhaThuocBaoCaoReadPort() {
            @Override
            public BaoCaoKetQua getReport(LoaiBaoCao type, int facilityId, Integer warehouseId, java.time.LocalDateTime from, java.time.LocalDateTime to) {
                return new BaoCaoKetQua(type.title(), List.of("A"), List.of(), "");
            }

            @Override
            public XuatNhapTonPrintData getXuatNhapTonPrintData(int facilityId, Integer warehouseId, java.time.LocalDateTime from, java.time.LocalDateTime to, XuatNhapTonOptions options) {
                tuyChonDaGiu.set(options);
                return new XuatNhapTonPrintData(
                        "Nhà thuốc test",
                        List.of(new XuatNhapTonPrintRow(
                                "(Không nhóm dữ liệu)", "TH02", "Thuốc test", "50mg", "", "Viên", "01-09-2023",
                                new BigDecimal("5000"), new BigDecimal("5000"),
                                BigDecimal.ZERO, BigDecimal.ZERO,
                                new BigDecimal("80"), new BigDecimal("400000"),
                                BigDecimal.ZERO, BigDecimal.ZERO,
                                new BigDecimal("80"), new BigDecimal("400000")
                        ))
                );
            }
        };

        KhoNhaThuocManHinh[] manHinh = new KhoNhaThuocManHinh[1];
        SwingUtilities.invokeAndWait(() ->
                manHinh[0] = new KhoNhaThuocManHinh(NhaThuocCompositionRoot.createDefault(), null, congGiaLap));

        var daTaiInDuLieu = new AtomicReference<XuatNhapTonPrintData>();
        SwingUtilities.invokeAndWait(() -> {
            TuyChonBaoCaoXuatNhapTonThuocBieuMau bangDieuKhienCacTuyChon = manHinh[0].createXuatNhapTonOptionsPanel((from, to, options) ->
                    daTaiInDuLieu.set(congGiaLap.getXuatNhapTonPrintData(1, null, from, to, options)));
            bangDieuKhienCacTuyChon.getRadWarehouse().setSelected(true);
            bangDieuKhienCacTuyChon.getChkIncludeLocked().setSelected(true);
            bangDieuKhienCacTuyChon.getCboPrintMode().setSelectedIndex(2); // STOCK_GT_ZERO
            bangDieuKhienCacTuyChon.getBtnOk().doClick();
        });

        for (int i = 0; i < 100; i++) {
            Thread.sleep(20);
            if (tuyChonDaGiu.get() != null) break;
        }
        assertNotNull(tuyChonDaGiu.get());
        assertNotNull(daTaiInDuLieu.get());
        assertEquals("Nhà thuốc test", daTaiInDuLieu.get().tenKho());
        assertEquals(1, daTaiInDuLieu.get().cacDong().size());
        assertEquals("WAREHOUSE", tuyChonDaGiu.get().nhomTheo());
        assertTrue(tuyChonDaGiu.get().baoGomMatHangDaKhoa());
        assertEquals("STOCK_GT_ZERO", tuyChonDaGiu.get().boLocIn());
    }
}
