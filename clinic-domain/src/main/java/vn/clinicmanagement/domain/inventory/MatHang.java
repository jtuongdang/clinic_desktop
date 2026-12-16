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
    private String maItem = "";
    private String tenItem = "";
    private LoaiMatHang loaiItem = LoaiMatHang.THUOC;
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

    private List<DonViTinhQuyDoi> donViTinhQuyDois = new ArrayList<>();
    private List<TonKho> tonKhos = new ArrayList<>();

    public MatHang() {}

    public String getMaItem() { return maItem; }
    public void setMaItem(String maItem) { this.maItem = maItem; }
    public String getTenItem() { return tenItem; }
    public void setTenItem(String tenItem) { this.tenItem = tenItem; }
    public LoaiMatHang getLoaiItem() { return loaiItem; }
    public void setLoaiItem(LoaiMatHang loaiItem) { this.loaiItem = loaiItem; }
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

    public List<DonViTinhQuyDoi> getDonViTinhQuyDois() { return donViTinhQuyDois; }
    public void setDonViTinhQuyDois(List<DonViTinhQuyDoi> donViTinhQuyDois) { this.donViTinhQuyDois = donViTinhQuyDois; }
    public GiaMatHang getGiaMacDinhVO() {
        return new GiaMatHang(giaNhapMacDinh, giaBanMacDinh);
    }

    public void capNhatGiaMacDinh(GiaMatHang gia) {
        GiaMatHang safe = gia != null ? gia : GiaMatHang.ZERO;
        this.giaNhapMacDinh = safe.giaNhap();
        this.giaBanMacDinh = safe.giaBan();
    }

    public NguongTonKho getNguongTonKho() {
        return new NguongTonKho(tonToiThieu, tonToiDa);
    }

    public void capNhatNguongTonKho(NguongTonKho nguong) {
        if (nguong == null) return;
        this.tonToiThieu = nguong.tonToiThieu();
        this.tonToiDa = nguong.tonToiDa();
    }

    public ThongTinDuocLy getThongTinDuocLy() {
        return new ThongTinDuocLy(hoatChat, hamLuong, dangBaoChe, quyCachDongGoi, soDangKy, hangSanXuat, nuocSanXuat);
    }

    public void capNhatThongTinDuocLy(ThongTinDuocLy info) {
        ThongTinDuocLy safe = info != null ? info : ThongTinDuocLy.EMPTY;
        this.hoatChat = safe.hoatChat();
        this.hamLuong = safe.hamLuong();
        this.dangBaoChe = safe.dangBaoChe() != null ? safe.dangBaoChe() : "";
        this.quyCachDongGoi = safe.quyCachDongGoi();
        this.soDangKy = safe.soDangKy() != null ? safe.soDangKy() : "";
        this.hangSanXuat = safe.hangSanXuat() != null ? safe.hangSanXuat() : "";
        this.nuocSanXuat = safe.nuocSanXuat() != null ? safe.nuocSanXuat() : "";
    }

    public List<TonKho> getTonKhos() { return tonKhos; }
    public void setTonKhos(List<TonKho> tonKhos) { this.tonKhos = tonKhos; }
}
