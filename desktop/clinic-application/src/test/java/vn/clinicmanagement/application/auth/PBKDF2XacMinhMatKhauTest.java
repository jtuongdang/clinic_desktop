package vn.clinicmanagement.application.auth;

import vn.clinicmanagement.application.auth.security.PBKDF2XacMinhMatKhau;

import org.junit.jupiter.api.Test;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PBKDF2XacMinhMatKhauTest {
    private static final char[] TONG_HOP_THONG_TIN_XAC_THUC = "synthetic-test-only-credential-alpha".toCharArray();
    private static final byte[] TONG_HOP_MUOI_BAM16_B = "synthetic-salt16".getBytes(StandardCharsets.UTF_8);
    private static final int SO_LAN_LAP_HOP_LE_TOI_THIEU = 100_000;

    private final PBKDF2XacMinhMatKhau boBamThanhVien = new PBKDF2XacMinhMatKhau();

    @Test
    void verifiesDeterministicSyntheticTestVectorAndRejectsWrongOrTamperedCredentials() {
        String daMaHoaVecTo = encodeSyntheticVector(TONG_HOP_THONG_TIN_XAC_THUC, TONG_HOP_MUOI_BAM16_B, SO_LAN_LAP_HOP_LE_TOI_THIEU);
        String daLapVecTo = encodeSyntheticVector(TONG_HOP_THONG_TIN_XAC_THUC, TONG_HOP_MUOI_BAM16_B, SO_LAN_LAP_HOP_LE_TOI_THIEU);

        assertEquals(daMaHoaVecTo, daLapVecTo);
        assertTrue(boBamThanhVien.xacMinhMatKhau(TONG_HOP_THONG_TIN_XAC_THUC.clone(), daMaHoaVecTo));
        assertFalse(boBamThanhVien.xacMinhMatKhau("synthetic-test-only-credential-beta".toCharArray(), daMaHoaVecTo));
        assertFalse(boBamThanhVien.xacMinhMatKhau(new char[0], daMaHoaVecTo));

        byte[] banGocGiaTriBam = deriveDigest(TONG_HOP_THONG_TIN_XAC_THUC, TONG_HOP_MUOI_BAM16_B, SO_LAN_LAP_HOP_LE_TOI_THIEU);
        byte[] biSuaTraiPhepGiaTriBam = Arrays.copyOf(banGocGiaTriBam, banGocGiaTriBam.length);
        biSuaTraiPhepGiaTriBam[biSuaTraiPhepGiaTriBam.length - 1] ^= 0x01;
        String biSuaTraiPhepVecTo = formatEncoded("pbkdf2_sha256", SO_LAN_LAP_HOP_LE_TOI_THIEU, TONG_HOP_MUOI_BAM16_B, biSuaTraiPhepGiaTriBam);

        assertFalse(boBamThanhVien.xacMinhMatKhau(TONG_HOP_THONG_TIN_XAC_THUC.clone(), biSuaTraiPhepVecTo));
    }

    @Test
    void enforcesSaltLengthAndIterationBoundsFailClosed() {
        byte[] muoiBam15 = syntheticBytes(15);
        byte[] muoiBam16 = syntheticBytes(16);
        byte[] muoiBam64 = syntheticBytes(64);
        byte[] muoiBam65 = syntheticBytes(65);
        byte[] hopLeGiaTriBam = deriveDigest(TONG_HOP_THONG_TIN_XAC_THUC, TONG_HOP_MUOI_BAM16_B, SO_LAN_LAP_HOP_LE_TOI_THIEU);

        assertTrue(boBamThanhVien.xacMinhMatKhau(
                TONG_HOP_THONG_TIN_XAC_THUC.clone(),
                encodeSyntheticVector(TONG_HOP_THONG_TIN_XAC_THUC, muoiBam16, SO_LAN_LAP_HOP_LE_TOI_THIEU)
        ));
        assertTrue(boBamThanhVien.xacMinhMatKhau(
                TONG_HOP_THONG_TIN_XAC_THUC.clone(),
                encodeSyntheticVector(TONG_HOP_THONG_TIN_XAC_THUC, muoiBam64, SO_LAN_LAP_HOP_LE_TOI_THIEU)
        ));

        assertFalse(boBamThanhVien.xacMinhMatKhau(
                TONG_HOP_THONG_TIN_XAC_THUC.clone(),
                formatEncoded("pbkdf2_sha256", SO_LAN_LAP_HOP_LE_TOI_THIEU, muoiBam15, hopLeGiaTriBam)
        ));
        assertFalse(boBamThanhVien.xacMinhMatKhau(
                TONG_HOP_THONG_TIN_XAC_THUC.clone(),
                formatEncoded("pbkdf2_sha256", SO_LAN_LAP_HOP_LE_TOI_THIEU, muoiBam65, hopLeGiaTriBam)
        ));
        assertFalse(boBamThanhVien.xacMinhMatKhau(
                TONG_HOP_THONG_TIN_XAC_THUC.clone(),
                formatEncoded("pbkdf2_sha256", 99_999, TONG_HOP_MUOI_BAM16_B, hopLeGiaTriBam)
        ));
        assertFalse(boBamThanhVien.xacMinhMatKhau(
                TONG_HOP_THONG_TIN_XAC_THUC.clone(),
                formatEncoded("pbkdf2_sha256", 1_000_001, TONG_HOP_MUOI_BAM16_B, hopLeGiaTriBam)
        ));
        assertFalse(boBamThanhVien.xacMinhMatKhau(
                TONG_HOP_THONG_TIN_XAC_THUC.clone(),
                formatEncoded("pbkdf2_sha256", 0, TONG_HOP_MUOI_BAM16_B, hopLeGiaTriBam)
        ));
        assertFalse(boBamThanhVien.xacMinhMatKhau(
                TONG_HOP_THONG_TIN_XAC_THUC.clone(),
                formatEncoded("pbkdf2_sha256", -100_000, TONG_HOP_MUOI_BAM16_B, hopLeGiaTriBam)
        ));
    }

    @Test
    void rejectsNullMalformedAndUnsupportedEncodingsFailClosed() {
        String hopLeVecTo = encodeSyntheticVector(TONG_HOP_THONG_TIN_XAC_THUC, TONG_HOP_MUOI_BAM16_B, SO_LAN_LAP_HOP_LE_TOI_THIEU);
        String muoiBamHopLeDangBase64 = Base64.getEncoder().encodeToString(TONG_HOP_MUOI_BAM16_B);
        byte[] hopLeGiaTriBam = deriveDigest(TONG_HOP_THONG_TIN_XAC_THUC, TONG_HOP_MUOI_BAM16_B, SO_LAN_LAP_HOP_LE_TOI_THIEU);
        String maBamHopLeDangBase64 = Base64.getEncoder().encodeToString(hopLeGiaTriBam);

        assertFalse(boBamThanhVien.xacMinhMatKhau(null, hopLeVecTo));
        assertFalse(boBamThanhVien.xacMinhMatKhau(TONG_HOP_THONG_TIN_XAC_THUC.clone(), null));

        List<String> saiDinhDangHoacKhongHoTro = List.of(
                "",
                "   ",
                "pbkdf2_sha512$100000$" + muoiBamHopLeDangBase64 + "$" + maBamHopLeDangBase64,
                "bcrypt$100000$" + muoiBamHopLeDangBase64 + "$" + maBamHopLeDangBase64,
                "pbkdf2_sha256$100000$" + muoiBamHopLeDangBase64,
                "pbkdf2_sha256$100000$" + muoiBamHopLeDangBase64 + "$" + maBamHopLeDangBase64 + "$extra",
                "pbkdf2_sha256$100000$" + muoiBamHopLeDangBase64 + "$" + maBamHopLeDangBase64 + "$",
                "pbkdf2_sha256$not-an-int$" + muoiBamHopLeDangBase64 + "$" + maBamHopLeDangBase64,
                "pbkdf2_sha256$100000$%%%not-base64%%%$" + maBamHopLeDangBase64,
                "pbkdf2_sha256$100000$" + muoiBamHopLeDangBase64 + "$%%%not-base64%%%",
                formatEncoded("pbkdf2_sha256", SO_LAN_LAP_HOP_LE_TOI_THIEU, TONG_HOP_MUOI_BAM16_B, syntheticBytes(31)),
                formatEncoded("pbkdf2_sha256", SO_LAN_LAP_HOP_LE_TOI_THIEU, TONG_HOP_MUOI_BAM16_B, syntheticBytes(33))
        );

        for (String ungVien : saiDinhDangHoacKhongHoTro) {
            assertFalse(boBamThanhVien.xacMinhMatKhau(TONG_HOP_THONG_TIN_XAC_THUC.clone(), ungVien),
                    "Expected malformed or unsupported hash to fail closed: " + ungVien);
        }
    }

    private static String encodeSyntheticVector(char[] password, byte[] salt, int iterations) {
        byte[] giaTriBam = deriveDigest(password, salt, iterations);
        return formatEncoded("pbkdf2_sha256", iterations, salt, giaTriBam);
    }

    private static String formatEncoded(String algorithm, int iterations, byte[] salt, byte[] digest) {
        return algorithm + "$" + iterations + "$"
                + Base64.getEncoder().encodeToString(salt) + "$"
                + Base64.getEncoder().encodeToString(digest);
    }

    private static byte[] deriveDigest(char[] password, byte[] salt, int iterations) {
        PBEKeySpec tieuChuan = new PBEKeySpec(password, salt, iterations, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(tieuChuan)
                    .getEncoded();
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to derive synthetic PBKDF2 test vector", ex);
        } finally {
            tieuChuan.clearPassword();
        }
    }

    private static byte[] syntheticBytes(int length) {
        byte[] bytes = new byte[length];
        for (int i = 0; i < length; i++) {
            bytes[i] = (byte) (0x21 + (i % 64));
        }
        return bytes;
    }
}
