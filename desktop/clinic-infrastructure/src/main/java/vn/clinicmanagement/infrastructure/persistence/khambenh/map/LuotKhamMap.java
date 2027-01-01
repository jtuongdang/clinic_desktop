package vn.clinicmanagement.infrastructure.persistence.khambenh.map;

import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import java.sql.*;
import java.time.*;
import java.util.*;
import vn.clinicmanagement.domain.examination.*;
import vn.clinicmanagement.domain.common.enums.*;
import vn.clinicmanagement.domain.repositories.*;

import vn.clinicmanagement.infrastructure.persistence.khambenh.*;

public final class LuotKhamMap {
    private LuotKhamMap() {}

    public static LuotKham map(ResultSet rs) throws SQLException {
            LuotKham v=new LuotKham(); v.setId(rs.getInt("id")); v.setVersion(rs.getLong("version"));
            var daKhoaTai = rs.getTimestamp("emrLockedAt");
            v.restoreEmrLock(rs.getBoolean("emrLocked"), rs.getString("emrSignature"),
                    daKhoaTai != null ? daKhoaTai.toLocalDateTime() : null, rs.getObject("emrLockedBy", Integer.class));
            v.setMaBenhNhan(rs.getInt("maBenhNhan"));
            v.setMaBacSi((Integer)rs.getObject("maBacSi"));
            v.setMaCoSo(rs.getInt("maCoSo"));
            v.setMaKhoa(rs.getInt("maKhoa"));
            v.setMaPhongKham((Integer)rs.getObject("maPhongKham"));
            v.setDoiTuongKham(docDoiTuong(rs.getString("doiTuongKham")));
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

    /** Thiếu cột này thì chi phí của bệnh nhân BHYT bị tính như tự trả. Mã "YEU_CAU" do bản cũ ghi. */
    private static DoiTuongKham docDoiTuong(String ma) {
        if (ma == null || ma.isBlank()) return DoiTuongKham.THU_PHI;
        if ("YEU_CAU".equals(ma.trim())) return DoiTuongKham.DICH_VU_YEU_CAU;
        try { return DoiTuongKham.valueOf(ma.trim()); } catch (IllegalArgumentException ex) { return DoiTuongKham.THU_PHI; }
    }
}
