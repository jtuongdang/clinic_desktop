package vn.clinicmanagement.desktop.modules.billing.khambenh;

import vn.clinicmanagement.application.billing.dto.HoaDonDTO;
import vn.clinicmanagement.application.billing.interfaces.IDuLieuThanhToanDichVuRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

public record ThanhToanKhamBenhDuLieu(String patientName,String patientCode,String birthYear,String age,
        String gender,String address,String insuranceNumber,int insuranceRate,String insuranceRemaining,
        String visitCode,HoaDonDTO invoice,List<Dong> rows,Map<Integer,String> collectors,String message,String subject) {
    public ThanhToanKhamBenhDuLieu(String patientName,String patientCode,String birthYear,String age,
            String gender,String address,String insuranceNumber,int insuranceRate,String insuranceRemaining,
            String visitCode,HoaDonDTO invoice,List<Dong> rows,Map<Integer,String> collectors,String message){
        this(patientName,patientCode,birthYear,age,gender,address,insuranceNumber,insuranceRate,insuranceRemaining,
                visitCode,invoice,rows,collectors,message,safe(insuranceNumber).isEmpty()?"Viện phí":"BHYT");
    }
    public ThanhToanKhamBenhDuLieu {rows=rows==null?List.of():List.copyOf(rows);collectors=collectors==null?Map.of():Map.copyOf(collectors);}
    public record Dong(int id,LocalDateTime orderedAt,String equivalentCode,String description,String serviceType,
            String subject,String paymentSource,BigDecimal insurancePrice,String unit,BigDecimal quantity,
            BigDecimal unitPrice,BigDecimal amount,String category,String department,String doctor,boolean confirmed,
            String payerCode,BigDecimal catalogServicePrice,BigDecimal insuranceAmount,BigDecimal discountAmount,BigDecimal patientAmount) {
        public Dong(int id,LocalDateTime orderedAt,String equivalentCode,String description,String serviceType,
                String subject,String paymentSource,BigDecimal insurancePrice,String unit,BigDecimal quantity,
                BigDecimal unitPrice,BigDecimal amount,String category,String department,String doctor,boolean confirmed) {
            this(id,orderedAt,equivalentCode,description,serviceType,subject,paymentSource,insurancePrice,unit,quantity,
                    unitPrice,amount,category,department,doctor,confirmed,"THU_PHI",unitPrice,BigDecimal.ZERO,BigDecimal.ZERO,amount);
        }
    }
    // Ánh xạ các dòng
    public static List<Dong> mapRows(HoaDonDTO invoice,Map<Integer,IDuLieuThanhToanDichVuRepository.NguonDong> sources){
        return mapRows(invoice,sources,"");
    }
    // Ánh xạ các dòng
    public static List<Dong> mapRows(HoaDonDTO invoice,Map<Integer,IDuLieuThanhToanDichVuRepository.NguonDong> sources,String visitSubject){
        if(invoice==null||invoice.cacDong()==null)return List.of();List<Dong> cacDong=new ArrayList<>();
        boolean banThanThanhToan=List.of("THU_PHI","VIEN_PHI","THU PHÍ","VIỆN PHÍ").contains(safe(visitSubject).toUpperCase(Locale.ROOT));
        boolean paid = invoice.trangThai() == vn.clinicmanagement.domain.common.enums.TrangThaiHoaDon.DA_THANH_TOAN;
        for(var dongChiTiet:invoice.cacDong()){
            var s=sources.get(dongChiTiet.id());String danhMuc=category(s!=null?s.phanLoai():dongChiTiet.loaiMatHang());
            String thoBenChiTra=safe(dongChiTiet.loaiBenTra()).toUpperCase(Locale.ROOT);
            String doiTuong;
            String thanhToanNguon;
            if(!thoBenChiTra.isEmpty()){
                switch(thoBenChiTra){
                    case "BHYT" -> {
                        doiTuong="BHYT";
                        thanhToanNguon=dongChiTiet.tyLeMucHuong()>0?"Quỹ BHYT ("+dongChiTiet.tyLeMucHuong()+"%)":"Quỹ BHYT / Đồng chi trả";
                    }
                    case "BHYT_DICH_VU" -> {
                        doiTuong="BHYT + Dịch vụ";
                        thanhToanNguon=dongChiTiet.tyLeMucHuong()>0?"Quỹ BHYT ("+dongChiTiet.tyLeMucHuong()+"%) + BN tự trả":"Quỹ BHYT + BN tự trả chênh lệch";
                    }
                    case "MIEN_PHI" -> {
                        doiTuong="Miễn phí";
                        thanhToanNguon="Miễn giảm dịch vụ";
                    }
                    default -> {
                        doiTuong="Thu phí";
                        thanhToanNguon="Bệnh nhân tự trả";
                    }
                }
            }else{
                doiTuong=banThanThanhToan?"Thu phí":"Chưa phân bổ";
                thanhToanNguon=banThanThanhToan?"Bệnh nhân tự trả":"Quỹ BHYT / Đồng chi trả";
            }
            String nhanDichVu="Thăm khám".equals(danhMuc)?"Khám bệnh":danhMuc;
            BigDecimal giaCatBaoHiem = s != null && s.giaBaoHiemDanhMuc() != null
                    ? s.giaBaoHiemDanhMuc()
                    : (dongChiTiet.giaBaoHiem() != null && dongChiTiet.giaBaoHiem().signum() > 0 ? dongChiTiet.giaBaoHiem() : null);
            BigDecimal giaCatDichVu = s != null && s.giaDichVuDanhMuc() != null && s.giaDichVuDanhMuc().signum() > 0
                    ? s.giaDichVuDanhMuc()
                    : dongChiTiet.donGia();
            cacDong.add(new Dong(dongChiTiet.id(),s==null?null:s.thoiDiemChiDinh(),s==null?"":s.maTuongDuong(),dongChiTiet.moTa(),
                    nhanDichVu,doiTuong,thanhToanNguon,giaCatBaoHiem,
                    s==null?"":s.donVi(),dongChiTiet.soLuong(),dongChiTiet.donGia(),dongChiTiet.thanhTienDong(),danhMuc,
                    s==null?"":s.khoa(),s==null?"":s.bacSi(),paid,
                    thoBenChiTra.isEmpty()?"THU_PHI":thoBenChiTra,giaCatDichVu,
                    zero(dongChiTiet.soTienBaoHiem()),zero(dongChiTiet.soTienGiamGia()),zero(dongChiTiet.soTienBenhNhan())));
        }return List.copyOf(cacDong);
    }
    // Xử lý nhóm danh mục
    static String category(String type){return switch(safe(type).toUpperCase(Locale.ROOT)){
        case "KHAM","KHAM_BENH","DICH_VU_KHAM"->"Thăm khám";
        case "XET_NGHIEM"->"Xét nghiệm";
        case "CDHA","CHAN_DOAN_HINH_ANH"->"Chẩn đoán hình ảnh";
        case "THUOC"->"Thuốc";
        case "DON_THUOC"->"Thuốc/Vật tư";
        case "VAT_TU"->"Vật tư";
        case "PHAU_THUAT","THU_THUAT"->"Phẫu thuật";
        default->"Dịch vụ khác";};}
    // Lấy giá trị an toàn
    static String safe(String s){return s==null?"":s.trim();}
    // Xử lý bằng không
    static BigDecimal zero(BigDecimal n){return n==null?BigDecimal.ZERO:n;}
}
