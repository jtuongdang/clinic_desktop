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
    private final JdbcConnectionProvider connections;
    public LuotKhamRepository(JdbcConnectionProvider connections) {
        this.connections = Objects.requireNonNull(connections);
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
        List<LuotKham> rows = find(spec);
        return new PhanTrangKetQua<>(rows.stream().skip((long)(page-1)*size).limit(size).toList(), rows.size(), page, size);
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
        try (var lease = connections.acquire(); var ps = lease.connection().prepareStatement(
                "SELECT * FROM LuotKham WHERE isDeleted=0 AND " + where)) {
            for (int i=0;i<params.length;i++) ps.setObject(i+1,params[i]);
            List<LuotKham> rows = new ArrayList<>();
            try(var rs=ps.executeQuery()) { while(rs.next()) rows.add(map(rs)); }
            for(var row:rows) {
                try(var q=lease.connection().prepareStatement("SELECT * FROM ChanDoan WHERE maLuotKham=? AND isDeleted=0")) {
                    q.setInt(1,row.getId());
                    try(var rs=q.executeQuery()) { while(rs.next()) {
                        ChanDoan d=new ChanDoan(); d.setId(rs.getInt("id")); d.setMaLuotKham(row.getId());
                        d.setMaICD((Integer)rs.getObject("maICD")); d.setChanDoanText(rs.getString("chanDoanText"));
                        d.setLaChinh(rs.getBoolean("laChinh")); d.setLoaiChanDoan(rs.getString("loaiChanDoan"));
                        row.getChanDoans().add(d);
                    }}
                }
                if (includeVitalSigns) {
                    loadVitalSigns(lease.connection(), row);
                }
            }
            return rows;
        } catch(SQLException ex) { throw new IllegalStateException("Không thể đọc lượt khám.",ex); }
    }

    private static void loadVitalSigns(Connection connection, LuotKham visit) throws SQLException {
        String sql = """
                SELECT id, mach, nhietDo, huyetApTamThu, huyetApTamTruong, nhipTho, canNang, chieuCao,
                       bmi, spo2, version, createdAt, createdBy, updatedAt, updatedBy
                FROM dbo.SinhHieu WHERE maLuotKham=? AND isDeleted=0 ORDER BY id
                """;
        try (var query = connection.prepareStatement(sql)) {
            query.setInt(1, visit.getId());
            try (var rows = query.executeQuery()) {
                while (rows.next()) {
                    SinhHieu vitalSigns = new SinhHieu();
                    vitalSigns.setId(rows.getInt("id"));
                    vitalSigns.setMaLuotKham(visit.getId());
                    vitalSigns.setLuotKham(visit);
                    vitalSigns.setMach(rows.getObject("mach", Integer.class));
                    vitalSigns.setNhietDo(rows.getBigDecimal("nhietDo"));
                    vitalSigns.setHuyetApTamThu(rows.getObject("huyetApTamThu", Integer.class));
                    vitalSigns.setHuyetApTamTruong(rows.getObject("huyetApTamTruong", Integer.class));
                    vitalSigns.setNhipTho(rows.getObject("nhipTho", Integer.class));
                    vitalSigns.setCanNang(rows.getBigDecimal("canNang"));
                    vitalSigns.setChieuCao(rows.getBigDecimal("chieuCao"));
                    vitalSigns.setBmi(rows.getBigDecimal("bmi"));
                    vitalSigns.setSpo2(rows.getBigDecimal("spo2"));
                    vitalSigns.setVersion(rows.getLong("version"));
                    vitalSigns.setCreatedAt(rows.getTimestamp("createdAt").toLocalDateTime());
                    vitalSigns.setCreatedBy(rows.getObject("createdBy", Integer.class));
                    Timestamp updatedAt = rows.getTimestamp("updatedAt");
                    vitalSigns.setUpdatedAt(updatedAt == null ? null : updatedAt.toLocalDateTime());
                    vitalSigns.setUpdatedBy(rows.getObject("updatedBy", Integer.class));
                    visit.getSinhHieus().add(vitalSigns);
                }
            }
        }
    }

    private LuotKham map(ResultSet rs) throws SQLException {
        LuotKham v=new LuotKham(); v.setId(rs.getInt("id")); v.setVersion(rs.getLong("version"));
        var lockedAt = rs.getTimestamp("emrLockedAt");
        v.restoreEmrLock(rs.getBoolean("emrLocked"), rs.getString("emrSignature"),
                lockedAt != null ? lockedAt.toLocalDateTime() : null, rs.getObject("emrLockedBy", Integer.class));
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
        if (!connections.isTransactionActive()) throw new IllegalStateException("Lưu lượt khám phải nằm trong giao dịch.");
        String sql="UPDATE LuotKham SET maBacSi=?,maKhoa=?,maPhongKham=?,hinhThucDieuTri=?,trangThai=?,thoiGianBatDauKham=?,thoiGianKetThucKham=?,quaTrinhBenhLy=?,tienSuBanThan=?,tienSuGiaDinh=?,khamToanThan=?,khamBoPhan=?,tomTatBenhAn=?,huongDieuTri=?,loiDanBacSi=?,ketQuaDieuTri=?,huongXuTri=?,ngayHenTaiKham=?,soNgayNghiHuongBHXH=?,lyDoChuyenTuyen=?,emrLocked=?,emrSignature=?,emrLockedAt=?,emrLockedBy=?,version=version+1,updatedAt=GETDATE() WHERE id=? AND version=? AND isDeleted=0";
        try(var lease=connections.acquire(); var ps=lease.connection().prepareStatement(sql)) {
            int i=1;
            ps.setObject(i++, v.getMaBacSi());
            ps.setInt(i++, v.getMaKhoa());
            ps.setObject(i++, v.getMaPhongKham());
            ps.setObject(i++, v.getHinhThucDieuTri() == null ? null : v.getHinhThucDieuTri().name());
            ps.setObject(i++, v.getTrangThai() == null ? null : v.getTrangThai().name());
            ps.setObject(i++, v.getThoiGianBatDauKham());
            ps.setObject(i++, v.getThoiGianKetThucKham());
            ps.setObject(i++, v.getQuaTrinhBenhLy());
            ps.setObject(i++, v.getTienSuBanThan());
            ps.setObject(i++, v.getTienSuGiaDinh());
            ps.setObject(i++, v.getKhamToanThan());
            ps.setObject(i++, v.getKhamBoPhan());
            ps.setObject(i++, v.getTomTatBenhAn());
            ps.setObject(i++, v.getHuongDieuTri());
            ps.setObject(i++, v.getLoiDanBacSi());
            ps.setObject(i++, v.getKetQuaDieuTri() == null ? null : v.getKetQuaDieuTri().name());
            ps.setObject(i++, v.getHuongXuTri() == null ? null : v.getHuongXuTri().name());
            ps.setObject(i++, v.getNgayHenTaiKham());
            ps.setObject(i++, v.getSoNgayNghiHuongBHXH());
            ps.setString(i++, v.getLyDoChuyenTuyen());
            ps.setBoolean(i++, v.isEmrLocked());
            ps.setString(i++, v.getEmrSignature());
            ps.setObject(i++, v.getEmrLockedAt());
            ps.setObject(i++, v.getEmrLockedBy());
            ps.setInt(i++,v.getId()); ps.setLong(i,v.getVersion());
            int changed=ps.executeUpdate();
            if(changed!=1) throw new IllegalStateException("Hồ sơ đã được thay đổi bởi người khác. Hãy tải lại.");
            for(ChanDoan d:v.getChanDoans()) {
                boolean insert=d.getId()==null;
                String diagnosisSql=insert
                    ? "INSERT INTO ChanDoan(maLuotKham,maICD,chanDoanText,laChinh,loaiChanDoan) VALUES(?,?,?,?,?)"
                    : "UPDATE ChanDoan SET maICD=?,chanDoanText=?,laChinh=?,loaiChanDoan=?,version=version+1 WHERE id=? AND maLuotKham=? AND isDeleted=0";
                try(var q=lease.connection().prepareStatement(diagnosisSql)) {
                    int j=1; if(insert)q.setInt(j++,v.getId());
                    q.setObject(j++,d.getMaICD()); q.setString(j++,d.getChanDoanText());
                    q.setBoolean(j++,d.isLaChinh()); q.setString(j++,d.getLoaiChanDoan());
                    if(!insert){q.setInt(j++,d.getId());q.setInt(j,v.getId());}
                    if(q.executeUpdate()!=1)throw new IllegalStateException("Không thể lưu chẩn đoán.");
                }
            }
            insertNewVitalSigns(lease.connection(), v);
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
        for (SinhHieu vitalSigns : visit.getSinhHieus()) {
            if (vitalSigns.getId() != null || vitalSigns.isDeleted()) {
                continue;
            }
            try (var insert = connection.prepareStatement(sql)) {
                insert.setInt(1, visit.getId());
                insert.setObject(2, vitalSigns.getMach(), Types.INTEGER);
                insert.setBigDecimal(3, vitalSigns.getNhietDo());
                insert.setObject(4, vitalSigns.getHuyetApTamThu(), Types.INTEGER);
                insert.setObject(5, vitalSigns.getHuyetApTamTruong(), Types.INTEGER);
                insert.setObject(6, vitalSigns.getNhipTho(), Types.INTEGER);
                insert.setBigDecimal(7, vitalSigns.getCanNang());
                insert.setBigDecimal(8, vitalSigns.getChieuCao());
                insert.setBigDecimal(9, vitalSigns.getBmi());
                insert.setBigDecimal(10, vitalSigns.getSpo2());
                insert.setObject(11, vitalSigns.getCreatedBy(), Types.INTEGER);
                try (var rows = insert.executeQuery()) {
                    if (!rows.next()) {
                        throw new SQLException("Không thể lưu sinh hiệu.");
                    }
                    vitalSigns.setId(rows.getInt(1));
                }
            }
        }
    }

    public static String[] loadClinicalNotes(int visitId, int facilityId, int departmentId) throws SQLException {
        try (var connection = vn.clinicmanagement.infrastructure.persistence.SqlConnection.getConnection();
             var query = connection.prepareStatement(
                     "SELECT quaTrinhBenhLy,tomTatBenhAn,huongDieuTri " +
                     "FROM LuotKham WHERE id=? AND maCoSo=? AND maKhoa=? AND isDeleted=0")) {
            query.setInt(1, visitId);
            query.setInt(2, facilityId);
            query.setInt(3, departmentId);
            try (var rows = query.executeQuery()) {
                if (!rows.next()) return null;
                return new String[]{rows.getString(1), rows.getString(2), rows.getString(3)};
            }
        }
    }

}
