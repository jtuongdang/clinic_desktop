package vn.clinicmanagement.infrastructure.persistence.coso.map;

import vn.clinicmanagement.domain.facility.CoSo;
import vn.clinicmanagement.domain.facility.Khoa;
import vn.clinicmanagement.domain.facility.PhongKham;
import vn.clinicmanagement.domain.repositories.IPhongKhamRepository;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.jdbc.JdbcExecutor;
import vn.clinicmanagement.infrastructure.persistence.jdbc.ResultSetReader;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import vn.clinicmanagement.infrastructure.persistence.coso.*;

public final class PhongKhamMap {
    private PhongKhamMap() {}

    public static PhongKham readDongPhongKham(ResultSet rs) throws SQLException {
            PhongKham phong = new PhongKham();
            phong.setId(rs.getInt("roomId"));
            phong.setMaKhoa(rs.getInt("maKhoa"));
            phong.setTenPhong(rs.getString("roomName"));
            phong.setViTri(rs.getString("viTri"));
            phong.setHoatDong(rs.getBoolean("roomActive"));
            phong.setVersion(rs.getLong("roomVersion"));
            phong.setCreatedAt(ResultSetReader.localDateTime(rs, "roomCreatedAt"));
            phong.setCreatedBy((Integer) rs.getObject("roomCreatedBy"));
            phong.setUpdatedAt(ResultSetReader.localDateTime(rs, "roomUpdatedAt"));
            phong.setUpdatedBy((Integer) rs.getObject("roomUpdatedBy"));
            phong.setDeleted(rs.getBoolean("roomDeleted"));
            phong.setDeletedAt(ResultSetReader.localDateTime(rs, "roomDeletedAt"));
            phong.setDeletedBy((Integer) rs.getObject("roomDeletedBy"));
    
            Khoa khoa2 = new Khoa();
            khoa2.setId(rs.getInt("khoaId"));
            khoa2.setMaCoSo(rs.getInt("maCoSo"));
            khoa2.setTenKhoa(rs.getString("tenKhoa"));
            khoa2.setMoTa(rs.getString("khoaMoTa"));
            khoa2.setHoatDong(rs.getBoolean("khoaActive"));
            khoa2.setVersion(rs.getLong("khoaVersion"));
            khoa2.setDeleted(rs.getBoolean("khoaDeleted"));
    
            CoSo coSo = new CoSo();
            coSo.setId(rs.getInt("coSoId"));
            coSo.setTenCoSo(rs.getString("tenCoSo"));
            coSo.setDiaChi(rs.getString("coSoDiaChi"));
            coSo.setHoatDong(rs.getBoolean("coSoActive"));
            khoa2.setCoSo(coSo);
            phong.setKhoa(khoa2);
            return phong;
        }
}
