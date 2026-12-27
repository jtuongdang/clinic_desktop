package vn.clinicmanagement.domain.repositories;

import java.util.Collections;
import java.util.List;

public class PhanTrangKetQua<T> {
    private final List<T> cacPhanTuThanhVien;
    private final int soLuongTong;
    private final int chiSoTrang;
    private final int kichThuocTrang;

    public PhanTrangKetQua(List<T> items, int totalCount, int pageIndex, int pageSize) {
        this.cacPhanTuThanhVien = items != null ? items : Collections.emptyList();
        this.soLuongTong = totalCount;
        this.chiSoTrang = pageIndex;
        this.kichThuocTrang = pageSize;
    }

    public List<T> getItems() { return cacPhanTuThanhVien; }
    public int getTotalCount() { return soLuongTong; }
    public int getPageIndex() { return chiSoTrang; }
    public int getPageSize() { return kichThuocTrang; }
    public int getTotalPages() { return kichThuocTrang <= 0 ? 0 : (int) Math.ceil((double) soLuongTong / kichThuocTrang); }
    public boolean hasPreviousPage() { return chiSoTrang > 1; }
    public boolean hasNextPage() { return chiSoTrang < getTotalPages(); }
}
