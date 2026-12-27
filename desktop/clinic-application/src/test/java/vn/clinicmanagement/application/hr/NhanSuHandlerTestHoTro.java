package vn.clinicmanagement.application.hr;

import vn.clinicmanagement.application.hr.audit.NhanSuKiemToanHanhDong;
import vn.clinicmanagement.application.hr.interfaces.IGhiNhatKyNhanSu;
import vn.clinicmanagement.application.hr.interfaces.IKiemTraQuyenQuanLyNhanSu;

import org.junit.jupiter.api.BeforeEach;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;
import vn.clinicmanagement.domain.identity.NhanVien;
import vn.clinicmanagement.domain.repositories.INhanVienRepository;
import vn.clinicmanagement.domain.repositories.ITieuChiLoc;
import vn.clinicmanagement.domain.repositories.PhanTrangKetQua;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

abstract class NhanSuHandlerTestHoTro {
    protected final InMemoryEmployeeRepository cacNhanVienThanhVien = new InMemoryEmployeeRepository();
    protected final List<RecordedAudit> cacKiemToan = new ArrayList<>();
    protected boolean daCapQuyenThanhVien = true;
    protected final IKiemTraQuyenQuanLyNhanSu phanQuyenThanhVien = new IKiemTraQuyenQuanLyNhanSu() {
        public boolean hasQuyenQuanLyNhanSu(int actorId) { return daCapQuyenThanhVien && actorId == 7; }
        public boolean hasQuyen(int actorId, vn.clinicmanagement.domain.common.enums.HanhDongQuyen action) {
            return hasQuyenQuanLyNhanSu(actorId);
        }
    };
    protected final IGhiNhatKyNhanSu kiemToanNhatKy = (action, actorId, employeeId) ->
            cacKiemToan.add(new RecordedAudit(action, actorId, employeeId));
    protected final ITransactionBoundary quanLyGiaoDichThanhVien = new ITransactionBoundary() {
        @Override
        public <T> KetQua<T> inTransaction(java.util.function.Supplier<KetQua<T>> operation) {
            return operation.get();
        }
    };

    @BeforeEach
    void resetFixtures() {
        cacNhanVienThanhVien.clear();
        cacKiemToan.clear();
        daCapQuyenThanhVien = true;
    }

    protected NhanVien employee(int id, String code, String username, boolean active) {
        NhanVien nhanVien = new NhanVien();
        nhanVien.setId(id);
        nhanVien.setMaNhanVien(code);
        nhanVien.setHo("Nguyen");
        nhanVien.setTen("Synthetic");
        nhanVien.setSoDienThoai("0000000000");
        nhanVien.setUsername(username);
        nhanVien.setHoatDong(active);
        return nhanVien;
    }

    protected record RecordedAudit(NhanSuKiemToanHanhDong hanhDong, int idTacNhan, int idNhanVien) {}

    protected static final class InMemoryEmployeeRepository implements INhanVienRepository {
        private final List<NhanVien> duLieuThanhVien = new ArrayList<>();
        private final Map<Integer, List<String>> vaiTroCacTen = new HashMap<>();

        void clear() {
            duLieuThanhVien.clear();
            vaiTroCacTen.clear();
        }
        void setRoleNames(int employeeId, List<String> roles) { vaiTroCacTen.put(employeeId, roles); }
        @Override public Optional<NhanVien> findTheoId(int id) {
            return duLieuThanhVien.stream().filter(e -> e.getId() == id && !e.isDeleted()).findFirst();
        }
        @Override public List<NhanVien> getTatCa() { return new ArrayList<>(duLieuThanhVien); }
        @Override public PhanTrangKetQua<NhanVien> getTheoTrang(int pageIndex, int pageSize,
                                                        ITieuChiLoc<NhanVien> specification) {
            throw new UnsupportedOperationException();
        }
        @Override public List<NhanVien> findTheoTieuChi(ITieuChiLoc<NhanVien> specification) {
            throw new UnsupportedOperationException();
        }
        @Override public boolean tonTaiTheoTieuChi(ITieuChiLoc<NhanVien> specification) {
            throw new UnsupportedOperationException();
        }
        @Override public int demTheoTieuChi(ITieuChiLoc<NhanVien> specification) {
            throw new UnsupportedOperationException();
        }
        @Override public void them(NhanVien entity) {
            if (entity.getId() == null) entity.setId(duLieuThanhVien.stream().mapToInt(NhanVien::getId).max().orElse(0) + 1);
            duLieuThanhVien.add(entity);
        }
        @Override public void capNhat(NhanVien entity) {
            int chiSo = duLieuThanhVien.indexOf(entity);
            if (chiSo >= 0) duLieuThanhVien.set(chiSo, entity);
        }
        @Override public void xoa(NhanVien entity) { entity.softDelete(7); }
        @Override public Optional<NhanVien> findTheoTenDangNhap(String username) {
            return duLieuThanhVien.stream().filter(e -> e.getUsername().equalsIgnoreCase(username))
                    .filter(e -> !e.isDeleted()).findFirst();
        }
        @Override public List<NhanVien> getDanhSachBacSiDangHoatDong(int maCoSo) { return List.of(); }
        @Override public List<String> getTenVaiTro(int employeeId) {
            return vaiTroCacTen.getOrDefault(employeeId, List.of());
        }
        @Override public List<vn.clinicmanagement.domain.identity.VaiTro> getVaiTroDaPhanCong(int employeeId) {
            return List.of();
        }
        @Override public List<vn.clinicmanagement.domain.identity.NhanVienWorkPhamVi> getPhamViLamViecDaPhanCong(int employeeId) {
            return List.of();
        }
        @Override public void recordDangNhapThanhCong(int employeeId, LocalDateTime loginAt) {}
    }
}
