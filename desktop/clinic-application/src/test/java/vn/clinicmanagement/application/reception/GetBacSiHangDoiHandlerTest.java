package vn.clinicmanagement.application.reception;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.authorization.interfaces.ITraCuuPhienHoatDong;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;

import vn.clinicmanagement.application.reception.interfaces.ITiepDonHangDoiBacSiRepository;
import vn.clinicmanagement.application.reception.queue.TiepDonHangDoiMatHang;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;

import vn.clinicmanagement.application.reception.get.GetBacSiHangDoiHandler;
import vn.clinicmanagement.application.reception.get.GetBacSiHangDoiQuery;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.domain.common.enums.PhamViDuLieu;
import vn.clinicmanagement.domain.identity.*;
import vn.clinicmanagement.domain.repositories.INhanVienRepository;
import vn.clinicmanagement.domain.repositories.IHeThongRepository;
import vn.clinicmanagement.domain.system.MaTranPhanQuyen;

import java.lang.reflect.Proxy;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class GetBacSiHangDoiHandlerTest {
    private static final int NHAN_VIEN = 17;
    private static final int VAI_TRO = 4;
    private static final int CO_SO_THANH_VIEN = 3;
    private static final int KHOA_THANH_VIEN = 8;
    private static final String MA_VAI_TRO = "DOCTOR";
    private static final UUID PHIEN = UUID.fromString("a43eeb1d-7e98-4ceb-8b84-903a1fdab203");

    @Test
    void requiresValidCurrentContextsAndExistingReceptionViewGrant() {
        Fixture duLieuKiemThu = new Fixture();
        duLieuKiemThu.cacQuyenThanhVien = List.of(grant("BENH_NHAN"));

        KetQua<List<TiepDonHangDoiMatHang>> denied = duLieuKiemThu.handler().handle(duLieuKiemThu.query());

        assertTrue(denied.isFailure());
        assertTrue(denied.getValue().isEmpty());
        assertEquals(0, duLieuKiemThu.hangDoiCacTruyVan);
        assertEquals(KiemToanHanhDongMa.AUTH_ACCESS_DENIED, duLieuKiemThu.kiemToanThanhVien.cacBanGhiThanhVien.get(0).maHanhDong());

        duLieuKiemThu = new Fixture();
        KetQua<List<TiepDonHangDoiMatHang>> conThieuNguCanh = duLieuKiemThu.handler().handle(
                new GetBacSiHangDoiQuery(null, null, null));
        assertTrue(conThieuNguCanh.isFailure());
        assertEquals(0, duLieuKiemThu.hangDoiCacTruyVan);
        assertTrue(duLieuKiemThu.kiemToanThanhVien.cacBanGhiThanhVien.isEmpty());

        duLieuKiemThu = new Fixture();
        PhanQuyenNguCanh phamViKhongKhop = new PhanQuyenNguCanh(
                NHAN_VIEN, VAI_TRO, MA_VAI_TRO, CO_SO_THANH_VIEN, KHOA_THANH_VIEN + 1, PHIEN);
        KetQua<List<TiepDonHangDoiMatHang>> daCu = duLieuKiemThu.handler().handle(
                new GetBacSiHangDoiQuery(null, phamViKhongKhop, duLieuKiemThu.nguoiThucHienThanhVien));
        assertTrue(daCu.isFailure());
        assertEquals(0, duLieuKiemThu.hangDoiCacTruyVan);
        assertEquals(KiemToanHanhDongMa.AUTH_ACCESS_DENIED, duLieuKiemThu.kiemToanThanhVien.cacBanGhiThanhVien.get(0).maHanhDong());
    }

    @Test
    void queriesExactTeamScopeAndRequestedDateBeforeQueueLevelAudit() {
        Fixture duLieuKiemThu = new Fixture();
        TiepDonHangDoiMatHang phanTu = new TiepDonHangDoiMatHang(51, 72, "BN-SYN-72", "Người bệnh tổng hợp",
                91, "Phòng tổng hợp", 5, "05", "CHO_KHAM", LocalDateTime.of(2026, 11, 6, 8, 30));
        duLieuKiemThu.cacPhanTuThanhVien = List.of(phanTu);
        LocalDate ngay = LocalDate.of(2026, 11, 6);

        KetQua<List<TiepDonHangDoiMatHang>> ketQua = duLieuKiemThu.handler().handle(
                new GetBacSiHangDoiQuery(ngay, duLieuKiemThu.nguCanhThanhVien, duLieuKiemThu.nguoiThucHienThanhVien));

        assertTrue(ketQua.isSuccess());
        assertEquals(List.of(phanTu), ketQua.valueOrThrow());
        assertEquals(List.of("queue", "audit"), duLieuKiemThu.chiDinhThanhVien);
        assertEquals(ngay, duLieuKiemThu.ngayDaYeuCauThanhVien);
        assertEquals(CO_SO_THANH_VIEN, duLieuKiemThu.daYeuCauCoSo);
        assertEquals(KHOA_THANH_VIEN, duLieuKiemThu.daYeuCauKhoa);
        HeThongKiemToanNhapLieu banGhi = duLieuKiemThu.kiemToanThanhVien.cacBanGhiThanhVien.get(0);
        assertEquals(KiemToanHanhDongMa.PATIENT_VIEW, banGhi.maHanhDong());
        assertNull(banGhi.loaiTaiNguyen());
        assertNull(banGhi.idTaiNguyen());
        assertEquals(NHAN_VIEN, banGhi.idNhanVienTacDong());
        assertEquals(CO_SO_THANH_VIEN, banGhi.idCoSo());
        assertEquals(KHOA_THANH_VIEN, banGhi.idKhoa());
    }

    @Test
    void defaultsToCurrentDateAndFailsClosedWhenIndependentAuditFails() {
        Fixture duLieuKiemThu = new Fixture();
        duLieuKiemThu.kiemToanThanhVien.thatBaiThanhVien = new IllegalStateException("synthetic audit failure");

        KetQua<List<TiepDonHangDoiMatHang>> ketQua = duLieuKiemThu.handler().handle(
                new GetBacSiHangDoiQuery(null, duLieuKiemThu.nguCanhThanhVien, duLieuKiemThu.nguoiThucHienThanhVien));

        assertTrue(ketQua.isFailure());
        assertTrue(ketQua.getValue().isEmpty());
        assertEquals(List.of("queue", "audit"), duLieuKiemThu.chiDinhThanhVien);
        assertEquals(LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")), duLieuKiemThu.ngayDaYeuCauThanhVien);
        assertTrue(duLieuKiemThu.kiemToanThanhVien.cacBanGhiThanhVien.isEmpty());
    }

    @Test
    void queryFailureDoesNotWriteSuccessfulReadAudit() {
        Fixture duLieuKiemThu = new Fixture();
        duLieuKiemThu.hangDoiThatBai = new IllegalStateException("synthetic query failure");

        KetQua<List<TiepDonHangDoiMatHang>> ketQua = duLieuKiemThu.handler().handle(duLieuKiemThu.query());

        assertTrue(ketQua.isFailure());
        assertTrue(ketQua.getValue().isEmpty());
        assertEquals(List.of("queue"), duLieuKiemThu.chiDinhThanhVien);
        assertTrue(duLieuKiemThu.kiemToanThanhVien.cacBanGhiThanhVien.isEmpty());
    }

    private static MaTranPhanQuyen grant(String module) {
        MaTranPhanQuyen quyen = new MaTranPhanQuyen();
        quyen.setMaVaiTro(VAI_TRO);
        quyen.setPhanHe(module);
        quyen.setHanhDong(HanhDongQuyen.XEM);
        quyen.setDuocPhep(true);
        quyen.setPhamViDuLieu(PhamViDuLieu.KHOA_PHONG);
        return quyen;
    }

    private static final class Fixture {
        final PhanQuyenNguCanh nguCanhThanhVien = new PhanQuyenNguCanh(
                NHAN_VIEN, VAI_TRO, MA_VAI_TRO, CO_SO_THANH_VIEN, KHOA_THANH_VIEN, PHIEN);
        final KiemToanTacNhanNguCanh nguoiThucHienThanhVien = new KiemToanTacNhanNguCanh(NHAN_VIEN, VAI_TRO, MA_VAI_TRO, CO_SO_THANH_VIEN, KHOA_THANH_VIEN,
                "synthetic-workstation", UUID.randomUUID());
        final List<String> chiDinhThanhVien = new ArrayList<>();
        final TestAudit kiemToanThanhVien = new TestAudit(chiDinhThanhVien);
        List<MaTranPhanQuyen> cacQuyenThanhVien = List.of(grant("TIEP_DON"));
        List<TiepDonHangDoiMatHang> cacPhanTuThanhVien = List.of();
        RuntimeException hangDoiThatBai;
        int hangDoiCacTruyVan;
        int daYeuCauCoSo;
        int daYeuCauKhoa;
        LocalDate ngayDaYeuCauThanhVien;

        final ITiepDonHangDoiBacSiRepository hangDoiThanhVien = (date, facilityId, departmentId) -> {
            chiDinhThanhVien.add("queue");
            hangDoiCacTruyVan++;
            ngayDaYeuCauThanhVien = date;
            daYeuCauCoSo = facilityId;
            daYeuCauKhoa = departmentId;
            if (hangDoiThatBai != null) throw hangDoiThatBai;
            return cacPhanTuThanhVien;
        };
        final PhanQuyenDichVu phanQuyenThanhVien;

        Fixture() {
            NhanVien nhanVien = new NhanVien();
            nhanVien.setId(NHAN_VIEN);
            VaiTro vaiTro = new VaiTro();
            vaiTro.setId(VAI_TRO);
            vaiTro.setTenVaiTro(MA_VAI_TRO);
            INhanVienRepository cacNhanVien = (INhanVienRepository) Proxy.newProxyInstance(
                    INhanVienRepository.class.getClassLoader(), new Class<?>[]{INhanVienRepository.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "findTheoId" -> Optional.of(nhanVien);
                        case "getVaiTroDaPhanCong" -> List.of(vaiTro);
                        case "getPhamViLamViecDaPhanCong" -> List.of(new NhanVienWorkPhamVi(
                                CO_SO_THANH_VIEN, "Synthetic facility", KHOA_THANH_VIEN, "Synthetic department"));
                        default -> defaultValue(method.getReturnType());
                    });
            IHeThongRepository heThong = new IHeThongRepository() {
                @Override public List<MaTranPhanQuyen> getMaTranQuyenTheoVaiTro(int roleId) { return cacQuyenThanhVien; }
                @Override public Optional<String> getGiaTriThamSoHeThong(String key) { return Optional.empty(); }
            };
            phanQuyenThanhVien = new PhanQuyenDichVu(
                    sessionId -> Optional.of(new ITraCuuPhienHoatDong.ActiveSession(
                            PHIEN, NHAN_VIEN, VAI_TRO, MA_VAI_TRO, CO_SO_THANH_VIEN, KHOA_THANH_VIEN, true, true, true)),
                    cacNhanVien, heThong);
        }

        GetBacSiHangDoiHandler handler() { return new GetBacSiHangDoiHandler(hangDoiThanhVien, phanQuyenThanhVien, kiemToanThanhVien); }
        GetBacSiHangDoiQuery query() { return new GetBacSiHangDoiQuery(null, nguCanhThanhVien, nguoiThucHienThanhVien); }

        private static Object defaultValue(Class<?> type) {
            if (!type.isPrimitive()) return null;
            if (type == boolean.class) return false;
            if (type == int.class) return 0;
            if (type == long.class) return 0L;
            return null;
        }
    }

    private static final class TestAudit implements IKiemToanWriteRepository {
        final List<String> chiDinhThanhVien;
        final List<HeThongKiemToanNhapLieu> cacBanGhiThanhVien = new ArrayList<>();
        RuntimeException thatBaiThanhVien;

        TestAudit(List<String> order) { this.chiDinhThanhVien = order; }

        @Override public void recordDocLap(HeThongKiemToanNhapLieu entry) {
            chiDinhThanhVien.add("audit");
            if (thatBaiThanhVien != null) throw thatBaiThanhVien;
            cacBanGhiThanhVien.add(entry);
        }
        @Override public void recordTrongGiaoDichHienTai(HeThongKiemToanNhapLieu entry) { throw new UnsupportedOperationException(); }
        @Override public void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu entry) {
            throw new UnsupportedOperationException();
        }
        @Override public void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu entry) {
            throw new UnsupportedOperationException();
        }
    }
}
