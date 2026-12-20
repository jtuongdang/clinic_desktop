package vn.clinicmanagement.desktop.modules.reception;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.interfaces.ITraCuuPhienHoatDong;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.reception.get.GetHoatDongTiepDonPhongQuery;
import vn.clinicmanagement.application.reception.get.GetTiepDonHangDoiQuery;
import vn.clinicmanagement.application.reception.search.SearchBenhNhanQuery;
import vn.clinicmanagement.domain.facility.PhongKham;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.nhansu.NhanVienRepository;
import vn.clinicmanagement.infrastructure.persistence.hethong.KiemToanWriteRepository;
import vn.clinicmanagement.infrastructure.persistence.hethong.HeThongRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TiepDonCompositionRootTest {

    @BeforeAll
    static void setUpHeadless() {
        System.setProperty("java.awt.headless", "true");
    }

    @Test
    void constructsAllHandlersWithSharedInfrastructure() {
        JdbcGiaoDichQuanLy giaoDich = new JdbcGiaoDichQuanLy();
        JdbcConnectionProvider nguonKetNoi = new JdbcConnectionProvider(giaoDich);
        KiemToanWriteRepository kiemToan = new KiemToanWriteRepository(nguonKetNoi, () -> {
            throw new UnsupportedOperationException("Synthetic in-memory test; clinicDb connection forbidden");
        });

        ITraCuuPhienHoatDong congPhien = sessionId -> Optional.empty();
        NhanVienRepository cacNhanVien = new NhanVienRepository(nguonKetNoi);
        HeThongRepository heThong = new HeThongRepository(nguonKetNoi);
        PhanQuyenDichVu authz = new PhanQuyenDichVu(congPhien, cacNhanVien, heThong);

        TiepDonCompositionRoot goc = new TiepDonCompositionRoot(
                giaoDich, nguonKetNoi, kiemToan, authz);

        assertNotNull(goc.registerPatientHandler());
        assertNotNull(goc.getRegisterPatientHandler());
        assertNotNull(goc.searchPatientsHandler());
        assertNotNull(goc.getSearchPatientsHandler());
        assertNotNull(goc.getReceptionQueueHandler());
        assertNotNull(goc.getGetReceptionQueueHandler());
        assertNotNull(goc.getActiveReceptionRoomsHandler());
        assertNotNull(goc.getGetActiveReceptionRoomsHandler());
        assertNotNull(goc.serviceRepository());
        assertNotNull(goc.getServiceRepository());

        assertSame(giaoDich, goc.transactionManager());
        assertSame(giaoDich, goc.getTransactionManager());
        assertSame(nguonKetNoi, goc.connectionProvider());
        assertSame(nguonKetNoi, goc.getConnectionProvider());
        assertSame(kiemToan, goc.auditRepository());
        assertSame(kiemToan, goc.getAuditRepository());
        assertSame(authz, goc.authorizationService());
        assertSame(authz, goc.getAuthorizationService());
    }

    @Test
    void defaultConstructorAssemblesAllHandlers() {
        TiepDonCompositionRoot goc = new TiepDonCompositionRoot();

        assertNotNull(goc.registerPatientHandler());
        assertNotNull(goc.searchPatientsHandler());
        assertNotNull(goc.getReceptionQueueHandler());
        assertNotNull(goc.getActiveReceptionRoomsHandler());
        assertNotNull(goc.transactionManager());
        assertNotNull(goc.connectionProvider());
        assertNotNull(goc.auditRepository());
        assertNotNull(goc.authorizationService());
    }

    @Test
    void factoryMethodsAssembleAllHandlers() {
        ITraCuuPhienHoatDong congPhien = sessionId -> Optional.empty();
        TiepDonCompositionRoot goc = new TiepDonCompositionRoot(congPhien);

        assertNotNull(goc.registerPatientHandler());
        assertNotNull(goc.searchPatientsHandler());
        assertNotNull(goc.getReceptionQueueHandler());
        assertNotNull(goc.getActiveReceptionRoomsHandler());
    }

    @Test
    void handlersEnforceDefaultDenyAuthorizationWithoutSession() {
        JdbcGiaoDichQuanLy giaoDich = new JdbcGiaoDichQuanLy();
        JdbcConnectionProvider nguonKetNoi = new JdbcConnectionProvider(giaoDich);
        KiemToanWriteRepository kiemToan = new KiemToanWriteRepository(nguonKetNoi, () -> {
            throw new UnsupportedOperationException("Synthetic in-memory test; clinicDb connection forbidden");
        });

        // Cổng phiên mặc định từ chối (không tìm thấy phiên đang hoạt động).
        ITraCuuPhienHoatDong congPhien = sessionId -> Optional.empty();
        NhanVienRepository cacNhanVien = new NhanVienRepository(nguonKetNoi);
        HeThongRepository heThong = new HeThongRepository(nguonKetNoi);
        PhanQuyenDichVu authz = new PhanQuyenDichVu(congPhien, cacNhanVien, heThong);

        TiepDonCompositionRoot goc = new TiepDonCompositionRoot(giaoDich, nguonKetNoi, kiemToan, authz);

        // Đánh giá phải từ chối an toàn nếu phiên không hợp lệ.
        PhanQuyenNguCanh khongHopLeNguCanh = new PhanQuyenNguCanh(
                10, 2, "RECEPTIONIST", 1, 1, UUID.randomUUID());

        KetQua<?> ketQuaCacPhong = goc.getActiveReceptionRoomsHandler().handle(
                new GetHoatDongTiepDonPhongQuery(khongHopLeNguCanh, null));
        assertTrue(ketQuaCacPhong.isFailure());
        assertEquals("AUTHORIZATION_DENIED", ketQuaCacPhong.getError().orElseThrow().ma());

        KetQua<?> ketQuaHangDoi = goc.getReceptionQueueHandler().handle(
                new GetTiepDonHangDoiQuery(LocalDate.now(), khongHopLeNguCanh, null));
        assertTrue(ketQuaHangDoi.isFailure());
        assertEquals("AUTHORIZATION_DENIED", ketQuaHangDoi.getError().orElseThrow().ma());

        KetQua<?> ketQuaTimKiem = goc.searchPatientsHandler().handle(
                new SearchBenhNhanQuery("0123456789", khongHopLeNguCanh, null));
        assertTrue(ketQuaTimKiem.isFailure());
        assertEquals("AUTHORIZATION_DENIED", ketQuaTimKiem.getError().orElseThrow().ma());
    }

    @Test
    void defaultRootWithoutActiveSessionPortDeniesProtectedHandlersWithMatchingActorContexts() {
        TiepDonCompositionRoot goc = new TiepDonCompositionRoot();

        UUID maPhien = UUID.randomUUID();
        PhanQuyenNguCanh xacThucNguCanh = new PhanQuyenNguCanh(
                10, 2, "RECEPTIONIST", 1, 1, maPhien);

        KetQua<?> ketQuaCacPhong = goc.getActiveReceptionRoomsHandler().handle(
                new GetHoatDongTiepDonPhongQuery(xacThucNguCanh, null));
        assertTrue(ketQuaCacPhong.isFailure());
        assertEquals("AUTHORIZATION_DENIED", ketQuaCacPhong.getError().orElseThrow().ma());

        KetQua<?> ketQuaHangDoi = goc.getReceptionQueueHandler().handle(
                new GetTiepDonHangDoiQuery(LocalDate.now(), xacThucNguCanh, null));
        assertTrue(ketQuaHangDoi.isFailure());
        assertEquals("AUTHORIZATION_DENIED", ketQuaHangDoi.getError().orElseThrow().ma());

        KetQua<?> ketQuaTimKiem = goc.searchPatientsHandler().handle(
                new SearchBenhNhanQuery("0123456789", xacThucNguCanh, null));
        assertTrue(ketQuaTimKiem.isFailure());
        assertEquals("AUTHORIZATION_DENIED", ketQuaTimKiem.getError().orElseThrow().ma());
    }
}
