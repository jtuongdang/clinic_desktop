package vn.clinicmanagement.application.auth.interfaces;

public interface IXacMinhMatKhau {
    boolean xacMinhMatKhau(char[] password, String encodedHash);
}
