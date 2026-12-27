package vn.clinicmanagement.application.hr.security;

import vn.clinicmanagement.application.hr.interfaces.IBamMatKhauNhanVien;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Tạo mã băm tương thích với bộ xác minh mật khẩu PBKDF2 của ứng dụng.
 */
public final class PBKDF2BamMatKhauNhanVien implements IBamMatKhauNhanVien {
    private static final int SO_LAN_LAP = 210_000;
    private static final int KHOA_CAC_BIT = 256;
    private static final int MUOI_BAM_CAC_BYTE = 16;
    private final SecureRandom boSinhNgauNhien;

    public PBKDF2BamMatKhauNhanVien() {
        this(new SecureRandom());
    }

    PBKDF2BamMatKhauNhanVien(SecureRandom random) {
        this.boSinhNgauNhien = random;
    }

    @Override
    public String bamMatKhauNhanVien(char[] password) {
        if (password == null || password.length == 0) {
            throw new IllegalArgumentException("Mật khẩu không được để trống.");
        }

        byte[] muoiBam = new byte[MUOI_BAM_CAC_BYTE];
        boSinhNgauNhien.nextBytes(muoiBam);
        PBEKeySpec tieuChuan = new PBEKeySpec(password, muoiBam, SO_LAN_LAP, KHOA_CAC_BIT);
        try {
            byte[] suyRa = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(tieuChuan).getEncoded();
            return "pbkdf2_sha256$" + SO_LAN_LAP + "$" + Base64.getEncoder().encodeToString(muoiBam)
                    + "$" + Base64.getEncoder().encodeToString(suyRa);
        } catch (Exception ex) {
            throw new IllegalStateException("Không thể tạo mã băm mật khẩu.", ex);
        } finally {
            tieuChuan.clearPassword();
        }
    }
}
