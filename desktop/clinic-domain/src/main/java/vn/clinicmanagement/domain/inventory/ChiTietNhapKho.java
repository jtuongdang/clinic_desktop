package vn.clinicmanagement.domain.inventory;
import vn.clinicmanagement.domain.common.BaseEntity;
import java.math.BigDecimal;
import java.time.LocalDate;

public class ChiTietNhapKho extends BaseEntity<Integer> {
    private int maPhieuNhap;
    private int maPhanTuThanhVien2;
    private String soLo = "";
    private LocalDate hanSuDung;
    private BigDecimal soLuong = BigDecimal.ZERO;
    private BigDecimal giaNhap = BigDecimal.ZERO;
    private BigDecimal giaBan = BigDecimal.ZERO;

    public ChiTietNhapKho() {}
    public int getMaPhieuNhap() { return maPhieuNhap; }
    public void setMaPhieuNhap(int maPhieuNhap) { this.maPhieuNhap = maPhieuNhap; }
    public int getMaItem() { return maPhanTuThanhVien2; }
    public void setMaItem(int maItem) { this.maPhanTuThanhVien2 = maItem; }
    public String getSoLo() { return soLo; }
    public void setSoLo(String soLo) { this.soLo = soLo; }
    public LocalDate getHanSuDung() { return hanSuDung; }
    public void setHanSuDung(LocalDate hanSuDung) { this.hanSuDung = hanSuDung; }
    public BigDecimal getSoLuong() { return soLuong; }
    public void setSoLuong(BigDecimal soLuong) { this.soLuong = soLuong; }
    public BigDecimal getGiaNhap() { return giaNhap; }
    public void setGiaNhap(BigDecimal giaNhap) { this.giaNhap = giaNhap; }
    public BigDecimal getGiaBan() { return giaBan; }
    public void setGiaBan(BigDecimal giaBan) { this.giaBan = giaBan; }
}
