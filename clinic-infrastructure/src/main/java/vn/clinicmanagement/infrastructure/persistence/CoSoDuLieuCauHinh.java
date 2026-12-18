package vn.clinicmanagement.infrastructure.persistence;

import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.function.Supplier;

final class CoSoDuLieuCauHinh {
    private final Supplier<Properties> cacThuocTinhNguon;
    private final Supplier<Map<String, String>> moiTruongNguon;
    private ResolvedConfiguration daTaiCauHinh;
    private boolean daTaiThanhVien;
    private String chuoiKetNoiTuMa = "";

    CoSoDuLieuCauHinh(
            Supplier<Properties> propertiesSource,
            Supplier<Map<String, String>> environmentSource) {
        this.cacThuocTinhNguon = Objects.requireNonNull(propertiesSource);
        this.moiTruongNguon = Objects.requireNonNull(environmentSource);
    }

    static ResolvedConfiguration resolve(Properties properties, Map<String, String> environment) {
        Objects.requireNonNull(properties);
        Objects.requireNonNull(environment);

        String moiTruongKetNoiChuoi = environment.get("DB_CONNECTION_STRING");
        String url = override(properties.getProperty("db.url"), environment.get("DB_URL"));
        String tenNguoiDung = override(properties.getProperty("db.username"), environment.get("DB_USERNAME"));
        String matKhau = override(properties.getProperty("db.password"), environment.get("DB_PASSWORD"));
        String trinhDieuKhien = override(properties.getProperty("db.driver"), environment.get("DB_DRIVER"));

        if ((url == null || url.isBlank()) && (moiTruongKetNoiChuoi == null || moiTruongKetNoiChuoi.isBlank())) {
            url = "jdbc:sqlserver://localhost:1433;databaseName=clinicDb;encrypt=true;trustServerCertificate=true";
            tenNguoiDung = "sa";
            matKhau = "Password123!";
            trinhDieuKhien = "com.microsoft.sqlserver.jdbc.SQLServerDriver";
        }

        return new ResolvedConfiguration(
                url,
                tenNguoiDung,
                matKhau,
                trinhDieuKhien,
                nonblank(moiTruongKetNoiChuoi)
                        ? moiTruongKetNoiChuoi
                        : "");
    }

    synchronized ResolvedConfiguration getConfiguration() {
        if (!chuoiKetNoiTuMa.isEmpty()) {
            if (daTaiThanhVien) {
                return withConnectionString(daTaiCauHinh, chuoiKetNoiTuMa);
            }
            return new ResolvedConfiguration(null, null, null, null, chuoiKetNoiTuMa);
        }

        loadIfNeeded();
        return daTaiCauHinh;
    }

    synchronized void setConnectionString(String connectionString) {
        chuoiKetNoiTuMa = connectionString == null ? "" : connectionString.trim();
    }

    synchronized void configure(String url, String username, String password) {
        loadIfNeeded();
        daTaiCauHinh = new ResolvedConfiguration(
                url,
                username,
                password,
                daTaiCauHinh.driver(),
                daTaiCauHinh.connectionString());
    }

    private void loadIfNeeded() {
        if (!daTaiThanhVien) {
            daTaiCauHinh = resolve(cacThuocTinhNguon.get(), moiTruongNguon.get());
            daTaiThanhVien = true;
        }
    }

    private static ResolvedConfiguration withConnectionString(
            ResolvedConfiguration configuration, String connectionString) {
        return new ResolvedConfiguration(
                configuration.url(),
                configuration.username(),
                configuration.password(),
                configuration.driver(),
                connectionString);
    }

    private static String override(String propertyValue, String environmentValue) {
        return nonblank(environmentValue) ? environmentValue.trim() : propertyValue;
    }

    private static boolean nonblank(String value) {
        return value != null && !value.isBlank();
    }

    record ResolvedConfiguration(
            String url,
            String username,
            String password,
            String driver,
            String connectionString) {
        @Override
        public String toString() {
            return "ResolvedConfiguration[hasUrl=" + (url != null && !url.isEmpty())
                    + ", hasUsername=" + (username != null && !username.isEmpty())
                    + ", hasPassword=" + (password != null && !password.isEmpty())
                    + ", hasDriver=" + (driver != null && !driver.isEmpty())
                    + ", hasConnectionString=" + (connectionString != null && !connectionString.isEmpty()) + "]";
        }

        ConnectionTarget connectionTarget() {
            if (connectionString != null && !connectionString.isEmpty()) {
                return new ConnectionTarget(ConnectionMode.FULL_CONNECTION_STRING, connectionString, null, null);
            }
            if (url != null && !url.isEmpty()) {
                if (username != null && !username.isEmpty()) {
                    return new ConnectionTarget(ConnectionMode.URL_WITH_CREDENTIALS, url, username, password);
                }
                return new ConnectionTarget(ConnectionMode.URL_ONLY, url, null, null);
            }
            return new ConnectionTarget(ConnectionMode.UNCONFIGURED, null, null, null);
        }
    }

    record ConnectionTarget(ConnectionMode mode, String value, String username, String password) {
        @Override
        public String toString() {
            return "ConnectionTarget[mode=" + mode
                    + ", hasValue=" + (value != null && !value.isEmpty())
                    + ", hasUsername=" + (username != null && !username.isEmpty())
                    + ", hasPassword=" + (password != null && !password.isEmpty()) + "]";
        }
    }

    enum ConnectionMode {
        FULL_CONNECTION_STRING,
        URL_WITH_CREDENTIALS,
        URL_ONLY,
        UNCONFIGURED
    }
}
