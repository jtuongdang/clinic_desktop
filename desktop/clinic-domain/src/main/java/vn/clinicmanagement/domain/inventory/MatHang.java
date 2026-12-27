package vn.clinicmanagement.domain.inventory;

import vn.clinicmanagement.domain.common.BaseEntity;
import vn.clinicmanagement.domain.common.IAggregateRoot;
import vn.clinicmanagement.domain.common.enums.LoaiMatHang;
import vn.clinicmanagement.domain.inventory.valueobjects.GiaMatHang;
import vn.clinicmanagement.domain.inventory.valueobjects.NguongTonKho;
import vn.clinicmanagement.domain.inventory.valueobjects.ThongTinDuocLy;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class MatHang extends BaseEntity<Integer> implements IAggregateRoot {
    private String maPhanTuThanhVien2 = "";
    private String tenPhanTu = "";
    private LoaiMatHang loaiMatHang = LoaiMatHang.THUOC;
    private String hoatChat;
    private String hamLuong;
    private String donViCoBan = "";
    private String quyCachDongGoi;
    private BigDecimal giaNhapMacDinh = BigDecimal.ZERO;
    private BigDecimal giaBanMacDinh = BigDecimal.ZERO;
    private BigDecimal tonToiThieu = BigDecimal.ZERO;
    private BigDecimal tonToiDa = new BigDecimal("1000000");
    private boolean hoatDong = true;

    // Bổ sung chuẩn Dược lâm sàng & BHYT
    private boolean thuocBHYT = false;
    private String dangBaoChe = "";
    private String nuocSanXuat = "";
    private String hangSanXuat = "";
    private String soDangKy = "";
    private String nhomThuoc = "";
    private String maThuocBHYT = "";
    private String bietDuoc = "";
    private String duongDung = "";
    private String maATC = "";
    private String maVach = "";
    private String huongDan = "";

    private List<DonViTinhQuyDoi> donViTinhQuyDois = new ArrayList<>();
    private List<TonKho> tonKhos = new ArrayList<>();

    public MatHang() {}

    public String getMaItem() { return maPhanTuThanhVien2; }
    public void setMaItem(String maItem) { this.maPhanTuThanhVien2 = maItem; }
    public String getTenItem() { return tenPhanTu; }
    public void setTenItem(String tenItem) { this.tenPhanTu = tenItem; }
    public LoaiMatHang getLoaiItem() { return loaiMatHang; }
    public void setLoaiItem(LoaiMatHang loaiItem) { this.loaiMatHang = loaiItem; }
    public String getHoatChat() { return hoatChat; }
    public void setHoatChat(String hoatChat) { this.hoatChat = hoatChat; }
    public String getHamLuong() { return hamLuong; }
    public void setHamLuong(String hamLuong) { this.hamLuong = hamLuong; }
    public String getDonViCoBan() { return donViCoBan; }
    public void setDonViCoBan(String donViCoBan) { this.donViCoBan = donViCoBan; }
    public String getQuyCachDongGoi() { return quyCachDongGoi; }
    public void setQuyCachDongGoi(String quyCachDongGoi) { this.quyCachDongGoi = quyCachDongGoi; }
    public BigDecimal getGiaNhapMacDinh() { return giaNhapMacDinh; }
    public void setGiaNhapMacDinh(BigDecimal giaNhapMacDinh) { this.giaNhapMacDinh = giaNhapMacDinh; }
    public BigDecimal getGiaBanMacDinh() { return giaBanMacDinh; }
    public void setGiaBanMacDinh(BigDecimal giaBanMacDinh) { this.giaBanMacDinh = giaBanMacDinh; }
    public BigDecimal getTonToiThieu() { return tonToiThieu; }
    public void setTonToiThieu(BigDecimal tonToiThieu) { this.tonToiThieu = tonToiThieu; }
    public BigDecimal getTonToiDa() { return tonToiDa; }
    public void setTonToiDa(BigDecimal tonToiDa) { this.tonToiDa = tonToiDa; }
    public boolean isHoatDong() { return hoatDong; }
    public void setHoatDong(boolean hoatDong) { this.hoatDong = hoatDong; }
    public boolean isThuocBHYT() { return thuocBHYT; }
    public void setThuocBHYT(boolean thuocBHYT) { this.thuocBHYT = thuocBHYT; }

    public String getDangBaoChe() { return dangBaoChe; }
    public void setDangBaoChe(String dangBaoChe) { this.dangBaoChe = dangBaoChe; }
    public String getNuocSanXuat() { return nuocSanXuat; }
    public void setNuocSanXuat(String nuocSanXuat) { this.nuocSanXuat = nuocSanXuat; }
    public String getHangSanXuat() { return hangSanXuat; }
    public void setHangSanXuat(String hangSanXuat) { this.hangSanXuat = hangSanXuat; }
    public String getSoDangKy() { return soDangKy; }
    public void setSoDangKy(String soDangKy) { this.soDangKy = soDangKy; }
    public String getNhomThuoc() { return nhomThuoc; }
    public void setNhomThuoc(String nhomThuoc) { this.nhomThuoc = nhomThuoc != null ? nhomThuoc : ""; }
    public String getMaThuocBHYT() { return maThuocBHYT; }
    public void setMaThuocBHYT(String maThuocBHYT) { this.maThuocBHYT = maThuocBHYT != null ? maThuocBHYT : ""; }
    public String getBietDuoc() { return bietDuoc; }
    public void setBietDuoc(String bietDuoc) { this.bietDuoc = bietDuoc != null ? bietDuoc : ""; }
    public String getDuongDung() { return duongDung; }
    public void setDuongDung(String duongDung) { this.duongDung = duongDung != null ? duongDung : ""; }
    public String getMaATC() { return maATC; }
    public void setMaATC(String maATC) { this.maATC = maATC != null ? maATC : ""; }
    public String getMaVach() { return maVach; }
    public void setMaVach(String maVach) { this.maVach = maVach != null ? maVach : ""; }
    public String getHuongDan() { return huongDan; }
    public void setHuongDan(String huongDan) { this.huongDan = huongDan != null ? huongDan : ""; }

    public List<DonViTinhQuyDoi> getDonViTinhQuyDois() { return donViTinhQuyDois; }
    public void setDonViTinhQuyDois(List<DonViTinhQuyDoi> donViTinhQuyDois) { this.donViTinhQuyDois = donViTinhQuyDois; }
    public GiaMatHang getGiaMacDinhVO() {
        return new GiaMatHang(giaNhapMacDinh, giaBanMacDinh);
    }

    public void updateGiaMacDinh(GiaMatHang gia) {
        GiaMatHang hopLe = gia != null ? gia : GiaMatHang.KHONG;
        this.giaNhapMacDinh = hopLe.giaNhap();
        this.giaBanMacDinh = hopLe.giaBan();
    }

    public NguongTonKho getNguongTonKho() {
        return new NguongTonKho(tonToiThieu, tonToiDa);
    }

    public void updateNguongTonKho(NguongTonKho nguong) {
        if (nguong == null) return;
        this.tonToiThieu = nguong.tonToiThieu();
        this.tonToiDa = nguong.tonToiDa();
    }

    public ThongTinDuocLy getThongTinDuocLy() {
        return new ThongTinDuocLy(hoatChat, hamLuong, dangBaoChe, quyCachDongGoi, soDangKy, hangSanXuat, nuocSanXuat);
    }

    public void updateThongTinDuocLy(ThongTinDuocLy info) {
        ThongTinDuocLy hopLe = info != null ? info : ThongTinDuocLy.RONG;
        this.hoatChat = hopLe.hoatChat();
        this.hamLuong = hopLe.hamLuong();
        this.dangBaoChe = hopLe.dangBaoChe() != null ? hopLe.dangBaoChe() : "";
        this.quyCachDongGoi = hopLe.quyCachDongGoi();
        this.soDangKy = hopLe.soDangKy() != null ? hopLe.soDangKy() : "";
        this.hangSanXuat = hopLe.hangSanXuat() != null ? hopLe.hangSanXuat() : "";
        this.nuocSanXuat = hopLe.nuocSanXuat() != null ? hopLe.nuocSanXuat() : "";
    }

    public List<TonKho> getTonKhos() { return tonKhos; }
    public void setTonKhos(List<TonKho> tonKhos) { this.tonKhos = tonKhos; }
}
