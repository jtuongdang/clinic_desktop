package vn.clinicmanagement.infrastructure.persistence.identity;

import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.payroll.dto.CauHinhThamSoLuongDTO;
import vn.clinicmanagement.application.payroll.ports.CauHinhThamSoLuongRepository;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Triển khai JDBC đọc/ghi bảng CauHinhThamSoLuong. */
public final class CauHinhThamSoLuongJdbcRepository implements CauHinhThamSoLuongRepository {
    private final JdbcConnectionProvider nguonKetNoiThanhVien;

    public CauHinhThamSoLuongJdbcRepository(JdbcConnectionProvider connections) {
        this.nguonKetNoiThanhVien = Objects.requireNonNull(connections, "connections");
    }

    @Override
    public List<CauHinhThamSoLuongDTO> layDanhSachThamSoLuong() {
        String sql = """
                SELECT c.id, c.maVaiTro, ISNULL(vt.tenVaiTro, N'Tất cả vai trò') AS tenVaiTro,
                       c.maKhoa, ISNULL(k.tenKhoa, N'Tất cả khoa') AS tenKhoa,
                       c.donGiaLuotKham, c.soNgayCongChuan, c.soGioCongChuan,
                       c.heSoTangCa, c.phuCapCaTruc, c.thuongChuyenCan, c.tyLeBhxh, c.hoatDong
                FROM dbo.CauHinhThamSoLuong c
                LEFT JOIN dbo.VaiTro vt ON vt.id = c.maVaiTro
                LEFT JOIN dbo.Khoa k ON k.id = c.maKhoa
                WHERE c.isDeleted = 0
                ORDER BY CASE WHEN c.maVaiTro IS NULL AND c.maKhoa IS NULL THEN 0 ELSE 1 END,
                         tenVaiTro, tenKhoa, c.id
                """;
        List<CauHinhThamSoLuongDTO> cacDong = new ArrayList<>();
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql);
             var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
            while (ketQuaTruyVan.next()) {
                cacDong.add(map(ketQuaTruyVan));
            }
            return List.copyOf(cacDong);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được cấu hình tham số lương.", ex);
        }
    }

    @Override
    public KetQua<Integer> luuThamSoLuong(CauHinhThamSoLuongDTO policy, int actorId) {
        if (!nguonKetNoiThanhVien.isTransactionActive()) {
            throw new IllegalStateException("Lưu cấu hình tham số lương yêu cầu giao dịch đang hoạt động.");
        }
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire()) {
            var c = phienMuonKetNoi.connection();
            // Kiểm tra trùng phạm vi (maVaiTro, maKhoa)
            String sqlTrung = """
                    SELECT id FROM dbo.CauHinhThamSoLuong
                    WHERE isDeleted = 0 AND id <> ?
                      AND ((maVaiTro IS NULL AND ? IS NULL) OR maVaiTro = ?)
                      AND ((maKhoa IS NULL AND ? IS NULL) OR maKhoa = ?)
                    """;
            try (var lenhTruyVan = c.prepareStatement(sqlTrung)) {
                lenhTruyVan.setInt(1, policy.id());
                setNullableInt(lenhTruyVan, 2, policy.idVaiTro());
                setNullableInt(lenhTruyVan, 3, policy.idVaiTro());
                setNullableInt(lenhTruyVan, 4, policy.idKhoa());
                setNullableInt(lenhTruyVan, 5, policy.idKhoa());
                try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                    if (ketQuaTruyVan.next()) {
                        return KetQua.failure("DUPLICATE_PAYROLL_POLICY",
                                "Đã tồn tại cấu hình lương cho cặp Vai trò và Khoa này.");
                    }
                }
            }

            if (policy.id() <= 0) {
                String sqlChen = """
                        INSERT INTO dbo.CauHinhThamSoLuong
                            (maVaiTro, maKhoa, donGiaLuotKham, soNgayCongChuan, soGioCongChuan,
                             heSoTangCa, phuCapCaTruc, thuongChuyenCan, tyLeBhxh, hoatDong, createdBy)
                        OUTPUT INSERTED.id
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """;
                try (var lenhTruyVan = c.prepareStatement(sqlChen)) {
                    bindFields(lenhTruyVan, policy);
                    lenhTruyVan.setInt(11, actorId);
                    try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                        if (ketQuaTruyVan.next()) {
                            return KetQua.success(ketQuaTruyVan.getInt(1));
                        }
                    }
                }
                return KetQua.failure("PAYROLL_POLICY_SAVE_FAILED", "Không thể tạo mới cấu hình tham số lương.");
            }

            String sqlCapNhat = """
                    UPDATE dbo.CauHinhThamSoLuong
                    SET maVaiTro = ?, maKhoa = ?, donGiaLuotKham = ?, soNgayCongChuan = ?, soGioCongChuan = ?,
                        heSoTangCa = ?, phuCapCaTruc = ?, thuongChuyenCan = ?, tyLeBhxh = ?, hoatDong = ?,
                        updatedAt = SYSUTCDATETIME(), updatedBy = ?, version = version + 1
                    WHERE id = ? AND isDeleted = 0
                    """;
            try (var lenhTruyVan = c.prepareStatement(sqlCapNhat)) {
                bindFields(lenhTruyVan, policy);
                lenhTruyVan.setInt(11, actorId);
                lenhTruyVan.setInt(12, policy.id());
                if (lenhTruyVan.executeUpdate() != 1) {
                    return KetQua.failure("PAYROLL_POLICY_NOT_FOUND", "Không tìm thấy dòng cấu hình tham số lương.");
                }
            }
            return KetQua.success(policy.id());
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể lưu cấu hình tham số lương.", ex);
        }
    }

    @Override
    public KetQua<Integer> xoaThamSoLuong(int id, int actorId) {
        if (!nguonKetNoiThanhVien.isTransactionActive()) {
            throw new IllegalStateException("Xóa cấu hình tham số lương yêu cầu giao dịch đang hoạt động.");
        }
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire()) {
            var c = phienMuonKetNoi.connection();
            try (var kiemTra = c.prepareStatement(
                    "SELECT maVaiTro, maKhoa FROM dbo.CauHinhThamSoLuong WHERE id = ? AND isDeleted = 0")) {
                kiemTra.setInt(1, id);
                try (var ketQuaTruyVan = kiemTra.executeQuery()) {
                    if (!ketQuaTruyVan.next()) {
                        return KetQua.failure("PAYROLL_POLICY_NOT_FOUND", "Không tìm thấy cấu hình tham số lương.");
                    }
                    if (ketQuaTruyVan.getObject("maVaiTro") == null && ketQuaTruyVan.getObject("maKhoa") == null) {
                        return KetQua.failure("DEFAULT_PAYROLL_POLICY_PROTECTED",
                                "Không thể xóa dòng cấu hình mặc định toàn hệ thống.");
                    }
                }
            }
            try (var lenhTruyVan = c.prepareStatement("""
                    UPDATE dbo.CauHinhThamSoLuong
                    SET isDeleted = 1, hoatDong = 0, updatedAt = SYSUTCDATETIME(), updatedBy = ?, version = version + 1
                    WHERE id = ? AND isDeleted = 0
                    """)) {
                lenhTruyVan.setInt(1, actorId);
                lenhTruyVan.setInt(2, id);
                lenhTruyVan.executeUpdate();
            }
            return KetQua.success(id);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể xóa cấu hình tham số lương.", ex);
        }
    }

    private static void bindFields(PreparedStatement ps, CauHinhThamSoLuongDTO p) throws SQLException {
        setNullableInt(ps, 1, p.idVaiTro());
        setNullableInt(ps, 2, p.idKhoa());
        ps.setBigDecimal(3, p.tyLeKhamLuot());
        ps.setBigDecimal(4, p.soNgayCongChuan());
        ps.setBigDecimal(5, p.soGioCongChuan());
        ps.setBigDecimal(6, p.heSoTangCa());
        ps.setBigDecimal(7, p.phuCapCaTruc());
        ps.setBigDecimal(8, p.thuongChuyenCan());
        ps.setBigDecimal(9, p.tyLeBaoHiemXaHoi());
        ps.setBoolean(10, p.dangHoatDong());
    }

    private static void setNullableInt(PreparedStatement ps, int index, Integer value) throws SQLException {
        if (value == null || value <= 0) {
            ps.setNull(index, Types.INTEGER);
        } else {
            ps.setInt(index, value);
        }
    }

    private static CauHinhThamSoLuongDTO map(ResultSet rs) throws SQLException {
        return new CauHinhThamSoLuongDTO(
                rs.getInt("id"),
                (Integer) rs.getObject("maVaiTro"),
                rs.getString("tenVaiTro"),
                (Integer) rs.getObject("maKhoa"),
                rs.getString("tenKhoa"),
                nz(rs.getBigDecimal("donGiaLuotKham")),
                nz(rs.getBigDecimal("soNgayCongChuan")),
                nz(rs.getBigDecimal("soGioCongChuan")),
                nz(rs.getBigDecimal("heSoTangCa")),
                nz(rs.getBigDecimal("phuCapCaTruc")),
                nz(rs.getBigDecimal("thuongChuyenCan")),
                nz(rs.getBigDecimal("tyLeBhxh")),
                rs.getBoolean("hoatDong")
        );
    }

    private static BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }
}
