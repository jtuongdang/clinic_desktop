package vn.clinicmanagement.application.prescription;

import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;

import vn.clinicmanagement.application.prescription.prescribe.PrescribeThuocBienNhan;
import vn.clinicmanagement.application.prescription.prescribe.PrescribeThuocCommand;
import vn.clinicmanagement.application.prescription.prescribe.PrescribeThuocHandler;

import org.junit.jupiter.api.BeforeEach;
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
import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;
import vn.clinicmanagement.domain.common.enums.LoaiTienSu;
import vn.clinicmanagement.domain.common.enums.TrangThaiDonThuoc;
import vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.inventory.MatHang;
import vn.clinicmanagement.domain.patient.BenhNhan;
import vn.clinicmanagement.domain.patient.TienSuBenh;
import vn.clinicmanagement.domain.prescription.ChiTietDonThuoc;
import vn.clinicmanagement.domain.prescription.LamSangThuocAnToanDichVu;
import vn.clinicmanagement.domain.prescription.DonThuoc;
import vn.clinicmanagement.domain.repositories.IBenhNhanRepository;
import vn.clinicmanagement.domain.repositories.IDonThuocRepository;
import vn.clinicmanagement.domain.repositories.IKhoRepository;
import vn.clinicmanagement.domain.repositories.ILuotKhamRepository;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PrescribeThuocHandlerTest {
    private static final int MA_LUOT_KHAM = 501;
    private static final int MA_BAC_SI = 20;
    private static final int MA_CO_SO = 10;
    private static final int MA_BENH_NHAN = 700;
    private static final int MA_KHOA = 30;
    private static final UUID MA_PHIEN = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID MA_LIEN_KET = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final PhanQuyenNguCanh BAC_SI_NGU_CANH =
            PhanQuyenTestFixture.nguCanh(2, 20, "DOCTOR", MA_CO_SO, MA_KHOA, MA_PHIEN);

    private final Map<Integer, MatHang> cacPhanTuTonKho = new HashMap<>();
    private final List<HeThongKiemToanNhapLieu> kiemToanTrongGiaoDich = new ArrayList<>();
    private final List<HeThongKiemToanNhapLieu> docLapCacKiemToan = new ArrayList<>();
    private final AtomicInteger giaoDichCacLanGoi = new AtomicInteger();
    private LuotKham luotKhamThanhVien;
    private BenhNhan benhNhanThanhVien;
    private DonThuoc daThemDonThuoc;
    private boolean ganMaKhiThem;
    private int luotKhamCacLanDoc;
    private PrescribeThuocHandler boXuLyThanhVien;

    @BeforeEach
    void setUp() {
        luotKhamThanhVien = new LuotKham();
        luotKhamThanhVien.setMaCoSo(MA_CO_SO);
        luotKhamThanhVien.setMaKhoa(MA_KHOA);
        luotKhamThanhVien.setId(MA_LUOT_KHAM);
        luotKhamThanhVien.setMaBenhNhan(MA_BENH_NHAN);
        luotKhamThanhVien.setMaBacSi(MA_BAC_SI);
        luotKhamThanhVien.setTrangThai(TrangThaiLuotKham.DANG_KHAM);
        benhNhanThanhVien = new BenhNhan();
        cacPhanTuTonKho.clear();
        kiemToanTrongGiaoDich.clear();
        docLapCacKiemToan.clear();
        giaoDichCacLanGoi.set(0);
        luotKhamCacLanDoc = 0;
        daThemDonThuoc = null;
        ganMaKhiThem = true;

        IDonThuocRepository donThuocKhoLuuTru = proxy(IDonThuocRepository.class, (method, args) -> {
            if ("them".equals(method)) {
                daThemDonThuoc = (DonThuoc) args[0];
                if (ganMaKhiThem) {
                    daThemDonThuoc.setId(9001);
                }
            }
            return null;
        });
        ILuotKhamRepository luotKhamKhoLuuTru = proxy(ILuotKhamRepository.class, (method, args) -> {
            if ("findTheoId".equals(method)) {
                luotKhamCacLanDoc++;
                return luotKhamThanhVien != null && luotKhamThanhVien.getId() == (int) args[0]
                        ? Optional.of(luotKhamThanhVien)
                        : Optional.empty();
            }
            return null;
        });
        IBenhNhanRepository benhNhanKhoLuuTru = proxy(IBenhNhanRepository.class, (method, args) ->
                "findTheoId".equals(method) && benhNhanThanhVien != null && benhNhanThanhVien.getId() != null
                        && benhNhanThanhVien.getId() == (int) args[0] ? Optional.of(benhNhanThanhVien) : Optional.empty());
        IKhoRepository tonKhoKhoLuuTru = proxy(IKhoRepository.class, (method, args) ->
                "findMatHangTheoId".equals(method)
                        ? Optional.ofNullable(cacPhanTuTonKho.get((int) args[0]))
                        : null);
        ITransactionBoundary quanLyGiaoDich = new ITransactionBoundary() {
            @Override
            public <T> KetQua<T> inTransaction(Supplier<KetQua<T>> operation) {
                giaoDichCacLanGoi.incrementAndGet();
                return operation.get();
            }
        };
        IKiemToanWriteRepository kiemToan = new IKiemToanWriteRepository() {
            @Override
            public void recordTrongGiaoDichHienTai(HeThongKiemToanNhapLieu entry) {
                kiemToanTrongGiaoDich.add(entry);
            }

            @Override
            public void recordDocLap(HeThongKiemToanNhapLieu entry) {
                docLapCacKiemToan.add(entry);
            }

            @Override
            public void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu entry) {
            }

            @Override
            public void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu entry) {
            }
        };
        boXuLyThanhVien = PhanQuyenTestFixture.gan(new PrescribeThuocHandler(
                donThuocKhoLuuTru,
                luotKhamKhoLuuTru,
                benhNhanKhoLuuTru,
                tonKhoKhoLuuTru,
                new LamSangThuocAnToanDichVu(),
                quanLyGiaoDich,
                kiemToan));
    }

    @Test
    void createsPrescriptionWithMultipleItemsAndAuditsSuccess() {
        benhNhanThanhVien.setId(MA_BENH_NHAN);
        MatHang dauTienPhanTu = item(101, "Synthetic medication A", "active-a");
        MatHang thuHaiPhanTu = item(102, "Synthetic medication B", "active-b");
        cacPhanTuTonKho.put(dauTienPhanTu.getId(), dauTienPhanTu);
        cacPhanTuTonKho.put(thuHaiPhanTu.getId(), thuHaiPhanTu);
        DonThuocMatHangDauVao dauTien = itemInput(101, "2", "10.50");
        DonThuocMatHangDauVao thuHai = itemInput(102, "3", "4.25");

        KetQua<PrescribeThuocBienNhan> ketQua =
                boXuLyThanhVien.handle(command(BAC_SI_NGU_CANH, false, List.of(dauTien, thuHai)));

        assertTrue(ketQua.isSuccess());
        PrescribeThuocBienNhan phieuThu = ketQua.getValue().orElseThrow();
        assertEquals(9001, phieuThu.idDonThuoc());
        assertEquals(MA_LUOT_KHAM, phieuThu.idLuotKham());
        assertEquals(2, phieuThu.soMatHang());
        assertEquals(new BigDecimal("33.75"), phieuThu.tongSoTien());
        assertEquals(TrangThaiDonThuoc.TAM, phieuThu.trangThai());
        assertNotNull(phieuThu.thoiDiemKeDon());

        assertNotNull(daThemDonThuoc);
        assertEquals(MA_LUOT_KHAM, daThemDonThuoc.getMaLuotKham());
        assertEquals(MA_BAC_SI, daThemDonThuoc.getMaBacSi());
        assertEquals(MA_CO_SO, daThemDonThuoc.getMaCoSo());
        assertEquals(Integer.valueOf(4), daThemDonThuoc.getMaKhoXuat());
        assertEquals("synthetic note", daThemDonThuoc.getGhiChu());
        assertEquals("synthetic instructions", daThemDonThuoc.getLoiDanDonThuoc());
        assertEquals(2, daThemDonThuoc.getChiTietDonThuocs().size());
        ChiTietDonThuoc daLuuDauTien = daThemDonThuoc.getChiTietDonThuocs().get(0);
        assertEquals(101, daLuuDauTien.getMaItem());
        assertEquals(new BigDecimal("2"), daLuuDauTien.getSoLuongKe());
        assertEquals(new BigDecimal("10.50"), daLuuDauTien.getDonGiaKe());
        assertEquals("morning", daLuuDauTien.getLieuDung());
        assertEquals("oral", daLuuDauTien.getDuongDung());
        assertEquals("twice daily", daLuuDauTien.getTanSuat());
        assertEquals(5, daLuuDauTien.getSoNgay());
        assertEquals(new BigDecimal("1"), daLuuDauTien.getSang());
        assertEquals(new BigDecimal("0"), daLuuDauTien.getTrua());
        assertEquals(new BigDecimal("1"), daLuuDauTien.getChieu());
        assertEquals(new BigDecimal("0"), daLuuDauTien.getToi());
        assertEquals("after meals", daLuuDauTien.getHuongDan());
        assertSame(daThemDonThuoc, daLuuDauTien.getDonThuoc());
        assertSame(dauTienPhanTu, daLuuDauTien.getItem());
        assertEquals(1, giaoDichCacLanGoi.get());
        assertEquals(1, kiemToanTrongGiaoDich.size());
        assertTrue(docLapCacKiemToan.isEmpty());

        HeThongKiemToanNhapLieu kiemToan = kiemToanTrongGiaoDich.get(0);
        assertEquals(KiemToanHanhDongMa.RX_CREATED, kiemToan.maHanhDong());
        assertEquals(KiemToanTaiNguyenLoai.PRESCRIPTION, kiemToan.loaiTaiNguyen());
        assertEquals(9001, kiemToan.idTaiNguyen());
        assertEquals(KiemToanKetQua.SUCCESS, kiemToan.ketQua());
    }

    @Test
    void blocksAllergyWarningWithoutOverride() {
        benhNhanThanhVien.setId(MA_BENH_NHAN);
        benhNhanThanhVien.setTienSuBenhs(List.of(history(LoaiTienSu.DI_UNG, "active-a")));
        cacPhanTuTonKho.put(101, item(101, "Synthetic medication", "ACTIVE-A"));

        KetQua<PrescribeThuocBienNhan> ketQua =
                boXuLyThanhVien.handle(command(BAC_SI_NGU_CANH, false, List.of(itemInput(101, "1", "5"))));

        assertFailure(ketQua, "ALLERGY_WARNING");
        assertTrue(ketQua.getError().orElseThrow().thongDiep().contains("ACTIVE-A"));
        assertEquals(0, giaoDichCacLanGoi.get());
        assertNull(daThemDonThuoc);
        assertTrue(kiemToanTrongGiaoDich.isEmpty());
    }

    @Test
    void allowsAllergyOverrideAndStillAuditsPrescription() {
        benhNhanThanhVien.setId(MA_BENH_NHAN);
        benhNhanThanhVien.setTienSuBenhs(List.of(history(LoaiTienSu.DI_UNG, "active-a")));
        cacPhanTuTonKho.put(101, item(101, "Synthetic medication", "active-a"));

        KetQua<PrescribeThuocBienNhan> ketQua =
                boXuLyThanhVien.handle(command(BAC_SI_NGU_CANH, true, List.of(itemInput(101, "1", "5"))));

        assertTrue(ketQua.isSuccess());
        assertEquals(1, giaoDichCacLanGoi.get());
        assertEquals(KiemToanHanhDongMa.RX_CREATED, kiemToanTrongGiaoDich.get(0).maHanhDong());
    }

    @Test
    void rejectsMissingVisit() {
        luotKhamThanhVien = null;

        KetQua<PrescribeThuocBienNhan> ketQua =
                boXuLyThanhVien.handle(command(BAC_SI_NGU_CANH, false, List.of(itemInput(101, "1", "5"))));

        assertFailure(ketQua, "NOT_FOUND");
        assertEquals("Không tìm thấy lượt khám.", ketQua.getError().orElseThrow().thongDiep());
        assertEquals(1, luotKhamCacLanDoc);
        assertEquals(0, giaoDichCacLanGoi.get());
    }

    @Test
    void rejectsNullOrEmptyItemList() {
        KetQua<PrescribeThuocBienNhan> rong =
                boXuLyThanhVien.handle(command(BAC_SI_NGU_CANH, false, List.of()));
        KetQua<PrescribeThuocBienNhan> conThieu =
                boXuLyThanhVien.handle(command(BAC_SI_NGU_CANH, false, null));

        assertFailure(rong, "VALIDATION_ERROR");
        assertFailure(conThieu, "VALIDATION_ERROR");
        assertEquals("Đơn thuốc phải có ít nhất một loại thuốc.",
                rong.getError().orElseThrow().thongDiep());
        assertEquals(0, luotKhamCacLanDoc);
        assertEquals(0, giaoDichCacLanGoi.get());
    }

    @Test
    void rejectsInvalidItemIdentifierOrNonpositiveQuantity() {
        KetQua<PrescribeThuocBienNhan> maKhongHopLe =
                boXuLyThanhVien.handle(command(BAC_SI_NGU_CANH, false, List.of(itemInput(0, "1", "5"))));
        KetQua<PrescribeThuocBienNhan> khongSoLuong =
                boXuLyThanhVien.handle(command(BAC_SI_NGU_CANH, false, List.of(itemInput(101, "0", "5"))));
        KetQua<PrescribeThuocBienNhan> amSoLuong =
                boXuLyThanhVien.handle(command(BAC_SI_NGU_CANH, false, List.of(itemInput(101, "-1", "5"))));

        assertFailure(maKhongHopLe, "VALIDATION_ERROR");
        assertFailure(khongSoLuong, "VALIDATION_ERROR");
        assertFailure(amSoLuong, "VALIDATION_ERROR");
        assertEquals("Chi tiết thuốc kê đơn không hợp lệ.",
                khongSoLuong.getError().orElseThrow().thongDiep());
        assertEquals(0, luotKhamCacLanDoc);
    }

    @Test
    void rejectsDoctorMismatch() {
        luotKhamThanhVien.setMaBacSi(MA_BAC_SI + 1);

        KetQua<PrescribeThuocBienNhan> ketQua =
                boXuLyThanhVien.handle(command(BAC_SI_NGU_CANH, false, List.of(itemInput(101, "1", "5"))));

        assertFailure(ketQua, "DOCTOR_MISMATCH");
        assertEquals(0, giaoDichCacLanGoi.get());
        assertNull(daThemDonThuoc);
    }

    @Test
    void rejectsLockedEmr() {
        luotKhamThanhVien.setEmrLocked(true);

        KetQua<PrescribeThuocBienNhan> ketQua =
                boXuLyThanhVien.handle(command(BAC_SI_NGU_CANH, false, List.of(itemInput(101, "1", "5"))));

        assertFailure(ketQua, "EMR_LOCKED");
        assertEquals(0, giaoDichCacLanGoi.get());
        assertNull(daThemDonThuoc);
    }

    @Test
    void rejectsVisitNotInProgress() {
        luotKhamThanhVien.setTrangThai(TrangThaiLuotKham.CHO_KHAM);

        KetQua<PrescribeThuocBienNhan> ketQua =
                boXuLyThanhVien.handle(command(BAC_SI_NGU_CANH, false, List.of(itemInput(101, "1", "5"))));

        assertFailure(ketQua, "INVALID_STATE");
        assertEquals(0, giaoDichCacLanGoi.get());
        assertNull(daThemDonThuoc);
    }

    @Test
    void deniesReceptionistAndOtherRoleWithForbiddenAudit() {
        PhanQuyenNguCanh tiepDon =
                PhanQuyenTestFixture.nguCanh(1, 10, "RECEPTIONIST", MA_CO_SO, MA_KHOA, MA_PHIEN);
        PhanQuyenNguCanh vaiTroKhac =
                PhanQuyenTestFixture.nguCanh(3, 11, "PHARMACIST", MA_CO_SO, MA_KHOA, MA_PHIEN);

        KetQua<PrescribeThuocBienNhan> ketQuaTiepDon =
                boXuLyThanhVien.handle(command(tiepDon, false, List.of(itemInput(101, "1", "5"))));
        KetQua<PrescribeThuocBienNhan> ketQuaKhacVaiTro =
                boXuLyThanhVien.handle(command(vaiTroKhac, false, List.of(itemInput(101, "1", "5"))));

        assertFailure(ketQuaTiepDon, "AUTH_ACCESS_DENIED");
        assertFailure(ketQuaKhacVaiTro, "AUTH_ACCESS_DENIED");
        assertEquals(2, docLapCacKiemToan.size());
        assertEquals(0, giaoDichCacLanGoi.get());
        assertEquals(0, luotKhamCacLanDoc);
        assertTrue(kiemToanTrongGiaoDich.isEmpty());
        for (HeThongKiemToanNhapLieu banGhi : docLapCacKiemToan) {
            assertEquals(KiemToanHanhDongMa.AUTH_ACCESS_DENIED, banGhi.maHanhDong());
            assertEquals(KiemToanKetQua.DENIED, banGhi.ketQua());
            assertEquals(KiemToanLyDoMa.AUTH_FORBIDDEN, banGhi.maLyDo());
            assertNull(banGhi.loaiTaiNguyen());
            assertNull(banGhi.idTaiNguyen());
        }
    }

    @Test
    void assignsGeneratedIdAndUsesItInAuditWhenRepositoryDoesNotAssignOne() {
        benhNhanThanhVien.setId(MA_BENH_NHAN);
        cacPhanTuTonKho.put(101, item(101, "Synthetic medication", "active-a"));
        ganMaKhiThem = false;

        KetQua<PrescribeThuocBienNhan> ketQua =
                boXuLyThanhVien.handle(command(BAC_SI_NGU_CANH, false, List.of(itemInput(101, "1", "5"))));

        assertTrue(ketQua.isSuccess());
        int generatedId = ketQua.getValue().orElseThrow().idDonThuoc();
        assertTrue(generatedId > 0);
        assertEquals(generatedId, daThemDonThuoc.getId());
        assertEquals(generatedId, kiemToanTrongGiaoDich.get(0).idTaiNguyen());
    }

    @Test
    void allowsAdminToPrescribeEvenWhenVisitAssignedToAnotherDoctor() {
        benhNhanThanhVien.setId(MA_BENH_NHAN);
        luotKhamThanhVien.setMaBacSi(MA_BAC_SI + 1);
        cacPhanTuTonKho.put(101, item(101, "Synthetic medication", "active-a"));
        PhanQuyenNguCanh quanTriNguCanh =
                PhanQuyenTestFixture.nguCanh(1, 1, "ADMIN", MA_CO_SO, MA_KHOA, MA_PHIEN);

        KetQua<PrescribeThuocBienNhan> ketQua =
                boXuLyThanhVien.handle(command(quanTriNguCanh, false, List.of(itemInput(101, "2", "10.00"))));

        assertTrue(ketQua.isSuccess());
        assertEquals(1, giaoDichCacLanGoi.get());
        assertEquals("ADMIN", kiemToanTrongGiaoDich.get(0).maVaiTro());
    }

    private static PrescribeThuocCommand command(
            PhanQuyenNguCanh context, boolean override, List<DonThuocMatHangDauVao> items) {
        return new PrescribeThuocCommand(
                MA_LUOT_KHAM,
                MA_BAC_SI,
                MA_CO_SO,
                4,
                "synthetic note",
                "synthetic instructions",
                override,
                items,
                context,
                actor(context));
    }

    private static KiemToanTacNhanNguCanh actor(PhanQuyenNguCanh context) {
        return context != null && context.isValid()
                ? new KiemToanTacNhanNguCanh(context.idNhanVien(), context.idVaiTro(), context.maVaiTro(),
                        context.idCoSo(), context.idKhoa(), "WS-SYN-01", MA_LIEN_KET)
                : null;
    }

    private static DonThuocMatHangDauVao itemInput(int itemId, String quantity, String unitPrice) {
        return new DonThuocMatHangDauVao(
                itemId,
                new BigDecimal(quantity),
                new BigDecimal(unitPrice),
                "morning",
                "oral",
                "twice daily",
                5,
                BigDecimal.ONE,
                BigDecimal.ZERO,
                BigDecimal.ONE,
                BigDecimal.ZERO,
                "after meals");
    }

    private static MatHang item(int id, String name, String activeSubstance) {
        MatHang matHang = new MatHang();
        matHang.setId(id);
        matHang.setTenItem(name);
        matHang.setHoatChat(activeSubstance);
        return matHang;
    }

    private static TienSuBenh history(LoaiTienSu type, String description) {
        TienSuBenh lichSu = new TienSuBenh();
        lichSu.setLoaiTienSu(type);
        lichSu.setMoTa(description);
        return lichSu;
    }

    private static void assertFailure(KetQua<PrescribeThuocBienNhan> result, String code) {
        assertFalse(result.isSuccess());
        assertEquals(code, result.getErrorCode().orElse(null));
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
            if ("getDiUngDaBiet".equals(method.getName())) return java.util.List.of();
            return invocation.invoke(method.getName(), args);
        });
        return type.cast(theHien);
    }
}
