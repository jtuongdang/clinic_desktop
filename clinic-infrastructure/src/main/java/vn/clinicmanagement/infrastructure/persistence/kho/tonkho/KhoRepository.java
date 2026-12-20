package vn.clinicmanagement.infrastructure.persistence.kho.tonkho;

import vn.clinicmanagement.domain.inventory.*;
import vn.clinicmanagement.domain.repositories.IKhoRepository;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Facade JDBC cho danh mục thuốc/vật tư, kho/lô tồn và chứng từ nhập/xuất kho. */
public final class KhoRepository implements IKhoRepository {
    private final JdbcConnectionProvider nguonKetNoiThanhVien;
    private final TonKhoLoJdbc tonKho;
    private final MatHangKhoJdbc matHang;
    private final PhieuKhoChungTuJdbc chungTu;
    private final MuaHangKiemKeJdbc muaHangKiemKe;

    public KhoRepository(JdbcConnectionProvider connections) {
        this.nguonKetNoiThanhVien = Objects.requireNonNull(connections, "connections");
        this.tonKho = new TonKhoLoJdbc(this.nguonKetNoiThanhVien, () -> {});
        this.matHang = new MatHangKhoJdbc(this.nguonKetNoiThanhVien, this.tonKho, () -> {});
        this.muaHangKiemKe = new MuaHangKiemKeJdbc(connections);
        this.chungTu = new PhieuKhoChungTuJdbc(this.nguonKetNoiThanhVien, () -> {});
    }

    @Override public Optional<MatHang> findMatHangTheoId(int id) { return matHang.findMatHangTheoId(id); }
    @Override public Optional<MatHang> findMatHangTheoMa(String code) { return matHang.findMatHangTheoMa(code); }
    @Override public MatHang saveMatHang(MatHang item) { return matHang.saveMatHang(item); }
    @Override public List<MatHang> findMatHang(String keyword, Boolean hoatDong) { return matHang.findMatHang(keyword, hoatDong); }

    @Override
    public List<Kho> getKhoTheoCoSo(int facilityId) {
        if (facilityId <= 0) return List.of();
        try (var lease = nguonKetNoiThanhVien.acquire(); var ps = lease.connection().prepareStatement(
                "SELECT id FROM dbo.Kho WHERE maCoSo=? AND isDeleted=0 AND trangThai='HOAT_DONG' ORDER BY id")) {
            ps.setInt(1, facilityId);
            var ids = new java.util.ArrayList<Integer>();
            try (var rows = ps.executeQuery()) { while(rows.next()) ids.add(rows.getInt(1)); }
            var result = new java.util.ArrayList<Kho>();
            for (int id : ids) findKhoTheoId(id).ifPresent(result::add);
            return List.copyOf(result);
        } catch (java.sql.SQLException ex) { throw new IllegalStateException("Không tải được kho của cơ sở.", ex); }
    }
    @Override
    public boolean isKhoDuocGiao(int warehouseId, int facilityId, int departmentId, int employeeId) {
        if (warehouseId <= 0 || facilityId <= 0 || departmentId <= 0 || employeeId <= 0) return false;
        String sql = """
                SELECT 1 FROM dbo.Kho k WITH (HOLDLOCK)
                WHERE k.id=? AND k.maCoSo=? AND k.isDeleted=0 AND k.trangThai='HOAT_DONG'
                  AND (k.maNguoiPhuTrach=? OR EXISTS (
                      SELECT 1 FROM dbo.TuTrucKhoKhoa a WITH (HOLDLOCK)
                      WHERE a.maKho=k.id AND a.maCoSo=k.maCoSo AND a.maKhoa=?))
                """;
        try (var lease = nguonKetNoiThanhVien.acquire(); var statement = lease.connection().prepareStatement(sql)) {
            statement.setInt(1, warehouseId);
            statement.setInt(2, facilityId);
            statement.setInt(3, employeeId);
            statement.setInt(4, departmentId);
            try (var rows = statement.executeQuery()) { return rows.next(); }
        } catch (java.sql.SQLException ex) {
            throw new IllegalStateException("Không kiểm tra được phân công kho.", ex);
        }
    }

    @Override public Optional<Kho> findKhoTheoId(int id) { return tonKho.findKhoTheoId(id); }
    @Override public List<TonKho> getDanhSachLoConTon(int maKho, int maItem) { return tonKho.getDanhSachLoConTon(maKho, maItem); }
    @Override public List<TonKho> getDanhSachLoTheoKho(int maKho) { return tonKho.getDanhSachLoTheoKho(maKho); }
    @Override public Optional<TonKho> findLoTheoId(int id) { return tonKho.findLoTheoId(id); }
    @Override public TonKho saveTonKho(TonKho tk) { return tonKho.saveTonKho(tk); }

    @Override public PhieuNhapKho savePhieuNhapKho(PhieuNhapKho p) { return chungTu.savePhieuNhapKho(p); }
    @Override public Optional<PhieuNhapKho> findPhieuNhapKhoTheoId(int id) { return chungTu.findPhieuNhapKhoTheoId(id); }
    @Override public PhieuXuatKho savePhieuXuatKho(PhieuXuatKho p) { return chungTu.savePhieuXuatKho(p); }
    @Override public Optional<PhieuXuatKho> findPhieuXuatKhoTheoId(int id) { return chungTu.findPhieuXuatKhoTheoId(id); }

    @Override public DonDatHang saveYeuCauMuaHang(DonDatHang d) { return muaHangKiemKe.saveYeuCauMuaHang(d); }
    @Override public Optional<DonDatHang> findYeuCauMuaHangTheoId(int id) { return muaHangKiemKe.findYeuCauMuaHangTheoId(id); }
    @Override public KiemKe savePhieuKiemKe(KiemKe k) { return muaHangKiemKe.savePhieuKiemKe(k); }
    @Override public Optional<KiemKe> findPhieuKiemKeTheoId(int id) { return muaHangKiemKe.findPhieuKiemKeTheoId(id); }
}
