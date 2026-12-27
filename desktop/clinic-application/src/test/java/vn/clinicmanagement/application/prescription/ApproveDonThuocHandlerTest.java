package vn.clinicmanagement.application.prescription;

import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;

import vn.clinicmanagement.application.prescription.approve.ApproveDonThuocBienNhan;
import vn.clinicmanagement.application.prescription.approve.ApproveDonThuocCommand;
import vn.clinicmanagement.application.prescription.approve.ApproveDonThuocHandler;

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
import vn.clinicmanagement.domain.common.events.DonThuocDaDuyetSuKien;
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

class ApproveDonThuocHandlerTest {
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
    private ApproveDonThuocHandler boXuLyThanhVien;

    @BeforeEach
    void setUp() {
        donThuocThanhVien = new DonThuoc();
        donThuocThanhVien.setId(MA_DON_THUOC);
        donThuocThanhVien.setMaLuotKham(MA_LUOT_KHAM);
        donThuocThanhVien.setMaBacSi(MA_BAC_SI);
        donThuocThanhVien.setTrangThai(TrangThaiDonThuoc.TAM);
        luotKhamThanhVien = new LuotKham();
        luotKhamThanhVien.setId(MA_LUOT_KHAM);
        luotKhamThanhVien.setMaCoSo(MA_CO_SO);
        luotKhamThanhVien.setMaKhoa(MA_KHOA);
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
        boXuLyThanhVien = PhanQuyenTestFixture.gan(new ApproveDonThuocHandler(donThuocKhoLuuTru, luotKhamKhoLuuTru, quanLyGiaoDich, kiemToan));
    }

    @Test
    void approvesPrescriptionByPrescribingDoctorAndAuditsSuccess() {
        KetQua<ApproveDonThuocBienNhan> ketQua =
                boXuLyThanhVien.handle(command(MA_DON_THUOC, MA_BAC_SI, BAC_SI_NGU_CANH));

        assertTrue(ketQua.isSuccess());
        ApproveDonThuocBienNhan phieuThu = ketQua.getValue().orElseThrow();
        assertEquals(MA_DON_THUOC, phieuThu.idDonThuoc());
        assertEquals(MA_LUOT_KHAM, phieuThu.idLuotKham());
        assertEquals(TrangThaiDonThuoc.DA_DUYET, phieuThu.trangThai());
        assertNotNull(phieuThu.thoiDiemDuyet());
        assertSame(donThuocThanhVien, daCapNhatDonThuoc);
        assertEquals(1, giaoDichCacLanGoi.get());
        assertEquals(1, kiemToanTrongGiaoDich.size());
        assertTrue(docLapCacKiemToan.isEmpty());
        assertTrue(donThuocThanhVien.getDomainEvents().get(0) instanceof DonThuocDaDuyetSuKien);
        assertSuccessAudit(kiemToanTrongGiaoDich.get(0));
    }

    @Test
    void approvesPrescriptionByAdminEvenWhenDoctorDoesNotMatch() {
        donThuocThanhVien.setMaBacSi(MA_BAC_SI + 1);

        KetQua<ApproveDonThuocBienNhan> ketQua =
                boXuLyThanhVien.handle(command(MA_DON_THUOC, MA_BAC_SI, QUAN_TRI_NGU_CANH));

        assertTrue(ketQua.isSuccess());
        assertEquals(TrangThaiDonThuoc.DA_DUYET, ketQua.getValue().orElseThrow().trangThai());
        assertSame(donThuocThanhVien, daCapNhatDonThuoc);
        assertEquals(1, giaoDichCacLanGoi.get());
        assertSuccessAudit(kiemToanTrongGiaoDich.get(0));
    }

    @Test
    void rejectsNonpositivePrescriptionOrDoctorIds() {
        KetQua<ApproveDonThuocBienNhan> khongHopLeDonThuoc =
                boXuLyThanhVien.handle(command(0, MA_BAC_SI, BAC_SI_NGU_CANH));
        KetQua<ApproveDonThuocBienNhan> khongHopLeBacSi =
                boXuLyThanhVien.handle(command(MA_DON_THUOC, -1, BAC_SI_NGU_CANH));

        assertFailure(khongHopLeDonThuoc, "VALIDATION_ERROR");
        assertFailure(khongHopLeBacSi, "VALIDATION_ERROR");
        assertEquals("Thông tin duyệt đơn thuốc không hợp lệ.",
                khongHopLeDonThuoc.getError().orElseThrow().thongDiep());
        assertEquals(0, giaoDichCacLanGoi.get());
        assertTrue(kiemToanTrongGiaoDich.isEmpty());
        assertTrue(docLapCacKiemToan.isEmpty());
    }

    @Test
    void rejectsMissingPrescription() {
        donThuocThanhVien = null;

        KetQua<ApproveDonThuocBienNhan> ketQua =
                boXuLyThanhVien.handle(command(MA_DON_THUOC, MA_BAC_SI, BAC_SI_NGU_CANH));

        assertFailure(ketQua, "NOT_FOUND");
        assertEquals("Không tìm thấy đơn thuốc.", ketQua.getError().orElseThrow().thongDiep());
        assertEquals(0, giaoDichCacLanGoi.get());
    }

    @Test
    void rejectsDoctorMismatch() {
        donThuocThanhVien.setMaBacSi(MA_BAC_SI + 1);

        KetQua<ApproveDonThuocBienNhan> ketQua =
                boXuLyThanhVien.handle(command(MA_DON_THUOC, MA_BAC_SI, BAC_SI_NGU_CANH));

        assertFailure(ketQua, "DOCTOR_MISMATCH");
        assertEquals("Chỉ bác sĩ kê đơn hoặc quản trị viên mới có quyền duyệt đơn.",
                ketQua.getError().orElseThrow().thongDiep());
        assertEquals(0, giaoDichCacLanGoi.get());
        assertTrue(kiemToanTrongGiaoDich.isEmpty());
    }

    @Test
    void rejectsPrescriptionNotInTemporaryState() {
        donThuocThanhVien.setTrangThai(TrangThaiDonThuoc.DA_DUYET);

        KetQua<ApproveDonThuocBienNhan> ketQua =
                boXuLyThanhVien.handle(command(MA_DON_THUOC, MA_BAC_SI, BAC_SI_NGU_CANH));

        assertFailure(ketQua, "INVALID_STATE");
        assertEquals("Chỉ có thể duyệt đơn thuốc đang ở trạng thái lưu tạm.",
                ketQua.getError().orElseThrow().thongDiep());
        assertEquals(0, giaoDichCacLanGoi.get());
    }

    @Test
    void rejectsPrescriptionWhenVisitEmrIsLocked() {
        luotKhamThanhVien.setEmrLocked(true);

        KetQua<ApproveDonThuocBienNhan> ketQua =
                boXuLyThanhVien.handle(command(MA_DON_THUOC, MA_BAC_SI, BAC_SI_NGU_CANH));

        assertFailure(ketQua, "EMR_LOCKED");
        assertEquals("Hồ sơ bệnh án đã bị khóa không thể duyệt đơn thuốc.",
                ketQua.getError().orElseThrow().thongDiep());
        assertEquals(0, giaoDichCacLanGoi.get());
    }

    @Test
    void deniesUnauthorizedRoleAndAuditsForbiddenAccess() {
        PhanQuyenNguCanh tiepDon =
                PhanQuyenTestFixture.nguCanh(3, 10, "RECEPTIONIST", MA_CO_SO, MA_KHOA, MA_PHIEN);

        KetQua<ApproveDonThuocBienNhan> ketQua =
                boXuLyThanhVien.handle(command(MA_DON_THUOC, MA_BAC_SI, tiepDon));

        assertFailure(ketQua, "AUTH_ACCESS_DENIED");
        assertEquals("Không được phép duyệt đơn thuốc trong phiên hiện tại.",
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

    private static ApproveDonThuocCommand command(
            int prescriptionId, int doctorId, PhanQuyenNguCanh context) {
        return new ApproveDonThuocCommand(
                prescriptionId,
                doctorId,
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
        assertEquals(KiemToanHanhDongMa.RX_APPROVED, audit.maHanhDong());
        assertEquals(KiemToanTaiNguyenLoai.PRESCRIPTION, audit.loaiTaiNguyen());
        assertEquals(MA_DON_THUOC, audit.idTaiNguyen());
        assertEquals(KiemToanKetQua.SUCCESS, audit.ketQua());
    }

    private static void assertFailure(KetQua<ApproveDonThuocBienNhan> result, String code) {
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
