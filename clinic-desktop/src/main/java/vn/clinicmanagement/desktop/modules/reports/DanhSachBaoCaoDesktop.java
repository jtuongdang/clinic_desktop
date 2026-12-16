package vn.clinicmanagement.desktop.modules.reports;

import vn.clinicmanagement.application.reports.BaoCaoMau;

import vn.clinicmanagement.desktop.core.base.CoSoManHinhDesktop;
import vn.clinicmanagement.desktop.modules.reports.catalog.*;
import vn.clinicmanagement.desktop.modules.reports.components.*;
import vn.clinicmanagement.desktop.core.session.PhienVongDoiDichVu;
import vn.clinicmanagement.application.authorization.PhanQuyenDichVu;
import vn.clinicmanagement.application.reports.BaoCaoPhieuTaiChinhDichVu;
import vn.clinicmanagement.application.reports.PhieuBaoCaoReadConnection.Loai;
import vn.clinicmanagement.infrastructure.persistence.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.identity.NhanVienRepository;
import vn.clinicmanagement.infrastructure.persistence.system.HeThongRepository;
import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.reports.PhieuBaoCaoReadConnection;
import vn.clinicmanagement.application.reports.PhieuBaoCaoReadConnection.TruyVan;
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
public final class DanhSachBaoCaoDesktop extends CoSoManHinhDesktop {
    private static final DateTimeFormatter DATE=DateTimeFormatter.ofPattern("HH:mm dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);
    private final DanhMucMauBaoCaoDesktop catalog;
    private final BaoCaoDuLieuNoiTuyenDesktop data;
    private PhongKhamBaoCaoDesktop statistics;
    // Tạo live
    public static DanhSachBaoCaoDesktop createLive(PhienVongDoiDichVu lifecycle) {
        var connections = new JdbcConnectionProvider(new JdbcGiaoDichQuanLy());
        var access = new PhanQuyenDichVu(lifecycle,
                new NhanVienRepository(connections), new HeThongRepository(connections));
        var reports = new PhieuBaoCaoRepository();
        return new DanhSachBaoCaoDesktop(new BaoCaoDanhMucLuuTru(), reports,
                new BaoCaoPhieuTaiChinhDichVu(reports, access::evaluate),
                () -> lifecycle.currentAuthorizationContext().orElse(null));
    }

    public DanhSachBaoCaoDesktop(BaoCaoDanhMucLuuTru store, PhieuBaoCaoReadConnection source,
                               BaoCaoPhieuTaiChinhDichVu financialReports,
                               Supplier<PhanQuyenNguCanh> authorization) {
        super("reports","Danh Sách Báo Cáo","");
        catalog=new DanhMucMauBaoCaoDesktop(store,this::showStatisticsInline);
        data=new BaoCaoDuLieuNoiTuyenDesktop(source,financialReports,authorization,this::collapseData);
        catalog.setReportOpener(this::openReport);add(catalog,BorderLayout.CENTER);
    }
    // Mở báo cáo
    public void openReport(BaoCaoMau report){
        if(statistics!=null){statistics.onHide();statistics=null;}
        catalog.getCatalogUi().showDetails(data);
        data.openReport(report);
    }
    // Xử lý thu gọn dữ liệu
    public void collapseData(){data.cancelLoading();if(statistics!=null){statistics.onHide();statistics=null;}catalog.getCatalogUi().hideDetails();}
    // Hiển thị statistics nội tuyến
    public void showStatisticsInline(){
        data.cancelLoading();if(statistics==null)statistics=PhongKhamBaoCaoDesktop.createLive();
        catalog.getCatalogUi().showDetails(statistics.createInlinePreview(this::collapseData));statistics.executeReportQuery();
    }
    // Lấy danh mục giao diện
    @Override public void refreshData(){if(catalog.getCatalogUi().isDetailsVisible()){if(statistics!=null)statistics.refreshData();else data.reload();}else catalog.refreshData();}
    @Override public void onShow(){} // Catalog is loaded once; preserve scroll, selection, filters and open detail on tab activation.
    @Override public void onHide(){data.cancelLoading();if(statistics!=null)statistics.onHide();}
    @Override public boolean canClose(){return catalog.canClose();}
    public BaoCaoDanhMucBoCuc getCatalogUi(){return catalog.getCatalogUi();}
    // Lấy danh mục mô hình dữ liệu
    public BaoCaoDanhMucMoHinh getCatalogModel(){return catalog.getCatalogModel();}
    // Lấy dữ liệu khung
    public BaoCaoDuLieuNoiTuyenDesktop getDataPanel(){return data;}
    // Kiểm tra xem có phải đang tải
    public boolean isLoading(){return data.isLoading();}
    // Phân tích khoảng thời gian
    public static TruyVan parseRange(String from,String to,PhanQuyenNguCanh auth){
        return parseRange(from, to, auth, null);
    }

    // Phân tích khoảng thời gian
    public static TruyVan parseRange(String from, String to, PhanQuyenNguCanh auth, Loai type) {
        boolean financial = BaoCaoPhieuTaiChinhDichVu.hoTro(type);
        if(auth==null||!auth.isValid())throw new IllegalArgumentException("Phiên đăng nhập không hợp lệ. Vui lòng đăng nhập lại.");
        if(!financial&&!Set.of("ADMIN","DIRECTOR","DOCTOR").contains(auth.roleCode()))throw new IllegalArgumentException("Tài khoản không có quyền xem báo cáo phiếu.");
        LocalDateTime start,end;try{start=LocalDateTime.parse(from.strip(),DATE);end=LocalDateTime.parse(to.strip(),DATE);}catch(DateTimeException ex){throw new IllegalArgumentException("Nhập ngày theo định dạng HH:mm dd/MM/yyyy.");}
        if(end.isBefore(start))throw new IllegalArgumentException("Đến ngày không được trước từ ngày.");
        return new TruyVan(start,end.plusMinutes(1),auth.facilityId(),financial||"DOCTOR".equals(auth.roleCode())?auth.departmentId():null);
    }
    public record VisibleCsv(List<String> columns, List<List<String>> rows) {
        // Ghi
        public void write(Path destination) throws java.io.IOException {
            writeCsv(destination, columns, rows);
        }
    }

    // Xử lý capture hiển thị file CSV
    public static VisibleCsv captureVisibleCsv(JTable table) {
        List<String> columns = new ArrayList<>();
        for (int column = 0; column < table.getColumnCount(); column++) {
            columns.add(table.getColumnName(column));
        }
        List<List<String>> rows = new ArrayList<>();
        for (int index = 0; index < table.getRowCount(); index++) {
            List<String> row = new ArrayList<>();
            for (int column = 0; column < table.getColumnCount(); column++) {
                row.add(Objects.toString(table.getValueAt(index, column), ""));
            }
            rows.add(List.copyOf(row));
        }
        return new VisibleCsv(List.copyOf(columns), List.copyOf(rows));
    }

    // Ghi file CSV
    public static void writeCsv(Path destination,List<String> columns,List<List<String>> rows)throws java.io.IOException{
        Path parent=destination.toAbsolutePath().getParent();Path temporary=Files.createTempFile(parent,"report-tickets-",".csv");try{try(var out=Files.newBufferedWriter(temporary,StandardCharsets.UTF_8)){out.write('\ufeff');out.write(columns.stream().map(DanhSachBaoCaoDesktop::csvCell).collect(java.util.stream.Collectors.joining(",")));out.newLine();for(var row:rows){out.write(row.stream().map(DanhSachBaoCaoDesktop::csvCell).collect(java.util.stream.Collectors.joining(",")));out.newLine();}}Files.move(temporary,destination,StandardCopyOption.REPLACE_EXISTING);}finally{Files.deleteIfExists(temporary);}}
    // Xử lý file CSV ô
    private static String csvCell(String value){String text=safe(value);String start=text.stripLeading();if(!start.isEmpty()&&"=+-@".indexOf(start.charAt(0))>=0)text="'"+text;return "\""+text.replace("\"","\"\"")+"\"";}
}
