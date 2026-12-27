package vn.clinicmanagement.application.auth.authenticate;

import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung;

import vn.clinicmanagement.application.common.interfaces.ICommand;

import java.util.Arrays;

/** Giữ bản sao mật khẩu dạng char[] và xóa sau khi xử lý. */
public final class AuthenticateNguoiDungCommand implements ICommand<DaXacThucNguoiDung>, AutoCloseable {
    private final String tenNguoiDungThanhVien;
    private final char[] matKhauThanhVien;

    public AuthenticateNguoiDungCommand(String username, char[] password) {
        this.tenNguoiDungThanhVien = username == null ? "" : username.trim();
        this.matKhauThanhVien = password == null ? new char[0] : Arrays.copyOf(password, password.length);
    }

    public String username() { return tenNguoiDungThanhVien; }
    public char[] passwordCopy() { return Arrays.copyOf(matKhauThanhVien, matKhauThanhVien.length); }

    @Override
    public void close() { Arrays.fill(matKhauThanhVien, '\0'); }
}
