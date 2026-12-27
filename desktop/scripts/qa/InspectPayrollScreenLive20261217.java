package vn.clinicmanagement.desktop.core.session;

import vn.clinicmanagement.infrastructure.persistence.hethong.HeThongRepository;
import vn.clinicmanagement.infrastructure.persistence.hethong.KiemToanRepository;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.nhansu.NhanSuQueryRepository;
import vn.clinicmanagement.infrastructure.persistence.nhansu.NhanVienRepository;
import vn.clinicmanagement.infrastructure.persistence.nhansu.tienluong.CauHinhThamSoLuongRepository;
import vn.clinicmanagement.infrastructure.persistence.nhansu.tienluong.GhiKyLuongRepository;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;

import vn.clinicmanagement.application.payroll.period.GhiKyLuongHandler;
import vn.clinicmanagement.application.payroll.policy.CauHinhThamSoLuongHandler;
import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
public class InspectPayrollScreenLive20261217 {
 static void check(boolean b,String s){if(!b)throw new AssertionError(s);System.out.println("PASS "+s);}
 static BigDecimal n(String s){return new BigDecimal(s);}
 public static void main(String[] args)throws Exception {
  System.setProperty("java.awt.headless","true");
  var giaoDich=new JdbcGiaoDichQuanLy();var cp=new JdbcConnectionProvider(giaoDich);
  var khoLuuTru=new CauHinhThamSoLuongRepository(cp);var cacNhanVien=new NhanVienRepository(cp);
  var auth=new PhanQuyenDichVu(KhamBenhPhienNguCanh::findActiveSession,cacNhanVien,new HeThongRepository(cp));
  var h=new CauHinhThamSoLuongHandler(khoLuuTru,auth,new KiemToanRepository(cp,SqlConnection::getConnection),giaoDich);
  var truoc=khoLuuTru.getDanhSachThamSoLuong();
  var cacKyTruoc = new NhanSuQueryRepository(cp).getTongHopCacKyLuong();
  var ketQua=giaoDich.inTransaction(()->{
   var nhanVien=cacNhanVien.findTheoTenDangNhap("admin").orElseThrow();
   var vaiTro=cacNhanVien.getVaiTroDaPhanCong(nhanVien.getId()).stream().filter(r->"ADMIN".equals(r.getTenVaiTro())).findFirst().orElseThrow();
   var phamVi=cacNhanVien.getPhamViLamViecDaPhanCong(nhanVien.getId()).get(0);
   var phien=NguoiDungPhien.getInstance();var hienTai=Instant.now();
   phien.setSession(nhanVien.getId(),nhanVien.getUsername(),nhanVien.getHoTen(),new DaXacThucNguoiDung.RoleChoice(vaiTro.getId(),vaiTro.getTenVaiTro(),vaiTro.getTenVaiTro()),new DaXacThucNguoiDung.WorkScopeChoice(phamVi.maCoSo(),phamVi.tenCoSo(),phamVi.maKhoa(),phamVi.tenKhoa()));
   phien.setLifecycleMetadata(UUID.randomUUID().toString(),hienTai,hienTai,hienTai.plusSeconds(600));
   var nguoiThucHien=KhamBenhPhienNguCanh.current();check(h.canManage(nguoiThucHien),"actual admin assignment authorized");
   var doc = new NhanSuQueryRepository(cp);
   var bangLuong = new GhiKyLuongHandler(new GhiKyLuongRepository(cp),auth,new KiemToanRepository(cp,SqlConnection::getConnection),giaoDich);
   var mo=doc.getTongHopCacKyLuong().stream().filter(x->!x.daChot()).findFirst().orElseThrow();
   var cacDongCu=doc.getBangLuongTheoKy(mo.id());
   int hoatDong2;
   try(var phienMuonKetNoi=cp.acquire();var q=phienMuonKetNoi.connection().createStatement();var cacDong=q.executeQuery("SELECT COUNT(*) FROM dbo.NhanVien WHERE isDeleted=0 AND hoatDong=1")){cacDong.next();hoatDong2=cacDong.getInt(1);} catch (java.sql.SQLException ex) { throw new RuntimeException(ex); }
   System.out.println("period="+mo.thang()+"/"+mo.nam()+" payrollRows="+cacDongCu.size()+" activeEmployees="+hoatDong2+" ends="+mo.ngayKetThuc());
   inspectScreen(doc,bangLuong,mo.id(),cacDongCu.size());
   var xemTruoc=bangLuong.inspectClosing(mo.id(),nguoiThucHien).valueOrThrow();
   check(xemTruoc.nhanVienConThieu().size()==hoatDong2-cacDongCu.size(),"actual missing employees reported before closing");
   var dong=bangLuong.closeConfirmed(mo.id(),xemTruoc.maXacNhan(),nguoiThucHien);
   check(dong.isFailure() && "PAYROLL_EMPLOYEES_MISSING".equals(dong.getErrorCode().orElse("")),"incomplete period cannot close");
   check(doc.getDanhSachKyLuong().stream().anyMatch(x->x.id()==mo.id()&&!x.daChot()),"incomplete period remains open");
   check(cacDongCu.equals(doc.getBangLuongTheoKy(mo.id())),"blocked closing does not recalculate or alter wages");
   return KetQua.failure("LIVE_TEST_ROLLBACK","Undo all verification changes");
  });
  check(ketQua.isFailure()&&"LIVE_TEST_ROLLBACK".equals(ketQua.getError().orElseThrow().ma()),"mandatory rollback completed");
  check(cacKyTruoc.equals(new NhanSuQueryRepository(cp).getTongHopCacKyLuong()),"period status and summary restored after rollback");
  check(truoc.equals(khoLuuTru.getDanhSachThamSoLuong()),"fresh database read equals original policies after rollback");
  NguoiDungPhien.getInstance().clearSession();
 }
 static void inspectScreen(NhanSuQueryRepository read, GhiKyLuongHandler payroll, int openId, int count) {
  try {
   var bangDieuKhienThamChieu=new java.util.concurrent.atomic.AtomicReference<vn.clinicmanagement.desktop.modules.hr.components.KyLuongVaBangLuongKhung>();
   var comboRef=new java.util.concurrent.atomic.AtomicReference<javax.swing.JComboBox<vn.clinicmanagement.application.hr.interfaces.INhanSuLuongRepository.PayrollPeriodOption>>();
   javax.swing.SwingUtilities.invokeAndWait(()->{
    var combo=new javax.swing.JComboBox<vn.clinicmanagement.application.hr.interfaces.INhanSuLuongRepository.PayrollPeriodOption>();comboRef.set(combo);
    var bangDieuKhien=new vn.clinicmanagement.desktop.modules.hr.components.KyLuongVaBangLuongKhung(read,payroll,combo,null,null,null,null);bangDieuKhienThamChieu.set(bangDieuKhien);bangDieuKhien.loadNhanSuKyLuongDanhSachKyLuong("");
   });
   var bangDieuKhien=bangDieuKhienThamChieu.get();var combo=comboRef.get();
   ready(()->bangDieuKhien.getTblPayrollPeriods().getRowCount()>=3 && bangDieuKhien.getTblPayroll().getRowCount()==count);
   javax.swing.SwingUtilities.invokeAndWait(()->{
    check(bangDieuKhien.resolveTargetPeriod().id()==openId,"real overview and selected combo target same open period");
    var trinhDon=names(bangDieuKhien.buildPayrollMenu(true));
    check(trinhDon.equals(java.util.Set.of("Tạo Kỳ Lương Mới","Xem Chi Tiết Kỳ Đang Chọn","In Bảng Lương Toàn Kỳ","Chốt Kỳ Đang Chọn")),"overview exposes exactly four contextual actions");
    int daDong=-1;for(int i=0;i<combo.getItemCount();i++)if(combo.getItemAt(i).daChot()){daDong=i;break;}
    check(daDong>=0,"real closed period available");combo.setSelectedIndex(daDong);
   });
   ready(()->bangDieuKhien.resolveTargetPeriod().daChot() && bangDieuKhien.getTblPayroll().getRowCount()==7);
   javax.swing.SwingUtilities.invokeAndWait(()->{
    var trinhDon=names(bangDieuKhien.buildPayrollMenu(true));
    check(trinhDon.contains("Mở Khóa Kỳ Đang Chọn") && !trinhDon.contains("Chốt Kỳ Đang Chọn"),"closed period offers reopening instead of closing");
    bangDieuKhien.openNhanSuKyLuongChiTietKyDangChon();
   });
   ready(()->bangDieuKhien.getTblPayroll().getRowCount()==7);
   javax.swing.SwingUtilities.invokeAndWait(()->{
    check(!names(bangDieuKhien.buildPayrollMenu(true)).contains("Tính Lại Kỳ Đang Chọn"),"closed-period details hide recalculation");
    for(int i=0;i<combo.getItemCount();i++)if(combo.getItemAt(i).id()==openId){combo.setSelectedIndex(i);break;}
   });
   ready(()->bangDieuKhien.getTblPayroll().getRowCount()==count && bangDieuKhien.resolveTargetPeriod().id()==openId);
   javax.swing.SwingUtilities.invokeAndWait(()->{
    bangDieuKhien.getTblPayroll().setRowSelectionInterval(0,0);
    var trinhDon=names(bangDieuKhien.buildPayrollMenu(true));
    check(trinhDon.contains("Tính Lại Kỳ Đang Chọn") && trinhDon.contains("Điều Chỉnh Lương Nhân Viên Đang Chọn") && trinhDon.contains("Xem / In Phiếu Lương Cá Nhân"),"open-period details enable recalc, selected employee adjustment and payslip");
    bangDieuKhien.hienThiNhanSuTongQuanKyLuong("");
    check(bangDieuKhien.selectedPayrollRow()==null && !names(bangDieuKhien.buildPayrollMenu(true)).contains("Xem / In Phiếu Lương Cá Nhân"),"returning to overview clears hidden employee context");
    bangDieuKhien.locNhanSuKyLuongTheoBoLoc("10/2026");
    check(bangDieuKhien.getTblPayrollPeriods().getRowCount()==1,"period search filters actual database rows");
    bangDieuKhien.getTblPayrollPeriods().setRowSelectionInterval(0,0);
    check(bangDieuKhien.resolveTargetPeriod().thang()==10,"selecting filtered row updates actual combo target");
    check(bangDieuKhien.buildPayrollMenu(false).getComponentCount()==0,"payroll menu hidden outside payroll section");
   });
  }catch(Exception ex){throw new RuntimeException(ex);}
 }
 static java.util.Set<String> names(javax.swing.JPopupMenu menu){var tapHop=new java.util.LinkedHashSet<String>();for(var phanTu:menu.getComponents())if(phanTu instanceof javax.swing.JMenuItem m)tapHop.add(m.getText());return tapHop;}
 static void ready(java.util.function.BooleanSupplier condition)throws Exception {
  for(int i=0;i<250;i++){var ok=new java.util.concurrent.atomic.AtomicBoolean();javax.swing.SwingUtilities.invokeAndWait(()->ok.set(condition.getAsBoolean()));if(ok.get())return;Thread.sleep(20);}
  throw new IllegalStateException("Timed out waiting for actual payroll screen");
 }

}
