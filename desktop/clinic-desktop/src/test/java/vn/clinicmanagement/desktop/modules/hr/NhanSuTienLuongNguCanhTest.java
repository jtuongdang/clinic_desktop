package vn.clinicmanagement.desktop.modules.hr;

import vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktopFixture;

import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;

import vn.clinicmanagement.application.payroll.dto.KyLuongChotKiemTra;
import vn.clinicmanagement.application.payroll.period.GhiKyLuongHandler;
import vn.clinicmanagement.application.payroll.interfaces.IQuanLyKyLuongRepository;

import org.junit.jupiter.api.*;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.common.*;
import vn.clinicmanagement.application.hr.interfaces.INhanSuRepository;
import vn.clinicmanagement.application.hr.interfaces.INhanSuLuongRepository.*;
import vn.clinicmanagement.desktop.core.session.*;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.desktop.modules.hr.components.KyLuongVaBangLuongKhung;
import vn.clinicmanagement.domain.identity.*;
import vn.clinicmanagement.domain.repositories.*;
import javax.swing.*;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.function.BooleanSupplier;
import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.extension.ExtendWith(vn.clinicmanagement.desktop.core.authorization.PhanQuyenGiaoDienExtension.class)
class NhanSuTienLuongNguCanhTest {
    private final Map<Integer,Boolean> daDongThanhVien=new ConcurrentHashMap<>();
    private final AtomicReference<YearMonth> daTinhThanhVien=new AtomicReference<>();
    private final AtomicInteger daDoiKy=new AtomicInteger();
    private final AtomicReference<String> trangThaiThanhVien2=new AtomicReference<>();
    private final AtomicBoolean choPhepGhi=new AtomicBoolean(true);
    private JComboBox<PayrollPeriodOption> hopChon;
    private KyLuongVaBangLuongKhung bangDieuKhienThanhVien;
    private INhanSuRepository docThanhVien;
    private volatile CountDownLatch khoiCu, cuDaNhap, dongDaNhap, giaiPhongDong;
    private final AtomicBoolean conThieuCacNhanVien = new AtomicBoolean();

    @BeforeEach void setUp() throws Exception {
        PhienThuNganKiemThu.login("ADMIN");daDongThanhVien.put(12,false);daDongThanhVien.put(10,false);
        docThanhVien=proxy(INhanSuRepository.class,(name,args)-> switch(name) {
            case "hasQuyenTrenChucNang" -> "IN".equals(args[2]) || choPhepGhi.get();
            case "getTongHopCacKyLuong" -> List.of(summary(12),summary(10));
            case "getBangLuongTheoKy" -> {
                int id=(int)args[0];
                if(id==10 && khoiCu!=null){cuDaNhap.countDown();khoiCu.await(3,TimeUnit.SECONDS);}
                yield List.of(row(id));
            }
            default -> throw new UnsupportedOperationException(name);
        });
        NhanVien nhanVien=new NhanVien();nhanVien.setId(1);
        VaiTro vaiTro=new VaiTro();vaiTro.setId(1);vaiTro.setTenVaiTro("ADMIN");
        INhanVienRepository cacNhanVien=proxy(INhanVienRepository.class,(name,args)->switch(name){
            case "findTheoId" -> Optional.of(nhanVien);
            case "getVaiTroDaPhanCong" -> List.of(vaiTro);
            case "getPhamViLamViecDaPhanCong" -> List.of(new NhanVienWorkPhamVi(1,"Cơ sở",1,"Khoa"));
            default -> throw new UnsupportedOperationException(name);
        });
        var phanQuyen=PhanQuyenDesktopFixture.dichVu();
        IQuanLyKyLuongRepository khoLuuTru=new IQuanLyKyLuongRepository(){
            public KetQua<Integer> createKyLuong(YearMonth month,int actor){return KetQua.failure("PAYROLL_PERIOD_EXISTS","Đã tồn tại");}
            public KetQua<Integer> calculateKyLuong(YearMonth month,int actor){daTinhThanhVien.set(month);return KetQua.success(month.getMonthValue());}
            public KetQua<KyLuongChotKiemTra> checkDieuKienChotLuong(int id){
                if(dongDaNhap!=null){dongDaNhap.countDown();try{giaiPhongDong.await(3,TimeUnit.SECONDS);}catch(InterruptedException ex){throw new RuntimeException(ex);}}
                return KetQua.success(new KyLuongChotKiemTra(id,"Kỳ "+id,LocalDate.of(2026,id,1),LocalDate.of(2026,id,1).withDayOfMonth(28),1,conThieuCacNhanVien.get()?2:1,
                    conThieuCacNhanVien.get()?List.of(new KyLuongChotKiemTra.MissingEmployee(2,"NV2","Nhân viên thiếu")):List.of(),BigDecimal.TEN,"token:"+id));
            }
            public KetQua<Integer> closeKyLuongDaXacNhan(int id,String token,int actor){assertEquals("token:"+id,token);return updateTrangThaiKhoaKyLuong(id,true,actor);}
            public KetQua<Integer> updateTrangThaiKhoaKyLuong(int id,boolean value,int actor){daDoiKy.set(id);daDongThanhVien.put(id,value);return KetQua.success(id);}
            public KetQua<Integer> adjustDongLuong(int id,BigDecimal a,BigDecimal c,BigDecimal d,int actor){return KetQua.success(id);}
        };
        var boXuLy=new GhiKyLuongHandler(khoLuuTru,phanQuyen,proxy(IKiemToanWriteRepository.class,(name,args)->null),
                new ITransactionBoundary(){public <T> KetQua<T> inTransaction(java.util.function.Supplier<KetQua<T>> op){return op.get();}});
        SwingUtilities.invokeAndWait(()->{hopChon=new JComboBox<>();bangDieuKhienThanhVien=new KyLuongVaBangLuongKhung(docThanhVien,boXuLy,hopChon,trangThaiThanhVien2::set,null,null,null);bangDieuKhienThanhVien.loadNhanSuKyLuongDanhSachKyLuong("");});
        ready(()->bangDieuKhienThanhVien.getTblPayrollPeriods().getRowCount()==2 && bangDieuKhienThanhVien.getTblPayroll().getRowCount()==1);
    }
    @AfterEach void logout(){if(khoiCu!=null)khoiCu.countDown();if(giaiPhongDong!=null)giaiPhongDong.countDown();NguoiDungPhien.getInstance().clearSession();}
    private PayrollPeriodSummary summary(int id){var ngay=LocalDate.of(2026,id,1);return new PayrollPeriodSummary(id,"Kỳ "+id+"/2026",id,2026,ngay,ngay.withDayOfMonth(ngay.lengthOfMonth()),daDongThanhVien.get(id),1,BigDecimal.TEN);}
    private PayrollRow row(int id){return new PayrollRow(id,"NV"+id,"Nhân viên "+id,"Bác sĩ",BigDecimal.TEN,BigDecimal.ONE,BigDecimal.ZERO,BigDecimal.ZERO,BigDecimal.ZERO,BigDecimal.TEN,false,false);}
    private Set<String> menu(){Set<String> cacTen=new LinkedHashSet<>();for(var c:bangDieuKhienThanhVien.buildPayrollMenu(true).getComponents())if(c instanceof JMenuItem i)cacTen.add(i.getText());return cacTen;}
    private void chooseOctober() throws Exception{SwingUtilities.invokeAndWait(()->bangDieuKhienThanhVien.getTblPayrollPeriods().setRowSelectionInterval(1,1));ready(()->bangDieuKhienThanhVien.getTblPayroll().getRowCount()==1 && "NV10".equals(bangDieuKhienThanhVien.getTblPayroll().getValueAt(0,1)));}
    private void ready(BooleanSupplier condition)throws Exception{for(int i=0;i<150;i++){AtomicBoolean ok=new AtomicBoolean();SwingUtilities.invokeAndWait(()->ok.set(condition.getAsBoolean()));if(ok.get())return;Thread.sleep(20);}fail("Timed out waiting for payroll context");}

    @Test void tableAndComboShareSelectionAndOverviewHidesEmployeeActions()throws Exception{
        chooseOctober();SwingUtilities.invokeAndWait(()->{
            assertEquals(10,bangDieuKhienThanhVien.resolveTargetPeriod().id());assertEquals(10,((PayrollPeriodOption)hopChon.getSelectedItem()).id());
            assertTrue(menu().contains("Tạo Kỳ Lương Mới"));assertFalse(menu().contains("Xem / In Phiếu Lương Cá Nhân"));
            assertFalse(menu().contains("Điều Chỉnh Lương Nhân Viên Đang Chọn"));assertFalse(menu().contains("Tính Lại Kỳ Đang Chọn"));
            hopChon.setSelectedIndex(0);assertEquals(0,bangDieuKhienThanhVien.getTblPayrollPeriods().getSelectedRow());assertEquals(12,bangDieuKhienThanhVien.resolveTargetPeriod().id());
        });
    }
    @Test void recalculationUsesSelectedPeriodAndRejectsAnUnrelatedMonth()throws Exception{
        chooseOctober();SwingUtilities.invokeAndWait(bangDieuKhienThanhVien::openNhanSuKyLuongChiTietKyDangChon);
        ready(()->bangDieuKhienThanhVien.getTblPayroll().getRowCount()==1);
        SwingUtilities.invokeAndWait(()->{bangDieuKhienThanhVien.calculateNhanSuKyLuongDangChon(12,2026);assertNull(daTinhThanhVien.get());bangDieuKhienThanhVien.recalculateNhanSuKyLuongDangChon();});
        ready(()->YearMonth.of(2026,10).equals(daTinhThanhVien.get()));
    }
    @Test void returningToOverviewOrChangingPeriodCannotReuseHiddenEmployeeSelection()throws Exception{
        chooseOctober();SwingUtilities.invokeAndWait(bangDieuKhienThanhVien::openNhanSuKyLuongChiTietKyDangChon);ready(()->bangDieuKhienThanhVien.getTblPayroll().getRowCount()==1);
        SwingUtilities.invokeAndWait(()->{bangDieuKhienThanhVien.getTblPayroll().setRowSelectionInterval(0,0);assertNotNull(bangDieuKhienThanhVien.selectedPayrollRow());bangDieuKhienThanhVien.hienThiNhanSuTongQuanKyLuong("");assertNull(bangDieuKhienThanhVien.selectedPayrollRow());assertFalse(menu().contains("Xem / In Phiếu Lương Cá Nhân"));hopChon.setSelectedIndex(0);assertNull(bangDieuKhienThanhVien.selectedPayrollRow());});
    }
    @Test void closingUsesSameSelectedPeriodAndShowsOnlyReopenAfterRefresh()throws Exception{
        chooseOctober();SwingUtilities.invokeAndWait(bangDieuKhienThanhVien::closeNhanSuKyLuongDangChon);ready(()->daDoiKy.get()==10 && bangDieuKhienThanhVien.resolveTargetPeriod().daChot());
        SwingUtilities.invokeAndWait(()->{assertTrue(menu().contains("Mở Khóa Kỳ Đang Chọn"));assertFalse(menu().contains("Chốt Kỳ Đang Chọn"));});
    }
    @Test void missingEmployeesBlockClosingAndExplainNextAction()throws Exception{
        conThieuCacNhanVien.set(true);SwingUtilities.invokeAndWait(bangDieuKhienThanhVien::closeNhanSuKyLuongDangChon);
        ready(()->trangThaiThanhVien2.get()!=null && trangThaiThanhVien2.get().contains("nhân viên chưa có dòng lương"));
        assertEquals(0,daDoiKy.get());assertTrue(trangThaiThanhVien2.get().contains("tính lại"));
    }
    @Test void changingPeriodWhileCheckingCannotCloseOldOrNewPeriod()throws Exception{
        chooseOctober();dongDaNhap=new CountDownLatch(1);giaiPhongDong=new CountDownLatch(1);
        SwingUtilities.invokeAndWait(bangDieuKhienThanhVien::closeNhanSuKyLuongDangChon);assertTrue(dongDaNhap.await(2,TimeUnit.SECONDS));
        SwingUtilities.invokeAndWait(()->hopChon.setSelectedIndex(0));giaiPhongDong.countDown();
        ready(()->bangDieuKhienThanhVien.buildPayrollMenu(true).getComponentCount()>0);
        assertEquals(0,daDoiKy.get());
    }
    @Test void menuHidesWritesWithoutPermissionAndWhenOutsidePayroll()throws Exception{
        SwingUtilities.invokeAndWait(()->{choPhepGhi.set(false);PhanQuyenDesktopFixture.datQuyen("ADMIN","NHAN_SU",vn.clinicmanagement.domain.common.enums.HanhDongQuyen.QUAN_LY_LUONG,false);PhanQuyenDesktopFixture.datQuyen("ADMIN","NHAN_SU",vn.clinicmanagement.domain.common.enums.HanhDongQuyen.CHOT_KY_LUONG,false);assertFalse(menu().contains("Tạo Kỳ Lương Mới"));assertFalse(menu().contains("Chốt Kỳ Đang Chọn"));assertTrue(menu().contains("In Bảng Lương Toàn Kỳ"));assertEquals(0,bangDieuKhienThanhVien.buildPayrollMenu(false).getComponentCount());});
    }
    @Test void oldPeriodResponseCannotReplaceNewSelection()throws Exception{
        cuDaNhap=new CountDownLatch(1);khoiCu=new CountDownLatch(1);
        SwingUtilities.invokeAndWait(()->hopChon.setSelectedIndex(1));assertTrue(cuDaNhap.await(2,TimeUnit.SECONDS));
        SwingUtilities.invokeAndWait(()->hopChon.setSelectedIndex(0));ready(()->bangDieuKhienThanhVien.getTblPayroll().getRowCount()==1 && "NV12".equals(bangDieuKhienThanhVien.getTblPayroll().getValueAt(0,1)));
        khoiCu.countDown();Thread.sleep(100);SwingUtilities.invokeAndWait(()->{assertEquals(12,bangDieuKhienThanhVien.resolveTargetPeriod().id());assertEquals("NV12",bangDieuKhienThanhVien.getTblPayroll().getValueAt(0,1));});
    }
    @Test void personalMenuContainsOnlyOwnPayslip()throws Exception{
        SwingUtilities.invokeAndWait(()->{PhienThuNganKiemThu.login("DOCTOR");var caNhanHopChon=new JComboBox<PayrollPeriodOption>();var caNhan=new KyLuongVaBangLuongKhung(docThanhVien,null,caNhanHopChon,null,null,null,null);caNhanHopChon.addItem(new PayrollPeriodOption(12,"Kỳ 12",12,2026,false));JPopupMenu m=caNhan.buildPayrollMenu(true);assertEquals(1,m.getComponentCount());assertEquals("Xem Phiếu Lương Của Tôi",((JMenuItem)m.getComponent(0)).getText());});
    }
    private interface Call {Object invoke(String name,Object[] args)throws Throwable;}
    @SuppressWarnings("unchecked") private <T> T proxy(Class<T> type,Call call){return (T)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{type},(p,m,a)->call.invoke(m.getName(),a));}
}
