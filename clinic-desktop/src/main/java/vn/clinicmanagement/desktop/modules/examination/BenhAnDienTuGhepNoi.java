package vn.clinicmanagement.desktop.modules.examination;

import vn.clinicmanagement.application.authorization.HoatDongPhienConnection;
import vn.clinicmanagement.application.authorization.PhanQuyenDichVu;
import vn.clinicmanagement.application.examination.lock.KhoaEMRHandler;
import vn.clinicmanagement.application.reports.DocBenhAnDienTuHandler;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.infrastructure.persistence.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.examination.LuotKhamRepository;
import vn.clinicmanagement.infrastructure.persistence.identity.NhanVienRepository;
import vn.clinicmanagement.infrastructure.persistence.reports.PhieuInLamSangRepository;
import vn.clinicmanagement.infrastructure.persistence.system.HeThongRepository;
import vn.clinicmanagement.infrastructure.persistence.system.JdbcKiemToanRepository;

import java.time.Instant;
import java.util.Optional;

public final class BenhAnDienTuGhepNoi {
    private BenhAnDienTuGhepNoi() {}

    // Tạo hiện tại
    public static DocBenhAnDienTuHandler createCurrent() {
        return create(id -> {
            var session = NguoiDungPhien.getInstance();
            synchronized (session) {
                var expiresAt = session.getAbsoluteExpiresAt();
                return expiresAt != null && Instant.now().isBefore(expiresAt)
                        ? KhamBenhPhienNguCanh.findActiveSession(id) : Optional.empty();
            }
        });
    }

    // Tạo mới thành phần
    public static DocBenhAnDienTuHandler create(HoatDongPhienConnection sessions) {
        var transactions = new JdbcGiaoDichQuanLy();
        var connections = new JdbcConnectionProvider(transactions);
        var audit = new JdbcKiemToanRepository(connections, SqlConnection::getConnection);
        var lockEmr = new KhoaEMRHandler(new LuotKhamRepository(connections), transactions, audit);
        return new DocBenhAnDienTuHandler(PhieuInLamSangRepository::loadScopedMedicalRecord,
                new PhanQuyenDichVu(sessions, new NhanVienRepository(connections),
                        new HeThongRepository(connections)),
                audit, lockEmr::handle);
    }
}
