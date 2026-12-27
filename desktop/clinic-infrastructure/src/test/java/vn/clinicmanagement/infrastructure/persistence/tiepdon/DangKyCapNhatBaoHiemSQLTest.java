package vn.clinicmanagement.infrastructure.persistence.tiepdon;

import vn.clinicmanagement.infrastructure.persistence.benhnhan.BaoHiemRepository;
import vn.clinicmanagement.infrastructure.persistence.benhnhan.BenhNhanCoSoRepository;
import vn.clinicmanagement.infrastructure.persistence.benhnhan.BenhNhanRepository;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.tiepdon.hangdoi.TiepDonHangDoiRepository;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.authorization.interfaces.ITraCuuPhienHoatDong;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;

import vn.clinicmanagement.application.reception.register.RegisterBenhNhanCommand;
import vn.clinicmanagement.application.reception.register.RegisterBenhNhanHandler;

import org.junit.jupiter.api.*;
import vn.clinicmanagement.domain.repositories.*;
import vn.clinicmanagement.domain.identity.*;
import vn.clinicmanagement.domain.system.MaTranPhanQuyen;
import vn.clinicmanagement.domain.common.enums.*;
import vn.clinicmanagement.infrastructure.persistence.coso.PhongKhamRepository;
import vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.ChiDinhDichVuRepository;
import vn.clinicmanagement.infrastructure.persistence.hethong.KiemToanWriteRepository;
import java.lang.reflect.*;
import java.sql.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

/** Chạy trên SQL Server đã có hồ sơ/BHYT, cập nhật và mở lượt khám rồi rollback toàn bộ dữ liệu thử. */
class DangKyCapNhatBaoHiemSQLTest {
    @Test void capNhatHoSoVaTheBhytGhiAuditVaDangKyThanhCong() throws Exception {
        Assumptions.assumeTrue(Boolean.getBoolean("clinic.registration.sql"));
        try(Connection ketNoi=SqlConnection.getConnection()) {
            ketNoi.setAutoCommit(false);
            var quanLyGiaoDich=new JdbcGiaoDichQuanLy();
            Field truongHienTai=JdbcGiaoDichQuanLy.class.getDeclaredField("hienTaiKetNoi");truongHienTai.setAccessible(true);
            @SuppressWarnings("unchecked") ThreadLocal<Connection> hienTai=(ThreadLocal<Connection>)truongHienTai.get(quanLyGiaoDich);
            hienTai.set(ketNoi);
            try {
                int maBenhNhan2,coSo,khoa,phong,maNhanVien,maVaiTro,maDichVu;
                try(Statement s=ketNoi.createStatement();ResultSet r=s.executeQuery("SELECT TOP 1 l.maBenhNhan,l.maCoSo,l.maKhoa,l.maPhongKham FROM LuotKham l JOIN BenhNhan p ON p.id=l.maBenhNhan AND p.isDeleted=0 JOIN BaoHiem b ON b.maBenhNhan=p.id AND b.isDeleted=0 JOIN PhongKham r ON r.id=l.maPhongKham AND r.hoatDong=1 AND r.isDeleted=0 WHERE l.isDeleted=0 ORDER BY p.id,l.id DESC")) {
                    assertTrue(r.next(),"Cần có hồ sơ và thẻ BHYT để kiểm tra nhánh cập nhật");maBenhNhan2=r.getInt(1);coSo=r.getInt(2);khoa=r.getInt(3);phong=r.getInt(4);
                }
                maNhanVien=scalar(ketNoi,"SELECT TOP 1 id FROM NhanVien WHERE hoatDong=1 AND isDeleted=0 ORDER BY id");
                maVaiTro=scalar(ketNoi,"SELECT TOP 1 id FROM VaiTro WHERE tenVaiTro='RECEPTIONIST' AND isDeleted=0");
                maDichVu=scalar(ketNoi,"SELECT TOP 1 id FROM DanhMucDichVu WHERE loaiDichVu IN ('KHAM','KHAM_BENH') AND hoatDong=1 AND isDeleted=0 ORDER BY id");
                UUID phien=UUID.randomUUID(),lienKet=UUID.randomUUID();
                var nguCanh=new PhanQuyenNguCanh(maNhanVien,maVaiTro,"RECEPTIONIST",coSo,khoa,phien);
                var nguoiThucHien=new KiemToanTacNhanNguCanh(maNhanVien,maVaiTro,"RECEPTIONIST",coSo,khoa,"SQL-REG-REPAIR",lienKet);
                var nhanVien=new NhanVien();nhanVien.setId(maNhanVien);var vaiTro=new VaiTro();vaiTro.setId(maVaiTro);vaiTro.setTenVaiTro("RECEPTIONIST");
                var cacNhanVien=(INhanVienRepository)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{INhanVienRepository.class},(p,m,a)->switch(m.getName()){
                    case "findTheoId"->Optional.of(nhanVien);case "getVaiTroDaPhanCong"->List.of(vaiTro);case "getPhamViLamViecDaPhanCong"->List.of(new NhanVienWorkPhamVi(coSo,"TEST",khoa,"TEST"));default->throw new UnsupportedOperationException(m.getName());});
                IHeThongRepository heThong=new IHeThongRepository(){
                    public List<MaTranPhanQuyen> getMaTranQuyenTheoVaiTro(int id){return List.of(grant(maVaiTro,"PATIENT",HanhDongQuyen.SUA),grant(maVaiTro,"RECEPTION",HanhDongQuyen.TAO));}
                    public Optional<String> getGiaTriThamSoHeThong(String key){return Optional.empty();}
                };
                var auth=new PhanQuyenDichVu(id->Optional.of(new ITraCuuPhienHoatDong.ActiveSession(phien,maNhanVien,maVaiTro,"RECEPTIONIST",coSo,khoa,true,true,true)),cacNhanVien,heThong);
                var nguonKetNoi=new JdbcConnectionProvider(quanLyGiaoDich);
                var cacBenhNhan=new BenhNhanRepository(nguonKetNoi);var cacThe=new BaoHiemRepository(nguonKetNoi);
                var benhNhan=cacBenhNhan.findTheoIdTrongPhamVi(maBenhNhan2,coSo,khoa).orElseThrow();
                var the=cacThe.findBaoHiemMoiNhatTheoBenhNhan(maBenhNhan2).orElseThrow();assertTrue(the.getId()>0);
                var kiemToan=new KiemToanWriteRepository(nguonKetNoi,SqlConnection::getConnection);
                var boXuLy=new RegisterBenhNhanHandler(cacBenhNhan,new BenhNhanCoSoRepository(nguonKetNoi),cacThe,
                        new PhongKhamRepository(nguonKetNoi),new TiepDonHangDoiRepository(nguonKetNoi),quanLyGiaoDich,kiemToan,auth,new ChiDinhDichVuRepository(nguonKetNoi));
                var ketQua=boXuLy.handle(new RegisterBenhNhanCommand(benhNhan,the,phong,maDichVu,"Khám bệnh","SQL rollback verification",DoiTuongKham.THU_PHI,false,maNhanVien,nguCanh,nguoiThucHien));
                assertTrue(ketQua.isSuccess(),()->ketQua.getError().map(e->e.ma()).orElse("No result"));
                int luotKham=ketQua.valueOrThrow().idLuotKham();assertTrue(luotKham>0);
                assertTrue(new PhieuDangKyKhamRepository(nguonKetNoi).getPhieuDangKyKhamTheoLuotKham(luotKham,coSo,khoa).orElseThrow().hasConfirmedPrice());
                try(var lenhTruyVan=ketNoi.prepareStatement("SELECT COUNT(*) FROM NhatKyHeThong WHERE correlationId=? AND hanhDong IN ('PATIENT_UPDATED','INSURANCE_UPDATED','VISIT_REGISTERED')")){
                    lenhTruyVan.setObject(1,lienKet);try(ResultSet r=lenhTruyVan.executeQuery()){r.next();assertEquals(3,r.getInt(1));}
                }
            } finally {ketNoi.rollback();hienTai.remove();}
        }
    }
    private static int scalar(Connection c,String sql)throws SQLException{try(Statement s=c.createStatement();ResultSet r=s.executeQuery(sql)){if(!r.next())throw new SQLException("Thiếu danh mục kiểm thử");return r.getInt(1);}}
    private static MaTranPhanQuyen grant(int role,String module,HanhDongQuyen action){var g=new MaTranPhanQuyen();g.setMaVaiTro(role);g.setPhanHe(module);g.setHanhDong(action);g.setPhamViDuLieu(PhamViDuLieu.KHOA_PHONG);g.setDuocPhep(true);return g;}
}
