package vn.clinicmanagement.application.system.interfaces;

public interface IHeThongGiamSatChiTietRepository {
    default String getTrongPhamVi(String type, String id, int facility, int department) {
        throw new UnsupportedOperationException("Chưa hỗ trợ chi tiết theo phạm vi.");
    }
    String getTomTatBanGhiGiamSat(String loaiTaiNguyen, String maTaiNguyen);
}
