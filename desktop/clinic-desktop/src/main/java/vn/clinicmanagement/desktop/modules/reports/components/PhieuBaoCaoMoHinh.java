package vn.clinicmanagement.desktop.modules.reports.components;

import vn.clinicmanagement.application.reports.interfaces.IPhieuBaoCaoRepository.*;
import javax.swing.table.AbstractTableModel;
import java.math.BigDecimal;
import java.text.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Predicate;

/** Presentation only: translates stored state and keeps identity independent of displayed row numbers. */
public final class PhieuBaoCaoMoHinh extends AbstractTableModel {
    public enum NhomTrangThai {PENDING("Đang xử lý"),DONE("Đã hoàn thành"),CANCELLED("Đã hủy");private final String tieuDeThanhVien;NhomTrangThai(String title){this.tieuDeThanhVien=title;}public String title(){return tieuDeThanhVien;}}
    private static final String[] CAC_COT={"Trạng thái","Ngày phiếu","Mã phiếu","Loại phiếu","Mã bệnh nhân","Họ tên bệnh nhân","Khoa / Phòng","Người lập / Bác sĩ","Thành tiền"};
    private static final DateTimeFormatter NGAY_THANH_VIEN2=DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    private List<Phieu> tatCaThanhVien=List.of(),hienThiThanhVien=List.of();
    private String tuKhoaThanhVien="",maThanhVien="";private NhomTrangThai trangThaiThanhVien;private Predicate<Phieu> nhanhThanhVien=row->true;
    // Xử lý thay thế
    public void replace(List<Phieu> rows){tatCaThanhVien=rows==null?List.of():List.copyOf(rows);apply();}
    // Lọc
    public void filter(String keyword,String code,NhomTrangThai state,Predicate<Phieu> branch){this.tuKhoaThanhVien=normalize(keyword);this.maThanhVien=normalize(code);this.trangThaiThanhVien=state;this.nhanhThanhVien=branch;apply();}
    // Áp dụng
    private void apply(){hienThiThanhVien=tatCaThanhVien.stream().filter(nhanhThanhVien).filter(row->trangThaiThanhVien==null||state(row.trangThai())==trangThaiThanhVien).filter(row->maThanhVien.isEmpty()||normalize(row.ma()).contains(maThanhVien)).filter(row->tuKhoaThanhVien.isEmpty()||normalize(safe(row.tenBenhNhan())+" "+safe(row.maBenhNhan())+" "+safe(row.ma())+" "+row.loai().title()+" "+safe(row.khoa())+" "+safe(row.nguoiTao())+" "+status(row.trangThai())).contains(tuKhoaThanhVien)).toList();fireTableDataChanged();}
    // Xử lý tất cả
    public List<Phieu> all(){return tatCaThanhVien;}public List<Phieu> visible(){return hienThiThanhVien;}public Phieu row(int row){return hienThiThanhVien.get(row);}
    // Lấy giá trị an toàn
    @Override public int getRowCount(){return hienThiThanhVien.size();}@Override public int getColumnCount(){return CAC_COT.length;}@Override public String getColumnName(int col){return CAC_COT[col];}
    @Override public Object getValueAt(int row,int col){Phieu p=hienThiThanhVien.get(row);return switch(col){case 0->status(p.trangThai());case 1->p.ngay()==null?"":p.ngay().format(NGAY_THANH_VIEN2);case 2->safe(p.ma());case 3->p.loai().title();case 4->safe(p.maBenhNhan());case 5->safe(p.tenBenhNhan());case 6->safe(p.khoa());case 7->safe(p.nguoiTao());case 8->money(p.soTien());default->"";};}
    public static String safe(String s){return s==null?"":s;}
    // Chuẩn hóa
    public static String normalize(String s){return Normalizer.normalize(safe(s),Normalizer.Form.NFD).replaceAll("\\p{M}","").replace('đ','d').replace('Đ','D').toLowerCase(Locale.ROOT).strip();}
    // Xử lý tiền
    public static String money(BigDecimal n){return n==null?"—":new DecimalFormat("#,##0.##",DecimalFormatSymbols.getInstance(Locale.US)).format(n)+"đ";}
    // Xử lý trạng thái
    public static NhomTrangThai state(String code){String s=safe(code).toUpperCase(Locale.ROOT);if(Set.of("DA_HUY","HUY","CANCELLED").contains(s))return NhomTrangThai.CANCELLED;if(Set.of("HOAN_THANH","HOAN_TAT","DA_THANH_TOAN","DA_CAP_PHAT","DA_PHAT_HET","DA_XUAT_HET","DA_CO_KET_QUA","DA_DUYET_KET_QUA","DA_KHAM","DA_TRA_KET_QUA").contains(s))return NhomTrangThai.DONE;return NhomTrangThai.PENDING;}
    // Xử lý trạng thái
    public static String status(String code){return switch(safe(code).toUpperCase(Locale.ROOT)){
        case "HOAN_THANH","HOAN_TAT"->"Hoàn thành";case "DA_HUY","HUY"->"Đã hủy";case "CHO_KHAM"->"Chờ khám";case "DANG_KHAM"->"Đang khám";case "CHO_CLS"->"Chờ cận lâm sàng";case "KET_LUAN"->"Kết luận";
        case "CHO_THANH_TOAN"->"Chờ thanh toán";case "DA_THANH_TOAN"->"Đã thanh toán";case "THANH_TOAN_MOT_PHAN"->"Thanh toán một phần";
        case "TAM","NHAP"->"Bản nháp";case "DA_KE"->"Đã kê đơn";case "DA_DUYET"->"Đã duyệt";case "DA_XUAT_HET"->"Đã xuất hết";case "CHO_CAP_PHAT"->"Chờ cấp phát";case "DA_CAP_PHAT","DA_PHAT_HET"->"Đã cấp phát";
        case "DA_CHI_DINH"->"Đã chỉ định";case "DA_TIEP_NHAN"->"Đã tiếp nhận";case "CHO_KET_QUA"->"Chờ kết quả";case "DA_CO_KET_QUA"->"Đã có kết quả";case "DA_DUYET_KET_QUA"->"Đã duyệt kết quả";case "DA_TRA_KET_QUA"->"Đã trả kết quả";
        case "CHO_XAC_NHAN"->"Chờ xác nhận";case "DA_XAC_NHAN"->"Đã xác nhận";case "DA_DEN"->"Đã đến";case "DA_KHAM"->"Đã khám";case "KHONG_DEN"->"Không đến";
        case "CHO_VE_TOA"->"Cho về, kê toa";case "NHAP_VIEN"->"Nhập viện";case "CHUYEN_VIEN"->"Chuyển viện";case "HEN_TAI_KHAM"->"Hẹn tái khám";
        default->{String vanBan=safe(code).replace('_',' ').toLowerCase(Locale.ROOT);yield vanBan.isBlank()?"Chưa xác định":Character.toUpperCase(vanBan.charAt(0))+vanBan.substring(1);}};}
}
