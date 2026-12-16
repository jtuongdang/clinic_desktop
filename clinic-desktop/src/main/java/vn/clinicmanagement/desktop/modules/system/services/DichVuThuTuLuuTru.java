package vn.clinicmanagement.desktop.modules.system.services;

import vn.clinicmanagement.infrastructure.persistence.service.DichVuThuTuRepository;

import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class DichVuThuTuLuuTru {
    private final DichVuThuTuRepository repository;

    public DichVuThuTuLuuTru() {
        this.repository = new DichVuThuTuRepository(
                Path.of(System.getProperty("user.home"), ".clinic-management", "service-order.xml"),
                !GraphicsEnvironment.isHeadless() && System.getProperty("surefire.test.class.path") == null);
    }

    public DichVuThuTuLuuTru(Path path) {
        this.repository = new DichVuThuTuRepository(path, false);
    }

    // Áp dụng
    public List<DichVuHang> apply(List<DichVuHang> items) throws IOException {
        var order = repository.load();
        if (order.isEmpty()) return List.copyOf(items);
        var sorted = new ArrayList<>(items);
        sorted.sort(Comparator.comparingInt(item -> order.getOrDefault(item.id(), Integer.MAX_VALUE)));
        return sorted;
    }

    // Lưu dữ liệu giao diện
    public void save(List<DichVuHang> items) throws IOException {
        repository.save(items.stream().map(DichVuHang::id).toList());
    }
}
