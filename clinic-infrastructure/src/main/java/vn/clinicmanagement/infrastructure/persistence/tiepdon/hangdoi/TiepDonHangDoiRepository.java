package vn.clinicmanagement.infrastructure.persistence.tiepdon.hangdoi;

import vn.clinicmanagement.application.reception.queue.PhongKhamPhongHangDoiTongHop;
import vn.clinicmanagement.application.reception.interfaces.ITiepDonHangDoiBacSiRepository;
import vn.clinicmanagement.application.reception.queue.TiepDonHangDoiMatHang;
import vn.clinicmanagement.application.reception.interfaces.ITiepDonHangDoiRepository;
import vn.clinicmanagement.application.reception.queue.TiepDonLichSuKhamMatHang;
import vn.clinicmanagement.application.reception.register.TiepDonKhamGia;
import vn.clinicmanagement.domain.common.enums.DoiTuongKham;
import vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.jdbc.JdbcExecutor;
import vn.clinicmanagement.infrastructure.persistence.jdbc.ResultSetReader;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Ghi lượt khám mới bằng JDBC và cung cấp mô hình đọc cho hàng đợi tiếp đón. */
public final class TiepDonHangDoiRepository implements ITiepDonHangDoiRepository, ITiepDonHangDoiBacSiRepository {
    public static final ZoneId PHONG_KHAM_MUI_GIO = ZoneId.of("Asia/Ho_Chi_Minh");

    private final JdbcConnectionProvider nguonKetNoiThanhVien;
    private final Clock dongHoThanhVien;

    public TiepDonHangDoiRepository(JdbcConnectionProvider connections) {
        this(connections, Clock.system(PHONG_KHAM_MUI_GIO));
    }

    public TiepDonHangDoiRepository(JdbcConnectionProvider connections, Clock clock) {
        this.nguonKetNoiThanhVien = Objects.requireNonNull(connections, "connections");
        this.dongHoThanhVien = Objects.requireNonNull(clock, "clock").withZone(PHONG_KHAM_MUI_GIO);
    }

    public Clock clock() {
        return dongHoThanhVien;
    }

    @Override
    public LuotKham dangKyLuotKham(int patientId, int facilityId, int departmentId, int roomId,
                                 String registrationType, String reason, DoiTuongKham payerType,
                                 boolean priority, int createdBy) {
        return dangKyLuotKham(patientId, facilityId, departmentId, roomId, null,
                registrationType, reason, payerType, priority, createdBy);
    }

    @Override
    public LuotKham dangKyLuotKham(int patientId, int facilityId, int departmentId, int roomId,
                                 Integer serviceId, String registrationType, String reason,
                                 DoiTuongKham payerType, boolean priority, int createdBy) {
        if (serviceId != null && serviceId > 0 && !nguonKetNoiThanhVien.isTransactionActive())
            throw new IllegalStateException("Đăng ký có dịch vụ phải lưu cùng giao dịch chốt giá.");
        return withConnection(connection -> {
            LocalDateTime nghiepVuHienTai = LocalDateTime.now(dongHoThanhVien);
            LocalDate ngayLuotKham = nghiepVuHienTai.toLocalDate();
            LocalDateTime daDangKyTai = nghiepVuHienTai;
            int soHangDoi = calculateSoThuTuTiepTheo(connection, roomId, ngayLuotKham);
            String hangDoiHienThi = String.format("%02d", soHangDoi);
            Integer daChuanHoaMaDichVu = serviceId != null && serviceId > 0 ? serviceId : null;
            String sql = "INSERT INTO LuotKham (maBenhNhan, maCoSo, maKhoa, maPhongKham, maDichVuKham, trangThai, soThuTu, "
                    + "soThuTuDisplay, ngayKham, thoiGianTiepNhan, lyDoKham, doiTuongKham, loaiDangKyKham, dnVnTien, createdBy) "
                    + "OUTPUT INSERTED.id VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
            LuotKham luotKham = new LuotKham();
            luotKham.setMaBenhNhan(patientId);
            luotKham.setMaCoSo(facilityId);
            luotKham.setMaKhoa(departmentId);
            luotKham.setMaPhongKham(roomId);
            luotKham.setMaDichVuKham(daChuanHoaMaDichVu);
            luotKham.setTrangThai(TrangThaiLuotKham.CHO_KHAM);
            luotKham.setSoThuTu(soHangDoi);
            luotKham.setSoThuTuDisplay(hangDoiHienThi);
            luotKham.setNgayKham(ngayLuotKham);
            luotKham.setThoiGianTiepNhan(daDangKyTai);
            luotKham.setLyDoKham(reason == null ? "" : reason.trim());
            luotKham.setDoiTuongKham(payerType);
            luotKham.setLoaiDangKyKham(registrationType.trim());
            luotKham.setDnVnTien(priority);
            try (PreparedStatement lenhTruyVan = connection.prepareStatement(sql)) {
                lenhTruyVan.setInt(1, patientId);
                lenhTruyVan.setInt(2, facilityId);
                lenhTruyVan.setInt(3, departmentId);
                lenhTruyVan.setInt(4, roomId);
                lenhTruyVan.setObject(5, daChuanHoaMaDichVu, Types.INTEGER);
                lenhTruyVan.setString(6, TrangThaiLuotKham.CHO_KHAM.name());
                lenhTruyVan.setInt(7, soHangDoi);
                lenhTruyVan.setString(8, hangDoiHienThi);
                lenhTruyVan.setObject(9, ngayLuotKham);
                lenhTruyVan.setTimestamp(10, Timestamp.valueOf(daDangKyTai));
                lenhTruyVan.setString(11, reason == null ? "" : reason.trim());
                lenhTruyVan.setString(12, payerType.name());
                lenhTruyVan.setString(13, registrationType.trim());
                lenhTruyVan.setBoolean(14, priority);
                lenhTruyVan.setObject(15, createdBy > 0 ? createdBy : null, Types.INTEGER);
                try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                    if (!ketQuaTruyVan.next()) throw new SQLException("Không nhận được ID lượt khám sau khi lưu.");
                    luotKham.setId(ketQuaTruyVan.getInt(1));
                }
            }
            if (daChuanHoaMaDichVu != null) {
                // Chốt giá thu phí tiêu chuẩn ngay khi đăng ký; quyền lợi BHYT được quyết toán ở viện phí.
                String sqlAnhChup = "INSERT INTO DangKyKhamGia (maLuotKham, maDichVu, tenDichVu, soLuong, donGia, createdBy) "
                        + "SELECT ?, id, tenDichVu, 1, donGia, ? FROM DanhMucDichVu WITH (HOLDLOCK) "
                        + "WHERE id=? AND hoatDong=1 AND isDeleted=0 AND loaiDichVu IN ('KHAM','KHAM_BENH')";
                try (PreparedStatement anhChup = connection.prepareStatement(sqlAnhChup)) {
                    anhChup.setInt(1, luotKham.getId()); anhChup.setInt(2, createdBy); anhChup.setInt(3, daChuanHoaMaDichVu);
                    if (anhChup.executeUpdate() != 1) throw new SQLException("Không thể chốt giá dịch vụ khám.");
                }
            }
            return luotKham;
        });
    }

    /** Đọc giá dịch vụ từ bản chụp đã ghi trong giao dịch đăng ký hiện tại. */
    @Override
    public Optional<TiepDonKhamGia> getGiaDichVuTiepDon(int visitId, int serviceId) {
        if (visitId <= 0 || serviceId <= 0 || !nguonKetNoiThanhVien.isTransactionActive()) return Optional.empty();
        String sql = "SELECT maLuotKham, maDichVu, tenDichVu, donGia FROM DangKyKhamGia "
                + "WHERE maLuotKham=? AND maDichVu=?";
        try (JdbcConnectionProvider.Lease phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setInt(1, visitId);
            lenhTruyVan.setInt(2, serviceId);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                if (!ketQuaTruyVan.next()) return Optional.empty();
                return Optional.of(new TiepDonKhamGia(ketQuaTruyVan.getInt("maLuotKham"), ketQuaTruyVan.getInt("maDichVu"),
                        ketQuaTruyVan.getString("tenDichVu"), ketQuaTruyVan.getBigDecimal("donGia")));
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể đọc giá dịch vụ đã chốt cho lượt khám.", ex);
        }
    }

    @Override
    public List<TiepDonHangDoiMatHang> getHangDoiTiepDon(LocalDate date, int facilityId, int departmentId) {
        if (facilityId <= 0 || departmentId <= 0) return List.of();
        String sql = scopedQueueSql();
        try (JdbcConnectionProvider.Lease phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setObject(1, date);
            lenhTruyVan.setInt(2, facilityId);
            lenhTruyVan.setInt(3, departmentId);
            return readDongHangDoi(lenhTruyVan);
        } catch (SQLException ex) { throw new IllegalStateException("Không thể đọc hàng đợi tiếp đón.", ex); }
    }

    @Override
    public List<TiepDonHangDoiMatHang> getHangDoiTiepDon(LocalDate fromDate, LocalDate toDate, int facilityId, int departmentId) {
        if (facilityId <= 0 || departmentId <= 0) return List.of();
        LocalDate batDau = fromDate != null ? fromDate : LocalDate.now(dongHoThanhVien);
        LocalDate ketThuc = toDate != null ? toDate : batDau;
        if (batDau.isAfter(ketThuc)) { LocalDate tmp = batDau; batDau = ketThuc; ketThuc = tmp; }
        if (batDau.equals(ketThuc)) return getHangDoiTiepDon(batDau, facilityId, departmentId);
        String sql = "SELECT l.id visitId, p.id patientId, p.maBenhNhanFormat patientCode, "
                + "CONCAT(p.ho, N' ', p.ten) patientName, r.id roomId, r.tenPhong roomName, "
                + "ISNULL(l.soThuTu,0) queueNumber, ISNULL(l.soThuTuDisplay,'') queueDisplay, l.trangThai, l.thoiGianTiepNhan, l.ngayKham "
                + "FROM LuotKham l INNER JOIN BenhNhan p ON p.id=l.maBenhNhan "
                + "LEFT JOIN PhongKham r ON r.id=l.maPhongKham "
                + "WHERE l.ngayKham>=? AND l.ngayKham<=? AND l.maCoSo=? AND l.maKhoa=? AND l.isDeleted=0 "
                + "AND l.trangThai<>'DA_HUY' AND p.isDeleted=0 "
                + "ORDER BY l.ngayKham DESC, l.dnVnTien DESC, l.soThuTu, l.id";
        try (JdbcConnectionProvider.Lease phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setObject(1, batDau);
            lenhTruyVan.setObject(2, ketThuc);
            lenhTruyVan.setInt(3, facilityId);
            lenhTruyVan.setInt(4, departmentId);
            return readDongHangDoi(lenhTruyVan);
        } catch (SQLException ex) { throw new IllegalStateException("Không thể đọc hàng đợi tiếp đón theo khoảng ngày.", ex); }
    }

    @Override
    public List<TiepDonHangDoiMatHang> getHangDoiVienPhiToanCoSo(LocalDate date, int facilityId) {
        if (date == null || facilityId <= 0) return List.of();
        String sql = facilityBillingQueueSql();
        try (JdbcConnectionProvider.Lease phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setObject(1, date);
            lenhTruyVan.setInt(2, facilityId);
            return readDongHangDoi(lenhTruyVan);
        } catch (SQLException ex) { throw new IllegalStateException("Không thể đọc danh sách lượt khám thu ngân.", ex); }
    }

    @Override
    public List<TiepDonHangDoiMatHang> getHangDoiVienPhiToanCoSo(LocalDate fromDate, LocalDate toDate, int facilityId) {
        if (facilityId <= 0) return List.of();
        LocalDate batDau = fromDate != null ? fromDate : LocalDate.now(dongHoThanhVien);
        LocalDate ketThuc = toDate != null ? toDate : batDau;
        if (batDau.isAfter(ketThuc)) { LocalDate tmp = batDau; batDau = ketThuc; ketThuc = tmp; }
        if (batDau.equals(ketThuc)) return getHangDoiVienPhiToanCoSo(batDau, facilityId);
        String sql = "SELECT l.id visitId, p.id patientId, p.maBenhNhanFormat patientCode, "
                + "CONCAT(p.ho, N' ', p.ten) patientName, r.id roomId, r.tenPhong roomName, "
                + "ISNULL(l.soThuTu,0) queueNumber, ISNULL(l.soThuTuDisplay,'') queueDisplay, l.trangThai, l.thoiGianTiepNhan, l.ngayKham "
                + "FROM LuotKham l INNER JOIN BenhNhan p ON p.id=l.maBenhNhan "
                + "LEFT JOIN PhongKham r ON r.id=l.maPhongKham "
                + "WHERE l.ngayKham>=? AND l.ngayKham<=? AND l.maCoSo=? AND l.isDeleted=0 "
                + "AND l.trangThai<>'DA_HUY' AND p.isDeleted=0 "
                + "ORDER BY l.ngayKham DESC, l.dnVnTien DESC, l.soThuTu, l.id";
        try (JdbcConnectionProvider.Lease phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setObject(1, batDau);
            lenhTruyVan.setObject(2, ketThuc);
            lenhTruyVan.setInt(3, facilityId);
            return readDongHangDoi(lenhTruyVan);
        } catch (SQLException ex) { throw new IllegalStateException("Không thể đọc danh sách lượt khám thu ngân theo khoảng ngày.", ex); }
    }

    private List<TiepDonHangDoiMatHang> readDongHangDoi(PreparedStatement ps) throws SQLException {
        try (ResultSet ketQuaTruyVan = ps.executeQuery()) {
            List<TiepDonHangDoiMatHang> cacPhanTu = new ArrayList<>();
            while (ketQuaTruyVan.next()) cacPhanTu.add(new TiepDonHangDoiMatHang(ketQuaTruyVan.getInt("visitId"), ketQuaTruyVan.getInt("patientId"),
                    ketQuaTruyVan.getString("patientCode"), ketQuaTruyVan.getString("patientName"), ketQuaTruyVan.getInt("roomId"),
                    ketQuaTruyVan.getString("roomName"), ketQuaTruyVan.getInt("queueNumber"), ketQuaTruyVan.getString("queueDisplay"),
                    ketQuaTruyVan.getString("trangThai"), localDateTime(ketQuaTruyVan, "thoiGianTiepNhan"), localDate(ketQuaTruyVan, "ngayKham")));
            return cacPhanTu;
        }
    }

    @Override
    public List<TiepDonHangDoiMatHang> getHangDoiBacSiDangHoatDong(LocalDate date, int facilityId, int departmentId) {
        if (date == null || facilityId <= 0 || departmentId <= 0) return List.of();
        String sql = activeDoctorQueueSql();
        try (JdbcConnectionProvider.Lease phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setObject(1, date);
            lenhTruyVan.setInt(2, facilityId);
            lenhTruyVan.setInt(3, departmentId);
            return readDongHangDoi(lenhTruyVan);
        } catch (SQLException ex) { throw new IllegalStateException("Không thể đọc hàng đợi bác sĩ.", ex); }
    }

    @Override
    public List<TiepDonHangDoiMatHang> getHangDoiBacSiKemLuotTon(LocalDate date, int facilityId,
                                                                         int departmentId, int carryOverDays) {
        if (date == null || facilityId <= 0 || departmentId <= 0) return List.of();
        if (carryOverDays <= 0) {
            return getHangDoiBacSiDangHoatDong(date, facilityId, departmentId);
        }
        LocalDate tuNgay = date.minusDays(carryOverDays);
        String sql = activeDoctorQueueWithCarryOverSql();
        try (JdbcConnectionProvider.Lease phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setObject(1, tuNgay);
            lenhTruyVan.setObject(2, date);
            lenhTruyVan.setInt(3, facilityId);
            lenhTruyVan.setInt(4, departmentId);
            return readDongHangDoi(lenhTruyVan);
        } catch (SQLException ex) { throw new IllegalStateException("Không thể đọc hàng đợi bác sĩ kèm lượt tồn đọng.", ex); }
    }

    @Override
    public List<PhongKhamPhongHangDoiTongHop> getTongHopPhongKhamTheoNgay(LocalDate date, int facilityId, int departmentId) {
        if (facilityId <= 0 || departmentId <= 0) return List.of();
        String sql = scopedRoomSummariesSql();
        try (JdbcConnectionProvider.Lease phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setObject(1, date);
            lenhTruyVan.setInt(2, facilityId);
            lenhTruyVan.setInt(3, departmentId);
            lenhTruyVan.setInt(4, facilityId);
            lenhTruyVan.setInt(5, departmentId);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                List<PhongKhamPhongHangDoiTongHop> cacPhanTu = new ArrayList<>();
                while (ketQuaTruyVan.next()) cacPhanTu.add(new PhongKhamPhongHangDoiTongHop(ketQuaTruyVan.getInt("roomId"), ketQuaTruyVan.getString("roomName"),
                        ketQuaTruyVan.getString("departmentName"), ketQuaTruyVan.getInt("registeredCount"), ketQuaTruyVan.getInt("waitingCount"),
                        ketQuaTruyVan.getInt("examiningCount")));
                return cacPhanTu;
            }
        } catch (SQLException ex) { throw new IllegalStateException("Không thể đọc thống kê phòng khám.", ex); }
    }

    @Override
    public List<PhongKhamPhongHangDoiTongHop> getTongHopPhongKhamToanCoSo(LocalDate date, int facilityId) {
        if (date == null || facilityId <= 0) return List.of();
        String sql = "SELECT p.id roomId, p.tenPhong roomName, k.tenKhoa departmentName, "
                + "COUNT(b.id) registeredCount, SUM(CASE WHEN b.id IS NOT NULL AND l.trangThai='CHO_KHAM' THEN 1 ELSE 0 END) waitingCount, "
                + "SUM(CASE WHEN b.id IS NOT NULL AND l.trangThai='DANG_KHAM' THEN 1 ELSE 0 END) examiningCount "
                + "FROM PhongKham p INNER JOIN Khoa k ON k.id=p.maKhoa INNER JOIN CoSo c ON c.id=k.maCoSo "
                + "LEFT JOIN LuotKham l ON l.maPhongKham=p.id AND l.ngayKham=? AND l.maCoSo=? "
                + "AND l.isDeleted=0 AND l.trangThai<>'DA_HUY' "
                + "LEFT JOIN BenhNhan b ON b.id=l.maBenhNhan AND b.isDeleted=0 "
                + "WHERE p.hoatDong=1 AND p.isDeleted=0 AND k.hoatDong=1 AND k.isDeleted=0 "
                + "AND c.hoatDong=1 AND c.isDeleted=0 AND k.maCoSo=? "
                + "GROUP BY p.id, p.tenPhong, k.tenKhoa ORDER BY k.tenKhoa, p.tenPhong";
        try (JdbcConnectionProvider.Lease phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setObject(1, date);
            lenhTruyVan.setInt(2, facilityId);
            lenhTruyVan.setInt(3, facilityId);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                List<PhongKhamPhongHangDoiTongHop> cacPhanTu = new ArrayList<>();
                while (ketQuaTruyVan.next()) cacPhanTu.add(new PhongKhamPhongHangDoiTongHop(ketQuaTruyVan.getInt("roomId"), ketQuaTruyVan.getString("roomName"),
                        ketQuaTruyVan.getString("departmentName"), ketQuaTruyVan.getInt("registeredCount"), ketQuaTruyVan.getInt("waitingCount"),
                        ketQuaTruyVan.getInt("examiningCount")));
                return cacPhanTu;
            }
        } catch (SQLException ex) { throw new IllegalStateException("Không thể đọc thống kê phòng khám toàn cơ sở.", ex); }
    }

    @Override
    public List<TiepDonLichSuKhamMatHang> getLichSuLuotKhamBenhNhan(int patientId, int facilityId, int departmentId) {
        if (patientId <= 0 || facilityId <= 0) return List.of();
        String sql = "SELECT l.id visitId, l.maBenhNhan patientId, ISNULL(r.tenPhong, N'') roomName, "
                + "ISNULL(l.soThuTu, 0) queueNumber, ISNULL(l.soThuTuDisplay, '') queueDisplay, "
                + "ISNULL(l.trangThai, '') trangThai, l.thoiGianTiepNhan, l.ngayHenTaiKham, "
                + "l.ngayKham, CASE WHEN nv.id IS NOT NULL THEN CONCAT(nv.ho, N' ', nv.ten) ELSE N'' END doctorName, "
                + "l.thoiGianKetThucKham, ISNULL(l.lyDoKham, N'') lyDoKham "
                + "FROM LuotKham l "
                + "LEFT JOIN PhongKham r ON r.id = l.maPhongKham "
                + "LEFT JOIN NhanVien nv ON nv.id = l.maBacSi "
                + "WHERE l.maBenhNhan = ? AND l.maCoSo = ? AND l.isDeleted = 0 "
                + "ORDER BY l.thoiGianTiepNhan DESC, l.id DESC";
        try (JdbcConnectionProvider.Lease phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             PreparedStatement lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setInt(1, patientId);
            lenhTruyVan.setInt(2, facilityId);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                List<TiepDonLichSuKhamMatHang> cacPhanTu = new ArrayList<>();
                while (ketQuaTruyVan.next()) {
                    cacPhanTu.add(new TiepDonLichSuKhamMatHang(
                            ketQuaTruyVan.getInt("visitId"),
                            ketQuaTruyVan.getInt("patientId"),
                            ketQuaTruyVan.getString("roomName"),
                            ketQuaTruyVan.getInt("queueNumber"),
                            ketQuaTruyVan.getString("queueDisplay"),
                            ketQuaTruyVan.getString("trangThai"),
                            localDateTime(ketQuaTruyVan, "thoiGianTiepNhan"),
                            localDate(ketQuaTruyVan, "ngayHenTaiKham"),
                            localDate(ketQuaTruyVan, "ngayKham"),
                            ketQuaTruyVan.getString("doctorName"),
                            localDateTime(ketQuaTruyVan, "thoiGianKetThucKham"),
                            ketQuaTruyVan.getString("lyDoKham")
                    ));
                }
                return cacPhanTu;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể đọc lịch sử khám của người bệnh.", ex);
        }
    }

    static String scopedQueueSql() {
        return "SELECT l.id visitId, p.id patientId, p.maBenhNhanFormat patientCode, "
                + "CONCAT(p.ho, N' ', p.ten) patientName, r.id roomId, r.tenPhong roomName, "
                + "ISNULL(l.soThuTu,0) queueNumber, ISNULL(l.soThuTuDisplay,'') queueDisplay, l.trangThai, l.thoiGianTiepNhan, l.ngayKham "
                + "FROM LuotKham l INNER JOIN BenhNhan p ON p.id=l.maBenhNhan "
                + "LEFT JOIN PhongKham r ON r.id=l.maPhongKham "
                + "WHERE l.ngayKham=? AND l.maCoSo=? AND l.maKhoa=? AND l.isDeleted=0 "
                + "AND l.trangThai<>'DA_HUY' AND p.isDeleted=0 "
                + "ORDER BY l.dnVnTien DESC, l.soThuTu, l.id";
    }

    static String facilityBillingQueueSql() {
        return "SELECT l.id visitId, p.id patientId, p.maBenhNhanFormat patientCode, "
                + "CONCAT(p.ho, N' ', p.ten) patientName, r.id roomId, r.tenPhong roomName, "
                + "ISNULL(l.soThuTu,0) queueNumber, ISNULL(l.soThuTuDisplay,'') queueDisplay, l.trangThai, l.thoiGianTiepNhan, l.ngayKham "
                + "FROM LuotKham l INNER JOIN BenhNhan p ON p.id=l.maBenhNhan "
                + "LEFT JOIN PhongKham r ON r.id=l.maPhongKham "
                + "WHERE l.ngayKham=? AND l.maCoSo=? AND l.isDeleted=0 "
                + "AND l.trangThai<>'DA_HUY' AND p.isDeleted=0 "
                + "ORDER BY l.dnVnTien DESC, l.soThuTu, l.id";
    }

    static String activeDoctorQueueSql() {
        return "SELECT l.id visitId, p.id patientId, p.maBenhNhanFormat patientCode, "
                + "CONCAT(p.ho, N' ', p.ten) patientName, r.id roomId, r.tenPhong roomName, "
                + "ISNULL(l.soThuTu,0) queueNumber, ISNULL(l.soThuTuDisplay,'') queueDisplay, l.trangThai, l.thoiGianTiepNhan, l.ngayKham "
                + "FROM LuotKham l INNER JOIN BenhNhan p ON p.id=l.maBenhNhan "
                + "LEFT JOIN PhongKham r ON r.id=l.maPhongKham "
                + "WHERE l.ngayKham=? AND l.maCoSo=? AND l.maKhoa=? AND l.isDeleted=0 "
                + "AND l.trangThai IN ('CHO_KHAM','DANG_KHAM','CHO_CLS') AND p.isDeleted=0 "
                + "ORDER BY l.dnVnTien DESC, l.soThuTu, l.id";
    }

    static String activeDoctorQueueWithCarryOverSql() {
        return "SELECT l.id visitId, p.id patientId, p.maBenhNhanFormat patientCode, "
                + "CONCAT(p.ho, N' ', p.ten) patientName, r.id roomId, r.tenPhong roomName, "
                + "ISNULL(l.soThuTu,0) queueNumber, ISNULL(l.soThuTuDisplay,'') queueDisplay, l.trangThai, l.thoiGianTiepNhan, l.ngayKham "
                + "FROM LuotKham l INNER JOIN BenhNhan p ON p.id=l.maBenhNhan "
                + "LEFT JOIN PhongKham r ON r.id=l.maPhongKham "
                + "WHERE l.ngayKham>=? AND l.ngayKham<=? AND l.maCoSo=? AND l.maKhoa=? AND l.isDeleted=0 "
                + "AND l.trangThai IN ('CHO_KHAM','DANG_KHAM','CHO_CLS') AND p.isDeleted=0 "
                + "ORDER BY l.ngayKham DESC, l.dnVnTien DESC, l.soThuTu, l.id";
    }

    static String scopedRoomSummariesSql() {
        return "SELECT p.id roomId, p.tenPhong roomName, k.tenKhoa departmentName, "
                + "COUNT(b.id) registeredCount, SUM(CASE WHEN b.id IS NOT NULL AND l.trangThai='CHO_KHAM' THEN 1 ELSE 0 END) waitingCount, "
                + "SUM(CASE WHEN b.id IS NOT NULL AND l.trangThai='DANG_KHAM' THEN 1 ELSE 0 END) examiningCount "
                + "FROM PhongKham p INNER JOIN Khoa k ON k.id=p.maKhoa INNER JOIN CoSo c ON c.id=k.maCoSo "
                + "LEFT JOIN LuotKham l ON l.maPhongKham=p.id AND l.ngayKham=? AND l.maCoSo=? AND l.maKhoa=? "
                + "AND l.isDeleted=0 AND l.trangThai<>'DA_HUY' "
                + "LEFT JOIN BenhNhan b ON b.id=l.maBenhNhan AND b.isDeleted=0 "
                + "WHERE p.hoatDong=1 AND p.isDeleted=0 AND k.hoatDong=1 AND k.isDeleted=0 "
                + "AND c.hoatDong=1 AND c.isDeleted=0 AND k.maCoSo=? AND k.id=? "
                + "GROUP BY p.id, p.tenPhong, k.tenKhoa ORDER BY k.tenKhoa, p.tenPhong";
    }

    public static int calculateSoThuTuTiepTheo(Connection connection, int roomId, LocalDate date) throws SQLException {
        String sql = "SELECT ISNULL(MAX(soThuTu), 0) + 1 FROM LuotKham WITH (UPDLOCK, HOLDLOCK) "
                + "WHERE maPhongKham=? AND ngayKham=? AND isDeleted=0";
        try (PreparedStatement lenhTruyVan = connection.prepareStatement(sql)) {
            lenhTruyVan.setInt(1, roomId);
            lenhTruyVan.setObject(2, date);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                if (!ketQuaTruyVan.next()) throw new SQLException("Không cấp được số thứ tự phòng khám.");
                return ketQuaTruyVan.getInt(1);
            }
        }
    }

    private <T> T withConnection(SqlWork<T> work) {
        return JdbcExecutor.withConnection(nguonKetNoiThanhVien, work::execute, "Lỗi ghi hàng đợi tiếp đón.");
    }

    private static LocalDateTime localDateTime(ResultSet rs, String column) throws SQLException {
        return ResultSetReader.localDateTime(rs, column);
    }

    private static LocalDate localDate(ResultSet rs, String column) throws SQLException {
        return ResultSetReader.localDate(rs, column);
    }

    @FunctionalInterface private interface SqlWork<T> { T execute(Connection connection) throws SQLException; }
}
