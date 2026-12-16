package vn.clinicmanagement.domain.inventory.valueobjects;

import java.io.Serializable;

/** Value Object bất biến gom nhóm thông tin dược lý và nguồn gốc sản xuất của mặt hàng thuốc/vật tư. */
public record ThongTinDuocLy(
        String hoatChat,
        String hamLuong,
        String dangBaoChe,
        String quyCachDongGoi,
        String soDangKy,
        String hangSanXuat,
        String nuocSanXuat
) implements Serializable {
    public static final ThongTinDuocLy EMPTY = new ThongTinDuocLy(null, null, "", null, "", "", "");
}
