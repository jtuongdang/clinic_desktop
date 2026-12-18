package vn.clinicmanagement.desktop.modules.reports;

import vn.clinicmanagement.application.reports.print.BaoCaoMau;

import vn.clinicmanagement.desktop.core.base.CoSoManHinhDesktop;
import vn.clinicmanagement.desktop.modules.reports.catalog.*;
import vn.clinicmanagement.desktop.modules.reports.components.*;
import vn.clinicmanagement.desktop.core.session.PhienVongDoiDichVu;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.reports.print.BaoCaoPhieuTaiChinhDichVu;
import vn.clinicmanagement.application.reports.ports.PhieuBaoCaoReadConnection.Loai;
import vn.clinicmanagement.infrastructure.persistence.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.identity.NhanVienRepository;
import vn.clinicmanagement.infrastructure.persistence.system.HeThongRepository;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.reports.ports.PhieuBaoCaoReadConnection;
import vn.clinicmanagement.application.reports.ports.PhieuBaoCaoReadConnection.TruyVan;
import vn.clinicmanagement.infrastructure.persistence.reports.PhieuBaoCaoRepository;
import javax.swing.*;
import java.awt.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.time.format.*;
import java.util.List;
import java.util.*;
import java.util.function.Supplier;
import static vn.clinicmanagement.desktop.modules.reports.components.PhieuBaoCaoMoHinh.safe;

/** Catalog stays in place; report data expands below its right-hand table. */
public final class DanhSachBaoCaoManHinh extends CoSoManHinhDesktop {
    public static final String TIEU_DE = "Danh Sách Báo Cáo";
    private static final DateTimeFormatter NGAY_THANH_VIEN2=DateTimeFormatter.ofPattern("HH:mm dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);
    private final DanhMucMauBaoCaoManHinh cmpBaoCaoDanhSachBaoCaoDanhMuc2;
    private final DuLieuBaoCaoKhung cmpBaoCaoDanhSachBaoCaoDuLieu;
    private BaoCaoThongKeManHinh cmpBaoCaoDanhSachBaoCaoThongKe;
    // Tạo live
    public static DanhSachBaoCaoManHinh createLive(PhienVongDoiDichVu lifecycle) {
        var nguonKetNoi = new JdbcConnectionProvider(new JdbcGiaoDichQuanLy());
        var truyCap = new PhanQuyenDichVu(lifecycle,
                new NhanVienRepository(nguonKetNoi), new HeThongRepository(nguonKetNoi));
        var cacBaoCao = new PhieuBaoCaoRepository();
        return new DanhSachBaoCaoManHinh(new BaoCaoDanhMucLuuTru(), cacBaoCao,
                new BaoCaoPhieuTaiChinhDichVu(cacBaoCao, truyCap::evaluate),
                () -> lifecycle.currentAuthorizationContext().orElse(null));
    }

    public DanhSachBaoCaoManHinh(BaoCaoDanhMucLuuTru store, PhieuBaoCaoReadConnection source,
                               BaoCaoPhieuTaiChinhDichVu financialReports,
                               Supplier<PhanQuyenNguCanh> authorization) {
        super("reports", TIEU_DE,"");
        cmpBaoCaoDanhSachBaoCaoDanhMuc2=new DanhMucMauBaoCaoManHinh(store,this::moBaoCaoThongKeTaiCho);
        cmpBaoCaoDanhSachBaoCaoDuLieu=new DuLieuBaoCaoKhung(source,financialReports,authorization,this::thuGonBaoCaoDanhSachDuLieu);
        cmpBaoCaoDanhSachBaoCaoDanhMuc2.setReportOpener(this::moBaoCaoDanhSachBaoCaoDaChon);add(cmpBaoCaoDanhSachBaoCaoDanhMuc2,BorderLayout.CENTER);
    }
    // Mở báo cáo
    public void moBaoCaoDanhSachBaoCaoDaChon(BaoCaoMau report){
        if(cmpBaoCaoDanhSachBaoCaoThongKe!=null){cmpBaoCaoDanhSachBaoCaoThongKe.onHide();cmpBaoCaoDanhSachBaoCaoThongKe=null;}
        cmpBaoCaoDanhSachBaoCaoDanhMuc2.getCatalogUi().showDetails(cmpBaoCaoDanhSachBaoCaoDuLieu);
        cmpBaoCaoDanhSachBaoCaoDuLieu.moBaoCaoDuLieuTheoMau(report);
    }
    // Xử lý thu gọn dữ liệu
    public void thuGonBaoCaoDanhSachDuLieu(){cmpBaoCaoDanhSachBaoCaoDuLieu.cancelLoading();if(cmpBaoCaoDanhSachBaoCaoThongKe!=null){cmpBaoCaoDanhSachBaoCaoThongKe.onHide();cmpBaoCaoDanhSachBaoCaoThongKe=null;}cmpBaoCaoDanhSachBaoCaoDanhMuc2.getCatalogUi().hideDetails();}
    // Hiển thị statistics nội tuyến
    public void moBaoCaoThongKeTaiCho(){
        cmpBaoCaoDanhSachBaoCaoDuLieu.cancelLoading();if(cmpBaoCaoDanhSachBaoCaoThongKe==null)cmpBaoCaoDanhSachBaoCaoThongKe=BaoCaoThongKeManHinh.createLive();
        cmpBaoCaoDanhSachBaoCaoDanhMuc2.getCatalogUi().showDetails(cmpBaoCaoDanhSachBaoCaoThongKe.createInlinePreview(this::thuGonBaoCaoDanhSachDuLieu));cmpBaoCaoDanhSachBaoCaoThongKe.taiBaoCaoThongKeTheoDieuKien();
    }
    // Lấy danh mục giao diện
    @Override public void refreshData(){if(cmpBaoCaoDanhSachBaoCaoDanhMuc2.getCatalogUi().isDetailsVisible()){if(cmpBaoCaoDanhSachBaoCaoThongKe!=null)cmpBaoCaoDanhSachBaoCaoThongKe.refreshData();else cmpBaoCaoDanhSachBaoCaoDuLieu.taiLaiBaoCaoDuLieuTheoKhoangNgay();}else cmpBaoCaoDanhSachBaoCaoDanhMuc2.refreshData();}
    @Override public void onShow(){} // Catalog is loaded once; preserve scroll, selection, filters and open detail on tab activation.
    @Override public void onHide(){cmpBaoCaoDanhSachBaoCaoDuLieu.cancelLoading();if(cmpBaoCaoDanhSachBaoCaoThongKe!=null)cmpBaoCaoDanhSachBaoCaoThongKe.onHide();}
    @Override public boolean canClose(){return cmpBaoCaoDanhSachBaoCaoDanhMuc2.canClose();}
    public BaoCaoDanhMucBoCuc getCatalogUi(){return cmpBaoCaoDanhSachBaoCaoDanhMuc2.getCatalogUi();}
    // Lấy danh mục mô hình dữ liệu
    public BaoCaoDanhMucMoHinh getCatalogModel(){return cmpBaoCaoDanhSachBaoCaoDanhMuc2.getCatalogModel();}
    // Lấy dữ liệu khung
    public DuLieuBaoCaoKhung getDataPanel(){return cmpBaoCaoDanhSachBaoCaoDuLieu;}
    // Kiểm tra xem có phải đang tải
    public boolean isLoading(){return cmpBaoCaoDanhSachBaoCaoDuLieu.isLoading();}
    // Phân tích khoảng thời gian
    public static TruyVan parseRange(String from,String to,PhanQuyenNguCanh auth){
        return parseRange(from, to, auth, null);
    }

    // Phân tích khoảng thời gian
    public static TruyVan parseRange(String from, String to, PhanQuyenNguCanh auth, Loai type) {
        boolean taiChinh = BaoCaoPhieuTaiChinhDichVu.hoTro(type);
        if(auth==null||!auth.isValid())throw new IllegalArgumentException("Phiên đăng nhập không hợp lệ. Vui lòng đăng nhập lại.");
        if(!taiChinh&&!Set.of("ADMIN","DIRECTOR","DOCTOR").contains(auth.maVaiTro()))throw new IllegalArgumentException("Tài khoản không có quyền xem báo cáo phiếu.");
        LocalDateTime batDau,ketThuc;try{batDau=LocalDateTime.parse(from.strip(),NGAY_THANH_VIEN2);ketThuc=LocalDateTime.parse(to.strip(),NGAY_THANH_VIEN2);}catch(DateTimeException ex){throw new IllegalArgumentException("Nhập ngày theo định dạng HH:mm dd/MM/yyyy.");}
        if(ketThuc.isBefore(batDau))throw new IllegalArgumentException("Đến ngày không được trước từ ngày.");
        return new TruyVan(batDau,ketThuc.plusMinutes(1),auth.idCoSo(),taiChinh||"DOCTOR".equals(auth.maVaiTro())?auth.idKhoa():null);
    }
    public record VisibleCsv(List<String> columns, List<List<String>> rows) {
        // Ghi
        public void write(Path destination) throws java.io.IOException {
            writeCsv(destination, columns, rows);
        }
    }

    // Xử lý capture hiển thị file CSV
    public static VisibleCsv captureVisibleCsv(JTable tblBaoCaoDanhSachBaoCaoBang) {
        List<String> cacCot = new ArrayList<>();
        for (int cot = 0; cot < tblBaoCaoDanhSachBaoCaoBang.getColumnCount(); cot++) {
            cacCot.add(tblBaoCaoDanhSachBaoCaoBang.getColumnName(cot));
        }
        List<List<String>> cacDong = new ArrayList<>();
        for (int chiSo = 0; chiSo < tblBaoCaoDanhSachBaoCaoBang.getRowCount(); chiSo++) {
            List<String> dong = new ArrayList<>();
            for (int cot = 0; cot < tblBaoCaoDanhSachBaoCaoBang.getColumnCount(); cot++) {
                dong.add(Objects.toString(tblBaoCaoDanhSachBaoCaoBang.getValueAt(chiSo, cot), ""));
            }
            cacDong.add(List.copyOf(dong));
        }
        return new VisibleCsv(List.copyOf(cacCot), List.copyOf(cacDong));
    }

    // Ghi file CSV
    public static void writeCsv(Path destination,List<String> columns,List<List<String>> rows)throws java.io.IOException{
        Path cha=destination.toAbsolutePath().getParent();Path tam=Files.createTempFile(cha,"report-tickets-",".csv");try{try(var dauRa=Files.newBufferedWriter(tam,StandardCharsets.UTF_8)){dauRa.write('\ufeff');dauRa.write(columns.stream().map(DanhSachBaoCaoManHinh::csvCell).collect(java.util.stream.Collectors.joining(",")));dauRa.newLine();for(var dong:rows){dauRa.write(dong.stream().map(DanhSachBaoCaoManHinh::csvCell).collect(java.util.stream.Collectors.joining(",")));dauRa.newLine();}}Files.move(tam,destination,StandardCopyOption.REPLACE_EXISTING);}finally{Files.deleteIfExists(tam);}}
    // Xử lý file CSV ô
    private static String csvCell(String value){String vanBan=safe(value);String batDau=vanBan.stripLeading();if(!batDau.isEmpty()&&"=+-@".indexOf(batDau.charAt(0))>=0)vanBan="'"+vanBan;return "\""+vanBan.replace("\"","\"\"")+"\"";}
}
