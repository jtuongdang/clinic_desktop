package vn.clinicmanagement.application.auth.security;

public interface MatKhauBoBam {
    boolean xacMinhMatKhau(char[] password, String encodedHash);
}
