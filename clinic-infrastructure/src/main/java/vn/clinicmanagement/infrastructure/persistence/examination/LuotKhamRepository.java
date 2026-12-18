package vn.clinicmanagement.infrastructure.persistence.examination;

import java.sql.*;
import java.time.*;
import java.util.*;
import vn.clinicmanagement.domain.examination.*;
import vn.clinicmanagement.domain.common.enums.*;
import vn.clinicmanagement.domain.repositories.*;
import vn.clinicmanagement.infrastructure.persistence.*;

/** Đọc và lưu lượt khám trong giao dịch JDBC; kiểm tra phiên bản để tránh ghi đè hồ sơ. */
public final class LuotKhamRepository implements ILuotKhamRepository {
    private final JdbcConnectionProvider nguonKetNoiThanhVien;
    public LuotKhamRepository(JdbcConnectionProvider connections) {
        this.nguonKetNoiThanhVien = Objects.requireNonNull(connections);
    }
    @Override public Optional<LuotKham> getById(int id) {
        return query(true, "id=?", id).stream().findFirst();
    }
    @Override public List<LuotKham> getAll() { return query(false, "1=1"); }
    @Override public List<LuotKham> getVisitsByDoctor(int doctor, LocalDate date) {
        return query(false, "maBacSi=? AND ngayKham=?", doctor, date);
    }
    @Override public List<LuotKham> find(ITieuChuan<LuotKham> spec) {
        return getAll().stream().filter(v -> spec == null || spec.isSatisfiedBy(v)).toList();
    }
    @Override public boolean exists(ITieuChuan<LuotKham> spec) { return !find(spec).isEmpty(); }
    @Override public int count(ITieuChuan<LuotKham> spec) { return find(spec).size(); }
    @Override public PhanTrangKetQua<LuotKham> getPaged(int page, int size, ITieuChuan<LuotKham> spec) {
        if (page < 1 || size < 1) throw new IllegalArgumentException("Trang và số dòng phải lớn hơn 0.");
        List<LuotKham> cacDong = find(spec);
        return new PhanTrangKetQua<>(cacDong.stream().skip((long)(page-1)*size).limit(size).toList(), cacDong.size(), page, size);
    }
    @Override public void add(LuotKham visit) {
        throw new UnsupportedOperationException("Tạo lượt khám qua nghiệp vụ đăng ký tiếp đón.");
    }
    @Override public void delete(LuotKham visit) {
        throw new UnsupportedOperationException("Hủy lượt khám qua nghiệp vụ hủy tiếp đón.");
    }
    @Override public int getNextQueueNumber(int facility, int department, LocalDate date) {
        throw new UnsupportedOperationException("Cấp số thứ tự qua nghiệp vụ đăng ký tiếp đón.");
    }
    private List<LuotKham> query(boolean includeVitalSigns, String where, Object... params) {
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire(); var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(
                "SELECT * FROM LuotKham WHERE isDeleted=0 AND " + where)) {
            for (int i=0;i<params.length;i++) lenhTruyVan.setObject(i+1,params[i]);
            List<LuotKham> cacDong = new ArrayList<>();
            try(var ketQuaTruyVan=lenhTruyVan.executeQuery()) { while(ketQuaTruyVan.next()) cacDong.add(map(ketQuaTruyVan)); }
            for(var dong:cacDong) {
                try(var q=phienMuonKetNoi.connection().prepareStatement("SELECT * FROM ChanDoan WHERE maLuotKham=? AND isDeleted=0")) {
                    q.setInt(1,dong.getId());
                    try(var ketQuaTruyVan=q.executeQuery()) { while(ketQuaTruyVan.next()) {
                        ChanDoan d=new ChanDoan(); d.setId(ketQuaTruyVan.getInt("id")); d.setMaLuotKham(dong.getId());
                        d.setMaICD((Integer)ketQuaTruyVan.getObject("maICD")); d.setChanDoanText(ketQuaTruyVan.getString("chanDoanText"));
                        d.setLaChinh(ketQuaTruyVan.getBoolean("laChinh")); d.setLoaiChanDoan(ketQuaTruyVan.getString("loaiChanDoan"));
                        dong.getChanDoans().add(d);
                    }}
                }
                if (includeVitalSigns) {
                    loadVitalSigns(phienMuonKetNoi.connection(), dong);
                }
            }
            return cacDong;
        } catch(SQLException ex) { throw new IllegalStateException("Không thể đọc lượt khám.",ex); }
    }

    private static void loadVitalSigns(Connection connection, LuotKham visit) throws SQLException {
        String sql = """
                SELECT id, mach, nhietDo, huyetApTamThu, huyetApTamTruong, nhipTho, canNang, chieuCao,
                       bmi, spo2, version, createdAt, createdBy, updatedAt, updatedBy
                FROM dbo.SinhHieu WHERE maLuotKham=? AND isDeleted=0 ORDER BY id
                """;
        try (var truyVan = connection.prepareStatement(sql)) {
            truyVan.setInt(1, visit.getId());
            try (var cacDong = truyVan.executeQuery()) {
                while (cacDong.next()) {
                    SinhHieu sinhHieuCacDauHieu = new SinhHieu();
                    sinhHieuCacDauHieu.setId(cacDong.getInt("id"));
                    sinhHieuCacDauHieu.setMaLuotKham(visit.getId());
                    sinhHieuCacDauHieu.setLuotKham(visit);
                    sinhHieuCacDauHieu.setMach(cacDong.getObject("mach", Integer.class));
                    sinhHieuCacDauHieu.setNhietDo(cacDong.getBigDecimal("nhietDo"));
                    sinhHieuCacDauHieu.setHuyetApTamThu(cacDong.getObject("huyetApTamThu", Integer.class));
                    sinhHieuCacDauHieu.setHuyetApTamTruong(cacDong.getObject("huyetApTamTruong", Integer.class));
                    sinhHieuCacDauHieu.setNhipTho(cacDong.getObject("nhipTho", Integer.class));
                    sinhHieuCacDauHieu.setCanNang(cacDong.getBigDecimal("canNang"));
                    sinhHieuCacDauHieu.setChieuCao(cacDong.getBigDecimal("chieuCao"));
                    sinhHieuCacDauHieu.setBmi(cacDong.getBigDecimal("bmi"));
                    sinhHieuCacDauHieu.setSpo2(cacDong.getBigDecimal("spo2"));
                    sinhHieuCacDauHieu.setVersion(cacDong.getLong("version"));
                    sinhHieuCacDauHieu.setCreatedAt(cacDong.getTimestamp("createdAt").toLocalDateTime());
                    sinhHieuCacDauHieu.setCreatedBy(cacDong.getObject("createdBy", Integer.class));
                    Timestamp updatedAt = cacDong.getTimestamp("updatedAt");
                    sinhHieuCacDauHieu.setUpdatedAt(updatedAt == null ? null : updatedAt.toLocalDateTime());
                    sinhHieuCacDauHieu.setUpdatedBy(cacDong.getObject("updatedBy", Integer.class));
                    visit.getSinhHieus().add(sinhHieuCacDauHieu);
                }
            }
        }
    }

    private LuotKham map(ResultSet rs) throws SQLException {
        LuotKham v=new LuotKham(); v.setId(rs.getInt("id")); v.setVersion(rs.getLong("version"));
        var daKhoaTai = rs.getTimestamp("emrLockedAt");
        v.restoreEmrLock(rs.getBoolean("emrLocked"), rs.getString("emrSignature"),
                daKhoaTai != null ? daKhoaTai.toLocalDateTime() : null, rs.getObject("emrLockedBy", Integer.class));
        v.setMaBenhNhan(rs.getInt("maBenhNhan"));
        v.setMaBacSi((Integer)rs.getObject("maBacSi"));
        v.setMaCoSo(rs.getInt("maCoSo"));
        v.setMaKhoa(rs.getInt("maKhoa"));
        v.setMaPhongKham((Integer)rs.getObject("maPhongKham"));
        v.setHinhThucDieuTri(rs.getString("hinhThucDieuTri") == null ? HinhThucDieuTri.NGOAI_TRU : HinhThucDieuTri.valueOf(rs.getString("hinhThucDieuTri")));
        v.setTrangThai(rs.getString("trangThai") == null ? null : TrangThaiLuotKham.valueOf(rs.getString("trangThai")));
        v.setNgayKham(rs.getDate("ngayKham") == null ? null : rs.getDate("ngayKham").toLocalDate());
        v.setThoiGianBatDauKham(rs.getTimestamp("thoiGianBatDauKham") == null ? null : rs.getTimestamp("thoiGianBatDauKham").toLocalDateTime());
        v.setThoiGianKetThucKham(rs.getTimestamp("thoiGianKetThucKham") == null ? null : rs.getTimestamp("thoiGianKetThucKham").toLocalDateTime());
        v.setThoiGianTiepNhan(rs.getTimestamp("thoiGianTiepNhan") == null ? null : rs.getTimestamp("thoiGianTiepNhan").toLocalDateTime());
        v.setSoThuTuDisplay(rs.getString("soThuTuDisplay"));
        v.setLyDoKham(rs.getString("lyDoKham"));
        v.setLyDoChuyenTuyen(rs.getString("lyDoChuyenTuyen"));
        v.setQuaTrinhBenhLy(rs.getString("quaTrinhBenhLy"));
        v.setTienSuBanThan(rs.getString("tienSuBanThan"));
        v.setTienSuGiaDinh(rs.getString("tienSuGiaDinh"));
        v.setKhamToanThan(rs.getString("khamToanThan"));
        v.setKhamBoPhan(rs.getString("khamBoPhan"));
        v.setTomTatBenhAn(rs.getString("tomTatBenhAn"));
        v.setHuongDieuTri(rs.getString("huongDieuTri"));
        v.setLoiDanBacSi(rs.getString("loiDanBacSi"));
        v.setKetQuaDieuTri(rs.getString("ketQuaDieuTri") == null ? null : KetQuaDieuTri.valueOf(rs.getString("ketQuaDieuTri")));
        v.setHuongXuTri(rs.getString("huongXuTri") == null ? null : HuongXuTri.valueOf(rs.getString("huongXuTri")));
        v.setNgayHenTaiKham(rs.getDate("ngayHenTaiKham") == null ? null : rs.getDate("ngayHenTaiKham").toLocalDate());
        v.setSoNgayNghiHuongBHXH((Integer)rs.getObject("soNgayNghiHuongBHXH"));
        return v;
    }
    @Override public void update(LuotKham v) {
        if (!nguonKetNoiThanhVien.isTransactionActive()) throw new IllegalStateException("Lưu lượt khám phải nằm trong giao dịch.");
        String sql="UPDATE LuotKham SET maBacSi=?,maKhoa=?,maPhongKham=?,hinhThucDieuTri=?,trangThai=?,thoiGianBatDauKham=?,thoiGianKetThucKham=?,quaTrinhBenhLy=?,tienSuBanThan=?,tienSuGiaDinh=?,khamToanThan=?,khamBoPhan=?,tomTatBenhAn=?,huongDieuTri=?,loiDanBacSi=?,ketQuaDieuTri=?,huongXuTri=?,ngayHenTaiKham=?,soNgayNghiHuongBHXH=?,lyDoChuyenTuyen=?,emrLocked=?,emrSignature=?,emrLockedAt=?,emrLockedBy=?,version=version+1,updatedAt=GETDATE() WHERE id=? AND version=? AND isDeleted=0";
        try(var phienMuonKetNoi=nguonKetNoiThanhVien.acquire(); var lenhTruyVan=phienMuonKetNoi.connection().prepareStatement(sql)) {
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
            insertNewVitalSigns(phienMuonKetNoi.connection(), v);
        } catch(SQLException ex){throw new IllegalStateException("Không thể lưu lượt khám.",ex);}
    }

    private void insertNewVitalSigns(Connection connection, LuotKham visit) throws SQLException {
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

    public static String[] loadClinicalNotes(int visitId, int facilityId, int departmentId) throws SQLException {
        try (var ketNoi = vn.clinicmanagement.infrastructure.persistence.SqlConnection.getConnection();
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
