package vn.clinicmanagement.desktop.modules.reports.catalog;

import vn.clinicmanagement.application.reports.BaoCaoMau;
import vn.clinicmanagement.infrastructure.persistence.reports.BaoCaoDanhMucRepository;

import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

public final class BaoCaoDanhMucLuuTru {
    private final BaoCaoDanhMucRepository repository;

    public BaoCaoDanhMucLuuTru() {
        this.repository = new BaoCaoDanhMucRepository(
                Path.of(System.getProperty("user.home"), ".clinic-management", "report-catalog.xml"),
                !GraphicsEnvironment.isHeadless() && System.getProperty("surefire.test.class.path") == null);
    }

    public BaoCaoDanhMucLuuTru(Path path) {
        this.repository = new BaoCaoDanhMucRepository(path, false);
    }

    // Tải dữ liệu giao diện
    public List<BaoCaoMau> load() throws IOException {
        return repository.load();
    }

    // Lưu dữ liệu giao diện
    public void save(List<BaoCaoMau> entries) throws IOException {
        repository.save(entries);
    }

    // Xử lý defaults
    public static List<BaoCaoMau> defaults() throws IOException {
        return BaoCaoDanhMucRepository.defaults();
    }
}
