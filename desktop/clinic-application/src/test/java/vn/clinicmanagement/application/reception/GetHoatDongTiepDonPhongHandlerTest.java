package vn.clinicmanagement.application.reception;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;

import vn.clinicmanagement.application.reception.get.GetHoatDongTiepDonPhongHandler;
import vn.clinicmanagement.application.reception.get.GetHoatDongTiepDonPhongQuery;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.authorization.interfaces.ITraCuuPhienHoatDong;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.domain.common.enums.PhamViDuLieu;
import vn.clinicmanagement.domain.facility.PhongKham;
import vn.clinicmanagement.domain.identity.NhanVien;
import vn.clinicmanagement.domain.identity.NhanVienWorkPhamVi;
import vn.clinicmanagement.domain.identity.VaiTro;
import vn.clinicmanagement.domain.repositories.INhanVienRepository;
import vn.clinicmanagement.domain.repositories.IPhongKhamRepository;
import vn.clinicmanagement.domain.repositories.IHeThongRepository;
import vn.clinicmanagement.domain.system.MaTranPhanQuyen;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class GetHoatDongTiepDonPhongHandlerTest {
    private static final int MA_NHAN_VIEN = 42;
    private static final int MA_VAI_TRO_THANH_VIEN = 5;
    private static final String MA_VAI_TRO = "RECEPTIONIST";
    private static final int MA_CO_SO = 10;
    private static final int MA_KHOA = 20;
    private static final String MA_MAY_TRAM = "ws-reception-01";
    private static final UUID MA_PHIEN = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID MA_LIEN_KET = UUID.fromString("22222222-2222-2222-2222-222222222222");

    private FakePhongKhamRepository cacPhongKhoLuuTruThanhVien;
    private FakeAuditWritePort congKiemToanThanhVien;
    private AuthorizationFixture xacThucDuLieuKiemThu;
    private GetHoatDongTiepDonPhongHandler boXuLyThanhVien;

    @BeforeEach
    void setUp() {
        cacPhongKhoLuuTruThanhVien = new FakePhongKhamRepository();
        congKiemToanThanhVien = new FakeAuditWritePort();
        xacThucDuLieuKiemThu = new AuthorizationFixture();
        boXuLyThanhVien = new GetHoatDongTiepDonPhongHandler(cacPhongKhoLuuTruThanhVien, xacThucDuLieuKiemThu.phanQuyenDichVuThanhVien, congKiemToanThanhVien);
    }

    @Test
    void handleNullQueryReturnsRoomCatalogFailedWithoutInvokingDependencies() {
        KetQua<List<PhongKham>> ketQua = boXuLyThanhVien.handle(null);

        assertTrue(ketQua.isFailure());
        assertFalse(ketQua.isSuccess());
        assertTrue(ketQua.getError().isPresent());
        assertEquals("ROOM_CATALOG_FAILED", ketQua.getError().get().ma());
        assertEquals("Không thể tải danh sách phòng khám.", ketQua.getError().get().thongDiep());

        assertEquals(0, cacPhongKhoLuuTruThanhVien.soLuongLanGoi);
        assertTrue(congKiemToanThanhVien.docLapCacBanGhi.isEmpty());
        assertTrue(congKiemToanThanhVien.hienTaiGiaoDichCacBanGhi.isEmpty());
    }

    @Test
    void handleMismatchedActorContextRecordsDeniedAuditAndReturnsAuthorizationDenied() {
        PhanQuyenNguCanh xacThucNguCanh = new PhanQuyenNguCanh(
                999, MA_VAI_TRO_THANH_VIEN, MA_VAI_TRO, MA_CO_SO, MA_KHOA, MA_PHIEN);
        KiemToanTacNhanNguCanh nguoiThucHienNguCanh = new KiemToanTacNhanNguCanh(
                MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, MA_VAI_TRO, MA_CO_SO, MA_KHOA, MA_MAY_TRAM, MA_LIEN_KET);
        GetHoatDongTiepDonPhongQuery truyVan = new GetHoatDongTiepDonPhongQuery(xacThucNguCanh, nguoiThucHienNguCanh);

        KetQua<List<PhongKham>> ketQua = boXuLyThanhVien.handle(truyVan);

        assertTrue(ketQua.isFailure());
        assertEquals("AUTHORIZATION_DENIED", ketQua.getError().orElseThrow().ma());
        assertEquals("Không được phép xem danh mục phòng trong phiên hiện tại.", ketQua.getError().get().thongDiep());

        assertEquals(0, cacPhongKhoLuuTruThanhVien.soLuongLanGoi);
        assertEquals(1, congKiemToanThanhVien.docLapCacBanGhi.size());

        HeThongKiemToanNhapLieu kiemToanBanGhi = congKiemToanThanhVien.docLapCacBanGhi.get(0);
        assertEquals(KiemToanHanhDongMa.AUTH_ACCESS_DENIED, kiemToanBanGhi.maHanhDong());
        assertEquals(KiemToanKetQua.DENIED, kiemToanBanGhi.ketQua());
        assertEquals(KiemToanLyDoMa.AUTH_FORBIDDEN, kiemToanBanGhi.maLyDo());
        assertEquals(MA_NHAN_VIEN, kiemToanBanGhi.idNhanVienTacDong());
        assertEquals(MA_VAI_TRO, kiemToanBanGhi.maVaiTro());
        assertEquals(MA_CO_SO, kiemToanBanGhi.idCoSo());
        assertEquals(MA_KHOA, kiemToanBanGhi.idKhoa());
        assertEquals(MA_LIEN_KET, kiemToanBanGhi.maTuongQuan());
        assertEquals(MA_MAY_TRAM, kiemToanBanGhi.idMayTram());
    }

    @Test
    void handleMismatchedRoleCodeRecordsDeniedAuditAndReturnsAuthorizationDenied() {
        PhanQuyenNguCanh xacThucNguCanh = new PhanQuyenNguCanh(
                MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, "DOCTOR", MA_CO_SO, MA_KHOA, MA_PHIEN);
        KiemToanTacNhanNguCanh nguoiThucHienNguCanh = new KiemToanTacNhanNguCanh(
                MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, MA_VAI_TRO, MA_CO_SO, MA_KHOA, MA_MAY_TRAM, MA_LIEN_KET);
        GetHoatDongTiepDonPhongQuery truyVan = new GetHoatDongTiepDonPhongQuery(xacThucNguCanh, nguoiThucHienNguCanh);

        KetQua<List<PhongKham>> ketQua = boXuLyThanhVien.handle(truyVan);

        assertTrue(ketQua.isFailure());
        assertEquals("AUTHORIZATION_DENIED", ketQua.getError().orElseThrow().ma());
        assertEquals(0, cacPhongKhoLuuTruThanhVien.soLuongLanGoi);
        assertEquals(1, congKiemToanThanhVien.docLapCacBanGhi.size());
        assertEquals(KiemToanLyDoMa.AUTH_FORBIDDEN, congKiemToanThanhVien.docLapCacBanGhi.get(0).maLyDo());
    }

    @Test
    void handleMismatchedFacilityRecordsDeniedAuditAndReturnsAuthorizationDenied() {
        PhanQuyenNguCanh xacThucNguCanh = new PhanQuyenNguCanh(
                MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, MA_VAI_TRO, 999, MA_KHOA, MA_PHIEN);
        KiemToanTacNhanNguCanh nguoiThucHienNguCanh = new KiemToanTacNhanNguCanh(
                MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, MA_VAI_TRO, MA_CO_SO, MA_KHOA, MA_MAY_TRAM, MA_LIEN_KET);
        GetHoatDongTiepDonPhongQuery truyVan = new GetHoatDongTiepDonPhongQuery(xacThucNguCanh, nguoiThucHienNguCanh);

        KetQua<List<PhongKham>> ketQua = boXuLyThanhVien.handle(truyVan);

        assertTrue(ketQua.isFailure());
        assertEquals("AUTHORIZATION_DENIED", ketQua.getError().orElseThrow().ma());
        assertEquals(0, cacPhongKhoLuuTruThanhVien.soLuongLanGoi);
        assertEquals(1, congKiemToanThanhVien.docLapCacBanGhi.size());
    }

    @Test
    void handleMismatchedDepartmentRecordsDeniedAuditAndReturnsAuthorizationDenied() {
        PhanQuyenNguCanh xacThucNguCanh = new PhanQuyenNguCanh(
                MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, MA_VAI_TRO, MA_CO_SO, 999, MA_PHIEN);
        KiemToanTacNhanNguCanh nguoiThucHienNguCanh = new KiemToanTacNhanNguCanh(
                MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, MA_VAI_TRO, MA_CO_SO, MA_KHOA, MA_MAY_TRAM, MA_LIEN_KET);
        GetHoatDongTiepDonPhongQuery truyVan = new GetHoatDongTiepDonPhongQuery(xacThucNguCanh, nguoiThucHienNguCanh);

        KetQua<List<PhongKham>> ketQua = boXuLyThanhVien.handle(truyVan);

        assertTrue(ketQua.isFailure());
        assertEquals("AUTHORIZATION_DENIED", ketQua.getError().orElseThrow().ma());
        assertEquals(0, cacPhongKhoLuuTruThanhVien.soLuongLanGoi);
        assertEquals(1, congKiemToanThanhVien.docLapCacBanGhi.size());
    }

    @Test
    void handleUnauthorizedDecisionRecordsDeniedAuditAndReturnsAuthorizationDenied() {
        xacThucDuLieuKiemThu.daCapQuyen = false;
        GetHoatDongTiepDonPhongQuery truyVan = validQuery();

        KetQua<List<PhongKham>> ketQua = boXuLyThanhVien.handle(truyVan);

        assertTrue(ketQua.isFailure());
        assertEquals("AUTHORIZATION_DENIED", ketQua.getError().orElseThrow().ma());
        assertEquals(0, cacPhongKhoLuuTruThanhVien.soLuongLanGoi);
        assertEquals(1, congKiemToanThanhVien.docLapCacBanGhi.size());

        HeThongKiemToanNhapLieu banGhi = congKiemToanThanhVien.docLapCacBanGhi.get(0);
        assertEquals(KiemToanHanhDongMa.AUTH_ACCESS_DENIED, banGhi.maHanhDong());
        assertEquals(KiemToanKetQua.DENIED, banGhi.ketQua());
        assertEquals(KiemToanLyDoMa.AUTH_FORBIDDEN, banGhi.maLyDo());
    }

    @Test
    void handleScopeMismatchDecisionRecordsScopeMismatchReasonCode() {
        xacThucDuLieuKiemThu.cacPhamViThanhVien = List.of(new NhanVienWorkPhamVi(MA_CO_SO + 1, "Other Facility", MA_KHOA, "Dept"));
        GetHoatDongTiepDonPhongQuery truyVan = validQuery();

        KetQua<List<PhongKham>> ketQua = boXuLyThanhVien.handle(truyVan);

        assertTrue(ketQua.isFailure());
        assertEquals("AUTHORIZATION_DENIED", ketQua.getError().orElseThrow().ma());
        assertEquals(0, cacPhongKhoLuuTruThanhVien.soLuongLanGoi);
        assertEquals(1, congKiemToanThanhVien.docLapCacBanGhi.size());

        HeThongKiemToanNhapLieu banGhi = congKiemToanThanhVien.docLapCacBanGhi.get(0);
        assertEquals(KiemToanHanhDongMa.AUTH_ACCESS_DENIED, banGhi.maHanhDong());
        assertEquals(KiemToanKetQua.DENIED, banGhi.ketQua());
        assertEquals(KiemToanLyDoMa.SCOPE_MISMATCH, banGhi.maLyDo());
    }

    @Test
    void handleAuthorizedReceptionistReturnsScopedRoomsAndRecordsCatalogViewSuccessAudit() {
        PhongKham phong1 = new PhongKham();
        phong1.setId(101);
        phong1.setTenPhong("Phòng Khám Nội 1");
        phong1.setMaKhoa(MA_KHOA);
        phong1.setHoatDong(true);

        PhongKham phong2 = new PhongKham();
        phong2.setId(102);
        phong2.setTenPhong("Phòng Khám Ngoại 1");
        phong2.setMaKhoa(MA_KHOA);
        phong2.setHoatDong(true);

        cacPhongKhoLuuTruThanhVien.cacPhongThanhVien = List.of(phong1, phong2);
        GetHoatDongTiepDonPhongQuery truyVan = validQuery();

        KetQua<List<PhongKham>> ketQua = boXuLyThanhVien.handle(truyVan);

        assertTrue(ketQua.isSuccess());
        assertFalse(ketQua.isFailure());
        assertTrue(ketQua.getValue().isPresent());
        List<PhongKham> daTraCacPhong = ketQua.getValue().get();
        assertEquals(2, daTraCacPhong.size());
        assertEquals(101, daTraCacPhong.get(0).getId());
        assertEquals(102, daTraCacPhong.get(1).getId());

        assertEquals(1, cacPhongKhoLuuTruThanhVien.soLuongLanGoi);
        assertEquals(MA_CO_SO, cacPhongKhoLuuTruThanhVien.daGiuMaCoSo);
        assertEquals(MA_KHOA, cacPhongKhoLuuTruThanhVien.daGiuMaKhoa);

        assertEquals(1, congKiemToanThanhVien.docLapCacBanGhi.size());
        HeThongKiemToanNhapLieu banGhi = congKiemToanThanhVien.docLapCacBanGhi.get(0);
        assertEquals(KiemToanHanhDongMa.CATALOG_VIEW, banGhi.maHanhDong());
        assertEquals(KiemToanKetQua.SUCCESS, banGhi.ketQua());
        assertNull(banGhi.maLyDo());
        assertEquals(MA_NHAN_VIEN, banGhi.idNhanVienTacDong());
        assertEquals(MA_VAI_TRO_THANH_VIEN, banGhi.idVaiTro());
        assertEquals(MA_VAI_TRO, banGhi.maVaiTro());
        assertEquals(MA_CO_SO, banGhi.idCoSo());
        assertEquals(MA_KHOA, banGhi.idKhoa());
        assertEquals(MA_MAY_TRAM, banGhi.idMayTram());
        assertEquals(MA_LIEN_KET, banGhi.maTuongQuan());
        assertNotNull(banGhi.thoiDiemPhatSinhUTC());
    }

    @Test
    void handleRepositoryRuntimeExceptionCaughtAndReturnsSafeRoomCatalogFailedWithoutLeakingRawMessage() {
        cacPhongKhoLuuTruThanhVien.loiCanNem = new RuntimeException(
                "SQL Server deadlocked / table locked: connection string jdbc:sqlserver://secret-host:1433;user=sa;pass=secretPass123");
        GetHoatDongTiepDonPhongQuery truyVan = validQuery();

        KetQua<List<PhongKham>> ketQua = boXuLyThanhVien.handle(truyVan);

        assertTrue(ketQua.isFailure());
        assertFalse(ketQua.isSuccess());
        assertTrue(ketQua.getError().isPresent());
        assertEquals("ROOM_CATALOG_FAILED", ketQua.getError().get().ma());
        assertEquals("Không thể tải danh sách phòng khám.", ketQua.getError().get().thongDiep());

        assertFalse(ketQua.getError().get().thongDiep().contains("SQL"));
        assertFalse(ketQua.getError().get().thongDiep().contains("secret-host"));
        assertFalse(ketQua.getError().get().thongDiep().contains("secretPass123"));
        assertFalse(ketQua.getError().get().thongDiep().contains("deadlocked"));

        assertEquals(1, cacPhongKhoLuuTruThanhVien.soLuongLanGoi);
        assertTrue(congKiemToanThanhVien.docLapCacBanGhi.isEmpty(), "No success audit must be written when repository fails");
    }

    @Test
    void handleAuditFailureDuringDenialStillReturnsAuthorizationDeniedSafely() {
        congKiemToanThanhVien.loiKhiGhi = new RuntimeException("synthetic audit store connection drop");
        xacThucDuLieuKiemThu.daCapQuyen = false;
        GetHoatDongTiepDonPhongQuery truyVan = validQuery();

        KetQua<List<PhongKham>> ketQua = boXuLyThanhVien.handle(truyVan);

        assertTrue(ketQua.isFailure());
        assertEquals("AUTHORIZATION_DENIED", ketQua.getError().orElseThrow().ma());
        assertEquals("Không được phép xem danh mục phòng trong phiên hiện tại.", ketQua.getError().get().thongDiep());
    }

    private static GetHoatDongTiepDonPhongQuery validQuery() {
        PhanQuyenNguCanh xacThucNguCanh = new PhanQuyenNguCanh(
                MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, MA_VAI_TRO, MA_CO_SO, MA_KHOA, MA_PHIEN);
        KiemToanTacNhanNguCanh nguoiThucHienNguCanh = new KiemToanTacNhanNguCanh(
                MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, MA_VAI_TRO, MA_CO_SO, MA_KHOA, MA_MAY_TRAM, MA_LIEN_KET);
        return new GetHoatDongTiepDonPhongQuery(xacThucNguCanh, nguoiThucHienNguCanh);
    }

    private static final class FakePhongKhamRepository implements IPhongKhamRepository {
        List<PhongKham> cacPhongThanhVien = List.of();
        RuntimeException loiCanNem;
        int soLuongLanGoi;
        int daGiuMaCoSo = -1;
        int daGiuMaKhoa = -1;

        @Override
        public Optional<PhongKham> findTheoId(int id) {
            return Optional.empty();
        }

        @Override
        public List<PhongKham> getPhongDangHoatDong() {
            return cacPhongThanhVien;
        }

        @Override
        public List<PhongKham> getPhongDangHoatDongTrongPhamVi(int facilityId, int departmentId) {
            soLuongLanGoi++;
            daGiuMaCoSo = facilityId;
            daGiuMaKhoa = departmentId;
            if (loiCanNem != null) {
                throw loiCanNem;
            }
            return cacPhongThanhVien;
        }
    }

    private static final class FakeAuditWritePort implements IKiemToanWriteRepository {
        final List<HeThongKiemToanNhapLieu> hienTaiGiaoDichCacBanGhi = new ArrayList<>();
        final List<HeThongKiemToanNhapLieu> docLapCacBanGhi = new ArrayList<>();
        RuntimeException loiKhiGhi;

        @Override
        public void recordTrongGiaoDichHienTai(HeThongKiemToanNhapLieu entry) {
            if (loiKhiGhi != null) throw loiKhiGhi;
            hienTaiGiaoDichCacBanGhi.add(entry);
        }

        @Override
        public void recordDocLap(HeThongKiemToanNhapLieu entry) {
            if (loiKhiGhi != null) throw loiKhiGhi;
            docLapCacBanGhi.add(entry);
        }

        @Override
        public void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu entry) {
            if (loiKhiGhi != null) throw loiKhiGhi;
        }

        @Override
        public void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu entry) {
            if (loiKhiGhi != null) throw loiKhiGhi;
        }
    }

    private static final class AuthorizationFixture {
        private final PhanQuyenDichVu phanQuyenDichVuThanhVien;
        private boolean daCapQuyen = true;
        private List<NhanVienWorkPhamVi> cacPhamViThanhVien = List.of(
                new NhanVienWorkPhamVi(MA_CO_SO, "Synthetic Facility", MA_KHOA, "Synthetic Dept"));

        private AuthorizationFixture() {
            NhanVien nhanVien = new NhanVien();
            nhanVien.setId(MA_NHAN_VIEN);
            nhanVien.setHoatDong(true);

            VaiTro vaiTro = new VaiTro();
            vaiTro.setId(MA_VAI_TRO_THANH_VIEN);
            vaiTro.setTenVaiTro(MA_VAI_TRO);

            ITraCuuPhienHoatDong congPhien = sessionId -> Optional.of(
                    new ITraCuuPhienHoatDong.ActiveSession(
                            MA_PHIEN, MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, MA_VAI_TRO, MA_CO_SO, MA_KHOA,
                            true, true, true));

            INhanVienRepository nhanVienKhoLuuTru = (INhanVienRepository) Proxy.newProxyInstance(
                    INhanVienRepository.class.getClassLoader(),
                    new Class<?>[]{INhanVienRepository.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "findTheoId" -> Optional.of(nhanVien);
                        case "getVaiTroDaPhanCong" -> List.of(vaiTro);
                        case "getPhamViLamViecDaPhanCong" -> cacPhamViThanhVien;
                        default -> null;
                    });

            IHeThongRepository heThongKhoLuuTru = new IHeThongRepository() {
                @Override
                public List<MaTranPhanQuyen> getMaTranQuyenTheoVaiTro(int roleId) {
                    MaTranPhanQuyen capQuyen = new MaTranPhanQuyen();
                    capQuyen.setMaVaiTro(MA_VAI_TRO_THANH_VIEN);
                    capQuyen.setPhanHe("CATALOG");
                    capQuyen.setHanhDong(HanhDongQuyen.XEM);
                    capQuyen.setPhamViDuLieu(PhamViDuLieu.KHOA_PHONG);
                    capQuyen.setDuocPhep(daCapQuyen);
                    return List.of(capQuyen);
                }

                @Override
                public Optional<String> getGiaTriThamSoHeThong(String key) {
                    return Optional.empty();
                }
            };

            this.phanQuyenDichVuThanhVien = new PhanQuyenDichVu(congPhien, nhanVienKhoLuuTru, heThongKhoLuuTru);
        }
    }
}
