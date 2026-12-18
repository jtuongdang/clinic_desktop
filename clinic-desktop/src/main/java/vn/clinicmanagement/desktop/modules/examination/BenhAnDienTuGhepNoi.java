package vn.clinicmanagement.desktop.modules.examination;

import vn.clinicmanagement.application.authorization.ports.HoatDongPhienConnection;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.examination.lock.KhoaEMRHandler;
import vn.clinicmanagement.application.reports.emr.DocBenhAnDienTuHandler;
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
            var phien = NguoiDungPhien.getInstance();
            synchronized (phien) {
                var hanDung = phien.getAbsoluteExpiresAt();
                return hanDung != null && Instant.now().isBefore(hanDung)
                        ? KhamBenhPhienNguCanh.findActiveSession(id) : Optional.empty();
            }
        });
    }

    // Tạo mới thành phần
    public static DocBenhAnDienTuHandler create(HoatDongPhienConnection sessions) {
        var quanLyGiaoDich = new JdbcGiaoDichQuanLy();
        var nguonKetNoi = new JdbcConnectionProvider(quanLyGiaoDich);
        var kiemToan = new JdbcKiemToanRepository(nguonKetNoi, SqlConnection::getConnection);
        var khoaEmr = new KhoaEMRHandler(new LuotKhamRepository(nguonKetNoi), quanLyGiaoDich, kiemToan);
        return new DocBenhAnDienTuHandler(PhieuInLamSangRepository::loadScopedMedicalRecord,
                new PhanQuyenDichVu(sessions, new NhanVienRepository(nguonKetNoi),
                        new HeThongRepository(nguonKetNoi)),
                kiemToan, khoaEmr::handle);
    }
}
