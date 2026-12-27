package vn.clinicmanagement.application.examination;

import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;

import vn.clinicmanagement.application.examination.transfer.TransferLuotKhamBienNhan;
import vn.clinicmanagement.application.examination.transfer.TransferLuotKhamCommand;
import vn.clinicmanagement.application.examination.transfer.TransferLuotKhamHandler;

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
import vn.clinicmanagement.domain.examination.TransferLyDoMa;
import vn.clinicmanagement.domain.facility.CoSo;
import vn.clinicmanagement.domain.facility.Khoa;
import vn.clinicmanagement.domain.facility.PhongKham;
import vn.clinicmanagement.domain.repositories.ILuotKhamRepository;
import vn.clinicmanagement.domain.repositories.IPhongKhamRepository;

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

class TransferLuotKhamHandlerTest {
    private static final int MA_CO_SO = 10;
    private static final int MA_KHOA = 20;
    private static final int HIEN_TAI_MA_PHONG = 101;
    private static final int DICH_MA_PHONG = 102;
    private static final int MA_LUOT_KHAM = 501;

    private static final UUID MA_PHIEN = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID MA_LIEN_KET = UUID.fromString("22222222-2222-2222-2222-222222222222");

    private static final PhanQuyenNguCanh TIEP_DON_NGU_CANH =
            PhanQuyenTestFixture.nguCanh(1, 10, "RECEPTIONIST", MA_CO_SO, MA_KHOA, MA_PHIEN);

    private static final PhanQuyenNguCanh BAC_SI_NGU_CANH =
            PhanQuyenTestFixture.nguCanh(2, 20, "DOCTOR", MA_CO_SO, MA_KHOA, MA_PHIEN);

    private static final KiemToanTacNhanNguCanh KIEM_TOAN_NGUOI_THUC_HIEN =
            new KiemToanTacNhanNguCanh(1, 10, "RECEPTIONIST", MA_CO_SO, MA_KHOA, "WS-01", MA_LIEN_KET);

    private LuotKham luotKhamThanhVien;
    private PhongKham dichPhongThanhVien2;
    private final AtomicInteger luotKhamCacCapNhat = new AtomicInteger();
    private final AtomicInteger giaoDichCacLanGoi = new AtomicInteger();
    private final List<HeThongKiemToanNhapLieu> kiemToanTrongGiaoDich = new ArrayList<>();
    private final List<HeThongKiemToanNhapLieu> docLapCacKiemToan = new ArrayList<>();

    private ILuotKhamRepository luotKhamKhoLuuTruThanhVien2;
    private IPhongKhamRepository phongKhoLuuTruThanhVien;
    private ITransactionBoundary giaoDichRanhGioiThanhVien2;
    private IKiemToanWriteRepository congGhiKiemToanThanhVien;
    private TransferLuotKhamHandler boXuLyThanhVien;

    @BeforeEach
    void setUp() {
        luotKhamCacCapNhat.set(0);
        giaoDichCacLanGoi.set(0);
        kiemToanTrongGiaoDich.clear();
        docLapCacKiemToan.clear();

        luotKhamThanhVien = createVisit(MA_LUOT_KHAM, HIEN_TAI_MA_PHONG, TrangThaiLuotKham.CHO_KHAM);
        dichPhongThanhVien2 = createRoom(DICH_MA_PHONG, MA_CO_SO, MA_KHOA, true);

        luotKhamKhoLuuTruThanhVien2 = proxy(ILuotKhamRepository.class, (method, args) -> {
            if ("findTheoId".equals(method)) {
                int id = (int) args[0];
                if (luotKhamThanhVien != null && luotKhamThanhVien.getId() != null && luotKhamThanhVien.getId() == id) {
                    return Optional.of(luotKhamThanhVien);
                }
                return Optional.empty();
            }
            if ("capNhat".equals(method)) {
                luotKhamCacCapNhat.incrementAndGet();
                return null;
            }
            return null;
        });

        phongKhoLuuTruThanhVien = proxy(IPhongKhamRepository.class, (method, args) -> {
            if ("findTheoId".equals(method)) {
                int id = (int) args[0];
                if (dichPhongThanhVien2 != null && dichPhongThanhVien2.getId() != null && dichPhongThanhVien2.getId() == id) {
                    return Optional.of(dichPhongThanhVien2);
                }
                return Optional.empty();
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

        congGhiKiemToanThanhVien = new IKiemToanWriteRepository() {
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

        boXuLyThanhVien = PhanQuyenTestFixture.gan(new TransferLuotKhamHandler(luotKhamKhoLuuTruThanhVien2, phongKhoLuuTruThanhVien, giaoDichRanhGioiThanhVien2, congGhiKiemToanThanhVien));
    }

    @Test
    void successfulTransferByReceptionistWithTriageCorrection() {
        TransferLuotKhamCommand lenh = new TransferLuotKhamCommand(
                MA_LUOT_KHAM, DICH_MA_PHONG, TransferLyDoMa.RECEPTION_TRIAGE_CORRECTION,
                "Dieu chinh sai phong", TIEP_DON_NGU_CANH, KIEM_TOAN_NGUOI_THUC_HIEN);

        KetQua<TransferLuotKhamBienNhan> ketQua = boXuLyThanhVien.handle(lenh);

        assertTrue(ketQua.isSuccess());
        TransferLuotKhamBienNhan phieuThu = ketQua.getValue().orElseThrow();
        assertEquals(MA_LUOT_KHAM, phieuThu.idLuotKham());
        assertEquals(HIEN_TAI_MA_PHONG, phieuThu.idPhongTruoc());
        assertEquals(HIEN_TAI_MA_PHONG, phieuThu.sourceRoomId());
        assertEquals(DICH_MA_PHONG, phieuThu.idPhongDichDen());
        assertEquals(DICH_MA_PHONG, phieuThu.targetRoomId());
        assertEquals(TransferLyDoMa.RECEPTION_TRIAGE_CORRECTION, phieuThu.maLyDo());
        assertEquals("Dieu chinh sai phong", phieuThu.ghiChuChuyen());

        assertEquals(DICH_MA_PHONG, luotKhamThanhVien.getMaPhongKham());
        assertTrue(luotKhamThanhVien.getLyDoChuyenTuyen().contains("RECEPTION_TRIAGE_CORRECTION"));
        assertTrue(luotKhamThanhVien.getLyDoChuyenTuyen().contains("Dieu chinh sai phong"));
        assertEquals(1, luotKhamCacCapNhat.get());
        assertEquals(1, giaoDichCacLanGoi.get());
        assertEquals(1, kiemToanTrongGiaoDich.size());

        HeThongKiemToanNhapLieu kiemToanBanGhi = kiemToanTrongGiaoDich.get(0);
        assertEquals(KiemToanHanhDongMa.VISIT_TRANSFERRED, kiemToanBanGhi.maHanhDong());
        assertEquals(KiemToanKetQua.SUCCESS, kiemToanBanGhi.ketQua());
        assertEquals(KiemToanTaiNguyenLoai.VISIT, kiemToanBanGhi.loaiTaiNguyen());
        assertEquals(DICH_MA_PHONG, kiemToanBanGhi.idTaiNguyen());
    }

    @Test
    void successfulTransferByDoctorWithSpecialtyReferral() {
        luotKhamThanhVien.setTrangThai(TrangThaiLuotKham.DANG_KHAM);
        TransferLuotKhamCommand lenh = new TransferLuotKhamCommand(
                MA_LUOT_KHAM, DICH_MA_PHONG, TransferLyDoMa.CLINICAL_SPECIALTY_REFERRAL,
                "Chuyen kham chuyen khoa", BAC_SI_NGU_CANH);

        KetQua<TransferLuotKhamBienNhan> ketQua = boXuLyThanhVien.handle(lenh);

        assertTrue(ketQua.isSuccess());
        TransferLuotKhamBienNhan phieuThu = ketQua.getValue().orElseThrow();
        assertEquals(DICH_MA_PHONG, phieuThu.idPhongDichDen());
        assertEquals(TransferLyDoMa.CLINICAL_SPECIALTY_REFERRAL, phieuThu.maLyDo());

        assertEquals(DICH_MA_PHONG, luotKhamThanhVien.getMaPhongKham());
        assertEquals(1, luotKhamCacCapNhat.get());
        assertEquals(1, giaoDichCacLanGoi.get());
        assertEquals(1, kiemToanTrongGiaoDich.size());

        HeThongKiemToanNhapLieu kiemToanBanGhi = kiemToanTrongGiaoDich.get(0);
        assertEquals(KiemToanHanhDongMa.VISIT_TRANSFERRED, kiemToanBanGhi.maHanhDong());
        assertEquals(KiemToanKetQua.SUCCESS, kiemToanBanGhi.ketQua());
        assertEquals(DICH_MA_PHONG, kiemToanBanGhi.idTaiNguyen());
    }

    @Test
    void denialWhenReceptionistAttemptsClinicalSpecialtyReferral() {
        TransferLuotKhamCommand lenh = new TransferLuotKhamCommand(
                MA_LUOT_KHAM, DICH_MA_PHONG, TransferLyDoMa.CLINICAL_SPECIALTY_REFERRAL,
                "Can kham chuyen khoa", TIEP_DON_NGU_CANH, KIEM_TOAN_NGUOI_THUC_HIEN);

        KetQua<TransferLuotKhamBienNhan> ketQua = boXuLyThanhVien.handle(lenh);

        assertTrue(ketQua.isFailure());
        assertEquals("AUTHORIZATION_DENIED", ketQua.getErrorCode().orElse(null));
        assertEquals(0, giaoDichCacLanGoi.get());
        assertEquals(0, luotKhamCacCapNhat.get());
        assertEquals(0, kiemToanTrongGiaoDich.size());

        assertEquals(1, docLapCacKiemToan.size());
        HeThongKiemToanNhapLieu tuChoiKiemToan = docLapCacKiemToan.get(0);
        assertEquals(KiemToanHanhDongMa.AUTH_ACCESS_DENIED, tuChoiKiemToan.maHanhDong());
        assertEquals(KiemToanKetQua.DENIED, tuChoiKiemToan.ketQua());
        assertEquals(KiemToanLyDoMa.AUTH_FORBIDDEN, tuChoiKiemToan.maLyDo());
        assertEquals("RECEPTIONIST", tuChoiKiemToan.maVaiTro());
    }

    @Test
    void denialWhenDestinationRoomIsInactive() {
        dichPhongThanhVien2.setHoatDong(false);

        TransferLuotKhamCommand lenh = new TransferLuotKhamCommand(
                MA_LUOT_KHAM, DICH_MA_PHONG, TransferLyDoMa.RECEPTION_TRIAGE_CORRECTION,
                null, TIEP_DON_NGU_CANH);

        KetQua<TransferLuotKhamBienNhan> ketQua = boXuLyThanhVien.handle(lenh);

        assertTrue(ketQua.isFailure());
        assertEquals("ROOM_UNAVAILABLE", ketQua.getErrorCode().orElse(null));
        assertEquals(0, giaoDichCacLanGoi.get());
        assertEquals(0, luotKhamCacCapNhat.get());
    }

    @Test
    void denialWhenDestinationRoomIsAcrossFacilities() {
        PhongKham khacCoSoPhong = createRoom(DICH_MA_PHONG, MA_CO_SO + 999, MA_KHOA, true);
        dichPhongThanhVien2 = khacCoSoPhong;

        TransferLuotKhamCommand lenh = new TransferLuotKhamCommand(
                MA_LUOT_KHAM, DICH_MA_PHONG, TransferLyDoMa.RECEPTION_TRIAGE_CORRECTION,
                null, TIEP_DON_NGU_CANH);

        KetQua<TransferLuotKhamBienNhan> ketQua = boXuLyThanhVien.handle(lenh);

        assertTrue(ketQua.isFailure());
        assertEquals("ROOM_UNAVAILABLE", ketQua.getErrorCode().orElse(null));
        assertEquals(0, giaoDichCacLanGoi.get());
        assertEquals(0, luotKhamCacCapNhat.get());
    }

    @Test
    void denialWhenDestinationRoomNotFound() {
        dichPhongThanhVien2 = null;

        TransferLuotKhamCommand lenh = new TransferLuotKhamCommand(
                MA_LUOT_KHAM, DICH_MA_PHONG, TransferLyDoMa.RECEPTION_TRIAGE_CORRECTION,
                null, TIEP_DON_NGU_CANH);

        KetQua<TransferLuotKhamBienNhan> ketQua = boXuLyThanhVien.handle(lenh);

        assertTrue(ketQua.isFailure());
        assertEquals("ROOM_UNAVAILABLE", ketQua.getErrorCode().orElse(null));
        assertEquals(0, giaoDichCacLanGoi.get());
        assertEquals(0, luotKhamCacCapNhat.get());
    }

    @Test
    void denialWhenDestinationRoomIsIdenticalToCurrentRoom() {
        dichPhongThanhVien2 = createRoom(HIEN_TAI_MA_PHONG, MA_CO_SO, MA_KHOA, true);

        TransferLuotKhamCommand lenh = new TransferLuotKhamCommand(
                MA_LUOT_KHAM, HIEN_TAI_MA_PHONG, TransferLyDoMa.RECEPTION_TRIAGE_CORRECTION,
                null, TIEP_DON_NGU_CANH);

        KetQua<TransferLuotKhamBienNhan> ketQua = boXuLyThanhVien.handle(lenh);

        assertTrue(ketQua.isFailure());
        assertEquals("SAME_ROOM", ketQua.getErrorCode().orElse(null));
        assertEquals(0, giaoDichCacLanGoi.get());
        assertEquals(0, luotKhamCacCapNhat.get());
    }

    @Test
    void denialWhenVisitIsCompleted() {
        luotKhamThanhVien.setTrangThai(TrangThaiLuotKham.HOAN_THANH);

        TransferLuotKhamCommand lenh = new TransferLuotKhamCommand(
                MA_LUOT_KHAM, DICH_MA_PHONG, TransferLyDoMa.RECEPTION_TRIAGE_CORRECTION,
                null, TIEP_DON_NGU_CANH);

        KetQua<TransferLuotKhamBienNhan> ketQua = boXuLyThanhVien.handle(lenh);

        assertTrue(ketQua.isFailure());
        assertEquals("INVALID_STATE", ketQua.getErrorCode().orElse(null));
        assertEquals(0, giaoDichCacLanGoi.get());
        assertEquals(0, luotKhamCacCapNhat.get());
    }

    @Test
    void denialWhenVisitIsCancelled() {
        luotKhamThanhVien.setTrangThai(TrangThaiLuotKham.DA_HUY);

        TransferLuotKhamCommand lenh = new TransferLuotKhamCommand(
                MA_LUOT_KHAM, DICH_MA_PHONG, TransferLyDoMa.RECEPTION_TRIAGE_CORRECTION,
                null, TIEP_DON_NGU_CANH);

        KetQua<TransferLuotKhamBienNhan> ketQua = boXuLyThanhVien.handle(lenh);

        assertTrue(ketQua.isFailure());
        assertEquals("INVALID_STATE", ketQua.getErrorCode().orElse(null));
        assertEquals(0, giaoDichCacLanGoi.get());
        assertEquals(0, luotKhamCacCapNhat.get());
    }

    @Test
    void verificationThatVisitTransferredIsRecordedWithDestinationRoomId() {
        TransferLuotKhamCommand lenh = new TransferLuotKhamCommand(
                MA_LUOT_KHAM, DICH_MA_PHONG, TransferLyDoMa.RECEPTION_TRIAGE_CORRECTION,
                "Transfer note", TIEP_DON_NGU_CANH, KIEM_TOAN_NGUOI_THUC_HIEN);

        KetQua<TransferLuotKhamBienNhan> ketQua = boXuLyThanhVien.handle(lenh);

        assertTrue(ketQua.isSuccess());
        assertEquals(1, kiemToanTrongGiaoDich.size());

        HeThongKiemToanNhapLieu kiemToanBanGhi = kiemToanTrongGiaoDich.get(0);
        assertEquals(KiemToanHanhDongMa.VISIT_TRANSFERRED, kiemToanBanGhi.maHanhDong());
        assertEquals(KiemToanKetQua.SUCCESS, kiemToanBanGhi.ketQua());
        assertEquals(KiemToanTaiNguyenLoai.VISIT, kiemToanBanGhi.loaiTaiNguyen());
        assertEquals(DICH_MA_PHONG, kiemToanBanGhi.idTaiNguyen(), "resourceId must record destination roomId");
        assertEquals(MA_CO_SO, kiemToanBanGhi.idCoSo());
        assertEquals(MA_KHOA, kiemToanBanGhi.idKhoa());
        assertEquals("WS-01", kiemToanBanGhi.idMayTram());
        assertEquals(MA_LIEN_KET, kiemToanBanGhi.maTuongQuan());
    }

    @Test
    void denialWhenVisitNotFound() {
        luotKhamThanhVien = null;

        TransferLuotKhamCommand lenh = new TransferLuotKhamCommand(
                MA_LUOT_KHAM, DICH_MA_PHONG, TransferLyDoMa.RECEPTION_TRIAGE_CORRECTION,
                null, TIEP_DON_NGU_CANH);

        KetQua<TransferLuotKhamBienNhan> ketQua = boXuLyThanhVien.handle(lenh);

        assertTrue(ketQua.isFailure());
        assertEquals("NOT_FOUND", ketQua.getErrorCode().orElse(null));
        assertEquals(0, giaoDichCacLanGoi.get());
        assertEquals(0, luotKhamCacCapNhat.get());
    }

    @Test
    void existingReasonIsAppendedCorrectly() {
        luotKhamThanhVien.setLyDoChuyenTuyen("Ly do cu");

        TransferLuotKhamCommand lenh = new TransferLuotKhamCommand(
                MA_LUOT_KHAM, DICH_MA_PHONG, TransferLyDoMa.RECEPTION_TRIAGE_CORRECTION,
                "Ghi chu moi", TIEP_DON_NGU_CANH);

        KetQua<TransferLuotKhamBienNhan> ketQua = boXuLyThanhVien.handle(lenh);

        assertTrue(ketQua.isSuccess());
        assertEquals("Ly do cu; RECEPTION_TRIAGE_CORRECTION: Ghi chu moi", luotKhamThanhVien.getLyDoChuyenTuyen());
    }

    @Test
    void nullCommandOrNullReasonCodeIsRejected() {
        KetQua<TransferLuotKhamBienNhan> ketQuaRongLenh = boXuLyThanhVien.handle(null);
        assertTrue(ketQuaRongLenh.isFailure());
        assertEquals("COMMAND_INVALID", ketQuaRongLenh.getErrorCode().orElse(null));

        TransferLuotKhamCommand rongLyDoLenh = new TransferLuotKhamCommand(
                MA_LUOT_KHAM, DICH_MA_PHONG, null, null, TIEP_DON_NGU_CANH);
        KetQua<TransferLuotKhamBienNhan> ketQuaRongLyDo = boXuLyThanhVien.handle(rongLyDoLenh);
        assertTrue(ketQuaRongLyDo.isFailure());
        assertEquals("AUTHORIZATION_DENIED", ketQuaRongLyDo.getErrorCode().orElse(null));
    }

    @Test
    void transferAcrossDepartmentsUpdatesBothIdsAndNavigationObjects() {
        dichPhongThanhVien2 = createRoom(DICH_MA_PHONG, MA_CO_SO, MA_KHOA + 1, true);
        var ketQua = boXuLyThanhVien.handle(new TransferLuotKhamCommand(MA_LUOT_KHAM, DICH_MA_PHONG,
                TransferLyDoMa.CLINICAL_SPECIALTY_REFERRAL, "Khám chuyên khoa khác", BAC_SI_NGU_CANH));
        assertTrue(ketQua.isSuccess());
        assertEquals(MA_KHOA + 1, luotKhamThanhVien.getMaKhoa());
        assertEquals(DICH_MA_PHONG, luotKhamThanhVien.getMaPhongKham());
        org.junit.jupiter.api.Assertions.assertSame(dichPhongThanhVien2.getKhoa(), luotKhamThanhVien.getKhoa());
        org.junit.jupiter.api.Assertions.assertSame(dichPhongThanhVien2, luotKhamThanhVien.getPhongKham());
        assertEquals(MA_KHOA + 1, kiemToanTrongGiaoDich.get(0).idKhoa());
        assertEquals(1, luotKhamCacCapNhat.get());
    }

    @Test
    void receptionistCorrectionAlsoUsesDestinationDepartment() {
        dichPhongThanhVien2 = createRoom(DICH_MA_PHONG, MA_CO_SO, MA_KHOA + 2, true);
        var ketQua = boXuLyThanhVien.handle(new TransferLuotKhamCommand(MA_LUOT_KHAM, DICH_MA_PHONG,
                TransferLyDoMa.RECEPTION_TRIAGE_CORRECTION, TIEP_DON_NGU_CANH));
        assertTrue(ketQua.isSuccess());assertEquals(MA_KHOA + 2, luotKhamThanhVien.getMaKhoa());
        assertEquals(DICH_MA_PHONG, luotKhamThanhVien.getMaPhongKham());
    }

    @Test
    void missingOrInconsistentDestinationDepartmentIsRejectedWithoutChanges() {
        for (int khongHopLe : new int[]{0, -1, MA_KHOA + 99}) {
            dichPhongThanhVien2.getKhoa().setId(khongHopLe);
            var ketQua = boXuLyThanhVien.handle(new TransferLuotKhamCommand(MA_LUOT_KHAM, DICH_MA_PHONG,
                    TransferLyDoMa.CLINICAL_SPECIALTY_REFERRAL, BAC_SI_NGU_CANH));
            assertEquals("ROOM_UNAVAILABLE", ketQua.getErrorCode().orElse(null));
            assertEquals(MA_KHOA, luotKhamThanhVien.getMaKhoa());assertEquals(HIEN_TAI_MA_PHONG, luotKhamThanhVien.getMaPhongKham());
        }
        dichPhongThanhVien2.getKhoa().setId(null);
        assertEquals("ROOM_UNAVAILABLE", boXuLyThanhVien.handle(new TransferLuotKhamCommand(MA_LUOT_KHAM, DICH_MA_PHONG,
                TransferLyDoMa.CLINICAL_SPECIALTY_REFERRAL, BAC_SI_NGU_CANH)).getErrorCode().orElse(null));
        assertEquals(0, giaoDichCacLanGoi.get());assertEquals(0, luotKhamCacCapNhat.get());
    }

    @Test
    void inactiveDestinationDepartmentIsRejected() {
        dichPhongThanhVien2.getKhoa().setHoatDong(false);
        assertEquals("ROOM_UNAVAILABLE", boXuLyThanhVien.handle(new TransferLuotKhamCommand(MA_LUOT_KHAM, DICH_MA_PHONG,
                TransferLyDoMa.CLINICAL_SPECIALTY_REFERRAL, BAC_SI_NGU_CANH)).getErrorCode().orElse(null));
        assertEquals(0, luotKhamCacCapNhat.get());
    }

    @Test
    void sourceVisitFromAnotherFacilityCannotBeMovedIntoCurrentFacility() {
        luotKhamThanhVien.setMaCoSo(MA_CO_SO + 1);
        assertEquals("AUTHORIZATION_DENIED", boXuLyThanhVien.handle(new TransferLuotKhamCommand(MA_LUOT_KHAM, DICH_MA_PHONG,
                TransferLyDoMa.CLINICAL_SPECIALTY_REFERRAL, BAC_SI_NGU_CANH)).getErrorCode().orElse(null));
        assertEquals(0, giaoDichCacLanGoi.get());assertEquals(0, luotKhamCacCapNhat.get());
    }

    @Test
    void failedWriteRestoresDepartmentRoomAndTransferReason() {
        dichPhongThanhVien2 = createRoom(DICH_MA_PHONG, MA_CO_SO, MA_KHOA + 1, true);
        Khoa cuKhoa = luotKhamThanhVien.getKhoa();PhongKham cuPhong = luotKhamThanhVien.getPhongKham();luotKhamThanhVien.setLyDoChuyenTuyen("Ghi chú cũ");
        ILuotKhamRepository dangLoi = proxy(ILuotKhamRepository.class, (method,args) -> {
            if ("findTheoId".equals(method)) return Optional.of(luotKhamThanhVien);
            if ("capNhat".equals(method)) throw new IllegalStateException("Version conflict");
            return null;
        });
        var ketQua = PhanQuyenTestFixture.gan(new TransferLuotKhamHandler(dangLoi,phongKhoLuuTruThanhVien,giaoDichRanhGioiThanhVien2,congGhiKiemToanThanhVien))
                .handle(new TransferLuotKhamCommand(MA_LUOT_KHAM,DICH_MA_PHONG,TransferLyDoMa.CLINICAL_SPECIALTY_REFERRAL,"Mới",BAC_SI_NGU_CANH));
        assertTrue(ketQua.isFailure());assertEquals(MA_KHOA,luotKhamThanhVien.getMaKhoa());assertEquals(HIEN_TAI_MA_PHONG,luotKhamThanhVien.getMaPhongKham());
        org.junit.jupiter.api.Assertions.assertSame(cuKhoa,luotKhamThanhVien.getKhoa());org.junit.jupiter.api.Assertions.assertSame(cuPhong,luotKhamThanhVien.getPhongKham());
        assertEquals("Ghi chú cũ",luotKhamThanhVien.getLyDoChuyenTuyen());assertTrue(kiemToanTrongGiaoDich.isEmpty());
    }

    @Test
    void failedCommitAlsoRestoresTheLoadedEntity() {
        dichPhongThanhVien2 = createRoom(DICH_MA_PHONG, MA_CO_SO, MA_KHOA + 1, true);
        ITransactionBoundary thatBaiXacNhanGiaoDich = new ITransactionBoundary() {
            @Override public <T> KetQua<T> inTransaction(Supplier<KetQua<T>> operation) {
                operation.get();return KetQua.failure("COMMIT_FAILED","Rollback");
            }
        };
        var ketQua = PhanQuyenTestFixture.gan(new TransferLuotKhamHandler(luotKhamKhoLuuTruThanhVien2,phongKhoLuuTruThanhVien,thatBaiXacNhanGiaoDich,congGhiKiemToanThanhVien))
                .handle(new TransferLuotKhamCommand(MA_LUOT_KHAM,DICH_MA_PHONG,TransferLyDoMa.CLINICAL_SPECIALTY_REFERRAL,BAC_SI_NGU_CANH));
        assertTrue(ketQua.isFailure());assertEquals(MA_KHOA,luotKhamThanhVien.getMaKhoa());assertEquals(HIEN_TAI_MA_PHONG,luotKhamThanhVien.getMaPhongKham());
        assertEquals("",luotKhamThanhVien.getLyDoChuyenTuyen());
    }

    private static PhongKham createRoom(int roomId, int facilityId, int departmentId, boolean active) {
        CoSo coSo = new CoSo();
        coSo.setId(facilityId);

        Khoa khoa = new Khoa();
        khoa.setId(departmentId);
        khoa.setMaCoSo(facilityId);
        khoa.setCoSo(coSo);

        PhongKham phong2 = new PhongKham();
        phong2.setId(roomId);
        phong2.setMaKhoa(departmentId);
        phong2.setKhoa(khoa);
        phong2.setHoatDong(active);
        return phong2;
    }

    private static LuotKham createVisit(int visitId, int roomId, TrangThaiLuotKham state) {
        LuotKham v = new LuotKham();
        v.setId(visitId);
        v.setMaCoSo(MA_CO_SO);
        v.setMaKhoa(MA_KHOA);
        PhongKham banGocPhong = createRoom(roomId, MA_CO_SO, MA_KHOA, true);
        v.setKhoa(banGocPhong.getKhoa());
        v.setPhongKham(banGocPhong);
        v.setMaPhongKham(roomId);
        v.setTrangThai(state);
        v.setLyDoChuyenTuyen("");
        return v;
    }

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
