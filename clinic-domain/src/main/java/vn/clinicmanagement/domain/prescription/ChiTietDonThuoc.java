package vn.clinicmanagement.domain.prescription;

import vn.clinicmanagement.domain.common.BaseEntity;
import vn.clinicmanagement.domain.common.valueobjects.Tien;
import vn.clinicmanagement.domain.inventory.MatHang;
import vn.clinicmanagement.domain.prescription.valueobjects.LieuDungThuoc;

import java.math.BigDecimal;

public class ChiTietDonThuoc extends BaseEntity<Integer> {
    private int maDonThuoc;
    private int maItem;
    private BigDecimal soLuongKe = BigDecimal.ZERO;
    private BigDecimal soLuongDaXuat = BigDecimal.ZERO;
    private String lieuDung = "";
    private String tanSuat = "";
    private Integer soNgay;
    private String huongDan = "";
    private BigDecimal donGiaKe = BigDecimal.ZERO;

    // Bổ sung cho giao diện Desktop & Đơn thuốc Bộ Y Tế
    private String duongDung = "Uống";
    private BigDecimal sang = BigDecimal.ZERO;
    private BigDecimal trua = BigDecimal.ZERO;
    private BigDecimal chieu = BigDecimal.ZERO;
    private BigDecimal toi = BigDecimal.ZERO;

    private DonThuoc donThuoc;
    private MatHang item;

    public ChiTietDonThuoc() {}

    public int getMaDonThuoc() { return maDonThuoc; }
    public void setMaDonThuoc(int maDonThuoc) { this.maDonThuoc = maDonThuoc; }
    public int getMaItem() { return maItem; }
    public void setMaItem(int maItem) { this.maItem = maItem; }
    public BigDecimal getSoLuongKe() { return soLuongKe; }
    public void setSoLuongKe(BigDecimal soLuongKe) { this.soLuongKe = soLuongKe; }
    public BigDecimal getSoLuongDaXuat() { return soLuongDaXuat; }
    public void setSoLuongDaXuat(BigDecimal soLuongDaXuat) { this.soLuongDaXuat = soLuongDaXuat; }
    public String getLieuDung() { return lieuDung; }
    public void setLieuDung(String lieuDung) { this.lieuDung = lieuDung; }
    public String getTanSuat() { return tanSuat; }
    public void setTanSuat(String tanSuat) { this.tanSuat = tanSuat; }
    public Integer getSoNgay() { return soNgay; }
    public void setSoNgay(Integer soNgay) { this.soNgay = soNgay; }
    public String getHuongDan() { return huongDan; }
    public void setHuongDan(String huongDan) { this.huongDan = huongDan; }
    public BigDecimal getDonGiaKe() { return donGiaKe; }
    public void setDonGiaKe(BigDecimal donGiaKe) { this.donGiaKe = donGiaKe; }

    public String getDuongDung() { return duongDung; }
    public void setDuongDung(String duongDung) { this.duongDung = duongDung; }
    public BigDecimal getSang() { return sang; }
    public void setSang(BigDecimal sang) { this.sang = sang; }
    public BigDecimal getTrua() { return trua; }
    public void setTrua(BigDecimal trua) { this.trua = trua; }
    public BigDecimal getChieu() { return chieu; }
    public void setChieu(BigDecimal chieu) { this.chieu = chieu; }
    public BigDecimal getToi() { return toi; }
    public void setToi(BigDecimal toi) { this.toi = toi; }

    public LieuDungThuoc getLieuDungVO() {
        return new LieuDungThuoc(duongDung, lieuDung, tanSuat, soNgay, sang, trua, chieu, toi, huongDan);
    }

    public void capNhatLieuDung(LieuDungThuoc vo) {
        LieuDungThuoc safe = vo != null ? vo : LieuDungThuoc.EMPTY;
        this.duongDung = safe.duongDung() != null ? safe.duongDung() : "Uống";
        this.lieuDung = safe.lieuDung() != null ? safe.lieuDung() : "";
        this.tanSuat = safe.tanSuat() != null ? safe.tanSuat() : "";
        this.soNgay = safe.soNgay();
        this.sang = safe.sang() != null ? safe.sang() : BigDecimal.ZERO;
        this.trua = safe.trua() != null ? safe.trua() : BigDecimal.ZERO;
        this.chieu = safe.chieu() != null ? safe.chieu() : BigDecimal.ZERO;
        this.toi = safe.toi() != null ? safe.toi() : BigDecimal.ZERO;
        this.huongDan = safe.huongDan() != null ? safe.huongDan() : "";
    }

    public Tien getThanhTienVO() {
        BigDecimal qty = soLuongKe != null ? soLuongKe : BigDecimal.ZERO;
        BigDecimal price = donGiaKe != null ? donGiaKe : BigDecimal.ZERO;
        return new Tien(qty.multiply(price));
    }

    public DonThuoc getDonThuoc() { return donThuoc; }
    public void setDonThuoc(DonThuoc donThuoc) { this.donThuoc = donThuoc; }
    public MatHang getItem() { return item; }
    public void setItem(MatHang item) { this.item = item; }
}
