package vn.clinicmanagement.application.reports.interfaces;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import vn.clinicmanagement.application.reports.print.BaoCaoMau;

public interface IBaoCaoXemTruocRepository {
    Bang getDuLieuXemTruoc(BaoCaoMau mauBaoCao, LocalDate tuNgay, LocalDate denNgay) throws SQLException;

    default Bang getDuLieuXemTruoc(BaoCaoMau report, LocalDate from, LocalDate to, int facility, int department) throws SQLException {
        throw new UnsupportedOperationException("Chưa hỗ trợ báo cáo theo phạm vi.");
    }

    public record Bang(String[] columns, List<Object[]> rows) {}
}
