package vn.clinicmanagement.application.prescription;

import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;

import vn.clinicmanagement.application.prescription.cancel.CancelDonThuocBienNhan;
import vn.clinicmanagement.application.prescription.cancel.CancelDonThuocCommand;
import vn.clinicmanagement.application.prescription.cancel.CancelDonThuocHandler;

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
import vn.clinicmanagement.domain.common.enums.TrangThaiDonThuoc;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.prescription.DonThuoc;
import vn.clinicmanagement.domain.repositories.IDonThuocRepository;
import vn.clinicmanagement.domain.repositories.ILuotKhamRepository;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CancelDonThuocHandlerTest {
    private static final int MA_DON_THUOC = 901;
    private static final int MA_LUOT_KHAM = 502;
    private static final int MA_BAC_SI = 21;
    private static final int MA_CO_SO = 10;
    private static final int MA_KHOA = 30;
    private static final UUID MA_PHIEN = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID MA_LIEN_KET = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final PhanQuyenNguCanh BAC_SI_NGU_CANH =
            PhanQuyenTestFixture.nguCanh(2, 20, "DOCTOR", MA_CO_SO, MA_KHOA, MA_PHIEN);
    private static final PhanQuyenNguCanh QUAN_TRI_NGU_CANH =
            PhanQuyenTestFixture.nguCanh(1, 1, "ADMIN", MA_CO_SO, MA_KHOA, MA_PHIEN);

    private final List<HeThongKiemToanNhapLieu> kiemToanTrongGiaoDich = new ArrayList<>();
    private final List<HeThongKiemToanNhapLieu> docLapCacKiemToan = new ArrayList<>();
    private final AtomicInteger giaoDichCacLanGoi = new AtomicInteger();
    private DonThuoc donThuocThanhVien;
    private LuotKham luotKhamThanhVien;
    private DonThuoc daCapNhatDonThuoc;
    private CancelDonThuocHandler boXuLyThanhVien;

    @BeforeEach
    void setUp() {
        donThuocThanhVien = new DonThuoc();
        donThuocThanhVien.setId(MA_DON_THUOC);
        donThuocThanhVien.setMaLuotKham(MA_LUOT_KHAM);
        donThuocThanhVien.setMaBacSi(MA_BAC_SI);
        donThuocThanhVien.setTrangThai(TrangThaiDonThuoc.TAM);
        luotKhamThanhVien = new LuotKham();
        luotKhamThanhVien.setMaCoSo(MA_CO_SO);
        luotKhamThanhVien.setMaKhoa(MA_KHOA);
        luotKhamThanhVien.setId(MA_LUOT_KHAM);
        luotKhamThanhVien.setEmrLocked(false);
        daCapNhatDonThuoc = null;
        kiemToanTrongGiaoDich.clear();
        docLapCacKiemToan.clear();
        giaoDichCacLanGoi.set(0);

        IDonThuocRepository donThuocKhoLuuTru = proxy(IDonThuocRepository.class, (method, args) -> {
            if ("findTheoId".equals(method)) {
                return donThuocThanhVien != null && donThuocThanhVien.getId() == (int) args[0]
                        ? Optional.of(donThuocThanhVien)
                        : Optional.empty();
            }
            if ("capNhat".equals(method)) {
                daCapNhatDonThuoc = (DonThuoc) args[0];
            }
            return null;
        });
        ILuotKhamRepository luotKhamKhoLuuTru = proxy(ILuotKhamRepository.class, (method, args) ->
                "findTheoId".equals(method) && luotKhamThanhVien != null && luotKhamThanhVien.getId() == (int) args[0]
                        ? Optional.of(luotKhamThanhVien)
                        : Optional.empty());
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
        boXuLyThanhVien = PhanQuyenTestFixture.gan(new CancelDonThuocHandler(donThuocKhoLuuTru, luotKhamKhoLuuTru, quanLyGiaoDich, kiemToan));
    }

    @Test
    void cancelsPrescriptionByPrescribingDoctorAndAuditsSuccess() {
        KetQua<CancelDonThuocBienNhan> ketQua =
                boXuLyThanhVien.handle(command(MA_DON_THUOC, MA_BAC_SI, "  Change plan  ", BAC_SI_NGU_CANH));

        assertTrue(ketQua.isSuccess());
        CancelDonThuocBienNhan phieuThu = ketQua.getValue().orElseThrow();
        assertEquals(MA_DON_THUOC, phieuThu.idDonThuoc());
        assertEquals(MA_LUOT_KHAM, phieuThu.idLuotKham());
        assertEquals("Change plan", phieuThu.lyDoHuy());
        assertEquals(TrangThaiDonThuoc.HUY, phieuThu.trangThai());
        assertNotNull(phieuThu.thoiDiemHuy());
        assertSame(donThuocThanhVien, daCapNhatDonThuoc);
        assertEquals(1, giaoDichCacLanGoi.get());
        assertEquals(1, kiemToanTrongGiaoDich.size());
        assertTrue(docLapCacKiemToan.isEmpty());
        assertSuccessAudit(kiemToanTrongGiaoDich.get(0));
    }

    @Test
    void cancelsPrescriptionByAdminEvenWhenDoctorDoesNotMatch() {
        donThuocThanhVien.setMaBacSi(MA_BAC_SI + 1);

        KetQua<CancelDonThuocBienNhan> ketQua =
                boXuLyThanhVien.handle(command(MA_DON_THUOC, MA_BAC_SI, "Change plan", QUAN_TRI_NGU_CANH));

        assertTrue(ketQua.isSuccess());
        assertEquals(TrangThaiDonThuoc.HUY, ketQua.getValue().orElseThrow().trangThai());
        assertSame(donThuocThanhVien, daCapNhatDonThuoc);
        assertEquals(1, giaoDichCacLanGoi.get());
        assertSuccessAudit(kiemToanTrongGiaoDich.get(0));
    }

    @Test
    void rejectsNonpositivePrescriptionOrDoctorIds() {
        KetQua<CancelDonThuocBienNhan> khongHopLeDonThuoc =
                boXuLyThanhVien.handle(command(0, MA_BAC_SI, "Change plan", BAC_SI_NGU_CANH));
        KetQua<CancelDonThuocBienNhan> khongHopLeBacSi =
                boXuLyThanhVien.handle(command(MA_DON_THUOC, -1, "Change plan", BAC_SI_NGU_CANH));

        assertFailure(khongHopLeDonThuoc, "VALIDATION_ERROR");
        assertFailure(khongHopLeBacSi, "VALIDATION_ERROR");
        assertEquals("Thông tin hủy đơn thuốc không hợp lệ.",
                khongHopLeDonThuoc.getError().orElseThrow().thongDiep());
        assertEquals(0, giaoDichCacLanGoi.get());
        assertTrue(kiemToanTrongGiaoDich.isEmpty());
        assertTrue(docLapCacKiemToan.isEmpty());
    }

    @Test
    void rejectsNullEmptyBlankAndShortCancellationReasons() {
        for (String lyDo : new String[]{null, "", "   ", "abcd"}) {
            KetQua<CancelDonThuocBienNhan> ketQua =
                    boXuLyThanhVien.handle(command(MA_DON_THUOC, MA_BAC_SI, lyDo, BAC_SI_NGU_CANH));

            assertFailure(ketQua, "VALIDATION_ERROR");
            assertEquals("Lý do hủy đơn thuốc phải có ít nhất 5 ký tự.",
                    ketQua.getError().orElseThrow().thongDiep());
        }
        assertEquals(0, giaoDichCacLanGoi.get());
        assertTrue(kiemToanTrongGiaoDich.isEmpty());
    }

    @Test
    void rejectsMissingPrescription() {
        donThuocThanhVien = null;

        KetQua<CancelDonThuocBienNhan> ketQua =
                boXuLyThanhVien.handle(command(MA_DON_THUOC, MA_BAC_SI, "Change plan", BAC_SI_NGU_CANH));

        assertFailure(ketQua, "NOT_FOUND");
        assertEquals("Không tìm thấy đơn thuốc.", ketQua.getError().orElseThrow().thongDiep());
        assertEquals(0, giaoDichCacLanGoi.get());
    }

    @Test
    void rejectsDoctorMismatch() {
        donThuocThanhVien.setMaBacSi(MA_BAC_SI + 1);

        KetQua<CancelDonThuocBienNhan> ketQua =
                boXuLyThanhVien.handle(command(MA_DON_THUOC, MA_BAC_SI, "Change plan", BAC_SI_NGU_CANH));

        assertFailure(ketQua, "DOCTOR_MISMATCH");
        assertEquals("Chỉ bác sĩ kê đơn hoặc quản trị viên mới có quyền hủy đơn.",
                ketQua.getError().orElseThrow().thongDiep());
        assertEquals(0, giaoDichCacLanGoi.get());
        assertTrue(kiemToanTrongGiaoDich.isEmpty());
    }

    @Test
    void rejectsPrescriptionAlreadyDispensed() {
        donThuocThanhVien.setTrangThai(TrangThaiDonThuoc.DA_XUAT_HET);

        KetQua<CancelDonThuocBienNhan> ketQua =
                boXuLyThanhVien.handle(command(MA_DON_THUOC, MA_BAC_SI, "Change plan", BAC_SI_NGU_CANH));

        assertFailure(ketQua, "ALREADY_DISPENSED");
        assertEquals("Không thể hủy đơn thuốc đã xuất hết.", ketQua.getError().orElseThrow().thongDiep());
        assertEquals(0, giaoDichCacLanGoi.get());
    }

    @Test
    void rejectsPrescriptionAlreadyCancelled() {
        donThuocThanhVien.setTrangThai(TrangThaiDonThuoc.HUY);

        KetQua<CancelDonThuocBienNhan> ketQua =
                boXuLyThanhVien.handle(command(MA_DON_THUOC, MA_BAC_SI, "Change plan", BAC_SI_NGU_CANH));

        assertFailure(ketQua, "ALREADY_CANCELLED");
        assertEquals("Đơn thuốc đã bị hủy trước đó.", ketQua.getError().orElseThrow().thongDiep());
        assertEquals(0, giaoDichCacLanGoi.get());
    }

    @Test
    void rejectsPrescriptionWhenVisitEmrIsLocked() {
        luotKhamThanhVien.setEmrLocked(true);

        KetQua<CancelDonThuocBienNhan> ketQua =
                boXuLyThanhVien.handle(command(MA_DON_THUOC, MA_BAC_SI, "Change plan", BAC_SI_NGU_CANH));

        assertFailure(ketQua, "EMR_LOCKED");
        assertEquals("Hồ sơ bệnh án đã bị khóa không thể hủy đơn thuốc.",
                ketQua.getError().orElseThrow().thongDiep());
        assertEquals(0, giaoDichCacLanGoi.get());
    }

    @Test
    void deniesUnauthorizedRoleAndAuditsForbiddenAccess() {
        PhanQuyenNguCanh tiepDon =
                PhanQuyenTestFixture.nguCanh(3, 10, "RECEPTIONIST", MA_CO_SO, MA_KHOA, MA_PHIEN);

        KetQua<CancelDonThuocBienNhan> ketQua =
                boXuLyThanhVien.handle(command(MA_DON_THUOC, MA_BAC_SI, "Change plan", tiepDon));

        assertFailure(ketQua, "AUTH_ACCESS_DENIED");
        assertEquals("Không được phép hủy đơn thuốc trong phiên hiện tại.",
                ketQua.getError().orElseThrow().thongDiep());
        assertEquals(0, giaoDichCacLanGoi.get());
        assertTrue(kiemToanTrongGiaoDich.isEmpty());
        assertEquals(1, docLapCacKiemToan.size());
        HeThongKiemToanNhapLieu kiemToan = docLapCacKiemToan.get(0);
        assertEquals(KiemToanHanhDongMa.AUTH_ACCESS_DENIED, kiemToan.maHanhDong());
        assertEquals(KiemToanKetQua.DENIED, kiemToan.ketQua());
        assertEquals(KiemToanLyDoMa.AUTH_FORBIDDEN, kiemToan.maLyDo());
        assertEquals(tiepDon.idNhanVien(), kiemToan.idNhanVienTacDong());
        assertEquals(tiepDon.maVaiTro(), kiemToan.maVaiTro());
    }

    private static CancelDonThuocCommand command(
            int prescriptionId, int doctorId, String reason, PhanQuyenNguCanh context) {
        return new CancelDonThuocCommand(
                prescriptionId,
                doctorId,
                reason,
                context,
                new KiemToanTacNhanNguCanh(
                        context.idNhanVien(),
                        context.idVaiTro(),
                        context.maVaiTro(),
                        context.idCoSo(),
                        context.idKhoa(),
                        "WS-SYN-01",
                        MA_LIEN_KET));
    }

    private static void assertSuccessAudit(HeThongKiemToanNhapLieu audit) {
        assertEquals(KiemToanHanhDongMa.RX_CANCELLED, audit.maHanhDong());
        assertEquals(KiemToanTaiNguyenLoai.PRESCRIPTION, audit.loaiTaiNguyen());
        assertEquals(MA_DON_THUOC, audit.idTaiNguyen());
        assertEquals(KiemToanKetQua.SUCCESS, audit.ketQua());
    }

    private static void assertFailure(KetQua<CancelDonThuocBienNhan> result, String code) {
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
            return invocation.invoke(method.getName(), args);
        });
        return type.cast(theHien);
    }
}
