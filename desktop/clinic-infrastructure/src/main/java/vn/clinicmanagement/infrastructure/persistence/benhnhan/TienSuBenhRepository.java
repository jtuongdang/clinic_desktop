package vn.clinicmanagement.infrastructure.persistence.benhnhan;

import vn.clinicmanagement.infrastructure.persistence.benhnhan.map.TienSuBenhMap;

import vn.clinicmanagement.domain.common.enums.LoaiTienSu;
import vn.clinicmanagement.domain.patient.TienSuBenh;
import vn.clinicmanagement.domain.repositories.ITienSuBenhRepository;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/** Adapter đọc JDBC cho các nhóm tiền sử đã duyệt trong đúng phạm vi cơ sở/khoa. */
public final class TienSuBenhRepository implements ITienSuBenhRepository {
    private static final String SQL_LICH_SU = "SELECT id, maBenhNhan, loaiTienSu, moTa, maCoSo, maKhoa, "
            + "version, createdAt, createdBy, updatedAt, updatedBy, isDeleted, deletedAt, deletedBy "
            + "FROM TienSuBenh WHERE maBenhNhan=? AND maCoSo=? AND maKhoa=? "
            + "AND maCoSo IS NOT NULL AND maKhoa IS NOT NULL AND isDeleted=0 "
            + "AND loaiTienSu IN ('BENH_NEN', 'DI_UNG', 'PHAU_THUAT') ORDER BY id";
    private static final String SQL_HOAT_DONG_THEO_ID = SQL_LICH_SU.substring(0, SQL_LICH_SU.indexOf(" ORDER BY id"))
            .replace("WHERE maBenhNhan=? AND maCoSo=? AND maKhoa=?", "WHERE id=? AND maBenhNhan=? AND maCoSo=? AND maKhoa=?");

    private final JdbcConnectionProvider nguonKetNoiThanhVien;

    public TienSuBenhRepository(JdbcConnectionProvider connections) {
        this.nguonKetNoiThanhVien = Objects.requireNonNull(connections, "connections");
    }

    @Override
    public List<TienSuBenh> getTienSuTheoBenhNhanDuocPhanCong(int patientId, int facilityId, int doctorId) {
        if (patientId <= 0 || facilityId <= 0 || doctorId <= 0) return List.of();
        String sql = SQL_LICH_SU.replace("AND maKhoa=? ", " ")
                .replace(" ORDER BY id", " AND EXISTS (SELECT 1 FROM dbo.LuotKham v WHERE v.maBenhNhan=TienSuBenh.maBenhNhan "
                        + "AND v.maCoSo=TienSuBenh.maCoSo AND v.maBacSi=? AND v.isDeleted=0) ORDER BY id");
        try (var lease = nguonKetNoiThanhVien.acquire(); var ps = lease.connection().prepareStatement(sql)) {
            ps.setInt(1, patientId); ps.setInt(2, facilityId); ps.setInt(3, doctorId);
            try (var rows = ps.executeQuery()) {
                var result = new ArrayList<TienSuBenh>();
                while (rows.next()) result.add(TienSuBenhMap.readDongTienSuBenh(rows));
                return List.copyOf(result);
            }
        } catch (SQLException ex) { throw new IllegalStateException("Không thể đọc tiền sử được phân công.", ex); }
    }
    @Override
    public List<TienSuBenh> getTienSuTheoBenhNhanTrongPhamVi(int patientId, int facilityId, int departmentId) {
        if (patientId <= 0 || facilityId <= 0 || departmentId < 0) {
            throw new IllegalArgumentException("Patient, facility, and department IDs must be positive.");
        }
        try (JdbcConnectionProvider.Lease phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement cauLenh = phienMuonKetNoi.connection().prepareStatement(departmentId == 0 ? SQL_LICH_SU.replace("AND maKhoa=? ", "") : SQL_LICH_SU)) {
            cauLenh.setInt(1, patientId);
            cauLenh.setInt(2, facilityId);
            if (departmentId != 0) cauLenh.setInt(3, departmentId);
            try (ResultSet ketQua = cauLenh.executeQuery()) {
                List<TienSuBenh> cacLichSu = new ArrayList<>();
                while (ketQua.next()) cacLichSu.add(TienSuBenhMap.readDongTienSuBenh(ketQua));
                return List.copyOf(cacLichSu);
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể truy vấn tiền sử bệnh.", exception);
        }
    }

    @Override
    public java.util.Optional<TienSuBenh> findTienSuHieuLucTheoIdTrongPhamVi(
            int historyId, int patientId, int facilityId, int departmentId) {
        if (historyId <= 0 || patientId <= 0 || facilityId <= 0 || departmentId < 0) {
            throw new IllegalArgumentException("History, patient, facility, and department IDs must be positive.");
        }
        try (JdbcConnectionProvider.Lease phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement cauLenh = phienMuonKetNoi.connection().prepareStatement(departmentId == 0 ? SQL_HOAT_DONG_THEO_ID.replace("AND maKhoa=? ", "") : SQL_HOAT_DONG_THEO_ID)) {
            cauLenh.setInt(1, historyId);
            cauLenh.setInt(2, patientId);
            cauLenh.setInt(3, facilityId);
            if (departmentId != 0) cauLenh.setInt(4, departmentId);
            try (ResultSet ketQua = cauLenh.executeQuery()) {
                return ketQua.next() ? java.util.Optional.of(TienSuBenhMap.readDongTienSuBenh(ketQua)) : java.util.Optional.empty();
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể truy vấn tiền sử bệnh.", exception);
        }
    }

    @Override
    public TienSuBenh them(TienSuBenh history) {
        checkDuLieuTienSuDeLuu(history);
        String sql = "SET NOCOUNT ON; DECLARE @GeneratedKeys TABLE (id INT); "
                + "INSERT INTO TienSuBenh (maBenhNhan, loaiTienSu, moTa, maCoSo, maKhoa, createdAt, createdBy) "
                + "OUTPUT INSERTED.id INTO @GeneratedKeys (id) "
                + "VALUES (?, ?, ?, ?, ?, SYSUTCDATETIME(), ?); SELECT id FROM @GeneratedKeys;";
        try (JdbcConnectionProvider.Lease phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement cauLenh = phienMuonKetNoi.connection().prepareStatement(sql)) {
            cauLenh.setInt(1, history.getMaBenhNhan());
            cauLenh.setString(2, history.getLoaiTienSu().name());
            cauLenh.setString(3, history.getMoTa().trim());
            cauLenh.setInt(4, history.getMaCoSo());
            cauLenh.setInt(5, history.getMaKhoa());
            cauLenh.setInt(6, history.getCreatedBy());
            boolean coKetQuaTruyVan = cauLenh.execute();
            while (!coKetQuaTruyVan && cauLenh.getUpdateCount() != -1) {
                coKetQuaTruyVan = cauLenh.getMoreResults();
            }
            if (!coKetQuaTruyVan) throw new SQLException("History insert returned no identity result set.");
            try (ResultSet cacKhoa = cauLenh.getResultSet()) {
                if (!cacKhoa.next()) throw new SQLException("History insert returned no identity.");
                history.setId(cacKhoa.getInt(1));
                history.setVersion(0L);
                return history;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể lưu tiền sử bệnh.", exception);
        }
    }

    @Override
    public boolean capNhat(TienSuBenh history, long expectedVersion) {
        if (history == null || history.getMaBenhNhan() <= 0 || !loaiTienSuHopLe(history.getLoaiTienSu())
                || history.getMoTa() == null || history.getMoTa().isBlank() || history.getMoTa().length() > 1000
                || history.getMaCoSo() == null || history.getMaKhoa() == null
                || history.getMaCoSo() <= 0 || history.getMaKhoa() <= 0 || history.getUpdatedBy() == null
                || history.getUpdatedBy() <= 0) {
            throw new IllegalArgumentException("History row is not valid for persistence.");
        }
        if (history.getId() == null || history.getId() <= 0 || expectedVersion < 0) {
            throw new IllegalArgumentException("History ID and version must be valid.");
        }
        String sql = "UPDATE TienSuBenh SET loaiTienSu=?, moTa=?, updatedAt=SYSUTCDATETIME(), updatedBy=?, "
                + "version=version+1 WHERE id=? AND maBenhNhan=? AND maCoSo=? AND maKhoa=? "
                + "AND maCoSo IS NOT NULL AND maKhoa IS NOT NULL AND isDeleted=0 AND version=?";
        try (JdbcConnectionProvider.Lease phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement cauLenh = phienMuonKetNoi.connection().prepareStatement(sql)) {
            cauLenh.setString(1, history.getLoaiTienSu().name());
            cauLenh.setString(2, history.getMoTa().trim());
            cauLenh.setInt(3, history.getUpdatedBy());
            cauLenh.setInt(4, history.getId());
            cauLenh.setInt(5, history.getMaBenhNhan());
            cauLenh.setInt(6, history.getMaCoSo());
            cauLenh.setInt(7, history.getMaKhoa());
            cauLenh.setLong(8, expectedVersion);
            boolean updated = cauLenh.executeUpdate() == 1;
            if (updated) history.setVersion(expectedVersion + 1);
            return updated;
        } catch (SQLException exception) {
            throw new IllegalStateException("Không thể cập nhật tiền sử bệnh.", exception);
        }
    }

    private static void checkDuLieuTienSuDeLuu(TienSuBenh history) {
        if (history == null || history.getMaBenhNhan() <= 0 || !loaiTienSuHopLe(history.getLoaiTienSu())
                || history.getMoTa() == null || history.getMoTa().isBlank() || history.getMoTa().length() > 1000
                || history.getMaCoSo() == null || history.getMaKhoa() == null
                || history.getMaCoSo() <= 0 || history.getMaKhoa() <= 0 || history.getCreatedBy() == null
                || history.getCreatedBy() <= 0) {
            throw new IllegalArgumentException("History row is not valid for persistence.");
        }
    }

    private static boolean loaiTienSuHopLe(LoaiTienSu category) {
        return category == LoaiTienSu.BENH_NEN || category == LoaiTienSu.DI_UNG
                || category == LoaiTienSu.PHAU_THUAT;
    }

}
