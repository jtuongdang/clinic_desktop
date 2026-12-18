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
    private static final String TRUY_VAN_CHON_TON_KHO =
            "SELECT id, maKho, maItem, soLo, hanSuDung, soLuongTon, giaNhap, giaBan FROM TonKho WHERE isDeleted = 0";

    private final JdbcConnectionProvider nguonKetNoiThanhVien;
    private final Runnable batTienThua;

    TonKhoLoJdbc(JdbcConnectionProvider connections, Runnable onChange) {
        this.nguonKetNoiThanhVien = connections;
        this.batTienThua = onChange;
    }

    Optional<Kho> getKhoById(int id) {
        if (id <= 0) return Optional.empty();
        String sql = "SELECT id, maCoSo, tenKho, loaiKho, trangThai, maNguoiPhuTrach FROM Kho WHERE id = ? AND isDeleted = 0";
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setInt(1, id);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                if (ketQuaTruyVan.next()) {
                    Kho kho = new Kho();
                    kho.setId(ketQuaTruyVan.getInt("id"));
                    kho.setMaCoSo(ketQuaTruyVan.getInt("maCoSo"));
                    kho.setTenKho(ketQuaTruyVan.getString("tenKho"));
                    kho.setLoaiKho(mapLoaiKho(ketQuaTruyVan.getString("loaiKho")));
                    kho.setTrangThai(mapTrangThaiKho(ketQuaTruyVan.getString("trangThai")));
                    kho.setMaNguoiPhuTrach((Integer) ketQuaTruyVan.getObject("maNguoiPhuTrach"));
                    return Optional.of(kho);
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải thông tin kho #" + id, ex);
        }
        return Optional.empty();
    }

    List<TonKho> getAvailableBatches(int maKho, int maItem) {
        String sql = TRUY_VAN_CHON_TON_KHO + " AND maKho = ? AND maItem = ? AND soLuongTon > 0 ORDER BY hanSuDung ASC, id ASC";
        List<TonKho> danhSach = new ArrayList<>();
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setInt(1, maKho);
            lenhTruyVan.setInt(2, maItem);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) danhSach.add(mapTonKho(ketQuaTruyVan));
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải tồn kho theo lô.", ex);
        }
        return danhSach;
    }

    List<TonKho> getBatchesByKho(int maKho) {
        String sql = TRUY_VAN_CHON_TON_KHO + " AND maKho = ? ORDER BY maItem ASC, hanSuDung ASC";
        List<TonKho> danhSach = new ArrayList<>();
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setInt(1, maKho);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) danhSach.add(mapTonKho(ketQuaTruyVan));
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải danh sách tồn kho của kho #" + maKho, ex);
        }
        return danhSach;
    }

    Optional<TonKho> getBatchById(int id) {
        if (id <= 0) return Optional.empty();
        String sql = TRUY_VAN_CHON_TON_KHO + " AND id = ?";
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setInt(1, id);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                if (ketQuaTruyVan.next()) return Optional.of(mapTonKho(ketQuaTruyVan));
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải thông tin lô tồn kho #" + id, ex);
        }
        return Optional.empty();
    }

    List<TonKho> listAllPositiveBatches() {
        List<TonKho> danhSach = new ArrayList<>();
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(TRUY_VAN_CHON_TON_KHO + " AND soLuongTon > 0 ORDER BY hanSuDung ASC");
             ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
            while (ketQuaTruyVan.next()) danhSach.add(mapTonKho(ketQuaTruyVan));
        } catch (SQLException ignored) {}
        return danhSach;
    }

    TonKho saveTonKho(TonKho tonKho) {
        if (tonKho == null) return null;
        if (tonKho.getId() == null || tonKho.getId() <= 0) {
            String sql = "INSERT INTO TonKho (maKho, maItem, soLo, hanSuDung, soLuongTon, giaNhap, giaBan, createdBy) "
                    + "OUTPUT INSERTED.id VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
            try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
                 PreparedStatement lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
                lenhTruyVan.setInt(1, tonKho.getMaKho());
                lenhTruyVan.setInt(2, tonKho.getMaItem());
                lenhTruyVan.setString(3, tonKho.getSoLo());
                lenhTruyVan.setDate(4, tonKho.getHanSuDung() != null ? Date.valueOf(tonKho.getHanSuDung()) : null);
                lenhTruyVan.setBigDecimal(5, tonKho.getSoLuongTon() != null ? tonKho.getSoLuongTon() : BigDecimal.ZERO);
                lenhTruyVan.setBigDecimal(6, tonKho.getGiaNhap() != null ? tonKho.getGiaNhap() : BigDecimal.ZERO);
                lenhTruyVan.setBigDecimal(7, tonKho.getGiaBan() != null ? tonKho.getGiaBan() : BigDecimal.ZERO);
                lenhTruyVan.setObject(8, tonKho.getCreatedBy(), Types.INTEGER);
                try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                    if (ketQuaTruyVan.next()) tonKho.setId(ketQuaTruyVan.getInt(1));
                }
                batTienThua.run();
                return tonKho;
            } catch (SQLException ex) {
                throw new IllegalStateException("Không thể lưu tồn kho.", ex);
            }
        }
        String sql = "UPDATE TonKho SET soLuongTon=?, giaNhap=?, giaBan=?, updatedAt=SYSDATETIME(), updatedBy=?, version=version+1 "
                + "WHERE id=? AND isDeleted=0";
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setBigDecimal(1, tonKho.getSoLuongTon() != null ? tonKho.getSoLuongTon() : BigDecimal.ZERO);
            lenhTruyVan.setBigDecimal(2, tonKho.getGiaNhap() != null ? tonKho.getGiaNhap() : BigDecimal.ZERO);
            lenhTruyVan.setBigDecimal(3, tonKho.getGiaBan() != null ? tonKho.getGiaBan() : BigDecimal.ZERO);
            lenhTruyVan.setObject(4, tonKho.getUpdatedBy(), Types.INTEGER);
            lenhTruyVan.setInt(5, tonKho.getId());
            lenhTruyVan.executeUpdate();
            batTienThua.run();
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
