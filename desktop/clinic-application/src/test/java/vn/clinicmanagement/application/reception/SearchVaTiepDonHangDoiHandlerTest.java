package vn.clinicmanagement.application.reception;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.authorization.interfaces.ITraCuuPhienHoatDong;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;

import vn.clinicmanagement.application.reception.queue.PhongKhamPhongHangDoiTongHop;
import vn.clinicmanagement.application.reception.queue.TiepDonHangDoiAnhChup;
import vn.clinicmanagement.application.reception.interfaces.ITiepDonHangDoiRepository;
import vn.clinicmanagement.application.reception.queue.TiepDonHangDoiMatHang;
import vn.clinicmanagement.application.reception.search.BenhNhanSearchMatHang;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;

import vn.clinicmanagement.application.reception.get.GetHoatDongTiepDonPhongHandler;
import vn.clinicmanagement.application.reception.get.GetHoatDongTiepDonPhongQuery;
import vn.clinicmanagement.application.reception.get.GetTiepDonHangDoiHandler;
import vn.clinicmanagement.application.reception.get.GetTiepDonHangDoiQuery;
import vn.clinicmanagement.application.reception.search.SearchBenhNhanHandler;
import vn.clinicmanagement.application.reception.search.SearchBenhNhanQuery;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.domain.common.enums.PhamViDuLieu;
import vn.clinicmanagement.domain.facility.PhongKham;
import vn.clinicmanagement.domain.identity.*;
import vn.clinicmanagement.domain.patient.BaoHiem;
import vn.clinicmanagement.domain.patient.BenhNhan;
import vn.clinicmanagement.domain.repositories.*;
import vn.clinicmanagement.domain.system.MaTranPhanQuyen;

import java.lang.reflect.Proxy;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class SearchVaTiepDonHangDoiHandlerTest {
    private static final int NHAN_VIEN = 17, VAI_TRO = 4, CO_SO_THANH_VIEN = 3, KHOA_THANH_VIEN = 8;
    private static final String MA_VAI_TRO = "RECEPTIONIST";
    private static final UUID PHIEN = UUID.fromString("a43eeb1d-7e98-4ceb-8b84-903a1fdab203");

    @Test
    void deniedAndStaleScopeReadsAuditDenialWithoutRunningProtectedQueries() {
        Fixture f = new Fixture();
        f.cacQuyenThanhVien = List.of();
        assertTrue(f.search("synthetic-term").isFailure());
        assertEquals(0, f.benhNhanCacTruyVan);
        assertEquals(KiemToanHanhDongMa.AUTH_ACCESS_DENIED, f.kiemToanThanhVien.cacBanGhiThanhVien.get(0).maHanhDong());
        assertNull(f.kiemToanThanhVien.cacBanGhiThanhVien.get(0).idTaiNguyen());
        assertNull(f.kiemToanThanhVien.cacBanGhiThanhVien.get(0).loaiTaiNguyen());

        f = new Fixture();
        PhanQuyenNguCanh daCu = new PhanQuyenNguCanh(NHAN_VIEN, VAI_TRO, MA_VAI_TRO,
                CO_SO_THANH_VIEN, KHOA_THANH_VIEN + 1, PHIEN);
        assertTrue(f.search("private-search-term", daCu).isFailure());
        assertEquals(0, f.benhNhanCacTruyVan);
        assertEquals(1, f.kiemToanThanhVien.cacBanGhiThanhVien.size());
        assertNull(f.kiemToanThanhVien.cacBanGhiThanhVien.get(0).idTaiNguyen());
    }

    @Test
    void inactiveSessionAndRevokedAssignmentSkipRepositoryReads() {
        Fixture f = new Fixture();
        f.phienHoatDong = false;
        assertTrue(f.search("synthetic").isFailure());
        assertEquals(0, f.benhNhanCacTruyVan);
        assertEquals(KiemToanHanhDongMa.AUTH_ACCESS_DENIED, f.kiemToanThanhVien.cacBanGhiThanhVien.get(0).maHanhDong());

        f = new Fixture();
        f.phanCongHopLe = false;
        assertTrue(f.search("synthetic").isFailure());
        assertEquals(0, f.benhNhanCacTruyVan);
        assertEquals(KiemToanHanhDongMa.AUTH_ACCESS_DENIED, f.kiemToanThanhVien.cacBanGhiThanhVien.get(0).maHanhDong());
    }

    @Test
    void patientQueryPrecedesIndependentAuditAndOnlyThenReturnsResults() {
        Fixture f = new Fixture();
        f.benhNhanCacKetQua = List.of(patient(21));
        KetQua<List<BenhNhanSearchMatHang>> ketQua = f.search("  BN-SYN-21  ");

        assertTrue(ketQua.isSuccess());
        assertEquals(List.of("query", "audit"), f.chiDinhThanhVien);
        assertEquals(1, ketQua.valueOrThrow().size());
        assertEquals(1, f.baoHiemCacLanTraCuu);
        assertEquals(KiemToanHanhDongMa.PATIENT_SEARCH, f.kiemToanThanhVien.cacBanGhiThanhVien.get(0).maHanhDong());
        assertNull(f.kiemToanThanhVien.cacBanGhiThanhVien.get(0).idTaiNguyen());
    }

    @Test
    void searchCapsScopedResultsAtFiftyAndProjectsLatestInsurance() {
        Fixture f = new Fixture();
        List<BenhNhan> cacBenhNhan = new ArrayList<>();
        for (int id = 1; id <= 60; id++) cacBenhNhan.add(patient(id));
        f.benhNhanCacKetQua = cacBenhNhan;
        BaoHiem the = new BaoHiem();
        the.setId(71);
        the.setMaBenhNhan(1);
        the.setSoBaoHiem("SYNTHETIC-CARD");
        f.cacTheTheoBenhNhan.put(1, the);

        KetQua<List<BenhNhanSearchMatHang>> ketQua = f.search("synthetic");

        assertTrue(ketQua.isSuccess());
        assertEquals(50, ketQua.valueOrThrow().size());
        assertSame(the, ketQua.valueOrThrow().get(0).baoHiemMoiNhat());
        assertEquals(50, f.baoHiemCacLanTraCuu);
        assertEquals(50, f.daYeuCauGioiHan);
    }

    @Test
    void insuranceReadFailureReturnsNoPartialPatientResultsOrSuccessAudit() {
        Fixture f = new Fixture();
        f.benhNhanCacKetQua = List.of(patient(23));
        f.baoHiemThatBai = new IllegalStateException("synthetic insurance read failure");

        KetQua<List<BenhNhanSearchMatHang>> ketQua = f.search("synthetic");

        assertTrue(ketQua.isFailure());
        assertTrue(ketQua.getValue().isEmpty());
        assertTrue(f.kiemToanThanhVien.cacBanGhiThanhVien.isEmpty());
    }

    @Test
    void auditFailureReturnsNoProtectedData() {
        Fixture f = new Fixture();
        f.benhNhanCacKetQua = List.of(patient(22));
        f.kiemToanThanhVien.thatBaiThanhVien = new IllegalStateException("synthetic audit storage failure");

        KetQua<List<BenhNhanSearchMatHang>> ketQua = f.search("synthetic");

        assertTrue(ketQua.isFailure());
        assertTrue(ketQua.getValue().isEmpty());
        assertEquals(List.of("query", "audit"), f.chiDinhThanhVien);
    }

    @Test
    void queueAndRoomAuditFailuresReturnNoProtectedData() {
        Fixture f = new Fixture();
        f.cacQuyenThanhVien = List.of(grant("TIEP_DON"));
        f.kiemToanThanhVien.thatBaiThanhVien = new IllegalStateException("synthetic audit storage failure");
        KetQua<TiepDonHangDoiAnhChup> hangDoi = f.queueHandler().handle(f.queueQuery());
        assertTrue(hangDoi.isFailure());
        assertTrue(hangDoi.getValue().isEmpty());

        f = new Fixture();
        f.cacQuyenThanhVien = List.of(grant("DANH_MUC"));
        f.kiemToanThanhVien.thatBaiThanhVien = new IllegalStateException("synthetic audit storage failure");
        KetQua<List<PhongKham>> cacPhong = f.roomHandler().handle(f.roomQuery());
        assertTrue(cacPhong.isFailure());
        assertTrue(cacPhong.getValue().isEmpty());
    }

    @Test
    void queryFailureDoesNotCreateSuccessfulReadAudit() {
        Fixture f = new Fixture();
        f.truyVanThatBai = new IllegalStateException("synthetic query failure");

        assertTrue(f.search("synthetic").isFailure());
        assertTrue(f.kiemToanThanhVien.cacBanGhiThanhVien.isEmpty());
    }

    @Test
    void emptyResultForValidSearchIsAudited() {
        Fixture f = new Fixture();

        KetQua<List<BenhNhanSearchMatHang>> ketQua = f.search("no-such-synthetic-patient");

        assertTrue(ketQua.isSuccess());
        assertTrue(ketQua.valueOrThrow().isEmpty());
        assertEquals("no-such-synthetic-patient", f.cuoiTuKhoa);
        assertEquals(List.of("query", "audit"), f.chiDinhThanhVien);
        assertEquals(KiemToanHanhDongMa.PATIENT_SEARCH, f.kiemToanThanhVien.cacBanGhiThanhVien.get(0).maHanhDong());
    }

    @Test
    void blankSearchInputDoesNotRunQueryOrCreateSuccessfulReadAudit() {
        Fixture f = new Fixture();

        KetQua<List<BenhNhanSearchMatHang>> ketQua = f.search("  \t ");

        assertTrue(ketQua.isFailure());
        assertEquals("SEARCH_KEYWORD_REQUIRED", ketQua.getError().orElseThrow().ma());
        assertEquals(0, f.benhNhanCacTruyVan);
        assertTrue(f.kiemToanThanhVien.cacBanGhiThanhVien.isEmpty());
    }

    @Test
    void queueAndRoomReadsRequireTheirOwnGrantsAndAuditAfterQuery() {
        Fixture f = new Fixture();
        f.cacQuyenThanhVien = List.of(grant("TIEP_DON"));
        KetQua<TiepDonHangDoiAnhChup> ketQuaHangDoi = f.queueHandler().handle(f.queueQuery());
        assertTrue(ketQuaHangDoi.isSuccess());
        assertEquals(List.of("queue", "summaries", "audit"), f.chiDinhThanhVien);
        assertEquals(KiemToanHanhDongMa.PATIENT_VIEW, f.kiemToanThanhVien.cacBanGhiThanhVien.get(0).maHanhDong());
        assertEquals(CO_SO_THANH_VIEN, f.hangDoiCoSo);
        assertEquals(KHOA_THANH_VIEN, f.hangDoiKhoa);
        assertEquals(CO_SO_THANH_VIEN, f.tongHopCoSo);
        assertEquals(KHOA_THANH_VIEN, f.tongHopKhoa);

        f = new Fixture();
        f.cacQuyenThanhVien = List.of();
        assertTrue(f.queueHandler().handle(f.queueQuery()).isFailure());
        assertEquals(List.of("audit"), f.chiDinhThanhVien);
        assertEquals(KiemToanHanhDongMa.AUTH_ACCESS_DENIED, f.kiemToanThanhVien.cacBanGhiThanhVien.get(0).maHanhDong());

        f = new Fixture();
        f.cacQuyenThanhVien = List.of();
        assertTrue(f.roomHandler().handle(f.roomQuery()).isFailure());
        assertEquals(List.of("audit"), f.chiDinhThanhVien);
        assertEquals(KiemToanHanhDongMa.AUTH_ACCESS_DENIED, f.kiemToanThanhVien.cacBanGhiThanhVien.get(0).maHanhDong());

        f = new Fixture();
        f.cacQuyenThanhVien = List.of(grant("DANH_MUC"));
        KetQua<List<PhongKham>> ketQuaPhong = f.roomHandler().handle(f.roomQuery());
        assertTrue(ketQuaPhong.isSuccess());
        assertEquals(List.of("rooms", "audit"), f.chiDinhThanhVien);
        assertEquals(KiemToanHanhDongMa.CATALOG_VIEW, f.kiemToanThanhVien.cacBanGhiThanhVien.get(0).maHanhDong());
        assertEquals(CO_SO_THANH_VIEN, f.phongCoSo);
        assertEquals(KHOA_THANH_VIEN, f.phongKhoa);
    }

    @Test
    void queueUsesRequestedDateAndQueryFailureDoesNotWriteSuccessfulAudit() {
        Fixture f = new Fixture();
        f.cacQuyenThanhVien = List.of(grant("TIEP_DON"));
        LocalDate ngayDaYeuCau = LocalDate.of(2026, 11, 5);

        KetQua<TiepDonHangDoiAnhChup> ketQua = f.queueHandler().handle(
                new GetTiepDonHangDoiQuery(ngayDaYeuCau, f.nguCanhThanhVien, f.nguoiThucHienThanhVien));

        assertTrue(ketQua.isSuccess());
        assertEquals(ngayDaYeuCau, f.ngayHangDoi);
        assertEquals(ngayDaYeuCau, f.ngayTongHop);
        assertEquals(List.of("queue", "summaries", "audit"), f.chiDinhThanhVien);

        Fixture macDinhNgayDuLieuKiemThu = new Fixture();
        macDinhNgayDuLieuKiemThu.cacQuyenThanhVien = List.of(grant("TIEP_DON"));
        LocalDate truoc = LocalDate.now();
        KetQua<TiepDonHangDoiAnhChup> ngayMacDinh = macDinhNgayDuLieuKiemThu.queueHandler().handle(
                new GetTiepDonHangDoiQuery(null, macDinhNgayDuLieuKiemThu.nguCanhThanhVien, macDinhNgayDuLieuKiemThu.nguoiThucHienThanhVien));
        LocalDate sau = LocalDate.now();
        assertTrue(ngayMacDinh.isSuccess());
        assertTrue(!macDinhNgayDuLieuKiemThu.ngayHangDoi.isBefore(truoc) && !macDinhNgayDuLieuKiemThu.ngayHangDoi.isAfter(sau));
        assertEquals(macDinhNgayDuLieuKiemThu.ngayHangDoi, macDinhNgayDuLieuKiemThu.ngayTongHop);

        f = new Fixture();
        f.cacQuyenThanhVien = List.of(grant("TIEP_DON"));
        f.hangDoiThatBai = new IllegalStateException("synthetic queue failure");

        KetQua<TiepDonHangDoiAnhChup> failed = f.queueHandler().handle(f.queueQuery());

        assertTrue(failed.isFailure());
        assertTrue(failed.getValue().isEmpty());
        assertTrue(f.kiemToanThanhVien.cacBanGhiThanhVien.isEmpty());
    }

    private static BenhNhan patient(int id) {
        BenhNhan benhNhan = new BenhNhan();
        benhNhan.setId(id);
        benhNhan.setMaBenhNhanFormat("BN-SYN-" + id);
        benhNhan.setHo("Họ Tổng Hợp");
        benhNhan.setTen("Người Bệnh");
        return benhNhan;
    }

    private static MaTranPhanQuyen grant(String module) {
        MaTranPhanQuyen quyen = new MaTranPhanQuyen();
        quyen.setMaVaiTro(VAI_TRO);
        quyen.setPhanHe(module);
        quyen.setHanhDong(module.equals("BENH_NHAN") ? HanhDongQuyen.XEM_HANH_CHINH : HanhDongQuyen.XEM);
        quyen.setDuocPhep(true);
        quyen.setPhamViDuLieu(PhamViDuLieu.KHOA_PHONG);
        return quyen;
    }

    private static final class Fixture {
        final PhanQuyenNguCanh nguCanhThanhVien = new PhanQuyenNguCanh(NHAN_VIEN, VAI_TRO, MA_VAI_TRO, CO_SO_THANH_VIEN, KHOA_THANH_VIEN, PHIEN);
        final KiemToanTacNhanNguCanh nguoiThucHienThanhVien = new KiemToanTacNhanNguCanh(NHAN_VIEN, VAI_TRO, MA_VAI_TRO, CO_SO_THANH_VIEN, KHOA_THANH_VIEN,
                "synthetic-workstation", UUID.randomUUID());
        final List<String> chiDinhThanhVien = new ArrayList<>();
        final TestAudit kiemToanThanhVien = new TestAudit(chiDinhThanhVien);
        List<MaTranPhanQuyen> cacQuyenThanhVien = List.of(grant("BENH_NHAN"), grant("TIEP_DON"), grant("DANH_MUC"));
        List<BenhNhan> benhNhanCacKetQua = List.of();
        final Map<Integer, BaoHiem> cacTheTheoBenhNhan = new HashMap<>();
        RuntimeException truyVanThatBai;
        RuntimeException baoHiemThatBai;
        int benhNhanCacTruyVan, baoHiemCacLanTraCuu;
        int daYeuCauGioiHan;
        String cuoiTuKhoa;
        int hangDoiCoSo, hangDoiKhoa, phongCoSo, phongKhoa;
        int tongHopCoSo, tongHopKhoa;
        LocalDate ngayHangDoi, ngayTongHop;
        RuntimeException hangDoiThatBai;
        boolean phienHoatDong = true, phanCongHopLe = true;

        final IBenhNhanRepository cacBenhNhanThanhVien = (IBenhNhanRepository) Proxy.newProxyInstance(
                IBenhNhanRepository.class.getClassLoader(), new Class<?>[]{IBenhNhanRepository.class}, (p, m, a) -> {
                    if (m.getName().equals("findBenhNhanTrongPhamVi")) {
                        chiDinhThanhVien.add("query"); benhNhanCacTruyVan++; cuoiTuKhoa = (String) a[0]; daYeuCauGioiHan = (int) a[3];
                        if (truyVanThatBai != null) throw truyVanThatBai;
                        return benhNhanCacKetQua;
                    }
                    return defaultValue(m.getReturnType());
                });
        final IBaoHiemRepository baoHiemThanhVien = (IBaoHiemRepository) Proxy.newProxyInstance(
                IBaoHiemRepository.class.getClassLoader(), new Class<?>[]{IBaoHiemRepository.class}, (p, m, a) -> {
                    if (m.getName().equals("findBaoHiemMoiNhatTheoBenhNhan")) {
                        baoHiemCacLanTraCuu++;
                        if (baoHiemThatBai != null) throw baoHiemThatBai;
                        return Optional.ofNullable(cacTheTheoBenhNhan.get((int) a[0]));
                    }
                    return defaultValue(m.getReturnType());
                });
        final ITiepDonHangDoiRepository hangDoiThanhVien = new ITiepDonHangDoiRepository() {
            @Override public vn.clinicmanagement.domain.examination.LuotKham dangKyLuotKham(int p, int f, int d, int r,
                    String t, String reason, vn.clinicmanagement.domain.common.enums.DoiTuongKham payer, boolean priority, int by) { return null; }
            @Override public List<TiepDonHangDoiMatHang> getHangDoiTiepDon(LocalDate date, int facility, int department) {
                chiDinhThanhVien.add("queue"); hangDoiCoSo = facility; hangDoiKhoa = department; ngayHangDoi = date;
                if (hangDoiThatBai != null) throw hangDoiThatBai;
                return List.of();
            }
            @Override public List<PhongKhamPhongHangDoiTongHop> getTongHopPhongKhamTheoNgay(LocalDate date, int facility, int department) {
                chiDinhThanhVien.add("summaries"); tongHopCoSo = facility; tongHopKhoa = department;
                ngayTongHop = date; return List.of();
            }
        };
        final IPhongKhamRepository cacPhongThanhVien = (IPhongKhamRepository) Proxy.newProxyInstance(
                IPhongKhamRepository.class.getClassLoader(), new Class<?>[]{IPhongKhamRepository.class}, (p, m, a) -> {
                    if (m.getName().equals("getPhongDangHoatDongTrongPhamVi")) {
                        chiDinhThanhVien.add("rooms"); phongCoSo = (int) a[0]; phongKhoa = (int) a[1]; return List.of();
                    }
                    return defaultValue(m.getReturnType());
                });
        final PhanQuyenDichVu phanQuyenThanhVien;

        Fixture() {
            NhanVien nhanVien = new NhanVien(); nhanVien.setId(NHAN_VIEN);
            VaiTro vaiTro = new VaiTro(); vaiTro.setId(VAI_TRO); vaiTro.setTenVaiTro(MA_VAI_TRO);
            INhanVienRepository nhanVienKhoLuuTru = (INhanVienRepository) Proxy.newProxyInstance(
                    INhanVienRepository.class.getClassLoader(), new Class<?>[]{INhanVienRepository.class}, (p, m, a) -> switch (m.getName()) {
                        case "findTheoId" -> Optional.of(nhanVien);
                        case "getVaiTroDaPhanCong" -> List.of(vaiTro);
                        case "getPhamViLamViecDaPhanCong" -> phanCongHopLe
                                ? List.of(new NhanVienWorkPhamVi(CO_SO_THANH_VIEN, "Synthetic facility", KHOA_THANH_VIEN, "Synthetic department"))
                                : List.of();
                        default -> defaultValue(m.getReturnType());
                    });
            IHeThongRepository heThong = new IHeThongRepository() {
                @Override public List<MaTranPhanQuyen> getMaTranQuyenTheoVaiTro(int id) { return cacQuyenThanhVien; }
                @Override public Optional<String> getGiaTriThamSoHeThong(String key) { return Optional.empty(); }
            };
            phanQuyenThanhVien = new PhanQuyenDichVu(id -> Optional.of(new ITraCuuPhienHoatDong.ActiveSession(
                    PHIEN, NHAN_VIEN, VAI_TRO, MA_VAI_TRO, CO_SO_THANH_VIEN, KHOA_THANH_VIEN, phienHoatDong, true, true)), nhanVienKhoLuuTru, heThong);
        }

        KetQua<List<BenhNhanSearchMatHang>> search(String keyword) { return search(keyword, nguCanhThanhVien); }
        KetQua<List<BenhNhanSearchMatHang>> search(String keyword, PhanQuyenNguCanh auth) {
            return new SearchBenhNhanHandler(cacBenhNhanThanhVien, baoHiemThanhVien, phanQuyenThanhVien, kiemToanThanhVien)
                    .handle(new SearchBenhNhanQuery(keyword, auth, nguoiThucHienThanhVien));
        }
        GetTiepDonHangDoiHandler queueHandler() { return new GetTiepDonHangDoiHandler(hangDoiThanhVien, phanQuyenThanhVien, kiemToanThanhVien); }
        GetTiepDonHangDoiQuery queueQuery() { return new GetTiepDonHangDoiQuery(LocalDate.of(2026, 11, 5), nguCanhThanhVien, nguoiThucHienThanhVien); }
        GetHoatDongTiepDonPhongHandler roomHandler() { return new GetHoatDongTiepDonPhongHandler(cacPhongThanhVien, phanQuyenThanhVien, kiemToanThanhVien); }
        GetHoatDongTiepDonPhongQuery roomQuery() { return new GetHoatDongTiepDonPhongQuery(nguCanhThanhVien, nguoiThucHienThanhVien); }
    }

    private static Object defaultValue(Class<?> type) {
        if (!type.isPrimitive()) return null;
        if (type == boolean.class) return false;
        if (type == int.class) return 0;
        if (type == long.class) return 0L;
        return null;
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
        @Override public void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu entry) { throw new UnsupportedOperationException(); }
        @Override public void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu entry) { throw new UnsupportedOperationException(); }
    }
}
