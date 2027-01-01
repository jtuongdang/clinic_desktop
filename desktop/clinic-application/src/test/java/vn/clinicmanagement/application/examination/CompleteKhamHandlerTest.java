package vn.clinicmanagement.application.examination;

import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;

import vn.clinicmanagement.application.examination.complete.CompleteKhamBienNhan;
import vn.clinicmanagement.application.examination.complete.CompleteKhamCommand;
import vn.clinicmanagement.application.examination.complete.CompleteKhamHandler;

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
import vn.clinicmanagement.domain.common.enums.HuongXuTri;
import vn.clinicmanagement.domain.common.enums.KetQuaDieuTri;
import vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.repositories.ILuotKhamRepository;

import java.lang.reflect.Proxy;
import java.time.LocalDate;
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

class CompleteKhamHandlerTest {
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
    private CompleteKhamHandler boXuLyThanhVien;

    private boolean coChanDoan = true;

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
            if ("daCoChanDoan".equals(method)) return coChanDoan;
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
            public void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu entry) {
            }

            @Override
            public void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu entry) {
            }
        };
        boXuLyThanhVien = PhanQuyenTestFixture.gan(new CompleteKhamHandler(luotKhamKhoLuuTruThanhVien2, giaoDichRanhGioi, kiemToan));
    }

    @Test
    void completesExamAndAuditsEmrCompletion() {
        LocalDate taiKham = LocalDate.of(2026, 12, 1);
        CompleteKhamCommand lenh = new CompleteKhamCommand(
                MA_LUOT_KHAM, MA_BAC_SI, KetQuaDieuTri.DO_GIAM, HuongXuTri.HEN_TAI_KHAM,
                "Tái khám theo lịch.", taiKham, BAC_SI_NGU_CANH, actor(BAC_SI_NGU_CANH));

        KetQua<CompleteKhamBienNhan> ketQua = boXuLyThanhVien.handle(lenh);

        assertTrue(ketQua.isSuccess());
        CompleteKhamBienNhan phieuThu = ketQua.getValue().orElseThrow();
        assertEquals(MA_LUOT_KHAM, phieuThu.idLuotKham());
        assertEquals(TrangThaiLuotKham.HOAN_THANH, phieuThu.trangThai());
        assertNotNull(phieuThu.thoiDiemHoanThanh());
        assertEquals(TrangThaiLuotKham.HOAN_THANH, luotKhamThanhVien.getTrangThai());
        assertEquals(phieuThu.thoiDiemHoanThanh(), luotKhamThanhVien.getThoiGianKetThucKham());
        assertEquals(KetQuaDieuTri.DO_GIAM, luotKhamThanhVien.getKetQuaDieuTri());
        assertEquals(HuongXuTri.HEN_TAI_KHAM, luotKhamThanhVien.getHuongXuTri());
        assertEquals("Tái khám theo lịch.", luotKhamThanhVien.getLoiDanBacSi());
        assertEquals(taiKham, luotKhamThanhVien.getNgayHenTaiKham());
        assertEquals(1, luotKhamCacLanDoc.get());
        assertEquals(1, luotKhamCacCapNhat.get());
        assertEquals(1, giaoDichCacLanGoi.get());
        assertEquals(1, kiemToanTrongGiaoDich.size());
        assertTrue(docLapCacKiemToan.isEmpty());

        HeThongKiemToanNhapLieu banGhi = kiemToanTrongGiaoDich.get(0);
        assertEquals(KiemToanHanhDongMa.EMR_COMPLETED, banGhi.maHanhDong());
        assertEquals(KiemToanTaiNguyenLoai.VISIT, banGhi.loaiTaiNguyen());
        assertEquals(MA_LUOT_KHAM, banGhi.idTaiNguyen());
        assertEquals(KiemToanKetQua.SUCCESS, banGhi.ketQua());
        assertEquals("DOCTOR", banGhi.maVaiTro());
    }

    @Test
    void requiresDiagnosisUnlessPatientLeft() {
        coChanDoan = false;
        assertEquals("DIAGNOSIS_REQUIRED", boXuLyThanhVien.handle(command(BAC_SI_NGU_CANH)).getErrorCode().orElseThrow());
        assertEquals(0, luotKhamCacCapNhat.get());
        assertTrue(boXuLyThanhVien.handle(new CompleteKhamCommand(MA_LUOT_KHAM, MA_BAC_SI, KetQuaDieuTri.DO_GIAM, HuongXuTri.BO_KHAM,
                "Bệnh nhân bỏ về.", null, BAC_SI_NGU_CANH, actor(BAC_SI_NGU_CANH))).isSuccess());
    }

    @Test
    void rejectsMissingVisit() {
        luotKhamThanhVien = null;

        KetQua<CompleteKhamBienNhan> ketQua = boXuLyThanhVien.handle(command(BAC_SI_NGU_CANH));

        assertFailure(ketQua, "NOT_FOUND");
        assertEquals("Không tìm thấy lượt khám.", ketQua.getError().orElseThrow().thongDiep());
        assertEquals(1, giaoDichCacLanGoi.get());
        assertEquals(0, luotKhamCacCapNhat.get());
        assertTrue(kiemToanTrongGiaoDich.isEmpty());
    }

    @Test
    void rejectsVisitNotInProgress() {
        luotKhamThanhVien.setTrangThai(TrangThaiLuotKham.CHO_KHAM);

        KetQua<CompleteKhamBienNhan> ketQua = boXuLyThanhVien.handle(command(BAC_SI_NGU_CANH));

        assertFailure(ketQua, "INVALID_STATE");
        assertEquals("Lượt khám không ở trạng thái đang khám.", ketQua.getError().orElseThrow().thongDiep());
        assertEquals(0, luotKhamCacCapNhat.get());
        assertTrue(kiemToanTrongGiaoDich.isEmpty());
    }

    @Test
    void rejectsEmrLockedVisit() {
        luotKhamThanhVien.lockEmr("synthetic-signature", MA_BAC_SI);

        KetQua<CompleteKhamBienNhan> ketQua = boXuLyThanhVien.handle(command(BAC_SI_NGU_CANH));

        assertFailure(ketQua, "INVALID_STATE");
        assertTrue(ketQua.getError().orElseThrow().thongDiep().contains("đã được ký số và khóa an toàn"));
        assertEquals(0, luotKhamCacCapNhat.get());
        assertTrue(kiemToanTrongGiaoDich.isEmpty());
    }

    @Test
    void rejectsDoctorMismatch() {
        luotKhamThanhVien.setMaBacSi(MA_BAC_SI + 1);

        KetQua<CompleteKhamBienNhan> ketQua = boXuLyThanhVien.handle(command(BAC_SI_NGU_CANH));

        assertFailure(ketQua, "DOCTOR_MISMATCH");
        assertEquals("Chỉ bác sĩ phụ trách mới có quyền kết thúc lượt khám.",
                ketQua.getError().orElseThrow().thongDiep());
        assertEquals(0, luotKhamCacCapNhat.get());
        assertTrue(kiemToanTrongGiaoDich.isEmpty());
    }

    @Test
    void allowsAdminToCompleteVisitWithFollowUpDate() {
        luotKhamThanhVien.setMaBacSi(MA_BAC_SI + 1);
        PhanQuyenNguCanh quanTriNguCanh = PhanQuyenTestFixture.nguCanh(
                1, 1, "ADMIN", MA_CO_SO, MA_KHOA, MA_PHIEN);
        java.time.LocalDate taiKham = java.time.LocalDate.of(2026, 11, 25);

        KetQua<CompleteKhamBienNhan> ketQua = boXuLyThanhVien.handle(new CompleteKhamCommand(
                MA_LUOT_KHAM, 1,
                vn.clinicmanagement.domain.common.enums.KetQuaDieuTri.KHOI,
                vn.clinicmanagement.domain.common.enums.HuongXuTri.CHO_VE_TOA,
                "Tái khám đúng hẹn",
                taiKham,
                quanTriNguCanh,
                actor(quanTriNguCanh)));

        assertTrue(ketQua.isSuccess());
        assertEquals(taiKham, luotKhamThanhVien.getNgayHenTaiKham());
        assertEquals(TrangThaiLuotKham.HOAN_THANH, luotKhamThanhVien.getTrangThai());
        assertEquals(1, luotKhamCacCapNhat.get());
    }

    @Test
    void recordsDropOutAsCancelledAndClearsReexam() {
        luotKhamThanhVien.setNgayHenTaiKham(LocalDate.of(2026, 12, 1));
        KetQua<CompleteKhamBienNhan> ketQua = boXuLyThanhVien.handle(new CompleteKhamCommand(
                MA_LUOT_KHAM, MA_BAC_SI, KetQuaDieuTri.KHONG_THAY_DOI, HuongXuTri.BO_KHAM,
                "Bệnh nhân tự ý bỏ khám", null, null, null, null, null, BAC_SI_NGU_CANH));

        assertTrue(ketQua.isSuccess());
        assertEquals(TrangThaiLuotKham.DA_HUY, luotKhamThanhVien.getTrangThai());
        assertEquals(HuongXuTri.BO_KHAM, luotKhamThanhVien.getHuongXuTri());
        assertNull(luotKhamThanhVien.getNgayHenTaiKham());
    }

    @Test
    void enforcesDeceasedResultAndNoFollowUpWhenHuongXuTriIsTuVong() {
        KetQua<CompleteKhamBienNhan> ketQua = boXuLyThanhVien.handle(new CompleteKhamCommand(
                MA_LUOT_KHAM, MA_BAC_SI, KetQuaDieuTri.KHOI, HuongXuTri.TU_VONG,
                "Tử vong ngoại viện", LocalDate.of(2026, 12, 1), null, null, null, null, BAC_SI_NGU_CANH));

        assertTrue(ketQua.isSuccess());
        assertEquals(KetQuaDieuTri.TU_VONG, luotKhamThanhVien.getKetQuaDieuTri());
        assertEquals(HuongXuTri.TU_VONG, luotKhamThanhVien.getHuongXuTri());
        assertNull(luotKhamThanhVien.getNgayHenTaiKham());
    }

    @Test
    void hidesUnimplementedPaperworkWithoutChangingTheRecord() {
        luotKhamThanhVien.setSoNgayNghiHuongBHXH(5);
        var ketQua = boXuLyThanhVien.handle(new CompleteKhamCommand(MA_LUOT_KHAM, MA_BAC_SI, null,
                HuongXuTri.CAP_GIAY_TO, "", null, BAC_SI_NGU_CANH));
        assertFailure(ketQua, "UNSUPPORTED_DISPOSITION");
        assertEquals(5, luotKhamThanhVien.getSoNgayNghiHuongBHXH());
        assertEquals(TrangThaiLuotKham.DANG_KHAM, luotKhamThanhVien.getTrangThai());
        assertEquals(0, luotKhamCacCapNhat.get());
    }

    @Test
    void rejectsDeathResultWhenDischargeIsSelected() {
        var ketQua = boXuLyThanhVien.handle(new CompleteKhamCommand(MA_LUOT_KHAM, MA_BAC_SI, KetQuaDieuTri.TU_VONG,
                HuongXuTri.CHO_VE_TOA, "", null, BAC_SI_NGU_CANH));
        assertFailure(ketQua, "INCONSISTENT_DISPOSITION");
        assertEquals(TrangThaiLuotKham.DANG_KHAM, luotKhamThanhVien.getTrangThai());
        assertEquals(0, luotKhamCacCapNhat.get());
    }

    @Test
    void rejectsFutureDispositionTimestamp() {
        java.time.LocalDateTime thoiGianTacVuNen = java.time.LocalDateTime.now().plusHours(2);
        KetQua<CompleteKhamBienNhan> ketQua = boXuLyThanhVien.handle(new CompleteKhamCommand(
                MA_LUOT_KHAM, MA_BAC_SI, KetQuaDieuTri.KHOI, HuongXuTri.CHO_VE_TOA,
                "", null, thoiGianTacVuNen, null, null, null, BAC_SI_NGU_CANH));

        assertFailure(ketQua, "INVALID_STATE");
        assertEquals(0, luotKhamCacCapNhat.get());
    }

    @Test
    void deniesReceptionistAndWritesForbiddenAudit() {
        assertDenial(command(TIEP_DON_NGU_CANH), "RECEPTIONIST");
    }

    @Test
    void deniesOtherAuthenticatedRoleAndWritesForbiddenAudit() {
        PhanQuyenNguCanh vaiTroKhac = PhanQuyenTestFixture.nguCanh(
                3, 30, "NURSE", MA_CO_SO, MA_KHOA, MA_PHIEN);

        assertDenial(command(vaiTroKhac), "NURSE");
    }

    @Test
    void deniesMissingSessionAndWritesAnonymousForbiddenAudit() {
        assertDenial(new CompleteKhamCommand(
                MA_LUOT_KHAM, MA_BAC_SI, null, null, null, null, null, null), null);
    }

    @Test
    void rejectsInvalidIdentifiersBeforeAuthorizationOrTransaction() {
        KetQua<CompleteKhamBienNhan> khongHopLeLuotKham = boXuLyThanhVien.handle(
                new CompleteKhamCommand(0, MA_BAC_SI, BAC_SI_NGU_CANH));
        KetQua<CompleteKhamBienNhan> khongHopLeBacSi = boXuLyThanhVien.handle(
                new CompleteKhamCommand(MA_LUOT_KHAM, 0, BAC_SI_NGU_CANH));

        assertFailure(khongHopLeLuotKham, "VALIDATION_ERROR");
        assertFailure(khongHopLeBacSi, "VALIDATION_ERROR");
        assertEquals("Thông tin kết thúc khám không hợp lệ.", khongHopLeLuotKham.getError().orElseThrow().thongDiep());
        assertEquals("Thông tin kết thúc khám không hợp lệ.", khongHopLeBacSi.getError().orElseThrow().thongDiep());
        assertEquals(0, giaoDichCacLanGoi.get());
        assertEquals(0, luotKhamCacLanDoc.get());
    }

    private void assertDenial(CompleteKhamCommand command, String roleCode) {
        KetQua<CompleteKhamBienNhan> ketQua = boXuLyThanhVien.handle(command);

        assertFailure(ketQua, "AUTHORIZATION_DENIED");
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
        if (roleCode == null) {
            assertNull(banGhi.idNhanVienTacDong());
        }
        assertNull(banGhi.loaiTaiNguyen());
        assertNull(banGhi.idTaiNguyen());
    }

    private static void assertFailure(KetQua<CompleteKhamBienNhan> result, String code) {
        assertFalse(result.isSuccess());
        assertEquals(code, result.getErrorCode().orElse(null));
    }

    private static CompleteKhamCommand command(PhanQuyenNguCanh context) {
        return new CompleteKhamCommand(
                MA_LUOT_KHAM, MA_BAC_SI, null, null, null, null, context, actor(context));
    }

    private static KiemToanTacNhanNguCanh actor(PhanQuyenNguCanh context) {
        return new KiemToanTacNhanNguCanh(
                context.idNhanVien(),
                context.idVaiTro(),
                context.maVaiTro(),
                context.idCoSo(),
                context.idKhoa(),
                "WS-01",
                MA_LIEN_KET);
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
