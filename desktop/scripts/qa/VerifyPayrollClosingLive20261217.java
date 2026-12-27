package vn.clinicmanagement.desktop.core.session;

import vn.clinicmanagement.infrastructure.persistence.hethong.HeThongRepository;
import vn.clinicmanagement.infrastructure.persistence.hethong.KiemToanRepository;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.nhansu.NhanSuQueryRepository;
import vn.clinicmanagement.infrastructure.persistence.nhansu.NhanVienRepository;
import vn.clinicmanagement.infrastructure.persistence.nhansu.tienluong.GhiKyLuongRepository;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;

import vn.clinicmanagement.application.payroll.period.GhiKyLuongHandler;

import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanRepository;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;

import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.hr.interfaces.INhanSuLuongRepository.*;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;

import java.io.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.sql.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.zip.ZipInputStream;

/** Live SQL Server acceptance checks. All writes share one mandatory rollback transaction. */
public final class VerifyPayrollClosingLive20261217 {
    private static final List<String> CAC_BANG = List.of("KyLuong", "BangLuong", "NhanVien", "NhanVienVaiTro", "NhanVienKhoa",
            "ChamCong", "LichLamViec", "CauHinhThamSoLuong");
    private static final List<String> cacKiemTraThanhVien = new ArrayList<>();
    private static final List<HeThongKiemToanNhapLieu> kiemToanCacSuKien = new ArrayList<>();
    private static final List<String> cacGhiChuThanhVien = new ArrayList<>();
    private static int kiemThuKy;

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        Path dauRa = Path.of("reports/payroll-close-live-2026-12-17");
        Files.createDirectories(dauRa);
        Map<String,String> truoc;
        try (var c = SqlConnection.getConnection()) {
            require("clinicDb".equals(c.getCatalog()), "Expected the application's clinicDb database");
            truoc = fingerprint(c);
        }
        var quanLyGiaoDich = new JdbcGiaoDichQuanLy();
        var nguonKetNoi = new JdbcConnectionProvider(quanLyGiaoDich);
        var cacNhanVien = new NhanVienRepository(nguonKetNoi);
        var doc = new NhanSuQueryRepository(nguonKetNoi);
        var thucKiemToan = new KiemToanRepository(nguonKetNoi, SqlConnection::getConnection);
        IKiemToanRepository kiemToan = new IKiemToanRepository() {
            public void recordTrongGiaoDichHienTai(HeThongKiemToanNhapLieu e) {
                thucKiemToan.recordTrongGiaoDichHienTai(e); kiemToanCacSuKien.add(e);
            }
            public void recordDocLap(HeThongKiemToanNhapLieu e) { throw new AssertionError("Independent writes forbidden in rollback test"); }
            public void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu e) { throw new AssertionError("Unexpected medical write"); }
            public void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu e) { throw new AssertionError("Independent writes forbidden"); }
        };
        var phanQuyen = new PhanQuyenDichVu(KhamBenhPhienNguCanh::findActiveSession, cacNhanVien, new HeThongRepository(nguonKetNoi));
        var bangLuong = new GhiKyLuongHandler(new GhiKyLuongRepository(nguonKetNoi), phanQuyen, kiemToan, quanLyGiaoDich);
        AtomicReference<Throwable> thatBai = new AtomicReference<>();
        var ketQua = quanLyGiaoDich.inTransaction(() -> {
            try (var phienMuonKetNoi = nguonKetNoi.acquire()) {
                Connection c = phienMuonKetNoi.connection();
                try (var thoiGianCho = c.createStatement()) { thoiGianCho.execute("SET LOCK_TIMEOUT 5000"); }
                int nhanVien = number(c, "SELECT TOP 1 nv.id FROM dbo.NhanVien nv JOIN dbo.NhanVienVaiTro nr ON nr.maNhanVien=nv.id AND nr.isDeleted=0 JOIN dbo.VaiTro r ON r.id=nr.maVaiTro AND r.isDeleted=0 WHERE nv.hoatDong=1 AND nv.isDeleted=0 AND nv.username='admin' AND r.tenVaiTro='ADMIN'");
                var nguoi = cacNhanVien.findTheoId(nhanVien).orElseThrow();
                var vaiTro = cacNhanVien.getVaiTroDaPhanCong(nhanVien).stream().filter(r -> "ADMIN".equals(r.getTenVaiTro())).findFirst().orElseThrow();
                var phamVi = cacNhanVien.getPhamViLamViecDaPhanCong(nhanVien).get(0);
                Instant hienTai = Instant.now();
                var phien = NguoiDungPhien.getInstance();
                // This isolated JVM session does not sign in, alter passwords or write session records.
                phien.setSession(nhanVien, nguoi.getUsername(), nguoi.getHoTen(),
                        new DaXacThucNguoiDung.RoleChoice(vaiTro.getId(), vaiTro.getTenVaiTro(), vaiTro.getTenVaiTro()),
                        new DaXacThucNguoiDung.WorkScopeChoice(phamVi.maCoSo(),phamVi.tenCoSo(),phamVi.maKhoa(),phamVi.tenKhoa()));
                phien.setLifecycleMetadata(UUID.randomUUID().toString(),hienTai,hienTai,hienTai.plusSeconds(600));
                var nguoiThucHien = Objects.requireNonNull(KhamBenhPhienNguCanh.current());
                require(bangLuong.canAccess(nguoiThucHien), "Real employee/role/facility/department assignment rejected");
                pass("Quyền ADMIN: kiểm tra vai trò và phân công thật trong CSDL");

                var cacTongHop = doc.getTongHopCacKyLuong();
                var mo = cacTongHop.stream().filter(p -> !p.daChot()).max(Comparator.comparingInt(p -> p.nam()*12+p.thang())).orElseThrow();
                var banDau = bangLuong.inspectClosing(mo.id(),nguoiThucHien).valueOrThrow();
                equal(banDau.tongLuongThucLanh(),doc.getBangLuongTheoKy(mo.id()).stream().map(r->r.luongThucLanh()).reduce(BigDecimal.ZERO,BigDecimal::add),"Preview total mismatch");
                require(banDau.soNhanVien()==mo.soNhanVien(),"Preview count mismatch");
                cacGhiChuThanhVien.add("Kỳ "+mo.thang()+"/"+mo.nam()+": hiện có "+banDau.soNhanVien()+" dòng, "+banDau.soNhanVienDangHoatDong()+" nhân viên hoạt động, còn thiếu "+banDau.nhanVienConThieu().size()+" người.");
                require(!banDau.nhanVienConThieu().isEmpty(),"Expected the actual incomplete payroll shown in the screenshot");
                require(banDau.nhanVienConThieu().stream().allMatch(e->e.ma()!=null&&e.hoTen()!=null),"Missing employee list has no names/codes");
                pass("Đọc mới số nhân viên, tổng thực lĩnh và danh sách nhân viên thiếu từ CSDL thật");
                var banDauGiaTriBam=fingerprint(c);
                reject("PAYROLL_EMPLOYEES_MISSING",bangLuong.closeConfirmed(mo.id(),banDau.maXacNhan(),nguoiThucHien));
                require(banDauGiaTriBam.equals(fingerprint(c)),"Rejected close changed business data");
                require(kiemToanCacSuKien.isEmpty(),"Rejected close wrote success audit");
                pass("Kỳ đang thiếu người bị chặn tại CSDL, trạng thái và bảng lương không đổi");
                reject("PAYROLL_CLOSE_CONFIRMATION_REQUIRED",bangLuong.setClosed(mo.id(),true,nguoiThucHien));
                pass("Đường chốt cũ không thể bỏ qua kiểm tra và xác nhận");
                var khongPhaiQuanTriVien = new PhanQuyenNguCanh(nguoiThucHien.idNhanVien(),nguoiThucHien.idVaiTro(),"DOCTOR",nguoiThucHien.idCoSo(),nguoiThucHien.idKhoa(),nguoiThucHien.idPhien());
                reject("AUTHORIZATION_DENIED",bangLuong.inspectClosing(mo.id(),khongPhaiQuanTriVien));
                reject("AUTHORIZATION_DENIED",bangLuong.closeConfirmed(mo.id(),banDau.maXacNhan(),khongPhaiQuanTriVien));
                pass("Kiểm tra trước chốt và xác nhận chốt đều từ chối vai trò không có quyền");

                require(success(bangLuong.calculate(mo.thang(),mo.nam(),nguoiThucHien))==mo.id(),"Wrong recalculated period");
                var hoanTat=bangLuong.inspectClosing(mo.id(),nguoiThucHien).valueOrThrow();
                require(hoanTat.canClose()&&hoanTat.soNhanVien()==hoanTat.soNhanVienDangHoatDong(),"Recalculated payroll not complete");
                equal(hoanTat.tongLuongThucLanh(),doc.getBangLuongTheoKy(mo.id()).stream().map(r->r.luongThucLanh()).reduce(BigDecimal.ZERO,BigDecimal::add),"Complete preview total mismatch");
                cacGhiChuThanhVien.add("Sau tính lại trong giao dịch thử: "+hoanTat.soNhanVien()+" dòng, không còn nhân viên thiếu; tổng tiền khớp từng dòng thực lĩnh.");
                pass("Sau tính lại đủ người, dữ liệu xác nhận hiện đúng số người và tổng tiền thật");
                var homNay=LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"));
                require(hoanTat.closesEarly(homNay)==homNay.isBefore(mo.ngayKetThuc()),"Early closing date rule mismatch");
                cacGhiChuThanhVien.add("Ngày kiểm tra: "+homNay+", ngày kết thúc kỳ: "+mo.ngayKetThuc()+", cần cảnh báo chốt sớm: "+hoanTat.closesEarly(homNay)+".");
                pass("Cảnh báo chốt sớm được xác định theo ngày kết thúc thật và ngày tại Việt Nam");
                reject("PAYROLL_CLOSE_CHANGED",bangLuong.closeConfirmed(mo.id(),banDau.maXacNhan(),nguoiThucHien));
                pass("Xác nhận cũ bị từ chối sau khi số người/tổng tiền được tính lại");
                var dich=doc.getBangLuongTheoKy(mo.id()).get(0);
                success(bangLuong.adjust(dich.id(),dich.phuCap(),dich.hoaHongKham(),dich.khoanTru().add(new BigDecimal("123456")),nguoiThucHien));
                reject("PAYROLL_CLOSE_CHANGED",bangLuong.closeConfirmed(mo.id(),hoanTat.maXacNhan(),nguoiThucHien));
                pass("Điều chỉnh dòng lương sau khi hiện xác nhận buộc kiểm tra và xác nhận lại");
                var truocXoa=bangLuong.inspectClosing(mo.id(),nguoiThucHien).valueOrThrow();
                try(var lenhTruyVan=c.prepareStatement("UPDATE dbo.BangLuong SET isDeleted=1 WHERE id=?")){lenhTruyVan.setInt(1,dich.id());require(lenhTruyVan.executeUpdate()==1,"Cannot create rollback missing-line case");}
                reject("PAYROLL_EMPLOYEES_MISSING",bangLuong.closeConfirmed(mo.id(),truocXoa.maXacNhan(),nguoiThucHien));
                try(var lenhTruyVan=c.prepareStatement("UPDATE dbo.BangLuong SET isDeleted=0 WHERE id=?")){lenhTruyVan.setInt(1,dich.id());require(lenhTruyVan.executeUpdate()==1,"Cannot restore rollback missing-line case");}
                pass("Dòng lương bị xóa sau bước kiểm tra được phát hiện lại ngay tại thao tác chốt");

                var cuoiXemTruoc=bangLuong.inspectClosing(mo.id(),nguoiThucHien).valueOrThrow();
                // Separate connection must not change the active roster while final snapshot locks are held.
                var dongThoi=java.util.concurrent.CompletableFuture.supplyAsync(()->{
                    try(var lanKiemTra=SqlConnection.getConnection()) {
                        lanKiemTra.setAutoCommit(false);
                        try(var thoiGianCho=lanKiemTra.createStatement()){thoiGianCho.execute("SET LOCK_TIMEOUT 500");}
                        try(var lenhTruyVan=lanKiemTra.prepareStatement("UPDATE dbo.NhanVien SET hoatDong=hoatDong WHERE id=?")){
                            lenhTruyVan.setInt(1,nguoiThucHien.idNhanVien());lenhTruyVan.executeUpdate();lanKiemTra.rollback();return false;
                        }catch(SQLException ex){lanKiemTra.rollback();if(ex.getErrorCode()==1222)return true;throw ex;}
                    }catch(SQLException ex){throw new IllegalStateException(ex);}
                });
                require(dongThoi.get(5,java.util.concurrent.TimeUnit.SECONDS),"Roster lock did not prevent concurrent employee update");
                pass("Kết nối đồng thời không sửa được danh sách nhân viên khi kiểm tra cuối đang giữ khóa");
                require(success(bangLuong.closeConfirmed(mo.id(),cuoiXemTruoc.maXacNhan(),nguoiThucHien))==mo.id(),"Confirmed wrong period");
                require(doc.getDanhSachKyLuong().stream().anyMatch(p->p.id()==mo.id()&&p.daChot()),"Confirmed state not saved");
                reject("PAYROLL_PERIOD_LOCKED",bangLuong.calculate(mo.thang(),mo.nam(),nguoiThucHien));
                reject("PAYROLL_PERIOD_LOCKED",bangLuong.adjust(dich.id(),null,null,BigDecimal.ZERO,nguoiThucHien));
                pass("Xác nhận mới chốt đúng kỳ đủ người; kỳ đã chốt chặn tính lại và sửa lương");
                reject("PAYROLL_PERIOD_STATE_UNCHANGED",bangLuong.closeConfirmed(mo.id(),cuoiXemTruoc.maXacNhan(),nguoiThucHien));
                success(bangLuong.setClosed(mo.id(),false,nguoiThucHien));
                reject("PAYROLL_CLOSE_CHANGED",bangLuong.closeConfirmed(mo.id(),cuoiXemTruoc.maXacNhan(),nguoiThucHien));
                pass("Mở khóa hoạt động; xác nhận trước lần chốt/mở khóa không dùng lại được");

                require(!kiemToanCacSuKien.isEmpty(),"No audit events written");
                for(var e:kiemToanCacSuKien) {
                    require(e.idNhanVienTacDong()==nguoiThucHien.idNhanVien()&&e.idVaiTro()==nguoiThucHien.idVaiTro(),"Audit actor mismatch");
                    require(number(c,"SELECT COUNT(*) FROM dbo.NhatKyHeThong WHERE correlationId=?",e.maTuongQuan().toString())==1,"Audit event not persisted in transaction");
                }
                pass("Nhật ký chốt chỉ xuất hiện khi xác nhận thành công; tính/điều chỉnh/mở khóa ghi cùng giao dịch");
                return KetQua.failure("LIVE_TEST_ROLLBACK","Mandatory rollback after live acceptance checks");
            } catch(Throwable ex) {
                thatBai.set(ex);
                return KetQua.failure("LIVE_TEST_FAILED","Rollback after verification failure");
            }
        });
        NguoiDungPhien.getInstance().clearSession();
        try(var c=SqlConnection.getConnection()) {
            require(truoc.equals(fingerprint(c)),"Payroll/staff/attendance/policy data differs after rollback");
            if(kiemThuKy>0)require(number(c,"SELECT COUNT(*) FROM dbo.KyLuong WHERE id=?",kiemThuKy)==0,"Test period was committed");
            for(var e:kiemToanCacSuKien)require(number(c,"SELECT COUNT(*) FROM dbo.NhatKyHeThong WHERE correlationId=?",e.maTuongQuan().toString())==0,"Test audit event was committed");
        }
        pass("Kết nối mới xác nhận rollback: dữ liệu kỳ lương, dòng lương, nhân sự, chấm công và cấu hình giữ nguyên; không lưu kỳ hay nhật ký thử");
        var cacDongChiTiet=new ArrayList<String>();
        cacDongChiTiet.add("# Kiểm tra chốt kỳ lương có xác nhận — 17/12/2026\n");
        cacDongChiTiet.add("CSDL: clinicDb, SQL Server. Chạy các handler/repository thật; phiên kiểm thử riêng trong JVM, đối chiếu phân công ADMIN thật, không thử mật khẩu đăng nhập.\n");
        cacDongChiTiet.add("Chế độ: mọi thao tác ghi trong một giao dịch bắt buộc rollback; sau đó xác nhận lại qua kết nối mới. Không gửi lệnh ra máy in.\n");
        cacDongChiTiet.add("Luồng mới không tự tính lại khi chốt. Chặn khi thiếu dòng; xác nhận gồm số nhân viên và tổng thực lĩnh mới đọc. Token thay đổi khi kỳ, danh sách nhân viên hoặc dòng lương thay đổi.\n");
        cacDongChiTiet.addAll(cacGhiChuThanhVien);cacDongChiTiet.add("");
        for(String kiemTra:cacKiemTraThanhVien)cacDongChiTiet.add("- PASS: "+kiemTra);
        if(thatBai.get()!=null)cacDongChiTiet.add("\nFAILED: "+thatBai.get().getClass().getSimpleName()+": "+thatBai.get().getMessage());
        cacDongChiTiet.add("\nSố kiểm tra đạt: "+cacKiemTraThanhVien.size()+". Nhật ký được kiểm tra trong giao dịch: "+kiemToanCacSuKien.size()+".");
        cacDongChiTiet.add("\nKhông xuất bảng lương hoặc dữ liệu nhân sự chi tiết ra báo cáo này. SQL Server có thể bỏ qua một số giá trị IDENTITY sau rollback.");
        Files.write(dauRa.resolve("result.md"),cacDongChiTiet,StandardCharsets.UTF_8);
        if(thatBai.get()!=null)throw new IllegalStateException("Live payroll verification failed; data rollback verified",thatBai.get());
        require("LIVE_TEST_ROLLBACK".equals(ketQua.getErrorCode().orElse("")),"Rollback transaction did not finish as expected");
        System.out.println("PASS "+cacKiemTraThanhVien.size()+" checks; realDatabase=clinicDb; rollbackVerified=true; auditEventsVerified="+kiemToanCacSuKien.size());
        System.out.println("Report: "+dauRa.resolve("result.md").toAbsolutePath());
    }
    private static int success(KetQua<Integer> r){require(r.isSuccess(),"Unexpected result: "+r.getError().map(e->e.ma()+": "+e.thongDiep()).orElse("unknown"));return r.valueOrThrow();}
    private static void reject(String code,KetQua<?> r){require(r.isFailure()&&code.equals(r.getErrorCode().orElse("")),"Expected "+code+", got "+r.getErrorCode().orElse("success"));}
    private static void equal(BigDecimal a,BigDecimal b,String message){require(a.compareTo(b)==0,message);}
    private static int number(Connection c,String sql,Object... args)throws SQLException{try(var p=c.prepareStatement(sql)){for(int i=0;i<args.length;i++)p.setObject(i+1,args[i]);try(var r=p.executeQuery()){require(r.next(),"No scalar result");return r.getInt(1);}}}
    private static Map<String,String> fingerprint(Connection c)throws Exception{Map<String,String> ketQua=new LinkedHashMap<>();for(String bang:CAC_BANG)ketQua.put(bang,digest(c,"SELECT * FROM dbo."+bang+" ORDER BY id"));return ketQua;}
    private static String digest(Connection c,String sql)throws Exception{var maBam=MessageDigest.getInstance("SHA-256");try(var p=c.prepareStatement(sql);var r=p.executeQuery()){int soLuong=r.getMetaData().getColumnCount();while(r.next())for(int i=1;i<=soLuong;i++){Object o=r.getObject(i);byte[] v=o==null?new byte[]{0}:String.valueOf(o).getBytes(StandardCharsets.UTF_8);maBam.update(java.nio.ByteBuffer.allocate(4).putInt(v.length).array());maBam.update(v);}}return HexFormat.of().formatHex(maBam.digest());}
    private static void pass(String text){cacKiemTraThanhVien.add(text);System.out.println("PASS: "+text);}
    private static void require(boolean value,String message){if(!value)throw new IllegalStateException(message);}
}
