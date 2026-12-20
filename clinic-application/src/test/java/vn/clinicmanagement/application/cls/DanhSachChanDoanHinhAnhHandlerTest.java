package vn.clinicmanagement.application.cls;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.cls.handler.DanhSachChanDoanHinhAnhHandler;
import vn.clinicmanagement.application.cls.interfaces.*;
import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;
import java.time.LocalDate;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class DanhSachChanDoanHinhAnhHandlerTest {
    private final PhanQuyenNguCanh auth = PhanQuyenTestFixture.nguCanh(6, 6, "LAB_TECH", 1, 4, UUID.randomUUID());
    private final LocalDate day = LocalDate.of(2026, 12, 20);

    @Test void readsWithFreshScopeAndDoesNotRecheckEachRow() throws Exception {
        var source = new Source(); var scope = new Scope(true); var h = handler(source, scope);
        assertEquals(2, h.docDanhSach(auth, day, day, false, null).size());
        assertEquals(1, source.calls); assertEquals(0, scope.checks);
        assertEquals(new IKiemTraPhamViGhiCanLamSang.PhamViXemDanhSach(1, 4, null), source.scope);
        h.docDanhSach(auth, null, null, false, "BN1");
        assertEquals("BN1", source.patient);
    }

    @Test void customScopeStillFiltersEachOrder() throws Exception {
        var source = new Source(); var scope = new Scope(false);
        var rows = handler(source, scope).docDanhSach(auth, day, day, true, null);
        assertEquals(List.of(1), rows.stream().map(d -> d.chiDinh().id()).toList());
        assertEquals(2, scope.checks); assertNull(source.scope);
    }

    @Test void invalidOrForeignScopeNeverQueries() {
        var source = new Source(); var scope = new Scope(true); scope.facility = 2;
        var h = handler(source, scope);
        assertThrows(SecurityException.class, () -> h.docDanhSach(null, day, day, false, null));
        assertThrows(SecurityException.class, () -> h.docDanhSach(auth, day, day, false, null));
        assertEquals(0, source.calls);
    }

    @Test void invalidDatesAndBlankPatientDoNotRead() throws Exception {
        var source = new Source(); var h = handler(source, new Scope(true));
        assertThrows(IllegalArgumentException.class, () -> h.docDanhSach(auth, day, day.minusDays(1), false, null));
        assertTrue(h.docDanhSach(auth, null, null, false, " ").isEmpty());
        assertEquals(0, source.calls);
    }

    private DanhSachChanDoanHinhAnhHandler handler(Source source, Scope scope) {
        var h = new DanhSachChanDoanHinhAnhHandler(source);
        h.ganPhanQuyen(PhanQuyenTestFixture.dichVu()); h.ganPhamViCanLamSang(scope); return h;
    }
    static class Source implements IDanhSachChanDoanHinhAnhRepository {
        int calls; IKiemTraPhamViGhiCanLamSang.PhamViXemDanhSach scope; String patient;
        public List<Dong> docDanhSach(int facility, IKiemTraPhamViGhiCanLamSang.PhamViXemDanhSach p,
                                       LocalDate from, LocalDate to, boolean release, String patient) {
            calls++; scope = p; this.patient = patient;
            return List.of(new Dong(new IChiDinhChanDoanHinhAnhRepository.ChiDinhChanDoanHinhAnhDongRecord(1, "A", "X", "B", "", false, null, null), null),
                    new Dong(new IChiDinhChanDoanHinhAnhRepository.ChiDinhChanDoanHinhAnhDongRecord(2, "C", "Y", "B", "", false, null, null), null));
        }
    }
    static class Scope implements IKiemTraPhamViGhiCanLamSang {
        final boolean optimized; int facility = 1, checks;
        Scope(boolean optimized) { this.optimized = optimized; }
        public Optional<PhamViXemDanhSach> getPhamViXemDanhSach(PhanQuyenNguCanh c) {
            return optimized ? Optional.of(new PhamViXemDanhSach(facility, 4, null)) : Optional.empty();
        }
        public boolean hasQuyenXem(PhanQuyenNguCanh c, int id) { checks++; return id == 1; }
        public boolean hasQuyenChiDinhDichVu(PhanQuyenNguCanh c, int id, Integer room) { return false; }
        public boolean hasQuyenHuyChiDinhDichVu(PhanQuyenNguCanh c, int id) { return false; }
        public boolean hasQuyenGhiNhanKetQuaDichVu(PhanQuyenNguCanh c, int id) { return false; }
    }
}
