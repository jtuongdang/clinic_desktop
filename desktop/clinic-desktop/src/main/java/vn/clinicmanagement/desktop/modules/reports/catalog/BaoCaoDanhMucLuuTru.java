package vn.clinicmanagement.desktop.modules.reports.catalog;

import vn.clinicmanagement.infrastructure.handlers.UngDungHandlerFactory;
import vn.clinicmanagement.application.reports.print.BaoCaoMau;
import vn.clinicmanagement.infrastructure.persistence.baocao.BaoCaoDanhMucRepository;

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
        return UngDungHandlerFactory.createBaoCaoDanhMucHandler(khoLuuTruThanhVien).getDanhMucBaoCao();
    }

    // Lưu dữ liệu giao diện
    public void save(List<BaoCaoMau> entries) throws IOException {
        UngDungHandlerFactory.createBaoCaoDanhMucHandler(khoLuuTruThanhVien).saveDanhMucBaoCao(entries);
    }

    // Xử lý defaults
    public static List<BaoCaoMau> defaults() throws IOException {
        return UngDungHandlerFactory.createBaoCaoDanhMucHandler(new BaoCaoDanhMucRepository(null, false)).getDanhMucBaoCaoMacDinh();
    }
}
