package vn.clinicmanagement.infrastructure.persistence.facility;

import vn.clinicmanagement.domain.facility.CoSo;
import vn.clinicmanagement.domain.facility.Khoa;
import vn.clinicmanagement.domain.facility.PhongKham;
import vn.clinicmanagement.domain.repositories.IPhongKhamRepository;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.support.JdbcTemplateHoTro;
import vn.clinicmanagement.infrastructure.persistence.support.ResultSetDocHoTro;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Đọc các phòng khám đang hoạt động cùng khoa và cơ sở để phục vụ đăng ký tiếp đón. */
public final class PhongKhamRepository implements IPhongKhamRepository {
    private static final String PHONG_CHON = "SELECT p.id roomId, p.maKhoa, p.tenPhong roomName, p.viTri, p.hoatDong roomActive, "
            + "p.version roomVersion, p.createdAt roomCreatedAt, p.createdBy roomCreatedBy, p.updatedAt roomUpdatedAt, "
            + "p.updatedBy roomUpdatedBy, p.isDeleted roomDeleted, p.deletedAt roomDeletedAt, p.deletedBy roomDeletedBy, "
            + "k.id khoaId, k.maCoSo, k.tenKhoa, k.moTa khoaMoTa, k.hoatDong khoaActive, k.version khoaVersion, "
            + "k.isDeleted khoaDeleted, c.id coSoId, c.tenCoSo, c.diaChi coSoDiaChi, c.hoatDong coSoActive "
            + "FROM PhongKham p INNER JOIN Khoa k ON k.id=p.maKhoa "
            + "INNER JOIN CoSo c ON c.id=k.maCoSo";

    private final JdbcConnectionProvider nguonKetNoiThanhVien;

    public PhongKhamRepository(JdbcConnectionProvider connections) { this.nguonKetNoiThanhVien = connections; }

    @Override
    public Optional<PhongKham> getById(int id) {
        return query(PHONG_CHON + " WHERE p.id=? AND p.hoatDong=1 AND p.isDeleted=0 AND k.hoatDong=1 AND k.isDeleted=0 "
                + "AND c.hoatDong=1 AND c.isDeleted=0", ps -> ps.setInt(1, id)).stream().findFirst();
    }

    @Override
    public List<PhongKham> getActiveRooms() {
        return query(PHONG_CHON + " WHERE p.hoatDong=1 AND p.isDeleted=0 AND k.hoatDong=1 AND k.isDeleted=0 "
                + "AND c.hoatDong=1 AND c.isDeleted=0 ORDER BY c.id, k.id, p.tenPhong", ps -> {});
    }

    public List<PhongKham> getActiveRoomsInFacility(int facilityId) {
        if (facilityId <= 0) return List.of();
        return query(PHONG_CHON + " WHERE p.hoatDong=1 AND p.isDeleted=0 AND k.hoatDong=1 AND k.isDeleted=0 "
                + "AND c.hoatDong=1 AND c.isDeleted=0 AND k.maCoSo=? ORDER BY k.tenKhoa,p.tenPhong,p.id",
                ps -> ps.setInt(1, facilityId));
    }

    @Override
    public List<PhongKham> getActiveRoomsInScope(int facilityId, int departmentId) {
        if (facilityId <= 0 || departmentId <= 0) return List.of();
        return query(scopedActiveRoomsSql(), ps -> {
            ps.setInt(1, facilityId);
            ps.setInt(2, departmentId);
        });
    }

    @Override
    public List<PhongKham> getActiveRoomsByFacility(int facilityId) {
        if (facilityId <= 0) return List.of();
        String sql = PHONG_CHON + " WHERE p.hoatDong=1 AND p.isDeleted=0 AND k.hoatDong=1 AND k.isDeleted=0 "
                + "AND c.hoatDong=1 AND c.isDeleted=0 AND k.maCoSo=? "
                + "ORDER BY k.tenKhoa, p.tenPhong";
        return query(sql, ps -> ps.setInt(1, facilityId));
    }

    static String scopedActiveRoomsSql() {
        return PHONG_CHON + " WHERE p.hoatDong=1 AND p.isDeleted=0 AND k.hoatDong=1 AND k.isDeleted=0 "
                + "AND c.hoatDong=1 AND c.isDeleted=0 AND k.maCoSo=? AND k.id=? "
                + "ORDER BY p.tenPhong";
    }

    private List<PhongKham> query(String sql, JdbcTemplateHoTro.SqlBinder binder) {
        return JdbcTemplateHoTro.queryList(nguonKetNoiThanhVien, sql, binder, PhongKhamRepository::mapRoom,
                "Lỗi truy cập danh mục phòng khám.");
    }

    private static PhongKham mapRoom(ResultSet rs) throws SQLException {
        PhongKham phong = new PhongKham();
        phong.setId(rs.getInt("roomId"));
        phong.setMaKhoa(rs.getInt("maKhoa"));
        phong.setTenPhong(rs.getString("roomName"));
        phong.setViTri(rs.getString("viTri"));
        phong.setHoatDong(rs.getBoolean("roomActive"));
        phong.setVersion(rs.getLong("roomVersion"));
        phong.setCreatedAt(ResultSetDocHoTro.localDateTime(rs, "roomCreatedAt"));
        phong.setCreatedBy((Integer) rs.getObject("roomCreatedBy"));
        phong.setUpdatedAt(ResultSetDocHoTro.localDateTime(rs, "roomUpdatedAt"));
        phong.setUpdatedBy((Integer) rs.getObject("roomUpdatedBy"));
        phong.setDeleted(rs.getBoolean("roomDeleted"));
        phong.setDeletedAt(ResultSetDocHoTro.localDateTime(rs, "roomDeletedAt"));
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
