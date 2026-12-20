package vn.clinicmanagement.infrastructure.persistence.hethong;

import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.domain.common.enums.PhamViDuLieu;
import vn.clinicmanagement.domain.repositories.IHeThongRepository;
import vn.clinicmanagement.domain.system.MaTranPhanQuyen;
import vn.clinicmanagement.domain.system.ThamSoHeThong;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.jdbc.JdbcExecutor;
import vn.clinicmanagement.infrastructure.persistence.jdbc.PreparedStatementParameters;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class HeThongRepository implements IHeThongRepository {
    private final JdbcConnectionProvider nguonKetNoiThanhVien;

    public HeThongRepository(JdbcConnectionProvider connections) {
        this.nguonKetNoiThanhVien = connections;
    }

    @Override
    public List<MaTranPhanQuyen> getMaTranQuyenTheoVaiTro(int roleId) {
        String sql = "SELECT id, maVaiTro, phanHe, hanhDong, phamViDuLieu, duocPhep, "
                + "version, createdAt, createdBy, updatedAt, updatedBy, isDeleted, deletedAt, deletedBy "
                + "FROM MaTranPhanQuyen WHERE maVaiTro=? AND isDeleted=0";
        try (JdbcConnectionProvider.Lease phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement cauLenh = phienMuonKetNoi.connection().prepareStatement(sql)) {
            cauLenh.setInt(1, roleId);
            try (ResultSet ketQuaTruyVan = cauLenh.executeQuery()) {
                List<MaTranPhanQuyen> maTran = new ArrayList<>();
                while (ketQuaTruyVan.next()) {
                    MaTranPhanQuyen quyen = new MaTranPhanQuyen();
                    quyen.setId(ketQuaTruyVan.getInt("id"));
                    quyen.setMaVaiTro(ketQuaTruyVan.getInt("maVaiTro"));
                    quyen.setPhanHe(ketQuaTruyVan.getString("phanHe"));
                    quyen.setHanhDong(HanhDongQuyen.tuMa(ketQuaTruyVan.getString("hanhDong")));
                    quyen.setPhamViDuLieu(PhamViDuLieu.valueOf(ketQuaTruyVan.getString("phamViDuLieu")));
                    quyen.setDuocPhep(ketQuaTruyVan.getBoolean("duocPhep"));
                    quyen.setVersion(ketQuaTruyVan.getLong("version"));
                    quyen.setCreatedAt(localDateTime(ketQuaTruyVan, "createdAt"));
                    quyen.setCreatedBy((Integer) ketQuaTruyVan.getObject("createdBy"));
                    quyen.setUpdatedAt(localDateTime(ketQuaTruyVan, "updatedAt"));
                    quyen.setUpdatedBy((Integer) ketQuaTruyVan.getObject("updatedBy"));
                    quyen.setDeleted(ketQuaTruyVan.getBoolean("isDeleted"));
                    quyen.setDeletedAt(localDateTime(ketQuaTruyVan, "deletedAt"));
                    quyen.setDeletedBy((Integer) ketQuaTruyVan.getObject("deletedBy"));
                    maTran.add(quyen);
                }
                return maTran;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Lỗi truy cập ma trận phân quyền hệ thống.", ex);
        }
    }

    private static LocalDateTime localDateTime(ResultSet resultSet, String column) throws SQLException {
        Timestamp giaTri2 = resultSet.getTimestamp(column);
        return giaTri2 == null ? null : giaTri2.toLocalDateTime();
    }

    @Override
    public Optional<String> getGiaTriThamSoHeThong(String key) {
        String sql = "SELECT giaTri FROM ThamSoHeThong WHERE maThamSo=? AND isDeleted=0";
        try (JdbcConnectionProvider.Lease phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement cauLenh = phienMuonKetNoi.connection().prepareStatement(sql)) {
            cauLenh.setString(1, key);
            try (ResultSet ketQuaTruyVan = cauLenh.executeQuery()) {
                return ketQuaTruyVan.next() ? Optional.ofNullable(ketQuaTruyVan.getString("giaTri")) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Lỗi truy cập tham số hệ thống.", ex);
        }
    }

    @Override
    public List<ThamSoHeThong> getTatCaThamSoHeThong() {
        String sql = "SELECT id, maThamSo, tenThamSo, giaTri, moTa, version, createdAt, updatedAt "
                + "FROM ThamSoHeThong WHERE isDeleted=0 ORDER BY maThamSo";
        try (JdbcConnectionProvider.Lease phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement cauLenh = phienMuonKetNoi.connection().prepareStatement(sql);
             ResultSet ketQuaTruyVan = cauLenh.executeQuery()) {
            List<ThamSoHeThong> danhSach = new ArrayList<>();
            while (ketQuaTruyVan.next()) {
                ThamSoHeThong phanTu = new ThamSoHeThong();
                phanTu.setId(ketQuaTruyVan.getInt("id"));
                phanTu.setMaThamSo(ketQuaTruyVan.getString("maThamSo"));
                phanTu.setTenThamSo(ketQuaTruyVan.getString("tenThamSo"));
                phanTu.setGiaTri(ketQuaTruyVan.getString("giaTri"));
                phanTu.setMoTa(ketQuaTruyVan.getString("moTa"));
                phanTu.setVersion(ketQuaTruyVan.getLong("version"));
                phanTu.setCreatedAt(localDateTime(ketQuaTruyVan, "createdAt"));
                phanTu.setUpdatedAt(localDateTime(ketQuaTruyVan, "updatedAt"));
                danhSach.add(phanTu);
            }
            return danhSach;
        } catch (SQLException ex) {
            throw new IllegalStateException("Lỗi truy cập danh sách tham số hệ thống.", ex);
        }
    }

    @Override
    public void updateThamSoHeThong(String key, String value, Integer updatedBy) {
        String sql = "UPDATE ThamSoHeThong SET giaTri=?, updatedAt=GETDATE(), updatedBy=? WHERE maThamSo=? AND isDeleted=0";
        JdbcExecutor.executeUpdate(nguonKetNoiThanhVien, sql, statement -> {
            statement.setString(1, value);
            PreparedStatementParameters.setNullableInt(statement, 2, updatedBy);
            statement.setString(3, key);
        }, "Lỗi cập nhật tham số hệ thống.");
    }

    @Override
    public Optional<String> getTenCoSo(int facilityId) {
        if (facilityId <= 0) return Optional.empty();
        String sql = "SELECT tenCoSo FROM dbo.CoSo WHERE id=? AND isDeleted=0 AND hoatDong=1";
        return JdbcExecutor.queryOne(nguonKetNoiThanhVien, sql, statement -> statement.setInt(1, facilityId),
                resultSet -> resultSet.getString("tenCoSo"), "Lỗi truy cập tên cơ sở.");
    }

    @Override
    public void updateTenCoSo(int facilityId, String name, Integer updatedBy) {
        if (facilityId <= 0) throw new IllegalArgumentException("Mã cơ sở phải lớn hơn 0.");
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Tên cơ sở không được để trống.");
        String sql = "UPDATE dbo.CoSo SET tenCoSo=?, updatedAt=SYSDATETIME(), updatedBy=?, version=version+1 "
                + "WHERE id=? AND isDeleted=0 AND hoatDong=1";
        int updated = JdbcExecutor.executeUpdate(nguonKetNoiThanhVien, sql, statement -> {
            statement.setString(1, name.trim());
            PreparedStatementParameters.setNullableInt(statement, 2, updatedBy);
            statement.setInt(3, facilityId);
        }, "Lỗi cập nhật tên cơ sở.");
        if (updated != 1) throw new IllegalStateException("Cơ sở không tồn tại hoặc không còn hoạt động.");
    }
}
