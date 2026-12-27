package vn.clinicmanagement.application.attendance;

import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;

import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;

import vn.clinicmanagement.application.attendance.audit.ChamCongKiemToanNhapLieu;

import vn.clinicmanagement.application.attendance.adjust.AdjustChamCongBienNhan;
import vn.clinicmanagement.application.attendance.adjust.AdjustChamCongCommand;
import vn.clinicmanagement.application.attendance.adjust.AdjustChamCongHandler;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.common.enums.TrangThaiChamCong;
import vn.clinicmanagement.domain.common.enums.TrangThaiDieuChinhChamCong;
import vn.clinicmanagement.domain.attendance.CaTruc;
import vn.clinicmanagement.domain.attendance.ChamCong;
import vn.clinicmanagement.domain.attendance.DieuChinhChamCong;
import vn.clinicmanagement.domain.attendance.LichLamViec;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdjustChamCongHandlerTest {

    private InBoNhoChamCongRepository khoLuuTruThanhVien;
    private GhiNhanChamCongKiemToanConnection congKiemToanThanhVien;
    private AdjustChamCongHandler boXuLyThanhVien;

    private ChamCong hienCoChamCong;

    @BeforeEach
    void setUp() {
        khoLuuTruThanhVien = new InBoNhoChamCongRepository();
        congKiemToanThanhVien = new GhiNhanChamCongKiemToanConnection();
        boXuLyThanhVien = PhanQuyenTestFixture.gan(new AdjustChamCongHandler(khoLuuTruThanhVien, congKiemToanThanhVien));

        // Tạo ca và lịch
        CaTruc caTruc = new CaTruc();
        caTruc.setId(1);
        caTruc.setTenCa("Ca Sáng");
        caTruc.setGioBatDau(LocalTime.of(8, 0));
        caTruc.setGioKetThuc(LocalTime.of(12, 0));
        khoLuuTruThanhVien.saveCaTruc(caTruc);

        LichLamViec lichLamViec = new LichLamViec();
        lichLamViec.setMaCoSo(1);
        lichLamViec.setId(10);
        lichLamViec.setMaNhanVien(101);
        lichLamViec.setMaCaTruc(1);
        lichLamViec.setNgayLamViec(LocalDate.of(2026, 11, 7));
        khoLuuTruThanhVien.saveLichLamViec(lichLamViec);

        // Tạo bản ghi chấm công ban đầu: check-in 08:30 (muộn 30p), check-out 11:30 (về sớm 30p)
        hienCoChamCong = new ChamCong();
        hienCoChamCong.setId(50);
        hienCoChamCong.setMaLichLamViec(10);
        hienCoChamCong.setThoiGianCheckIn(LocalDateTime.of(2026, 11, 7, 8, 30));
        hienCoChamCong.setThoiGianCheckOut(LocalDateTime.of(2026, 11, 7, 11, 30));
        hienCoChamCong.setSoGioLam(new BigDecimal("3.00"));
        hienCoChamCong.setSoGioDiMuon(new BigDecimal("0.50"));
        hienCoChamCong.setSoGioVeSom(new BigDecimal("0.50"));
        hienCoChamCong.setTrangThai(TrangThaiChamCong.DI_MUON_VE_SOM);
        khoLuuTruThanhVien.saveBanGhiChamCong(hienCoChamCong);
    }

    @Test
    void systemAuditAdapterRecordsAttendanceChange() {
        var recorded = new java.util.concurrent.atomic.AtomicReference<
                vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu>();
        var audit = (IKiemToanWriteRepository)
                java.lang.reflect.Proxy.newProxyInstance(getClass().getClassLoader(),
                        new Class[]{IKiemToanWriteRepository.class},
                        (proxy, method, args) -> {
                            assertEquals("recordDocLap", method.getName());
                            recorded.set((vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu) args[0]);
                            return null;
                        });
        var handler = PhanQuyenTestFixture.gan(new AdjustChamCongHandler(khoLuuTruThanhVien, audit));
        var auth = PhanQuyenTestFixture.nguCanh(1, 1, "ADMIN", 1, 1, UUID.randomUUID());
        var command = new AdjustChamCongCommand(50, null, null, new BigDecimal("4.00"),
                "Bổ sung giờ công", auth);
        assertTrue(handler.handle(command).isSuccess());
        assertEquals(1, recorded.get().idNhanVienTacDong());
        assertEquals(50, recorded.get().idTaiNguyen());
        assertEquals(vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa.ATTENDANCE_ADJUSTED,
                recorded.get().maHanhDong());
        assertEquals(vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai.ATTENDANCE,
                recorded.get().loaiTaiNguyen());
    }

    @Test
    @DisplayName("ADMIN điều chỉnh giờ check-in/out thành công và ghi nhật ký ATTENDANCE_ADJUSTED")
    void adminAdjustsAttendanceTimes_successAndAuditRecorded() {
        PhanQuyenNguCanh xacThucQuanTri = PhanQuyenTestFixture.nguCanh(
                1, 1, "ADMIN", 1, 1, UUID.randomUUID()
        );

        // Điều chỉnh thành đúng giờ: check-in 08:00, check-out 12:00
        LocalDateTime moiIn = LocalDateTime.of(2026, 11, 7, 8, 0);
        LocalDateTime moiDauRa = LocalDateTime.of(2026, 11, 7, 12, 0);

        AdjustChamCongCommand lenh = new AdjustChamCongCommand(
                50,
                moiIn,
                moiDauRa,
                null,
                "Nhân viên quên quẹt thẻ do cấp cứu đột xuất",
                xacThucQuanTri
        );

        KetQua<AdjustChamCongBienNhan> ketQua = boXuLyThanhVien.handle(lenh);
        assertTrue(ketQua.isSuccess());

        AdjustChamCongBienNhan phieuThu = ketQua.getValue().orElseThrow();
        assertEquals(50, phieuThu.idChamCong());
        assertEquals(moiIn, phieuThu.gioVao());
        assertEquals(moiDauRa, phieuThu.gioRa());
        assertEquals(new BigDecimal("4.00"), phieuThu.soGioLam());
        assertEquals(new BigDecimal("0.00"), phieuThu.soGioDiMuon());
        assertEquals(new BigDecimal("0.00"), phieuThu.soGioVeSom());
        assertEquals(TrangThaiChamCong.DI_DUNG_GIO, phieuThu.trangThai());

        // Kiểm tra nhật ký kiểm toán ATTENDANCE_ADJUSTED
        assertEquals(1, congKiemToanThanhVien.cacBanGhiThanhVien.size());
        ChamCongKiemToanNhapLieu kiemToan = congKiemToanThanhVien.cacBanGhiThanhVien.get(0);
        assertEquals("ATTENDANCE_ADJUSTED", kiemToan.hanhDong());
        assertEquals(1, kiemToan.idNhanVienTacDong());
        assertEquals(50, kiemToan.idChamCong());
        assertEquals("Nhân viên quên quẹt thẻ do cấp cứu đột xuất", kiemToan.lyDo());

        // Kiểm tra bản ghi phiếu điều chỉnh được lưu trong CSDL
        List<DieuChinhChamCong> cacDieuChinh = khoLuuTruThanhVien.getDieuChinhTheoBanGhiChamCong(50);
        assertEquals(1, cacDieuChinh.size());
        DieuChinhChamCong adj = cacDieuChinh.get(0);
        assertEquals(moiIn, adj.getGioCheckInDeXuat());
        assertEquals(moiDauRa, adj.getGioCheckOutDeXuat());
        assertEquals("Nhân viên quên quẹt thẻ do cấp cứu đột xuất", adj.getLyDo());
        assertEquals(TrangThaiDieuChinhChamCong.DA_DUYET, adj.getTrangThai());
    }

    @Test
    @DisplayName("HR_ADMIN điều chỉnh số giờ công làm việc trực tiếp thành công")
    void hrAdminAdjustsWorkHours_success() {
        PhanQuyenNguCanh hrAuth = PhanQuyenTestFixture.nguCanh(
                2, 2, "HR_ADMIN", 1, 1, UUID.randomUUID()
        );

        AdjustChamCongCommand lenh = new AdjustChamCongCommand(
                50,
                null,
                null,
                new BigDecimal("5.50"),
                "Bổ sung 2.5 giờ công làm thêm ngoài ca",
                hrAuth
        );

        KetQua<AdjustChamCongBienNhan> ketQua = boXuLyThanhVien.handle(lenh);
        assertTrue(ketQua.isSuccess());

        AdjustChamCongBienNhan phieuThu = ketQua.getValue().orElseThrow();
        assertEquals(new BigDecimal("5.50"), phieuThu.soGioLam());

        // Kiểm tra bản ghi kiểm toán đã được tạo.
        assertEquals(1, congKiemToanThanhVien.cacBanGhiThanhVien.size());
        assertEquals("ATTENDANCE_ADJUSTED", congKiemToanThanhVien.cacBanGhiThanhVien.get(0).hanhDong());
        assertEquals(2, congKiemToanThanhVien.cacBanGhiThanhVien.get(0).idNhanVienTacDong());
    }

    @Test
    @DisplayName("Từ chối người dùng không có vai trò ADMIN hoặc HR_ADMIN")
    void nonPrivilegedUser_denied() {
        PhanQuyenNguCanh bacSiXacThuc = PhanQuyenTestFixture.nguCanh(
                101, 5, "DOCTOR", 1, 1, UUID.randomUUID()
        );

        AdjustChamCongCommand lenh = new AdjustChamCongCommand(
                50,
                LocalDateTime.of(2026, 11, 7, 8, 0),
                LocalDateTime.of(2026, 11, 7, 12, 0),
                null,
                "Tự sửa giờ chấm công",
                bacSiXacThuc
        );

        KetQua<AdjustChamCongBienNhan> ketQua = boXuLyThanhVien.handle(lenh);
        assertFalse(ketQua.isSuccess());
        assertEquals("AUTHORIZATION_DENIED", ketQua.getErrorCode().orElseThrow());
        assertTrue(congKiemToanThanhVien.cacBanGhiThanhVien.isEmpty());
    }

    @Test
    @DisplayName("Báo lỗi khi lý do điều chỉnh để trống")
    void missingReason_validationError() {
        PhanQuyenNguCanh xacThucQuanTri = PhanQuyenTestFixture.nguCanh(
                1, 1, "ADMIN", 1, 1, UUID.randomUUID()
        );

        AdjustChamCongCommand lenh = new AdjustChamCongCommand(
                50,
                LocalDateTime.of(2026, 11, 7, 8, 0),
                LocalDateTime.of(2026, 11, 7, 12, 0),
                null,
                "   ",
                xacThucQuanTri
        );

        KetQua<AdjustChamCongBienNhan> ketQua = boXuLyThanhVien.handle(lenh);
        assertFalse(ketQua.isSuccess());
        assertEquals("VALIDATION_ERROR", ketQua.getErrorCode().orElseThrow());
    }

    @Test
    @DisplayName("Báo lỗi khi mã chấm công không tồn tại")
    void attendanceNotFound_error() {
        PhanQuyenNguCanh xacThucQuanTri = PhanQuyenTestFixture.nguCanh(
                1, 1, "ADMIN", 1, 1, UUID.randomUUID()
        );

        AdjustChamCongCommand lenh = new AdjustChamCongCommand(
                9999,
                LocalDateTime.of(2026, 11, 7, 8, 0),
                LocalDateTime.of(2026, 11, 7, 12, 0),
                null,
                "Điều chỉnh chấm công",
                xacThucQuanTri
        );

        KetQua<AdjustChamCongBienNhan> ketQua = boXuLyThanhVien.handle(lenh);
        assertFalse(ketQua.isSuccess());
        assertEquals("ATTENDANCE_NOT_FOUND", ketQua.getErrorCode().orElseThrow());
    }
}
