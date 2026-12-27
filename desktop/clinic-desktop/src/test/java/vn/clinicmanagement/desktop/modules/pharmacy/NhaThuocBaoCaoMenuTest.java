package vn.clinicmanagement.desktop.modules.pharmacy;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocBaoCaoRepository;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocBaoCaoRepository.BaoCaoKetQua;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocBaoCaoRepository.LoaiBaoCao;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocBaoCaoRepository.XuatNhapTonOptions;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocBaoCaoRepository.XuatNhapTonPrintData;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocBaoCaoRepository.XuatNhapTonPrintRow;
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

@org.junit.jupiter.api.extension.ExtendWith(vn.clinicmanagement.desktop.core.authorization.PhanQuyenGiaoDienExtension.class)
class NhaThuocBaoCaoMenuTest {
    static {
        System.setProperty("java.awt.headless", "true");
    }

    @AfterEach
    void logout() {
        NguoiDungPhien.getInstance().clearSession();
    }

    @Test
    void menuShowsSevenReportGroupsAndDispatchesEachGroup() {
        var selected = new AtomicReference<LoaiBaoCao>();
        var menu = new NhaThuocBaoCaoMenu(selected::set);
        assertEquals(8, menu.getComponentCount());
        assertEquals("Báo Cáo", ((JLabel)menu.getComponent(0)).getText());
        var groups = LoaiBaoCao.cacNhomChinh();
        for (int i=0;i<groups.size();i++) {
            var item=(JMenuItem)menu.getComponent(i+1);
            assertEquals(groups.get(i).title(),item.getText());
            item.doClick();
            assertEquals(groups.get(i),selected.get());
        }
    }

    @Test
    void allReportGroupsShareTheOptionsFormWithRelevantControls() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            for (var group : LoaiBaoCao.cacNhomChinh()) {
                var result=new AtomicReference<XuatNhapTonOptions>();
                var form=new TuyChonBaoCaoXuatNhapTonThuocBieuMau(null,
                        java.time.LocalDate.of(2026,12,1).atStartOfDay(), java.time.LocalDate.of(2026,12,19).atTime(23,59),
                        group,(from,to,options)->result.set(options));
                assertEquals(group==LoaiBaoCao.XUAT_NHAP_TON,form.getCboPrintMode().isEnabled());
                form.getRadWarehouse().setSelected(true);
                form.getBtnOk().doClick();
                assertNotNull(result.get());
                assertEquals("WAREHOUSE",result.get().nhomTheo());
            }
        });
    }

    @Test
    void selectedWarehousesCannotExpandReportPermissions() {
        PhienThuNganKiemThu.login("PHARMACIST");
        var calls=new java.util.concurrent.atomic.AtomicInteger();
        INhaThuocBaoCaoRepository repo=(type,facility,warehouse,from,to)->{
            calls.incrementAndGet();
            return new BaoCaoKetQua(type.title(),List.of("Montant"),List.of(),"");
        };
        var handler=vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(
                new vn.clinicmanagement.application.inventory.handler.BaoCaoNhaThuocHandler(repo));
        var from=java.time.LocalDate.of(2026,12,1).atStartOfDay();
        var forbidden=new XuatNhapTonOptions("NONE","",false,false,false,"ALL",false,null,List.of(1,2),"","","");
        assertThrows(SecurityException.class,()->handler.getDuLieuInBaoCaoNhaThuoc(LoaiBaoCao.PHIEU_NHAP_NCC,1,null,from,from.plusDays(1),forbidden));
        assertEquals(0,calls.get());
        assertThrows(SecurityException.class,()->handler.getBaoCaoNhaThuoc(LoaiBaoCao.DOANH_THU_NHA_THUOC,1,1,from,from.plusDays(1)));
    }

    @Test
    void pharmacyScreenLoadsReportViaPort() throws Exception {
        PhienThuNganKiemThu.login("PHARMACIST");
        INhaThuocBaoCaoRepository congGiaLap = (type, facilityId, warehouseId, from, to) -> {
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
        INhaThuocBaoCaoRepository congGiaLap = new INhaThuocBaoCaoRepository() {
            @Override
            public BaoCaoKetQua getBaoCaoNhaThuoc(LoaiBaoCao type, int facilityId, Integer warehouseId, java.time.LocalDateTime from, java.time.LocalDateTime to) {
                return new BaoCaoKetQua(type.title(), List.of("A"), List.of(), "");
            }

            @Override
            public XuatNhapTonPrintData getDuLieuInBaoCaoXuatNhapTon(int facilityId, Integer warehouseId, java.time.LocalDateTime from, java.time.LocalDateTime to, XuatNhapTonOptions options) {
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
                    daTaiInDuLieu.set(congGiaLap.getDuLieuInBaoCaoXuatNhapTon(1, null, from, to, options)));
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
