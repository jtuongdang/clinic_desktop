package vn.clinicmanagement.application.inventory.interfaces;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
public interface INhaThuocDanhSachRepository {
    enum DanhSach { THUOC_TRONG_KHO, PHIEU_XUAT_LE, DU_TRU_THUOC }
    enum NgayLoc { TONG_HOP, NGAY_TAO, NGAY_NHAP_XUAT }
    default java.util.OptionalInt getKhoCuaPhieu(String type, int documentId, int facilityId) { return java.util.OptionalInt.empty(); }
    record Phieu(int id,String loai,String ma,String trangThai,LocalDateTime thoiDiemTao,LocalDateTime ngay,
                 LocalDateTime thoiDiemHuy,String nguoiHuy,int idKho,String kho,String dichDen,
                 String loaiChiTiet,BigDecimal soTien) {}
    record DonThuocChoCap(int id,String ma,String trangThai,LocalDateTime thoiDiemTao,LocalDateTime ngay,
                          Integer idKho,String kho,String tenBenhNhan,String tenBacSi,
                          String maLuotKham,BigDecimal tongSoTien,boolean daThanhToan,String ghiChu) {
        public DonThuocChoCap(int id,String code,String status,LocalDateTime createdAt,LocalDateTime date,
                              Integer warehouseId,String warehouse,String patientName,String doctorName,
                              String visitCode,BigDecimal totalAmount) {
            this(id,code,status,createdAt,date,warehouseId,warehouse,patientName,doctorName,visitCode,totalAmount,false,"");
        }
    }
    record PhieuChiTietDong(String maMatHang,String tenMatHang,String donVi,String lo,LocalDate hanSuDung,
                            BigDecimal soLuong,BigDecimal gia,BigDecimal soTien) {}
    record TheKhoDong(LocalDateTime thoiGian,String kho,String lo,String loai,
                      BigDecimal truoc,BigDecimal thayDoi,BigDecimal sau,String maChungTu,String tacNhan) {}
    record PhieuChiTietDongDayDu(String maMatHang,String tenMatHang,String hoatChat,String donVi,
                                 BigDecimal soLuongTonKhaDung,BigDecimal soLuongYeuCau,BigDecimal soLuongDaDuyet,
                                 BigDecimal donGia,BigDecimal soTien,String soDangKy,String lo,LocalDate hanSuDung) {}
    record PhieuChiTietDayDu(String ma,String tieuDeDichDen,String trangThai,LocalDateTime thoiDiemTao,String tenNguoiTao,
                             LocalDateTime thoiDiemDuyet,String tenNguoiDuyet,LocalDateTime thoiDiemThanhToan,String tenNguoiThanhToan,
                             LocalDateTime thoiDiemXuat,String tenNguoiXuat,String tenKho,
                             BigDecimal tongSoTienHoaDon,BigDecimal soTienDaThanhToan,BigDecimal soTienNo,
                             List<PhieuChiTietDongDayDu> cacDong) {
        public PhieuChiTietDayDu { cacDong = cacDong != null ? List.copyOf(cacDong) : List.of(); }
    }
    record Bang(List<String> cacCot,List<List<Object>> cacDong){public Bang {cacCot=List.copyOf(cacCot);cacDong=cacDong.stream().map(List::copyOf).toList();}}
    record Thuoc(int id,long phienBan,String ma,String maTuongDuong,String ten,String hoatChat,String hamLuong,
                 String nongDo,String theTich,String donVi,String nhom,Boolean duocBaoHiem,String maTruyenThong,
                 String kho,String lo,LocalDate hanSuDung,BigDecimal soLuongTon) {}
    default List<Thuoc> getDanhMucThuoc(int facilityId,Integer warehouseId){return List.of();}
    default void saveThongTinThuoc(Thuoc drug,int facilityId,Integer warehouseId,int employeeId){throw new UnsupportedOperationException("Chưa kết nối lưu thông tin thuốc.");}
    default void saveBieuMauThuoc(Thuoc drug,Map<String,String> fields,int facilityId,int employeeId){throw new UnsupportedOperationException("Chưa kết nối lưu biểu mẫu thuốc.");}
    default void updateBieuMauThuoc(int itemId,Thuoc drug,Map<String,String> fields,int facilityId,int employeeId){saveBieuMauThuoc(drug,fields,facilityId,employeeId);}
    default Map<String,String> getBieuMauThuoc(int itemId,int facilityId){return Map.of();}
    default Map<String,String> getDuLieuThuocDayDu(int itemId,int facilityId){return getBieuMauThuoc(itemId,facilityId);}
    default void updateTrangThaiThuoc(int itemId,boolean active,int facilityId,int employeeId){throw new UnsupportedOperationException("Chưa kết nối khóa/mở khóa thuốc.");}
    record TheKhoPhanTrang(List<TheKhoDong> rows, int total) {}
    default List<TheKhoDong> getTheKho(int itemId,int facilityId,Integer warehouseId){return List.of();}
    default TheKhoPhanTrang getTheKhoPhanTrang(int itemId,int facilityId,Integer warehouseId,int pageIndex,int pageSize){
        List<TheKhoDong> all = getTheKho(itemId, facilityId, warehouseId);
        int safeSize = Math.max(1, pageSize);
        int from = Math.min(Math.max(0, (Math.max(1, pageIndex) - 1) * safeSize), all.size());
        int to = Math.min(from + safeSize, all.size());
        return new TheKhoPhanTrang(all.subList(from, to), all.size());
    }
    default List<DonThuocChoCap> getDanhSachDonThuoc(int facilityId,LocalDateTime from,LocalDateTime to){return List.of();}
    default List<DonThuocChoCap> getDanhSachDonThuoc(int facilityId,LocalDateTime from,LocalDateTime to,NgayLoc dateField){return getDanhSachDonThuoc(facilityId,from,to);}
    default List<PhieuChiTietDong> getChiTietPhieu(String ticketType,int ticketId,int facilityId){return List.of();}
    default Optional<PhieuChiTietDayDu> getChiTietDayDuPhieu(String ticketType,int ticketId,int facilityId){return Optional.empty();}
    List<Phieu> getDanhSachPhieu(int facilityId,LocalDateTime from,LocalDateTime to);
    default List<Phieu> getDanhSachPhieu(int facilityId,LocalDateTime from,LocalDateTime to,NgayLoc dateField){return getDanhSachPhieu(facilityId,from,to);}
    Bang getDanhSachGiaoDichThuocVatTu(DanhSach type,int facilityId,Integer warehouseId,LocalDateTime from,LocalDateTime to);
}
