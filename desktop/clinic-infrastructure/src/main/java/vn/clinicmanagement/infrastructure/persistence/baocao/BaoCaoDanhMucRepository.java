package vn.clinicmanagement.infrastructure.persistence.baocao;

import vn.clinicmanagement.application.reports.print.BaoCaoMau;

import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;

import java.io.*;
import java.nio.file.*;
import java.sql.*;
import java.util.*;

/**
 * Lưu trữ danh mục mẫu báo cáo:
 * - Trong phiên ứng dụng thật: đồng bộ trực tiếp bảng `dbo.DanhMucBaoCao` trong SQL Server.
 * - Khi truyền `Path` cụ thể (hoặc chạy test headless): lưu/đọc file XML cục bộ.
 */
public final class BaoCaoDanhMucRepository {
    private final Path duongDanThanhVien;
    private final boolean coCsdl;

    public BaoCaoDanhMucRepository(Path path, boolean databaseBacked) {
        this.duongDanThanhVien = path;
        this.coCsdl = databaseBacked;
    }

    public List<BaoCaoMau> getDanhMucBaoCao() throws IOException {
        if (coCsdl) {
            try {
                return loadFromDatabase();
            } catch (SQLException ex) {
                // Fallback sang XML nếu mất kết nối DB tạm thời
            }
        }
        return loadFromXml();
    }

    public void saveDanhMucBaoCao(List<BaoCaoMau> entries) throws IOException {
        if (coCsdl) {
            try {
                saveToDatabase(entries);
                return;
            } catch (SQLException ex) {
                throw new IOException("Không thể lưu danh mục báo cáo xuống CSDL.", ex);
            }
        }
        saveToXml(entries);
    }

    private List<BaoCaoMau> loadFromDatabase() throws SQLException, IOException {
        try (Connection c = SqlConnection.getConnection()) {
            ensureTableAndSeed(c);
            List<BaoCaoMau> cacDong = new ArrayList<>();
            String sql = "SELECT reportKey, danhMuc, nhomBaoCao, tenBaoCao, tenTepTin, maBaoCao, duongDanMau "
                    + "FROM dbo.DanhMucBaoCao WHERE isDeleted = 0 ORDER BY thuTu ASC, id ASC";
            try (PreparedStatement lenhTruyVan = c.prepareStatement(sql);
                 ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    cacDong.add(new BaoCaoMau(
                            ketQuaTruyVan.getString("reportKey"),
                            ketQuaTruyVan.getString("danhMuc"),
                            ketQuaTruyVan.getString("nhomBaoCao"),
                            ketQuaTruyVan.getString("tenBaoCao"),
                            Objects.toString(ketQuaTruyVan.getString("tenTepTin"), ""),
                            Objects.toString(ketQuaTruyVan.getString("maBaoCao"), ""),
                            Objects.toString(ketQuaTruyVan.getString("duongDanMau"), "")
                    ));
                }
            }
            return cacDong;
        }
    }

    private void saveToDatabase(List<BaoCaoMau> entries) throws SQLException, IOException {
        try (Connection c = SqlConnection.getConnection()) {
            ensureTableAndSeed(c);
            c.setAutoCommit(false);
            try {
                List<String> builtinKeys = entries.stream()
                        .map(BaoCaoMau::maDinhDanh)
                        .filter(key -> key.startsWith("builtin-"))
                        .distinct()
                        .toList();
                String retireBuiltins = "UPDATE dbo.DanhMucBaoCao SET isDeleted = 1, updatedAt = SYSDATETIME() "
                        + "WHERE isDeleted = 0 AND reportKey LIKE N'builtin-%'";
                if (!builtinKeys.isEmpty()) {
                    retireBuiltins += " AND reportKey NOT IN ("
                            + String.join(",", Collections.nCopies(builtinKeys.size(), "?")) + ")";
                }
                try (PreparedStatement lenhAnMauCu = c.prepareStatement(retireBuiltins)) {
                    for (int i = 0; i < builtinKeys.size(); i++) lenhAnMauCu.setString(i + 1, builtinKeys.get(i));
                    lenhAnMauCu.executeUpdate();
                }

                String upsertSql = "IF EXISTS (SELECT 1 FROM dbo.DanhMucBaoCao WHERE reportKey = ?) "
                        + "UPDATE dbo.DanhMucBaoCao SET danhMuc = ?, nhomBaoCao = ?, tenBaoCao = ?, "
                        + "tenTepTin = ?, maBaoCao = ?, duongDanMau = ?, thuTu = ?, isDeleted = 0, updatedAt = SYSDATETIME() "
                        + "WHERE reportKey = ? "
                        + "ELSE "
                        + "INSERT INTO dbo.DanhMucBaoCao (reportKey, danhMuc, nhomBaoCao, tenBaoCao, tenTepTin, maBaoCao, duongDanMau, thuTu) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement lenhTruyVan = c.prepareStatement(upsertSql)) {
                    for (int i = 0; i < entries.size(); i++) {
                        BaoCaoMau e = entries.get(i);
                        lenhTruyVan.setString(1, e.maDinhDanh());
                        lenhTruyVan.setString(2, e.phanLoai());
                        lenhTruyVan.setString(3, e.nhom());
                        lenhTruyVan.setString(4, e.ten());
                        lenhTruyVan.setString(5, e.tenTep());
                        lenhTruyVan.setString(6, e.maBaoCao());
                        lenhTruyVan.setString(7, e.duongDanCucBo());
                        lenhTruyVan.setInt(8, i);
                        lenhTruyVan.setString(9, e.maDinhDanh());

                        lenhTruyVan.setString(10, e.maDinhDanh());
                        lenhTruyVan.setString(11, e.phanLoai());
                        lenhTruyVan.setString(12, e.nhom());
                        lenhTruyVan.setString(13, e.ten());
                        lenhTruyVan.setString(14, e.tenTep());
                        lenhTruyVan.setString(15, e.maBaoCao());
                        lenhTruyVan.setString(16, e.duongDanCucBo());
                        lenhTruyVan.setInt(17, i);
                        lenhTruyVan.addBatch();
                    }
                    lenhTruyVan.executeBatch();
                }
                c.commit();
            } catch (SQLException ex) {
                c.rollback();
                throw ex;
            }
        }
    }

    private static void ensureTableAndSeed(Connection c) throws SQLException, IOException {
        try (Statement st = c.createStatement()) {
            st.execute("IF OBJECT_ID('dbo.DanhMucBaoCao', 'U') IS NULL "
                    + "CREATE TABLE dbo.DanhMucBaoCao ("
                    + "id INT IDENTITY(1,1) PRIMARY KEY, "
                    + "reportKey NVARCHAR(120) NOT NULL UNIQUE, "
                    + "danhMuc NVARCHAR(200) NOT NULL, "
                    + "nhomBaoCao NVARCHAR(200) NOT NULL, "
                    + "tenBaoCao NVARCHAR(250) NOT NULL, "
                    + "tenTepTin NVARCHAR(250) NULL, "
                    + "maBaoCao NVARCHAR(80) NULL, "
                    + "duongDanMau NVARCHAR(500) NULL, "
                    + "thuTu INT NOT NULL DEFAULT 0, "
                    + "isDeleted BIT NOT NULL DEFAULT 0, "
                    + "createdAt DATETIME2 NOT NULL DEFAULT SYSDATETIME(), "
                    + "updatedAt DATETIME2 NOT NULL DEFAULT SYSDATETIME()"
                    + ")");
        }
        int soLuong = 0;
        try (Statement st = c.createStatement();
             ResultSet ketQuaTruyVan = st.executeQuery("SELECT COUNT(*) FROM dbo.DanhMucBaoCao WHERE isDeleted = 0")) {
            if (ketQuaTruyVan.next()) soLuong = ketQuaTruyVan.getInt(1);
        }
        if (soLuong == 0) {
            List<BaoCaoMau> duLieuKhoiTao = getDanhMucBaoCaoMacDinh();
            String sqlChen = "INSERT INTO dbo.DanhMucBaoCao (reportKey, danhMuc, nhomBaoCao, tenBaoCao, tenTepTin, maBaoCao, duongDanMau, thuTu) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
            try (PreparedStatement lenhTruyVan = c.prepareStatement(sqlChen)) {
                for (int i = 0; i < duLieuKhoiTao.size(); i++) {
                    BaoCaoMau e = duLieuKhoiTao.get(i);
                    lenhTruyVan.setString(1, e.maDinhDanh());
                    lenhTruyVan.setString(2, e.phanLoai());
                    lenhTruyVan.setString(3, e.nhom());
                    lenhTruyVan.setString(4, e.ten());
                    lenhTruyVan.setString(5, e.tenTep());
                    lenhTruyVan.setString(6, e.maBaoCao());
                    lenhTruyVan.setString(7, e.duongDanCucBo());
                    lenhTruyVan.setInt(8, i);
                    lenhTruyVan.addBatch();
                }
                lenhTruyVan.executeBatch();
            }
        }
    }

    private List<BaoCaoMau> loadFromXml() throws IOException {
        if (!Files.exists(duongDanThanhVien)) return getDanhMucBaoCaoMacDinh();
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(duongDanThanhVien)) {
            p.loadFromXML(in);
        }
        List<BaoCaoMau> ketQua = new ArrayList<>();
        int soLuong;
        try {
            soLuong = Integer.parseInt(p.getProperty("count"));
        } catch (RuntimeException ex) {
            throw new IOException("Danh mục không hợp lệ.", ex);
        }
        if (soLuong < 0 || soLuong > 10000) throw new IOException("Số mục không hợp lệ.");
        for (int i = 0; i < soLuong; i++) {
            String k = i + ".";
            try {
                ketQua.add(new BaoCaoMau(
                        p.getProperty(k + "key"),
                        p.getProperty(k + "category"),
                        p.getProperty(k + "group"),
                        p.getProperty(k + "name"),
                        p.getProperty(k + "file"),
                        p.getProperty(k + "id"),
                        p.getProperty(k + "path")
                ));
            } catch (IllegalArgumentException ex) {
                throw new IOException("Mục báo cáo không hợp lệ.", ex);
            }
        }
        return ketQua;
    }

    private void saveToXml(List<BaoCaoMau> entries) throws IOException {
        Properties p = new Properties();
        p.setProperty("count", String.valueOf(entries.size()));
        for (int i = 0; i < entries.size(); i++) {
            var banGhi = entries.get(i);
            String k = i + ".";
            p.setProperty(k + "key", banGhi.maDinhDanh());
            p.setProperty(k + "category", banGhi.phanLoai());
            p.setProperty(k + "group", banGhi.nhom());
            p.setProperty(k + "name", banGhi.ten());
            p.setProperty(k + "file", banGhi.tenTep());
            p.setProperty(k + "id", banGhi.maBaoCao());
            p.setProperty(k + "path", banGhi.duongDanCucBo());
        }
        Path cha = duongDanThanhVien.toAbsolutePath().getParent();
        Files.createDirectories(cha);
        Path temp = Files.createTempFile(cha, "report-catalog-", ".xml");
        try {
            try (OutputStream dauRa = Files.newOutputStream(temp)) {
                p.storeToXML(dauRa, "Danh mục mẫu báo cáo trên máy này", "UTF-8");
            }
            try {
                Files.move(temp, duongDanThanhVien, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(temp, duongDanThanhVien, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    public static List<BaoCaoMau> getDanhMucBaoCaoMacDinh() throws IOException {
        var luong = BaoCaoDanhMucRepository.class.getResourceAsStream("/reports/catalog.tsv");
        if (luong == null) throw new IOException("Không tìm thấy cấu hình danh mục báo cáo.");
        List<BaoCaoMau> cacBanGhi = new ArrayList<>();
        try (var boDoc = new BufferedReader(new InputStreamReader(luong, java.nio.charset.StandardCharsets.UTF_8))) {
            String dongChiTiet;
            int chiSo = 0;
            while ((dongChiTiet = boDoc.readLine()) != null) {
                if (dongChiTiet.isBlank() || dongChiTiet.startsWith("#")) continue;
                String[] c = dongChiTiet.split("\t", -1);
                if (c.length != 5) throw new IOException("Cấu hình danh mục báo cáo không hợp lệ.");
                cacBanGhi.add(new BaoCaoMau(
                        "builtin-" + (chiSo++),
                        c[0],
                        c[1],
                        c[2].equals("SO_001_SoKhamBenh.xls") ? "Sổ khám bệnh1" : c[1],
                        c[2],
                        c[3],
                        c[4]
                ));
            }
        }
        return cacBanGhi;
    }
}
