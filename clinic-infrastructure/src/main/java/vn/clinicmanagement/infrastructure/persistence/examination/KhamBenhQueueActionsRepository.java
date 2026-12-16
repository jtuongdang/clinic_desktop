package vn.clinicmanagement.infrastructure.persistence.examination;

import vn.clinicmanagement.application.examination.KhamBenhQueueActionsPort;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.support.ResultSetDocHoTro;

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
public final class KhamBenhQueueActionsRepository implements KhamBenhQueueActionsPort {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private final JdbcConnectionProvider connections;

    public KhamBenhQueueActionsRepository(JdbcConnectionProvider connections) {
        this.connections = Objects.requireNonNull(connections, "connections");
    }

    @Override
    public void callPatientToRoom(int visitId, int facilityId, int actorId) {
        String sql = """
                UPDATE dbo.LuotKham
                SET trangThai = CASE WHEN trangThai = 'CHO_KHAM' THEN 'DANG_KHAM' ELSE trangThai END,
                    thoiGianBatDauKham = ISNULL(thoiGianBatDauKham, GETDATE()),
                    updatedAt = SYSUTCDATETIME(), updatedBy = ?
                WHERE id = ? AND maCoSo = ? AND isDeleted = 0
                """;
        try (var lease = connections.acquire();
             var ps = lease.connection().prepareStatement(sql)) {
            ps.setInt(1, actorId);
            ps.setInt(2, visitId);
            ps.setInt(3, facilityId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể gọi bệnh nhân vào phòng khám.", ex);
        }
    }

    @Override
    public CarryOverResult moveVisitToToday(int visitId, int facilityId, int actorId) {
        if (visitId <= 0 || facilityId <= 0) {
            throw new IllegalArgumentException("Lượt khám không hợp lệ.");
        }
        LocalDate today = LocalDate.now(BUSINESS_ZONE);
        LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
        try (var lease = connections.acquire()) {
            Connection c = lease.connection();
            boolean previousAutoCommit = c.getAutoCommit();
            if (previousAutoCommit) {
                c.setAutoCommit(false);
            }
            try {
                Integer roomId = null;
                LocalDate currentVisitDate = null;
                String status = "";
                int currentQueue = 0;
                String currentDisplay = "";

                String selectSql = """
                        SELECT maPhongKham, ngayKham, ISNULL(trangThai, N'') AS trangThai,
                               ISNULL(soThuTu, 0) AS soThuTu, ISNULL(soThuTuDisplay, '') AS soThuTuDisplay
                        FROM dbo.LuotKham WITH (UPDLOCK, HOLDLOCK)
                        WHERE id = ? AND maCoSo = ? AND isDeleted = 0
                        """;
                try (var ps = c.prepareStatement(selectSql)) {
                    ps.setInt(1, visitId);
                    ps.setInt(2, facilityId);
                    try (var rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalStateException("Không tìm thấy lượt khám cần chuyển.");
                        }
                        int r = rs.getInt("maPhongKham");
                        if (!rs.wasNull() && r > 0) {
                            roomId = r;
                        }
                        Date d = rs.getDate("ngayKham");
                        currentVisitDate = d != null ? d.toLocalDate() : null;
                        status = text(rs, "trangThai").trim().toUpperCase(Locale.ROOT);
                        currentQueue = rs.getInt("soThuTu");
                        currentDisplay = text(rs, "soThuTuDisplay");
                    }
                }

                if ("DA_KHAM".equals(status) || "KET_LUAN".equals(status)
                        || "HOAN_THANH".equals(status) || "HOAN_TAT".equals(status)
                        || "DA_HUY".equals(status)) {
                    throw new IllegalStateException("Chỉ có thể chuyển các lượt khám chưa hoàn thành sang hôm nay.");
                }

                if (today.equals(currentVisitDate)) {
                    if (previousAutoCommit) {
                        c.commit();
                    }
                    return new CarryOverResult(visitId, today, currentQueue,
                            currentDisplay.isBlank() ? String.valueOf(currentQueue) : currentDisplay, true);
                }

                int nextQueue;
                String nextQueueSql = roomId != null
                        ? "SELECT ISNULL(MAX(soThuTu), 0) + 1 FROM dbo.LuotKham WITH (UPDLOCK, HOLDLOCK) "
                          + "WHERE maPhongKham = ? AND ngayKham = ? AND isDeleted = 0"
                        : "SELECT ISNULL(MAX(soThuTu), 0) + 1 FROM dbo.LuotKham WITH (UPDLOCK, HOLDLOCK) "
                          + "WHERE maCoSo = ? AND ngayKham = ? AND isDeleted = 0";
                try (var ps = c.prepareStatement(nextQueueSql)) {
                    ps.setInt(1, roomId != null ? roomId : facilityId);
                    ps.setObject(2, today);
                    try (var rs = ps.executeQuery()) {
                        nextQueue = rs.next() ? rs.getInt(1) : 1;
                    }
                }
                String nextDisplay = nextQueue < 10 ? "0" + nextQueue : String.valueOf(nextQueue);

                String updateSql = """
                        UPDATE dbo.LuotKham
                        SET ngayKham = ?, soThuTu = ?, soThuTuDisplay = ?,
                            thoiGianTiepNhan = ?, updatedAt = SYSUTCDATETIME(), updatedBy = ?
                        WHERE id = ? AND maCoSo = ? AND isDeleted = 0
                        """;
                try (var ps = c.prepareStatement(updateSql)) {
                    ps.setObject(1, today);
                    ps.setInt(2, nextQueue);
                    ps.setString(3, nextDisplay);
                    ps.setTimestamp(4, Timestamp.valueOf(now));
                    ps.setInt(5, actorId);
                    ps.setInt(6, visitId);
                    ps.setInt(7, facilityId);
                    ps.executeUpdate();
                }

                if (previousAutoCommit) {
                    c.commit();
                }
                return new CarryOverResult(visitId, today, nextQueue, nextDisplay, false);
            } catch (Exception ex) {
                if (previousAutoCommit) {
                    try { c.rollback(); } catch (SQLException ignored) {}
                }
                if (ex instanceof RuntimeException runtime) throw runtime;
                throw new IllegalStateException("Không thể chuyển lượt khám sang hôm nay.", ex);
            } finally {
                if (previousAutoCommit) {
                    try { c.setAutoCommit(true); } catch (SQLException ignored) {}
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể chuyển lượt khám sang hôm nay.", ex);
        }
    }

    @Override
    public void bookFollowUpAppointment(int visitId, int patientId, int doctorId, int facilityId, LocalDateTime date, String reason) {
        String sql = """
                INSERT INTO dbo.LichHen (maBenhNhan, maBacSi, maCoSo, thoiGianBatDau, thoiGianKetThuc, trangThai, lyDo, nguonDat, createdBy)
                VALUES (?, ?, ?, ?, ?, 'CHO_XAC_NHAN', ?, 'BAC_SI', ?)
                """;
        try (var lease = connections.acquire();
             var ps = lease.connection().prepareStatement(sql)) {
            ps.setInt(1, patientId);
            ps.setInt(2, doctorId);
            ps.setInt(3, facilityId);
            ps.setTimestamp(4, Timestamp.valueOf(date));
            ps.setTimestamp(5, Timestamp.valueOf(date.plusMinutes(30)));
            ps.setString(6, reason);
            ps.setInt(7, doctorId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể đặt lịch hẹn tái khám.", ex);
        }
    }

    @Override
    public GuardianInfo getGuardianInfo(int patientId) {
        String sql = "SELECT ISNULL(nguoiLienHeTen, N'') ten, ISNULL(nguoiLienHeDienThoai, N'') sdt FROM dbo.BenhNhan WHERE id = ? AND isDeleted = 0";
        try (var lease = connections.acquire();
             var ps = lease.connection().prepareStatement(sql)) {
            ps.setInt(1, patientId);
            try (var rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new GuardianInfo(text(rs, "ten"), text(rs, "sdt"));
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải thông tin người liên hệ.", ex);
        }
        return new GuardianInfo("", "");
    }

    @Override
    public void updateGuardianInfo(int patientId, GuardianInfo info, int actorId) {
        String sql = "UPDATE dbo.BenhNhan SET nguoiLienHeTen = ?, nguoiLienHeDienThoai = ?, updatedAt = SYSUTCDATETIME(), updatedBy = ? WHERE id = ? AND isDeleted = 0";
        try (var lease = connections.acquire();
             var ps = lease.connection().prepareStatement(sql)) {
            ps.setString(1, info.contactName());
            ps.setString(2, info.contactPhone());
            ps.setInt(3, actorId);
            ps.setInt(4, patientId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể cập nhật thông tin bố, mẹ, người nhà.", ex);
        }
    }

    @Override
    public String getVisitNote(int visitId) {
        String sql = "SELECT ISNULL(loiDanBacSi, N'') note FROM dbo.LuotKham WHERE id = ? AND isDeleted = 0";
        try (var lease = connections.acquire();
             var ps = lease.connection().prepareStatement(sql)) {
            ps.setInt(1, visitId);
            try (var rs = ps.executeQuery()) {
                if (rs.next()) return text(rs, "note");
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải thông tin ghi chú.", ex);
        }
        return "";
    }

    @Override
    public void updateVisitNote(int visitId, String note, int actorId) {
        String sql = "UPDATE dbo.LuotKham SET loiDanBacSi = ?, updatedAt = SYSUTCDATETIME(), updatedBy = ? WHERE id = ? AND isDeleted = 0";
        try (var lease = connections.acquire();
             var ps = lease.connection().prepareStatement(sql)) {
            ps.setString(1, note);
            ps.setInt(2, actorId);
            ps.setInt(3, visitId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể lưu ghi chú lượt khám.", ex);
        }
    }

    @Override
    public List<ReexamHistoryRow> listReexamHistory(int patientId, int facilityId) {
        String sql = """
                SELECT l.id, CAST(l.id AS VARCHAR(20)) maLuotKham,
                       l.thoiGianTiepNhan,
                       ISNULL(pk.tenPhong, N'') tenPhong,
                       ISNULL((SELECT TOP 1 cd.tenChanDoan FROM dbo.ChanDoan cd WHERE cd.maLuotKham = l.id AND cd.isDeleted = 0 ORDER BY cd.laChinh DESC, cd.id), N'') diagnosis,
                       ISNULL(l.trangThai, N'') trangThai
                FROM dbo.LuotKham l
                LEFT JOIN dbo.PhongKham pk ON pk.id = l.maPhongKham
                WHERE l.maBenhNhan = ? AND l.maCoSo = ? AND l.isDeleted = 0
                ORDER BY l.thoiGianTiepNhan DESC, l.id DESC
                """;
        List<ReexamHistoryRow> rows = new ArrayList<>();
        try (var lease = connections.acquire();
             var ps = lease.connection().prepareStatement(sql)) {
            ps.setInt(1, patientId);
            ps.setInt(2, facilityId);
            try (var rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new ReexamHistoryRow(
                            rs.getInt("id"),
                            text(rs, "maLuotKham"),
                            ts(rs, "thoiGianTiepNhan"),
                            text(rs, "tenPhong"),
                            text(rs, "diagnosis"),
                            text(rs, "trangThai")
                    ));
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải lịch sử khám lại.", ex);
        }
        return List.copyOf(rows);
    }

    @Override
    public PatientCardData getPatientCardData(int visitId, int facilityId) {
        String sql = """
                SELECT l.id, CAST(l.id AS VARCHAR(20)) maLuotKham,
                       ISNULL(b.maBenhNhanFormat, CAST(b.id AS VARCHAR(20))) maBenhNhan,
                       b.ho + N' ' + b.ten AS patientName, b.ngaySinh,
                       ISNULL(b.gioiTinh, N'') gioiTinh, ISNULL(b.dienThoai, N'') dienThoai,
                       ISNULL(b.diaChi, N'') diaChi,
                       ISNULL(k.tenKhoa, N'Khoa Khám Bệnh') tenKhoa,
                       ISNULL(pk.tenPhong, N'') tenPhong,
                       ISNULL(l.doiTuongKham, N'THU_PHI') doiTuongKham,
                       ISNULL((SELECT TOP 1 bh.soThe FROM dbo.BaoHiem bh WHERE bh.maBenhNhan = b.id AND bh.isDeleted = 0 ORDER BY bh.id DESC), N'') soThe,
                       l.thoiGianTiepNhan
                FROM dbo.LuotKham l
                JOIN dbo.BenhNhan b ON b.id = l.maBenhNhan
                LEFT JOIN dbo.Khoa k ON k.id = l.maKhoa
                LEFT JOIN dbo.PhongKham pk ON pk.id = l.maPhongKham
                WHERE l.id = ? AND l.maCoSo = ? AND l.isDeleted = 0
                """;
        try (var lease = connections.acquire();
             var ps = lease.connection().prepareStatement(sql)) {
            ps.setInt(1, visitId);
            ps.setInt(2, facilityId);
            try (var rs = ps.executeQuery()) {
                if (rs.next()) {
                    Date dob = rs.getDate("ngaySinh");
                    return new PatientCardData(
                            rs.getInt("id"),
                            text(rs, "maLuotKham"),
                            text(rs, "maBenhNhan"),
                            text(rs, "patientName"),
                            dob != null ? dob.toLocalDate() : null,
                            text(rs, "gioiTinh"),
                            text(rs, "dienThoai"),
                            text(rs, "diaChi"),
                            text(rs, "tenKhoa"),
                            text(rs, "tenPhong"),
                            text(rs, "doiTuongKham"),
                            text(rs, "soThe"),
                            ts(rs, "thoiGianTiepNhan")
                    );
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải thông tin thẻ/vòng tay bệnh nhân.", ex);
        }
        return null;
    }

    @Override
    public void changeVisitSubject(int visitId, String subjectType, int actorId) {
        String sql = "UPDATE dbo.LuotKham SET doiTuongKham = ?, updatedAt = SYSUTCDATETIME(), updatedBy = ? WHERE id = ? AND isDeleted = 0";
        try (var lease = connections.acquire();
             var ps = lease.connection().prepareStatement(sql)) {
            ps.setString(1, subjectType);
            ps.setInt(2, actorId);
            ps.setInt(3, visitId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể đổi đối tượng khám.", ex);
        }
    }

    @Override
    public EmrSyncSummary syncEmrSummary(int visitId, int facilityId, int actorId) {
        try (var lease = connections.acquire()) {
            var c = lease.connection();
            int vitals = countByVisit(c, "SELECT COUNT(*) FROM dbo.SinhHieu WHERE maLuotKham = ? AND isDeleted = 0", visitId);
            int diags = countByVisit(c, "SELECT COUNT(*) FROM dbo.ChanDoan WHERE maLuotKham = ? AND isDeleted = 0", visitId);
            int orders = countByVisit(c, "SELECT COUNT(*) FROM dbo.ChiDinhDichVu WHERE maLuotKham = ? AND isDeleted = 0", visitId);
            int rxs = countByVisit(c, "SELECT COUNT(*) FROM dbo.DonThuoc WHERE maLuotKham = ? AND isDeleted = 0", visitId);
            try (var up = c.prepareStatement("UPDATE dbo.LuotKham SET updatedAt = SYSUTCDATETIME(), updatedBy = ? WHERE id = ? AND maCoSo = ? AND isDeleted = 0")) {
                up.setInt(1, actorId);
                up.setInt(2, visitId);
                up.setInt(3, facilityId);
                up.executeUpdate();
            }
            return new EmrSyncSummary(visitId, vitals, diags, orders, rxs, LocalDateTime.now());
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể đồng bộ dữ liệu EMR.", ex);
        }
    }

    @Override
    public List<InpatientAdmissionRow> listInpatientAdmissions(int facilityId) {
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
        List<InpatientAdmissionRow> list = new ArrayList<>();
        try (var lease = connections.acquire();
             var ps = lease.connection().prepareStatement(sql)) {
            ps.setInt(1, facilityId);
            try (var rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new InpatientAdmissionRow(
                            rs.getInt("id"),
                            text(rs, "maLuotKham"),
                            text(rs, "maBenhNhan"),
                            text(rs, "patientName"),
                            text(rs, "gioiTinh"),
                            text(rs, "tenKhoa"),
                            text(rs, "huongDieuTri"),
                            text(rs, "bedInfo"),
                            ts(rs, "thoiGianTiepNhan")
                    ));
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải danh sách nhập viện nội trú.", ex);
        }
        return List.copyOf(list);
    }

    @Override
    public void assignInpatientBed(int visitId, String wardName, String bedCode, String note, int actorId) {
        try (var lease = connections.acquire();
             var ps = lease.connection().prepareStatement("SELECT maCoSo FROM dbo.LuotKham WHERE id=? AND isDeleted=0")) {
            ps.setInt(1, visitId);
            try (var rs = ps.executeQuery()) {
                if (!rs.next()) throw new IllegalArgumentException("Không tìm thấy lượt khám.");
                assignInpatientBed(visitId, rs.getInt(1), wardName, bedCode, note, actorId);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tìm cơ sở của lượt khám.", ex);
        }
    }

    @Override
    public void assignInpatientBed(int visitId, int facilityId, String wardName, String bedCode, String note, int actorId) {
        String ward = Objects.toString(wardName, "").strip().replaceAll("\\s+", " ");
        String bed = Objects.toString(bedCode, "").strip().replaceAll("\\s+", " ").toUpperCase(Locale.ROOT);
        String details = Objects.toString(note, "").strip();
        if (ward.isEmpty() || ward.length()>120 || bed.isEmpty() || bed.length()>50 || details.length()>500) {
            throw new IllegalArgumentException("Nhập buồng (tối đa 120 ký tự), giường (50 ký tự) và ghi chú (500 ký tự).");
        }
        writeBed(visitId, facilityId, actorId, ward, bed, details);
    }

    @Override
    public void releaseInpatientBed(int visitId, int facilityId, int actorId) {
        writeBed(visitId, facilityId, actorId, null, null, null);
    }

    private void writeBed(int visitId, int facilityId, int actorId, String ward, String bed, String note) {
        if (visitId<=0 || facilityId<=0 || actorId<=0) throw new IllegalArgumentException("Thông tin lượt khám không hợp lệ.");
        try (var lease = connections.acquire()) {
            var c = lease.connection();
            boolean ownsTransaction = c.getAutoCommit();
            java.sql.Savepoint savepoint = null;
            if (ownsTransaction) c.setAutoCommit(false);
            else savepoint = c.setSavepoint();
            try {
                // Serialize assignments within the facility, including concurrent claims on an empty bed.
                try (var lock = c.prepareStatement("SELECT id FROM dbo.CoSo WITH (UPDLOCK,HOLDLOCK) WHERE id=? AND hoatDong=1 AND isDeleted=0")) {
                    lock.setInt(1, facilityId);
                    lock.setQueryTimeout(10);
                    try (var rs = lock.executeQuery()) {
                        if (!rs.next()) throw new IllegalStateException("Cơ sở không còn hoạt động.");
                    }
                }
                int department;
                String visitSql = """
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
                try (var ps = c.prepareStatement(visitSql)) {
                    ps.setInt(1,visitId); ps.setInt(2,facilityId); ps.setInt(3,actorId);
                    try (var rs = ps.executeQuery()) {
                        if (!rs.next()) throw new IllegalStateException("Lượt khám không thuộc phạm vi được phân giường hoặc chưa có chỉ định nhập viện.");
                        department = rs.getInt(1);
                    }
                }
                if (ward == null) {
                    try (var ps = c.prepareStatement("UPDATE dbo.PhanGiuongNoiTru SET dangSuDung=0,updatedAt=SYSUTCDATETIME(),updatedBy=? WHERE maLuotKham=?")) {
                        ps.setInt(1,actorId); ps.setInt(2,visitId); ps.executeUpdate();
                    }
                } else {
                    String occupiedSql = """
                            SELECT 1 FROM dbo.PhanGiuongNoiTru pg JOIN dbo.LuotKham l ON l.id=pg.maLuotKham
                            WHERE l.maCoSo=? AND l.maKhoa=? AND l.isDeleted=0 AND l.trangThai<>'DA_HUY'
                              AND (l.huongXuTri='NHAP_VIEN_NOI_TRU' OR l.hinhThucDieuTri='NOI_TRU')
                              AND pg.dangSuDung=1 AND pg.tenBuong=? AND pg.maGiuong=? AND pg.maLuotKham<>?
                            """;
                    try (var ps = c.prepareStatement(occupiedSql)) {
                        ps.setInt(1,facilityId); ps.setInt(2,department); ps.setString(3,ward); ps.setString(4,bed); ps.setInt(5,visitId);
                        try (var rs = ps.executeQuery()) {
                            if (rs.next()) throw new IllegalStateException("Giường này đang được bệnh nhân khác sử dụng trong khoa.");
                        }
                    }
                    String saveSql = """
                            UPDATE dbo.PhanGiuongNoiTru SET tenBuong=?,maGiuong=?,ghiChu=?,dangSuDung=1,
                                updatedAt=SYSUTCDATETIME(),updatedBy=? WHERE maLuotKham=?;
                            IF @@ROWCOUNT=0 INSERT dbo.PhanGiuongNoiTru(tenBuong,maGiuong,ghiChu,updatedBy,maLuotKham)
                                VALUES(?,?,?,?,?);
                            """;
                    try (var ps = c.prepareStatement(saveSql)) {
                        for (int offset : new int[]{0,5}) {
                            ps.setString(offset+1,ward); ps.setString(offset+2,bed); ps.setString(offset+3,note);
                            ps.setInt(offset+4,actorId); ps.setInt(offset+5,visitId);
                        }
                        ps.executeUpdate();
                    }
                }
                if (ownsTransaction) c.commit();
            } catch (SQLException | RuntimeException ex) {
                if (ownsTransaction) c.rollback();
                else c.rollback(savepoint);
                throw ex;
            } finally {
                if (ownsTransaction) c.setAutoCommit(true);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể lưu phân giường nội trú.", ex);
        }
    }

    private static int countByVisit(java.sql.Connection c, String sql, int visitId) throws SQLException {
        try (var ps = c.prepareStatement(sql)) {
            ps.setInt(1, visitId);
            try (var rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private static String text(ResultSet rs, String col) throws SQLException {
        return ResultSetDocHoTro.text(rs, col);
    }

    private static LocalDateTime ts(ResultSet rs, String col) throws SQLException {
        return ResultSetDocHoTro.localDateTime(rs, col);
    }
}
