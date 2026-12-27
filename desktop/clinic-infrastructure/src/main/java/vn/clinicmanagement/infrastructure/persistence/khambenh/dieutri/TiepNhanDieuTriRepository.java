package vn.clinicmanagement.infrastructure.persistence.khambenh.dieutri;

import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;
import vn.clinicmanagement.application.examination.interfaces.ITiepNhanDieuTriRepository;
import vn.clinicmanagement.domain.common.enums.HinhThucDieuTri;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.tiepdon.hangdoi.TiepDonHangDoiRepository;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class TiepNhanDieuTriRepository implements ITiepNhanDieuTriRepository {
    private static final ZoneId NGHIEP_VU_MUI_GIO = ZoneId.of("Asia/Ho_Chi_Minh");
    private final JdbcConnectionProvider nguonKetNoiThanhVien;
    private final ITransactionBoundary quanLyGiaoDichThanhVien;
    private final IKiemToanWriteRepository kiemToanThanhVien;

    public TiepNhanDieuTriRepository(JdbcConnectionProvider connections,
            ITransactionBoundary transactions, IKiemToanWriteRepository audit) {
        this.nguonKetNoiThanhVien = connections;
        this.quanLyGiaoDichThanhVien = transactions;
        this.kiemToanThanhVien = audit;
    }

    @Override
    public boolean sendYeuCauTiepNhanDieuTri(int sourceVisitId, int targetDepartmentId, HinhThucDieuTri type, int orderedBy) {
        if (!nguonKetNoiThanhVien.isTransactionActive()) throw new IllegalStateException("Chỉ định phải lưu cùng lượt khám nguồn.");
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire()) {
            var ketNoi = phienMuonKetNoi.connection();
            int updated = execute(ketNoi, """
                    UPDATE dbo.TiepNhanDieuTri SET maKhoaDich=?, loaiDieuTri=?, chiDinhBoi=?,
                        chiDinhLuc=?, trangThai='CHO_TIEP_NHAN'
                    WHERE maLuotKhamNguon=? AND trangThai<>'DA_TIEP_NHAN'
                    """, targetDepartmentId, type.name(), orderedBy, LocalDateTime.now(NGHIEP_VU_MUI_GIO), sourceVisitId);
            if (updated == 1) return true;
            return execute(ketNoi, """
                    INSERT dbo.TiepNhanDieuTri(maLuotKhamNguon,maKhoaDich,loaiDieuTri,trangThai,chiDinhLuc,chiDinhBoi)
                    SELECT ?,?,?,'CHO_TIEP_NHAN',?,?
                    WHERE NOT EXISTS (SELECT 1 FROM dbo.TiepNhanDieuTri WITH (UPDLOCK,HOLDLOCK) WHERE maLuotKhamNguon=?)
                    """, sourceVisitId, targetDepartmentId, type.name(), LocalDateTime.now(NGHIEP_VU_MUI_GIO),
                    orderedBy, sourceVisitId) == 1;
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể gửi chỉ định đến khoa tiếp nhận.", ex);
        }
    }

    @Override
    public List<ChiDinh> getDanhSachTiepNhanDieuTri(PhanQuyenNguCanh scope) {
        var cacPhanTu = new ArrayList<ChiDinh>();
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire(); var cauLenh = phienMuonKetNoi.connection().prepareStatement("""
                SELECT t.maLuotKhamNguon, p.maBenhNhanFormat, CONCAT(p.ho,N' ',p.ten) AS patientName,
                       k.tenKhoa, d.chanDoanText, t.loaiDieuTri, t.chiDinhLuc, t.maLuotKhamDich, child.ngayKham, dest.id, dest.tenKhoa
                FROM dbo.TiepNhanDieuTri t
                JOIN dbo.LuotKham l ON l.id=t.maLuotKhamNguon AND l.isDeleted=0
                JOIN dbo.BenhNhan p ON p.id=l.maBenhNhan AND p.isDeleted=0
                JOIN dbo.Khoa k ON k.id=l.maKhoa
                JOIN dbo.Khoa dest ON dest.id=t.maKhoaDich AND dest.maCoSo=l.maCoSo AND dest.hoatDong=1 AND dest.isDeleted=0
                LEFT JOIN dbo.LuotKham child ON child.id=t.maLuotKhamDich AND child.isDeleted=0
                OUTER APPLY (SELECT TOP 1 cd.chanDoanText FROM dbo.ChanDoan cd
                    WHERE cd.maLuotKham=l.id AND cd.isDeleted=0 AND cd.laChinh=1 ORDER BY cd.id DESC) d
                WHERE (?=0 OR t.maKhoaDich=?) AND l.maCoSo=? AND l.trangThai='HOAN_THANH'
                  AND (t.trangThai='CHO_TIEP_NHAN' OR (t.trangThai='DA_TIEP_NHAN' AND t.tiepNhanLuc>=?))
                ORDER BY CASE WHEN t.trangThai='CHO_TIEP_NHAN' THEN 0 ELSE 1 END, t.chiDinhLuc, t.maLuotKhamNguon
                """)) {
            cauLenh.setInt(1, "ADMIN".equals(scope.maVaiTro()) ? 0 : scope.idKhoa());
            cauLenh.setInt(2, scope.idKhoa());
            cauLenh.setInt(3, scope.idCoSo());
            cauLenh.setObject(4, LocalDate.now(NGHIEP_VU_MUI_GIO).atStartOfDay());
            try (var cacDong = cauLenh.executeQuery()) {
                while (cacDong.next()) {
                    cacPhanTu.add(new ChiDinh(cacDong.getInt(1), cacDong.getString(2), cacDong.getString(3), cacDong.getString(4),
                            cacDong.getString(5), HinhThucDieuTri.valueOf(cacDong.getString(6)),
                            cacDong.getObject(7, LocalDateTime.class), cacDong.getObject(8, Integer.class),
                            cacDong.getObject(9, LocalDate.class), cacDong.getInt(10), cacDong.getString(11)));
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải chỉ định tiếp nhận.", ex);
        }
        return List.copyOf(cacPhanTu);
    }

    @Override
    public KetQua<DaTiepNhan> tiepNhanDieuTri(int sourceVisitId, Integer roomId, PhanQuyenNguCanh scope) {
        return quanLyGiaoDichThanhVien.inTransaction(() -> {
            try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire()) {
                return tiepNhanTrongGiaoDich(phienMuonKetNoi.connection(), sourceVisitId, roomId, scope);
            } catch (SQLException ex) {
                throw new IllegalStateException("Không thể tiếp nhận lượt điều trị.", ex);
            }
        });
    }

    private KetQua<DaTiepNhan> tiepNhanTrongGiaoDich(Connection connection, int sourceVisitId, Integer roomId,
            PhanQuyenNguCanh scope) throws SQLException {
        // Khóa lượt nguồn trước khi đọc chỉ định. Lưu xử trí và mở lại bệnh án dùng cùng thứ tự.
        try (var nguon = connection.prepareStatement("""
                SELECT 1 FROM dbo.LuotKham WITH (UPDLOCK,HOLDLOCK)
                WHERE id=? AND maCoSo=? AND trangThai='HOAN_THANH' AND isDeleted=0
                """)) {
            nguon.setInt(1, sourceVisitId);
            nguon.setInt(2, scope.idCoSo());
            try (var cacDong = nguon.executeQuery()) {
                if (!cacDong.next()) return createKetQuaKhongTheTiepNhan();
            }
        }

        String loai;
        int khoaDich;
        try (var yeuCau = connection.prepareStatement("""
                SELECT t.loaiDieuTri, t.trangThai, t.maLuotKhamDich, child.ngayKham, t.maKhoaDich
                FROM dbo.TiepNhanDieuTri t WITH (UPDLOCK,HOLDLOCK)
                JOIN dbo.Khoa k ON k.id=t.maKhoaDich AND k.maCoSo=? AND k.isDeleted=0 AND k.hoatDong=1
                LEFT JOIN dbo.LuotKham child ON child.id=t.maLuotKhamDich AND child.isDeleted=0
                WHERE t.maLuotKhamNguon=? AND (?=0 OR t.maKhoaDich=?) AND t.trangThai<>'DA_HUY'
                """)) {
            yeuCau.setInt(1, scope.idCoSo());
            yeuCau.setInt(2, sourceVisitId);
            yeuCau.setInt(3, "ADMIN".equals(scope.maVaiTro()) ? 0 : scope.idKhoa());
            yeuCau.setInt(4, scope.idKhoa());
            try (var cacDong = yeuCau.executeQuery()) {
                if (!cacDong.next()) return createKetQuaKhongTheTiepNhan();
                if ("DA_TIEP_NHAN".equals(cacDong.getString("trangThai"))) {
                    LocalDate ngay = cacDong.getObject("ngayKham", LocalDate.class);
                    return ngay == null ? createKetQuaKhongTheTiepNhan() : KetQua.success(new DaTiepNhan(cacDong.getInt("maLuotKhamDich"), ngay));
                }
                loai = cacDong.getString("loaiDieuTri");
                khoaDich = cacDong.getInt("maKhoaDich");
            }
        }

        if (roomId != null && !phongTiepNhanHopLe(connection, roomId, khoaDich)) {
            return KetQua.failure("ROOM_UNAVAILABLE", "Phòng đã chọn không hoạt động hoặc không thuộc khoa tiếp nhận.");
        }
        LocalDateTime hienTai = LocalDateTime.now(NGHIEP_VU_MUI_GIO);
        Integer so = roomId == null ? null : TiepDonHangDoiRepository.calculateSoThuTuTiepTheo(connection, roomId, hienTai.toLocalDate());
        int maLuotKham2;
        try (var chen = connection.prepareStatement("""
                INSERT dbo.LuotKham(maBenhNhan,maCoSo,maKhoa,maPhongKham,hinhThucDieuTri,trangThai,soThuTu,
                         soThuTuDisplay,ngayKham,thoiGianTiepNhan,lyDoKham,doiTuongKham,loaiDangKyKham,createdBy)
                OUTPUT inserted.id
                SELECT l.maBenhNhan,l.maCoSo,?,?,?,'CHO_KHAM',?,?,?,?,?,l.doiTuongKham,?,?
                FROM dbo.LuotKham l JOIN dbo.BenhNhan p ON p.id=l.maBenhNhan AND p.isDeleted=0
                WHERE l.id=?
                """)) {
            chen.setInt(1, khoaDich);
            chen.setObject(2, roomId);
            chen.setString(3, loai);
            chen.setObject(4, so);
            chen.setString(5, so == null ? null : String.format("%02d", so));
            chen.setObject(6, hienTai.toLocalDate());
            chen.setObject(7, hienTai);
            chen.setString(8, "Tiếp nhận chỉ định từ lượt khám #" + sourceVisitId);
            chen.setString(9, "NOI_TRU".equals(loai) ? "Nội trú" : "Ngoại trú");
            chen.setInt(10, scope.idNhanVien());
            chen.setInt(11, sourceVisitId);
            try (var cacDong = chen.executeQuery()) {
                if (!cacDong.next()) return createKetQuaKhongTheTiepNhan();
                maLuotKham2 = cacDong.getInt(1);
            }
        }
        execute(connection, """
                INSERT dbo.ChanDoan(maLuotKham,maICD,chanDoanText,laChinh,loaiChanDoan,createdBy)
                SELECT ?,maICD,chanDoanText,laChinh,CASE WHEN laChinh=1 THEN 'SO_BO' ELSE loaiChanDoan END,?
                FROM dbo.ChanDoan WHERE maLuotKham=? AND isDeleted=0 AND (laChinh=1 OR loaiChanDoan='KEM_THEO')
                """, maLuotKham2, scope.idNhanVien(), sourceVisitId);
        if (execute(connection, """
                UPDATE dbo.TiepNhanDieuTri SET trangThai='DA_TIEP_NHAN', maLuotKhamDich=?, tiepNhanBoi=?, tiepNhanLuc=?
                WHERE maLuotKhamNguon=? AND trangThai='CHO_TIEP_NHAN'
                """, maLuotKham2, scope.idNhanVien(), hienTai, sourceVisitId) != 1) return createKetQuaKhongTheTiepNhan();
        kiemToanThanhVien.recordTrongGiaoDichHienTai(new HeThongKiemToanNhapLieu(scope.idNhanVien(), scope.idVaiTro(), scope.maVaiTro(),
                scope.idCoSo(), scope.idKhoa(), KiemToanHanhDongMa.VISIT_REGISTERED,
                KiemToanTaiNguyenLoai.VISIT, maLuotKham2, KiemToanKetQua.SUCCESS, null, Instant.now(), "DESKTOP", UUID.randomUUID()));
        return KetQua.success(new DaTiepNhan(maLuotKham2, hienTai.toLocalDate()));
    }

    private static boolean phongTiepNhanHopLe(Connection connection, int roomId, int departmentId) throws SQLException {
        try (var phong = connection.prepareStatement("""
                SELECT 1 FROM dbo.PhongKham WITH (HOLDLOCK)
                WHERE id=? AND maKhoa=? AND isDeleted=0 AND hoatDong=1
                """)) {
            phong.setInt(1, roomId);
            phong.setInt(2, departmentId);
            try (var cacDong = phong.executeQuery()) { return cacDong.next(); }
        }
    }

    // Gan tham so SQL va tra so dong duoc cap nhat
    private static int execute(Connection connection, String sql, Object... args) throws SQLException {
        try (var truyVan = connection.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) truyVan.setObject(i + 1, args[i]);
            return truyVan.executeUpdate();
        }
    }

    private static KetQua<DaTiepNhan> createKetQuaKhongTheTiepNhan() {
        return KetQua.failure("INTAKE_UNAVAILABLE", "Chỉ định không còn chờ tiếp nhận hoặc không thuộc khoa hiện tại.");
    }
}
