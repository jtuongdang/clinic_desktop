package vn.clinicmanagement.infrastructure.persistence.khambenh.hangdoi;

import vn.clinicmanagement.application.examination.interfaces.IKhamBenhThaoTacHangDoiRepository;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.jdbc.ResultSetReader;

import java.sql.Connection;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/** Triển khai SQL Server cho các thao tác ngữ cảnh trên hàng đợi Khám Bệnh & Buồng giường nội trú. */
public final class KhamBenhThaoTacHangDoiRepository implements IKhamBenhThaoTacHangDoiRepository {

    private static final ZoneId NGHIEP_VU_MUI_GIO = ZoneId.of("Asia/Ho_Chi_Minh");

    private final JdbcConnectionProvider nguonKetNoiThanhVien;

    public KhamBenhThaoTacHangDoiRepository(JdbcConnectionProvider connections) {
        this.nguonKetNoiThanhVien = Objects.requireNonNull(connections, "connections");
    }

    private boolean existsInScope(String sql, int... ids) {
        try (var connection = nguonKetNoiThanhVien.acquire();
             var statement = connection.connection().prepareStatement(sql)) {
            for (int i = 0; i < ids.length; i++) statement.setInt(i + 1, ids[i]);
            try (var rows = statement.executeQuery()) { return rows.next(); }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể kiểm tra phạm vi dữ liệu.", ex);
        }
    }

    @Override
    public boolean isLuotKhamCuaBacSi(int visitId, int facilityId, int employeeId) {
        return existsInScope("SELECT 1 FROM dbo.LuotKham WHERE id=? AND maCoSo=? AND maBacSi=? AND isDeleted=0",
                visitId, facilityId, employeeId);
    }

    @Override
    public boolean nhanLuotChuaPhanCong(int visitId, int facilityId, int departmentId, int doctorId) {
        String sql = "UPDATE dbo.LuotKham SET maBacSi=?, updatedAt=SYSUTCDATETIME(), updatedBy=?, version=version+1 "
                + "WHERE id=? AND maCoSo=? AND maKhoa=? AND maBacSi IS NULL AND trangThai='CHO_KHAM' AND isDeleted=0";
        try (var lease = nguonKetNoiThanhVien.acquire(); var ps = lease.connection().prepareStatement(sql)) {
            ps.setInt(1, doctorId); ps.setInt(2, doctorId); ps.setInt(3, visitId); ps.setInt(4, facilityId); ps.setInt(5, departmentId);
            return ps.executeUpdate() == 1;
        } catch (SQLException ex) {
            throw new IllegalStateException("Không nhận được lượt khám.", ex);
        }
    }

    @Override
    public boolean isBenhNhanCuaBacSi(int patientId, int facilityId, int employeeId) {
        return existsInScope("SELECT 1 FROM dbo.LuotKham WHERE maBenhNhan=? AND maCoSo=? AND maBacSi=? AND isDeleted=0",
                patientId, facilityId, employeeId);
    }

    @Override
    public boolean isLuotKhamTrongPhamVi(int visitId, int facilityId, int departmentId) {
        return existsInScope("SELECT 1 FROM dbo.LuotKham WHERE id=? AND maCoSo=? AND (?=0 OR maKhoa=?) AND isDeleted=0",
                visitId, facilityId, departmentId, departmentId);
    }

    @Override
    public boolean isBenhNhanTrongPhamVi(int patientId, int facilityId, int departmentId) {
        return existsInScope("SELECT 1 FROM dbo.LuotKham WHERE maBenhNhan=? AND maCoSo=? AND (?=0 OR maKhoa=?) AND isDeleted=0",
                patientId, facilityId, departmentId, departmentId);
    }

    @Override
    public boolean isBenhNhanCuaLuotKham(int patientId, int visitId, int facilityId, int departmentId) {
        return existsInScope("SELECT 1 FROM dbo.LuotKham WHERE maBenhNhan=? AND id=? AND maCoSo=? AND (?=0 OR maKhoa=?) AND isDeleted=0",
                patientId, visitId, facilityId, departmentId, departmentId);
    }

    @Override
    public void goiBenhNhanVaoPhong(int visitId, int facilityId, int actorId) {
        new GoiLuotKhamJdbc(nguonKetNoiThanhVien).daChon(visitId,facilityId,actorId,null);
    }
    @Override
    public void goiBenhNhanVaoPhong(int visitId,
            vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh auth) {
        new GoiLuotKhamJdbc(nguonKetNoiThanhVien).daChon(visitId,auth.idCoSo(),auth.idNhanVien(),auth);
    }
    @Override
    public List<BacSiHangDoi> getBacSiGoiKham(int facility,int department,int room) {
        return new GoiLuotKhamJdbc(nguonKetNoiThanhVien).bacSi(facility,department,room);
    }
    @Override
    public java.util.Optional<LuotDuocGoi> goiLuotTiepTheo(
            vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh auth,
            int room,int doctor,boolean assignedOnly,int department) {
        return new GoiLuotKhamJdbc(nguonKetNoiThanhVien).tiepTheo(auth,room,doctor,assignedOnly,department);
    }

    // chuyển lượt khám sang hom nay
    @Override
    public CarryOverResult chuyenLuotKhamVeHomNay(int visitId, int facilityId, int actorId) {
        if (visitId <= 0 || facilityId <= 0) {
            throw new IllegalArgumentException("Lượt khám không hợp lệ.");
        }
        LocalDate homNay = LocalDate.now(NGHIEP_VU_MUI_GIO);
        LocalDateTime hienTai = LocalDateTime.now(NGHIEP_VU_MUI_GIO);
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire()) {
            Connection c = phienMuonKetNoi.connection();
            boolean truocTuDongXacNhanGiaoDich = c.getAutoCommit();
            if (truocTuDongXacNhanGiaoDich) {
                c.setAutoCommit(false);
            }
            try {
                Integer maPhong = null;
                LocalDate ngayHienTaiLuotKham = null;
                String trangThai2 = "";
                int hienTaiHangDoi = 0;
                String hienTaiHienThi = "";

                String sqlChon = """
                        SELECT maPhongKham, ngayKham, ISNULL(trangThai, N'') AS trangThai,
                               ISNULL(soThuTu, 0) AS soThuTu, ISNULL(soThuTuDisplay, '') AS soThuTuDisplay
                        FROM dbo.LuotKham WITH (UPDLOCK, HOLDLOCK)
                        WHERE id = ? AND maCoSo = ? AND isDeleted = 0
                        """;
                try (var lenhTruyVan = c.prepareStatement(sqlChon)) {
                    lenhTruyVan.setInt(1, visitId);
                    lenhTruyVan.setInt(2, facilityId);
                    try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                        if (!ketQuaTruyVan.next()) {
                            throw new IllegalStateException("Không tìm thấy lượt khám cần chuyển.");
                        }
                        int r = ketQuaTruyVan.getInt("maPhongKham");
                        if (!ketQuaTruyVan.wasNull() && r > 0) {
                            maPhong = r;
                        }
                        Date d = ketQuaTruyVan.getDate("ngayKham");
                        ngayHienTaiLuotKham = d != null ? d.toLocalDate() : null;
                        trangThai2 = text(ketQuaTruyVan, "trangThai").trim().toUpperCase(Locale.ROOT);
                        hienTaiHangDoi = ketQuaTruyVan.getInt("soThuTu");
                        hienTaiHienThi = text(ketQuaTruyVan, "soThuTuDisplay");
                    }
                }

                if ("DA_KHAM".equals(trangThai2) || "KET_LUAN".equals(trangThai2)
                        || "HOAN_THANH".equals(trangThai2) || "HOAN_TAT".equals(trangThai2)
                        || "DA_HUY".equals(trangThai2)) {
                    throw new IllegalStateException("Chỉ có thể chuyển các lượt khám chưa hoàn thành sang hôm nay.");
                }

                if (homNay.equals(ngayHienTaiLuotKham)) {
                    if (truocTuDongXacNhanGiaoDich) {
                        c.commit();
                    }
                    // trả về giá trị hiện tại mà không thay đổi gì
                    return new CarryOverResult(visitId, homNay, hienTaiHangDoi,
                            hienTaiHienThi.isBlank() ? String.valueOf(hienTaiHangDoi) : hienTaiHienThi, true);
                }

                int keTiepHangDoi;
                String sqlKeTiepHangDoi = maPhong != null
                        ? "SELECT ISNULL(MAX(soThuTu), 0) + 1 FROM dbo.LuotKham WITH (UPDLOCK, HOLDLOCK) "
                          + "WHERE maPhongKham = ? AND ngayKham = ? AND isDeleted = 0"
                        : "SELECT ISNULL(MAX(soThuTu), 0) + 1 FROM dbo.LuotKham WITH (UPDLOCK, HOLDLOCK) "
                          + "WHERE maCoSo = ? AND ngayKham = ? AND isDeleted = 0";
                try (var lenhTruyVan = c.prepareStatement(sqlKeTiepHangDoi)) {
                    lenhTruyVan.setInt(1, maPhong != null ? maPhong : facilityId);
                    lenhTruyVan.setObject(2, homNay);
                    try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                        keTiepHangDoi = ketQuaTruyVan.next() ? ketQuaTruyVan.getInt(1) : 1;
                    }
                }
                String keTiepHienThi = keTiepHangDoi < 10 ? "0" + keTiepHangDoi : String.valueOf(keTiepHangDoi);

                String sqlCapNhat = """
                        UPDATE dbo.LuotKham
                        SET ngayKham = ?, soThuTu = ?, soThuTuDisplay = ?,
                            thoiGianTiepNhan = ?, updatedAt = SYSUTCDATETIME(), updatedBy = ?
                        WHERE id = ? AND maCoSo = ? AND isDeleted = 0
                        """;
                try (var lenhTruyVan = c.prepareStatement(sqlCapNhat)) {
                    lenhTruyVan.setObject(1, homNay);
                    lenhTruyVan.setInt(2, keTiepHangDoi);
                    lenhTruyVan.setString(3, keTiepHienThi);
                    lenhTruyVan.setTimestamp(4, Timestamp.valueOf(hienTai));
                    lenhTruyVan.setInt(5, actorId);
                    lenhTruyVan.setInt(6, visitId);
                    lenhTruyVan.setInt(7, facilityId);
                    lenhTruyVan.executeUpdate();
                }

                if (truocTuDongXacNhanGiaoDich) {
                    c.commit();
                }
                return new CarryOverResult(visitId, homNay, keTiepHangDoi, keTiepHienThi, false);
            } catch (Exception ex) {
                if (truocTuDongXacNhanGiaoDich) {
                    try { c.rollback(); } catch (SQLException ignored) {}
                }
                if (ex instanceof RuntimeException lucChay) throw lucChay;
                throw new IllegalStateException("Không thể chuyển lượt khám sang hôm nay.", ex);
            } finally {
                if (truocTuDongXacNhanGiaoDich) {
                    try { c.setAutoCommit(true); } catch (SQLException ignored) {}
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể chuyển lượt khám sang hôm nay.", ex);
        }
    }

    @Override
    public void datLichTaiKham(int visitId, int patientId, int doctorId, int facilityId, LocalDateTime date, String reason) {
        String sql = """
                INSERT INTO dbo.LichHen (maBenhNhan, maBacSi, maCoSo, maKhoa, thoiGianBatDau, thoiGianKetThuc, trangThai, lyDo, nguonDat, createdBy)
                SELECT maBenhNhan, maBacSi, maCoSo, maKhoa, ?, ?, 'CHO_XAC_NHAN', ?, 'BAC_SI', ?
                FROM dbo.LuotKham WHERE id=? AND maBenhNhan=? AND maCoSo=? AND maBacSi=? AND isDeleted=0
                """;
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {

            lenhTruyVan.setTimestamp(1, Timestamp.valueOf(date));
            lenhTruyVan.setTimestamp(2, Timestamp.valueOf(date.plusMinutes(30)));
            lenhTruyVan.setString(3, reason);
            lenhTruyVan.setInt(4, doctorId);
            lenhTruyVan.setInt(5, visitId);
            lenhTruyVan.setInt(6, patientId);
            lenhTruyVan.setInt(7, facilityId);
            lenhTruyVan.setInt(8, doctorId);
            if (lenhTruyVan.executeUpdate() != 1) {
                throw new SecurityException("Lượt khám nằm ngoài phạm vi bác sĩ được phân công.");
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể đặt lịch hẹn tái khám.", ex);
        }
    }

    @Override
    public GuardianInfo getThongTinNguoiGiamHo(int patientId) {
        String sql = "SELECT ISNULL(nguoiLienHeTen, N'') ten, ISNULL(nguoiLienHeDienThoai, N'') sdt FROM dbo.BenhNhan WHERE id = ? AND isDeleted = 0";
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setInt(1, patientId);
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                if (ketQuaTruyVan.next()) {
                    return new GuardianInfo(text(ketQuaTruyVan, "ten"), text(ketQuaTruyVan, "sdt"));
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải thông tin người liên hệ.", ex);
        }
        return new GuardianInfo("", "");
    }

    @Override
    public void updateThongTinNguoiGiamHo(int patientId, GuardianInfo info, int actorId) {
        String sql = "UPDATE dbo.BenhNhan SET nguoiLienHeTen = ?, nguoiLienHeDienThoai = ?, updatedAt = SYSUTCDATETIME(), updatedBy = ? WHERE id = ? AND isDeleted = 0";
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setString(1, info.tenNguoiLienHe());
            lenhTruyVan.setString(2, info.soDienThoaiLienHe());
            lenhTruyVan.setInt(3, actorId);
            lenhTruyVan.setInt(4, patientId);
            lenhTruyVan.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể cập nhật thông tin bố, mẹ, người nhà.", ex);
        }
    }

    @Override
    public String getGhiChuLuotKham(int visitId) {
        String sql = "SELECT ISNULL(loiDanBacSi, N'') note FROM dbo.LuotKham WHERE id = ? AND isDeleted = 0";
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setInt(1, visitId);
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                if (ketQuaTruyVan.next()) return text(ketQuaTruyVan, "note");
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải thông tin ghi chú.", ex);
        }
        return "";
    }

    @Override
    public void updateGhiChuLuotKham(int visitId, String note, int actorId) {
        String sql = "UPDATE dbo.LuotKham SET loiDanBacSi = ?, updatedAt = SYSUTCDATETIME(), updatedBy = ? WHERE id = ? AND isDeleted = 0";
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setString(1, note);
            lenhTruyVan.setInt(2, actorId);
            lenhTruyVan.setInt(3, visitId);
            lenhTruyVan.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể lưu ghi chú lượt khám.", ex);
        }
    }

    @Override
    public List<ReexamHistoryRow> getLichSuTaiKham(int patientId, int facilityId) {
        return getLichSuTaiKhamTheoKhoa(patientId, facilityId, null);
    }

    @Override
    public List<ReexamHistoryRow> getLichSuTaiKhamTrongPhamVi(int patientId, int facilityId, int departmentId) {
        return getLichSuTaiKhamTheoKhoa(patientId, facilityId, departmentId == 0 ? null : departmentId);
    }

    private List<ReexamHistoryRow> getLichSuTaiKhamTheoKhoa(int patientId, int facilityId, Integer departmentId) {
        String sql = """
                SELECT l.id, CAST(l.id AS VARCHAR(20)) maLuotKham,
                       l.thoiGianTiepNhan,
                       ISNULL(pk.tenPhong, N'') tenPhong,
                       ISNULL((SELECT TOP 1 cd.chanDoanText FROM dbo.ChanDoan cd WHERE cd.maLuotKham = l.id AND cd.isDeleted = 0 ORDER BY cd.laChinh DESC, cd.id), N'') diagnosis,
                       ISNULL(l.trangThai, N'') trangThai
                FROM dbo.LuotKham l
                LEFT JOIN dbo.PhongKham pk ON pk.id = l.maPhongKham
                WHERE l.maBenhNhan = ? AND l.maCoSo = ? AND l.isDeleted = 0
                """ + (departmentId == null ? "" : " AND l.maKhoa = ?") + " ORDER BY l.thoiGianTiepNhan DESC, l.id DESC";
        List<ReexamHistoryRow> cacDong = new ArrayList<>();
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setInt(1, patientId);
            lenhTruyVan.setInt(2, facilityId);
            if (departmentId != null) lenhTruyVan.setInt(3, departmentId);
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    cacDong.add(new ReexamHistoryRow(
                            ketQuaTruyVan.getInt("id"),
                            text(ketQuaTruyVan, "maLuotKham"),
                            ts(ketQuaTruyVan, "thoiGianTiepNhan"),
                            text(ketQuaTruyVan, "tenPhong"),
                            text(ketQuaTruyVan, "diagnosis"),
                            text(ketQuaTruyVan, "trangThai")
                    ));
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải lịch sử khám lại.", ex);
        }
        return List.copyOf(cacDong);
    }

    @Override
    public PatientCardData getThongTinTheBenhNhan(int visitId, int facilityId) {
        String sql = """
                SELECT l.id, CAST(l.id AS VARCHAR(20)) maLuotKham,
                       ISNULL(b.maBenhNhanFormat, CAST(b.id AS VARCHAR(20))) maBenhNhan,
                       b.ho + N' ' + b.ten AS patientName, b.ngaySinh,
                       ISNULL(b.gioiTinh, N'') gioiTinh, ISNULL(b.dienThoai, N'') dienThoai,
                       ISNULL(b.diaChi, N'') diaChi,
                       ISNULL(k.tenKhoa, N'Khoa Khám Bệnh') tenKhoa,
                       ISNULL(pk.tenPhong, N'') tenPhong,
                       ISNULL(l.doiTuongKham, N'THU_PHI') doiTuongKham,
                       ISNULL((SELECT TOP 1 bh.soBaoHiem FROM dbo.BaoHiem bh WHERE bh.maBenhNhan = b.id AND bh.isDeleted = 0 ORDER BY bh.id DESC), N'') soThe,
                       l.thoiGianTiepNhan
                FROM dbo.LuotKham l
                JOIN dbo.BenhNhan b ON b.id = l.maBenhNhan
                LEFT JOIN dbo.Khoa k ON k.id = l.maKhoa
                LEFT JOIN dbo.PhongKham pk ON pk.id = l.maPhongKham
                WHERE l.id = ? AND l.maCoSo = ? AND l.isDeleted = 0
                """;
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setInt(1, visitId);
            lenhTruyVan.setInt(2, facilityId);
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                if (ketQuaTruyVan.next()) {
                    Date ngaySinh2 = ketQuaTruyVan.getDate("ngaySinh");
                    return new PatientCardData(
                            ketQuaTruyVan.getInt("id"),
                            text(ketQuaTruyVan, "maLuotKham"),
                            text(ketQuaTruyVan, "maBenhNhan"),
                            text(ketQuaTruyVan, "patientName"),
                            ngaySinh2 != null ? ngaySinh2.toLocalDate() : null,
                            text(ketQuaTruyVan, "gioiTinh"),
                            text(ketQuaTruyVan, "dienThoai"),
                            text(ketQuaTruyVan, "diaChi"),
                            text(ketQuaTruyVan, "tenKhoa"),
                            text(ketQuaTruyVan, "tenPhong"),
                            text(ketQuaTruyVan, "doiTuongKham"),
                            text(ketQuaTruyVan, "soThe"),
                            ts(ketQuaTruyVan, "thoiGianTiepNhan")
                    );
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải thông tin thẻ/vòng tay bệnh nhân.", ex);
        }
        return null;
    }

    @Override
    public void doiDoiTuongLuotKham(int visitId, String subjectType, int actorId) {
        if ("BHYT".equals(subjectType) && !existsInScope("SELECT 1 FROM dbo.LuotKham l JOIN dbo.BaoHiem b ON b.maBenhNhan=l.maBenhNhan AND b.isDeleted=0 "
                + "WHERE l.id=? AND l.isDeleted=0 AND ISNULL(b.loaiBaoHiem,'BHYT')='BHYT' AND b.mucHuong>0 AND (b.ngayBatDau IS NULL OR b.ngayBatDau<=l.ngayKham) AND b.ngayHetHan>=l.ngayKham", visitId)) {
            throw new IllegalStateException("Bệnh nhân chưa có thẻ BHYT còn hiệu lực vào ngày khám.");
        }
        if (existsInScope("SELECT 1 FROM dbo.HoaDon WHERE maLuotKham=? AND isDeleted=0 AND trangThai<>'DA_HUY' AND daThanhToan>0", visitId)) {
            throw new IllegalStateException("Lượt khám đã thu tiền. Hãy đổi đối tượng từng dòng tại Thu ngân để tính lại phần hoàn hoặc thu thêm.");
        }
        String sql = "UPDATE dbo.LuotKham SET doiTuongKham = ?, updatedAt = SYSUTCDATETIME(), updatedBy = ? WHERE id = ? AND isDeleted = 0";
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setString(1, "YEU_CAU".equals(subjectType) ? "DICH_VU_YEU_CAU" : subjectType);
            lenhTruyVan.setInt(2, actorId);
            lenhTruyVan.setInt(3, visitId);
            lenhTruyVan.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể đổi đối tượng khám.", ex);
        }
    }

    @Override
    public EmrSyncSummary syncTomTatBenhAn(int visitId, int facilityId, int actorId) {
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire()) {
            var c = phienMuonKetNoi.connection();
            int sinhHieu = demTheoLuotKham(c, "SELECT COUNT(*) FROM dbo.SinhHieu WHERE maLuotKham = ? AND isDeleted = 0", visitId);
            int diags = demTheoLuotKham(c, "SELECT COUNT(*) FROM dbo.ChanDoan WHERE maLuotKham = ? AND isDeleted = 0", visitId);
            int cacChiDinh = demTheoLuotKham(c, "SELECT COUNT(*) FROM dbo.ChiDinhDichVu WHERE maLuotKham = ? AND isDeleted = 0", visitId);
            int rxs = demTheoLuotKham(c, "SELECT COUNT(*) FROM dbo.DonThuoc WHERE maLuotKham = ? AND isDeleted = 0", visitId);
            try (var up = c.prepareStatement("UPDATE dbo.LuotKham SET updatedAt = SYSUTCDATETIME(), updatedBy = ? WHERE id = ? AND maCoSo = ? AND isDeleted = 0")) {
                up.setInt(1, actorId);
                up.setInt(2, visitId);
                up.setInt(3, facilityId);
                up.executeUpdate();
            }
            return new EmrSyncSummary(visitId, sinhHieu, diags, cacChiDinh, rxs, LocalDateTime.now());
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể đồng bộ dữ liệu EMR.", ex);
        }
    }

    @Override
    public List<InpatientAdmissionRow> getDanhSachLuotNhapVien(int facilityId) {
        String sql = """
                SELECT l.id, CAST(l.id AS VARCHAR(20)) maLuotKham,
                       ISNULL(b.maBenhNhanFormat, CAST(b.id AS VARCHAR(20))) maBenhNhan,
                       b.ho + N' ' + b.ten AS patientName,
                       ISNULL(b.gioiTinh, N'') gioiTinh,
                       ISNULL(k.tenKhoa, N'Khoa Nội Trú') tenKhoa,
                       ISNULL(l.huongDieuTri, N'') huongDieuTri,
                       CASE WHEN pg.dangSuDung=1 THEN CONCAT(N'Buồng: ',pg.tenBuong,N' | Giường: ',pg.maGiuong,
                           CASE WHEN NULLIF(pg.ghiChu,N'') IS NULL THEN N'' ELSE CONCAT(N' (',pg.ghiChu,N')') END)
                           ELSE N'' END bedInfo,
                       l.thoiGianTiepNhan
                FROM dbo.LuotKham l
                JOIN dbo.BenhNhan b ON b.id = l.maBenhNhan
                LEFT JOIN dbo.Khoa k ON k.id = l.maKhoa
                LEFT JOIN dbo.PhanGiuongNoiTru pg ON pg.maLuotKham=l.id
                WHERE l.maCoSo = ? AND l.isDeleted = 0 AND l.trangThai<>'DA_HUY'
                  AND (l.huongXuTri = 'NHAP_VIEN_NOI_TRU' OR l.hinhThucDieuTri = 'NOI_TRU')
                ORDER BY l.thoiGianTiepNhan DESC, l.id DESC
                """;
        List<InpatientAdmissionRow> danhSach = new ArrayList<>();
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setInt(1, facilityId);
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    danhSach.add(new InpatientAdmissionRow(
                            ketQuaTruyVan.getInt("id"),
                            text(ketQuaTruyVan, "maLuotKham"),
                            text(ketQuaTruyVan, "maBenhNhan"),
                            text(ketQuaTruyVan, "patientName"),
                            text(ketQuaTruyVan, "gioiTinh"),
                            text(ketQuaTruyVan, "tenKhoa"),
                            text(ketQuaTruyVan, "huongDieuTri"),
                            text(ketQuaTruyVan, "bedInfo"),
                            ts(ketQuaTruyVan, "thoiGianTiepNhan")
                    ));
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải danh sách nhập viện nội trú.", ex);
        }
        return List.copyOf(danhSach);
    }

    @Override
    public void setGiuongNoiTru(int visitId, String wardName, String bedCode, String note, int actorId) {
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement("SELECT maCoSo FROM dbo.LuotKham WHERE id=? AND isDeleted=0")) {
            lenhTruyVan.setInt(1, visitId);
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                if (!ketQuaTruyVan.next()) throw new IllegalArgumentException("Không tìm thấy lượt khám.");
                setGiuongNoiTru(visitId, ketQuaTruyVan.getInt(1), wardName, bedCode, note, actorId);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tìm cơ sở của lượt khám.", ex);
        }
    }

    @Override
    public void setGiuongNoiTru(int visitId, int facilityId, String wardName, String bedCode, String note, int actorId) {
        String buongBenh = Objects.toString(wardName, "").strip().replaceAll("\\s+", " ");
        String giuong = Objects.toString(bedCode, "").strip().replaceAll("\\s+", " ").toUpperCase(Locale.ROOT);
        String cacChiTiet = Objects.toString(note, "").strip();
        if (buongBenh.isEmpty() || buongBenh.length()>120 || giuong.isEmpty() || giuong.length()>50 || cacChiTiet.length()>500) {
            throw new IllegalArgumentException("Nhập buồng (tối đa 120 ký tự), giường (50 ký tự) và ghi chú (500 ký tự).");
        }
        saveGiuongNoiTru(visitId, facilityId, actorId, buongBenh, giuong, cacChiTiet);
    }

    @Override
    public void releaseGiuongNoiTru(int visitId, int facilityId, int actorId) {
        saveGiuongNoiTru(visitId, facilityId, actorId, null, null, null);
    }

    private void saveGiuongNoiTru(int visitId, int facilityId, int actorId, String ward, String bed, String note) {
        if (visitId<=0 || facilityId<=0 || actorId<=0) throw new IllegalArgumentException("Thông tin lượt khám không hợp lệ.");
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire()) {
            var c = phienMuonKetNoi.connection();
            boolean cacCaNhanGiaoDich = c.getAutoCommit();
            java.sql.Savepoint savepoint = null;
            if (cacCaNhanGiaoDich) c.setAutoCommit(false);
            else savepoint = c.setSavepoint();
            try {
                // Serialize assignments within the facility, including concurrent claims on an empty bed.
                try (var khoa2 = c.prepareStatement("SELECT id FROM dbo.CoSo WITH (UPDLOCK,HOLDLOCK) WHERE id=? AND hoatDong=1 AND isDeleted=0")) {
                    khoa2.setInt(1, facilityId);
                    khoa2.setQueryTimeout(10);
                    try (var ketQuaTruyVan = khoa2.executeQuery()) {
                        if (!ketQuaTruyVan.next()) throw new IllegalStateException("Cơ sở không còn hoạt động.");
                    }
                }
                int khoa3;
                String sqlLuotKham = """
                        SELECT l.maKhoa FROM dbo.LuotKham l WITH (UPDLOCK,HOLDLOCK)
                        WHERE l.id=? AND l.maCoSo=? AND l.isDeleted=0 AND l.trangThai<>'DA_HUY'
                          AND (l.huongXuTri='NHAP_VIEN_NOI_TRU' OR l.hinhThucDieuTri='NOI_TRU')
                          AND EXISTS (
                            SELECT 1 FROM dbo.NhanVien nv
                            JOIN dbo.PhanQuyenCoSo pq ON pq.maNhanVien=nv.id AND pq.maCoSo=l.maCoSo AND pq.isDeleted=0
                            JOIN dbo.NhanVienVaiTro nvt ON nvt.maNhanVien=nv.id AND nvt.isDeleted=0
                            JOIN dbo.VaiTro vt ON vt.id=nvt.maVaiTro AND vt.isDeleted=0
                            WHERE nv.id=? AND nv.hoatDong=1 AND nv.isDeleted=0
                              AND (vt.tenVaiTro='ADMIN' OR (vt.tenVaiTro='DOCTOR' AND EXISTS (
                                SELECT 1 FROM dbo.NhanVienKhoa nk WHERE nk.maNhanVien=nv.id AND nk.maKhoa=l.maKhoa AND nk.isDeleted=0))))
                        """;
                try (var lenhTruyVan = c.prepareStatement(sqlLuotKham)) {
                    lenhTruyVan.setInt(1,visitId); lenhTruyVan.setInt(2,facilityId); lenhTruyVan.setInt(3,actorId);
                    try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                        if (!ketQuaTruyVan.next()) throw new IllegalStateException("Lượt khám không thuộc phạm vi được phân giường hoặc chưa có chỉ định nhập viện.");
                        khoa3 = ketQuaTruyVan.getInt(1);
                    }
                }
                if (ward == null) {
                    try (var lenhTruyVan = c.prepareStatement("UPDATE dbo.PhanGiuongNoiTru SET dangSuDung=0,updatedAt=SYSUTCDATETIME(),updatedBy=? WHERE maLuotKham=?")) {
                        lenhTruyVan.setInt(1,actorId); lenhTruyVan.setInt(2,visitId); lenhTruyVan.executeUpdate();
                    }
                } else {
                    String occupiedSql = """
                            SELECT 1 FROM dbo.PhanGiuongNoiTru pg JOIN dbo.LuotKham l ON l.id=pg.maLuotKham
                            WHERE l.maCoSo=? AND l.maKhoa=? AND l.isDeleted=0 AND l.trangThai<>'DA_HUY'
                              AND (l.huongXuTri='NHAP_VIEN_NOI_TRU' OR l.hinhThucDieuTri='NOI_TRU')
                              AND pg.dangSuDung=1 AND pg.tenBuong=? AND pg.maGiuong=? AND pg.maLuotKham<>?
                            """;
                    try (var lenhTruyVan = c.prepareStatement(occupiedSql)) {
                        lenhTruyVan.setInt(1,facilityId); lenhTruyVan.setInt(2,khoa3); lenhTruyVan.setString(3,ward); lenhTruyVan.setString(4,bed); lenhTruyVan.setInt(5,visitId);
                        try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                            if (ketQuaTruyVan.next()) throw new IllegalStateException("Giường này đang được bệnh nhân khác sử dụng trong khoa.");
                        }
                    }
                    String sqlLuu = """
                            UPDATE dbo.PhanGiuongNoiTru SET tenBuong=?,maGiuong=?,ghiChu=?,dangSuDung=1,
                                updatedAt=SYSUTCDATETIME(),updatedBy=? WHERE maLuotKham=?;
                            IF @@ROWCOUNT=0 INSERT dbo.PhanGiuongNoiTru(tenBuong,maGiuong,ghiChu,updatedBy,maLuotKham)
                                VALUES(?,?,?,?,?);
                            """;
                    try (var lenhTruyVan = c.prepareStatement(sqlLuu)) {
                        for (int doLech : new int[]{0,5}) {
                            lenhTruyVan.setString(doLech+1,ward); lenhTruyVan.setString(doLech+2,bed); lenhTruyVan.setString(doLech+3,note);
                            lenhTruyVan.setInt(doLech+4,actorId); lenhTruyVan.setInt(doLech+5,visitId);
                        }
                        lenhTruyVan.executeUpdate();
                    }
                }
                if (cacCaNhanGiaoDich) c.commit();
            } catch (SQLException | RuntimeException ex) {
                if (cacCaNhanGiaoDich) c.rollback();
                else c.rollback(savepoint);
                throw ex;
            } finally {
                if (cacCaNhanGiaoDich) c.setAutoCommit(true);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể lưu phân giường nội trú.", ex);
        }
    }

    private static int demTheoLuotKham(java.sql.Connection c, String sql, int visitId) throws SQLException {
        try (var lenhTruyVan = c.prepareStatement(sql)) {
            lenhTruyVan.setInt(1, visitId);
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                return ketQuaTruyVan.next() ? ketQuaTruyVan.getInt(1) : 0;
            }
        }
    }

    private static String text(ResultSet rs, String col) throws SQLException {
        return ResultSetReader.text(rs, col);
    }

    private static LocalDateTime ts(ResultSet rs, String col) throws SQLException {
        return ResultSetReader.localDateTime(rs, col);
    }
}
