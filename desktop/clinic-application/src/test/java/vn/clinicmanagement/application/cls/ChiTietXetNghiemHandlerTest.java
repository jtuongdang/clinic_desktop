package vn.clinicmanagement.application.cls;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.cls.handler.ChiDinhCanLamSangHandler;
import vn.clinicmanagement.application.cls.interfaces.*;
import vn.clinicmanagement.domain.repositories.IChiDinhDichVuRepository;
import vn.clinicmanagement.domain.service.ThietLapThucHienDichVu;
import java.lang.reflect.Proxy;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class ChiTietXetNghiemHandlerTest {
    private static final PhanQuyenNguCanh AUTH = new PhanQuyenNguCanh(6, 6, "LAB_TECH", 1, 4, UUID.randomUUID());

    @Test void fallbackChecksEachOrderOnceForBothResultsAndSettings() {
        var source = new Source(false); var scope = new Scope(false);
        var handler = handler(source, scope);
        var rows = handler.getChiTietXetNghiem(List.of(1, 2, 1), AUTH);
        assertEquals(Set.of(1, 2), rows.keySet());
        assertEquals(2, scope.orderChecks);
        assertEquals(List.of(1, 2), source.resultReads);
        assertEquals(List.of(1, 2), source.settingReads);
    }

    @Test void optimizedReaderGetsBoundedBatchesUnderOneFreshScope() {
        var source = new Source(true); var scope = new Scope(true);
        var rows = handler(source, scope).getChiTietXetNghiem(java.util.stream.IntStream.rangeClosed(1, 125).boxed().toList(), AUTH);
        assertEquals(125, rows.size()); assertEquals(List.of(100, 25), source.batches);
        assertEquals(1, scope.scopeChecks); assertEquals(0, scope.orderChecks);
        assertEquals(new IKiemTraPhamViGhiCanLamSang.PhamViXemDanhSach(1, 4, null), source.scope);
        assertTrue(source.resultReads.isEmpty()); assertTrue(source.settingReads.isEmpty());
    }

    @Test void aSingleUnauthorizedOrderFailsTheWholeRead() {
        var source = new Source(true); source.missing = 2;
        assertThrows(SecurityException.class, () -> handler(source, new Scope(true)).getChiTietXetNghiem(List.of(1, 2), AUTH));
        var fallback = new Source(false); var scope = new Scope(false); scope.allowed = false;
        assertThrows(SecurityException.class, () -> handler(fallback, scope).getChiTietXetNghiem(List.of(1), AUTH));
        assertTrue(fallback.resultReads.isEmpty()); assertTrue(fallback.settingReads.isEmpty());
    }

    @Test void absentOrForeignScopeDoesNotExposeResults() {
        var source = new Source(true);
        assertThrows(SecurityException.class, () -> new ChiDinhCanLamSangHandler(source.repository).getChiTietXetNghiem(List.of(1), AUTH));
        var scope = new Scope(true); scope.facility = 2;
        assertThrows(SecurityException.class, () -> handler(source, scope).getChiTietXetNghiem(List.of(1), AUTH));
        assertTrue(source.batches.isEmpty());
    }

    @Test void invalidInputIsRejectedBeforeReadingResults() {
        var source = new Source(true); var h = handler(source, new Scope(true));
        assertThrows(SecurityException.class, () -> h.getChiTietXetNghiem(List.of(1), null));
        assertThrows(IllegalArgumentException.class, () -> h.getChiTietXetNghiem(List.of(0), AUTH));
        assertThrows(IllegalArgumentException.class, () -> h.getChiTietXetNghiem(java.util.stream.IntStream.rangeClosed(1, 1001).boxed().toList(), AUTH));
        assertTrue(h.getChiTietXetNghiem(List.of(), AUTH).isEmpty()); assertTrue(source.batches.isEmpty());
    }

    private static ChiDinhCanLamSangHandler handler(Source source, Scope scope) {
        var handler = new ChiDinhCanLamSangHandler(source.repository); handler.ganPhamViCanLamSang(scope); return handler;
    }
    private static class Source {
        final IChiDinhDichVuRepository repository;
        final List<Integer> batches = new ArrayList<>(), resultReads = new ArrayList<>(), settingReads = new ArrayList<>();
        IKiemTraPhamViGhiCanLamSang.PhamViXemDanhSach scope;
        int missing;
        Source(boolean optimized) {
            repository = (IChiDinhDichVuRepository) Proxy.newProxyInstance(getClass().getClassLoader(),
                    optimized ? new Class[]{IChiDinhDichVuRepository.class, IChiTietXetNghiemRepository.class} : new Class[]{IChiDinhDichVuRepository.class},
                    (p, m, a) -> switch (m.getName()) {
                        case "getChiTietXetNghiem" -> {
                            @SuppressWarnings("unchecked") var ids = (List<Integer>) a[0];
                            batches.add(ids.size()); scope = (IKiemTraPhamViGhiCanLamSang.PhamViXemDanhSach) a[1];
                            Map<Integer, IChiTietXetNghiemRepository.ChiTiet> rows = new LinkedHashMap<>();
                            for (int id : ids) if (id != missing) rows.put(id, new IChiTietXetNghiemRepository.ChiTiet(List.of(), ThietLapThucHienDichVu.MAC_DINH));
                            yield rows;
                        }
                        case "getKetQuaTheoChiDinh" -> { resultReads.add((int) a[0]); yield List.of(); }
                        case "getCauHinhThucHienDichVu" -> { settingReads.add((int) a[0]); yield ThietLapThucHienDichVu.MAC_DINH; }
                        default -> throw new AssertionError(m.getName());
                    });
        }
    }
    private static class Scope implements IKiemTraPhamViGhiCanLamSang {
        final boolean optimized; boolean allowed = true; int facility = 1, scopeChecks, orderChecks;
        Scope(boolean optimized) { this.optimized = optimized; }
        public Optional<PhamViXemDanhSach> getPhamViXemDanhSach(PhanQuyenNguCanh c) {
            scopeChecks++; return optimized ? Optional.of(new PhamViXemDanhSach(facility, c.idKhoa(), null)) : Optional.empty();
        }
        public boolean hasQuyenXem(PhanQuyenNguCanh c, int id) { orderChecks++; return allowed; }
        public boolean hasQuyenChiDinhDichVu(PhanQuyenNguCanh c, int id, Integer room) { return false; }
        public boolean hasQuyenHuyChiDinhDichVu(PhanQuyenNguCanh c, int id) { return false; }
        public boolean hasQuyenGhiNhanKetQuaDichVu(PhanQuyenNguCanh c, int id) { return false; }
    }
}
