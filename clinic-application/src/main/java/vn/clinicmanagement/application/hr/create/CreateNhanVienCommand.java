package vn.clinicmanagement.application.hr.create;

import vn.clinicmanagement.application.common.interfaces.ICommand;

import java.util.Arrays;

public final class CreateNhanVienCommand implements ICommand<CreateNhanVienBienNhan>, AutoCloseable {
    private final int maNguoiThucHienThanhVien;
    private final String maNhanVien;
    private final String ho;
    private final String ten;
    private final String soDienThoai;
    private final String email;
    private final Integer maChucVu;
    private final String tenNguoiDungThanhVien;
    private final char[] matKhauThanhVien;

    public CreateNhanVienCommand(int actorId, String maNhanVien, String ho, String ten,
                                 String soDienThoai, String email, Integer maChucVu,
                                 String username, char[] password) {
        this.maNguoiThucHienThanhVien = actorId;
        this.maNhanVien = trim(maNhanVien);
        this.ho = trim(ho);
        this.ten = trim(ten);
        this.soDienThoai = trim(soDienThoai);
        this.email = trim(email);
        this.maChucVu = maChucVu;
        this.tenNguoiDungThanhVien = trim(username);
        this.matKhauThanhVien = password == null ? new char[0] : Arrays.copyOf(password, password.length);
    }

    private static String trim(String value) { return value == null ? "" : value.trim(); }

    public int actorId() { return maNguoiThucHienThanhVien; }
    public String maNhanVien() { return maNhanVien; }
    public String ho() { return ho; }
    public String ten() { return ten; }
    public String soDienThoai() { return soDienThoai; }
    public String email() { return email; }
    public Integer maChucVu() { return maChucVu; }
    public String username() { return tenNguoiDungThanhVien; }
    public char[] passwordCopy() { return Arrays.copyOf(matKhauThanhVien, matKhauThanhVien.length); }
    @Override public void close() { Arrays.fill(matKhauThanhVien, '\0'); }
}
