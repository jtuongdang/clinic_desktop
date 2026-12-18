package vn.clinicmanagement.domain.service;
import vn.clinicmanagement.domain.common.BaseEntity;
import vn.clinicmanagement.domain.inventory.MatHang;
import java.math.BigDecimal;

public class DinhMucVatTuDichVu extends BaseEntity<Integer> {
    private int maDichVu;
    private int maPhanTuThanhVien2;
    private BigDecimal soLuongDinhMuc = BigDecimal.ONE;
    private DanhMucDichVu danhMucDichVu;
    private MatHang phanTuThanhVien;

    public DinhMucVatTuDichVu() {}
    public int getMaDichVu() { return maDichVu; }
    public void setMaDichVu(int maDichVu) { this.maDichVu = maDichVu; }
    public int getMaItem() { return maPhanTuThanhVien2; }
    public void setMaItem(int maItem) { this.maPhanTuThanhVien2 = maItem; }
    public BigDecimal getSoLuongDinhMuc() { return soLuongDinhMuc; }
    public void setSoLuongDinhMuc(BigDecimal soLuongDinhMuc) { this.soLuongDinhMuc = soLuongDinhMuc; }
    public DanhMucDichVu getDanhMucDichVu() { return danhMucDichVu; }
    public void setDanhMucDichVu(DanhMucDichVu danhMucDichVu) { this.danhMucDichVu = danhMucDichVu; }
    public MatHang getItem() { return phanTuThanhVien; }
    public void setItem(MatHang item) { this.phanTuThanhVien = item; }
}
