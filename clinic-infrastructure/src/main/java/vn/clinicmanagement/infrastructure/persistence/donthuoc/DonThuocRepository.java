package vn.clinicmanagement.infrastructure.persistence.donthuoc;



import vn.clinicmanagement.infrastructure.persistence.donthuoc.map.DonThuocMap;
import vn.clinicmanagement.domain.common.enums.LoaiMatHang;
import vn.clinicmanagement.domain.common.enums.TrangThaiDonThuoc;
import vn.clinicmanagement.domain.inventory.MatHang;
import vn.clinicmanagement.domain.prescription.ChiTietDonThuoc;
import vn.clinicmanagement.domain.prescription.DonThuoc;
import vn.clinicmanagement.domain.repositories.IDonThuocRepository;
import vn.clinicmanagement.domain.repositories.ITieuChiLoc;
import vn.clinicmanagement.domain.repositories.PhanTrangKetQua;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.jdbc.JdbcExecutor;
import vn.clinicmanagement.infrastructure.persistence.jdbc.ResultSetReader;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * Triển khai JDBC cho đơn thuốc (DonThuoc) và chi tiết đơn thuốc (ChiTietDonThuoc).
 */
public final class DonThuocRepository implements IDonThuocRepository {

    private static final String TIEU_DE_CHON =
            "SELECT id, maLuotKham, maBacSi, maCoSo, maKhoXuat, ngayKe, trangThai, ghiChu, loiDanDonThuoc, " +
            "ngayCapThuoc, maNguoiCapThuoc, version, createdAt, createdBy, updatedAt, updatedBy " +
            "FROM DonThuoc WHERE isDeleted = 0";

    private static final String CHI_TIET_CHON =
            "SELECT c.id, c.maDonThuoc, c.maItem, c.soLuongKe, c.soLuongDaXuat, c.lieuDung, c.tanSuat, " +
            "c.soNgay, c.huongDan, c.donGiaKe, c.duongDung, c.sang, c.trua, c.chieu, c.toi, " +
            "i.maItem AS itemCode, i.tenItem AS itemName, i.donViCoBan AS itemUnit, " +
            "i.quyCachDongGoi AS itemPack, i.giaBanMacDinh AS itemPrice, i.loaiItem AS itemType " +
            "FROM ChiTietDonThuoc c " +
            "LEFT JOIN Item i ON i.id = c.maItem " +
            "WHERE c.isDeleted = 0 AND c.maDonThuoc = ? ORDER BY c.id ASC";

    private final JdbcConnectionProvider nguonKetNoiThanhVien;

    public DonThuocRepository(JdbcConnectionProvider connections) {
        this.nguonKetNoiThanhVien = Objects.requireNonNull(connections, "connections");
    }

    @Override
    public List<DonThuoc> getDanhSachDonThuocTheoLuotKham(int maLuotKham) {
        if (maLuotKham <= 0) return List.of();
        String sql = TIEU_DE_CHON + " AND maLuotKham = ? ORDER BY ngayKe DESC, id DESC";
        List<DonThuoc> danhSach = new ArrayList<>();
        try (JdbcConnectionProvider.Lease phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setInt(1, maLuotKham);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    DonThuoc rx = DonThuocMap.readThongTinChungDonThuoc(ketQuaTruyVan);
                    rx.setChiTietDonThuocs(getChiTietDonThuoc(phienMuonKetNoi, rx.getId()));
                    danhSach.add(rx);
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải danh sách đơn thuốc theo lượt khám.", ex);
        }
        return danhSach;
    }

    @Override
    public Optional<DonThuoc> findTheoId(int id) {
        if (id <= 0) return Optional.empty();
        String sql = TIEU_DE_CHON + " AND id = ?";
        try (JdbcConnectionProvider.Lease phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setInt(1, id);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                if (ketQuaTruyVan.next()) {
                    DonThuoc rx = DonThuocMap.readThongTinChungDonThuoc(ketQuaTruyVan);
                    rx.setChiTietDonThuocs(getChiTietDonThuoc(phienMuonKetNoi, rx.getId()));
                    return Optional.of(rx);
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải đơn thuốc #" + id, ex);
        }
        return Optional.empty();
    }

    @Override
    public void them(DonThuoc entity) {
        if (entity == null) return;
        String sqlTieuDe = """
                INSERT INTO DonThuoc (maLuotKham, maBacSi, maCoSo, maKhoXuat, ngayKe, trangThai, ghiChu, loiDanDonThuoc, createdBy)
                OUTPUT INSERTED.id, INSERTED.maKhoXuat
                SELECT input.visit, input.doctor, CONVERT(int,input.facility), COALESCE(CONVERT(int,input.warehouse),central.id),
                       input.prescribedAt,input.status,input.notes,input.advice,input.actor
                FROM (VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?))
                      input(visit,doctor,facility,warehouse,prescribedAt,status,notes,advice,actor)
                OUTER APPLY (
                    SELECT TOP(1) k.id FROM dbo.Kho k
                    WHERE k.maCoSo=CONVERT(int,input.facility) AND k.isDeleted=0 AND k.trangThai='HOAT_DONG'
                      AND k.loaiKho IN ('KHO_TONG','TONG_HOP')
                    ORDER BY CASE WHEN k.loaiKho='KHO_TONG' THEN 0 ELSE 1 END,k.id
                ) central
                """;
        try (JdbcConnectionProvider.Lease phienMuonKetNoi = nguonKetNoiThanhVien.acquire()) {
            try (PreparedStatement lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sqlTieuDe)) {
                lenhTruyVan.setInt(1, entity.getMaLuotKham());
                lenhTruyVan.setInt(2, entity.getMaBacSi());
                lenhTruyVan.setInt(3, entity.getMaCoSo());
                lenhTruyVan.setObject(4, entity.getMaKhoXuat(), Types.INTEGER);
                LocalDateTime ngayKe = entity.getNgayKe() != null ? entity.getNgayKe() : LocalDateTime.now();
                lenhTruyVan.setTimestamp(5, Timestamp.valueOf(ngayKe));
                lenhTruyVan.setString(6, entity.getTrangThai() != null ? entity.getTrangThai().name() : TrangThaiDonThuoc.TAM.name());
                lenhTruyVan.setString(7, entity.getGhiChu());
                lenhTruyVan.setString(8, entity.getLoiDanDonThuoc());
                lenhTruyVan.setObject(9, entity.getMaBacSi() > 0 ? entity.getMaBacSi() : null, Types.INTEGER);
                try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                    if (ketQuaTruyVan.next()) {
                        entity.setId(ketQuaTruyVan.getInt(1));
                        entity.setMaKhoXuat((Integer) ketQuaTruyVan.getObject(2));
                    }
                }
            }

            if (entity.getId() != null && entity.getChiTietDonThuocs() != null) {
                String sqlChiTiet = "INSERT INTO ChiTietDonThuoc "
                        + "(maDonThuoc, maItem, soLuongKe, soLuongDaXuat, lieuDung, tanSuat, soNgay, huongDan, donGiaKe, duongDung, sang, trua, chieu, toi) "
                        + "OUTPUT INSERTED.id VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                for (ChiTietDonThuoc chiTiet : entity.getChiTietDonThuocs()) {
                    if (chiTiet == null) continue;
                    chiTiet.setMaDonThuoc(entity.getId());
                    try (PreparedStatement dps = phienMuonKetNoi.connection().prepareStatement(sqlChiTiet)) {
                        dps.setInt(1, entity.getId());
                        dps.setInt(2, chiTiet.getMaItem());
                        dps.setBigDecimal(3, chiTiet.getSoLuongKe() != null ? chiTiet.getSoLuongKe() : BigDecimal.ONE);
                        dps.setBigDecimal(4, chiTiet.getSoLuongDaXuat() != null ? chiTiet.getSoLuongDaXuat() : BigDecimal.ZERO);
                        dps.setString(5, chiTiet.getLieuDung());
                        dps.setString(6, chiTiet.getTanSuat());
                        dps.setObject(7, chiTiet.getSoNgay(), Types.INTEGER);
                        dps.setString(8, chiTiet.getHuongDan());
                        dps.setBigDecimal(9, chiTiet.getDonGiaKe() != null ? chiTiet.getDonGiaKe() : BigDecimal.ZERO);
                        dps.setString(10, chiTiet.getDuongDung());
                        dps.setBigDecimal(11, chiTiet.getSang() != null ? chiTiet.getSang() : BigDecimal.ZERO);
                        dps.setBigDecimal(12, chiTiet.getTrua() != null ? chiTiet.getTrua() : BigDecimal.ZERO);
                        dps.setBigDecimal(13, chiTiet.getChieu() != null ? chiTiet.getChieu() : BigDecimal.ZERO);
                        dps.setBigDecimal(14, chiTiet.getToi() != null ? chiTiet.getToi() : BigDecimal.ZERO);
                        try (ResultSet drs = dps.executeQuery()) {
                            if (drs.next()) {
                                chiTiet.setId(drs.getInt(1));
                            }
                        }
                    }
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể lưu đơn thuốc vào CSDL.", ex);
        }
    }

    @Override
    public void capNhat(DonThuoc entity) {
        if (entity == null || entity.getId() == null || entity.getId() <= 0) return;
        String sql = "UPDATE DonThuoc SET trangThai = ?, ghiChu = ?, loiDanDonThuoc = ?, ngayCapThuoc = ?, "
                + "maNguoiCapThuoc = ?, updatedAt = SYSDATETIME(), updatedBy = ?, maKhoXuat = ?, version = version + 1 "
                + "WHERE id = ? AND isDeleted = 0";
        try (JdbcConnectionProvider.Lease phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setString(1, entity.getTrangThai() != null ? entity.getTrangThai().name() : TrangThaiDonThuoc.TAM.name());
            lenhTruyVan.setString(2, entity.getGhiChu());
            lenhTruyVan.setString(3, entity.getLoiDanDonThuoc());
            lenhTruyVan.setTimestamp(4, entity.getNgayCapThuoc() != null ? Timestamp.valueOf(entity.getNgayCapThuoc()) : null);
            lenhTruyVan.setObject(5, entity.getMaNguoiCapThuoc(), Types.INTEGER);
            lenhTruyVan.setObject(6, entity.getUpdatedBy(), Types.INTEGER);
            lenhTruyVan.setObject(7, entity.getMaKhoXuat(), Types.INTEGER);
            lenhTruyVan.setInt(8, entity.getId());
            lenhTruyVan.executeUpdate();
            if (entity.getChiTietDonThuocs() != null && !entity.getChiTietDonThuocs().isEmpty()) {
                String sqlChiTiet = "UPDATE ChiTietDonThuoc SET soLuongDaXuat = ?, updatedAt = SYSDATETIME(), "
                        + "updatedBy = ?, version = version + 1 WHERE id = ? AND maDonThuoc = ? AND isDeleted = 0";
                try (PreparedStatement dps = phienMuonKetNoi.connection().prepareStatement(sqlChiTiet)) {
                    for (ChiTietDonThuoc chiTiet : entity.getChiTietDonThuocs()) {
                        if (chiTiet == null || chiTiet.getId() == null || chiTiet.getId() <= 0) continue;
                        dps.setBigDecimal(1, chiTiet.getSoLuongDaXuat() != null ? chiTiet.getSoLuongDaXuat() : BigDecimal.ZERO);
                        dps.setObject(2, entity.getUpdatedBy(), Types.INTEGER);
                        dps.setInt(3, chiTiet.getId());
                        dps.setInt(4, entity.getId());
                        dps.addBatch();
                    }
                    dps.executeBatch();
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể cập nhật đơn thuốc #" + entity.getId(), ex);
        }
    }

    @Override
    public List<DonThuoc> getTatCa() {
        List<DonThuoc> danhSach = new ArrayList<>();
        try (var phien = nguonKetNoiThanhVien.acquire();
             var lenh = phien.connection().prepareStatement(TIEU_DE_CHON + " ORDER BY id")) {
            try (var ketQua = lenh.executeQuery()) {
                while (ketQua.next()) danhSach.add(DonThuocMap.readThongTinChungDonThuoc(ketQua));
            }
            for (var donThuoc : danhSach) {
                donThuoc.setChiTietDonThuocs(getChiTietDonThuoc(phien, donThuoc.getId()));
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải danh sách đơn thuốc.", ex);
        }
        return danhSach;
    }

    @Override
    public List<DonThuoc> findTheoTieuChi(ITieuChiLoc<DonThuoc> specification) {
        return getTatCa().stream()
                .filter(entity -> specification == null || specification.isSatisfiedBy(entity))
                .toList();
    }

    @Override
    public PhanTrangKetQua<DonThuoc> getTheoTrang(int pageIndex, int pageSize, ITieuChiLoc<DonThuoc> specification) {
        if (pageIndex < 1 || pageSize < 1) {
            throw new IllegalArgumentException("Trang và số dòng phải lớn hơn 0.");
        }
        List<DonThuoc> danhSach = findTheoTieuChi(specification);
        return new PhanTrangKetQua<>(danhSach.stream()
                .skip((long) (pageIndex - 1) * pageSize).limit(pageSize).toList(),
                danhSach.size(), pageIndex, pageSize);
    }

    @Override
    public boolean tonTaiTheoTieuChi(ITieuChiLoc<DonThuoc> specification) {
        return !findTheoTieuChi(specification).isEmpty();
    }

    @Override
    public int demTheoTieuChi(ITieuChiLoc<DonThuoc> specification) {
        return findTheoTieuChi(specification).size();
    }

    @Override
    public void xoa(DonThuoc entity) {
        Objects.requireNonNull(entity, "entity");
        if (entity.getId() == null || entity.getId() <= 0) {
            throw new IllegalArgumentException("Bản ghi cần xóa phải có mã hợp lệ.");
        }
        LocalDateTime thoiDiemXoa = LocalDateTime.now();
        String sql = "UPDATE DonThuoc SET isDeleted=1, deletedAt=?, deletedBy=?, "
                + "updatedAt=?, updatedBy=?, version=version+1 WHERE id=? AND version=? AND isDeleted=0";
        try (var phien = nguonKetNoiThanhVien.acquire();
             var lenh = phien.connection().prepareStatement(sql)) {
            Integer nguoiXoa = entity.getDeletedBy() != null ? entity.getDeletedBy() : entity.getUpdatedBy();
            lenh.setTimestamp(1, Timestamp.valueOf(thoiDiemXoa));
            lenh.setObject(2, nguoiXoa, Types.INTEGER);
            lenh.setTimestamp(3, Timestamp.valueOf(thoiDiemXoa));
            lenh.setObject(4, nguoiXoa, Types.INTEGER);
            lenh.setInt(5, entity.getId());
            lenh.setLong(6, entity.getVersion());
            if (lenh.executeUpdate() != 1) {
                throw new IllegalStateException("Bản ghi đã thay đổi hoặc đã bị xóa. Vui lòng tải lại.");
            }
            entity.setDeleted(true);
            entity.setDeletedAt(thoiDiemXoa);
            entity.setDeletedBy(nguoiXoa);
            entity.setVersion(entity.getVersion() + 1);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể xóa đơn thuốc.", ex);
        }
    }

    private List<ChiTietDonThuoc> getChiTietDonThuoc(JdbcConnectionProvider.Lease lease, int maDonThuoc) throws SQLException {
        List<ChiTietDonThuoc> cacChiTiet = new ArrayList<>();
        try (PreparedStatement lenhTruyVan = lease.connection().prepareStatement(CHI_TIET_CHON)) {
            lenhTruyVan.setInt(1, maDonThuoc);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    ChiTietDonThuoc d = new ChiTietDonThuoc();
                    d.setId(ketQuaTruyVan.getInt("id"));
                    d.setMaDonThuoc(ketQuaTruyVan.getInt("maDonThuoc"));
                    d.setMaItem(ketQuaTruyVan.getInt("maItem"));
                    d.setSoLuongKe(ketQuaTruyVan.getBigDecimal("soLuongKe") != null ? ketQuaTruyVan.getBigDecimal("soLuongKe") : BigDecimal.ZERO);
                    d.setSoLuongDaXuat(ketQuaTruyVan.getBigDecimal("soLuongDaXuat") != null ? ketQuaTruyVan.getBigDecimal("soLuongDaXuat") : BigDecimal.ZERO);
                    d.setLieuDung(ketQuaTruyVan.getString("lieuDung"));
                    d.setTanSuat(ketQuaTruyVan.getString("tanSuat"));
                    d.setSoNgay((Integer) ketQuaTruyVan.getObject("soNgay"));
                    d.setHuongDan(ketQuaTruyVan.getString("huongDan"));
                    d.setDonGiaKe(ketQuaTruyVan.getBigDecimal("donGiaKe") != null ? ketQuaTruyVan.getBigDecimal("donGiaKe") : BigDecimal.ZERO);
                    d.setDuongDung(ketQuaTruyVan.getString("duongDung"));
                    d.setSang(ketQuaTruyVan.getBigDecimal("sang") != null ? ketQuaTruyVan.getBigDecimal("sang") : BigDecimal.ZERO);
                    d.setTrua(ketQuaTruyVan.getBigDecimal("trua") != null ? ketQuaTruyVan.getBigDecimal("trua") : BigDecimal.ZERO);
                    d.setChieu(ketQuaTruyVan.getBigDecimal("chieu") != null ? ketQuaTruyVan.getBigDecimal("chieu") : BigDecimal.ZERO);
                    d.setToi(ketQuaTruyVan.getBigDecimal("toi") != null ? ketQuaTruyVan.getBigDecimal("toi") : BigDecimal.ZERO);

                    String tenMatHang = ketQuaTruyVan.getString("itemName");
                    if (tenMatHang != null) {
                        MatHang matHang = new MatHang();
                        matHang.setId(d.getMaItem());
                        matHang.setMaItem(ketQuaTruyVan.getString("itemCode"));
                        matHang.setTenItem(tenMatHang);
                        matHang.setDonViCoBan(ketQuaTruyVan.getString("itemUnit"));
                        matHang.setQuyCachDongGoi(ketQuaTruyVan.getString("itemPack"));
                        matHang.setGiaBanMacDinh(ketQuaTruyVan.getBigDecimal("itemPrice") != null ? ketQuaTruyVan.getBigDecimal("itemPrice") : BigDecimal.ZERO);
                        matHang.setLoaiItem("VAT_TU".equalsIgnoreCase(ketQuaTruyVan.getString("itemType")) ? LoaiMatHang.VAT_TU : LoaiMatHang.THUOC);
                        d.setItem(matHang);
                    }
                    cacChiTiet.add(d);
                }
            }
        }
        return cacChiTiet;
    }

    
}
