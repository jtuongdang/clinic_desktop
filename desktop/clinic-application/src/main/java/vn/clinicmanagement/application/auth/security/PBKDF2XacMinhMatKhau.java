package vn.clinicmanagement.application.auth.security;

import vn.clinicmanagement.application.auth.interfaces.IXacMinhMatKhau;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.MessageDigest;
import java.util.Base64;

/** Bộ xác minh PBKDF2-HMAC-SHA256; định dạng: `pbkdf2_sha256$iterations$salt$hash`. */
public final class PBKDF2XacMinhMatKhau implements IXacMinhMatKhau {
    private static final String TIEN_TO = "pbkdf2_sha256$";
    private static final int KHOA_CAC_BIT = 256;
    private static final int SO_LAN_LAP_TOI_THIEU = 100_000;
    private static final int TOI_DA_SO_LAN_LAP = 1_000_000;

    @Override
    public boolean xacMinhMatKhau(char[] password, String encodedHash) {
        if (password == null || encodedHash == null || !encodedHash.startsWith(TIEN_TO)) return false;
        String[] cacPhan = encodedHash.split("\\$", -1);
        if (cacPhan.length != 4 || !"pbkdf2_sha256".equals(cacPhan[0])) return false;
        try {
            int soLanLap = Integer.parseInt(cacPhan[1]);
            if (soLanLap < SO_LAN_LAP_TOI_THIEU || soLanLap > TOI_DA_SO_LAN_LAP) return false;
            byte[] muoiBam = Base64.getDecoder().decode(cacPhan[2]);
            byte[] expected = Base64.getDecoder().decode(cacPhan[3]);
            if (muoiBam.length < 16 || muoiBam.length > 64 || expected.length != KHOA_CAC_BIT / 8) return false;

            PBEKeySpec tieuChuan = new PBEKeySpec(password, muoiBam, soLanLap, KHOA_CAC_BIT);
            try {
                byte[] thucTe = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                        .generateSecret(tieuChuan).getEncoded();
                return MessageDigest.isEqual(expected, thucTe);
            } finally {
                tieuChuan.clearPassword();
            }
        } catch (Exception ignored) {
            return false;
        }
    }
}
