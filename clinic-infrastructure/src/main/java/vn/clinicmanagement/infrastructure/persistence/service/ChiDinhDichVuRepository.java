package vn.clinicmanagement.infrastructure.persistence.service;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.domain.common.enums.LoaiDichVu;
import vn.clinicmanagement.domain.common.enums.TrangThaiChiDinhDichVu;
import vn.clinicmanagement.domain.repositories.IChiDinhDichVuRepository;
import vn.clinicmanagement.domain.repositories.ITieuChuan;
import vn.clinicmanagement.domain.repositories.PhanTrangKetQua;
import vn.clinicmanagement.domain.service.ChiDinhDichVu;
import vn.clinicmanagement.domain.service.ChiTietKetQuaXetNghiem;
import vn.clinicmanagement.domain.service.DanhMucDichVu;
import vn.clinicmanagement.domain.service.ThietLapThucHienDichVu;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.support.JdbcTemplateHoTro;
import vn.clinicmanagement.infrastructure.persistence.support.ResultSetDocHoTro;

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
 * Triển khai JDBC cho cổng lưu trữ chỉ định dịch vụ kỹ thuật và danh mục viện phí (IChiDinhDichVuRepository).
 */
public final class ChiDinhDichVuRepository implements IChiDinhDichVuRepository {

    private static final String DANH_MUC_CHON =
            "SELECT id, maDichVu, tenDichVu, loaiDichVu, nhomDichVu, donGia, giaBHYT, hoatDong, moTa " +
            "FROM DanhMucDichVu WHERE isDeleted = 0";

    private static final String CHI_DINH_CHON =
            "SELECT id, maLuotKham, maDichVu, maBacSiChiDinh, maPhongThucHien, bacSiThucHien, " +
            "soLuong, donGia, trangThai, ketQua, ketLuan, danhSachHinhAnhUrl, " +
            "thoiGianChiDinh, thoiGianThucHien, thoiGianTraKetQua, version, createdAt, createdBy, updatedAt, updatedBy " +
            "FROM ChiDinhDichVu WHERE isDeleted = 0";

    private static final String XET_NGHIEM_KET_QUA_CHON =
            "SELECT id, maChiDinhDichVu, tenChiSo, giaTri, donViDo, khoangThamChieu, danhGia, " +
            "version, createdAt, createdBy, updatedAt, updatedBy " +
            "FROM ChiTietKetQuaXetNghiem WHERE isDeleted = 0";

    private final JdbcConnectionProvider nguonKetNoiThanhVien;

    public ChiDinhDichVuRepository(JdbcConnectionProvider connections) {
        this.nguonKetNoiThanhVien = Objects.requireNonNull(connections, "connections");
    }

    @Override
    public ThietLapThucHienDichVu getExecutionSettings(int orderId) {
        String sql = """
                SELECT c.giaTriXml
                FROM dbo.ChiDinhDichVu o
                JOIN dbo.DichVuCauHinh c ON c.maDichVu = o.maDichVu
                WHERE o.id = ? AND o.isDeleted = 0
                """;
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire(); var cauLenh = phienMuonKetNoi.connection().prepareStatement(sql)) {
            cauLenh.setInt(1, orderId);
            try (var ketQua2 = cauLenh.executeQuery()) {
                if (!ketQua2.next()) return ThietLapThucHienDichVu.MAC_DINH;
                var caiDat = DichVuCauHinhRepository.decode(ketQua2.getString(1));
                return new ThietLapThucHienDichVu(
                        Boolean.parseBoolean(caiDat.get("blockCancellation")),
                        Boolean.parseBoolean(caiDat.get("noSeparateResult")),
                        caiDat.get("labUnit"), caiDat.get("labNormalText"),
                        caiDat.get("clsReportInstructions"), caiDat.get("clsResultFormat"),
                        caiDat.get("clsConclusionTemplate"));
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không đọc được cấu hình thực hiện dịch vụ.", ex);
        }
    }

    /**
     * Tra cứu danh mục dịch vụ theo từ khóa và loại dịch vụ (KHAM, XET_NGHIEM, CDHA, DVKHAC).
     */
    @Override
    public List<DanhMucDichVu> searchDichVu(String keyword, LoaiDichVu loaiDichVu) {
        StringBuilder sql = new StringBuilder(DANH_MUC_CHON);
        sql.append(" AND hoatDong = 1");
        List<Object> params = new ArrayList<>();

        if (loaiDichVu != null) {
            switch (loaiDichVu) {
                case KHAM -> sql.append(" AND loaiDichVu IN ('KHAM_BENH', 'KHAM')");
                case XET_NGHIEM -> sql.append(" AND loaiDichVu = 'XET_NGHIEM'");
                case CHAN_DOAN_HINH_ANH -> sql.append(" AND loaiDichVu IN ('CDHA', 'CHAN_DOAN_HINH_ANH')");
                case DICH_VU_KY_THUAT -> sql.append(" AND loaiDichVu IN ('DVKHAC', 'DICH_VU_KY_THUAT')");
            }
        }

        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (LOWER(tenDichVu) LIKE ? OR LOWER(maDichVu) LIKE ? OR LOWER(COALESCE(nhomDichVu, '')) LIKE ?)");
            String mau = "%" + keyword.trim().toLowerCase() + "%";
            params.add(mau);
            params.add(mau);
            params.add(mau);
        }

        sql.append(" ORDER BY id ASC");

        List<DanhMucDichVu> danhSach = new ArrayList<>();
        try (JdbcConnectionProvider.Lease phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                lenhTruyVan.setObject(i + 1, params.get(i));
            }
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    danhSach.add(mapDanhMucDichVu(ketQuaTruyVan));
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Lỗi truy vấn danh mục dịch vụ.", ex);
        }
        return danhSach;
    }

    /**
     * Lấy dịch vụ danh mục theo ID.
     */
    @Override
    public Optional<DanhMucDichVu> getDichVuById(int maDichVu) {
        String sql = DANH_MUC_CHON + " AND id = ?";
        try (JdbcConnectionProvider.Lease phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setInt(1, maDichVu);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                if (ketQuaTruyVan.next()) {
                    return Optional.of(mapDanhMucDichVu(ketQuaTruyVan));
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Lỗi truy vấn dịch vụ theo ID: " + maDichVu, ex);
        }
        return Optional.empty();
    }

    @Override
    public void save(ChiDinhDichVu chiDinh) {
        if (chiDinh == null) return;
        if (chiDinh.getId() == null || chiDinh.getId() <= 0) {
            String sql = "INSERT INTO ChiDinhDichVu (maLuotKham, maDichVu, maBacSiChiDinh, maPhongThucHien, "
                    + "bacSiThucHien, soLuong, donGia, trangThai, ketQua, ketLuan, danhSachHinhAnhUrl, "
                    + "thoiGianChiDinh, thoiGianThucHien, thoiGianTraKetQua, createdBy) "
                    + "OUTPUT INSERTED.id VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
            try (JdbcConnectionProvider.Lease phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
                 PreparedStatement lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
                lenhTruyVan.setInt(1, chiDinh.getMaLuotKham());
                lenhTruyVan.setInt(2, chiDinh.getMaDichVu());
                lenhTruyVan.setInt(3, chiDinh.getMaBacSiChiDinh());
                lenhTruyVan.setObject(4, chiDinh.getMaPhongThucHien(), Types.INTEGER);
                lenhTruyVan.setObject(5, chiDinh.getBacSiThucHien(), Types.INTEGER);
                lenhTruyVan.setBigDecimal(6, chiDinh.getSoLuong() != null ? chiDinh.getSoLuong() : BigDecimal.ONE);
                lenhTruyVan.setBigDecimal(7, chiDinh.getDonGia() != null ? chiDinh.getDonGia() : BigDecimal.ZERO);
                lenhTruyVan.setString(8, chiDinh.getTrangThai() != null
                        ? chiDinh.getTrangThai().name() : TrangThaiChiDinhDichVu.DA_CHI_DINH.name());
                lenhTruyVan.setString(9, chiDinh.getKetQua());
                lenhTruyVan.setString(10, chiDinh.getKetLuan());
                lenhTruyVan.setString(11, chiDinh.getDanhSachHinhAnhUrl());
                LocalDateTime daChiDinhTai = chiDinh.getThoiGianChiDinh() != null
                        ? chiDinh.getThoiGianChiDinh() : LocalDateTime.now();
                lenhTruyVan.setTimestamp(12, Timestamp.valueOf(daChiDinhTai));
                lenhTruyVan.setTimestamp(13, chiDinh.getThoiGianThucHien() != null
                        ? Timestamp.valueOf(chiDinh.getThoiGianThucHien()) : null);
                lenhTruyVan.setTimestamp(14, chiDinh.getThoiGianTraKetQua() != null
                        ? Timestamp.valueOf(chiDinh.getThoiGianTraKetQua()) : null);
                lenhTruyVan.setObject(15, chiDinh.getCreatedBy(), Types.INTEGER);
                try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                    if (ketQuaTruyVan.next()) {
                        chiDinh.setId(ketQuaTruyVan.getInt(1));
                    }
                }
                assignLabSpecimenMetadataIfNeeded(phienMuonKetNoi.connection(), chiDinh.getId(), chiDinh.getMaLuotKham(), chiDinh.getMaDichVu());
            } catch (SQLException ex) {
                throw new IllegalStateException("Không thể lưu chỉ định dịch vụ.", ex);
            }
            return;
        }

        String sql = "UPDATE ChiDinhDichVu SET maPhongThucHien = ?, bacSiThucHien = ?, soLuong = ?, donGia = ?, "
                + "trangThai = ?, ketQua = ?, ketLuan = ?, danhSachHinhAnhUrl = ?, thoiGianThucHien = ?, "
                + "thoiGianTraKetQua = ?, updatedAt = SYSDATETIME(), updatedBy = ?, version = version + 1 "
                + "WHERE id = ? AND isDeleted = 0";
        try (JdbcConnectionProvider.Lease phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setObject(1, chiDinh.getMaPhongThucHien(), Types.INTEGER);
            lenhTruyVan.setObject(2, chiDinh.getBacSiThucHien(), Types.INTEGER);
            lenhTruyVan.setBigDecimal(3, chiDinh.getSoLuong() != null ? chiDinh.getSoLuong() : BigDecimal.ONE);
            lenhTruyVan.setBigDecimal(4, chiDinh.getDonGia() != null ? chiDinh.getDonGia() : BigDecimal.ZERO);
            lenhTruyVan.setString(5, chiDinh.getTrangThai() != null
                    ? chiDinh.getTrangThai().name() : TrangThaiChiDinhDichVu.DA_CHI_DINH.name());
            lenhTruyVan.setString(6, chiDinh.getKetQua());
            lenhTruyVan.setString(7, chiDinh.getKetLuan());
            lenhTruyVan.setString(8, chiDinh.getDanhSachHinhAnhUrl());
            lenhTruyVan.setTimestamp(9, chiDinh.getThoiGianThucHien() != null
                    ? Timestamp.valueOf(chiDinh.getThoiGianThucHien()) : null);
            lenhTruyVan.setTimestamp(10, chiDinh.getThoiGianTraKetQua() != null
                    ? Timestamp.valueOf(chiDinh.getThoiGianTraKetQua()) : null);
            lenhTruyVan.setObject(11, chiDinh.getUpdatedBy(), Types.INTEGER);
            lenhTruyVan.setInt(12, chiDinh.getId());
            lenhTruyVan.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể cập nhật chỉ định dịch vụ.", ex);
        }
    }

    @Override
    public List<ChiDinhDichVu> getByLuotKham(int maLuotKham) {
        if (maLuotKham <= 0) return List.of();
        String sql = CHI_DINH_CHON + " AND maLuotKham = ? ORDER BY thoiGianChiDinh DESC, id DESC";
        List<ChiDinhDichVu> cacChiDinh = new ArrayList<>();
        try (JdbcConnectionProvider.Lease phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setInt(1, maLuotKham);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    cacChiDinh.add(mapChiDinhDichVu(ketQuaTruyVan));
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải danh sách chỉ định theo lượt khám.", ex);
        }
        return cacChiDinh;
    }

    /** Kiểm tra cùng phạm vi với hàng đợi Khám Bệnh và phân biệt lượt rỗng với lượt ngoài quyền. */
    public Optional<List<ChiDinhDichVu>> getByAuthorizedExamVisit(int visitId, PhanQuyenNguCanh context) {
        boolean bacSi = "DOCTOR".equalsIgnoreCase(context.maVaiTro());
        if (!bacSi && !"ADMIN".equalsIgnoreCase(context.maVaiTro())) return Optional.empty();

        String sql = """
                SELECT o.* FROM dbo.LuotKham l
                LEFT JOIN dbo.ChiDinhDichVu o ON o.maLuotKham=l.id AND o.isDeleted=0
                WHERE l.id=? AND l.maCoSo=? AND l.isDeleted=0
                  AND (?=0 OR (l.maKhoa=? AND (l.maBacSi=? OR l.trangThai IN ('HOAN_THANH','DA_KHAM','KET_LUAN','DA_HUY'))))
                  AND EXISTS (
                      SELECT 1 FROM dbo.PhanQuyenCoSo pq
                      JOIN dbo.NhanVienKhoa nk ON nk.maNhanVien=pq.maNhanVien
                      JOIN dbo.Khoa k ON k.id=nk.maKhoa AND k.maCoSo=pq.maCoSo
                      WHERE pq.maNhanVien=? AND pq.maCoSo=l.maCoSo AND k.id=l.maKhoa
                        AND pq.isDeleted=0 AND nk.isDeleted=0 AND k.isDeleted=0 AND k.hoatDong=1
                  )
                ORDER BY o.thoiGianChiDinh DESC, o.id DESC
                """;
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire(); var cauLenh = phienMuonKetNoi.connection().prepareStatement(sql)) {
            cauLenh.setInt(1, visitId);
            cauLenh.setInt(2, context.idCoSo());
            cauLenh.setInt(3, bacSi ? 1 : 0);
            cauLenh.setInt(4, context.idKhoa());
            cauLenh.setInt(5, context.idNhanVien());
            cauLenh.setInt(6, context.idNhanVien());
            try (var ketQua2 = cauLenh.executeQuery()) {
                if (!ketQua2.next()) return Optional.empty();
                List<ChiDinhDichVu> cacChiDinh = new ArrayList<>();
                do {
                    if (ketQua2.getObject("id") != null) cacChiDinh.add(mapChiDinhDichVu(ketQua2));
                } while (ketQua2.next());
                return Optional.of(cacChiDinh);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải chỉ định trong phạm vi khám bệnh.", ex);
        }
    }

    @Override
    public List<ChiTietKetQuaXetNghiem> getKetQuaByChiDinh(int maChiDinh) {
        if (maChiDinh <= 0) return List.of();
        String sql = XET_NGHIEM_KET_QUA_CHON + " AND maChiDinhDichVu = ? ORDER BY id ASC";
        List<ChiTietKetQuaXetNghiem> cacKetQua = new ArrayList<>();
        try (JdbcConnectionProvider.Lease phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setInt(1, maChiDinh);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    cacKetQua.add(mapKetQuaXetNghiem(ketQuaTruyVan));
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải chi tiết kết quả xét nghiệm.", ex);
        }
        return cacKetQua;
    }

    @Override
    public void saveKetQua(ChiTietKetQuaXetNghiem ketQua) {
        if (ketQua == null) return;
        if (ketQua.getId() == null || ketQua.getId() <= 0) {
            String sqlTim = "SELECT TOP 1 id FROM ChiTietKetQuaXetNghiem "
                    + "WHERE maChiDinhDichVu = ? AND tenChiSo = ? AND isDeleted = 0 ORDER BY id ASC";
            try (JdbcConnectionProvider.Lease phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
                 PreparedStatement lenhTim = phienMuonKetNoi.connection().prepareStatement(sqlTim)) {
                lenhTim.setInt(1, ketQua.getMaChiDinhDichVu());
                lenhTim.setString(2, ketQua.getTenChiSo());
                try (ResultSet ketQuaTim = lenhTim.executeQuery()) {
                    if (ketQuaTim.next()) {
                        ketQua.setId(ketQuaTim.getInt(1));
                    }
                }
            } catch (SQLException ignored) {}
        }
        if (ketQua.getId() == null || ketQua.getId() <= 0) {
            String sql = "INSERT INTO ChiTietKetQuaXetNghiem (maChiDinhDichVu, tenChiSo, giaTri, donViDo, "
                    + "khoangThamChieu, danhGia, createdBy) OUTPUT INSERTED.id VALUES (?, ?, ?, ?, ?, ?, ?)";
            try (JdbcConnectionProvider.Lease phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
                 PreparedStatement lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
                lenhTruyVan.setInt(1, ketQua.getMaChiDinhDichVu());
                lenhTruyVan.setString(2, ketQua.getTenChiSo());
                lenhTruyVan.setString(3, ketQua.getGiaTri());
                lenhTruyVan.setString(4, ketQua.getDonViDo());
                lenhTruyVan.setString(5, ketQua.getKhoangThamChieu());
                lenhTruyVan.setString(6, ketQua.getDanhGia());
                lenhTruyVan.setObject(7, ketQua.getCreatedBy(), Types.INTEGER);
                try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                    if (ketQuaTruyVan.next()) {
                        ketQua.setId(ketQuaTruyVan.getInt(1));
                    }
                }
            } catch (SQLException ex) {
                throw new IllegalStateException("Không thể lưu chi tiết kết quả xét nghiệm.", ex);
            }
            return;
        }

        String sql = "UPDATE ChiTietKetQuaXetNghiem SET tenChiSo = ?, giaTri = ?, donViDo = ?, "
                + "khoangThamChieu = ?, danhGia = ?, updatedAt = SYSDATETIME(), updatedBy = ?, version = version + 1 "
                + "WHERE id = ? AND isDeleted = 0";
        try (JdbcConnectionProvider.Lease phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setString(1, ketQua.getTenChiSo());
            lenhTruyVan.setString(2, ketQua.getGiaTri());
            lenhTruyVan.setString(3, ketQua.getDonViDo());
            lenhTruyVan.setString(4, ketQua.getKhoangThamChieu());
            lenhTruyVan.setString(5, ketQua.getDanhGia());
            lenhTruyVan.setObject(6, ketQua.getUpdatedBy() != null ? ketQua.getUpdatedBy() : ketQua.getCreatedBy(), Types.INTEGER);
            lenhTruyVan.setInt(7, ketQua.getId());
            lenhTruyVan.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể cập nhật chi tiết kết quả xét nghiệm.", ex);
        }
    }

    @Override
    public Optional<ChiDinhDichVu> getById(int id) {
        if (id <= 0) return Optional.empty();
        String sql = CHI_DINH_CHON + " AND id = ?";
        try (JdbcConnectionProvider.Lease phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setInt(1, id);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                if (ketQuaTruyVan.next()) {
                    return Optional.of(mapChiDinhDichVu(ketQuaTruyVan));
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải thông tin chỉ định dịch vụ.", ex);
        }
        return Optional.empty();
    }

    @Override
    public List<ChiDinhDichVu> getAll() {
        return List.of();
    }

    @Override
    public PhanTrangKetQua<ChiDinhDichVu> getPaged(int pageIndex, int pageSize, ITieuChuan<ChiDinhDichVu> specification) {
        return new PhanTrangKetQua<>(List.of(), 0, pageIndex, pageSize);
    }

    @Override
    public List<ChiDinhDichVu> find(ITieuChuan<ChiDinhDichVu> specification) {
        return List.of();
    }

    @Override
    public boolean exists(ITieuChuan<ChiDinhDichVu> specification) {
        return false;
    }

    @Override
    public int count(ITieuChuan<ChiDinhDichVu> specification) {
        return 0;
    }

    @Override
    public void add(ChiDinhDichVu entity) {
        save(entity);
    }

    @Override
    public void update(ChiDinhDichVu entity) {
        save(entity);
    }

    @Override
    public void delete(ChiDinhDichVu entity) {
        // no-op
    }

    private static DanhMucDichVu mapDanhMucDichVu(ResultSet rs) throws SQLException {
        DanhMucDichVu d = new DanhMucDichVu();
        d.setId(rs.getInt("id"));
        d.setMaDichVu(rs.getString("maDichVu"));
        d.setTenDichVu(rs.getString("tenDichVu"));
        String loaiStr = rs.getString("loaiDichVu");
        if (loaiStr != null) {
            switch (loaiStr.trim().toUpperCase()) {
                case "KHAM_BENH", "KHAM" -> d.setLoaiDichVu(LoaiDichVu.KHAM);
                case "XET_NGHIEM" -> d.setLoaiDichVu(LoaiDichVu.XET_NGHIEM);
                case "CDHA", "CHAN_DOAN_HINH_ANH" -> d.setLoaiDichVu(LoaiDichVu.CHAN_DOAN_HINH_ANH);
                default -> d.setLoaiDichVu(LoaiDichVu.DICH_VU_KY_THUAT);
            }
        }
        d.setDonGia(rs.getBigDecimal("donGia") != null ? rs.getBigDecimal("donGia") : BigDecimal.ZERO);
        d.setGiaBHYT(rs.getBigDecimal("giaBHYT") != null ? rs.getBigDecimal("giaBHYT") : BigDecimal.ZERO);
        d.setHoatDong(rs.getBoolean("hoatDong"));
        d.setMoTa(rs.getString("moTa"));
        d.setNhomDichVu(rs.getString("nhomDichVu"));
        return d;
    }

    private void assignLabSpecimenMetadataIfNeeded(java.sql.Connection conn, Integer orderId, int visitId, int serviceId) {
        if (conn == null || orderId == null || orderId <= 0) return;
        String sql = "UPDATE cd "
                + "SET cd.maPhieuChiDinh = COALESCE(cd.maPhieuChiDinh, grp.maPhieuChiDinh, CONCAT('XN', FORMAT(ISNULL(cd.thoiGianChiDinh, SYSDATETIME()), 'yyMMdd'), '.', cd.id)), "
                + "    cd.soBarcode = COALESCE(cd.soBarcode, grp.soBarcode, CONCAT(CASE WHEN dv.nhomDichVu = N'Nước tiểu' THEN 'U' WHEN dv.nhomDichVu = N'Huyết học' THEN '' ELSE 'H' END, RIGHT(CONCAT('00000', CAST(15000 + cd.id AS VARCHAR(10))), 5))), "
                + "    cd.noiLayMau = COALESCE(cd.noiLayMau, CASE "
                + "        WHEN dv.nhomDichVu = N'Huyết học' THEN N'Lấy mẫu huyết học' "
                + "        WHEN dv.nhomDichVu = N'Nước tiểu' THEN N'Lấy mẫu nước tiểu' "
                + "        WHEN dv.nhomDichVu = N'Vi sinh' THEN N'Lấy mẫu vi sinh' "
                + "        ELSE N'Lấy mẫu sinh hóa' END) "
                + "FROM ChiDinhDichVu cd "
                + "JOIN DanhMucDichVu dv ON dv.id = cd.maDichVu AND dv.loaiDichVu = 'XET_NGHIEM' "
                + "OUTER APPLY ("
                + "    SELECT TOP 1 c2.maPhieuChiDinh, c2.soBarcode "
                + "    FROM ChiDinhDichVu c2 "
                + "    JOIN DanhMucDichVu d2 ON d2.id = c2.maDichVu "
                + "    WHERE c2.maLuotKham = ? AND c2.id <> ? AND c2.isDeleted = 0 "
                + "      AND c2.trangThai IN ('CHO_THUC_HIEN', 'DA_CHI_DINH') "
                + "      AND ISNULL(d2.nhomDichVu, N'') = ISNULL(dv.nhomDichVu, N'') "
                + "      AND c2.soBarcode IS NOT NULL "
                + "    ORDER BY c2.id DESC"
                + ") grp "
                + "WHERE cd.id = ? AND cd.maDichVu = ?";
        try (PreparedStatement lenhTruyVan = conn.prepareStatement(sql)) {
            lenhTruyVan.setInt(1, visitId);
            lenhTruyVan.setInt(2, orderId);
            lenhTruyVan.setInt(3, orderId);
            lenhTruyVan.setInt(4, serviceId);
            lenhTruyVan.executeUpdate();
        } catch (SQLException ignored) {}
    }

    private static ChiDinhDichVu mapChiDinhDichVu(ResultSet rs) throws SQLException {
        ChiDinhDichVu chiDinh2 = new ChiDinhDichVu();
        chiDinh2.setId(rs.getInt("id"));
        chiDinh2.setMaLuotKham(rs.getInt("maLuotKham"));
        chiDinh2.setMaDichVu(rs.getInt("maDichVu"));
        chiDinh2.setMaBacSiChiDinh(rs.getInt("maBacSiChiDinh"));
        chiDinh2.setMaPhongThucHien((Integer) rs.getObject("maPhongThucHien"));
        chiDinh2.setBacSiThucHien((Integer) rs.getObject("bacSiThucHien"));
        chiDinh2.setSoLuong(rs.getBigDecimal("soLuong") != null ? rs.getBigDecimal("soLuong") : BigDecimal.ONE);
        chiDinh2.setDonGia(rs.getBigDecimal("donGia") != null ? rs.getBigDecimal("donGia") : BigDecimal.ZERO);
        String trangThaiChuoi = rs.getString("trangThai");
        if (trangThaiChuoi != null && !trangThaiChuoi.isBlank()) {
            try {
                chiDinh2.setTrangThai(TrangThaiChiDinhDichVu.valueOf(trangThaiChuoi.trim().toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException ignored) {
                chiDinh2.setTrangThai(TrangThaiChiDinhDichVu.DA_CHI_DINH);
            }
        }
        chiDinh2.setKetQua(rs.getString("ketQua"));
        chiDinh2.setKetLuan(rs.getString("ketLuan"));
        chiDinh2.setDanhSachHinhAnhUrl(rs.getString("danhSachHinhAnhUrl"));
        chiDinh2.setThoiGianChiDinh(localDateTime(rs, "thoiGianChiDinh"));
        chiDinh2.setThoiGianThucHien(localDateTime(rs, "thoiGianThucHien"));
        chiDinh2.setThoiGianTraKetQua(localDateTime(rs, "thoiGianTraKetQua"));
        chiDinh2.setVersion(rs.getLong("version"));
        chiDinh2.setCreatedAt(localDateTime(rs, "createdAt"));
        Integer createdBy = (Integer) rs.getObject("createdBy");
        if (createdBy != null && createdBy > 0) chiDinh2.setCreatedBy(createdBy);
        chiDinh2.setUpdatedAt(localDateTime(rs, "updatedAt"));
        chiDinh2.setUpdatedBy((Integer) rs.getObject("updatedBy"));
        return chiDinh2;
    }

    private static ChiTietKetQuaXetNghiem mapKetQuaXetNghiem(ResultSet rs) throws SQLException {
        ChiTietKetQuaXetNghiem dongChiTiet = new ChiTietKetQuaXetNghiem();
        dongChiTiet.setId(rs.getInt("id"));
        dongChiTiet.setMaChiDinhDichVu(rs.getInt("maChiDinhDichVu"));
        dongChiTiet.setTenChiSo(rs.getString("tenChiSo"));
        dongChiTiet.setGiaTri(rs.getString("giaTri"));
        dongChiTiet.setDonViDo(rs.getString("donViDo"));
        dongChiTiet.setKhoangThamChieu(rs.getString("khoangThamChieu"));
        dongChiTiet.setDanhGia(rs.getString("danhGia"));
        dongChiTiet.setVersion(rs.getLong("version"));
        dongChiTiet.setCreatedAt(localDateTime(rs, "createdAt"));
        Integer createdBy = (Integer) rs.getObject("createdBy");
        if (createdBy != null && createdBy > 0) dongChiTiet.setCreatedBy(createdBy);
        dongChiTiet.setUpdatedAt(localDateTime(rs, "updatedAt"));
        dongChiTiet.setUpdatedBy((Integer) rs.getObject("updatedBy"));
        return dongChiTiet;
    }

    private static LocalDateTime localDateTime(ResultSet rs, String column) throws SQLException {
        return ResultSetDocHoTro.localDateTime(rs, column);
    }
}
