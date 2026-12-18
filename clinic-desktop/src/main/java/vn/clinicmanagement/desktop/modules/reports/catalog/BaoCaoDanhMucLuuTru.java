package vn.clinicmanagement.desktop.modules.reports.catalog;

import vn.clinicmanagement.application.reports.print.BaoCaoMau;
import vn.clinicmanagement.infrastructure.persistence.reports.BaoCaoDanhMucRepository;

import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

public final class BaoCaoDanhMucLuuTru {
    private final BaoCaoDanhMucRepository khoLuuTruThanhVien;

    public BaoCaoDanhMucLuuTru() {
        this.khoLuuTruThanhVien = new BaoCaoDanhMucRepository(
                Path.of(System.getProperty("user.home"), ".clinic-management", "report-catalog.xml"),
                !GraphicsEnvironment.isHeadless() && System.getProperty("surefire.test.class.path") == null);
    }

    public BaoCaoDanhMucLuuTru(Path path) {
        this.khoLuuTruThanhVien = new BaoCaoDanhMucRepository(path, false);
    }

    // Tải dữ liệu giao diện
    public List<BaoCaoMau> load() throws IOException {
        return khoLuuTruThanhVien.load();
    }

    // Lưu dữ liệu giao diện
    public void save(List<BaoCaoMau> entries) throws IOException {
        khoLuuTruThanhVien.save(entries);
    }

    // Xử lý defaults
    public static List<BaoCaoMau> defaults() throws IOException {
        return BaoCaoDanhMucRepository.defaults();
    }
}
