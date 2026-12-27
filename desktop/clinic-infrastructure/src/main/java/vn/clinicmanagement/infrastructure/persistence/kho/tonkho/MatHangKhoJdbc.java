package vn.clinicmanagement.infrastructure.persistence.kho.tonkho;



import vn.clinicmanagement.infrastructure.persistence.kho.tonkho.map.MatHangKhoMap;
import vn.clinicmanagement.domain.common.enums.LoaiMatHang;
import vn.clinicmanagement.domain.inventory.MatHang;
import vn.clinicmanagement.domain.inventory.TonKho;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.jdbc.ResultSetReader;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.*;

/** Truy vấn và lưu danh mục thuốc / vật tư (Item). */
final class MatHangKhoJdbc {
    private static final String PHAN_TU_CHON =
            "SELECT id, maItem, tenItem, loaiItem, hoatChat, hamLuong, donViCoBan, quyCachDongGoi, " +
            "giaNhapMacDinh, giaBanMacDinh, tonToiThieu, tonToiDa, dangBaoChe, nuocSanXuat, hangSanXuat, soDangKy, hoatDong, " +
            "thuocBHYT, nhomThuoc, maThuocBHYT, bietDuoc, duongDung, maATC, maVach, thongTinThuoc " +
            "FROM Item WHERE isDeleted = 0";

    private final JdbcConnectionProvider nguonKetNoiThanhVien;
    private final TonKhoLoJdbc tonKhoJdbc;
    private final Runnable batTienThua;

    MatHangKhoJdbc(JdbcConnectionProvider connections, TonKhoLoJdbc tonKhoJdbc, Runnable onChange) {
        this.nguonKetNoiThanhVien = connections;
        this.tonKhoJdbc = tonKhoJdbc;
        this.batTienThua = onChange;
    }

    Optional<MatHang> findMatHangTheoId(int id) {
        if (id <= 0) return Optional.empty();
        String sql = PHAN_TU_CHON + " AND id = ?";
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setInt(1, id);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                if (ketQuaTruyVan.next()) {
                    MatHang matHang = MatHangKhoMap.readDongMatHang(ketQuaTruyVan);
                    setTonKho(List.of(matHang));
                    return Optional.of(matHang);
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải thông tin mặt hàng #" + id, ex);
        }
        return Optional.empty();
    }

    Optional<MatHang> findMatHangTheoMa(String code) {
        if (code == null || code.isBlank()) return Optional.empty();
        String sql = PHAN_TU_CHON + " AND maItem = ?";
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setString(1, code.trim());
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                if (ketQuaTruyVan.next()) {
                    MatHang matHang = MatHangKhoMap.readDongMatHang(ketQuaTruyVan);
                    setTonKho(List.of(matHang));
                    return Optional.of(matHang);
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tìm mặt hàng theo mã: " + code, ex);
        }
        return Optional.empty();
    }

    MatHang saveMatHang(MatHang item) {
        if (item == null) return null;
        if (item.getId() == null || item.getId() <= 0) {
            String sql = "INSERT INTO Item (maItem, tenItem, loaiItem, hoatChat, hamLuong, donViCoBan, quyCachDongGoi, "
                    + "giaNhapMacDinh, giaBanMacDinh, tonToiThieu, tonToiDa, dangBaoChe, nuocSanXuat, hangSanXuat, soDangKy, hoatDong, createdBy) "
                    + "OUTPUT INSERTED.id VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
            try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
                 PreparedStatement lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
                bindItemParameters(lenhTruyVan, item);
                lenhTruyVan.setObject(17, item.getCreatedBy(), Types.INTEGER);
                try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                    if (ketQuaTruyVan.next()) item.setId(ketQuaTruyVan.getInt(1));
                }
                batTienThua.run();
                return item;
            } catch (SQLException ex) {
                throw new IllegalStateException("Không thể thêm mới mặt hàng.", ex);
            }
        }
        String sql = "UPDATE Item SET maItem=?, tenItem=?, loaiItem=?, hoatChat=?, hamLuong=?, donViCoBan=?, quyCachDongGoi=?, "
                + "giaNhapMacDinh=?, giaBanMacDinh=?, tonToiThieu=?, tonToiDa=?, dangBaoChe=?, nuocSanXuat=?, hangSanXuat=?, soDangKy=?, hoatDong=?, "
                + "updatedAt=SYSDATETIME(), updatedBy=?, version=version+1 WHERE id=? AND isDeleted=0";
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            bindItemParameters(lenhTruyVan, item);
            lenhTruyVan.setObject(17, item.getUpdatedBy(), Types.INTEGER);
            lenhTruyVan.setInt(18, item.getId());
            lenhTruyVan.executeUpdate();
            batTienThua.run();
            return item;
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể cập nhật mặt hàng #" + item.getId(), ex);
        }
    }

    List<MatHang> findMatHang(String keyword, Boolean hoatDong) {
        StringBuilder sql = new StringBuilder(PHAN_TU_CHON);
        List<Object> params = new ArrayList<>();
        if (hoatDong != null) {
            sql.append(" AND hoatDong = ?");
            params.add(hoatDong ? 1 : 0);
        }
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (LOWER(tenItem) LIKE ? OR LOWER(maItem) LIKE ? OR LOWER(COALESCE(hoatChat,'')) LIKE ?"
                    + " OR LOWER(COALESCE(bietDuoc,'')) LIKE ? OR LOWER(COALESCE(maThuocBHYT,'')) LIKE ?"
                    + " OR LOWER(COALESCE(maATC,'')) LIKE ? OR LOWER(COALESCE(maVach,'')) LIKE ?)");
            String mau = "%" + keyword.trim().toLowerCase(Locale.ROOT) + "%";
            for (int i = 0; i < 7; i++) params.add(mau);
        }
        sql.append(" ORDER BY tenItem ASC");

        List<MatHang> cacPhanTu = new ArrayList<>();
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) lenhTruyVan.setObject(i + 1, params.get(i));
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) cacPhanTu.add(MatHangKhoMap.readDongMatHang(ketQuaTruyVan));
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể truy vấn danh mục thuốc/vật tư.", ex);
        }
        setTonKho(cacPhanTu);
        return cacPhanTu;
    }

    private void setTonKho(List<MatHang> items) {
        if (items == null || items.isEmpty()) return;
        Map<Integer, MatHang> byId = new LinkedHashMap<>();
        for (MatHang matHang : items) {
            if (matHang != null && matHang.getId() != null) {
                matHang.getTonKhos().clear();
                byId.put(matHang.getId(), matHang);
            }
        }
        if (byId.isEmpty()) return;
        for (TonKho tk : tonKhoJdbc.lietKeToanBoLoConTon()) {
            MatHang chuSoHuu = byId.get(tk.getMaItem());
            if (chuSoHuu != null) chuSoHuu.getTonKhos().add(tk);
        }
    }

    private static void bindItemParameters(PreparedStatement ps, MatHang item) throws SQLException {
        ps.setString(1, item.getMaItem());
        ps.setString(2, item.getTenItem());
        ps.setString(3, item.getLoaiItem() != null ? item.getLoaiItem().name() : LoaiMatHang.THUOC.name());
        ps.setString(4, item.getHoatChat());
        ps.setString(5, item.getHamLuong());
        ps.setString(6, item.getDonViCoBan());
        ps.setString(7, item.getQuyCachDongGoi());
        ps.setBigDecimal(8, item.getGiaNhapMacDinh() != null ? item.getGiaNhapMacDinh() : BigDecimal.ZERO);
        ps.setBigDecimal(9, item.getGiaBanMacDinh() != null ? item.getGiaBanMacDinh() : BigDecimal.ZERO);
        ps.setBigDecimal(10, item.getTonToiThieu() != null ? item.getTonToiThieu() : BigDecimal.ZERO);
        ps.setBigDecimal(11, item.getTonToiDa() != null ? item.getTonToiDa() : new BigDecimal("1000000"));
        ps.setString(12, item.getDangBaoChe());
        ps.setString(13, item.getNuocSanXuat());
        ps.setString(14, item.getHangSanXuat());
        ps.setString(15, item.getSoDangKy());
        ps.setBoolean(16, item.isHoatDong());
    }

    
}
