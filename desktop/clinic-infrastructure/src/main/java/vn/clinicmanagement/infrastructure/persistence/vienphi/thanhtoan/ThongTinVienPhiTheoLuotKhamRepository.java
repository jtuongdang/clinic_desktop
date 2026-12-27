package vn.clinicmanagement.infrastructure.persistence.vienphi.thanhtoan;

import vn.clinicmanagement.application.billing.interfaces.IThongTinVienPhiTheoLuotKhamRepository;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import java.sql.*;
import java.util.*;

public final class ThongTinVienPhiTheoLuotKhamRepository implements IThongTinVienPhiTheoLuotKhamRepository {
    private final JdbcConnectionProvider nguonKetNoiThanhVien;
    public ThongTinVienPhiTheoLuotKhamRepository(JdbcConnectionProvider connections) {
        this.nguonKetNoiThanhVien = connections;
    }

    private static final String THONG_TIN = "SELECT l.id maLuotKham,p.maBenhNhanFormat,p.ho+N' '+p.ten patientName,p.ngaySinh,p.gioiTinh,p.diaChi,p.dienThoai,k.tenKhoa,r.tenPhong,l.doiTuongKham,l.hinhThucDieuTri,l.loaiDangKyKham,l.trangThai,l.thoiGianTiepNhan,l.thoiGianKetThucKham,"
   +"ISNULL(cs.tenCoSo,N'') facilityName,"
   +"ISNULL(bh.soBaoHiem,N'') bhytNumber,bh.ngayHetHan bhytExpiry,"
   +"COALESCE(NULLIF(diag.chanDoanDisplay,N''),l.lyDoKham,N'') diagnosis "
   +"FROM LuotKham l JOIN BenhNhan p ON p.id=l.maBenhNhan AND p.isDeleted=0 JOIN Khoa k ON k.id=l.maKhoa LEFT JOIN PhongKham r ON r.id=l.maPhongKham LEFT JOIN CoSo cs ON cs.id=l.maCoSo "
   +"OUTER APPLY (SELECT TOP 1 b.soBaoHiem,b.ngayHetHan FROM BaoHiem b WHERE b.maBenhNhan=p.id AND b.isDeleted=0 ORDER BY b.ngayHetHan DESC,b.id DESC) bh "
   +"OUTER APPLY (SELECT TOP 1 CASE WHEN icd.maICD IS NOT NULL AND icd.maICD<>'' THEN icd.maICD+N'-'+cd.chanDoanText ELSE cd.chanDoanText END chanDoanDisplay FROM ChanDoan cd LEFT JOIN ICD icd ON icd.id=cd.maICD WHERE cd.maLuotKham=l.id AND cd.isDeleted=0 ORDER BY cd.laChinh DESC,cd.id DESC) diag "
   +"WHERE l.id IN (%s) AND l.maCoSo=? AND l.isDeleted=0";

    @Override
    public Optional<ThongTin> getHoaDonTheoLuotKham(int visitId, int facilityId) {
        try (var phien = nguonKetNoiThanhVien.acquire()) {
            return Optional.ofNullable(docThongTin(phien.connection(), List.of(visitId), facilityId).get(visitId));
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải thông tin viện phí.", ex);
        }
    }

    @Override
    public Optional<List<HoaDonDaTai>> taiNhieuHoaDon(List<Integer> cacMa, int maCoSo,
                                                    Integer maKhoa, Integer maBacSi) {
        return Optional.of(new TaiDanhSachHoaDonJdbc(nguonKetNoiThanhVien).tai(cacMa, maCoSo, maKhoa, maBacSi));
    }

    static Map<Integer, ThongTin> docThongTin(Connection ketNoi, List<Integer> cacMa, int maCoSo)
            throws SQLException {
        if (cacMa.isEmpty()) return Map.of();
        Map<Integer, Map<Integer, String>> cacNguoiThu = new HashMap<>();
        String sqlNguoiThu = "SELECT DISTINCT h.maLuotKham,n.id,n.ho+N' '+n.ten name FROM PhieuThu pt "
                + "JOIN HoaDon h ON h.id=pt.maHoaDon JOIN NhanVien n ON n.id=pt.nguoiThu "
                + "WHERE h.maLuotKham IN (" + dauHoi(cacMa.size()) + ") AND h.maCoSo=? "
                + "AND h.isDeleted=0 AND pt.isDeleted=0";
        try (var lenh = ketNoi.prepareStatement(sqlNguoiThu)) {
            ganMa(lenh, cacMa); lenh.setInt(cacMa.size() + 1, maCoSo);
            try (var dong = lenh.executeQuery()) {
                while (dong.next()) cacNguoiThu.computeIfAbsent(dong.getInt(1), id -> new HashMap<>())
                        .put(dong.getInt(2), dong.getString(3));
            }
        }
        Map<Integer, ThongTin> ketQua = new HashMap<>();
        try (var lenh = ketNoi.prepareStatement(THONG_TIN.formatted(dauHoi(cacMa.size())))) {
            ganMa(lenh, cacMa); lenh.setInt(cacMa.size() + 1, maCoSo);
            try (var dong = lenh.executeQuery()) {
                while (dong.next()) {
                    int maLuot = dong.getInt("maLuotKham");
                    var sinh = dong.getDate("ngaySinh");
                    var vao = dong.getTimestamp("thoiGianTiepNhan");
                    var ra = dong.getTimestamp("thoiGianKetThucKham");
                    var hanBH = dong.getDate("bhytExpiry");
                    ketQua.put(maLuot, new ThongTin(dong.getString("maBenhNhanFormat"),
                            dong.getString("patientName"), sinh == null ? null : sinh.toLocalDate(),
                            dong.getString("gioiTinh"), dong.getString("diaChi"), dong.getString("dienThoai"),
                            dong.getString("tenKhoa"), dong.getString("tenPhong"), dong.getString("doiTuongKham"),
                            dong.getString("trangThai"), vao == null ? null : vao.toLocalDateTime(),
                            ra == null ? null : ra.toLocalDateTime(),
                            Map.copyOf(cacNguoiThu.getOrDefault(maLuot, Map.of())),
                            dong.getString("hinhThucDieuTri"), dong.getString("loaiDangKyKham"),
                            dong.getString("bhytNumber"), hanBH == null ? null : hanBH.toLocalDate(),
                            dong.getString("diagnosis"), dong.getString("facilityName")));
                }
            }
        }
        return ketQua;
    }

    static String dauHoi(int soLuong) { return String.join(",", Collections.nCopies(soLuong, "?")); }

    static void ganMa(PreparedStatement lenh, List<Integer> cacMa) throws SQLException {
        for (int i = 0; i < cacMa.size(); i++) lenh.setInt(i + 1, cacMa.get(i));
    }
}
