package vn.clinicmanagement.application.examination;

import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;

import vn.clinicmanagement.application.examination.add.AddChanDoanBienNhan;
import vn.clinicmanagement.application.examination.add.AddChanDoanCommand;
import vn.clinicmanagement.application.examination.add.AddChanDoanHandler;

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
import vn.clinicmanagement.domain.examination.ChanDoan;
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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AddChanDoanHandlerTest {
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
    private AddChanDoanHandler boXuLyThanhVien;

    @BeforeEach
    void setUp() {
        luotKhamThanhVien = new LuotKham();
        luotKhamThanhVien.setMaCoSo(MA_CO_SO);
        luotKhamThanhVien.setMaKhoa(MA_KHOA);
        luotKhamThanhVien.setId(MA_LUOT_KHAM);
        luotKhamThanhVien.setMaBacSi(MA_BAC_SI);
        luotKhamThanhVien.setTrangThai(TrangThaiLuotKham.DANG_KHAM);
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
            public void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu entry) {
            }

            @Override
            public void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu entry) {
            }
        };
        boXuLyThanhVien = PhanQuyenTestFixture.gan(new AddChanDoanHandler(luotKhamKhoLuuTruThanhVien2, giaoDichRanhGioi, kiemToan));
    }

    @Test
    void addsPrimaryDiagnosisAndDemotesPreviousPrimary() {
        ChanDoan truocChinh = diagnosis("Chẩn đoán chính cũ", true);
        luotKhamThanhVien.getChanDoans().add(truocChinh);

        KetQua<AddChanDoanBienNhan> ketQua = boXuLyThanhVien.handle(new AddChanDoanCommand(
                MA_LUOT_KHAM, MA_BAC_SI, 700, "  Viêm họng cấp  ", true, null,
                BAC_SI_NGU_CANH, actor(BAC_SI_NGU_CANH)));

        assertTrue(ketQua.isSuccess());
        AddChanDoanBienNhan phieuThu = ketQua.getValue().orElseThrow();
        assertEquals(MA_LUOT_KHAM, phieuThu.idLuotKham());
        assertEquals("Viêm họng cấp", phieuThu.chanDoanDangChu());
        assertTrue(phieuThu.laChinh());
        assertEquals("XAC_DINH", phieuThu.loaiChanDoan());
        assertNotNull(phieuThu.thoiDiemThem());
        assertFalse(truocChinh.isLaChinh());
        assertEquals(2, luotKhamThanhVien.getChanDoans().size());

        ChanDoan daThem = luotKhamThanhVien.getChanDoans().get(1);
        assertEquals(MA_LUOT_KHAM, daThem.getMaLuotKham());
        assertEquals(700, daThem.getMaICD());
        assertEquals("Viêm họng cấp", daThem.getChanDoanText());
        assertTrue(daThem.isLaChinh());
        assertEquals("XAC_DINH", daThem.getLoaiChanDoan());
        assertSame(luotKhamThanhVien, daThem.getLuotKham());
        assertEquals(1, luotKhamCacLanDoc.get());
        assertEquals(1, luotKhamCacCapNhat.get());
        assertEquals(1, giaoDichCacLanGoi.get());
        assertEquals(1, kiemToanTrongGiaoDich.size());
        assertTrue(docLapCacKiemToan.isEmpty());

        HeThongKiemToanNhapLieu kiemToan = kiemToanTrongGiaoDich.get(0);
        assertEquals(KiemToanHanhDongMa.EMR_UPDATED, kiemToan.maHanhDong());
        assertEquals(KiemToanTaiNguyenLoai.VISIT, kiemToan.loaiTaiNguyen());
        assertEquals(MA_LUOT_KHAM, kiemToan.idTaiNguyen());
        assertEquals(KiemToanKetQua.SUCCESS, kiemToan.ketQua());
    }

    @Test
    void addsSecondaryDiagnosisWithoutDemotingPrimary() {
        ChanDoan hienCoChinh = diagnosis("Chẩn đoán chính", true);
        luotKhamThanhVien.getChanDoans().add(hienCoChinh);

        KetQua<AddChanDoanBienNhan> ketQua = boXuLyThanhVien.handle(new AddChanDoanCommand(
                MA_LUOT_KHAM, MA_BAC_SI, 701, "Rối loạn tiêu hóa", false, "KEM_THEO",
                BAC_SI_NGU_CANH, actor(BAC_SI_NGU_CANH)));

        assertTrue(ketQua.isSuccess());
        assertTrue(hienCoChinh.isLaChinh());
        assertFalse(ketQua.getValue().orElseThrow().laChinh());
        assertEquals("KEM_THEO", ketQua.getValue().orElseThrow().loaiChanDoan());
        assertEquals(2, luotKhamThanhVien.getChanDoans().size());
        assertFalse(luotKhamThanhVien.getChanDoans().get(1).isLaChinh());
        assertEquals(1, luotKhamCacCapNhat.get());
    }

    @Test
    void rejectsMissingVisit() {
        luotKhamThanhVien = null;

        KetQua<AddChanDoanBienNhan> ketQua = boXuLyThanhVien.handle(command(BAC_SI_NGU_CANH));

        assertFailure(ketQua, "NOT_FOUND");
        assertEquals("Không tìm thấy lượt khám.", ketQua.getError().orElseThrow().thongDiep());
        assertEquals(1, giaoDichCacLanGoi.get());
        assertEquals(0, luotKhamCacCapNhat.get());
        assertTrue(kiemToanTrongGiaoDich.isEmpty());
    }

    @Test
    void rejectsBlankDiagnosisTextAndInvalidIdentifiers() {
        KetQua<AddChanDoanBienNhan> trong = boXuLyThanhVien.handle(new AddChanDoanCommand(
                MA_LUOT_KHAM, MA_BAC_SI, "   ", false, BAC_SI_NGU_CANH));
        KetQua<AddChanDoanBienNhan> khongHopLeLuotKham = boXuLyThanhVien.handle(new AddChanDoanCommand(
                0, MA_BAC_SI, "Đau đầu", false, BAC_SI_NGU_CANH));
        KetQua<AddChanDoanBienNhan> khongHopLeBacSi = boXuLyThanhVien.handle(new AddChanDoanCommand(
                MA_LUOT_KHAM, 0, "Đau đầu", false, BAC_SI_NGU_CANH));

        assertFailure(trong, "VALIDATION_ERROR");
        assertFailure(khongHopLeLuotKham, "VALIDATION_ERROR");
        assertFailure(khongHopLeBacSi, "VALIDATION_ERROR");
        assertEquals("Thông tin chẩn đoán không hợp lệ.", trong.getError().orElseThrow().thongDiep());
        assertEquals(0, luotKhamCacLanDoc.get());
        assertEquals(0, giaoDichCacLanGoi.get());
    }

    @Test
    void rejectsInvalidDiagnosisType() {
        KetQua<AddChanDoanBienNhan> ketQua = boXuLyThanhVien.handle(new AddChanDoanCommand(
                MA_LUOT_KHAM, MA_BAC_SI, 700, "Đau đầu", false, "KHONG_HOP_LE",
                BAC_SI_NGU_CANH, actor(BAC_SI_NGU_CANH)));

        assertFailure(ketQua, "VALIDATION_ERROR");
        assertEquals("Loại chẩn đoán không hợp lệ.", ketQua.getError().orElseThrow().thongDiep());
        assertEquals(0, giaoDichCacLanGoi.get());
        assertEquals(0, luotKhamCacLanDoc.get());
    }

    @Test
    void rejectsDoctorMismatch() {
        luotKhamThanhVien.setMaBacSi(MA_BAC_SI + 1);

        KetQua<AddChanDoanBienNhan> ketQua = boXuLyThanhVien.handle(command(BAC_SI_NGU_CANH));

        assertFailure(ketQua, "DOCTOR_MISMATCH");
        assertEquals("Chỉ bác sĩ phụ trách mới có quyền thêm chẩn đoán.",
                ketQua.getError().orElseThrow().thongDiep());
        assertEquals(0, luotKhamCacCapNhat.get());
        assertTrue(kiemToanTrongGiaoDich.isEmpty());
    }

    @Test
    void allowsAdminToAddDiagnosisEvenForAnotherDoctor() {
        luotKhamThanhVien.setMaBacSi(MA_BAC_SI + 1);
        PhanQuyenNguCanh quanTriNguCanh = PhanQuyenTestFixture.nguCanh(
                1, 1, "ADMIN", MA_CO_SO, MA_KHOA, MA_PHIEN);

        KetQua<AddChanDoanBienNhan> ketQua = boXuLyThanhVien.handle(new AddChanDoanCommand(
                MA_LUOT_KHAM, 1, 702, "Viêm họng cấp", true, "XAC_DINH",
                quanTriNguCanh, actor(quanTriNguCanh)));

        assertTrue(ketQua.isSuccess());
        assertEquals(1, luotKhamThanhVien.getChanDoans().size());
        assertEquals(702, luotKhamThanhVien.getChanDoans().get(0).getMaICD());
        assertEquals("Viêm họng cấp", luotKhamThanhVien.getChanDoans().get(0).getChanDoanText());
        assertEquals(1, luotKhamCacCapNhat.get());
    }

    @Test
    void deduplicatesRepeatedSecondaryDiagnosisAndAllowsUnlockedCompletedVisit() {
        luotKhamThanhVien.completeExam();

        KetQua<AddChanDoanBienNhan> dauTien = boXuLyThanhVien.handle(new AddChanDoanCommand(
                MA_LUOT_KHAM, MA_BAC_SI, 701, "Tăng huyết áp", false, "KEM_THEO",
                BAC_SI_NGU_CANH, actor(BAC_SI_NGU_CANH)));
        KetQua<AddChanDoanBienNhan> thuHai = boXuLyThanhVien.handle(new AddChanDoanCommand(
                MA_LUOT_KHAM, MA_BAC_SI, 701, "Tăng huyết áp", false, "KEM_THEO",
                BAC_SI_NGU_CANH, actor(BAC_SI_NGU_CANH)));

        assertTrue(dauTien.isSuccess());
        assertTrue(thuHai.isSuccess());
        assertEquals(1, luotKhamThanhVien.getChanDoans().size());
        assertEquals(1, luotKhamCacCapNhat.get());
    }

    @Test
    void rejectsLockedEmr() {
        luotKhamThanhVien.lockEmr("synthetic-signature", MA_BAC_SI);

        KetQua<AddChanDoanBienNhan> ketQua = boXuLyThanhVien.handle(command(BAC_SI_NGU_CANH));

        assertFailure(ketQua, "EMR_LOCKED");
        assertEquals("Hồ sơ bệnh án đã bị khóa không thể thêm chẩn đoán.",
                ketQua.getError().orElseThrow().thongDiep());
        assertEquals(0, luotKhamCacCapNhat.get());
        assertTrue(kiemToanTrongGiaoDich.isEmpty());
    }

    @Test
    void rejectsVisitNotInProgress() {
        luotKhamThanhVien.setTrangThai(TrangThaiLuotKham.CHO_KHAM);

        KetQua<AddChanDoanBienNhan> ketQua = boXuLyThanhVien.handle(command(BAC_SI_NGU_CANH));

        assertFailure(ketQua, "INVALID_STATE");
        assertEquals("Chỉ có thể thêm chẩn đoán khi lượt khám đang diễn ra.",
                ketQua.getError().orElseThrow().thongDiep());
        assertEquals(0, luotKhamCacCapNhat.get());
        assertTrue(kiemToanTrongGiaoDich.isEmpty());
    }

    @Test
    void deniesUnauthorizedCallerAndWritesForbiddenAudit() {
        PhanQuyenNguCanh tiepDon = PhanQuyenTestFixture.nguCanh(
                1, 10, "RECEPTIONIST", MA_CO_SO, MA_KHOA, MA_PHIEN);

        KetQua<AddChanDoanBienNhan> ketQua = boXuLyThanhVien.handle(command(tiepDon));

        assertFailure(ketQua, "AUTHORIZATION_DENIED");
        assertEquals(0, giaoDichCacLanGoi.get());
        assertEquals(0, luotKhamCacLanDoc.get());
        assertEquals(0, luotKhamCacCapNhat.get());
        assertTrue(kiemToanTrongGiaoDich.isEmpty());
        assertEquals(1, docLapCacKiemToan.size());

        HeThongKiemToanNhapLieu kiemToan = docLapCacKiemToan.get(0);
        assertEquals(KiemToanHanhDongMa.AUTH_ACCESS_DENIED, kiemToan.maHanhDong());
        assertEquals(KiemToanKetQua.DENIED, kiemToan.ketQua());
        assertEquals(KiemToanLyDoMa.AUTH_FORBIDDEN, kiemToan.maLyDo());
        assertEquals("RECEPTIONIST", kiemToan.maVaiTro());
        assertNull(kiemToan.loaiTaiNguyen());
        assertNull(kiemToan.idTaiNguyen());
    }

    @Test
    void deniesMissingSessionAndWritesAnonymousForbiddenAudit() {
        KetQua<AddChanDoanBienNhan> ketQua = boXuLyThanhVien.handle(new AddChanDoanCommand(
                MA_LUOT_KHAM, MA_BAC_SI, null, "Đau đầu", false, "XAC_DINH", null, null));

        assertFailure(ketQua, "AUTHORIZATION_DENIED");
        assertEquals(1, docLapCacKiemToan.size());
        assertEquals(KiemToanHanhDongMa.AUTH_ACCESS_DENIED, docLapCacKiemToan.get(0).maHanhDong());
        assertEquals(KiemToanLyDoMa.AUTH_FORBIDDEN, docLapCacKiemToan.get(0).maLyDo());
        assertNull(docLapCacKiemToan.get(0).idNhanVienTacDong());
    }

    private void assertFailure(KetQua<AddChanDoanBienNhan> result, String code) {
        assertFalse(result.isSuccess());
        assertEquals(code, result.getErrorCode().orElse(null));
    }

    private static AddChanDoanCommand command(PhanQuyenNguCanh context) {
        return new AddChanDoanCommand(
                MA_LUOT_KHAM, MA_BAC_SI, null, "Đau đầu", false, "XAC_DINH", context, actor(context));
    }

    private static KiemToanTacNhanNguCanh actor(PhanQuyenNguCanh context) {
        return context != null && context.isValid()
                ? new KiemToanTacNhanNguCanh(
                        context.idNhanVien(),
                        context.idVaiTro(),
                        context.maVaiTro(),
                        context.idCoSo(),
                        context.idKhoa(),
                        "WS-01",
                        MA_LIEN_KET)
                : null;
    }

    private static ChanDoan diagnosis(String text, boolean primary) {
        ChanDoan chanDoan = new ChanDoan();
        chanDoan.setChanDoanText(text);
        chanDoan.setLaChinh(primary);
        return chanDoan;
    }

    private static final PhanQuyenNguCanh BAC_SI_NGU_CANH =
            PhanQuyenTestFixture.nguCanh(2, 20, "DOCTOR", MA_CO_SO, MA_KHOA, MA_PHIEN);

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
                    case "toString" -> type.getSimpleName() + " test proxy";
                    default -> null;
                };
            }
            return invocation.invoke(method.getName(), args);
        });
        return type.cast(theHien);
    }
}
