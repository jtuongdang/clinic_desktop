package vn.clinicmanagement.desktop.modules.examination;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocBaoCaoRepository;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.desktop.core.session.PhienThuNganKiemThu;
import vn.clinicmanagement.desktop.modules.examination.components.dialogs.ChiDinhThucPhamChucNangBieuMau;

import javax.swing.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.extension.ExtendWith(vn.clinicmanagement.desktop.core.authorization.PhanQuyenGiaoDienExtension.class)
class ThucPhamChucNangKetNoiTest {
    static {
        System.setProperty("java.awt.headless", "true");
    }

    @AfterEach
    void logout() {
        NguoiDungPhien.getInstance().clearSession();
    }

    @Test
    void loadsFunctionalFoodCatalogAndReportViaPort() throws Exception {
        PhienThuNganKiemThu.login("DOCTOR");
        INhaThuocBaoCaoRepository congGiaLap = new INhaThuocBaoCaoRepository() {
            @Override
            public BaoCaoKetQua getBaoCaoNhaThuoc(LoaiBaoCao type, int facilityId, Integer warehouseId, LocalDateTime from, LocalDateTime to) {
                return new BaoCaoKetQua(type.title(), List.of(), List.of(), "");
            }

            @Override
            public List<FunctionalFoodItem> getDanhSachThucPhamChucNang(int facilityId) {
                assertEquals(1, facilityId);
                return List.of(
                        new FunctionalFoodItem(901, "TPCN001", "Viên uống Bổ Mắt Lutein Gold", "Hộp", "Hộp 30 viên",
                                new BigDecimal("180000"), new BigDecimal("200")),
                        new FunctionalFoodItem(902, "TPCN002", "Hoạt Huyết Dưỡng Não Ginkgo Biloba", "Hộp", "Hộp 60 viên",
                                new BigDecimal("150000"), new BigDecimal("200"))
                );
            }
        };

        KhamBenhManHinh[] manHinh = new KhamBenhManHinh[1];
        ChiDinhThucPhamChucNangBieuMau[] bangDieuKhien = new ChiDinhThucPhamChucNangBieuMau[1];
        SwingUtilities.invokeAndWait(() -> {
            manHinh[0] = new KhamBenhManHinh(KhamBenhCompositionRoot.createDefault());
            manHinh[0].setTpcnReportPort(congGiaLap);
            bangDieuKhien[0] = manHinh[0].createFunctionalFoodPanel();
        });

        for (int i = 0; i < 100; i++) {
            Thread.sleep(20);
            int[] soLuong = {0};
            SwingUtilities.invokeAndWait(() -> soLuong[0] = bangDieuKhien[0].getCboItems().getItemCount());
            if (soLuong[0] == 2) break;
        }

        SwingUtilities.invokeAndWait(() -> {
            assertEquals(2, bangDieuKhien[0].getCboItems().getItemCount());
            assertEquals("TPCN001", bangDieuKhien[0].getCboItems().getItemAt(0).ma());
        });
    }
}
