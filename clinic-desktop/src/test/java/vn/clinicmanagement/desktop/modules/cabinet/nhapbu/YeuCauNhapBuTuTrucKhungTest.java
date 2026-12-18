package vn.clinicmanagement.desktop.modules.cabinet.nhapbu;
import vn.clinicmanagement.desktop.modules.cabinet.components.TuTrucThanhCongCu;

import org.junit.jupiter.api.*;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.cabinet.TuTrucConnection;
import vn.clinicmanagement.application.cabinet.TuTrucConnection.*;
import vn.clinicmanagement.application.inventory.ports.NhaThuocDanhSachReadConnection.Bang;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.desktop.core.session.*;
import vn.clinicmanagement.desktop.modules.dashboard.BangDieuKhienDieuHuongChinhSach;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;
import static org.junit.jupiter.api.Assertions.*;


import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;

class YeuCauNhapBuTuTrucKhungTest {
    static { System.setProperty("java.awt.headless", "true"); }
    @BeforeEach void login(){PhienThuNganKiemThu.login("PHARMACIST");}
    @AfterEach void logout(){NguoiDungPhien.getInstance().clearSession();}
    static class Read implements TuTrucConnection {
        List<Kho> cacTuTrucThanhVien=List.of(new Kho(3,"Hóa chất khoa sinh hóa"));
        List<Phieu> cacPhieuThanhVien=List.of(ticket("000587","Nhập bù","DA_NHAN_HANG"));
        volatile int daLuuThanhVien;
        public List<Kho> getCabinets(int f){assertEquals(1,f);return cacTuTrucThanhVien;}
        public List<Kho> getSupplyWarehouses(int f){assertEquals(1,f);return List.of(new Kho(1,"Kho vật tư tổng"));}
        public List<Phieu> getTickets(int f,int k,LocalDateTime from,LocalDateTime until){assertEquals(1,f);assertEquals(3,k);assertTrue(from.isBefore(until));return cacPhieuThanhVien;}
        public List<Lo> getStock(int f,int k){assertEquals(1,f);return List.of(new Lo(12,121,"VT001","Ống nghiệm","Cái","LOT01",LocalDate.now().plusYears(1),BigDecimal.TEN,"VAT_TU"));}
        public Bang getDetails(int f,int k,Phieu p){return new Bang(List.of("Tên vật tư","Số lượng"),List.of(List.of("Ống nghiệm",1)));}
        public KetQua<String> requestReplenishment(YeuCau request){assertEquals(3,request.idTuTruc());assertEquals(1,request.idKhoNguon());assertEquals(121,request.cacDong().get(0).idMatHang());assertEquals(1,request.nguCanh().idCoSo());daLuuThanhVien++;return KetQua.success("NB-TEST");}
    }
    static Phieu ticket(String code,String type,String status){return new Phieu(587,"XUAT_KHO",status,LocalDate.of(2021,9,14).atTime(9,56),LocalDate.of(2021,9,14).atStartOfDay(),code,"",type,"","Khoa Hóa Sinh","Hóa chất khoa sinh hóa");}
    @Test void replenishmentValidatesQuantityBeforeSendingAndPassesSourceBatchAndSession()throws Exception{
        Read duLieu=new Read();YeuCauNhapBuTuTrucKhung[] boChinhSua={null};
        SwingUtilities.invokeAndWait(()->boChinhSua[0]=new YeuCauNhapBuTuTrucKhung(duLieu,new Kho(3,"Tủ trực"),()->{}));await(()->boChinhSua[0].moHinhThanhVien.getRowCount()==1);
        SwingUtilities.invokeAndWait(()->{var e=boChinhSua[0];e.moHinhThanhVien.setValueAt("11",0,7);e.luuThanhVien.doClick();assertEquals(0,duLieu.daLuuThanhVien);assertTrue(e.thongBaoThanhVien.getText().contains("tồn kho cấp"));
            e.moHinhThanhVien.setValueAt("2",0,7);e.luuThanhVien.doClick();assertFalse(e.luuThanhVien.isEnabled());});await(()->duLieu.daLuuThanhVien==1);
    }

    @Test
    void replenishmentPrefersCentralStockAndFiltersSuppliesWithoutLosingDraftQuantities() throws Exception {
        var hanDung = LocalDate.now().plusYears(1);
        var submitted = new java.util.concurrent.atomic.AtomicReference<YeuCau>();
        var duLieu = new Read() {
            @Override public List<Kho> getSupplyWarehouses(int facility) {
                return List.of(new Kho(2, "Kho Thuốc Ngoại Trú", "KHO_LE"), new Kho(1, "Kho Tổng", "KHO_TONG"));
            }
            @Override public List<Lo> getStock(int facility, int warehouse) {
                if (warehouse != 1) return List.of();
                return List.of(
                        new Lo(1, 101, "HC001", "Hóa chất huyết học", "Test", "L1", hanDung, BigDecimal.TEN, "VAT_TU"),
                        new Lo(2, 102, "REAGENT", "Hóa chất", "ml", "L2", hanDung, BigDecimal.TEN, "HOA_CHAT"),
                        new Lo(3, 103, "VT001", "Ống nghiệm", "Cái", "L3", hanDung, BigDecimal.TEN, "VAT_TU"),
                        new Lo(4, 104, "THUOC001", "Thuốc", "Viên", "L4", hanDung, BigDecimal.TEN, "THUOC"));
            }
            @Override public KetQua<String> requestReplenishment(YeuCau request) {
                submitted.set(request);
                return KetQua.success("NB-TEST");
            }
        };
        var boChinhSua = new YeuCauNhapBuTuTrucKhung[1];
        SwingUtilities.invokeAndWait(() -> boChinhSua[0] = new YeuCauNhapBuTuTrucKhung(duLieu, new Kho(3, "Tủ CLS"), () -> {}));
        await(() -> boChinhSua[0].bangThanhVien.getRowCount() == 3);
        SwingUtilities.invokeAndWait(() -> {
            var bieuMau = boChinhSua[0];
            assertEquals("Kho Tổng", bieuMau.nguonThanhVien.getSelectedItem().toString());
            bieuMau.cacHoaChatThanhVien.doClick();
            assertEquals(2, bieuMau.bangThanhVien.getRowCount());
            assertEquals("HC001", bieuMau.bangThanhVien.getValueAt(0, 0));
            assertEquals("REAGENT", bieuMau.bangThanhVien.getValueAt(1, 0));
            bieuMau.bangThanhVien.setValueAt("2", 0, 7);
            bieuMau.vatTuThanhVien2.doClick();
            assertEquals(1, bieuMau.bangThanhVien.getRowCount());
            assertEquals("VT001", bieuMau.bangThanhVien.getValueAt(0, 0));
            bieuMau.bangThanhVien.setValueAt("3", 0, 7);
            bieuMau.cacPhanTuTatCaThanhVien.doClick();
            assertEquals("2", bieuMau.bangThanhVien.getValueAt(0, 7));
            assertEquals("3", bieuMau.bangThanhVien.getValueAt(2, 7));
            bieuMau.luuThanhVien.doClick();
        });
        await(() -> submitted.get() != null);
        assertEquals(List.of(101, 103), submitted.get().cacDong().stream().map(DongYeuCau::idMatHang).toList());
        SwingUtilities.invokeAndWait(boChinhSua[0]::dispose);
    }
    static void await(BooleanSupplier check)throws Exception{for(int i=0;i<150;i++){Thread.sleep(20);boolean[] sanSang={false};SwingUtilities.invokeAndWait(()->sanSang[0]=check.getAsBoolean());if(sanSang[0])return;}fail("Background load did not complete");}
}
