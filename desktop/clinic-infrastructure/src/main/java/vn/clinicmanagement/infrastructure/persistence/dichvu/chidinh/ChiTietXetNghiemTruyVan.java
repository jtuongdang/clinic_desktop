package vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh;

import vn.clinicmanagement.application.cls.interfaces.IChiTietXetNghiemRepository.ChiTiet;
import vn.clinicmanagement.application.cls.interfaces.IKiemTraPhamViGhiCanLamSang.PhamViXemDanhSach;
import vn.clinicmanagement.domain.service.*;
import vn.clinicmanagement.infrastructure.persistence.dichvu.DichVuCauHinhRepository;
import vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.map.KetQuaXetNghiemMap;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import java.sql.*;
import java.util.*;

/** Hai truy van tren cung ket noi cho toan bo chi dinh cua mot phieu. */
final class ChiTietXetNghiemTruyVan {
    private final JdbcConnectionProvider ketNoi;
    ChiTietXetNghiemTruyVan(JdbcConnectionProvider ketNoi) { this.ketNoi = ketNoi; }

    Map<Integer, ChiTiet> doc(List<Integer> cacMa, PhamViXemDanhSach phamVi) {
        Objects.requireNonNull(phamVi);
        if (cacMa == null || cacMa.size() > 100 || cacMa.stream().anyMatch(id -> id == null || id <= 0))
            throw new IllegalArgumentException("Danh sách chỉ định không hợp lệ.");
        if (cacMa.isEmpty()) return Map.of();
        var cacMaDoc = cacMa.stream().distinct().toList();
        String sql = "SELECT o.id,c.giaTriXml FROM dbo.ChiDinhDichVu o "
                + "JOIN dbo.LuotKham v ON v.id=o.maLuotKham AND v.isDeleted=0 "
                + "LEFT JOIN dbo.PhongKham p ON p.id=o.maPhongThucHien "
                + "LEFT JOIN dbo.Khoa k ON k.id=p.maKhoa "
                + "LEFT JOIN dbo.DichVuCauHinh c ON c.maDichVu=o.maDichVu "
                + "WHERE o.isDeleted=0 AND v.maCoSo=? AND o.id IN (" + dauHoi(cacMaDoc.size()) + ")"
                + (phamVi.toanCoSo() ? " AND (o.maPhongThucHien IS NULL OR (k.maCoSo=v.maCoSo AND p.isDeleted=0 AND k.isDeleted=0))"
                : phamVi.maBacSi() != null ? " AND v.maBacSi=?" : " AND COALESCE(p.maKhoa,v.maKhoa)=? "
                + "AND (o.maPhongThucHien IS NULL OR (k.maCoSo=v.maCoSo AND p.isDeleted=0 AND k.isDeleted=0))");
        try (var phien = ketNoi.acquire()) {
            var connection = phien.connection();
            Map<Integer, ThietLapThucHienDichVu> cauHinh = new LinkedHashMap<>();
            Map<Integer, List<ChiTietKetQuaXetNghiem>> chiSo = new HashMap<>();
            try (var lenh = connection.prepareStatement(sql)) {
                int i = 1; lenh.setInt(i++, phamVi.maCoSo());
                for (int id : cacMaDoc) lenh.setInt(i++, id);
                if (!phamVi.toanCoSo()) lenh.setInt(i, phamVi.maBacSi() != null ? phamVi.maBacSi() : phamVi.maKhoa());
                try (var dong = lenh.executeQuery()) {
                    while (dong.next()) cauHinh.put(dong.getInt("id"), docCauHinh(dong.getString("giaTriXml")));
                }
            }
            if (cauHinh.isEmpty()) return Map.of();
            var duocPhep = new ArrayList<>(cauHinh.keySet());
            String sqlKetQua = "SELECT id,maChiDinhDichVu,tenChiSo,giaTri,donViDo,khoangThamChieu,danhGia,"
                    + "version,createdAt,createdBy,updatedAt,updatedBy FROM dbo.ChiTietKetQuaXetNghiem "
                    + "WHERE isDeleted=0 AND maChiDinhDichVu IN (" + dauHoi(duocPhep.size()) + ") ORDER BY maChiDinhDichVu,id";
            try (var lenh = connection.prepareStatement(sqlKetQua)) {
                for (int i = 0; i < duocPhep.size(); i++) lenh.setInt(i + 1, duocPhep.get(i));
                try (var dong = lenh.executeQuery()) {
                    while (dong.next()) {
                        var giaTri = KetQuaXetNghiemMap.readDongKetQuaXetNghiem(dong);
                        chiSo.computeIfAbsent(giaTri.getMaChiDinhDichVu(), id -> new ArrayList<>()).add(giaTri);
                    }
                }
            }
            Map<Integer, ChiTiet> ketQua = new LinkedHashMap<>();
            for (int id : cacMaDoc) if (cauHinh.containsKey(id))
                ketQua.put(id, new ChiTiet(chiSo.getOrDefault(id, List.of()), cauHinh.get(id)));
            return Collections.unmodifiableMap(ketQua);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được chi tiết và cấu hình xét nghiệm.", ex);
        }
    }

    static ThietLapThucHienDichVu docCauHinh(String xml) {
        if (xml == null) return ThietLapThucHienDichVu.MAC_DINH;
        var c = DichVuCauHinhRepository.decode(xml);
        return new ThietLapThucHienDichVu(Boolean.parseBoolean(c.get("blockCancellation")),
                Boolean.parseBoolean(c.get("noSeparateResult")), c.get("labUnit"), c.get("labNormalText"),
                c.get("clsReportInstructions"), c.get("clsResultFormat"), c.get("clsConclusionTemplate"));
    }
    private static String dauHoi(int n) { return String.join(",", Collections.nCopies(n, "?")); }
}
