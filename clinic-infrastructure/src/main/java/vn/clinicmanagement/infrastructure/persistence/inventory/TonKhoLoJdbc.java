package vn.clinicmanagement.infrastructure.persistence.inventory;

import vn.clinicmanagement.domain.common.enums.LoaiKho;
import vn.clinicmanagement.domain.common.enums.TrangThaiKho;
import vn.clinicmanagement.domain.inventory.Kho;
import vn.clinicmanagement.domain.inventory.TonKho;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.support.ResultSetDocHoTro;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** Truy vấn và lưu thông tin Kho và tồn kho theo lô (TonKho). */
final class TonKhoLoJdbc {
    private static final String TONKHO_SELECT =
            "SELECT id, maKho, maItem, soLo, hanSuDung, soLuongTon, giaNhap, giaBan FROM TonKho WHERE isDeleted = 0";

    private final JdbcConnectionProvider connections;
    private final Runnable onChange;

    TonKhoLoJdbc(JdbcConnectionProvider connections, Runnable onChange) {
        this.connections = connections;
        this.onChange = onChange;
    }

    Optional<Kho> getKhoById(int id) {
        if (id <= 0) return Optional.empty();
        String sql = "SELECT id, maCoSo, tenKho, loaiKho, trangThai, maNguoiPhuTrach FROM Kho WHERE id = ? AND isDeleted = 0";
        try (var lease = connections.acquire();
             PreparedStatement ps = lease.connection().prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Kho kho = new Kho();
                    kho.setId(rs.getInt("id"));
                    kho.setMaCoSo(rs.getInt("maCoSo"));
                    kho.setTenKho(rs.getString("tenKho"));
                    kho.setLoaiKho(mapLoaiKho(rs.getString("loaiKho")));
                    kho.setTrangThai(mapTrangThaiKho(rs.getString("trangThai")));
                    kho.setMaNguoiPhuTrach((Integer) rs.getObject("maNguoiPhuTrach"));
                    return Optional.of(kho);
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải thông tin kho #" + id, ex);
        }
        return Optional.empty();
    }

    List<TonKho> getAvailableBatches(int maKho, int maItem) {
        String sql = TONKHO_SELECT + " AND maKho = ? AND maItem = ? AND soLuongTon > 0 ORDER BY hanSuDung ASC, id ASC";
        List<TonKho> list = new ArrayList<>();
        try (var lease = connections.acquire();
             PreparedStatement ps = lease.connection().prepareStatement(sql)) {
            ps.setInt(1, maKho);
            ps.setInt(2, maItem);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapTonKho(rs));
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải tồn kho theo lô.", ex);
        }
        return list;
    }

    List<TonKho> getBatchesByKho(int maKho) {
        String sql = TONKHO_SELECT + " AND maKho = ? ORDER BY maItem ASC, hanSuDung ASC";
        List<TonKho> list = new ArrayList<>();
        try (var lease = connections.acquire();
             PreparedStatement ps = lease.connection().prepareStatement(sql)) {
            ps.setInt(1, maKho);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapTonKho(rs));
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải danh sách tồn kho của kho #" + maKho, ex);
        }
        return list;
    }

    Optional<TonKho> getBatchById(int id) {
        if (id <= 0) return Optional.empty();
        String sql = TONKHO_SELECT + " AND id = ?";
        try (var lease = connections.acquire();
             PreparedStatement ps = lease.connection().prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapTonKho(rs));
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải thông tin lô tồn kho #" + id, ex);
        }
        return Optional.empty();
    }

    List<TonKho> listAllPositiveBatches() {
        List<TonKho> list = new ArrayList<>();
        try (var lease = connections.acquire();
             PreparedStatement ps = lease.connection().prepareStatement(TONKHO_SELECT + " AND soLuongTon > 0 ORDER BY hanSuDung ASC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(mapTonKho(rs));
        } catch (SQLException ignored) {}
        return list;
    }

    TonKho saveTonKho(TonKho tonKho) {
        if (tonKho == null) return null;
        if (tonKho.getId() == null || tonKho.getId() <= 0) {
            String sql = "INSERT INTO TonKho (maKho, maItem, soLo, hanSuDung, soLuongTon, giaNhap, giaBan, createdBy) "
                    + "OUTPUT INSERTED.id VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
            try (var lease = connections.acquire();
                 PreparedStatement ps = lease.connection().prepareStatement(sql)) {
                ps.setInt(1, tonKho.getMaKho());
                ps.setInt(2, tonKho.getMaItem());
                ps.setString(3, tonKho.getSoLo());
                ps.setDate(4, tonKho.getHanSuDung() != null ? Date.valueOf(tonKho.getHanSuDung()) : null);
                ps.setBigDecimal(5, tonKho.getSoLuongTon() != null ? tonKho.getSoLuongTon() : BigDecimal.ZERO);
                ps.setBigDecimal(6, tonKho.getGiaNhap() != null ? tonKho.getGiaNhap() : BigDecimal.ZERO);
                ps.setBigDecimal(7, tonKho.getGiaBan() != null ? tonKho.getGiaBan() : BigDecimal.ZERO);
                ps.setObject(8, tonKho.getCreatedBy(), Types.INTEGER);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) tonKho.setId(rs.getInt(1));
                }
                onChange.run();
                return tonKho;
            } catch (SQLException ex) {
                throw new IllegalStateException("Không thể lưu tồn kho.", ex);
            }
        }
        String sql = "UPDATE TonKho SET soLuongTon=?, giaNhap=?, giaBan=?, updatedAt=SYSDATETIME(), updatedBy=?, version=version+1 "
                + "WHERE id=? AND isDeleted=0";
        try (var lease = connections.acquire();
             PreparedStatement ps = lease.connection().prepareStatement(sql)) {
            ps.setBigDecimal(1, tonKho.getSoLuongTon() != null ? tonKho.getSoLuongTon() : BigDecimal.ZERO);
            ps.setBigDecimal(2, tonKho.getGiaNhap() != null ? tonKho.getGiaNhap() : BigDecimal.ZERO);
            ps.setBigDecimal(3, tonKho.getGiaBan() != null ? tonKho.getGiaBan() : BigDecimal.ZERO);
            ps.setObject(4, tonKho.getUpdatedBy(), Types.INTEGER);
            ps.setInt(5, tonKho.getId());
            ps.executeUpdate();
            onChange.run();
            return tonKho;
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể cập nhật tồn kho #" + tonKho.getId(), ex);
        }
    }

    private static TonKho mapTonKho(ResultSet rs) throws SQLException {
        TonKho tk = new TonKho();
        tk.setId(rs.getInt("id"));
        tk.setMaKho(rs.getInt("maKho"));
        tk.setMaItem(rs.getInt("maItem"));
        tk.setSoLo(rs.getString("soLo"));
        tk.setHanSuDung(ResultSetDocHoTro.localDate(rs, "hanSuDung"));
        tk.setSoLuongTon(ResultSetDocHoTro.money(rs, "soLuongTon"));
        tk.setGiaNhap(ResultSetDocHoTro.money(rs, "giaNhap"));
        tk.setGiaBan(ResultSetDocHoTro.money(rs, "giaBan"));
        return tk;
    }

    private static LoaiKho mapLoaiKho(String raw) {
        if (raw == null) return LoaiKho.THUOC;
        return switch (raw.trim().toUpperCase(Locale.ROOT)) {
            case "VAT_TU" -> LoaiKho.VAT_TU;
            case "KHO_TONG", "TONG_HOP" -> LoaiKho.TONG_HOP;
            default -> LoaiKho.THUOC;
        };
    }

    private static TrangThaiKho mapTrangThaiKho(String raw) {
        if (raw == null) return TrangThaiKho.HOAT_DONG;
        return switch (raw.trim().toUpperCase(Locale.ROOT)) {
            case "TAM_NGUNG", "NGUNG_HOAT_DONG" -> TrangThaiKho.TAM_NGUNG;
            case "DONG_CUA" -> TrangThaiKho.DONG_CUA;
            default -> TrangThaiKho.HOAT_DONG;
        };
    }
}
