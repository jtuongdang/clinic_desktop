package vn.clinicmanagement.web.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import vn.clinicmanagement.application.appointment.handler.LichHenTiepDonHandler;
import vn.clinicmanagement.application.auth.authenticate.AuthenticateNguoiDungHandler;
import vn.clinicmanagement.application.auth.complete.CompleteDangNhapPhienHandler;
import vn.clinicmanagement.application.auth.security.PBKDF2XacMinhMatKhau;
import vn.clinicmanagement.application.authorization.interfaces.ITraCuuPhienHoatDong;
import vn.clinicmanagement.application.authorization.navigation.DieuHuongQuyenHandler;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.billing.handler.PhieuInVienPhiHandler;
import vn.clinicmanagement.application.billing.record.RecordThanhToanHandler;
import vn.clinicmanagement.application.billing.refund.RecordHoanTraHandler;
import vn.clinicmanagement.application.reception.get.GetHoatDongTiepDonPhongHandler;
import vn.clinicmanagement.application.reception.get.GetPhieuDangKyKhamHandler;
import vn.clinicmanagement.application.reception.register.RegisterBenhNhanHandler;
import vn.clinicmanagement.application.reception.search.SearchBenhNhanHandler;
import vn.clinicmanagement.infrastructure.persistence.benhnhan.BaoHiemRepository;
import vn.clinicmanagement.infrastructure.persistence.benhnhan.BenhNhanCoSoRepository;
import vn.clinicmanagement.infrastructure.persistence.benhnhan.BenhNhanRepository;
import vn.clinicmanagement.infrastructure.persistence.coso.PhongKhamRepository;
import vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.ChiDinhDichVuRepository;
import vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.KiemTraPhamViGhiCanLamSang;
import vn.clinicmanagement.infrastructure.persistence.dichvu.xetnghiem.XetNghiemRepository;
import vn.clinicmanagement.infrastructure.persistence.donthuoc.DonThuocRepository;
import vn.clinicmanagement.infrastructure.persistence.hethong.HeThongRepository;
import vn.clinicmanagement.infrastructure.persistence.hethong.KiemToanWriteRepository;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.khambenh.LuotKhamRepository;
import vn.clinicmanagement.infrastructure.persistence.khambenh.hangdoi.KhamBenhHangDoiRepository;
import vn.clinicmanagement.infrastructure.persistence.kho.nhacungcap.PhieuNhapNhaCungCapRepository;
import vn.clinicmanagement.infrastructure.persistence.kho.nhathuoc.NhaThuocDanhSachRepository;
import vn.clinicmanagement.infrastructure.persistence.kho.nhathuoc.PhieuXuatLeRepository;
import vn.clinicmanagement.infrastructure.persistence.kho.tonkho.KhoRepository;
import vn.clinicmanagement.infrastructure.persistence.tutruc.TuTrucRepository;
import vn.clinicmanagement.infrastructure.persistence.nhansu.NhanVienRepository;
import vn.clinicmanagement.infrastructure.handlers.UngDungHandlerFactory;
import vn.clinicmanagement.infrastructure.persistence.tiepdon.PhieuDangKyKhamRepository;
import vn.clinicmanagement.infrastructure.persistence.tiepdon.hangdoi.TiepDonHangDoiRepository;
import vn.clinicmanagement.infrastructure.persistence.vienphi.hoadon.HoaDonRepository;
import vn.clinicmanagement.infrastructure.persistence.vienphi.thanhtoan.PhieuInVienPhiRepository;
import vn.clinicmanagement.infrastructure.persistence.vienphi.thanhtoan.ThongTinVienPhiTheoLuotKhamRepository;
import vn.clinicmanagement.web.security.HisAuthFilter;

import java.time.Clock;
import java.util.Optional;

@Configuration
public class ClinicBeansConfig {

    @Value("${clinic.cors.allowed-origins}")
    private String allowedOrigins;

    @Bean
    public JdbcGiaoDichQuanLy jdbcGiaoDichQuanLy() {
        return new JdbcGiaoDichQuanLy();
    }

    @Bean
    public JdbcConnectionProvider jdbcConnectionProvider(JdbcGiaoDichQuanLy txManager) {
        return new JdbcConnectionProvider(txManager);
    }

    @Bean
    public BenhNhanRepository benhNhanRepository(JdbcConnectionProvider connections) {
        return new BenhNhanRepository(connections);
    }

    @Bean
    public NhanVienRepository nhanVienRepository(JdbcConnectionProvider connections) {
        return new NhanVienRepository(connections);
    }

    @Bean
    public KiemToanWriteRepository kiemToanWriteRepository(JdbcConnectionProvider connections) {
        return new KiemToanWriteRepository(connections, SqlConnection::getConnection);
    }

    @Bean
    public HeThongRepository heThongRepository(JdbcConnectionProvider connections) {
        return new HeThongRepository(connections);
    }

    @Bean
    public AuthenticateNguoiDungHandler authenticateNguoiDungHandler(
            NhanVienRepository employees,
            JdbcGiaoDichQuanLy txManager,
            KiemToanWriteRepository auditWritePort) {
        return new AuthenticateNguoiDungHandler(
                employees, employees, new PBKDF2XacMinhMatKhau(), txManager, auditWritePort, Clock.systemUTC());
    }

    @Bean
    public CompleteDangNhapPhienHandler completeDangNhapPhienHandler(
            NhanVienRepository employees,
            JdbcGiaoDichQuanLy txManager,
            KiemToanWriteRepository auditWritePort) {
        return new CompleteDangNhapPhienHandler(employees, txManager, auditWritePort, Clock.systemUTC());
    }

    @Bean
    public DieuHuongQuyenHandler dieuHuongQuyenHandler(HeThongRepository systemRepository) {
        return new DieuHuongQuyenHandler(systemRepository);
    }

    @Bean
    public PhanQuyenDichVu phanQuyenDichVu(NhanVienRepository employees, HeThongRepository systemRepository) {
        ITraCuuPhienHoatDong activeSessionPort = sessionId -> {
            var ctx = HisAuthFilter.currentContext();
            if (ctx == null || sessionId == null || !sessionId.equals(ctx.idPhien())) {
                return Optional.empty();
            }
            return Optional.of(new ITraCuuPhienHoatDong.ActiveSession(
                    ctx.idPhien(), ctx.idNhanVien(), ctx.idVaiTro(), ctx.maVaiTro(),
                    ctx.idCoSo(), ctx.idKhoa(), true, true, true));
        };
        return new PhanQuyenDichVu(activeSessionPort, employees, systemRepository);
    }

    @Bean
    public RegisterBenhNhanHandler registerBenhNhanHandler(
            JdbcConnectionProvider connections,
            JdbcGiaoDichQuanLy txManager,
            KiemToanWriteRepository auditRepo,
            PhanQuyenDichVu authService) {
        return new RegisterBenhNhanHandler(
                new BenhNhanRepository(connections),
                new BenhNhanCoSoRepository(connections),
                new BaoHiemRepository(connections),
                new PhongKhamRepository(connections),
                new TiepDonHangDoiRepository(connections),
                txManager,
                auditRepo,
                authService,
                new ChiDinhDichVuRepository(connections),
                new HoaDonRepository(connections));
    }

    @Bean
    public SearchBenhNhanHandler searchBenhNhanHandler(
            JdbcConnectionProvider connections,
            PhanQuyenDichVu authService,
            KiemToanWriteRepository auditRepo) {
        return new SearchBenhNhanHandler(
                new BenhNhanRepository(connections),
                new BaoHiemRepository(connections),
                authService,
                auditRepo);
    }

    @Bean
    public GetHoatDongTiepDonPhongHandler getHoatDongTiepDonPhongHandler(
            JdbcConnectionProvider connections,
            PhanQuyenDichVu authService,
            KiemToanWriteRepository auditRepo) {
        return new GetHoatDongTiepDonPhongHandler(new PhongKhamRepository(connections), authService, auditRepo);
    }

    @Bean
    public GetPhieuDangKyKhamHandler getPhieuDangKyKhamHandler(
            JdbcConnectionProvider connections,
            PhanQuyenDichVu authService,
            KiemToanWriteRepository auditRepo) {
        return new GetPhieuDangKyKhamHandler(new PhieuDangKyKhamRepository(connections), authService, auditRepo);
    }

    @Bean
    public LichHenTiepDonHandler lichHenTiepDonHandler(PhanQuyenDichVu authService) {
        LichHenTiepDonHandler handler = UngDungHandlerFactory.getLichHenTiepDonHandler();
        handler.ganPhanQuyen(authService);
        handler.ganNguCanhHienTai(HisAuthFilter::currentContext);
        return handler;
    }

    @Bean
    public HoaDonRepository hoaDonRepository(JdbcConnectionProvider connections) {
        return new HoaDonRepository(connections);
    }

    @Bean
    public ThongTinVienPhiTheoLuotKhamRepository thongTinVienPhiRepository(JdbcConnectionProvider connections) {
        return new ThongTinVienPhiTheoLuotKhamRepository(connections);
    }

    @Bean
    public RecordThanhToanHandler recordThanhToanHandler(
            HoaDonRepository invoiceRepo,
            KiemToanWriteRepository auditRepo,
            JdbcGiaoDichQuanLy txManager,
            PhanQuyenDichVu authService) {
        RecordThanhToanHandler h = new RecordThanhToanHandler(invoiceRepo, auditRepo, txManager);
        h.ganPhanQuyen(authService);
        h.ganNguCanhHienTai(HisAuthFilter::currentContext);
        return h;
    }

    @Bean
    public RecordHoanTraHandler recordHoanTraHandler(
            HoaDonRepository invoiceRepo,
            KiemToanWriteRepository auditRepo,
            JdbcGiaoDichQuanLy txManager,
            PhanQuyenDichVu authService) {
        RecordHoanTraHandler h = new RecordHoanTraHandler(invoiceRepo, auditRepo, txManager);
        h.ganPhanQuyen(authService);
        h.ganNguCanhHienTai(HisAuthFilter::currentContext);
        return h;
    }

    @Bean
    public PhieuInVienPhiHandler phieuInVienPhiHandler() {
        return UngDungHandlerFactory.getPhieuInVienPhiHandler();
    }

    @Bean
    public KhamBenhHangDoiRepository khamBenhHangDoiRepository(JdbcConnectionProvider connections) {
        return new KhamBenhHangDoiRepository(connections);
    }

    @Bean
    public LuotKhamRepository luotKhamRepository(JdbcConnectionProvider connections) {
        return new LuotKhamRepository(connections);
    }

    @Bean
    public DonThuocRepository donThuocRepository(JdbcConnectionProvider connections) {
        return new DonThuocRepository(connections);
    }

    @Bean
    public ChiDinhDichVuRepository chiDinhDichVuRepository(JdbcConnectionProvider connections) {
        return new ChiDinhDichVuRepository(connections);
    }

    @Bean
    public KhoRepository khoRepository(JdbcConnectionProvider connections) {
        return new KhoRepository(connections);
    }

    @Bean
    public KiemTraPhamViGhiCanLamSang kiemTraPhamViGhiCanLamSang(
            JdbcConnectionProvider connections,
            PhanQuyenDichVu authService) {
        return new KiemTraPhamViGhiCanLamSang(connections, authService);
    }

    @Bean
    public XetNghiemRepository xetNghiemRepository(
            JdbcConnectionProvider connections,
            JdbcGiaoDichQuanLy txManager,
            KiemTraPhamViGhiCanLamSang writeScope) {
        return new XetNghiemRepository(true, connections, txManager, writeScope);
    }

    @Bean
    public NhaThuocDanhSachRepository nhaThuocDanhSachRepository(JdbcConnectionProvider connections) {
        return new NhaThuocDanhSachRepository(connections);
    }

    @Bean
    public PhieuXuatLeRepository phieuXuatLeRepository(
            JdbcConnectionProvider connections,
            JdbcGiaoDichQuanLy txManager,
            PhanQuyenDichVu authService) {
        return new PhieuXuatLeRepository(connections, txManager, authService);
    }

    @Bean
    public PhieuNhapNhaCungCapRepository phieuNhapNhaCungCapRepository(
            JdbcConnectionProvider connections,
            JdbcGiaoDichQuanLy txManager,
            KiemToanWriteRepository auditRepo,
            PhanQuyenDichVu authService) {
        return new PhieuNhapNhaCungCapRepository(connections, txManager, auditRepo, authService);
    }

    @Bean
    public TuTrucRepository tuTrucRepository(
            JdbcConnectionProvider connections,
            JdbcGiaoDichQuanLy txManager,
            KiemToanWriteRepository auditRepo,
            PhanQuyenDichVu authService) {
        return new TuTrucRepository(connections, txManager, auditRepo, authService);
    }

    @Bean
    public WebMvcConfigurer corsConfigurer() {
        return new WebMvcConfigurer() {
            @Override
            public void addCorsMappings(CorsRegistry registry) {
                registry.addMapping("/api/**")
                        .allowedOriginPatterns("http://localhost:*", "http://127.0.0.1:*")
                        .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                        .allowedHeaders("*")
                        .exposedHeaders("X-Total-Count")
                        .allowCredentials(true);
            }
        };
    }
}
