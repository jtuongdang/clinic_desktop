package vn.clinicmanagement.application.session;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.domain.repositories.IHeThongRepository;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class PhienHetGioChinhSachTest {
    @Test
    void readsApprovedSettingsFromSystemRepository() {
        PhienHetGioChinhSach chinhSach = PhienHetGioChinhSach.from(repository("15", "12"));
        assertEquals(15, chinhSach.thoiGianChoKhongHoatDong().toMinutes());
        assertEquals(12, chinhSach.thoiGianPhienToiDa().toHours());
    }

    @Test
    void missingInvalidAndUnboundedValuesUseFiniteApprovedDefaults() {
        PhienHetGioChinhSach conThieu = PhienHetGioChinhSach.from(repository(null, null));
        PhienHetGioChinhSach khongHopLe = PhienHetGioChinhSach.from(repository("0", "999999999999999999999"));
        assertEquals(15, conThieu.thoiGianChoKhongHoatDong().toMinutes());
        assertEquals(12, conThieu.thoiGianPhienToiDa().toHours());
        assertEquals(conThieu, khongHopLe);
        assertThrows(IllegalArgumentException.class,
                () -> new PhienHetGioChinhSach(java.time.Duration.ZERO, java.time.Duration.ofHours(1)));
    }

    private IHeThongRepository repository(String idle, String absolute) {
        return new IHeThongRepository() {
            @Override public List<vn.clinicmanagement.domain.system.MaTranPhanQuyen> getMaTranQuyenTheoVaiTro(int roleId) { return List.of(); }
            @Override public Optional<String> getGiaTriThamSoHeThong(String key) {
                return switch (key) {
                    case PhienHetGioChinhSach.KHOA_NHAN_ROI_THOI_GIAN_CHO -> Optional.ofNullable(idle);
                    case PhienHetGioChinhSach.KHOA_TUYET_DOI_THOI_GIAN_CHO -> Optional.ofNullable(absolute);
                    default -> Optional.empty();
                };
            }
        };
    }
}
