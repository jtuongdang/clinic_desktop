package vn.clinicmanagement.application.examination;

import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;

import vn.clinicmanagement.application.examination.start.StartKhamBienNhan;
import vn.clinicmanagement.application.examination.start.StartKhamCommand;
import vn.clinicmanagement.application.examination.start.StartKhamHandler;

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
import vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham;
import vn.clinicmanagement.domain.examination.LuotKham;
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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StartKhamHandlerTest {
    private static final int MA_LUOT_KHAM = 501;
    private static final int MA_BAC_SI = 20;
    private static final int MA_CO_SO = 10;
    private static final int MA_KHOA = 30;
    private static final UUID MA_PHIEN = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID MA_LIEN_KET = UUID.fromString("22222222-2222-2222-2222-222222222222");

    private LuotKham luotKhamThanhVien;
    private final AtomicInteger luotKhamCacLanDoc = new AtomicInteger();
    private final AtomicInteger luotKhamCacCapNhat = new AtomicInteger();
    private final AtomicInteger giaoDichCacLanGoi = new AtomicInteger();
    private final List<HeThongKiemToanNhapLieu> kiemToanTrongGiaoDich = new ArrayList<>();
    private final List<HeThongKiemToanNhapLieu> docLapCacKiemToan = new ArrayList<>();
    private ILuotKhamRepository luotKhamKhoLuuTruThanhVien2;
    private ITransactionBoundary giaoDichRanhGioiThanhVien2;
    private StartKhamHandler boXuLyThanhVien;

    @BeforeEach
    void setUp() {
        luotKhamThanhVien = createVisit(TrangThaiLuotKham.CHO_KHAM);
        luotKhamCacLanDoc.set(0);
        luotKhamCacCapNhat.set(0);
        giaoDichCacLanGoi.set(0);
        kiemToanTrongGiaoDich.clear();
        docLapCacKiemToan.clear();

        luotKhamKhoLuuTruThanhVien2 = proxy(ILuotKhamRepository.class, (method, args) -> {
            if ("findTheoId".equals(method)) {
                luotKhamCacLanDoc.incrementAndGet();
                return luotKhamThanhVien != null && luotKhamThanhVien.getId() == (int) args[0]
                        ? Optional.of(luotKhamThanhVien)
                        : Optional.empty();
            }
            if ("capNhat".equals(method)) {
                luotKhamCacCapNhat.incrementAndGet();
            }
            return null;
        });
        giaoDichRanhGioiThanhVien2 = new ITransactionBoundary() {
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
        boXuLyThanhVien = PhanQuyenTestFixture.gan(new StartKhamHandler(luotKhamKhoLuuTruThanhVien2, giaoDichRanhGioiThanhVien2, kiemToan));
    }

    @Test
    void busyRoomDoesNotLeaveVisitStartedOrEmitStartEvent() {
        var rejecting=proxy(ILuotKhamRepository.class,(method,args)-> {
            if ("findTheoId".equals(method)) return Optional.of(luotKhamThanhVien);
            if ("capNhat".equals(method)) throw new IllegalStateException("Bác sĩ đang khám bệnh nhân khác.");
            return null;
        });
        var handler=PhanQuyenTestFixture.gan(new StartKhamHandler(rejecting,giaoDichRanhGioiThanhVien2,nullAudit()));
        var context=PhanQuyenTestFixture.nguCanh(MA_BAC_SI,4,"DOCTOR",MA_CO_SO,MA_KHOA,MA_PHIEN);
        var result=handler.handle(new StartKhamCommand(MA_LUOT_KHAM,MA_BAC_SI,context));
        assertTrue(result.isFailure());
        assertEquals("EXAM_START_CONFLICT",result.getError().orElseThrow().ma());
        assertEquals(TrangThaiLuotKham.CHO_KHAM,luotKhamThanhVien.getTrangThai());
        assertNull(luotKhamThanhVien.getThoiGianBatDauKham());
        assertTrue(luotKhamThanhVien.getDomainEvents().isEmpty());
    }

    private static IKiemToanWriteRepository nullAudit() {
        return (IKiemToanWriteRepository) java.lang.reflect.Proxy.newProxyInstance(
                IKiemToanWriteRepository.class.getClassLoader(),new Class<?>[]{IKiemToanWriteRepository.class},
                (p,m,a)->null);
    }

    @Test
    void startsWaitingVisitAndAuditsEmrStart() {
        KetQua<StartKhamBienNhan> ketQua = boXuLyThanhVien.handle(command(BAC_SI_NGU_CANH));

        assertTrue(ketQua.isSuccess());
        StartKhamBienNhan phieuThu = ketQua.getValue().orElseThrow();
        assertEquals(MA_LUOT_KHAM, phieuThu.idLuotKham());
        assertEquals(TrangThaiLuotKham.DANG_KHAM, phieuThu.trangThai());
        assertNotNull(phieuThu.thoiDiemBatDau());
        assertEquals(MA_BAC_SI, luotKhamThanhVien.getMaBacSi());
        assertEquals(TrangThaiLuotKham.DANG_KHAM, luotKhamThanhVien.getTrangThai());
        assertEquals(phieuThu.thoiDiemBatDau(), luotKhamThanhVien.getThoiGianBatDauKham());
        assertEquals(1, luotKhamCacLanDoc.get());
        assertEquals(1, luotKhamCacCapNhat.get());
        assertEquals(1, giaoDichCacLanGoi.get());
        assertEquals(1, kiemToanTrongGiaoDich.size());
        assertTrue(docLapCacKiemToan.isEmpty());

        HeThongKiemToanNhapLieu banGhi = kiemToanTrongGiaoDich.get(0);
        assertEquals(KiemToanHanhDongMa.EMR_STARTED, banGhi.maHanhDong());
        assertEquals(KiemToanTaiNguyenLoai.VISIT, banGhi.loaiTaiNguyen());
        assertEquals(MA_LUOT_KHAM, banGhi.idTaiNguyen());
        assertEquals(KiemToanKetQua.SUCCESS, banGhi.ketQua());
        assertEquals("DOCTOR", banGhi.maVaiTro());
    }

    @Test
    void rejectsMissingVisit() {
        luotKhamThanhVien = null;

        KetQua<StartKhamBienNhan> ketQua = boXuLyThanhVien.handle(command(BAC_SI_NGU_CANH));

        assertFailure(ketQua, "NOT_FOUND");
        assertEquals("Không tìm thấy lượt khám.", ketQua.getError().orElseThrow().thongDiep());
        assertEquals(1, giaoDichCacLanGoi.get());
        assertEquals(0, luotKhamCacCapNhat.get());
        assertTrue(kiemToanTrongGiaoDich.isEmpty());
    }

    @Test
    void rejectsVisitAlreadyInProgress() {
        rejectsVisitInState(TrangThaiLuotKham.DANG_KHAM);
    }

    @Test
    void rejectsCompletedVisit() {
        rejectsVisitInState(TrangThaiLuotKham.HOAN_THANH);
    }

    @Test
    void deniesReceptionistAndWritesForbiddenAudit() {
        KetQua<StartKhamBienNhan> ketQua = boXuLyThanhVien.handle(command(TIEP_DON_NGU_CANH));

        assertDenial(ketQua, "RECEPTIONIST");
    }

    @Test
    void deniesOtherAuthenticatedRoleAndWritesForbiddenAudit() {
        PhanQuyenNguCanh vaiTroKhac = PhanQuyenTestFixture.nguCanh(
                3, 30, "NURSE", MA_CO_SO, MA_KHOA, MA_PHIEN);

        KetQua<StartKhamBienNhan> ketQua = boXuLyThanhVien.handle(command(vaiTroKhac));

        assertDenial(ketQua, "NURSE");
    }

    @Test
    void rejectsInvalidIdentifiersBeforeAuthorizationOrTransaction() {
        KetQua<StartKhamBienNhan> khongHopLeLuotKham = boXuLyThanhVien.handle(
                new StartKhamCommand(0, MA_BAC_SI, BAC_SI_NGU_CANH));
        KetQua<StartKhamBienNhan> khongHopLeBacSi = boXuLyThanhVien.handle(
                new StartKhamCommand(MA_LUOT_KHAM, 0, BAC_SI_NGU_CANH));

        assertFailure(khongHopLeLuotKham, "VALIDATION_ERROR");
        assertFailure(khongHopLeBacSi, "VALIDATION_ERROR");
        assertEquals("Thông tin bắt đầu khám không hợp lệ.", khongHopLeLuotKham.getError().orElseThrow().thongDiep());
        assertEquals("Thông tin bắt đầu khám không hợp lệ.", khongHopLeBacSi.getError().orElseThrow().thongDiep());
        assertEquals(0, giaoDichCacLanGoi.get());
        assertEquals(0, luotKhamCacLanDoc.get());
    }

    private void rejectsVisitInState(TrangThaiLuotKham state) {
        luotKhamThanhVien.setTrangThai(state);
        Integer banGocMaBacSi = luotKhamThanhVien.getMaBacSi();

        KetQua<StartKhamBienNhan> ketQua = boXuLyThanhVien.handle(command(BAC_SI_NGU_CANH));

        assertFailure(ketQua, "INVALID_STATE");
        assertEquals("Lượt khám không ở trạng thái chờ khám.", ketQua.getError().orElseThrow().thongDiep());
        assertEquals(banGocMaBacSi, luotKhamThanhVien.getMaBacSi());
        assertEquals(0, luotKhamCacCapNhat.get());
        assertTrue(kiemToanTrongGiaoDich.isEmpty());
    }

    private void assertDenial(KetQua<StartKhamBienNhan> result, String roleCode) {
        assertFailure(result, "AUTHORIZATION_DENIED");
        assertEquals(0, giaoDichCacLanGoi.get());
        assertEquals(0, luotKhamCacLanDoc.get());
        assertEquals(0, luotKhamCacCapNhat.get());
        assertTrue(kiemToanTrongGiaoDich.isEmpty());
        assertEquals(1, docLapCacKiemToan.size());

        HeThongKiemToanNhapLieu banGhi = docLapCacKiemToan.get(0);
        assertEquals(KiemToanHanhDongMa.AUTH_ACCESS_DENIED, banGhi.maHanhDong());
        assertEquals(KiemToanKetQua.DENIED, banGhi.ketQua());
        assertEquals(KiemToanLyDoMa.AUTH_FORBIDDEN, banGhi.maLyDo());
        assertEquals(roleCode, banGhi.maVaiTro());
        assertNull(banGhi.loaiTaiNguyen());
        assertNull(banGhi.idTaiNguyen());
    }

    private static void assertFailure(KetQua<StartKhamBienNhan> result, String code) {
        assertFalse(result.isSuccess());
        assertEquals(code, result.getErrorCode().orElse(null));
    }

    private static StartKhamCommand command(PhanQuyenNguCanh context) {
        KiemToanTacNhanNguCanh nguoiThucHien = new KiemToanTacNhanNguCanh(
                context.idNhanVien(),
                context.idVaiTro(),
                context.maVaiTro(),
                context.idCoSo(),
                context.idKhoa(),
                "WS-01",
                MA_LIEN_KET);
        return new StartKhamCommand(MA_LUOT_KHAM, MA_BAC_SI, context, nguoiThucHien);
    }

    private static LuotKham createVisit(TrangThaiLuotKham state) {
        LuotKham ketQua = new LuotKham();
        ketQua.setMaCoSo(MA_CO_SO);
        ketQua.setMaKhoa(MA_KHOA);
        ketQua.setId(MA_LUOT_KHAM);
        ketQua.setTrangThai(state);
        return ketQua;
    }

    private static final PhanQuyenNguCanh BAC_SI_NGU_CANH =
            PhanQuyenTestFixture.nguCanh(2, 20, "DOCTOR", MA_CO_SO, MA_KHOA, MA_PHIEN);
    private static final PhanQuyenNguCanh TIEP_DON_NGU_CANH =
            PhanQuyenTestFixture.nguCanh(1, 10, "RECEPTIONIST", MA_CO_SO, MA_KHOA, MA_PHIEN);

    @FunctionalInterface
    private interface Invocation {
        Object invoke(String method, Object[] args);
    }

    private static <T> T proxy(Class<T> type, Invocation invocation) {
        Object doiTuongDaiDien = Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (instance, method, args) -> {
            if (method.getDeclaringClass() == Object.class) {
                return switch (method.getName()) {
                    case "equals" -> instance == args[0];
                    case "hashCode" -> System.identityHashCode(instance);
                    case "toString" -> type.getSimpleName() + " test proxy";
                    default -> null;
                };
            }
            return invocation.invoke(method.getName(), args);
        });
        return type.cast(doiTuongDaiDien);
    }
}
