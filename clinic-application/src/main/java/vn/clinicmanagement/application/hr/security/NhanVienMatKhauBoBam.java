package vn.clinicmanagement.application.hr.security;

@FunctionalInterface
public interface NhanVienMatKhauBoBam {
    String bamMatKhauNhanVien(char[] password);
}
