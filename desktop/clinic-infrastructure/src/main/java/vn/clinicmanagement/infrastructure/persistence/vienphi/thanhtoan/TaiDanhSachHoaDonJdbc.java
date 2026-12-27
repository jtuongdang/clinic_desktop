package vn.clinicmanagement.infrastructure.persistence.vienphi.thanhtoan;

import vn.clinicmanagement.application.billing.dto.AnhXaHoaDonDTO;
import vn.clinicmanagement.application.billing.interfaces.IThongTinVienPhiTheoLuotKhamRepository.HoaDonDaTai;
import vn.clinicmanagement.domain.billing.*;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.vienphi.hoadon.map.HoaDonMap;
import vn.clinicmanagement.infrastructure.persistence.vienphi.hoadon.map.SoThuHoanCongNoMap;

import java.sql.*;
import java.util.*;

import static vn.clinicmanagement.infrastructure.persistence.vienphi.thanhtoan.ThongTinVienPhiTheoLuotKhamRepository.*;

/** Doc du hoa don, phieu thu, hoan tra va thong tin luot bang mot ket noi moi nhom. */
final class TaiDanhSachHoaDonJdbc {
    private final JdbcConnectionProvider nguonKetNoi;

    TaiDanhSachHoaDonJdbc(JdbcConnectionProvider nguonKetNoi) { this.nguonKetNoi = nguonKetNoi; }

    List<HoaDonDaTai> tai(List<Integer> cacMaLuot, int maCoSo, Integer maKhoa, Integer maBacSi) {
        if (cacMaLuot == null || cacMaLuot.size() > 100
                || cacMaLuot.stream().anyMatch(id -> id == null || id <= 0) || maCoSo <= 0) {
            throw new IllegalArgumentException("Danh sách lượt khám không hợp lệ.");
        }
        if (cacMaLuot.isEmpty()) return List.of();
        List<Integer> cacMa = cacMaLuot.stream().distinct().toList();
        String sql = "WITH moiNhat AS (SELECT h.*, ROW_NUMBER() OVER "
                + "(PARTITION BY h.maLuotKham ORDER BY h.id DESC) thuTu FROM HoaDon h "
                + "JOIN LuotKham l ON l.id=h.maLuotKham AND l.maCoSo=h.maCoSo AND l.isDeleted=0 "
                + "WHERE h.isDeleted=0 AND h.maCoSo=? AND h.maLuotKham IN (" + dauHoi(cacMa.size()) + ")"
                + (maKhoa != null ? " AND l.maKhoa=?" : "")
                + (maBacSi != null ? " AND l.maBacSi=?" : "")
                + ") SELECT * FROM moiNhat WHERE thuTu=1";
        try (var phien = nguonKetNoi.acquire()) {
            Connection ketNoi = phien.connection();
            Map<Integer, HoaDon> cacHoaDon = new HashMap<>();
            Map<Integer, HoaDon> theoLuot = new HashMap<>();
            try (var lenh = ketNoi.prepareStatement(sql)) {
                int viTri = 1;
                lenh.setInt(viTri++, maCoSo);
                for (int id : cacMa) lenh.setInt(viTri++, id);
                if (maKhoa != null) lenh.setInt(viTri++, maKhoa);
                if (maBacSi != null) lenh.setInt(viTri, maBacSi);
                try (var dong = lenh.executeQuery()) {
                    while (dong.next()) {
                        var hoaDon = HoaDonMap.readDongHoaDon(dong);
                        hoaDon.setChiTietHoaDons(new ArrayList<>());
                        cacHoaDon.put(hoaDon.getId(), hoaDon);
                        theoLuot.put(hoaDon.getMaLuotKham(), hoaDon);
                    }
                }
            }
            if (cacHoaDon.isEmpty()) return List.of();
            List<Integer> cacMaHoaDon = new ArrayList<>(cacHoaDon.keySet());
            // Moi bang chi doc mot lan, khong mo ket noi rieng cho tung hoa don.
            doc(ketNoi, "SELECT * FROM ChiTietHoaDon WHERE isDeleted=0 AND maHoaDon IN (%s) ORDER BY id",
                    cacMaHoaDon, dong -> {
                        var chiTiet = HoaDonMap.readDongChiTietHoaDon(dong);
                        var hoaDon = cacHoaDon.get(chiTiet.getMaHoaDon());
                        chiTiet.setHoaDon(hoaDon);
                        hoaDon.getChiTietHoaDons().add(chiTiet);
                    });
            Map<Integer, List<PhieuThu>> cacPhieuThu = new HashMap<>();
            doc(ketNoi, "SELECT * FROM PhieuThu WHERE isDeleted=0 AND maHoaDon IN (%s) ORDER BY ngayThu,id",
                    cacMaHoaDon, dong -> {
                        var phieu = SoThuHoanCongNoMap.readDongPhieuThu(dong);
                        cacPhieuThu.computeIfAbsent(phieu.getMaHoaDon(), id -> new ArrayList<>()).add(phieu);
                    });
            Map<Integer, List<PhieuHoanTra>> cacPhieuHoan = new HashMap<>();
            doc(ketNoi, "SELECT * FROM PhieuHoanTra WHERE isDeleted=0 AND maHoaDon IN (%s) ORDER BY ngayHoan,id",
                    cacMaHoaDon, dong -> {
                        var phieu = SoThuHoanCongNoMap.readDongPhieuHoanTra(dong);
                        cacPhieuHoan.computeIfAbsent(phieu.getMaHoaDon(), id -> new ArrayList<>()).add(phieu);
                    });
            var thongTin = docThongTin(ketNoi, cacMa.stream().filter(theoLuot::containsKey).toList(), maCoSo);
            return cacMa.stream().filter(theoLuot::containsKey).map(id -> {
                var hoaDon = theoLuot.get(id);
                return new HoaDonDaTai(AnhXaHoaDonDTO.chuyen(hoaDon,
                        cacPhieuThu.getOrDefault(hoaDon.getId(), List.of()),
                        cacPhieuHoan.getOrDefault(hoaDon.getId(), List.of())), thongTin.get(id));
            }).toList();
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải danh sách hóa đơn.", ex);
        }
    }

    private static void doc(Connection ketNoi, String sql, List<Integer> cacMa, DocDong docDong)
            throws SQLException {
        try (var lenh = ketNoi.prepareStatement(sql.formatted(dauHoi(cacMa.size())))) {
            ganMa(lenh, cacMa);
            try (var dong = lenh.executeQuery()) { while (dong.next()) docDong.doc(dong); }
        }
    }

    @FunctionalInterface
    private interface DocDong { void doc(ResultSet dong) throws SQLException; }
}
