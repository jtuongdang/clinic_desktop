package vn.clinicmanagement.infrastructure.persistence.ketnoi;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/**
 * ============================================================================
 * TRÌNH QUẢN LÝ KẾT NỐI CƠ SỞ DỮ LIỆU (DATABASE CONNECTION MANAGER)
 * ============================================================================
 * 
 * Hướng dẫn sử dụng:
 * 1. Cấu hình qua DB_CONNECTION_STRING hoặc DB_URL/DB_USERNAME/DB_PASSWORD.
 * 2. Hoặc tạo db.properties từ file db.properties.example (không commit mật khẩu).
 * 3. Hỗ trợ SQL Server, PostgreSQL, MySQL...
 * 4. Chạy trực tiếp hàm main() trong file này để kiểm tra kết nối ngay lập tức!
 */
public class SqlConnection {
    private static String TUY_CHINH_KET_NOI_CHUOI = "";
    private static volatile HikariDataSource desktopPool;
    private static final CoSoDuLieuCauHinh CAU_HINH =
            new CoSoDuLieuCauHinh(SqlConnection::loadProperties, SqlConnection::loadEnvironment);

    private SqlConnection() {}

    private static Properties loadProperties() {
        Properties cacThuocTinh = new Properties();
        try (InputStream dauVao = SqlConnection.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (dauVao != null) {
                try {
                    cacThuocTinh.load(dauVao);
                } catch (Exception ignored) {
                    cacThuocTinh.clear();
                }
            }
        } catch (Exception ignored) {}
        if (cacThuocTinh.isEmpty()) {
            java.nio.file.Path[] cacUngVien = new java.nio.file.Path[]{
                    java.nio.file.Paths.get("db.properties"),
                    java.nio.file.Paths.get(System.getProperty("user.dir", "."), "db.properties"),
                    java.nio.file.Paths.get(System.getProperty("user.dir", "."), "..", "db.properties"),
                    java.nio.file.Paths.get("clinic-infrastructure/src/main/resources/db.properties"),
                    java.nio.file.Paths.get("../clinic-infrastructure/src/main/resources/db.properties"),
                    java.nio.file.Paths.get("desktop/db.properties")
            };
            for (java.nio.file.Path duongDan : cacUngVien) {
                if (java.nio.file.Files.exists(duongDan)) {
                    try (InputStream tepDauVao = java.nio.file.Files.newInputStream(duongDan)) {
                        cacThuocTinh.load(tepDauVao);
                        if (!cacThuocTinh.isEmpty()) {
                            break;
                        }
                    } catch (Exception ignored) {
                        cacThuocTinh.clear();
                    }
                }
            }
        }
        return cacThuocTinh;
    }

    private static Map<String, String> loadEnvironment() {
        Map<String, String> moiTruong = new HashMap<>();
        for (String khoa : new String[]{
                "DB_URL", "DB_USERNAME", "DB_PASSWORD", "DB_DRIVER", "DB_CONNECTION_STRING"}) {
            String giaTri = System.getenv(khoa);
            if (giaTri != null) {
                moiTruong.put(khoa, giaTri);
            }
        }
        return moiTruong;
    }

    /**
     * Gán chuỗi kết nối động qua mã nguồn
     * @param connectionString Chuỗi JDBC URL đầy đủ (đã bao gồm user & password)
     */
    public static synchronized void setConnectionString(String connectionString) {
        TUY_CHINH_KET_NOI_CHUOI = connectionString != null ? connectionString.trim() : "";
        CAU_HINH.setConnectionString(TUY_CHINH_KET_NOI_CHUOI);
        closeDesktopPool();
    }

    /**
     * Gán thông tin kết nối tách rời
     */
    public static synchronized void configure(String url, String username, String password) {
        TUY_CHINH_KET_NOI_CHUOI = "";
        CAU_HINH.configure(url, username, password);
        closeDesktopPool();
    }

    /** Chỉ khởi động sau khi desktop đã chạy xong migration. */
    public static synchronized void enableDesktopPool() {
        if (desktopPool != null) return;
        var target = CAU_HINH.getConfiguration().connectionTarget();
        if (target.mode() == CoSoDuLieuCauHinh.ConnectionMode.UNCONFIGURED) return;
        autoRegisterDriver(target.value());
        var config = new HikariConfig();
        config.setPoolName("clinic-desktop");
        config.setJdbcUrl(target.value());
        if (target.mode() == CoSoDuLieuCauHinh.ConnectionMode.URL_WITH_CREDENTIALS) {
            config.setUsername(target.username());
            config.setPassword(target.password());
        }
        config.setMinimumIdle(1);
        config.setMaximumPoolSize(12);
        config.setInitializationFailTimeout(-1);
        desktopPool = new HikariDataSource(config);
    }

    public static synchronized void closeDesktopPool() {
        var pool = desktopPool;
        desktopPool = null;
        if (pool != null) pool.close();
    }

    /**
     * Lấy đối tượng Connection đang mở tới cơ sở dữ liệu
     * @return Connection
     * @throws SQLException nếu kết nối thất bại
     */
    public static Connection getConnection() throws SQLException {
        var pool = desktopPool;
        if (pool != null) return pool.getConnection();
        CoSoDuLieuCauHinh.ConnectionTarget dich =
                CAU_HINH.getConfiguration().connectionTarget();
        if (dich.mode() == CoSoDuLieuCauHinh.ConnectionMode.UNCONFIGURED) {
            throw new SQLException("Chưa cấu hình CSDL. Hãy đặt DB_CONNECTION_STRING hoặc DB_URL/DB_USERNAME/DB_PASSWORD, hoặc tạo db.properties từ file mẫu.");
        }

        autoRegisterDriver(dich.value());
        return openConnection(dich, new DriverManagerConnectionFactory());
    }

    static Connection openConnection(
            CoSoDuLieuCauHinh.ConnectionTarget target,
            ConnectionFactory connectionFactory) throws SQLException {
        return switch (target.mode()) {
            case FULL_CONNECTION_STRING, URL_ONLY -> connectionFactory.getConnection(target.value());
            case URL_WITH_CREDENTIALS ->
                    connectionFactory.getConnection(target.value(), target.username(), target.password());
            case UNCONFIGURED -> throw new SQLException(
                    "Chưa cấu hình CSDL. Hãy đặt DB_CONNECTION_STRING hoặc DB_URL/DB_USERNAME/DB_PASSWORD, hoặc tạo db.properties từ file mẫu.");
        };
    }

    private static final class DriverManagerConnectionFactory implements ConnectionFactory {
        @Override
        public Connection getConnection(String connectionString) throws SQLException {
            return DriverManager.getConnection(connectionString);
        }

        @Override
        public Connection getConnection(String url, String username, String password) throws SQLException {
            return DriverManager.getConnection(url, username, password);
        }
    }

    /**
     * Tự động đăng ký Driver JDBC tương ứng với loại cơ sở dữ liệu
     */
    private static void autoRegisterDriver(String url) {
        try {
            if (url.startsWith("jdbc:sqlserver:")) {
                Class.forName("com.microsoft.sqlserver.jdbc.SQLServerDriver");
            } else if (url.startsWith("jdbc:postgresql:")) {
                Class.forName("org.postgresql.Driver");
            } else if (url.startsWith("jdbc:mysql:")) {
                Class.forName("com.mysql.cj.jdbc.Driver");
            } else if (url.startsWith("jdbc:oracle:")) {
                Class.forName("oracle.jdbc.OracleDriver");
            }
        } catch (ClassNotFoundException ignored) {
            // Driver sẽ tự nạp qua cơ chế ServiceLoader của JDBC 4.0+
        }
    }

    /**
     * Kiểm tra trạng thái kết nối tới cơ sở dữ liệu
     * @return true nếu kết nối thành công, false nếu lỗi
     */
    public static boolean testConnection() {
        return testConnection(SqlConnection::getConnection);
    }

    static boolean testConnection(ConnectionSupplier connectionSupplier) {
        System.out.println("--------------------------------------------------");
        System.out.println("Đang kiểm tra kết nối tới cơ sở dữ liệu...");
        try (Connection ketNoi = connectionSupplier.get()) {
            if (ketNoi != null && !ketNoi.isClosed()) {
                System.out.println(" KẾT NỐI THÀNH CÔNG!");
                System.out.println("--------------------------------------------------");
                return true;
            }
        } catch (SQLException exception) {
            printConnectionFailure();
            return false;
        }
        printConnectionFailure();
        return false;
    }

    private static void printConnectionFailure() {
        System.err.println(" KẾT NỐI THẤT BẠI!");
        System.out.println("--------------------------------------------------");
    }

    @FunctionalInterface
    interface ConnectionSupplier {
        Connection get() throws SQLException;
    }

    interface ConnectionFactory {
        Connection getConnection(String connectionString) throws SQLException;

        Connection getConnection(String url, String username, String password) throws SQLException;
    }

    /**
     * Hàm main hỗ trợ bạn chạy kiểm tra nhanh kết nối độc lập
     */
    public static void main(String[] args) {
        testConnection();
    }
}
