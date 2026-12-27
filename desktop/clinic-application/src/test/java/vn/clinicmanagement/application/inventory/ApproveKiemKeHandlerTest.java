package vn.clinicmanagement.application.inventory;

import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;

import vn.clinicmanagement.application.inventory.dto.KiemKeDieuChinhDongDTO;

import vn.clinicmanagement.application.inventory.approve.ApproveKiemKeBienNhan;
import vn.clinicmanagement.application.inventory.approve.ApproveKiemKeCommand;
import vn.clinicmanagement.application.inventory.approve.ApproveKiemKeHandler;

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
import vn.clinicmanagement.domain.common.enums.TrangThaiKiemKe;
import vn.clinicmanagement.domain.inventory.KiemKe;
import vn.clinicmanagement.domain.inventory.KiemKeDem;
import vn.clinicmanagement.domain.inventory.TonKho;
import vn.clinicmanagement.domain.repositories.IKhoRepository;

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

class ApproveKiemKeHandlerTest {
    private static final int MA_KIEM_KE = 401;
    private static final int MA_NGUOI_DUYET = 10;
    private static final int MA_CO_SO = 1;
    private static final int MA_KHOA = 5;
    private static final int LO_ID1 = 101;
    private static final int LO_ID2 = 102;
    private static final String MA_MAY_TRAM = "WS-TEST-01";
    private static final UUID MA_PHIEN = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID MA_LIEN_KET = UUID.fromString("22222222-2222-2222-2222-222222222222");

    private static final PhanQuyenNguCanh QUAN_TRI_NGU_CANH =
            PhanQuyenTestFixture.nguCanh(MA_NGUOI_DUYET, 1, "ADMIN", MA_CO_SO, MA_KHOA, MA_PHIEN);
    private static final PhanQuyenNguCanh DUOC_SI_NGU_CANH =
            PhanQuyenTestFixture.nguCanh(MA_NGUOI_DUYET, 2, "PHARMACIST", MA_CO_SO, MA_KHOA, MA_PHIEN);
    private static final PhanQuyenNguCanh BAC_SI_NGU_CANH =
            PhanQuyenTestFixture.nguCanh(MA_NGUOI_DUYET, 3, "DOCTOR", MA_CO_SO, MA_KHOA, MA_PHIEN);

    private final List<HeThongKiemToanNhapLieu> docLapCacKiemToan = new ArrayList<>();
    private final List<HeThongKiemToanNhapLieu> kiemToanTrongGiaoDich = new ArrayList<>();
    private final AtomicInteger giaoDichCacLanGoi = new AtomicInteger();
    private final Map<Integer, TonKho> cacLoThanhVien = new HashMap<>();
    private final List<TonKho> daLuuCacLo = new ArrayList<>();

    private KiemKe kiemKe;
    private KiemKe daLuuKiemKe;
    private ApproveKiemKeHandler boXuLyThanhVien;

    @BeforeEach
    void setUp() {
        docLapCacKiemToan.clear();
        kiemToanTrongGiaoDich.clear();
        giaoDichCacLanGoi.set(0);
        cacLoThanhVien.clear();
        daLuuCacLo.clear();
        daLuuKiemKe = null;

        TonKho lo1 = new TonKho();
        lo1.setId(LO_ID1);
        lo1.setMaKho(1);
        lo1.setMaItem(201);
        lo1.setSoLo("BATCH-A");
        lo1.setSoLuongTon(new BigDecimal("100.00"));
        cacLoThanhVien.put(LO_ID1, lo1);

        TonKho lo2 = new TonKho();
        lo2.setId(LO_ID2);
        lo2.setMaKho(1);
        lo2.setMaItem(202);
        lo2.setSoLo("BATCH-B");
        lo2.setSoLuongTon(new BigDecimal("50.00"));
        cacLoThanhVien.put(LO_ID2, lo2);

        kiemKe = new KiemKe();
        kiemKe.setId(MA_KIEM_KE);
        kiemKe.setMaKho(1);
        kiemKe.setTrangThai(TrangThaiKiemKe.DA_NOP);

        KiemKeDem soLuong1 = new KiemKeDem();
        soLuong1.setId(1);
        soLuong1.setMaStocktake(MA_KIEM_KE);
        soLuong1.setMaTonKho(LO_ID1);
        soLuong1.setSoLuongSoSach(new BigDecimal("100.00"));
        soLuong1.setSoLuongThucTe(new BigDecimal("95.00"));
        soLuong1.setChenhLech(new BigDecimal("-5.00"));

        KiemKeDem soLuong2 = new KiemKeDem();
        soLuong2.setId(2);
        soLuong2.setMaStocktake(MA_KIEM_KE);
        soLuong2.setMaTonKho(LO_ID2);
        soLuong2.setSoLuongSoSach(new BigDecimal("50.00"));
        soLuong2.setSoLuongThucTe(new BigDecimal("52.00"));
        soLuong2.setChenhLech(new BigDecimal("2.00"));

        kiemKe.setCounts(new ArrayList<>(List.of(soLuong1, soLuong2)));

        IKhoRepository khoLuuTru = proxy(IKhoRepository.class, (method, args) -> switch (method) {
            case "findPhieuKiemKeTheoId" -> kiemKe != null && kiemKe.getId() == (int) args[0]
                    ? Optional.of(kiemKe)
                    : Optional.empty();
            case "savePhieuKiemKe" -> {
                daLuuKiemKe = (KiemKe) args[0];
                yield daLuuKiemKe;
            }
            case "findLoTheoId" -> Optional.ofNullable(cacLoThanhVien.get((int) args[0]));
            case "saveTonKho" -> {
                TonKho t = (TonKho) args[0];
                daLuuCacLo.add(t);
                yield t;
            }
            default -> null;
        });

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

        boXuLyThanhVien = PhanQuyenTestFixture.gan(new ApproveKiemKeHandler(khoLuuTru, quanLyGiaoDich, kiemToan));
    }

    @Test
    void approvesStocktakeByAdminAndAdjustsBatchBalances() {
        ApproveKiemKeCommand lenh = command(MA_KIEM_KE, MA_NGUOI_DUYET, QUAN_TRI_NGU_CANH);

        KetQua<ApproveKiemKeBienNhan> ketQua = boXuLyThanhVien.handle(lenh);

        assertTrue(ketQua.isSuccess());
        ApproveKiemKeBienNhan phieuThu = ketQua.getValue().orElseThrow();
        assertEquals(MA_KIEM_KE, phieuThu.idKiemKe());
        assertEquals(2, phieuThu.tongSoLoDaDieuChinh());
        assertEquals(2, phieuThu.dieuChinh().size());

        KiemKeDieuChinhDongDTO dongChiTiet1 = phieuThu.dieuChinh().get(0);
        assertEquals(LO_ID1, dongChiTiet1.idTonKho());
        assertEquals(new BigDecimal("100.00"), dongChiTiet1.soLuongTruoc());
        assertEquals(new BigDecimal("95.00"), dongChiTiet1.soLuongSau());
        assertEquals(new BigDecimal("-5.00"), dongChiTiet1.chenhLech());

        KiemKeDieuChinhDongDTO dongChiTiet2 = phieuThu.dieuChinh().get(1);
        assertEquals(LO_ID2, dongChiTiet2.idTonKho());
        assertEquals(new BigDecimal("50.00"), dongChiTiet2.soLuongTruoc());
        assertEquals(new BigDecimal("52.00"), dongChiTiet2.soLuongSau());
        assertEquals(new BigDecimal("2.00"), dongChiTiet2.chenhLech());

        assertEquals(TrangThaiKiemKe.DA_DUYET, kiemKe.getTrangThai());
        assertSame(kiemKe, daLuuKiemKe);
        assertEquals(2, daLuuCacLo.size());
        assertEquals(new BigDecimal("95.00"), cacLoThanhVien.get(LO_ID1).getSoLuongTon());
        assertEquals(new BigDecimal("52.00"), cacLoThanhVien.get(LO_ID2).getSoLuongTon());

        assertEquals(1, giaoDichCacLanGoi.get());
        assertEquals(1, docLapCacKiemToan.size());
        assertSuccessAudit(docLapCacKiemToan.get(0), QUAN_TRI_NGU_CANH);
    }

    @Test
    void approvesStocktakeByPharmacistWhenStateIsMoiTao() {
        kiemKe.setTrangThai(TrangThaiKiemKe.MOI_TAO);
        ApproveKiemKeCommand lenh = command(MA_KIEM_KE, MA_NGUOI_DUYET, DUOC_SI_NGU_CANH);

        KetQua<ApproveKiemKeBienNhan> ketQua = boXuLyThanhVien.handle(lenh);

        assertTrue(ketQua.isSuccess());
        assertEquals(TrangThaiKiemKe.DA_DUYET, kiemKe.getTrangThai());
        assertEquals(2, ketQua.getValue().orElseThrow().tongSoLoDaDieuChinh());
        assertEquals(1, giaoDichCacLanGoi.get());
        assertEquals(1, docLapCacKiemToan.size());
        assertSuccessAudit(docLapCacKiemToan.get(0), DUOC_SI_NGU_CANH);
    }

    @Test
    void rejectsValidationErrorsForInvalidInputs() {
        KetQua<ApproveKiemKeBienNhan> rongLenh = boXuLyThanhVien.handle(null);
        KetQua<ApproveKiemKeBienNhan> maKhongHopLeKiemKe =
                boXuLyThanhVien.handle(command(0, MA_NGUOI_DUYET, QUAN_TRI_NGU_CANH));
        KetQua<ApproveKiemKeBienNhan> maAmKiemKe =
                boXuLyThanhVien.handle(command(-5, MA_NGUOI_DUYET, QUAN_TRI_NGU_CANH));
        KetQua<ApproveKiemKeBienNhan> maKhongHopLeNguoiDuyet =
                boXuLyThanhVien.handle(command(MA_KIEM_KE, 0, QUAN_TRI_NGU_CANH));
        KetQua<ApproveKiemKeBienNhan> maAmNguoiDuyet =
                boXuLyThanhVien.handle(command(MA_KIEM_KE, -1, QUAN_TRI_NGU_CANH));

        assertFailure(rongLenh, "VALIDATION_ERROR", "Thông tin phê duyệt kiểm kê không hợp lệ.");
        assertFailure(maKhongHopLeKiemKe, "VALIDATION_ERROR", "Thông tin phê duyệt kiểm kê không hợp lệ.");
        assertFailure(maAmKiemKe, "VALIDATION_ERROR", "Thông tin phê duyệt kiểm kê không hợp lệ.");
        assertFailure(maKhongHopLeNguoiDuyet, "VALIDATION_ERROR", "Thông tin phê duyệt kiểm kê không hợp lệ.");
        assertFailure(maAmNguoiDuyet, "VALIDATION_ERROR", "Thông tin phê duyệt kiểm kê không hợp lệ.");

        assertEquals(0, giaoDichCacLanGoi.get());
        assertTrue(docLapCacKiemToan.isEmpty());
        assertTrue(kiemToanTrongGiaoDich.isEmpty());
    }

    @Test
    void rejectsWhenStocktakeNotFound() {
        kiemKe = null;
        ApproveKiemKeCommand lenh = command(MA_KIEM_KE, MA_NGUOI_DUYET, QUAN_TRI_NGU_CANH);

        KetQua<ApproveKiemKeBienNhan> ketQua = boXuLyThanhVien.handle(lenh);

        assertFailure(ketQua, "NOT_FOUND", "Không tìm thấy phiếu kiểm kê.");
        assertEquals(0, giaoDichCacLanGoi.get());
        assertTrue(docLapCacKiemToan.isEmpty());
    }

    @Test
    void rejectsWhenStocktakeAlreadyApproved() {
        kiemKe.setTrangThai(TrangThaiKiemKe.DA_DUYET);
        ApproveKiemKeCommand lenh = command(MA_KIEM_KE, MA_NGUOI_DUYET, QUAN_TRI_NGU_CANH);

        KetQua<ApproveKiemKeBienNhan> ketQua = boXuLyThanhVien.handle(lenh);

        assertFailure(ketQua, "INVALID_STATE", "Phiếu kiểm kê đã được duyệt hoặc bị hủy trước đó.");
        assertEquals(0, giaoDichCacLanGoi.get());
        assertTrue(docLapCacKiemToan.isEmpty());
    }

    @Test
    void rejectsWhenStocktakeAlreadyCancelled() {
        kiemKe.setTrangThai(TrangThaiKiemKe.DA_HUY);
        ApproveKiemKeCommand lenh = command(MA_KIEM_KE, MA_NGUOI_DUYET, QUAN_TRI_NGU_CANH);

        KetQua<ApproveKiemKeBienNhan> ketQua = boXuLyThanhVien.handle(lenh);

        assertFailure(ketQua, "INVALID_STATE", "Phiếu kiểm kê đã được duyệt hoặc bị hủy trước đó.");
        assertEquals(0, giaoDichCacLanGoi.get());
        assertTrue(docLapCacKiemToan.isEmpty());
    }

    @Test
    void deniesUnauthorizedRoleAndLogsForbiddenAudit() {
        ApproveKiemKeCommand lenh = command(MA_KIEM_KE, MA_NGUOI_DUYET, BAC_SI_NGU_CANH);

        KetQua<ApproveKiemKeBienNhan> ketQua = boXuLyThanhVien.handle(lenh);

        assertFailure(ketQua, "AUTH_ACCESS_DENIED", "Không có quyền phê duyệt kiểm kê kho.");
        assertEquals(0, giaoDichCacLanGoi.get());
        assertEquals(1, docLapCacKiemToan.size());

        HeThongKiemToanNhapLieu kiemToanBanGhi = docLapCacKiemToan.get(0);
        assertEquals(KiemToanHanhDongMa.AUTH_ACCESS_DENIED, kiemToanBanGhi.maHanhDong());
        assertEquals(KiemToanKetQua.DENIED, kiemToanBanGhi.ketQua());
        assertEquals(KiemToanLyDoMa.AUTH_FORBIDDEN, kiemToanBanGhi.maLyDo());
        assertEquals(MA_NGUOI_DUYET, kiemToanBanGhi.idNhanVienTacDong());
        assertEquals("DOCTOR", kiemToanBanGhi.maVaiTro());
        assertNull(kiemToanBanGhi.loaiTaiNguyen());
        assertNull(kiemToanBanGhi.idTaiNguyen());
    }

    @Test
    void deniesWhenAuthorizationContextIsMissingOrInvalid() {
        ApproveKiemKeCommand rongNguCanh =
                new ApproveKiemKeCommand(MA_KIEM_KE, MA_NGUOI_DUYET, null, null);
        PhanQuyenNguCanh khongHopLeNguCanh =
                PhanQuyenTestFixture.nguCanh(0, 0, "", 0, 0, null);
        ApproveKiemKeCommand khongHopLeLenh =
                new ApproveKiemKeCommand(MA_KIEM_KE, MA_NGUOI_DUYET, khongHopLeNguCanh, null);

        KetQua<ApproveKiemKeBienNhan> ketQuaRong = boXuLyThanhVien.handle(rongNguCanh);
        KetQua<ApproveKiemKeBienNhan> ketQuaKhongHopLe = boXuLyThanhVien.handle(khongHopLeLenh);

        assertFailure(ketQuaRong, "AUTH_ACCESS_DENIED", "Không có quyền phê duyệt kiểm kê kho.");
        assertFailure(ketQuaKhongHopLe, "AUTH_ACCESS_DENIED", "Không có quyền phê duyệt kiểm kê kho.");
        assertEquals(0, giaoDichCacLanGoi.get());
        assertEquals(2, docLapCacKiemToan.size());
        assertEquals(KiemToanHanhDongMa.AUTH_ACCESS_DENIED, docLapCacKiemToan.get(0).maHanhDong());
        assertEquals(KiemToanHanhDongMa.AUTH_ACCESS_DENIED, docLapCacKiemToan.get(1).maHanhDong());
        assertEquals(KiemToanKetQua.DENIED, docLapCacKiemToan.get(0).ketQua());
        assertEquals(KiemToanLyDoMa.AUTH_FORBIDDEN, docLapCacKiemToan.get(0).maLyDo());
        assertNull(docLapCacKiemToan.get(0).idNhanVienTacDong());
    }

    @Test
    void auditLoggingVerificationContainsAllRequiredMetadata() {
        ApproveKiemKeCommand lenh = command(MA_KIEM_KE, MA_NGUOI_DUYET, QUAN_TRI_NGU_CANH);

        KetQua<ApproveKiemKeBienNhan> ketQua = boXuLyThanhVien.handle(lenh);

        assertTrue(ketQua.isSuccess());
        assertEquals(1, docLapCacKiemToan.size());
        HeThongKiemToanNhapLieu banGhi = docLapCacKiemToan.get(0);

        assertEquals(MA_NGUOI_DUYET, banGhi.idNhanVienTacDong());
        assertEquals(1, banGhi.idVaiTro());
        assertEquals("ADMIN", banGhi.maVaiTro());
        assertEquals(MA_CO_SO, banGhi.idCoSo());
        assertEquals(MA_KHOA, banGhi.idKhoa());
        assertEquals(KiemToanHanhDongMa.INV_STOCKTAKE_APPROVED, banGhi.maHanhDong());
        assertEquals(KiemToanTaiNguyenLoai.STOCKTAKE, banGhi.loaiTaiNguyen());
        assertEquals(MA_KIEM_KE, banGhi.idTaiNguyen());
        assertEquals(KiemToanKetQua.SUCCESS, banGhi.ketQua());
        assertNull(banGhi.maLyDo());
        assertNotNull(banGhi.thoiDiemPhatSinhUTC());
        assertEquals(MA_MAY_TRAM, banGhi.idMayTram());
        assertEquals(MA_LIEN_KET, banGhi.maTuongQuan());
    }

    @Test
    void skipsMissingBatchDuringAdjustment() {
        cacLoThanhVien.remove(LO_ID2);
        ApproveKiemKeCommand lenh = command(MA_KIEM_KE, MA_NGUOI_DUYET, QUAN_TRI_NGU_CANH);

        KetQua<ApproveKiemKeBienNhan> ketQua = boXuLyThanhVien.handle(lenh);

        assertTrue(ketQua.isSuccess());
        ApproveKiemKeBienNhan phieuThu = ketQua.getValue().orElseThrow();
        assertEquals(1, phieuThu.tongSoLoDaDieuChinh());
        assertEquals(1, phieuThu.dieuChinh().size());
        assertEquals(LO_ID1, phieuThu.dieuChinh().get(0).idTonKho());
        assertEquals(1, daLuuCacLo.size());
    }

    @Test
    void convenienceConstructorDerivesAuditActorContext() {
        ApproveKiemKeCommand lenh =
                new ApproveKiemKeCommand(MA_KIEM_KE, MA_NGUOI_DUYET, QUAN_TRI_NGU_CANH);

        assertNotNull(lenh.nguCanhTacNhanKiemToan());
        assertEquals(MA_NGUOI_DUYET, lenh.nguCanhTacNhanKiemToan().idNhanVien());
        assertEquals(1, lenh.nguCanhTacNhanKiemToan().idVaiTro());
        assertEquals("ADMIN", lenh.nguCanhTacNhanKiemToan().maVaiTro());
        assertEquals(MA_CO_SO, lenh.nguCanhTacNhanKiemToan().idCoSo());
        assertEquals(MA_KHOA, lenh.nguCanhTacNhanKiemToan().idKhoa());
        assertNotNull(lenh.nguCanhTacNhanKiemToan().maTuongQuan());
        assertNull(lenh.nguCanhTacNhanKiemToan().idMayTram());

        ApproveKiemKeCommand rongNguCanhLenh =
                new ApproveKiemKeCommand(MA_KIEM_KE, MA_NGUOI_DUYET, null);
        assertNull(rongNguCanhLenh.nguCanhTacNhanKiemToan());
    }

    private static ApproveKiemKeCommand command(
            int stocktakeId, int approverId, PhanQuyenNguCanh context) {
        return new ApproveKiemKeCommand(
                stocktakeId,
                approverId,
                context,
                new KiemToanTacNhanNguCanh(
                        context.idNhanVien(),
                        context.idVaiTro(),
                        context.maVaiTro(),
                        context.idCoSo(),
                        context.idKhoa(),
                        MA_MAY_TRAM,
                        MA_LIEN_KET));
    }

    private static void assertSuccessAudit(HeThongKiemToanNhapLieu audit, PhanQuyenNguCanh context) {
        assertEquals(context.idNhanVien(), audit.idNhanVienTacDong());
        assertEquals(context.idVaiTro(), audit.idVaiTro());
        assertEquals(context.maVaiTro(), audit.maVaiTro());
        assertEquals(KiemToanHanhDongMa.INV_STOCKTAKE_APPROVED, audit.maHanhDong());
        assertEquals(KiemToanTaiNguyenLoai.STOCKTAKE, audit.loaiTaiNguyen());
        assertEquals(MA_KIEM_KE, audit.idTaiNguyen());
        assertEquals(KiemToanKetQua.SUCCESS, audit.ketQua());
        assertNull(audit.maLyDo());
    }

    private static void assertFailure(KetQua<ApproveKiemKeBienNhan> result, String code, String message) {
        assertFalse(result.isSuccess());
        assertTrue(result.isFailure());
        assertEquals(code, result.getErrorCode().orElse(null));
        assertEquals(message, result.getError().map(KetQua.ApplicationError::thongDiep).orElse(null));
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
                    case "toString" -> type.getSimpleName() + " synthetic proxy";
                    default -> null;
                };
            }
            return invocation.invoke(method.getName(), args);
        });
        return type.cast(theHien);
    }
}
