package vn.clinicmanagement.application.prescription;

import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;

import vn.clinicmanagement.application.prescription.get.GetDonThuocTheoLuotKhamHandler;
import vn.clinicmanagement.application.prescription.get.GetDonThuocTheoLuotKhamQuery;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.common.enums.TrangThaiDonThuoc;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.identity.NhanVien;
import vn.clinicmanagement.domain.inventory.MatHang;
import vn.clinicmanagement.domain.prescription.ChiTietDonThuoc;
import vn.clinicmanagement.domain.prescription.DonThuoc;
import vn.clinicmanagement.domain.repositories.IDonThuocRepository;
import vn.clinicmanagement.domain.repositories.ILuotKhamRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GetDonThuocTheoLuotKhamHandlerTest {
    private static final int MA_LUOT_KHAM = 73;
    private static final int MA_NHAN_VIEN = 17;
    private static final int MA_VAI_TRO_THANH_VIEN = 4;
    private static final int MA_CO_SO = 3;
    private static final int MA_KHOA = 8;
    private static final UUID MA_PHIEN = UUID.fromString("a43eeb1d-7e98-4ceb-8b84-903a1fdab203");
    private static final UUID MA_LIEN_KET = UUID.fromString("0b8a0d60-0cc7-4fc8-9534-754f5f0e0017");

    @Test
    void retrievesAndMapsPrescriptionDetailsWithCalculatedTotalsAndSuccessAudit() {
        DonThuoc donThuoc = prescription();
        Fixture duLieuKiemThu = new Fixture(new LuotKham(), List.of(donThuoc));

        KetQua<List<DonThuocDTO>> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(query("DOCTOR"));

        assertTrue(ketQua.isSuccess());
        assertEquals(1, ketQua.valueOrThrow().size());
        DonThuocDTO dto = ketQua.valueOrThrow().get(0);
        assertEquals(901, dto.id());
        assertEquals(MA_LUOT_KHAM, dto.idLuotKham());
        assertEquals(21, dto.idBacSi());
        assertEquals("Synthetic Doctor", dto.tenBacSi());
        assertEquals(MA_CO_SO, dto.idCoSo());
        assertEquals(44, dto.idKho());
        assertEquals(TrangThaiDonThuoc.DA_DUYET, dto.trangThai());
        assertEquals(LocalDateTime.of(2026, 11, 7, 9, 15), dto.ngayKe());
        assertEquals("Synthetic note", dto.ghiChu());
        assertEquals("Synthetic instructions", dto.loiDanDonThuoc());
        assertEquals(new BigDecimal("31.00"), dto.tongTien());
        assertEquals(2, dto.cacMatHang().size());
        DonThuocMatHangDTO dauTien = dto.cacMatHang().get(0);
        assertEquals(1, dauTien.id());
        assertEquals(101, dauTien.idMatHang());
        assertEquals("MED-101", dauTien.maMatHang());
        assertEquals("Synthetic medicine A", dauTien.tenMatHang());
        assertEquals("viên", dauTien.donViTinh());
        assertEquals(new BigDecimal("2"), dauTien.soLuongKe());
        assertEquals(new BigDecimal("1"), dauTien.soLuongDaXuat());
        assertEquals(new BigDecimal("10.50"), dauTien.donGiaKe());
        assertEquals(new BigDecimal("21.00"), dauTien.thanhTien());
        assertEquals("Uống", dauTien.duongDung());
        assertEquals("1 viên", dauTien.lieuDung());
        assertEquals("2 lần/ngày", dauTien.tanSuat());
        assertEquals(3, dauTien.soNgay());
        assertEquals(new BigDecimal("1"), dauTien.sang());
        assertEquals(new BigDecimal("0"), dauTien.trua());
        assertEquals(new BigDecimal("1"), dauTien.chieu());
        assertEquals(new BigDecimal("0"), dauTien.toi());
        assertEquals("Sau ăn", dauTien.huongDan());
        assertEquals(1, duLieuKiemThu.luotKhamCacLanDoc);
        assertEquals(1, duLieuKiemThu.donThuocCacLanDoc);
        assertEquals(1, duLieuKiemThu.kiemToanThanhVien.docLapCacLanGhi);
        assertSuccessAudit(duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2);
    }

    @Test
    void allowsDoctorReceptionistAndAdminRoles() {
        for (String maVaiTro : new String[]{"DOCTOR", "RECEPTIONIST", "ADMIN"}) {
            Fixture duLieuKiemThu = new Fixture(new LuotKham(), List.of());

            KetQua<List<DonThuocDTO>> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(query(maVaiTro));

            assertTrue(ketQua.isSuccess(), maVaiTro);
            assertEquals(KiemToanHanhDongMa.EMR_VIEW, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.maHanhDong());
            assertEquals(KiemToanTaiNguyenLoai.PRESCRIPTION, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.loaiTaiNguyen());
        }
    }

    @Test
    void returnsEmptyListForVisitWithoutPrescriptions() {
        Fixture duLieuKiemThu = new Fixture(new LuotKham(), List.of());

        KetQua<List<DonThuocDTO>> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(query("RECEPTIONIST"));

        assertTrue(ketQua.isSuccess());
        assertTrue(ketQua.valueOrThrow().isEmpty());
        assertSuccessAudit(duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2);
    }

    @Test
    void rejectsNonPositiveVisitIdsBeforeRepositoryOrAuditAccess() {
        for (int maLuotKham : new int[]{0, -1}) {
            Fixture duLieuKiemThu = new Fixture(new LuotKham(), List.of());

            KetQua<List<DonThuocDTO>> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(
                    new GetDonThuocTheoLuotKhamQuery(maLuotKham, context("DOCTOR"), actor("DOCTOR")));

            assertFailure(ketQua, "VALIDATION_ERROR", "Mã lượt khám không hợp lệ.");
            assertEquals(0, duLieuKiemThu.luotKhamCacLanDoc);
            assertEquals(0, duLieuKiemThu.kiemToanThanhVien.docLapCacLanGhi);
        }
    }

    @Test
    void returnsNotFoundWhenVisitDoesNotExist() {
        Fixture duLieuKiemThu = new Fixture(null, List.of());

        KetQua<List<DonThuocDTO>> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(query("DOCTOR"));

        assertFailure(ketQua, "NOT_FOUND", "Không tìm thấy lượt khám.");
        assertEquals(1, duLieuKiemThu.luotKhamCacLanDoc);
        assertEquals(0, duLieuKiemThu.donThuocCacLanDoc);
        assertEquals(0, duLieuKiemThu.kiemToanThanhVien.docLapCacLanGhi);
    }

    @Test
    void deniesUnauthorizedAndInvalidContextsWithForbiddenAudit() {
        Fixture khongCoQuyen = new Fixture(new LuotKham(), List.of());
        KetQua<List<DonThuocDTO>> ketQuaKhongCoQuyen = khongCoQuyen.boXuLyThanhVien.handle(query("PHARMACIST"));

        assertFailure(ketQuaKhongCoQuyen, "AUTH_ACCESS_DENIED",
                "Không có quyền xem đơn thuốc trong phiên hiện tại.");
        assertEquals(0, khongCoQuyen.luotKhamCacLanDoc);
        assertDeniedAudit(khongCoQuyen.kiemToanThanhVien.banGhiThanhVien2);

        Fixture khongHopLeNguCanhDuLieuKiemThu = new Fixture(new LuotKham(), List.of());
        PhanQuyenNguCanh khongHopLeNguCanh =
                PhanQuyenTestFixture.nguCanh(MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, "DOCTOR", MA_CO_SO, MA_KHOA, null);
        KetQua<List<DonThuocDTO>> ketQuaKhongHopLeNguCanh = khongHopLeNguCanhDuLieuKiemThu.boXuLyThanhVien.handle(
                new GetDonThuocTheoLuotKhamQuery(MA_LUOT_KHAM, khongHopLeNguCanh, actor("DOCTOR")));

        assertFailure(ketQuaKhongHopLeNguCanh, "AUTH_ACCESS_DENIED",
                "Không có quyền xem đơn thuốc trong phiên hiện tại.");
        assertEquals(0, khongHopLeNguCanhDuLieuKiemThu.luotKhamCacLanDoc);
        assertDeniedAudit(khongHopLeNguCanhDuLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2);
    }

    private static GetDonThuocTheoLuotKhamQuery query(String roleCode) {
        return new GetDonThuocTheoLuotKhamQuery(MA_LUOT_KHAM, context(roleCode), actor(roleCode));
    }

    private static PhanQuyenNguCanh context(String roleCode) {
        return PhanQuyenTestFixture.nguCanh(
                MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, roleCode, MA_CO_SO, MA_KHOA, MA_PHIEN);
    }

    private static KiemToanTacNhanNguCanh actor(String roleCode) {
        return new KiemToanTacNhanNguCanh(
                MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, roleCode, MA_CO_SO, MA_KHOA, "station-1", MA_LIEN_KET);
    }

    private static DonThuoc prescription() {
        DonThuoc donThuoc = new DonThuoc();
        donThuoc.setId(901);
        donThuoc.setMaLuotKham(MA_LUOT_KHAM);
        donThuoc.setMaBacSi(21);
        donThuoc.setMaCoSo(MA_CO_SO);
        donThuoc.setMaKhoXuat(44);
        donThuoc.setTrangThai(TrangThaiDonThuoc.DA_DUYET);
        donThuoc.setNgayKe(LocalDateTime.of(2026, 11, 7, 9, 15));
        donThuoc.setGhiChu("Synthetic note");
        donThuoc.setLoiDanDonThuoc("Synthetic instructions");
        NhanVien bacSi = new NhanVien();
        bacSi.setHo("Synthetic");
        bacSi.setTen("Doctor");
        donThuoc.setBacSi(bacSi);
        donThuoc.setChiTietDonThuocs(List.of(
                detail(1, 101, "MED-101", "Synthetic medicine A", new BigDecimal("2"),
                        new BigDecimal("1"), new BigDecimal("10.50")),
                detail(2, 102, "MED-102", "Synthetic medicine B", new BigDecimal("2"),
                        BigDecimal.ZERO, new BigDecimal("5.00"))));
        return donThuoc;
    }

    private static ChiTietDonThuoc detail(
            int detailId,
            int itemId,
            String itemCode,
            String itemName,
            BigDecimal quantity,
            BigDecimal dispensed,
            BigDecimal unitPrice) {
        ChiTietDonThuoc chiTiet = new ChiTietDonThuoc();
        chiTiet.setId(detailId);
        chiTiet.setMaItem(itemId);
        chiTiet.setSoLuongKe(quantity);
        chiTiet.setSoLuongDaXuat(dispensed);
        chiTiet.setDonGiaKe(unitPrice);
        chiTiet.setDuongDung("Uống");
        chiTiet.setLieuDung("1 viên");
        chiTiet.setTanSuat("2 lần/ngày");
        chiTiet.setSoNgay(3);
        chiTiet.setSang(BigDecimal.ONE);
        chiTiet.setTrua(BigDecimal.ZERO);
        chiTiet.setChieu(BigDecimal.ONE);
        chiTiet.setToi(BigDecimal.ZERO);
        chiTiet.setHuongDan("Sau ăn");
        MatHang matHang = new MatHang();
        matHang.setId(itemId);
        matHang.setMaItem(itemCode);
        matHang.setTenItem(itemName);
        matHang.setDonViCoBan("viên");
        chiTiet.setItem(matHang);
        return chiTiet;
    }

    private static void assertSuccessAudit(HeThongKiemToanNhapLieu entry) {
        assertNotNull(entry);
        assertEquals(KiemToanHanhDongMa.EMR_VIEW, entry.maHanhDong());
        assertEquals(KiemToanTaiNguyenLoai.PRESCRIPTION, entry.loaiTaiNguyen());
        assertEquals(MA_LUOT_KHAM, entry.idTaiNguyen());
        assertEquals(KiemToanKetQua.SUCCESS, entry.ketQua());
        assertNull(entry.maLyDo());
        assertEquals(MA_LIEN_KET, entry.maTuongQuan());
    }

    private static void assertDeniedAudit(HeThongKiemToanNhapLieu entry) {
        assertNotNull(entry);
        assertEquals(KiemToanHanhDongMa.AUTH_ACCESS_DENIED, entry.maHanhDong());
        assertNull(entry.loaiTaiNguyen());
        assertNull(entry.idTaiNguyen());
        assertEquals(KiemToanKetQua.DENIED, entry.ketQua());
        assertEquals(KiemToanLyDoMa.AUTH_FORBIDDEN, entry.maLyDo());
        assertEquals(MA_LIEN_KET, entry.maTuongQuan());
    }

    private static void assertFailure(KetQua<?> result, String code, String message) {
        assertFalse(result.isSuccess());
        assertEquals(code, result.getError().orElseThrow().ma());
        assertEquals(message, result.getError().orElseThrow().thongDiep());
    }

    @FunctionalInterface
    private interface Invocation {
        Object invoke(String method, Object[] args);
    }

    private static <T> T proxy(Class<T> type, Invocation invocation) {
        Object theHien = Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (proxy, method, args) -> {
            if (method.getDeclaringClass() == Object.class) {
                return switch (method.getName()) {
                    case "equals" -> proxy == args[0];
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "toString" -> type.getSimpleName() + " synthetic test proxy";
                    default -> null;
                };
            }
            return invocation.invoke(method.getName(), args);
        });
        return type.cast(theHien);
    }

    private static final class Fixture {
        final GetDonThuocTheoLuotKhamHandler boXuLyThanhVien;
        final AuditFixture kiemToanThanhVien = new AuditFixture();
        int luotKhamCacLanDoc;
        int donThuocCacLanDoc;

        Fixture(LuotKham visit, List<DonThuoc> prescriptions) {
            if (visit != null) {
                visit.setMaCoSo(context("DOCTOR").idCoSo());
                visit.setMaKhoa(context("DOCTOR").idKhoa());
            }
            IDonThuocRepository donThuocKhoLuuTru = proxy(IDonThuocRepository.class, (method, args) -> {
                if ("getDanhSachDonThuocTheoLuotKham".equals(method)) {
                    donThuocCacLanDoc++;
                    return prescriptions;
                }
                return null;
            });
            ILuotKhamRepository luotKhamKhoLuuTru = proxy(ILuotKhamRepository.class, (method, args) -> {
                if ("findTheoId".equals(method)) {
                    luotKhamCacLanDoc++;
                    return Optional.ofNullable(visit);
                }
                return null;
            });
            boXuLyThanhVien = PhanQuyenTestFixture.gan(new GetDonThuocTheoLuotKhamHandler(donThuocKhoLuuTru, luotKhamKhoLuuTru, kiemToanThanhVien));
        }
    }

    private static final class AuditFixture implements IKiemToanWriteRepository {
        int docLapCacLanGhi;
        HeThongKiemToanNhapLieu banGhiThanhVien2;

        @Override
        public void recordTrongGiaoDichHienTai(HeThongKiemToanNhapLieu auditEntry) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void recordDocLap(HeThongKiemToanNhapLieu auditEntry) {
            docLapCacLanGhi++;
            banGhiThanhVien2 = auditEntry;
        }

        @Override
        public void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu auditEntry) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu auditEntry) {
            throw new UnsupportedOperationException();
        }
    }
}
