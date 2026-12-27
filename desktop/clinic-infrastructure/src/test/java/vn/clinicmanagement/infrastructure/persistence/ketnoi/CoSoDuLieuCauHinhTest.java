package vn.clinicmanagement.infrastructure.persistence.ketnoi;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CoSoDuLieuCauHinhTest {
    @Test
    void resolveUsesPropertiesAsUntrimmedBaseValues() {
        Properties cacThuocTinh = properties(
                " jdbc:synthetic:base ", " base-user ", " base-password ", " base-driver ");

        CoSoDuLieuCauHinh.ResolvedConfiguration daXacDinh =
                CoSoDuLieuCauHinh.resolve(cacThuocTinh, Map.of());

        assertEquals(" jdbc:synthetic:base ", daXacDinh.url());
        assertEquals(" base-user ", daXacDinh.username());
        assertEquals(" base-password ", daXacDinh.password());
        assertEquals(" base-driver ", daXacDinh.driver());
    }

    @Test
    void eachSplitEnvironmentValueOverridesOnlyItsMatchingProperty() {
        Properties cacThuocTinh = properties("base-url", "base-user", "base-password", "base-driver");
        Map<String, String> cacGiaTri = Map.of(
                "DB_URL", "  env-url  ",
                "DB_USERNAME", "  env-user  ",
                "DB_PASSWORD", "  env-password  ",
                "DB_DRIVER", "  env-driver  ");

        CoSoDuLieuCauHinh.ResolvedConfiguration daXacDinh =
                CoSoDuLieuCauHinh.resolve(cacThuocTinh, cacGiaTri);

        assertEquals("env-url", daXacDinh.url());
        assertEquals("env-user", daXacDinh.username());
        assertEquals("env-password", daXacDinh.password());
        assertEquals("env-driver", daXacDinh.driver());
    }

    @Test
    void blankEnvironmentValuesKeepPropertiesAndNonblankValuesAreTrimmed() {
        Properties cacThuocTinh = properties(" property-url ", "property-user", "property-password", "property-driver");
        Map<String, String> cacGiaTri = Map.of(
                "DB_URL", " \t ",
                "DB_USERNAME", "\n",
                "DB_PASSWORD", "  override-password \t",
                "DB_DRIVER", "");

        CoSoDuLieuCauHinh.ResolvedConfiguration daXacDinh =
                CoSoDuLieuCauHinh.resolve(cacThuocTinh, cacGiaTri);

        assertEquals(" property-url ", daXacDinh.url());
        assertEquals("property-user", daXacDinh.username());
        assertEquals("override-password", daXacDinh.password());
        assertEquals("property-driver", daXacDinh.driver());
    }

    @Test
    void nonblankFullConnectionStringIsPreservedAndPrecedesSplitValues() {
        CoSoDuLieuCauHinh.ResolvedConfiguration daXacDinh = CoSoDuLieuCauHinh.resolve(
                properties("split-url", "split-user", "split-password", "driver"),
                Map.of("DB_CONNECTION_STRING", "  jdbc:synthetic:full;option=value  "));

        assertEquals("  jdbc:synthetic:full;option=value  ", daXacDinh.connectionString());
        assertEquals(
                CoSoDuLieuCauHinh.ConnectionMode.FULL_CONNECTION_STRING,
                daXacDinh.connectionTarget().mode());
        assertEquals("  jdbc:synthetic:full;option=value  ", daXacDinh.connectionTarget().value());
    }

    @Test
    void blankFullConnectionStringDoesNotOverrideProperties() {
        CoSoDuLieuCauHinh.ResolvedConfiguration daXacDinh = CoSoDuLieuCauHinh.resolve(
                properties("split-url", "split-user", "split-password", "driver"),
                Map.of("DB_CONNECTION_STRING", " \t "));

        assertEquals("", daXacDinh.connectionString());
        assertEquals(CoSoDuLieuCauHinh.ConnectionMode.URL_WITH_CREDENTIALS,
                daXacDinh.connectionTarget().mode());
    }

    @Test
    void configurationAndConnectionTargetStringRepresentationsRedactAllValues() {
        CoSoDuLieuCauHinh.ResolvedConfiguration daXacDinh = CoSoDuLieuCauHinh.resolve(
                properties("jdbc:synthetic:url-marker", "synthetic-user-marker",
                        "synthetic-password-marker", "synthetic-driver-marker"),
                Map.of("DB_CONNECTION_STRING", "jdbc:synthetic:connection-marker;password=synthetic-secret-marker"));

        String vanBanCauHinh = daXacDinh.toString();
        String vanBanDich = daXacDinh.connectionTarget().toString();
        for (String dauDanhDau : new String[]{
                "url-marker", "user-marker", "password-marker", "driver-marker",
                "connection-marker", "secret-marker"}) {
            org.junit.jupiter.api.Assertions.assertFalse(vanBanCauHinh.contains(dauDanhDau));
            org.junit.jupiter.api.Assertions.assertFalse(vanBanDich.contains(dauDanhDau));
        }
    }

    @Test
    void programmaticStringSetBeforeConfigureSurvivesLoadingAndConfigure() {
        CoSoDuLieuCauHinh cauHinh = configuration(
                properties("property-url", "property-user", "property-password", "driver"),
                Map.of("DB_CONNECTION_STRING", "environment-full"));

        cauHinh.setConnectionString("  programmatic-full  ");
        assertEquals("programmatic-full", cauHinh.getConfiguration().connectionString());

        cauHinh.configure("configured-url", "configured-user", "configured-password");

        CoSoDuLieuCauHinh.ResolvedConfiguration daXacDinh = cauHinh.getConfiguration();
        assertEquals("programmatic-full", daXacDinh.connectionString());
        assertEquals("configured-url", daXacDinh.url());
        assertEquals("configured-user", daXacDinh.username());
        assertEquals("configured-password", daXacDinh.password());
    }

    @Test
    void programmaticStringSetAfterConfigureOverridesEnvironmentAndCanBeCleared() {
        CoSoDuLieuCauHinh cauHinh = configuration(
                properties("property-url", "property-user", "property-password", "driver"),
                Map.of("DB_CONNECTION_STRING", "environment-full"));

        cauHinh.configure("configured-url", "configured-user", "configured-password");
        cauHinh.setConnectionString("  programmatic-full  ");
        assertEquals("programmatic-full", cauHinh.getConfiguration().connectionString());

        cauHinh.setConnectionString(null);
        assertEquals("environment-full", cauHinh.getConfiguration().connectionString());
        assertEquals("configured-url", cauHinh.getConfiguration().url());
    }

    @Test
    void configureDoesNotClearProgrammaticStringAndEmptySetterRestoresEnvironmentString() {
        CoSoDuLieuCauHinh cauHinh = configuration(
                properties("property-url", "property-user", "property-password", "driver"),
                Map.of("DB_CONNECTION_STRING", "environment-full"));

        cauHinh.setConnectionString("programmatic-full");
        cauHinh.configure("configured-url", "configured-user", "configured-password");
        assertEquals("programmatic-full", cauHinh.getConfiguration().connectionString());

        cauHinh.setConnectionString("  ");
        assertEquals("environment-full", cauHinh.getConfiguration().connectionString());
    }

    @Test
    void sourcesLoadLazilyOnceAndProgrammaticStringCanBeUsedBeforeLoading() {
        AtomicInteger cacThuocTinhCacLanGoi = new AtomicInteger();
        AtomicInteger moiTruongCacLanGoi = new AtomicInteger();
        CoSoDuLieuCauHinh cauHinh = new CoSoDuLieuCauHinh(
                () -> {
                    cacThuocTinhCacLanGoi.incrementAndGet();
                    return properties("property-url", "property-user", "property-password", "driver");
                },
                () -> {
                    moiTruongCacLanGoi.incrementAndGet();
                    return Map.of("DB_URL", "environment-url");
                });

        cauHinh.setConnectionString("programmatic-full");
        assertEquals("programmatic-full", cauHinh.getConfiguration().connectionString());
        assertEquals(0, cacThuocTinhCacLanGoi.get());
        assertEquals(0, moiTruongCacLanGoi.get());

        cauHinh.setConnectionString("");
        assertEquals("environment-url", cauHinh.getConfiguration().url());
        cauHinh.configure("configured-url", "configured-user", "configured-password");
        cauHinh.getConfiguration();

        assertEquals(1, cacThuocTinhCacLanGoi.get());
        assertEquals(1, moiTruongCacLanGoi.get());
    }

    private static CoSoDuLieuCauHinh configuration(Properties properties, Map<String, String> environment) {
        return new CoSoDuLieuCauHinh(() -> properties, () -> environment);
    }

    private static Properties properties(String url, String username, String password, String driver) {
        Properties cacThuocTinh = new Properties();
        cacThuocTinh.setProperty("db.url", url);
        cacThuocTinh.setProperty("db.username", username);
        cacThuocTinh.setProperty("db.password", password);
        cacThuocTinh.setProperty("db.driver", driver);
        return cacThuocTinh;
    }
}
