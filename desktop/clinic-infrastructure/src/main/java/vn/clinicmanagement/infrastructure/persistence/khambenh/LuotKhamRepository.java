package vn.clinicmanagement.infrastructure.persistence.khambenh;




import vn.clinicmanagement.infrastructure.persistence.khambenh.map.SinhHieuMap;
import vn.clinicmanagement.infrastructure.persistence.khambenh.map.ChanDoanMap;
import vn.clinicmanagement.infrastructure.persistence.khambenh.map.LuotKhamMap;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import java.sql.*;
import java.time.*;
import java.util.*;
import vn.clinicmanagement.domain.examination.*;
import vn.clinicmanagement.domain.common.enums.*;
import vn.clinicmanagement.domain.repositories.*;

/** Đọc và lưu lượt khám trong giao dịch JDBC; kiểm tra phiên bản để tránh ghi đè hồ sơ. */
public final class LuotKhamRepository implements ILuotKhamRepository {
    private final JdbcConnectionProvider nguonKetNoiThanhVien;
    public LuotKhamRepository(JdbcConnectionProvider connections) {
        this.nguonKetNoiThanhVien = Objects.requireNonNull(connections);
    }
    @Override public Optional<LuotKham> findTheoId(int id) {
        return query(true, "id=?", id).stream().findFirst();
    }
    @Override
    public boolean huyLuotChuaPhatSinh(int visitId, int facilityId, long expectedVersion, int actorId, String reason) {
        if (reason == null || reason.isBlank() || reason.length() > 500) return false;
        String sql = """
                UPDATE v WITH (UPDLOCK,HOLDLOCK)
                SET trangThai='DA_HUY',
                    ghiChuTiepDon=RIGHT(CASE WHEN ISNULL(LTRIM(RTRIM(ghiChuTiepDon)),N'')=N'' THEN ? ELSE ghiChuTiepDon+N' | '+? END,500),
                    updatedBy=?,updatedAt=SYSUTCDATETIME(),version=version+1
                FROM dbo.LuotKham v
                WHERE v.id=? AND v.maCoSo=? AND v.version=? AND v.isDeleted=0
                  AND v.trangThai='CHO_KHAM' AND v.thoiGianBatDauKham IS NULL AND v.emrLocked=0
                  AND NOT EXISTS (SELECT 1 FROM dbo.ChanDoan x WITH (HOLDLOCK) WHERE x.maLuotKham=v.id AND x.isDeleted=0)
                  AND NOT EXISTS (SELECT 1 FROM dbo.SinhHieu x WITH (HOLDLOCK) WHERE x.maLuotKham=v.id AND x.isDeleted=0)
                  AND NOT EXISTS (SELECT 1 FROM dbo.ChiDinhDichVu x WITH (HOLDLOCK) WHERE x.maLuotKham=v.id AND x.isDeleted=0)
                  AND NOT EXISTS (SELECT 1 FROM dbo.DonThuoc x WITH (HOLDLOCK) WHERE x.maLuotKham=v.id AND x.isDeleted=0)
                  AND NOT EXISTS (SELECT 1 FROM dbo.HoaDon x WITH (HOLDLOCK) WHERE x.maLuotKham=v.id AND x.isDeleted=0 AND x.daThanhToan>0)
                """;
        try (var lease = nguonKetNoiThanhVien.acquire(); var statement = lease.connection().prepareStatement(sql)) {
            String ghiChu = "[Hủy tiếp đón: " + reason.trim() + "]";
            if (ghiChu.length() > 500) ghiChu = ghiChu.substring(0, 500);
            statement.setNString(1, ghiChu); statement.setNString(2, ghiChu); statement.setInt(3, actorId);
            statement.setInt(4, visitId); statement.setInt(5, facilityId); statement.setLong(6, expectedVersion);
            return statement.executeUpdate() == 1;
        } catch (SQLException ex) { throw new IllegalStateException("Không thể hủy lượt tiếp đón.", ex); }
    }
    @Override public boolean daCoChanDoan(int visitId) {
        try (var lease = nguonKetNoiThanhVien.acquire(); var ps = lease.connection().prepareStatement(
                "SELECT 1 FROM dbo.ChanDoan WHERE maLuotKham=? AND isDeleted=0 AND (maICD IS NOT NULL OR NULLIF(LTRIM(RTRIM(chanDoanText)),N'') IS NOT NULL)")) {
            ps.setInt(1, visitId);
            try (var rs = ps.executeQuery()) { return rs.next(); }
        } catch (SQLException ex) { throw new IllegalStateException("Không kiểm tra được chẩn đoán.", ex); }
    }
    @Override public List<LuotKham> getTatCa() { return query(false, "1=1"); }
    @Override public List<LuotKham> getLuotKhamTheoBacSi(int doctor, LocalDate date) {
        return query(false, "maBacSi=? AND ngayKham=?", doctor, date);
    }
    @Override public List<LuotKham> findTheoTieuChi(ITieuChiLoc<LuotKham> spec) {
        return getTatCa().stream().filter(v -> spec == null || spec.isSatisfiedBy(v)).toList();
    }
    @Override public boolean tonTaiTheoTieuChi(ITieuChiLoc<LuotKham> spec) { return !findTheoTieuChi(spec).isEmpty(); }
    @Override public int demTheoTieuChi(ITieuChiLoc<LuotKham> spec) { return findTheoTieuChi(spec).size(); }
    @Override public PhanTrangKetQua<LuotKham> getTheoTrang(int page, int size, ITieuChiLoc<LuotKham> spec) {
        if (page < 1 || size < 1) throw new IllegalArgumentException("Trang và số dòng phải lớn hơn 0.");
        List<LuotKham> cacDong = findTheoTieuChi(spec);
        return new PhanTrangKetQua<>(cacDong.stream().skip((long)(page-1)*size).limit(size).toList(), cacDong.size(), page, size);
    }
    @Override public void them(LuotKham visit) {
        throw new UnsupportedOperationException("Tạo lượt khám qua nghiệp vụ đăng ký tiếp đón.");
    }
    @Override public void xoa(LuotKham visit) {
        throw new UnsupportedOperationException("Hủy lượt khám qua nghiệp vụ hủy tiếp đón.");
    }
    @Override public int getSoThuTuKeTiep(int facility, int department, LocalDate date) {
        throw new UnsupportedOperationException("Cấp số thứ tự qua nghiệp vụ đăng ký tiếp đón.");
    }
    private List<LuotKham> query(boolean includeVitalSigns, String where, Object... params) {
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire(); var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(
                "SELECT * FROM LuotKham WHERE isDeleted=0 AND " + where)) {
            for (int i=0;i<params.length;i++) lenhTruyVan.setObject(i+1,params[i]);
            List<LuotKham> cacDong = new ArrayList<>();
            try(var ketQuaTruyVan=lenhTruyVan.executeQuery()) { while(ketQuaTruyVan.next()) cacDong.add(LuotKhamMap.map(ketQuaTruyVan)); }
            for(var dong:cacDong) {
                try(var q=phienMuonKetNoi.connection().prepareStatement("SELECT * FROM ChanDoan WHERE maLuotKham=? AND isDeleted=0")) {
                    q.setInt(1,dong.getId());
                    try(var ketQuaTruyVan=q.executeQuery()) { while(ketQuaTruyVan.next()) {
                        dong.getChanDoans().add(ChanDoanMap.map(ketQuaTruyVan, dong.getId()));
                    }}
                }
                if (includeVitalSigns) {
                    getSinhHieu(phienMuonKetNoi.connection(), dong);
                }
            }
            return cacDong;
        } catch(SQLException ex) { throw new IllegalStateException("Không thể đọc lượt khám.",ex); }
    }

    private static void getSinhHieu(Connection connection, LuotKham visit) throws SQLException {
        String sql = """
                SELECT id, mach, nhietDo, huyetApTamThu, huyetApTamTruong, nhipTho, canNang, chieuCao,
                       bmi, spo2, version, createdAt, createdBy, updatedAt, updatedBy
                FROM dbo.SinhHieu WHERE maLuotKham=? AND isDeleted=0 ORDER BY id
                """;
        try (var truyVan = connection.prepareStatement(sql)) {
            truyVan.setInt(1, visit.getId());
            try (var cacDong = truyVan.executeQuery()) {
                while (cacDong.next()) {
                    visit.getSinhHieus().add(SinhHieuMap.map(cacDong, visit));
                }
            }
        }
    }

    
    @Override public void capNhat(LuotKham v) {
        if (!nguonKetNoiThanhVien.isTransactionActive()) throw new IllegalStateException("Lưu lượt khám phải nằm trong giao dịch.");
        String sql="UPDATE LuotKham SET maBacSi=?,maKhoa=?,maPhongKham=?,hinhThucDieuTri=?,trangThai=?,thoiGianBatDauKham=?,thoiGianKetThucKham=?,quaTrinhBenhLy=?,tienSuBanThan=?,tienSuGiaDinh=?,khamToanThan=?,khamBoPhan=?,tomTatBenhAn=?,huongDieuTri=?,loiDanBacSi=?,ketQuaDieuTri=?,huongXuTri=?,ngayHenTaiKham=?,soNgayNghiHuongBHXH=?,lyDoChuyenTuyen=?,emrLocked=?,emrSignature=?,emrLockedAt=?,emrLockedBy=?,version=version+1,updatedAt=GETDATE() WHERE id=? AND version=? AND isDeleted=0";
        try(var phienMuonKetNoi=nguonKetNoiThanhVien.acquire(); var lenhTruyVan=phienMuonKetNoi.connection().prepareStatement(sql)) {
            if (v.getTrangThai() == TrangThaiLuotKham.DANG_KHAM) {
                var c = phienMuonKetNoi.connection();
                int doctor = v.getMaBacSi() == null ? 0 : v.getMaBacSi();
                vn.clinicmanagement.infrastructure.persistence.khambenh.hangdoi.HangDoiKhamDieuPhoiJdbc.khoa(c, doctor, v.getMaPhongKham());
                vn.clinicmanagement.infrastructure.persistence.khambenh.hangdoi.HangDoiKhamDieuPhoiJdbc.checkRanh(c, doctor, v.getMaPhongKham(), v.getId());
            }
            int i=1;
            lenhTruyVan.setObject(i++, v.getMaBacSi());
            lenhTruyVan.setInt(i++, v.getMaKhoa());
            lenhTruyVan.setObject(i++, v.getMaPhongKham());
            lenhTruyVan.setObject(i++, v.getHinhThucDieuTri() == null ? null : v.getHinhThucDieuTri().name());
            lenhTruyVan.setObject(i++, v.getTrangThai() == null ? null : v.getTrangThai().name());
            lenhTruyVan.setObject(i++, v.getThoiGianBatDauKham());
            lenhTruyVan.setObject(i++, v.getThoiGianKetThucKham());
            lenhTruyVan.setObject(i++, v.getQuaTrinhBenhLy());
            lenhTruyVan.setObject(i++, v.getTienSuBanThan());
            lenhTruyVan.setObject(i++, v.getTienSuGiaDinh());
            lenhTruyVan.setObject(i++, v.getKhamToanThan());
            lenhTruyVan.setObject(i++, v.getKhamBoPhan());
            lenhTruyVan.setObject(i++, v.getTomTatBenhAn());
            lenhTruyVan.setObject(i++, v.getHuongDieuTri());
            lenhTruyVan.setObject(i++, v.getLoiDanBacSi());
            lenhTruyVan.setObject(i++, v.getKetQuaDieuTri() == null ? null : v.getKetQuaDieuTri().name());
            lenhTruyVan.setObject(i++, v.getHuongXuTri() == null ? null : v.getHuongXuTri().name());
            lenhTruyVan.setObject(i++, v.getNgayHenTaiKham());
            lenhTruyVan.setObject(i++, v.getSoNgayNghiHuongBHXH());
            lenhTruyVan.setString(i++, v.getLyDoChuyenTuyen());
            lenhTruyVan.setBoolean(i++, v.isEmrLocked());
            lenhTruyVan.setString(i++, v.getEmrSignature());
            lenhTruyVan.setObject(i++, v.getEmrLockedAt());
            lenhTruyVan.setObject(i++, v.getEmrLockedBy());
            lenhTruyVan.setInt(i++,v.getId()); lenhTruyVan.setLong(i,v.getVersion());
            int changed=lenhTruyVan.executeUpdate();
            if(changed!=1) throw new IllegalStateException("Hồ sơ đã được thay đổi bởi người khác. Hãy tải lại.");
            for(ChanDoan d:v.getChanDoans()) {
                boolean chen=d.getId()==null;
                String sqlChanDoan=chen
                    ? "INSERT INTO ChanDoan(maLuotKham,maICD,chanDoanText,laChinh,loaiChanDoan) VALUES(?,?,?,?,?)"
                    : "UPDATE ChanDoan SET maICD=?,chanDoanText=?,laChinh=?,loaiChanDoan=?,version=version+1 WHERE id=? AND maLuotKham=? AND isDeleted=0";
                try(var q=phienMuonKetNoi.connection().prepareStatement(sqlChanDoan)) {
                    int j=1; if(chen)q.setInt(j++,v.getId());
                    q.setObject(j++,d.getMaICD()); q.setString(j++,d.getChanDoanText());
                    q.setBoolean(j++,d.isLaChinh()); q.setString(j++,d.getLoaiChanDoan());
                    if(!chen){q.setInt(j++,d.getId());q.setInt(j,v.getId());}
                    if(q.executeUpdate()!=1)throw new IllegalStateException("Không thể lưu chẩn đoán.");
                }
            }
            addBanGhiSinhHieuMoi(phienMuonKetNoi.connection(), v);
        } catch(SQLException ex){throw new IllegalStateException("Không thể lưu lượt khám.",ex);}
    }

    private void addBanGhiSinhHieuMoi(Connection connection, LuotKham visit) throws SQLException {
        if (visit.getSinhHieus() == null || visit.getSinhHieus().isEmpty()) {
            return;
        }
        String sql = """
                INSERT INTO dbo.SinhHieu (maLuotKham, mach, nhietDo, huyetApTamThu, huyetApTamTruong,
                                          nhipTho, canNang, chieuCao, bmi, spo2, createdBy)
                OUTPUT INSERTED.id VALUES (?,?,?,?,?,?,?,?,?,?,?)
                """;
        for (SinhHieu sinhHieuCacDauHieu : visit.getSinhHieus()) {
            if (sinhHieuCacDauHieu.getId() != null || sinhHieuCacDauHieu.isDeleted()) {
                continue;
            }
            try (var chen = connection.prepareStatement(sql)) {
                chen.setInt(1, visit.getId());
                chen.setObject(2, sinhHieuCacDauHieu.getMach(), Types.INTEGER);
                chen.setBigDecimal(3, sinhHieuCacDauHieu.getNhietDo());
                chen.setObject(4, sinhHieuCacDauHieu.getHuyetApTamThu(), Types.INTEGER);
                chen.setObject(5, sinhHieuCacDauHieu.getHuyetApTamTruong(), Types.INTEGER);
                chen.setObject(6, sinhHieuCacDauHieu.getNhipTho(), Types.INTEGER);
                chen.setBigDecimal(7, sinhHieuCacDauHieu.getCanNang());
                chen.setBigDecimal(8, sinhHieuCacDauHieu.getChieuCao());
                chen.setBigDecimal(9, sinhHieuCacDauHieu.getBmi());
                chen.setBigDecimal(10, sinhHieuCacDauHieu.getSpo2());
                chen.setObject(11, sinhHieuCacDauHieu.getCreatedBy(), Types.INTEGER);
                try (var cacDong = chen.executeQuery()) {
                    if (!cacDong.next()) {
                        throw new SQLException("Không thể lưu sinh hiệu.");
                    }
                    sinhHieuCacDauHieu.setId(cacDong.getInt(1));
                }
            }
        }
    }

    public static String[] getGhiChuLamSang(int visitId, int facilityId, int departmentId) throws SQLException {
        try (var ketNoi = vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection.getConnection();
             var truyVan = ketNoi.prepareStatement(
                     "SELECT quaTrinhBenhLy,tomTatBenhAn,huongDieuTri " +
                     "FROM LuotKham WHERE id=? AND maCoSo=? AND maKhoa=? AND isDeleted=0")) {
            truyVan.setInt(1, visitId);
            truyVan.setInt(2, facilityId);
            truyVan.setInt(3, departmentId);
            try (var cacDong = truyVan.executeQuery()) {
                if (!cacDong.next()) return null;
                return new String[]{cacDong.getString(1), cacDong.getString(2), cacDong.getString(3)};
            }
        }
    }

}
