package vn.clinicmanagement.application.examination;

import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;

import vn.clinicmanagement.application.examination.update.UpdateEMRLamSangRecordBienNhan;
import vn.clinicmanagement.application.examination.update.UpdateEMRLamSangRecordCommand;
import vn.clinicmanagement.application.examination.update.UpdateEMRLamSangRecordHandler;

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
import static org.junit.jupiter.api.Assertions.assertTrue;

class UpdateEMRLamSangRecordHandlerTest {
    private static final int MA_LUOT_KHAM = 501;
    private static final int MA_BAC_SI = 20;
    private static final int KHAC_MA_BAC_SI = 99;
    private static final int MA_CO_SO = 10;
    private static final int MA_KHOA = 30;
    private static final UUID MA_PHIEN = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID MA_LIEN_KET = UUID.fromString("22222222-2222-2222-2222-222222222222");

    private static final PhanQuyenNguCanh BAC_SI_NGU_CANH =
            PhanQuyenTestFixture.nguCanh(2, MA_BAC_SI, "DOCTOR", MA_CO_SO, MA_KHOA, MA_PHIEN);
    private static final PhanQuyenNguCanh TIEP_DON_NGU_CANH =
            PhanQuyenTestFixture.nguCanh(1, 33, "RECEPTIONIST", MA_CO_SO, MA_KHOA, MA_PHIEN);

    private LuotKham luotKhamThanhVien;
    private final AtomicInteger luotKhamCacLanDoc = new AtomicInteger();
    private final AtomicInteger luotKhamCacCapNhat = new AtomicInteger();
    private final AtomicInteger giaoDichCacLanGoi = new AtomicInteger();
    private final List<HeThongKiemToanNhapLieu> kiemToanTrongGiaoDich = new ArrayList<>();
    private final List<HeThongKiemToanNhapLieu> docLapCacKiemToan = new ArrayList<>();
    private ILuotKhamRepository luotKhamKhoLuuTruThanhVien2;
    private UpdateEMRLamSangRecordHandler boXuLyThanhVien;

    @BeforeEach
    void setUp() {
        luotKhamThanhVien = createVisit(TrangThaiLuotKham.DANG_KHAM);
        luotKhamThanhVien.setMaBacSi(MA_BAC_SI);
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

        ITransactionBoundary giaoDichRanhGioi = new ITransactionBoundary() {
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
            public void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu entry) {}

            @Override
            public void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu entry) {}
        };

        boXuLyThanhVien = PhanQuyenTestFixture.gan(new UpdateEMRLamSangRecordHandler(luotKhamKhoLuuTruThanhVien2, giaoDichRanhGioi, kiemToan));
    }

    @Test
    void handle_shouldSucceed_whenDoctorUpdatesActiveEmr() {
        UpdateEMRLamSangRecordCommand lenh = new UpdateEMRLamSangRecordCommand(
                MA_LUOT_KHAM,
                MA_BAC_SI,
                "Ho khan 3 ngay",
                "Khoe manh",
                "Khong ghi nhan",
                "The trang tot",
                "Hong do nhe, phoi trong",
                "Viem hong cap ngay thu 3",
                "Ke don thuoc ngoai tru",
                "Uong nhieu nuoc am",
                BAC_SI_NGU_CANH,
                actorContext(BAC_SI_NGU_CANH)
        );

        KetQua<UpdateEMRLamSangRecordBienNhan> ketQua = boXuLyThanhVien.handle(lenh);

        assertTrue(ketQua.isSuccess());
        UpdateEMRLamSangRecordBienNhan phieuThu = ketQua.getValue().orElseThrow();
        assertNotNull(phieuThu);
        assertEquals(MA_LUOT_KHAM, phieuThu.idLuotKham());
        assertFalse(phieuThu.hoSoDienTuDaKhoa());
        assertNotNull(phieuThu.thoiDiemCapNhat());

        assertEquals("Ho khan 3 ngay", luotKhamThanhVien.getQuaTrinhBenhLy());
        assertEquals("Khoe manh", luotKhamThanhVien.getTienSuBanThan());
        assertEquals("Khong ghi nhan", luotKhamThanhVien.getTienSuGiaDinh());
        assertEquals("The trang tot", luotKhamThanhVien.getKhamToanThan());
        assertEquals("Hong do nhe, phoi trong", luotKhamThanhVien.getKhamBoPhan());
        assertEquals("Viem hong cap ngay thu 3", luotKhamThanhVien.getTomTatBenhAn());
        assertEquals("Ke don thuoc ngoai tru", luotKhamThanhVien.getHuongDieuTri());
        assertEquals("Uong nhieu nuoc am", luotKhamThanhVien.getLoiDanBacSi());

        assertEquals(1, luotKhamCacCapNhat.get());
        assertEquals(1, giaoDichCacLanGoi.get());
        assertEquals(1, kiemToanTrongGiaoDich.size());

        HeThongKiemToanNhapLieu kiemToanBanGhi = kiemToanTrongGiaoDich.get(0);
        assertEquals(KiemToanHanhDongMa.EMR_UPDATED, kiemToanBanGhi.maHanhDong());
        assertEquals(KiemToanTaiNguyenLoai.VISIT, kiemToanBanGhi.loaiTaiNguyen());
        assertEquals(MA_LUOT_KHAM, kiemToanBanGhi.idTaiNguyen());
        assertEquals(KiemToanKetQua.SUCCESS, kiemToanBanGhi.ketQua());
    }

    @Test
    void handle_shouldFail_whenValidationFails() {
        UpdateEMRLamSangRecordCommand lenh = new UpdateEMRLamSangRecordCommand(
                0,
                MA_BAC_SI,
                "Test", null, null, null, null, null, null, null,
                BAC_SI_NGU_CANH,
                actorContext(BAC_SI_NGU_CANH)
        );

        KetQua<UpdateEMRLamSangRecordBienNhan> ketQua = boXuLyThanhVien.handle(lenh);

        assertFalse(ketQua.isSuccess());
        assertEquals("VALIDATION_ERROR", ketQua.getErrorCode().orElse(""));
        assertEquals(0, luotKhamCacLanDoc.get());
        assertEquals(0, luotKhamCacCapNhat.get());
    }

    @Test
    void handle_shouldDeny_whenCallerIsReceptionist() {
        UpdateEMRLamSangRecordCommand lenh = new UpdateEMRLamSangRecordCommand(
                MA_LUOT_KHAM,
                MA_BAC_SI,
                "Test", null, null, null, null, null, null, null,
                TIEP_DON_NGU_CANH,
                actorContext(TIEP_DON_NGU_CANH)
        );

        KetQua<UpdateEMRLamSangRecordBienNhan> ketQua = boXuLyThanhVien.handle(lenh);

        assertFalse(ketQua.isSuccess());
        assertEquals("AUTHORIZATION_DENIED", ketQua.getErrorCode().orElse(""));
        assertEquals(0, giaoDichCacLanGoi.get());
        assertEquals(1, docLapCacKiemToan.size());

        HeThongKiemToanNhapLieu kiemToanBanGhi = docLapCacKiemToan.get(0);
        assertEquals(KiemToanHanhDongMa.AUTH_ACCESS_DENIED, kiemToanBanGhi.maHanhDong());
        assertEquals(KiemToanKetQua.DENIED, kiemToanBanGhi.ketQua());
        assertEquals(KiemToanLyDoMa.AUTH_FORBIDDEN, kiemToanBanGhi.maLyDo());
    }

    @Test
    void handle_shouldDeny_whenSessionContextNull() {
        UpdateEMRLamSangRecordCommand lenh = new UpdateEMRLamSangRecordCommand(
                MA_LUOT_KHAM,
                MA_BAC_SI,
                "Test", null, null, null, null, null, null, null,
                null,
                actorContext(BAC_SI_NGU_CANH)
        );

        KetQua<UpdateEMRLamSangRecordBienNhan> ketQua = boXuLyThanhVien.handle(lenh);

        assertFalse(ketQua.isSuccess());
        assertEquals("AUTHORIZATION_DENIED", ketQua.getErrorCode().orElse(""));
        assertEquals(1, docLapCacKiemToan.size());
    }

    @Test
    void handle_shouldFail_whenVisitNotFound() {
        UpdateEMRLamSangRecordCommand lenh = new UpdateEMRLamSangRecordCommand(
                9999,
                MA_BAC_SI,
                "Test", null, null, null, null, null, null, null,
                BAC_SI_NGU_CANH,
                actorContext(BAC_SI_NGU_CANH)
        );

        KetQua<UpdateEMRLamSangRecordBienNhan> ketQua = boXuLyThanhVien.handle(lenh);

        assertFalse(ketQua.isSuccess());
        assertEquals("NOT_FOUND", ketQua.getErrorCode().orElse(""));
        assertEquals(0, luotKhamCacCapNhat.get());
    }

    @Test
    void handle_shouldFail_whenDoctorMismatch() {
        UpdateEMRLamSangRecordCommand lenh = new UpdateEMRLamSangRecordCommand(
                MA_LUOT_KHAM,
                KHAC_MA_BAC_SI,
                "Test", null, null, null, null, null, null, null,
                BAC_SI_NGU_CANH,
                actorContext(BAC_SI_NGU_CANH)
        );

        KetQua<UpdateEMRLamSangRecordBienNhan> ketQua = boXuLyThanhVien.handle(lenh);

        assertFalse(ketQua.isSuccess());
        assertEquals("DOCTOR_MISMATCH", ketQua.getErrorCode().orElse(""));
        assertEquals(0, luotKhamCacCapNhat.get());
    }

    @Test
    void handle_shouldFail_whenEmrAlreadyLocked() {
        luotKhamThanhVien.completeExam();
        luotKhamThanhVien.lockEmr("SIG-123", MA_BAC_SI);
        UpdateEMRLamSangRecordCommand lenh = new UpdateEMRLamSangRecordCommand(
                MA_LUOT_KHAM,
                MA_BAC_SI,
                "Test", null, null, null, null, null, null, null,
                BAC_SI_NGU_CANH,
                actorContext(BAC_SI_NGU_CANH)
        );

        KetQua<UpdateEMRLamSangRecordBienNhan> ketQua = boXuLyThanhVien.handle(lenh);

        assertFalse(ketQua.isSuccess());
        assertEquals("EMR_ALREADY_LOCKED", ketQua.getErrorCode().orElse(""));
        assertEquals(0, luotKhamCacCapNhat.get());
    }

    @Test
    void handle_shouldFail_whenVisitNotDangKham() {
        luotKhamThanhVien.setTrangThai(TrangThaiLuotKham.CHO_KHAM);
        UpdateEMRLamSangRecordCommand lenh = new UpdateEMRLamSangRecordCommand(
                MA_LUOT_KHAM,
                MA_BAC_SI,
                "Test", null, null, null, null, null, null, null,
                BAC_SI_NGU_CANH,
                actorContext(BAC_SI_NGU_CANH)
        );

        KetQua<UpdateEMRLamSangRecordBienNhan> ketQua = boXuLyThanhVien.handle(lenh);

        assertFalse(ketQua.isSuccess());
        assertEquals("INVALID_STATE", ketQua.getErrorCode().orElse(""));
        assertEquals(0, luotKhamCacCapNhat.get());
    }

    private static LuotKham createVisit(TrangThaiLuotKham state) {
        LuotKham v = new LuotKham();
        v.setId(MA_LUOT_KHAM);
        v.setMaBenhNhan(101);
        v.setMaCoSo(MA_CO_SO);
        v.setMaKhoa(MA_KHOA);
        v.setTrangThai(state);
        return v;
    }

    private static KiemToanTacNhanNguCanh actorContext(PhanQuyenNguCanh context) {
        return new KiemToanTacNhanNguCanh(
                context.idNhanVien(),
                context.idVaiTro(),
                context.maVaiTro(),
                context.idCoSo(),
                context.idKhoa(),
                "WS-TEST-01",
                MA_LIEN_KET);
    }

    @SuppressWarnings("unchecked")
    private static <T> T proxy(Class<T> type, InvocationHandler handler) {
        return (T) Proxy.newProxyInstance(
                type.getClassLoader(),
                new Class<?>[]{type},
                (proxy, method, args) -> handler.invoke(method.getName(), args == null ? new Object[0] : args)
        );
    }

    @FunctionalInterface
    private interface InvocationHandler {
        Object invoke(String method, Object[] args) throws Throwable;
    }
}
