package vn.clinicmanagement.infrastructure.persistence.examination;

import vn.clinicmanagement.application.audit.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.KiemToanKetQua;
import vn.clinicmanagement.application.audit.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.KiemToanWriteConnection;
import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.TransactionBoundary;
import vn.clinicmanagement.application.examination.TiepNhanDieuTriConnection;
import vn.clinicmanagement.domain.common.enums.HinhThucDieuTri;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.reception.TiepDonHangDoiRepository;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class TiepNhanDieuTriRepository implements TiepNhanDieuTriConnection {
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private final JdbcConnectionProvider connections;
    private final TransactionBoundary transactions;
    private final KiemToanWriteConnection audit;

    public TiepNhanDieuTriRepository(JdbcConnectionProvider connections,
            TransactionBoundary transactions, KiemToanWriteConnection audit) {
        this.connections = connections;
        this.transactions = transactions;
        this.audit = audit;
    }

    @Override
    public boolean send(int sourceVisitId, int targetDepartmentId, HinhThucDieuTri type, int orderedBy) {
        if (!connections.isTransactionActive()) throw new IllegalStateException("Chỉ định phải lưu cùng lượt khám nguồn.");
        try (var lease = connections.acquire()) {
            var connection = lease.connection();
            int updated = execute(connection, """
                    UPDATE dbo.TiepNhanDieuTri SET maKhoaDich=?, loaiDieuTri=?, chiDinhBoi=?,
                        chiDinhLuc=?, trangThai='CHO_TIEP_NHAN'
                    WHERE maLuotKhamNguon=? AND trangThai<>'DA_TIEP_NHAN'
                    """, targetDepartmentId, type.name(), orderedBy, LocalDateTime.now(BUSINESS_ZONE), sourceVisitId);
            if (updated == 1) return true;
            return execute(connection, """
                    INSERT dbo.TiepNhanDieuTri(maLuotKhamNguon,maKhoaDich,loaiDieuTri,trangThai,chiDinhLuc,chiDinhBoi)
                    SELECT ?,?,?,'CHO_TIEP_NHAN',?,?
                    WHERE NOT EXISTS (SELECT 1 FROM dbo.TiepNhanDieuTri WITH (UPDLOCK,HOLDLOCK) WHERE maLuotKhamNguon=?)
                    """, sourceVisitId, targetDepartmentId, type.name(), LocalDateTime.now(BUSINESS_ZONE),
                    orderedBy, sourceVisitId) == 1;
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể gửi chỉ định đến khoa tiếp nhận.", ex);
        }
    }

    @Override
    public List<ChiDinh> list(PhanQuyenNguCanh scope) {
        var items = new ArrayList<ChiDinh>();
        try (var lease = connections.acquire(); var statement = lease.connection().prepareStatement("""
                SELECT t.maLuotKhamNguon, p.maBenhNhanFormat, CONCAT(p.ho,N' ',p.ten) AS patientName,
                       k.tenKhoa, d.chanDoanText, t.loaiDieuTri, t.chiDinhLuc, t.maLuotKhamDich, child.ngayKham
                FROM dbo.TiepNhanDieuTri t
                JOIN dbo.LuotKham l ON l.id=t.maLuotKhamNguon AND l.isDeleted=0
                JOIN dbo.BenhNhan p ON p.id=l.maBenhNhan AND p.isDeleted=0
                JOIN dbo.Khoa k ON k.id=l.maKhoa
                JOIN dbo.Khoa dest ON dest.id=t.maKhoaDich AND dest.maCoSo=l.maCoSo AND dest.hoatDong=1 AND dest.isDeleted=0
                LEFT JOIN dbo.LuotKham child ON child.id=t.maLuotKhamDich AND child.isDeleted=0
                OUTER APPLY (SELECT TOP 1 cd.chanDoanText FROM dbo.ChanDoan cd
                    WHERE cd.maLuotKham=l.id AND cd.isDeleted=0 AND cd.laChinh=1 ORDER BY cd.id DESC) d
                WHERE t.maKhoaDich=? AND l.maCoSo=? AND l.trangThai='HOAN_THANH'
                  AND (t.trangThai='CHO_TIEP_NHAN' OR (t.trangThai='DA_TIEP_NHAN' AND t.tiepNhanLuc>=?))
                ORDER BY CASE WHEN t.trangThai='CHO_TIEP_NHAN' THEN 0 ELSE 1 END, t.chiDinhLuc, t.maLuotKhamNguon
                """)) {
            statement.setInt(1, scope.departmentId());
            statement.setInt(2, scope.facilityId());
            statement.setObject(3, LocalDate.now(BUSINESS_ZONE).atStartOfDay());
            try (var rows = statement.executeQuery()) {
                while (rows.next()) {
                    items.add(new ChiDinh(rows.getInt(1), rows.getString(2), rows.getString(3), rows.getString(4),
                            rows.getString(5), HinhThucDieuTri.valueOf(rows.getString(6)),
                            rows.getObject(7, LocalDateTime.class), rows.getObject(8, Integer.class),
                            rows.getObject(9, LocalDate.class)));
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải chỉ định tiếp nhận.", ex);
        }
        return List.copyOf(items);
    }

    @Override
    public KetQua<DaTiepNhan> accept(int sourceVisitId, Integer roomId, PhanQuyenNguCanh scope) {
        return transactions.inTransaction(() -> {
            try (var lease = connections.acquire()) {
                return acceptInTransaction(lease.connection(), sourceVisitId, roomId, scope);
            } catch (SQLException ex) {
                throw new IllegalStateException("Không thể tiếp nhận lượt điều trị.", ex);
            }
        });
    }

    private KetQua<DaTiepNhan> acceptInTransaction(Connection connection, int sourceVisitId, Integer roomId,
            PhanQuyenNguCanh scope) throws SQLException {
        // Khóa lượt nguồn trước khi đọc chỉ định. Lưu xử trí và mở lại bệnh án dùng cùng thứ tự.
        try (var source = connection.prepareStatement("""
                SELECT 1 FROM dbo.LuotKham WITH (UPDLOCK,HOLDLOCK)
                WHERE id=? AND maCoSo=? AND trangThai='HOAN_THANH' AND isDeleted=0
                """)) {
            source.setInt(1, sourceVisitId);
            source.setInt(2, scope.facilityId());
            try (var rows = source.executeQuery()) {
                if (!rows.next()) return unavailable();
            }
        }

        String type;
        try (var request = connection.prepareStatement("""
                SELECT t.loaiDieuTri, t.trangThai, t.maLuotKhamDich, child.ngayKham
                FROM dbo.TiepNhanDieuTri t WITH (UPDLOCK,HOLDLOCK)
                JOIN dbo.Khoa k ON k.id=t.maKhoaDich AND k.maCoSo=? AND k.isDeleted=0 AND k.hoatDong=1
                LEFT JOIN dbo.LuotKham child ON child.id=t.maLuotKhamDich AND child.isDeleted=0
                WHERE t.maLuotKhamNguon=? AND t.maKhoaDich=? AND t.trangThai<>'DA_HUY'
                """)) {
            request.setInt(1, scope.facilityId());
            request.setInt(2, sourceVisitId);
            request.setInt(3, scope.departmentId());
            try (var rows = request.executeQuery()) {
                if (!rows.next()) return unavailable();
                if ("DA_TIEP_NHAN".equals(rows.getString("trangThai"))) {
                    LocalDate date = rows.getObject("ngayKham", LocalDate.class);
                    return date == null ? unavailable() : KetQua.success(new DaTiepNhan(rows.getInt("maLuotKhamDich"), date));
                }
                type = rows.getString("loaiDieuTri");
            }
        }

        if (roomId != null && !validRoom(connection, roomId, scope.departmentId())) {
            return KetQua.failure("ROOM_UNAVAILABLE", "Phòng đã chọn không hoạt động hoặc không thuộc khoa tiếp nhận.");
        }
        LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
        Integer number = roomId == null ? null : TiepDonHangDoiRepository.nextQueueNumber(connection, roomId, now.toLocalDate());
        int visitId;
        try (var insert = connection.prepareStatement("""
                INSERT dbo.LuotKham(maBenhNhan,maCoSo,maKhoa,maPhongKham,hinhThucDieuTri,trangThai,soThuTu,
                         soThuTuDisplay,ngayKham,thoiGianTiepNhan,lyDoKham,doiTuongKham,loaiDangKyKham,createdBy)
                OUTPUT inserted.id
                SELECT l.maBenhNhan,l.maCoSo,?,?,?,'CHO_KHAM',?,?,?,?,?,l.doiTuongKham,?,?
                FROM dbo.LuotKham l JOIN dbo.BenhNhan p ON p.id=l.maBenhNhan AND p.isDeleted=0
                WHERE l.id=?
                """)) {
            insert.setInt(1, scope.departmentId());
            insert.setObject(2, roomId);
            insert.setString(3, type);
            insert.setObject(4, number);
            insert.setString(5, number == null ? null : String.format("%02d", number));
            insert.setObject(6, now.toLocalDate());
            insert.setObject(7, now);
            insert.setString(8, "Tiếp nhận chỉ định từ lượt khám #" + sourceVisitId);
            insert.setString(9, "NOI_TRU".equals(type) ? "Nội trú" : "Ngoại trú");
            insert.setInt(10, scope.employeeId());
            insert.setInt(11, sourceVisitId);
            try (var rows = insert.executeQuery()) {
                if (!rows.next()) return unavailable();
                visitId = rows.getInt(1);
            }
        }
        execute(connection, """
                INSERT dbo.ChanDoan(maLuotKham,maICD,chanDoanText,laChinh,loaiChanDoan,createdBy)
                SELECT ?,maICD,chanDoanText,laChinh,CASE WHEN laChinh=1 THEN 'SO_BO' ELSE loaiChanDoan END,?
                FROM dbo.ChanDoan WHERE maLuotKham=? AND isDeleted=0 AND (laChinh=1 OR loaiChanDoan='KEM_THEO')
                """, visitId, scope.employeeId(), sourceVisitId);
        if (execute(connection, """
                UPDATE dbo.TiepNhanDieuTri SET trangThai='DA_TIEP_NHAN', maLuotKhamDich=?, tiepNhanBoi=?, tiepNhanLuc=?
                WHERE maLuotKhamNguon=? AND trangThai='CHO_TIEP_NHAN'
                """, visitId, scope.employeeId(), now, sourceVisitId) != 1) return unavailable();
        audit.appendInCurrentTransaction(new HeThongKiemToanNhapLieu(scope.employeeId(), scope.roleId(), scope.roleCode(),
                scope.facilityId(), scope.departmentId(), KiemToanHanhDongMa.VISIT_REGISTERED,
                KiemToanTaiNguyenLoai.VISIT, visitId, KiemToanKetQua.SUCCESS, null, Instant.now(), "DESKTOP", UUID.randomUUID()));
        return KetQua.success(new DaTiepNhan(visitId, now.toLocalDate()));
    }

    private static boolean validRoom(Connection connection, int roomId, int departmentId) throws SQLException {
        try (var room = connection.prepareStatement("""
                SELECT 1 FROM dbo.PhongKham WITH (HOLDLOCK)
                WHERE id=? AND maKhoa=? AND isDeleted=0 AND hoatDong=1
                """)) {
            room.setInt(1, roomId);
            room.setInt(2, departmentId);
            try (var rows = room.executeQuery()) { return rows.next(); }
        }
    }

    private static int execute(Connection connection, String sql, Object... args) throws SQLException {
        try (var query = connection.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) query.setObject(i + 1, args[i]);
            return query.executeUpdate();
        }
    }

    private static KetQua<DaTiepNhan> unavailable() {
        return KetQua.failure("INTAKE_UNAVAILABLE", "Chỉ định không còn chờ tiếp nhận hoặc không thuộc khoa hiện tại.");
    }
}
