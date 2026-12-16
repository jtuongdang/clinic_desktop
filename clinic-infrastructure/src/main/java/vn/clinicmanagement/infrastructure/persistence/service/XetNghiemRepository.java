package vn.clinicmanagement.infrastructure.persistence.service;

import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.cls.PhamViGhiCls;
import vn.clinicmanagement.application.common.KetQua;

import vn.clinicmanagement.application.cls.PhieuXetNghiem;
import vn.clinicmanagement.application.cls.PhieuXetNghiem.DongXetNghiem;
import vn.clinicmanagement.domain.common.enums.TrangThaiChiDinhDichVu;
import vn.clinicmanagement.infrastructure.persistence.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;
import java.sql.*;
import java.math.BigDecimal;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** Existing laboratory queue query shared by the two distinct screens, upgraded for V20 specimen workflow. */
public final class XetNghiemRepository {
    private final boolean databaseBacked;
    private final JdbcConnectionProvider connections;
    private final JdbcGiaoDichQuanLy transactions;
    private final PhamViGhiCls writeScope;

    public XetNghiemRepository(boolean databaseBacked, JdbcConnectionProvider connections,
                               JdbcGiaoDichQuanLy transactions, PhamViGhiCls writeScope) {
        this.databaseBacked = databaseBacked;
        this.connections = Objects.requireNonNull(connections);
        this.transactions = Objects.requireNonNull(transactions);
        this.writeScope = Objects.requireNonNull(writeScope);
    }

    public List<PhieuXetNghiem> load(PhanQuyenNguCanh context, LocalDate start, LocalDate end, int dateTypeIdx) {
        if (!databaseBacked || context == null || !context.isValid()) {
            return List.of();
        }
        String dateCol = switch (dateTypeIdx) {
            case 1 -> "COALESCE(cd.thoiGianBatDauLayMau, cd.thoiGianThucHien, cd.thoiGianChiDinh)";
            case 2 -> "COALESCE(cd.thoiGianTraKetQua, cd.thoiGianChiDinh)";
            default -> "cd.thoiGianChiDinh";
        };
        String role = context.roleCode() != null ? context.roleCode().trim() : "";
        boolean facilityWideLab = "ADMIN".equalsIgnoreCase(role);
        String deptClause = facilityWideLab
                ? ""
                : "AND (cd.maPhongThucHien IS NULL AND lk.maKhoa=? OR EXISTS ("
                + "    SELECT 1 FROM dbo.PhongKham rp JOIN dbo.Khoa rk ON rk.id=rp.maKhoa "
                + "    WHERE rp.id=cd.maPhongThucHien AND rp.isDeleted=0 AND rk.isDeleted=0 AND rk.maCoSo=lk.maCoSo AND rk.id=?)) ";
        String sql = "SELECT cd.id, cd.maLuotKham, cd.soLuong, cd.trangThai, cd.ketQua, cd.ketLuan, "
                + "cd.thoiGianChiDinh, cd.thoiGianThucHien, cd.thoiGianTraKetQua, "
                + "cd.maPhieuChiDinh, cd.soBarcode, cd.thoiGianBatDauLayMau, cd.thoiGianKetThucLayMau, "
                + "ISNULL(cd.noiLayMau, N'Lấy mẫu sinh hóa') AS noiLayMau, ISNULL(cd.ghiChuChiDinh, N'') AS ghiChuChiDinh, "
                + "ISNULL(dv.maDichVu, CONCAT('XN-', dv.id)) AS maDichVu, dv.tenDichVu, ISNULL(dv.nhomDichVu, N'Hóa sinh') AS nhomDichVu, "
                + "COALESCE(NULLIF(dv.loaiBenhPham, N''), dv.nhomDichVu, N'Máu hóa sinh, miễn dịch') AS loaiBenhPham, "
                + "ISNULL(lk.soThuTu, 0) AS soThuTu, lk.doiTuongKham, lk.hinhThucDieuTri, "
                + "ISNULL(bn.maBenhNhanFormat, CONCAT('BN-', bn.id)) AS maBenhNhan, "
                + "LTRIM(RTRIM(CONCAT(ISNULL(bn.ho, N''), N' ', ISNULL(bn.ten, N'')))) AS tenBenhNhan, "
                + "bn.ngaySinh, bn.gioiTinh, ISNULL(bn.diaChi, N'') AS diaChi, "
                + "ISNULL(k.tenKhoa, N'Khoa Khám Bệnh') AS tenKhoa, "
                + "ISNULL(pk.tenPhong, N'Phòng Xét Nghiệm') AS tenPhong, "
                + "LTRIM(RTRIM(CONCAT(ISNULL(bs.ho, N''), N' ', ISNULL(bs.ten, N'')))) AS tenBacSi, "
                + "LTRIM(RTRIM(CONCAT(ISNULL(lm.ho, N''), N' ', ISNULL(lm.ten, N'')))) AS tenNguoiLayMau, "
                + "LTRIM(RTRIM(CONCAT(ISNULL(th.ho, N''), N' ', ISNULL(th.ten, N'')))) AS tenNguoiThucHien, "
                + "ISNULL(bh.soBaoHiem, N'') AS soBaoHiem, ISNULL(bh.mucHuong, 0) AS mucHuong, bh.ngayHetHan, "
                + "COALESCE(NULLIF(diag.chanDoanDisplay, N''), lk.lyDoKham, N'') AS chanDoan, "
                + "CASE WHEN lk.doiTuongKham = 'BHYT' OR NOT EXISTS ("
                + "     SELECT 1 FROM dbo.HoaDon h WHERE h.maLuotKham = lk.id AND h.isDeleted = 0 AND h.trangThai <> 'DA_HUY' AND h.daThanhToan < h.soTienBenhNhanChiTra"
                + ") THEN 1 ELSE 0 END AS isPaid "
                + "FROM dbo.ChiDinhDichVu cd "
                + "JOIN dbo.DanhMucDichVu dv ON dv.id = cd.maDichVu AND dv.loaiDichVu = 'XET_NGHIEM' "
                + "JOIN dbo.LuotKham lk ON lk.id = cd.maLuotKham AND lk.isDeleted = 0 "
                + "JOIN dbo.BenhNhan bn ON bn.id = lk.maBenhNhan AND bn.isDeleted = 0 "
                + "LEFT JOIN dbo.Khoa k ON k.id = lk.maKhoa "
                + "LEFT JOIN dbo.PhongKham pk ON pk.id = COALESCE(cd.maPhongThucHien, lk.maPhongKham) "
                + "LEFT JOIN dbo.NhanVien bs ON bs.id = cd.maBacSiChiDinh "
                + "LEFT JOIN dbo.NhanVien lm ON lm.id = COALESCE(cd.nguoiLayMau, cd.bacSiThucHien) "
                + "LEFT JOIN dbo.NhanVien th ON th.id = cd.bacSiThucHien "
                + "OUTER APPLY (SELECT TOP 1 b.soBaoHiem, b.mucHuong, b.ngayHetHan FROM dbo.BaoHiem b "
                + "             WHERE b.maBenhNhan = bn.id AND b.isDeleted = 0 ORDER BY b.ngayHetHan DESC, b.id DESC) bh "
                + "OUTER APPLY (SELECT TOP 1 CASE WHEN icd.maICD IS NOT NULL AND icd.maICD <> '' "
                + "             THEN icd.maICD + N'-' + c2.chanDoanText ELSE c2.chanDoanText END AS chanDoanDisplay "
                + "             FROM dbo.ChanDoan c2 LEFT JOIN dbo.ICD icd ON icd.id = c2.maICD "
                + "             WHERE c2.maLuotKham = lk.id AND c2.isDeleted = 0 ORDER BY c2.laChinh DESC, c2.id DESC) diag "
                + "WHERE cd.isDeleted = 0 AND lk.isDeleted=0 AND lk.maCoSo = ? "
                + deptClause
                + "AND " + dateCol + " >= ? AND " + dateCol + " < ? "
                + "ORDER BY CASE WHEN cd.trangThai IN ('CHO_THUC_HIEN', 'DA_CHI_DINH') THEN 0 "
                + "              WHEN cd.trangThai IN ('DA_LAY_MAU', 'DANG_THUC_HIEN', 'CHO_KET_QUA') THEN 1 "
                + "              WHEN cd.trangThai = 'DA_CO_KET_QUA' THEN 2 ELSE 3 END ASC, "
                + "cd.thoiGianChiDinh DESC, cd.id ASC";

        Map<String, PhieuXetNghiem> grouped = new LinkedHashMap<>();
        try (Connection c = SqlConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            int p = 1;
            ps.setInt(p++, context.facilityId());
            if (!facilityWideLab) {
                ps.setInt(p++, context.departmentId());
                ps.setInt(p++, context.departmentId());
            }
            ps.setTimestamp(p++, Timestamp.valueOf(start.atStartOfDay()));
            ps.setTimestamp(p++, Timestamp.valueOf(end.plusDays(1).atStartOfDay()));
            try (ResultSet rs = ps.executeQuery()) {
                DateTimeFormatter codeDay = DateTimeFormatter.ofPattern("yyMMdd");
                while (rs.next()) {
                    int id = rs.getInt("id");
                    int visitId = rs.getInt("maLuotKham");
                    LocalDateTime ordAt = ts(rs, "thoiGianChiDinh");
                    String dayPart = ordAt != null ? ordAt.format(codeDay) : start.format(codeDay);
                    String dbCode = str(rs, "maPhieuChiDinh");
                    String code = !dbCode.isEmpty() ? dbCode : ("XN" + dayPart + "." + id);
                    String dbBar = str(rs, "soBarcode");
                    String barcode = !dbBar.isEmpty() ? dbBar : ("H" + String.format("%05d", id));
                    String groupKey = visitId + "::" + barcode;

                    String note = str(rs, "ghiChuChiDinh");
                    if (note.isEmpty()) note = str(rs, "ketLuan");
                    LocalDateTime cStart = ts(rs, "thoiGianBatDauLayMau");
                    if (cStart == null) cStart = ts(rs, "thoiGianThucHien");
                    LocalDateTime cEnd = ts(rs, "thoiGianKetThucLayMau");
                    LocalDateTime resAt = ts(rs, "thoiGianTraKetQua");
                    String performer = str(rs, "tenNguoiThucHien");
                    String collector = str(rs, "tenNguoiLayMau");
                    TrangThaiChiDinhDichVu lineStatus = TrangThaiChiDinhDichVu.fromCode(str(rs, "trangThai"));
                    DongXetNghiem line = new DongXetNghiem(
                            id,
                            str(rs, "maDichVu"),
                            str(rs, "tenDichVu"),
                            rs.getBigDecimal("soLuong") != null ? rs.getBigDecimal("soLuong") : BigDecimal.ONE,
                            str(rs, "loaiBenhPham"),
                            note,
                            lineStatus,
                            str(rs, "ketQua"),
                            str(rs, "ketLuan"),
                            resAt,
                            performer);

                    PhieuXetNghiem existing = grouped.get(groupKey);
                    if (existing != null) {
                        List<DongXetNghiem> merged = new ArrayList<>(existing.tests());
                        merged.add(line);
                        TrangThaiChiDinhDichVu aggStatus = aggregateStatus(merged);
                        LocalDateTime aggCollected = existing.collectedAt() != null ? existing.collectedAt() : cStart;
                        LocalDateTime aggCollectEnd = existing.collectEndAt() != null ? existing.collectEndAt() : cEnd;
                        LocalDateTime aggResultAt = existing.resultAt() != null ? existing.resultAt() : resAt;
                        String aggPerformer = !existing.performerName().isBlank() ? existing.performerName() : performer;
                        String aggCollector = !existing.collectorName().isBlank() ? existing.collectorName() : collector;
                        String aggResultText = !existing.resultText().isBlank() ? existing.resultText() : line.resultText();
                        String aggConclusion = !existing.conclusionText().isBlank() ? existing.conclusionText() : line.conclusionText();
                        grouped.put(groupKey, new PhieuXetNghiem(
                                existing.orderId(), existing.visitId(), existing.orderCode(), existing.barcode(),
                                existing.queueNumber(), existing.patientCode(), existing.patientName(),
                                existing.birthDate(), existing.gender(), existing.address(), existing.subject(),
                                existing.bhytNumber(), existing.bhytRate(), existing.bhytExpiry(),
                                existing.treatmentType(), existing.departmentName(), existing.roomName(),
                                existing.diagnosis(), existing.serviceName(), existing.quantity(),
                                existing.specimenType(), existing.note(), aggStatus,
                                existing.orderedAt(), aggCollected, aggResultAt,
                                existing.orderedByName(), aggPerformer, aggResultText,
                                aggConclusion, existing.collectPlace(), existing.testGroupName(),
                                aggCollectEnd, aggCollector, existing.paid(), List.copyOf(merged)));
                    } else {
                        grouped.put(groupKey, new PhieuXetNghiem(
                                id, visitId, code, barcode, rs.getInt("soThuTu"),
                                str(rs, "maBenhNhan"), str(rs, "tenBenhNhan"), date(rs, "ngaySinh"),
                                str(rs, "gioiTinh"), str(rs, "diaChi"), str(rs, "doiTuongKham"),
                                str(rs, "soBaoHiem"), rs.getInt("mucHuong"), date(rs, "ngayHetHan"),
                                str(rs, "hinhThucDieuTri"), str(rs, "tenKhoa"), str(rs, "tenPhong"),
                                str(rs, "chanDoan"), line.serviceName(), line.quantity(),
                                line.specimenType(), line.note(), lineStatus,
                                ordAt, cStart, resAt,
                                str(rs, "tenBacSi"), performer,
                                line.resultText(), line.conclusionText(),
                                str(rs, "noiLayMau"), str(rs, "nhomDichVu"),
                                cEnd, collector, rs.getInt("isPaid") == 1,
                                List.of(line)));
                    }
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Lỗi truy vấn danh sách xét nghiệm.", ex);
        }
        return new ArrayList<>(grouped.values());
    }

    public List<PhieuXetNghiem> loadCollectedForLab(PhanQuyenNguCanh context, LocalDate start, LocalDate end, int dateTypeIdx) {
        return load(context, start, end, dateTypeIdx).stream()
                .filter(p -> p.statusEnum().isVisibleInLabWorkspace())
                .toList();
    }

    private static TrangThaiChiDinhDichVu aggregateStatus(List<DongXetNghiem> lines) {
        boolean allCancelled = true;
        boolean allCompleted = true;
        boolean allApprovedOrDone = true;
        boolean anyExecuting = false;
        boolean anyApproved = false;
        boolean anyCollected = false;
        for (DongXetNghiem l : lines) {
            TrangThaiChiDinhDichVu st = l.statusEnum();
            if (!st.isCancelled()) {
                allCancelled = false;
                if (!st.isResultReleased()) {
                    allCompleted = false;
                }
                if (!(st.isApproved() || st.isResultReleased())) {
                    allApprovedOrDone = false;
                }
                if (st.isExecuting()) {
                    anyExecuting = true;
                } else if (st.isApproved()) {
                    anyApproved = true;
                    anyCollected = true;
                } else if (st.isSampleCollectedWaitingExec() || st.isResultReleased()) {
                    anyCollected = true;
                }
            }
        }
        if (allCancelled) return TrangThaiChiDinhDichVu.DA_HUY;
        if (allCompleted) return TrangThaiChiDinhDichVu.DA_CO_KET_QUA;
        if (allApprovedOrDone && anyApproved) return TrangThaiChiDinhDichVu.DA_DUYET_KET_QUA;
        if (anyExecuting) return TrangThaiChiDinhDichVu.DANG_THUC_HIEN;
        if (anyApproved) return TrangThaiChiDinhDichVu.DA_DUYET_KET_QUA;
        if (anyCollected) return TrangThaiChiDinhDichVu.DA_LAY_MAU;
        return TrangThaiChiDinhDichVu.CHO_THUC_HIEN;
    }

    public boolean markSampleCollected(int visitId, String barcode, int orderId, PhanQuyenNguCanh context) {
        return transition(context, visitId, barcode, orderId, Transition.COLLECT);
    }

    public boolean markExecuting(int visitId, String barcode, int orderId, PhanQuyenNguCanh context) {
        return transition(context, visitId, barcode, orderId, Transition.START);
    }

    public boolean cancelExecution(int visitId, String barcode, int orderId, PhanQuyenNguCanh context) {
        return transition(context, visitId, barcode, orderId, Transition.CANCEL_EXECUTION);
    }

    public boolean releaseApprovedResult(int visitId, String barcode, int orderId, PhanQuyenNguCanh context) {
        return transition(context, visitId, barcode, orderId, Transition.RELEASE);
    }

    public boolean unapproveToExecuting(int visitId, String barcode, int orderId, PhanQuyenNguCanh context) {
        return transition(context, visitId, barcode, orderId, Transition.REOPEN);
    }

    private enum Transition {
        COLLECT("DA_LAY_MAU", "DA_CHI_DINH", "CHO_THUC_HIEN", """
                thoiGianBatDauLayMau=COALESCE(o.thoiGianBatDauLayMau,SYSDATETIME()),
                thoiGianKetThucLayMau=SYSDATETIME(),nguoiLayMau=a.id
                """),
        START("DANG_THUC_HIEN", "DA_LAY_MAU", "DA_LAY_MAU", "thoiGianThucHien=SYSDATETIME(),bacSiThucHien=a.id"),
        CANCEL_EXECUTION("DA_LAY_MAU", "DANG_THUC_HIEN", "DANG_THUC_HIEN", "thoiGianThucHien=NULL,thoiGianTraKetQua=NULL"),
        RELEASE("DA_CO_KET_QUA", "DA_DUYET_KET_QUA", "DA_DUYET_KET_QUA", "thoiGianTraKetQua=SYSDATETIME()"),
        REOPEN("DANG_THUC_HIEN", "DA_DUYET_KET_QUA", "DA_CO_KET_QUA", "thoiGianTraKetQua=NULL");

        private final String status;
        private final String prior;
        private final String alternatePrior;
        private final String dates;

        Transition(String status, String prior, String alternatePrior, String dates) {
            this.status = status;
            this.prior = prior;
            this.alternatePrior = alternatePrior;
            this.dates = dates;
        }
    }

    private boolean transition(PhanQuyenNguCanh context, int visitId, String barcode, int orderId,
                               Transition change) {
        if (!databaseBacked || context == null || !context.isValid() || visitId <= 0 || orderId <= 0) return false;
        return transactions.inTransaction(() -> {
            if (!writeScope.canRecord(context, orderId)) {
                return KetQua.failure("AUTH_ACCESS_DENIED", "Phiếu xét nghiệm ngoài phạm vi của phiên.");
            }
            String role = context.roleCode() != null ? context.roleCode().trim() : "";
            boolean facilityWideLab = "ADMIN".equalsIgnoreCase(role);
            String deptScopeClause = facilityWideLab ? "" : " AND COALESCE(p.maKhoa,v.maKhoa)=? ";
            // Barcode của chỉ định gốc xác định nhóm mẫu. Chỉ ADMIN có phạm vi toàn cơ sở; các dòng chung barcode vẫn phải thuộc khoa thực hiện.
            String sql = """
                    UPDATE o SET trangThai=?,updatedAt=SYSDATETIME(),updatedBy=a.id,version=o.version+1,%s
                    FROM dbo.ChiDinhDichVu o
                    JOIN dbo.ChiDinhDichVu anchor ON anchor.maLuotKham=o.maLuotKham
                         AND (o.id=anchor.id OR (NULLIF(anchor.soBarcode,'') IS NOT NULL AND o.soBarcode=anchor.soBarcode))
                    JOIN dbo.LuotKham v ON v.id=o.maLuotKham
                    JOIN dbo.DanhMucDichVu d ON d.id=o.maDichVu AND d.loaiDichVu='XET_NGHIEM'
                    LEFT JOIN dbo.PhongKham p ON p.id=o.maPhongThucHien
                    LEFT JOIN dbo.Khoa k ON k.id=p.maKhoa
                    CROSS JOIN (SELECT CAST(? AS INT) id) a
                    WHERE anchor.id=? AND o.maLuotKham=? AND (NULLIF(anchor.soBarcode,'') IS NULL OR anchor.soBarcode=?)
                      AND anchor.isDeleted=0 AND o.isDeleted=0 AND v.isDeleted=0 AND v.maCoSo=?
                      %s
                      AND (o.maPhongThucHien IS NULL OR (k.maCoSo=v.maCoSo AND p.isDeleted=0 AND k.isDeleted=0))
                      AND o.trangThai IN (?,?)
                    """.formatted(change.dates, deptScopeClause);
            try (var lease = connections.acquire(); var statement = lease.connection().prepareStatement(sql)) {
                int p = 1;
                statement.setString(p++, change.status);
                statement.setInt(p++, context.employeeId());
                statement.setInt(p++, orderId);
                statement.setInt(p++, visitId);
                statement.setString(p++, barcode);
                statement.setInt(p++, context.facilityId());
                if (!facilityWideLab) {
                    statement.setInt(p++, context.departmentId());
                }
                statement.setString(p++, change.prior);
                statement.setString(p++, change.alternatePrior);
                if (statement.executeUpdate() == 0) {
                    return KetQua.failure("INVALID_STATE", "Trạng thái phiếu đã thay đổi hoặc mã mẫu không khớp.");
                }
                if (change == Transition.RELEASE || change == Transition.REOPEN) {
                    synchronizeVisit(lease.connection(), visitId, context.employeeId(), change == Transition.REOPEN);
                }
                return KetQua.success(Boolean.TRUE);
            } catch (SQLException ex) {
                throw new IllegalStateException("Không cập nhật được trạng thái mẫu xét nghiệm.", ex);
            }
        }).isSuccess();
    }

    private static void synchronizeVisit(Connection c, int visitId, int employeeId, boolean reopening)
            throws SQLException {
        String sql = reopening ? """
                UPDATE dbo.LuotKham SET trangThai='CHO_CLS',updatedAt=SYSDATETIME(),updatedBy=?,version=version+1
                WHERE id=? AND isDeleted=0 AND trangThai='DANG_KHAM'
                """ : """
                UPDATE dbo.LuotKham SET trangThai='DANG_KHAM',updatedAt=SYSDATETIME(),updatedBy=?,version=version+1
                WHERE id=? AND isDeleted=0 AND trangThai='CHO_CLS'
                  AND NOT EXISTS (
                      SELECT 1 FROM dbo.ChiDinhDichVu o JOIN dbo.DanhMucDichVu d ON d.id=o.maDichVu
                      WHERE o.maLuotKham=LuotKham.id AND o.isDeleted=0 AND d.loaiDichVu NOT IN ('KHAM_BENH','KHAM')
                        AND o.trangThai NOT IN ('DA_CO_KET_QUA','DA_HUY')
                  )
                """;
        try (var ps = c.prepareStatement(sql)) {
            ps.setInt(1, employeeId);
            ps.setInt(2, visitId);
            ps.executeUpdate();
        }
    }

    public record LichSuKetQuaDong(
            LocalDateTime orderedAt,
            String orderCode,
            String serviceName,
            String indicatorName,
            String resultValue,
            String unit,
            String referenceRange,
            String evaluation) {}

    public List<LichSuKetQuaDong> loadPatientHistory(int facilityId, String patientCode) {
        if (!databaseBacked
                || patientCode == null || patientCode.isBlank()) {
            return List.of();
        }
        String sql = "SELECT cd.id, cd.thoiGianChiDinh, cd.maPhieuChiDinh, dv.tenDichVu, "
                + "COALESCE(NULLIF(ct.tenChiSo, N''), dv.tenDichVu) AS tenChiSo, "
                + "COALESCE(NULLIF(ct.giaTri, N''), cd.ketQua, N'') AS giaTri, "
                + "ISNULL(ct.donViDo, N'') AS donViDo, "
                + "ISNULL(ct.khoangThamChieu, N'') AS khoangThamChieu, "
                + "COALESCE(NULLIF(ct.danhGia, N''), cd.ketLuan, N'') AS danhGia "
                + "FROM dbo.ChiDinhDichVu cd "
                + "JOIN dbo.DanhMucDichVu dv ON dv.id = cd.maDichVu AND dv.loaiDichVu = 'XET_NGHIEM' "
                + "JOIN dbo.LuotKham lk ON lk.id = cd.maLuotKham AND lk.isDeleted = 0 "
                + "JOIN dbo.BenhNhan bn ON bn.id = lk.maBenhNhan AND bn.isDeleted = 0 "
                + "LEFT JOIN dbo.ChiTietKetQuaXetNghiem ct ON ct.maChiDinhDichVu = cd.id AND ct.isDeleted = 0 "
                + "WHERE cd.isDeleted = 0 AND lk.maCoSo = ? "
                + "AND ISNULL(bn.maBenhNhanFormat, CONCAT('BN-', bn.id)) = ? "
                + "AND (cd.trangThai = 'DA_CO_KET_QUA' OR ISNULL(cd.ketQua, N'') <> N'' OR ISNULL(ct.giaTri, N'') <> N'') "
                + "ORDER BY cd.thoiGianChiDinh ASC, cd.id ASC, ct.id ASC";
        List<LichSuKetQuaDong> rows = new ArrayList<>();
        DateTimeFormatter codeDay = DateTimeFormatter.ofPattern("yyMMdd");
        try (Connection c = SqlConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, facilityId);
            ps.setString(2, patientCode.trim());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String val = str(rs, "giaTri");
                    if (val.isEmpty()) continue;
                    int id = rs.getInt("id");
                    LocalDateTime ordAt = ts(rs, "thoiGianChiDinh");
                    String dbCode = str(rs, "maPhieuChiDinh");
                    String code = !dbCode.isEmpty() ? dbCode
                            : ("XN" + (ordAt != null ? ordAt.format(codeDay) : "") + "." + id);
                    rows.add(new LichSuKetQuaDong(
                            ordAt,
                            code,
                            str(rs, "tenDichVu"),
                            str(rs, "tenChiSo"),
                            val,
                            str(rs, "donViDo"),
                            str(rs, "khoangThamChieu"),
                            str(rs, "danhGia")));
                }
            }
        } catch (SQLException ignored) {
            return List.of();
        }
        return rows;
    }

    private static String str(ResultSet rs, String col) throws SQLException {
        return Objects.toString(rs.getString(col), "").trim();
    }

    private static LocalDate date(ResultSet rs, String col) throws SQLException {
        java.sql.Date d = rs.getDate(col);
        return d != null ? d.toLocalDate() : null;
    }

    private static LocalDateTime ts(ResultSet rs, String col) throws SQLException {
        Timestamp t = rs.getTimestamp(col);
        return t != null ? t.toLocalDateTime() : null;
    }
}
