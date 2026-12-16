package vn.clinicmanagement.domain.identity;
import vn.clinicmanagement.domain.common.BaseEntity;
import vn.clinicmanagement.domain.common.IAggregateRoot;
import vn.clinicmanagement.domain.common.enums.GioiTinh;
import vn.clinicmanagement.domain.common.valueobjects.DienThoaiSo;
import vn.clinicmanagement.domain.common.valueobjects.HoTen;
import vn.clinicmanagement.domain.identity.valueobjects.ThongTinCongTac;
import vn.clinicmanagement.domain.identity.valueobjects.ThongTinLuongNhanVien;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class NhanVien extends BaseEntity<Integer> implements IAggregateRoot {
    private String maNhanVien = "";
    private String ho = "";
    private String ten = "";
    private String soDienThoai = "";
    private String email;
    private String diaChi;
    private GioiTinh gioiTinh = GioiTinh.M;
    private LocalDate ngaySinh;
    private Integer maChucVu;
    private String username = "";
    private String passwordHash = "";
    private boolean hoatDong = true;
    private LocalDateTime dangNhapCuoi;
    private String chungChiHanhNghe;
    private LocalDate ngayVaoLam;
    private LocalDate ngayNghiViec;
    private String lyDoNghiViec;
    private BigDecimal luongCoBan = BigDecimal.ZERO;
    private BigDecimal heSoLuong = BigDecimal.ONE;
    private BigDecimal phuCap = BigDecimal.ZERO;

    public NhanVien() {}
    public String getHoTen() { return (ho + " " + ten).trim(); }
    public String getMaNhanVien() { return maNhanVien; }
    public void setMaNhanVien(String maNhanVien) { this.maNhanVien = maNhanVien; }
    public String getHo() { return ho; }
    public void setHo(String ho) { this.ho = ho; }
    public String getTen() { return ten; }
    public void setTen(String ten) { this.ten = ten; }
    public String getSoDienThoai() { return soDienThoai; }
    public void setSoDienThoai(String soDienThoai) { this.soDienThoai = soDienThoai; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getDiaChi() { return diaChi; }
    public void setDiaChi(String diaChi) { this.diaChi = diaChi; }
    public GioiTinh getGioiTinh() { return gioiTinh; }
    public void setGioiTinh(GioiTinh gioiTinh) { this.gioiTinh = gioiTinh; }
    public LocalDate getNgaySinh() { return ngaySinh; }
    public void setNgaySinh(LocalDate ngaySinh) { this.ngaySinh = ngaySinh; }
    public Integer getMaChucVu() { return maChucVu; }
    public void setMaChucVu(Integer maChucVu) { this.maChucVu = maChucVu; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public boolean isHoatDong() { return hoatDong; }
    public void setHoatDong(boolean hoatDong) { this.hoatDong = hoatDong; }
    public LocalDateTime getDangNhapCuoi() { return dangNhapCuoi; }
    public void setDangNhapCuoi(LocalDateTime dangNhapCuoi) { this.dangNhapCuoi = dangNhapCuoi; }
    public String getChungChiHanhNghe() { return chungChiHanhNghe; }
    public void setChungChiHanhNghe(String chungChiHanhNghe) { this.chungChiHanhNghe = chungChiHanhNghe; }
    public LocalDate getNgayVaoLam() { return ngayVaoLam; }
    public void setNgayVaoLam(LocalDate ngayVaoLam) { this.ngayVaoLam = ngayVaoLam; }
    public LocalDate getNgayNghiViec() { return ngayNghiViec; }
    public void setNgayNghiViec(LocalDate ngayNghiViec) { this.ngayNghiViec = ngayNghiViec; }
    public String getLyDoNghiViec() { return lyDoNghiViec; }
    public void setLyDoNghiViec(String lyDoNghiViec) { this.lyDoNghiViec = lyDoNghiViec; }
    public BigDecimal getLuongCoBan() { return luongCoBan; }
    public void setLuongCoBan(BigDecimal luongCoBan) { this.luongCoBan = luongCoBan; }
    public BigDecimal getHeSoLuong() { return heSoLuong; }
    public void setHeSoLuong(BigDecimal heSoLuong) { this.heSoLuong = heSoLuong; }
    public HoTen getHoTenVO() { return new HoTen(ho, ten); }

    public void capNhatHoTen(HoTen hoTen) {
        HoTen safe = hoTen != null ? hoTen : HoTen.EMPTY;
        this.ho = safe.ho() != null ? safe.ho() : "";
        this.ten = safe.ten() != null ? safe.ten() : "";
    }

    public DienThoaiSo getDienThoaiSo() {
        return soDienThoai == null || soDienThoai.isBlank() ? null : new DienThoaiSo(soDienThoai);
    }

    public ThongTinLuongNhanVien getThongTinLuong() {
        return new ThongTinLuongNhanVien(luongCoBan, heSoLuong, phuCap);
    }

    public void capNhatThongTinLuong(ThongTinLuongNhanVien luong) {
        ThongTinLuongNhanVien safe = luong != null ? luong : ThongTinLuongNhanVien.EMPTY;
        this.luongCoBan = safe.luongCoBan();
        this.heSoLuong = safe.heSoLuong();
        this.phuCap = safe.phuCap();
    }

    public ThongTinCongTac getThongTinCongTac() {
        return new ThongTinCongTac(maChucVu, chungChiHanhNghe, ngayVaoLam, ngayNghiViec, lyDoNghiViec);
    }

    public void khoaTaiKhoan() { this.hoatDong = false; }
    public void moKhoaTaiKhoan() { this.hoatDong = true; }
    public void ghiNhanDangNhap(LocalDateTime thoiDiem) { this.dangNhapCuoi = thoiDiem != null ? thoiDiem : LocalDateTime.now(); }

    public BigDecimal getPhuCap() { return phuCap; }
    public void setPhuCap(BigDecimal phuCap) { this.phuCap = phuCap; }
}
