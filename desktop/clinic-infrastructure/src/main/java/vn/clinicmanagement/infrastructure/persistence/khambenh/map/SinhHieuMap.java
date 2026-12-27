package vn.clinicmanagement.infrastructure.persistence.khambenh.map;

import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.examination.SinhHieu;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;

public final class SinhHieuMap {
    private SinhHieuMap() {
    }

    public static SinhHieu map(ResultSet row, LuotKham visit) throws SQLException {
        SinhHieu vitals = new SinhHieu();
        vitals.setId(row.getInt("id"));
        vitals.setMaLuotKham(visit.getId());
        vitals.setLuotKham(visit);
        vitals.setMach(row.getObject("mach", Integer.class));
        vitals.setNhietDo(row.getBigDecimal("nhietDo"));
        vitals.setHuyetApTamThu(row.getObject("huyetApTamThu", Integer.class));
        vitals.setHuyetApTamTruong(row.getObject("huyetApTamTruong", Integer.class));
        vitals.setNhipTho(row.getObject("nhipTho", Integer.class));
        vitals.setCanNang(row.getBigDecimal("canNang"));
        vitals.setChieuCao(row.getBigDecimal("chieuCao"));
        vitals.setBmi(row.getBigDecimal("bmi"));
        vitals.setSpo2(row.getBigDecimal("spo2"));
        vitals.setVersion(row.getLong("version"));
        vitals.setCreatedAt(row.getTimestamp("createdAt").toLocalDateTime());
        vitals.setCreatedBy(row.getObject("createdBy", Integer.class));
        Timestamp updatedAt = row.getTimestamp("updatedAt");
        vitals.setUpdatedAt(updatedAt == null ? null : updatedAt.toLocalDateTime());
        vitals.setUpdatedBy(row.getObject("updatedBy", Integer.class));
        return vitals;
    }
}
