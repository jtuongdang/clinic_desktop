package vn.clinicmanagement.application.hr;

import vn.clinicmanagement.application.hr.audit.NhanSuKiemToanHanhDong;
import vn.clinicmanagement.application.hr.audit.NhanSuKiemToanNhatKy;
import vn.clinicmanagement.application.hr.authorization.NhanSuPhanQuyen;

import org.junit.jupiter.api.BeforeEach;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.TransactionBoundary;
import vn.clinicmanagement.domain.identity.NhanVien;
import vn.clinicmanagement.domain.repositories.INhanVienRepository;
import vn.clinicmanagement.domain.repositories.ITieuChuan;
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
    protected final NhanSuPhanQuyen phanQuyenThanhVien = actorId -> daCapQuyenThanhVien && actorId == 7;
    protected final NhanSuKiemToanNhatKy kiemToanNhatKy = (action, actorId, employeeId) ->
            cacKiemToan.add(new RecordedAudit(action, actorId, employeeId));
    protected final TransactionBoundary quanLyGiaoDichThanhVien = new TransactionBoundary() {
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
        @Override public Optional<NhanVien> getById(int id) {
            return duLieuThanhVien.stream().filter(e -> e.getId() == id && !e.isDeleted()).findFirst();
        }
        @Override public List<NhanVien> getAll() { return new ArrayList<>(duLieuThanhVien); }
        @Override public PhanTrangKetQua<NhanVien> getPaged(int pageIndex, int pageSize,
                                                        ITieuChuan<NhanVien> specification) {
            throw new UnsupportedOperationException();
        }
        @Override public List<NhanVien> find(ITieuChuan<NhanVien> specification) {
            throw new UnsupportedOperationException();
        }
        @Override public boolean exists(ITieuChuan<NhanVien> specification) {
            throw new UnsupportedOperationException();
        }
        @Override public int count(ITieuChuan<NhanVien> specification) {
            throw new UnsupportedOperationException();
        }
        @Override public void add(NhanVien entity) {
            if (entity.getId() == null) entity.setId(duLieuThanhVien.stream().mapToInt(NhanVien::getId).max().orElse(0) + 1);
            duLieuThanhVien.add(entity);
        }
        @Override public void update(NhanVien entity) {
            int chiSo = duLieuThanhVien.indexOf(entity);
            if (chiSo >= 0) duLieuThanhVien.set(chiSo, entity);
        }
        @Override public void delete(NhanVien entity) { entity.softDelete(7); }
        @Override public Optional<NhanVien> getByUsername(String username) {
            return duLieuThanhVien.stream().filter(e -> e.getUsername().equalsIgnoreCase(username))
                    .filter(e -> !e.isDeleted()).findFirst();
        }
        @Override public List<NhanVien> getActiveDoctors(int maCoSo) { return List.of(); }
        @Override public List<String> getRoleNames(int employeeId) {
            return vaiTroCacTen.getOrDefault(employeeId, List.of());
        }
        @Override public List<vn.clinicmanagement.domain.identity.VaiTro> getAssignedRoles(int employeeId) {
            return List.of();
        }
        @Override public List<vn.clinicmanagement.domain.identity.NhanVienWorkPhamVi> getAssignedWorkScopes(int employeeId) {
            return List.of();
        }
        @Override public void recordSuccessfulLogin(int employeeId, LocalDateTime loginAt) {}
    }
}
