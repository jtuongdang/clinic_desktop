package vn.clinicmanagement.infrastructure.persistence.inventory;

import vn.clinicmanagement.domain.inventory.*;
import vn.clinicmanagement.domain.repositories.IKhoRepository;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Facade JDBC cho danh mục thuốc/vật tư, kho/lô tồn và chứng từ nhập/xuất kho. */
public final class KhoRepository implements IKhoRepository {
    private final JdbcConnectionProvider nguonKetNoiThanhVien;
    private final TonKhoLoJdbc tonKho;
    private final MatHangKhoJdbc matHang;
    private final PhieuKhoChungTuJdbc chungTu;

    public KhoRepository(JdbcConnectionProvider connections) {
        this.nguonKetNoiThanhVien = Objects.requireNonNull(connections, "connections");
        this.tonKho = new TonKhoLoJdbc(this.nguonKetNoiThanhVien, () -> {});
        this.matHang = new MatHangKhoJdbc(this.nguonKetNoiThanhVien, this.tonKho, () -> {});
        this.chungTu = new PhieuKhoChungTuJdbc(this.nguonKetNoiThanhVien, () -> {});
    }

    @Override public Optional<MatHang> getItemById(int id) { return matHang.getItemById(id); }
    @Override public Optional<MatHang> getItemByCode(String code) { return matHang.getItemByCode(code); }
    @Override public MatHang saveItem(MatHang item) { return matHang.saveItem(item); }
    @Override public List<MatHang> searchItems(String keyword, Boolean hoatDong) { return matHang.searchItems(keyword, hoatDong); }

    @Override public Optional<Kho> getKhoById(int id) { return tonKho.getKhoById(id); }
    @Override public List<TonKho> getAvailableBatches(int maKho, int maItem) { return tonKho.getAvailableBatches(maKho, maItem); }
    @Override public List<TonKho> getBatchesByKho(int maKho) { return tonKho.getBatchesByKho(maKho); }
    @Override public Optional<TonKho> getBatchById(int id) { return tonKho.getBatchById(id); }
    @Override public TonKho saveTonKho(TonKho tk) { return tonKho.saveTonKho(tk); }

    @Override public PhieuNhapKho savePhieuNhapKho(PhieuNhapKho p) { return chungTu.savePhieuNhapKho(p); }
    @Override public Optional<PhieuNhapKho> getPhieuNhapKhoById(int id) { return chungTu.getPhieuNhapKhoById(id); }
    @Override public PhieuXuatKho savePhieuXuatKho(PhieuXuatKho p) { return chungTu.savePhieuXuatKho(p); }
    @Override public Optional<PhieuXuatKho> getPhieuXuatKhoById(int id) { return chungTu.getPhieuXuatKhoById(id); }

    @Override public DonDatHang savePurchaseOrder(DonDatHang d) { return d; }
    @Override public Optional<DonDatHang> getPurchaseOrderById(int id) { return Optional.empty(); }
    @Override public KiemKe saveStocktake(KiemKe k) { return k; }
    @Override public Optional<KiemKe> getStocktakeById(int id) { return Optional.empty(); }
}
