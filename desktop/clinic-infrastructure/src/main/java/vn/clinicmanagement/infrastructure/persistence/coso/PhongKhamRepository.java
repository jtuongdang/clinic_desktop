package vn.clinicmanagement.infrastructure.persistence.coso;



import vn.clinicmanagement.infrastructure.persistence.coso.map.PhongKhamMap;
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
    public boolean isKhoaTrongCoSo(int departmentId, int facilityId) {
        try (var lease = nguonKetNoiThanhVien.acquire(); var statement = lease.connection().prepareStatement(
                "SELECT 1 FROM dbo.Khoa k JOIN dbo.CoSo c ON c.id=k.maCoSo WHERE k.id=? AND k.maCoSo=? AND k.isDeleted=0 AND c.isDeleted=0")) {
            statement.setInt(1, departmentId); statement.setInt(2, facilityId);
            try (var rows = statement.executeQuery()) { return rows.next(); }
        } catch (SQLException ex) { throw new IllegalStateException("Không kiểm tra được khoa trực thuộc.", ex); }
    }

    @Override
    public Optional<PhongKham> findTheoId(int id) {
        return query(PHONG_CHON + " WHERE p.id=? AND p.hoatDong=1 AND p.isDeleted=0 AND k.hoatDong=1 AND k.isDeleted=0 "
                + "AND c.hoatDong=1 AND c.isDeleted=0", ps -> ps.setInt(1, id)).stream().findFirst();
    }

    @Override
    public List<PhongKham> getPhongDangHoatDong() {
        return query(PHONG_CHON + " WHERE p.hoatDong=1 AND p.isDeleted=0 AND k.hoatDong=1 AND k.isDeleted=0 "
                + "AND c.hoatDong=1 AND c.isDeleted=0 ORDER BY c.id, k.id, p.tenPhong", ps -> {});
    }

    public List<PhongKham> getPhongDangHoatDongTaiCoSo(int facilityId) {
        if (facilityId <= 0) return List.of();
        return query(PHONG_CHON + " WHERE p.hoatDong=1 AND p.isDeleted=0 AND k.hoatDong=1 AND k.isDeleted=0 "
                + "AND c.hoatDong=1 AND c.isDeleted=0 AND k.maCoSo=? ORDER BY k.tenKhoa,p.tenPhong,p.id",
                ps -> ps.setInt(1, facilityId));
    }

    @Override
    public List<PhongKham> getPhongDangHoatDongTrongPhamVi(int facilityId, int departmentId) {
        if (facilityId <= 0 || departmentId <= 0) return List.of();
        return query(scopedActiveRoomsSql(), ps -> {
            ps.setInt(1, facilityId);
            ps.setInt(2, departmentId);
        });
    }

    @Override
    public List<PhongKham> getPhongDangHoatDongTheoCoSo(int facilityId) {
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

    private List<PhongKham> query(String sql, JdbcExecutor.SqlBinder binder) {
        return JdbcExecutor.queryList(nguonKetNoiThanhVien, sql, binder, PhongKhamMap::readDongPhongKham,
                "Lỗi truy cập danh mục phòng khám.");
    }

    
}
