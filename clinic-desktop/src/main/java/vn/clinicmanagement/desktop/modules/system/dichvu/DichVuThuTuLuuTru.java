package vn.clinicmanagement.desktop.modules.system.dichvu;


import vn.clinicmanagement.infrastructure.persistence.service.DichVuThuTuRepository;

import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class DichVuThuTuLuuTru {
    private final DichVuThuTuRepository khoLuuTruThanhVien;

    public DichVuThuTuLuuTru() {
        this.khoLuuTruThanhVien = new DichVuThuTuRepository(
                Path.of(System.getProperty("user.home"), ".clinic-management", "service-order.xml"),
                !GraphicsEnvironment.isHeadless() && System.getProperty("surefire.test.class.path") == null);
    }

    public DichVuThuTuLuuTru(Path path) {
        this.khoLuuTruThanhVien = new DichVuThuTuRepository(path, false);
    }

    // Áp dụng
    public List<DichVuHang> apply(List<DichVuHang> items) throws IOException {
        var chiDinh = khoLuuTruThanhVien.load();
        if (chiDinh.isEmpty()) return List.copyOf(items);
        var daSapXep = new ArrayList<>(items);
        daSapXep.sort(Comparator.comparingInt(item -> chiDinh.getOrDefault(item.id(), Integer.MAX_VALUE)));
        return daSapXep;
    }

    // Lưu dữ liệu giao diện
    public void save(List<DichVuHang> items) throws IOException {
        khoLuuTruThanhVien.save(items.stream().map(DichVuHang::id).toList());
    }
}
