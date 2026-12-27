package vn.clinicmanagement.infrastructure.persistence.khambenh.map;

import vn.clinicmanagement.domain.examination.ChanDoan;

import java.sql.ResultSet;
import java.sql.SQLException;

public final class ChanDoanMap {
    private ChanDoanMap() {
    }

    public static ChanDoan map(ResultSet row, int visitId) throws SQLException {
        ChanDoan diagnosis = new ChanDoan();
        diagnosis.setId(row.getInt("id"));
        diagnosis.setMaLuotKham(visitId);
        diagnosis.setMaICD((Integer) row.getObject("maICD"));
        diagnosis.setChanDoanText(row.getString("chanDoanText"));
        diagnosis.setLaChinh(row.getBoolean("laChinh"));
        diagnosis.setLoaiChanDoan(row.getString("loaiChanDoan"));
        return diagnosis;
    }
}
