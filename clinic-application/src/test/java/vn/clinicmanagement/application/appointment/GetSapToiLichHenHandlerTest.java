package vn.clinicmanagement.application.appointment;

import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;

import vn.clinicmanagement.application.appointment.get.GetSapToiLichHenHandler;
import vn.clinicmanagement.application.appointment.get.GetSapToiLichHenQuery;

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
import vn.clinicmanagement.domain.appointment.LichHen;
import vn.clinicmanagement.domain.common.enums.TrangThaiLichHen;
import vn.clinicmanagement.domain.repositories.ILichHenRepository;
import vn.clinicmanagement.domain.repositories.ITieuChiLoc;
import vn.clinicmanagement.domain.repositories.PhanTrangKetQua;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class GetSapToiLichHenHandlerTest {

    private static final int MA_BENH_NHAN = 42;
    private static final int MA_NHAN_VIEN = 10;
    private static final int MA_VAI_TRO_THANH_VIEN = 2;
    private static final String MA_VAI_TRO = "RECEPTIONIST";
    private static final int MA_CO_SO = 1;
    private static final int MA_KHOA = 5;
    private static final String MA_MAY_TRAM = "WS-RECEPTION-01";
    private static final UUID MA_PHIEN = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID MA_LIEN_KET = UUID.fromString("22222222-2222-2222-2222-222222222222");

    private FakeLichHenRepository lichHenKhoLuuTru;
    private FakeAuditWritePort congKiemToanThanhVien;
    private GetSapToiLichHenHandler boXuLyThanhVien;

    @BeforeEach
    void setUp() {
        lichHenKhoLuuTru = new FakeLichHenRepository();
        congKiemToanThanhVien = new FakeAuditWritePort();
        boXuLyThanhVien = PhanQuyenTestFixture.gan(new GetSapToiLichHenHandler(lichHenKhoLuuTru, congKiemToanThanhVien));
    }

    @Test
    void handleSuccessfulRetrievalAndMappingOfUpcomingAppointments() {
        LocalDateTime batDau1 = LocalDateTime.of(2026, 11, 10, 9, 0);
        LocalDateTime ketThuc1 = LocalDateTime.of(2026, 11, 10, 9, 30);
        LichHen appt1 = new LichHen();
        appt1.setId(101);
        appt1.setMaBenhNhan(MA_BENH_NHAN);
        appt1.setMaBacSi(201);
        appt1.setMaCoSo(MA_CO_SO);
        appt1.setMaKhoa(MA_KHOA);
        appt1.setThoiGianBatDau(batDau1);
        appt1.setThoiGianKetThuc(ketThuc1);
        appt1.setTrangThai(TrangThaiLichHen.DA_XAC_NHAN);
        appt1.setLyDo("Tái khám tim mạch");
        appt1.setNguonDat("ONLINE");

        LocalDateTime batDau2 = LocalDateTime.of(2026, 11, 15, 14, 0);
        LocalDateTime ketThuc2 = LocalDateTime.of(2026, 11, 15, 14, 30);
        LichHen appt2 = new LichHen();
        appt2.setId(102);
        appt2.setMaBenhNhan(MA_BENH_NHAN);
        appt2.setMaBacSi(202);
        appt2.setMaCoSo(MA_CO_SO);
        appt2.setMaKhoa(null);
        appt2.setThoiGianBatDau(batDau2);
        appt2.setThoiGianKetThuc(ketThuc2);
        appt2.setTrangThai(TrangThaiLichHen.CHO_XAC_NHAN);
        appt2.setLyDo("Khám sức khỏe tổng quát");
        appt2.setNguonDat("LE_TAN");

        lichHenKhoLuuTru.cacLichHenThanhVien = List.of(appt1, appt2);

        GetSapToiLichHenQuery truyVan = createValidQuery(MA_BENH_NHAN, MA_VAI_TRO);
        KetQua<List<LichHenTongHopDTO>> ketQua = boXuLyThanhVien.handle(truyVan);

        assertTrue(ketQua.isSuccess());
        assertFalse(ketQua.isFailure());
        assertTrue(ketQua.getValue().isPresent());

        List<LichHenTongHopDTO> cacDto = ketQua.getValue().get();
        assertEquals(2, cacDto.size());

        LichHenTongHopDTO dto1 = cacDto.get(0);
        assertEquals(101, dto1.idLichHen());
        assertEquals(201, dto1.idBacSi());
        assertEquals(MA_CO_SO, dto1.idCoSo());
        assertEquals(MA_KHOA, dto1.idKhoa());
        assertEquals(batDau1, dto1.gioBatDau());
        assertEquals(ketThuc1, dto1.gioKetThuc());
        assertEquals("DA_XAC_NHAN", dto1.trangThai());
        assertEquals("Tái khám tim mạch", dto1.lyDo());
        assertEquals("ONLINE", dto1.nguonDatLich());

        LichHenTongHopDTO dto2 = cacDto.get(1);
        assertEquals(102, dto2.idLichHen());
        assertEquals(202, dto2.idBacSi());
        assertEquals(MA_CO_SO, dto2.idCoSo());
        assertNull(dto2.idKhoa());
        assertEquals(batDau2, dto2.gioBatDau());
        assertEquals(ketThuc2, dto2.gioKetThuc());
        assertEquals("CHO_XAC_NHAN", dto2.trangThai());
        assertEquals("Khám sức khỏe tổng quát", dto2.lyDo());
        assertEquals("LE_TAN", dto2.nguonDatLich());

        assertEquals(1, lichHenKhoLuuTru.soLuongLanGoi);
        assertEquals(MA_BENH_NHAN, lichHenKhoLuuTru.daGiuMaBenhNhan);

        assertEquals(1, congKiemToanThanhVien.docLapCacBanGhi.size());
        HeThongKiemToanNhapLieu kiemToanBanGhi = congKiemToanThanhVien.docLapCacBanGhi.get(0);
        assertEquals(KiemToanHanhDongMa.PATIENT_VIEW, kiemToanBanGhi.maHanhDong());
        assertEquals(KiemToanTaiNguyenLoai.PATIENT, kiemToanBanGhi.loaiTaiNguyen());
        assertEquals(MA_BENH_NHAN, kiemToanBanGhi.idTaiNguyen());
        assertEquals(KiemToanKetQua.SUCCESS, kiemToanBanGhi.ketQua());
        assertNull(kiemToanBanGhi.maLyDo());
        assertEquals(MA_NHAN_VIEN, kiemToanBanGhi.idNhanVienTacDong());
        assertEquals(MA_VAI_TRO_THANH_VIEN, kiemToanBanGhi.idVaiTro());
        assertEquals(MA_VAI_TRO, kiemToanBanGhi.maVaiTro());
        assertEquals(MA_CO_SO, kiemToanBanGhi.idCoSo());
        assertEquals(MA_KHOA, kiemToanBanGhi.idKhoa());
        assertEquals(MA_MAY_TRAM, kiemToanBanGhi.idMayTram());
        assertEquals(MA_LIEN_KET, kiemToanBanGhi.maTuongQuan());
        assertNotNull(kiemToanBanGhi.thoiDiemPhatSinhUTC());
    }

    @Test
    void handleRejectionWhenPatientIdIsZero() {
        GetSapToiLichHenQuery truyVan = createValidQuery(0, MA_VAI_TRO);
        KetQua<List<LichHenTongHopDTO>> ketQua = boXuLyThanhVien.handle(truyVan);

        assertTrue(ketQua.isFailure());
        assertFalse(ketQua.isSuccess());
        assertTrue(ketQua.getError().isPresent());
        assertEquals("VALIDATION_ERROR", ketQua.getError().get().ma());
        assertEquals("Mã bệnh nhân không hợp lệ.", ketQua.getError().get().thongDiep());

        assertEquals(0, lichHenKhoLuuTru.soLuongLanGoi);
        assertTrue(congKiemToanThanhVien.docLapCacBanGhi.isEmpty());
    }

    @Test
    void handleRejectionWhenPatientIdIsNegative() {
        GetSapToiLichHenQuery truyVan = createValidQuery(-5, MA_VAI_TRO);
        KetQua<List<LichHenTongHopDTO>> ketQua = boXuLyThanhVien.handle(truyVan);

        assertTrue(ketQua.isFailure());
        assertEquals("VALIDATION_ERROR", ketQua.getError().orElseThrow().ma());
        assertEquals("Mã bệnh nhân không hợp lệ.", ketQua.getError().get().thongDiep());

        assertEquals(0, lichHenKhoLuuTru.soLuongLanGoi);
        assertTrue(congKiemToanThanhVien.docLapCacBanGhi.isEmpty());
    }

    @Test
    void handleRejectionWhenQueryIsNull() {
        KetQua<List<LichHenTongHopDTO>> ketQua = boXuLyThanhVien.handle(null);

        assertTrue(ketQua.isFailure());
        assertEquals("VALIDATION_ERROR", ketQua.getError().orElseThrow().ma());
        assertEquals("Mã bệnh nhân không hợp lệ.", ketQua.getError().get().thongDiep());

        assertEquals(0, lichHenKhoLuuTru.soLuongLanGoi);
        assertTrue(congKiemToanThanhVien.docLapCacBanGhi.isEmpty());
    }

    @Test
    void handleDenialWhenCallerSessionContextIsNull() {
        GetSapToiLichHenQuery truyVan = new GetSapToiLichHenQuery(MA_BENH_NHAN, null, null);
        KetQua<List<LichHenTongHopDTO>> ketQua = boXuLyThanhVien.handle(truyVan);

        assertTrue(ketQua.isFailure());
        assertEquals("AUTH_ACCESS_DENIED", ketQua.getError().orElseThrow().ma());
        assertEquals(0, lichHenKhoLuuTru.soLuongLanGoi);

        assertEquals(1, congKiemToanThanhVien.docLapCacBanGhi.size());
        HeThongKiemToanNhapLieu kiemToanBanGhi = congKiemToanThanhVien.docLapCacBanGhi.get(0);
        assertEquals(KiemToanHanhDongMa.AUTH_ACCESS_DENIED, kiemToanBanGhi.maHanhDong());
        assertEquals(KiemToanKetQua.DENIED, kiemToanBanGhi.ketQua());
        assertEquals(KiemToanLyDoMa.AUTH_FORBIDDEN, kiemToanBanGhi.maLyDo());
        assertNull(kiemToanBanGhi.idNhanVienTacDong());
        assertNull(kiemToanBanGhi.idVaiTro());
        assertNull(kiemToanBanGhi.maVaiTro());
    }

    @Test
    void handleDenialWhenCallerHasUnauthorizedRole() {
        GetSapToiLichHenQuery truyVan = createValidQuery(MA_BENH_NHAN, "PHARMACIST");
        KetQua<List<LichHenTongHopDTO>> ketQua = boXuLyThanhVien.handle(truyVan);

        assertTrue(ketQua.isFailure());
        assertEquals("AUTH_ACCESS_DENIED", ketQua.getError().orElseThrow().ma());
        assertEquals(0, lichHenKhoLuuTru.soLuongLanGoi);

        assertEquals(1, congKiemToanThanhVien.docLapCacBanGhi.size());
        HeThongKiemToanNhapLieu kiemToanBanGhi = congKiemToanThanhVien.docLapCacBanGhi.get(0);
        assertEquals(KiemToanHanhDongMa.AUTH_ACCESS_DENIED, kiemToanBanGhi.maHanhDong());
        assertEquals(KiemToanKetQua.DENIED, kiemToanBanGhi.ketQua());
        assertEquals(KiemToanLyDoMa.AUTH_FORBIDDEN, kiemToanBanGhi.maLyDo());
        assertEquals(MA_NHAN_VIEN, kiemToanBanGhi.idNhanVienTacDong());
        assertEquals(MA_VAI_TRO_THANH_VIEN, kiemToanBanGhi.idVaiTro());
        assertEquals("PHARMACIST", kiemToanBanGhi.maVaiTro());
        assertEquals(MA_CO_SO, kiemToanBanGhi.idCoSo());
        assertEquals(MA_KHOA, kiemToanBanGhi.idKhoa());
    }

    @Test
    void handleDenialWhenCallerSessionContextIsInvalid() {
        PhanQuyenNguCanh khongHopLeNguCanh = PhanQuyenTestFixture.nguCanh(
                -1, MA_VAI_TRO_THANH_VIEN, MA_VAI_TRO, MA_CO_SO, MA_KHOA, MA_PHIEN);
        GetSapToiLichHenQuery truyVan = new GetSapToiLichHenQuery(MA_BENH_NHAN, khongHopLeNguCanh, null);

        KetQua<List<LichHenTongHopDTO>> ketQua = boXuLyThanhVien.handle(truyVan);

        assertTrue(ketQua.isFailure());
        assertEquals("AUTH_ACCESS_DENIED", ketQua.getError().orElseThrow().ma());
        assertEquals(0, lichHenKhoLuuTru.soLuongLanGoi);

        assertEquals(1, congKiemToanThanhVien.docLapCacBanGhi.size());
        HeThongKiemToanNhapLieu kiemToanBanGhi = congKiemToanThanhVien.docLapCacBanGhi.get(0);
        assertEquals(KiemToanHanhDongMa.AUTH_ACCESS_DENIED, kiemToanBanGhi.maHanhDong());
        assertEquals(KiemToanKetQua.DENIED, kiemToanBanGhi.ketQua());
        assertEquals(KiemToanLyDoMa.AUTH_FORBIDDEN, kiemToanBanGhi.maLyDo());
    }

    @Test
    void handleDenialWhenAuditActorDoesNotMatchSessionContext() {
        PhanQuyenNguCanh xacThucNguCanh = PhanQuyenTestFixture.nguCanh(
                MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, MA_VAI_TRO, MA_CO_SO, MA_KHOA, MA_PHIEN);
        KiemToanTacNhanNguCanh khongKhopNguoiThucHien = new KiemToanTacNhanNguCanh(
                999, MA_VAI_TRO_THANH_VIEN, MA_VAI_TRO, MA_CO_SO, MA_KHOA, MA_MAY_TRAM, MA_LIEN_KET);
        GetSapToiLichHenQuery truyVan = new GetSapToiLichHenQuery(MA_BENH_NHAN, xacThucNguCanh, khongKhopNguoiThucHien);

        KetQua<List<LichHenTongHopDTO>> ketQua = boXuLyThanhVien.handle(truyVan);

        assertTrue(ketQua.isFailure());
        assertEquals("AUTH_ACCESS_DENIED", ketQua.getError().orElseThrow().ma());
        assertEquals(0, lichHenKhoLuuTru.soLuongLanGoi);

        assertEquals(1, congKiemToanThanhVien.docLapCacBanGhi.size());
        HeThongKiemToanNhapLieu kiemToanBanGhi = congKiemToanThanhVien.docLapCacBanGhi.get(0);
        assertEquals(KiemToanHanhDongMa.AUTH_ACCESS_DENIED, kiemToanBanGhi.maHanhDong());
        assertEquals(KiemToanKetQua.DENIED, kiemToanBanGhi.ketQua());
        assertEquals(KiemToanLyDoMa.AUTH_FORBIDDEN, kiemToanBanGhi.maLyDo());
    }

    @Test
    void handleAuthorizedDoctorRoleSucceeds() {
        lichHenKhoLuuTru.cacLichHenThanhVien = List.of();
        GetSapToiLichHenQuery truyVan = createValidQuery(MA_BENH_NHAN, "DOCTOR");

        KetQua<List<LichHenTongHopDTO>> ketQua = boXuLyThanhVien.handle(truyVan);

        assertTrue(ketQua.isSuccess());
        assertEquals(1, lichHenKhoLuuTru.soLuongLanGoi);
        assertEquals(1, congKiemToanThanhVien.docLapCacBanGhi.size());
        assertEquals(KiemToanHanhDongMa.PATIENT_VIEW, congKiemToanThanhVien.docLapCacBanGhi.get(0).maHanhDong());
        assertEquals("DOCTOR", congKiemToanThanhVien.docLapCacBanGhi.get(0).maVaiTro());
    }

    @Test
    void handleAuthorizedAdminRoleSucceeds() {
        lichHenKhoLuuTru.cacLichHenThanhVien = List.of();
        GetSapToiLichHenQuery truyVan = createValidQuery(MA_BENH_NHAN, "ADMIN");

        KetQua<List<LichHenTongHopDTO>> ketQua = boXuLyThanhVien.handle(truyVan);

        assertTrue(ketQua.isSuccess());
        assertEquals(1, lichHenKhoLuuTru.soLuongLanGoi);
        assertEquals(1, congKiemToanThanhVien.docLapCacBanGhi.size());
        assertEquals(KiemToanHanhDongMa.PATIENT_VIEW, congKiemToanThanhVien.docLapCacBanGhi.get(0).maHanhDong());
        assertEquals("ADMIN", congKiemToanThanhVien.docLapCacBanGhi.get(0).maVaiTro());
    }

    @Test
    void handleRepositoryRuntimeExceptionReturnsFailureAndDoesNotEmitSuccessAudit() {
        lichHenKhoLuuTru.loiCanNem = new RuntimeException("DB query timed out");
        GetSapToiLichHenQuery truyVan = createValidQuery(MA_BENH_NHAN, MA_VAI_TRO);

        KetQua<List<LichHenTongHopDTO>> ketQua = boXuLyThanhVien.handle(truyVan);

        assertTrue(ketQua.isFailure());
        assertEquals("GET_UPCOMING_APPOINTMENTS_FAILED", ketQua.getError().orElseThrow().ma());
        assertEquals("Không thể tải danh sách lịch hẹn.", ketQua.getError().get().thongDiep());

        assertEquals(1, lichHenKhoLuuTru.soLuongLanGoi);
        assertTrue(congKiemToanThanhVien.docLapCacBanGhi.isEmpty(), "No success audit must be emitted when repository fails");
    }

    @Test
    void handleAuditFailureDuringDenialStillReturnsFailureSafely() {
        congKiemToanThanhVien.loiKhiGhi = new RuntimeException("Audit sink unreachable");
        GetSapToiLichHenQuery truyVan = new GetSapToiLichHenQuery(MA_BENH_NHAN, null, null);

        KetQua<List<LichHenTongHopDTO>> ketQua = boXuLyThanhVien.handle(truyVan);

        assertTrue(ketQua.isFailure());
        assertEquals("AUTH_ACCESS_DENIED", ketQua.getError().orElseThrow().ma());
    }

    @Test
    void handleQueryWithSessionContextOnlyWithoutAuditActorSucceeds() {
        PhanQuyenNguCanh xacThucNguCanh = PhanQuyenTestFixture.nguCanh(
                MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, MA_VAI_TRO, MA_CO_SO, MA_KHOA, MA_PHIEN);
        GetSapToiLichHenQuery truyVan = new GetSapToiLichHenQuery(MA_BENH_NHAN, xacThucNguCanh);

        KetQua<List<LichHenTongHopDTO>> ketQua = boXuLyThanhVien.handle(truyVan);

        assertTrue(ketQua.isSuccess());
        assertEquals(1, lichHenKhoLuuTru.soLuongLanGoi);
        assertEquals(1, congKiemToanThanhVien.docLapCacBanGhi.size());
        HeThongKiemToanNhapLieu banGhi = congKiemToanThanhVien.docLapCacBanGhi.get(0);
        assertEquals(KiemToanHanhDongMa.PATIENT_VIEW, banGhi.maHanhDong());
        assertEquals(xacThucNguCanh.idPhien(), banGhi.maTuongQuan());
    }

    private static GetSapToiLichHenQuery createValidQuery(int patientId, String roleCode) {
        PhanQuyenNguCanh xacThucNguCanh = PhanQuyenTestFixture.nguCanh(
                MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, roleCode, MA_CO_SO, MA_KHOA, MA_PHIEN);
        KiemToanTacNhanNguCanh nguoiThucHienNguCanh = new KiemToanTacNhanNguCanh(
                MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, roleCode, MA_CO_SO, MA_KHOA, MA_MAY_TRAM, MA_LIEN_KET);
        return new GetSapToiLichHenQuery(patientId, xacThucNguCanh, nguoiThucHienNguCanh);
    }

    private static final class FakeLichHenRepository implements ILichHenRepository {
        List<LichHen> cacLichHenThanhVien = new ArrayList<>();
        RuntimeException loiCanNem;
        int soLuongLanGoi;
        int daGiuMaBenhNhan = -1;

        @Override
        public List<LichHen> getLichHenSapToi(int patientId) {
            soLuongLanGoi++;
            daGiuMaBenhNhan = patientId;
            if (loiCanNem != null) {
                throw loiCanNem;
            }
            return cacLichHenThanhVien;
        }

        @Override
        public int countLichHenTrongKhungGio(int doctorId, LocalDateTime start, LocalDateTime end) {
            return 0;
        }

        @Override public Optional<LichHen> findTheoId(int id) { return Optional.empty(); }
        @Override public List<LichHen> getTatCa() { return List.of(); }
        @Override public PhanTrangKetQua<LichHen> getTheoTrang(int pageIndex, int pageSize, ITieuChiLoc<LichHen> specification) { return null; }
        @Override public List<LichHen> findTheoTieuChi(ITieuChiLoc<LichHen> specification) { return List.of(); }
        @Override public boolean tonTaiTheoTieuChi(ITieuChiLoc<LichHen> specification) { return false; }
        @Override public int demTheoTieuChi(ITieuChiLoc<LichHen> specification) { return 0; }
        @Override public void them(LichHen entity) {}
        @Override public void capNhat(LichHen entity) {}
        @Override public void xoa(LichHen entity) {}
    }

    private static final class FakeAuditWritePort implements IKiemToanWriteRepository {
        final List<HeThongKiemToanNhapLieu> hienTaiGiaoDichCacBanGhi = new ArrayList<>();
        final List<HeThongKiemToanNhapLieu> docLapCacBanGhi = new ArrayList<>();
        RuntimeException loiKhiGhi;

        @Override
        public void recordTrongGiaoDichHienTai(HeThongKiemToanNhapLieu entry) {
            if (loiKhiGhi != null) throw loiKhiGhi;
            hienTaiGiaoDichCacBanGhi.add(entry);
        }

        @Override
        public void recordDocLap(HeThongKiemToanNhapLieu entry) {
            if (loiKhiGhi != null) throw loiKhiGhi;
            docLapCacBanGhi.add(entry);
        }

        @Override
        public void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu entry) {
            if (loiKhiGhi != null) throw loiKhiGhi;
        }

        @Override
        public void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu entry) {
            if (loiKhiGhi != null) throw loiKhiGhi;
        }
    }
}
