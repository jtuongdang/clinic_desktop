package vn.clinicmanagement.application.inventory.ports;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
public interface NhaThuocDanhSachReadConnection {
    enum DanhSach { THUOC_TRONG_KHO, PHIEU_XUAT_LE, DU_TRU_THUOC }
    enum NgayLoc { TONG_HOP, NGAY_TAO, NGAY_NHAP_XUAT }
    record Phieu(int id,String loai,String ma,String trangThai,LocalDateTime thoiDiemTao,LocalDateTime ngay,
                 LocalDateTime thoiDiemHuy,String nguoiHuy,int idKho,String kho,String dichDen,
                 String loaiChiTiet,BigDecimal soTien) {}
    record DonThuocChoCap(int id,String ma,String trangThai,LocalDateTime thoiDiemTao,LocalDateTime ngay,
                          Integer idKho,String kho,String tenBenhNhan,String tenBacSi,
                          String maLuotKham,BigDecimal tongSoTien,boolean daThanhToan) {
        public DonThuocChoCap(int id,String code,String status,LocalDateTime createdAt,LocalDateTime date,
                              Integer warehouseId,String warehouse,String patientName,String doctorName,
                              String visitCode,BigDecimal totalAmount) {
            this(id,code,status,createdAt,date,warehouseId,warehouse,patientName,doctorName,visitCode,totalAmount,false);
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
    default List<Thuoc> layDanhMucThuoc(int facilityId,Integer warehouseId){return List.of();}
    default void luuThongTinThuoc(Thuoc drug,int facilityId,Integer warehouseId,int employeeId){throw new UnsupportedOperationException("Chưa kết nối lưu thông tin thuốc.");}
    default void luuBieuMauThuoc(Thuoc drug,Map<String,String> fields,int facilityId,int employeeId){throw new UnsupportedOperationException("Chưa kết nối lưu biểu mẫu thuốc.");}
    default void capNhatBieuMauThuoc(int itemId,Thuoc drug,Map<String,String> fields,int facilityId,int employeeId){luuBieuMauThuoc(drug,fields,facilityId,employeeId);}
    default Map<String,String> layBieuMauThuoc(int itemId,int facilityId){return Map.of();}
    default Map<String,String> layDuLieuThuocDayDu(int itemId,int facilityId){return layBieuMauThuoc(itemId,facilityId);}
    default void capNhatTrangThaiThuoc(int itemId,boolean active,int facilityId,int employeeId){throw new UnsupportedOperationException("Chưa kết nối khóa/mở khóa thuốc.");}
    default List<TheKhoDong> layTheKho(int itemId,int facilityId,Integer warehouseId){return List.of();}
    default List<DonThuocChoCap> layDanhSachDonThuoc(int facilityId,LocalDateTime from,LocalDateTime to){return List.of();}
    default List<DonThuocChoCap> layDanhSachDonThuoc(int facilityId,LocalDateTime from,LocalDateTime to,NgayLoc dateField){return layDanhSachDonThuoc(facilityId,from,to);}
    default List<PhieuChiTietDong> layChiTietPhieu(String ticketType,int ticketId,int facilityId){return List.of();}
    default Optional<PhieuChiTietDayDu> layChiTietDayDuPhieu(String ticketType,int ticketId,int facilityId){return Optional.empty();}
    List<Phieu> layDanhSachPhieu(int facilityId,LocalDateTime from,LocalDateTime to);
    default List<Phieu> layDanhSachPhieu(int facilityId,LocalDateTime from,LocalDateTime to,NgayLoc dateField){return layDanhSachPhieu(facilityId,from,to);}
    Bang layDanhSachGiaoDichThuocVatTu(DanhSach type,int facilityId,Integer warehouseId,LocalDateTime from,LocalDateTime to);
}
