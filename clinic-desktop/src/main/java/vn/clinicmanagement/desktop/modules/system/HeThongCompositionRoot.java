package vn.clinicmanagement.desktop.modules.system;

import vn.clinicmanagement.domain.repositories.IHeThongRepository;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.system.HeThongRepository;

/** Lắp ráp repository cho màn hình quản lý hệ thống. */
public final class HeThongCompositionRoot {
    private HeThongCompositionRoot() {}

    public static IHeThongRepository createProduction() {
        var giaoDich = new JdbcGiaoDichQuanLy();
        var nhaCungCap = new JdbcConnectionProvider(giaoDich);
        return new HeThongRepository(nhaCungCap);
    }

    /** Giữ cách khởi tạo mặc định hiện tại: dùng repository bộ nhớ nếu không dựng được JDBC. */
    public static IHeThongRepository createDefault() {
        try {
            return createProduction();
        } catch (Throwable ignored) {
            return new HeThongBoNhoRepository();
        }
    }
}
