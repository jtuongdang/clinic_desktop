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

/** Live SQL Server acceptance checks. All writes share one mandatory rollback transaction. */
public final class VerifyPayrollLiveRollback20261217 {
    private static final List<String> CAC_BANG = List.of("KyLuong", "BangLuong", "NhanVien", "NhanVienVaiTro", "NhanVienKhoa",
            "ChamCong", "LichLamViec", "CauHinhThamSoLuong");
    private static final List<String> cacKiemTraThanhVien = new ArrayList<>();
    private static final List<HeThongKiemToanNhapLieu> kiemToanCacSuKien = new ArrayList<>();
    private static final List<String> cacGhiChuThanhVien = new ArrayList<>();
    private static int kiemThuKy;

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        Path dauRa = Path.of("reports/payroll-live-2026-12-17");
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
                require(!cacTongHop.isEmpty(), "No payroll periods");
                for (var p : cacTongHop) {
                    var cacDong = doc.getBangLuongTheoKy(p.id());
                    require(cacDong.size()==p.soNhanVien(), "Summary count mismatch");
                    equal(p.tongLuongThucLanh(),cacDong.stream().map(PayrollRow::luongThucLanh).reduce(BigDecimal.ZERO,BigDecimal::add),"Summary total mismatch");
                }
                pass("Đọc danh sách kỳ, số nhân viên và tổng thực lĩnh khớp các dòng lương thật");
                var mo = cacTongHop.stream().filter(p -> !p.daChot()).findFirst().orElseThrow();
                cacGhiChuThanhVien.add("Kỳ đang mở: "+mo.thang()+"/"+mo.nam()+", ban đầu có "+mo.soNhanVien()+" dòng lương.");
                String existing = digest(c,"SELECT * FROM dbo.BangLuong WHERE maKyLuong="+mo.id()+" ORDER BY id");
                reject("PAYROLL_PERIOD_EXISTS",bangLuong.create(mo.thang(),mo.nam(),nguoiThucHien));
                require(existing.equals(digest(c,"SELECT * FROM dbo.BangLuong WHERE maKyLuong="+mo.id()+" ORDER BY id")),"Create-existing changed wages");
                pass("Tạo kỳ đã tồn tại bị từ chối, không tính lại hoặc thay đổi dòng lương");

                int daTinh = success(bangLuong.calculate(mo.thang(),mo.nam(),nguoiThucHien));
                require(daTinh==mo.id(),"Recalculation targeted a different period");
                int hoatDong2 = number(c,"SELECT COUNT(*) FROM dbo.NhanVien WHERE isDeleted=0 AND hoatDong=1");
                var cacDong = doc.getBangLuongTheoKy(mo.id());
                require(cacDong.size()==hoatDong2,"Recalculation did not fill active employee rows");
                require(number(c,"SELECT COUNT(*) FROM (SELECT maNhanVien FROM dbo.BangLuong WHERE maKyLuong="+mo.id()+" AND isDeleted=0 GROUP BY maNhanVien HAVING COUNT(*)>1) duplicates")==0,"Duplicate payroll employees");
                for (var r : cacDong) verifyNet(r);
                cacGhiChuThanhVien.add("Tính lại trong giao dịch thử: "+cacDong.size()+" dòng lương cho "+hoatDong2+" nhân sự hoạt động; sau kiểm tra sẽ rollback.");
                pass("Tính lại đúng kỳ, bổ sung đủ nhân viên, không trùng và công thức thực lĩnh đúng");

                var ids = cacDong.stream().map(PayrollRow::id).toList();
                success(bangLuong.calculate(mo.thang(),mo.nam(),nguoiThucHien));
                require(ids.equals(doc.getBangLuongTheoKy(mo.id()).stream().map(PayrollRow::id).toList()),"Repeated calculation created duplicate lines");
                pass("Tính lại lần hai giữ nguyên ID dòng lương, không tạo trùng");

                var dich = doc.getBangLuongTheoKy(mo.id()).get(0);
                BigDecimal phuCap=new BigDecimal("123456"),hoaHong=new BigDecimal("76543"),khauTru=new BigDecimal("4567");
                success(bangLuong.adjust(dich.id(),phuCap,hoaHong,khauTru,nguoiThucHien));
                var adjusted = row(doc,mo.id(),dich.id());
                equal(phuCap,adjusted.phuCap(),"Allowance override not saved");equal(hoaHong,adjusted.hoaHongKham(),"Commission override not saved");equal(khauTru,adjusted.khoanTru(),"Deduction override not saved");verifyNet(adjusted);
                require(adjusted.phuCapThuCong()&&adjusted.hoaHongThuCong(),"Manual flags missing");
                pass("Điều chỉnh phụ cấp/thù lao/khấu trừ và thực lĩnh được lưu, đọc lại đúng");
                success(bangLuong.calculate(mo.thang(),mo.nam(),nguoiThucHien));
                adjusted = row(doc,mo.id(),dich.id());
                equal(phuCap,adjusted.phuCap(),"Recalculation lost manual allowance");equal(hoaHong,adjusted.hoaHongKham(),"Recalculation lost manual commission");equal(khauTru,adjusted.khoanTru(),"Recalculation lost manual deduction");
                pass("Tính lại giữ nguyên các khoản đã điều chỉnh thủ công");
                success(bangLuong.adjust(dich.id(),null,null,dich.khoanTru(),nguoiThucHien));
                var tuDong=row(doc,mo.id(),dich.id());
                require(!tuDong.phuCapThuCong()&&!tuDong.hoaHongThuCong(),"Cannot restore automatic calculation");verifyNet(tuDong);
                pass("Bỏ ghi tay phụ cấp/thù lao để trở về tính tự động");
                reject("INVALID_PAYROLL_AMOUNT",bangLuong.adjust(dich.id(),new BigDecimal("-1"),null,BigDecimal.ZERO,nguoiThucHien));
                reject("INVALID_PAYROLL_AMOUNT",bangLuong.adjust(dich.id(),new BigDecimal("1.001"),null,BigDecimal.ZERO,nguoiThucHien));
                pass("Từ chối số tiền âm hoặc quá hai chữ số thập phân");

                int biChan=0;
                for(var p:cacTongHop) if(p.daChot()) {
                    String daDongBang=digest(c,"SELECT * FROM dbo.BangLuong WHERE maKyLuong="+p.id()+" ORDER BY id");
                    reject("PAYROLL_PERIOD_LOCKED",bangLuong.calculate(p.thang(),p.nam(),nguoiThucHien));
                    var cacDongDaDongBang=doc.getBangLuongTheoKy(p.id());
                    if(!cacDongDaDongBang.isEmpty()) reject("PAYROLL_PERIOD_LOCKED",bangLuong.adjust(cacDongDaDongBang.get(0).id(),BigDecimal.ONE,BigDecimal.ONE,BigDecimal.ZERO,nguoiThucHien));
                    require(daDongBang.equals(digest(c,"SELECT * FROM dbo.BangLuong WHERE maKyLuong="+p.id()+" ORDER BY id")),"Closed-period lines changed");biChan++;
                }
                require(biChan>0,"No real closed period to verify");
                pass("Các kỳ đã chốt thật từ chối tính lại và điều chỉnh, dữ liệu không thay đổi");

                success(bangLuong.closeConfirmed(mo.id(),bangLuong.inspectClosing(mo.id(),nguoiThucHien).valueOrThrow().maXacNhan(),nguoiThucHien));
                require(doc.getDanhSachKyLuong().stream().anyMatch(p->p.id()==mo.id()&&p.daChot()),"Lock not persisted");
                reject("PAYROLL_PERIOD_LOCKED",bangLuong.calculate(mo.thang(),mo.nam(),nguoiThucHien));
                reject("PAYROLL_PERIOD_LOCKED",bangLuong.adjust(dich.id(),BigDecimal.ONE,BigDecimal.ONE,BigDecimal.ZERO,nguoiThucHien));
                reject("PAYROLL_PERIOD_STATE_UNCHANGED",bangLuong.setClosed(mo.id(),true,nguoiThucHien));
                success(bangLuong.setClosed(mo.id(),false,nguoiThucHien));
                require(doc.getDanhSachKyLuong().stream().anyMatch(p->p.id()==mo.id()&&!p.daChot()),"Reopen not persisted");
                success(bangLuong.adjust(dich.id(),null,null,dich.khoanTru(),nguoiThucHien));
                pass("Chốt/mở khóa đúng kỳ; chốt chặn ghi, mở khóa cho điều chỉnh lại");

                var khongPhaiQuanTriVien = new PhanQuyenNguCanh(nguoiThucHien.idNhanVien(),nguoiThucHien.idVaiTro(),"DOCTOR",nguoiThucHien.idCoSo(),nguoiThucHien.idKhoa(),nguoiThucHien.idPhien());
                reject("AUTHORIZATION_DENIED",bangLuong.calculate(mo.thang(),mo.nam(),khongPhaiQuanTriVien));
                reject("AUTHORIZATION_DENIED",bangLuong.create(1,2035,khongPhaiQuanTriVien));
                reject("AUTHORIZATION_DENIED",bangLuong.setClosed(mo.id(),true,khongPhaiQuanTriVien));
                reject("AUTHORIZATION_DENIED",bangLuong.adjust(dich.id(),null,null,BigDecimal.ZERO,khongPhaiQuanTriVien));
                var phamViKhongHopLe = new PhanQuyenNguCanh(nguoiThucHien.idNhanVien(),nguoiThucHien.idVaiTro(),nguoiThucHien.maVaiTro(),nguoiThucHien.idCoSo()+10000,nguoiThucHien.idKhoa(),nguoiThucHien.idPhien());
                reject("AUTHORIZATION_DENIED",bangLuong.calculate(mo.thang(),mo.nam(),phamViKhongHopLe));
                pass("Từ chối ghi khi không phải ADMIN hoặc ngữ cảnh phiên/phạm vi không hợp lệ");

                YearMonth chuaDung = YearMonth.of(LocalDate.now().getYear()+1,1);
                Set<YearMonth> cacThang = new HashSet<>();for(var p:cacTongHop)cacThang.add(YearMonth.of(p.nam(),p.thang()));
                while(cacThang.contains(chuaDung))chuaDung=chuaDung.plusMonths(1);
                kiemThuKy=success(bangLuong.create(chuaDung.getMonthValue(),chuaDung.getYear(),nguoiThucHien));
                require(doc.getBangLuongTheoKy(kiemThuKy).size()==hoatDong2,"New period missing employees");
                final int maMoi=kiemThuKy;
                var moiKy=doc.getTongHopCacKyLuong().stream().filter(p->p.id()==maMoi).findFirst().orElseThrow();
                require(moiKy.ngayBatDau().equals(chuaDung.atDay(1))&&moiKy.ngayKetThuc().equals(chuaDung.atEndOfMonth()),"New period date boundaries incorrect");
                reject("PAYROLL_PERIOD_EXISTS",bangLuong.create(chuaDung.getMonthValue(),chuaDung.getYear(),nguoiThucHien));
                pass("Tạo kỳ mới đủ nhân viên, đúng khoảng ngày; tạo trùng bị chặn");

                require(!kiemToanCacSuKien.isEmpty(),"No audit events written");
                for(var e:kiemToanCacSuKien) {
                    require(e.idNhanVienTacDong()==nguoiThucHien.idNhanVien()&&e.idVaiTro()==nguoiThucHien.idVaiTro(),"Audit actor mismatch");
                    require(number(c,"SELECT COUNT(*) FROM dbo.NhatKyHeThong WHERE correlationId=?",e.maTuongQuan().toString())==1,"Audit event not persisted in transaction");
                }
                pass("Nhật ký tính/điều chỉnh/chốt/mở khóa được ghi thật trong cùng giao dịch");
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
        cacDongChiTiet.add("# Kiểm tra tiền lương trên CSDL thật — 17/12/2026\n");
        cacDongChiTiet.add("CSDL: clinicDb, SQL Server. Chạy các handler/repository thật; phiên kiểm thử riêng trong JVM, đối chiếu phân công ADMIN thật, không thử mật khẩu đăng nhập.\n");
        cacDongChiTiet.add("Chế độ: mọi thao tác ghi trong một giao dịch bắt buộc rollback; sau đó xác nhận lại qua kết nối mới. Không gửi lệnh ra máy in.\n");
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
    private static PayrollRow row(NhanSuQueryRepository read,int period,int id){return read.getBangLuongTheoKy(period).stream().filter(r->r.id()==id).findFirst().orElseThrow();}
    private static void verifyNet(PayrollRow r){equal(r.luongCoBan().multiply(r.heSo()).add(r.phuCap()).add(r.hoaHongKham()).subtract(r.khoanTru()),r.luongThucLanh(),"Net salary formula mismatch");}
    private static int success(KetQua<Integer> r){require(r.isSuccess(),"Unexpected result: "+r.getError().map(e->e.ma()+": "+e.thongDiep()).orElse("unknown"));return r.valueOrThrow();}
    private static void reject(String code,KetQua<?> r){require(r.isFailure()&&code.equals(r.getErrorCode().orElse("")),"Expected "+code+", got "+r.getErrorCode().orElse("success"));}
    private static void equal(BigDecimal a,BigDecimal b,String message){require(a.compareTo(b)==0,message);}
    private static int number(Connection c,String sql,Object... args)throws SQLException{try(var p=c.prepareStatement(sql)){for(int i=0;i<args.length;i++)p.setObject(i+1,args[i]);try(var r=p.executeQuery()){require(r.next(),"No scalar result");return r.getInt(1);}}}
    private static Map<String,String> fingerprint(Connection c)throws Exception{Map<String,String> ketQua=new LinkedHashMap<>();for(String bang:CAC_BANG)ketQua.put(bang,digest(c,"SELECT * FROM dbo."+bang+" ORDER BY id"));return ketQua;}
    private static String digest(Connection c,String sql)throws Exception{var maBam=MessageDigest.getInstance("SHA-256");try(var p=c.prepareStatement(sql);var r=p.executeQuery()){int soLuong=r.getMetaData().getColumnCount();while(r.next())for(int i=1;i<=soLuong;i++){Object o=r.getObject(i);byte[] v=o==null?new byte[]{0}:String.valueOf(o).getBytes(StandardCharsets.UTF_8);maBam.update(java.nio.ByteBuffer.allocate(4).putInt(v.length).array());maBam.update(v);}}return HexFormat.of().formatHex(maBam.digest());}
    private static void pass(String text){cacKiemTraThanhVien.add(text);System.out.println("PASS: "+text);}
    private static void require(boolean value,String message){if(!value)throw new IllegalStateException(message);}
}
