package vn.clinicmanagement.desktop.modules.billing.khambenh;

import vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop;

import vn.clinicmanagement.application.billing.handler.DuLieuThanhToanHandler;
import vn.clinicmanagement.infrastructure.handlers.UngDungHandlerFactory;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.vienphi.hoadon.HoaDonRepository;
import vn.clinicmanagement.infrastructure.persistence.vienphi.thanhtoan.DuLieuThanhToanDichVuRepository;
import vn.clinicmanagement.infrastructure.persistence.vienphi.thanhtoan.ThongTinVienPhiTheoLuotKhamRepository;
import vn.clinicmanagement.application.billing.dto.HoaDonDTO;
import vn.clinicmanagement.application.billing.interfaces.IDuLieuThanhToanDichVuRepository;
import vn.clinicmanagement.application.billing.interfaces.IThongTinVienPhiTheoLuotKhamRepository;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.billing.get.GetHoaDonTheoLuotKhamQuery;
import vn.clinicmanagement.application.billing.payer.ChangeChiTietHoaDonDoiTuongBienNhan;
import vn.clinicmanagement.application.billing.payer.ChangeChiTietHoaDonDoiTuongCommand;
import vn.clinicmanagement.application.billing.payer.ChangeChiTietHoaDonDoiTuongHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.desktop.modules.billing.VienPhiCompositionRoot;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhManHinh.AdminPatientItem;
import vn.clinicmanagement.infrastructure.persistence.khambenh.LuotKhamRepository;
import vn.clinicmanagement.infrastructure.persistence.hethong.KiemToanWriteRepository;
import java.math.BigDecimal;
import java.util.*;
import static vn.clinicmanagement.desktop.modules.billing.khambenh.ThanhToanKhamBenhDuLieu.*;

/** Loads the selected visit and executes per-line payer changes against the database. */
public final class ThanhToanKhamBenhNguonDuLieu {
    private ThanhToanKhamBenhNguonDuLieu() { }
    // Tải dữ liệu giao diện
    public static ThanhToanKhamBenhDuLieu load(AdminPatientItem patient,PhanQuyenNguCanh auth) {
        if(patient==null||patient.maLuotKhamThanhVien<=0)throw new IllegalArgumentException("Chọn lượt khám để xem thanh toán.");
        if(auth==null||!auth.isValid())throw new IllegalStateException("Phiên đăng nhập không hợp lệ.");
        var giaoDich=new JdbcGiaoDichQuanLy();var nhaCungCap=new JdbcConnectionProvider(giaoDich);
        var doc=new ThongTinVienPhiTheoLuotKhamRepository(nhaCungCap);
        var kiemToan=new KiemToanWriteRepository(nhaCungCap,SqlConnection::getConnection);
        var cacDichVu=VienPhiCompositionRoot.create(new HoaDonRepository(nhaCungCap),new LuotKhamRepository(nhaCungCap),kiemToan,giaoDich);
        if (!cacDichVu.getInvoiceByVisit().coQuyenXemLuotKham(patient.maLuotKhamThanhVien, auth)) {
            throw new SecurityException("Lượt khám ngoài phạm vi xem viện phí.");
        }
        var info=UngDungHandlerFactory.createVienPhiManHinhHandler(doc).getHoaDonTheoLuotKham(patient.maLuotKhamThanhVien,auth.idCoSo()).orElseThrow(()->new IllegalStateException("Không tìm thấy lượt khám tại cơ sở hiện tại."));
        var nguoiThucHien=new KiemToanTacNhanNguCanh(auth.idNhanVien(),auth.idVaiTro(),auth.maVaiTro(),auth.idCoSo(),auth.idKhoa(),NguoiDungPhien.getInstance().getWorkstationId(),UUID.randomUUID());
        return load(patient,auth,cacDichVu,new DuLieuThanhToanDichVuRepository(nhaCungCap),info,nguoiThucHien);
    }
    // Thay đổi payer
    public static KetQua<ChangeChiTietHoaDonDoiTuongBienNhan> changePayer(
            int invoiceId,int lineId,String targetPayerType,
            BigDecimal fallbackServicePrice,BigDecimal fallbackInsurancePrice,Integer overrideCoverageRate,
            PhanQuyenNguCanh auth){
        if(auth==null||!auth.isValid())return KetQua.failure("AUTH_INVALID","Phiên đăng nhập không hợp lệ.");
        var giaoDich=new JdbcGiaoDichQuanLy();var nhaCungCap=new JdbcConnectionProvider(giaoDich);
        var kiemToan=new KiemToanWriteRepository(nhaCungCap,SqlConnection::getConnection);
        var boXuLy=PhanQuyenDesktop.gan(new ChangeChiTietHoaDonDoiTuongHandler(
                new HoaDonRepository(nhaCungCap),
                new DuLieuThanhToanDichVuRepository(nhaCungCap),
                kiemToan,
                giaoDich
        ));
        var nguoiThucHien=new KiemToanTacNhanNguCanh(auth.idNhanVien(),auth.idVaiTro(),auth.maVaiTro(),auth.idCoSo(),auth.idKhoa(),NguoiDungPhien.getInstance().getWorkstationId(),UUID.randomUUID());
        return boXuLy.handle(new ChangeChiTietHoaDonDoiTuongCommand(
                invoiceId,lineId,targetPayerType,fallbackServicePrice,fallbackInsurancePrice,overrideCoverageRate,auth,nguoiThucHien));
    }
    // Tải dữ liệu giao diện
    static ThanhToanKhamBenhDuLieu load(AdminPatientItem patient,PhanQuyenNguCanh auth,VienPhiCompositionRoot.Services services,
            IDuLieuThanhToanDichVuRepository sources,IThongTinVienPhiTheoLuotKhamRepository.ThongTin info,KiemToanTacNhanNguCanh actor){
        var phanHoi=services.getInvoiceByVisit().handle(new GetHoaDonTheoLuotKhamQuery(patient.maLuotKhamThanhVien,auth,actor));
        HoaDonDTO hoaDon=null;String thongBao="";
        if(phanHoi.isSuccess())hoaDon=phanHoi.valueOrThrow();
        else {var loi=phanHoi.getError().orElse(null);if(loi==null||!"INVOICE_NOT_FOUND".equals(loi.ma()))throw new IllegalStateException(loi==null?"Không tải được hóa đơn.":loi.thongDiep());thongBao="Lượt khám chưa có hóa đơn.";}
        if(hoaDon!=null&&hoaDon.idCoSo()!=auth.idCoSo())throw new IllegalStateException("Hóa đơn không thuộc cơ sở hiện tại.");
        var cacDong=hoaDon==null?List.<Dong>of():mapRows(hoaDon,new DuLieuThanhToanHandler(sources).getHoaDonTheoMa(hoaDon.id(),patient.maLuotKhamThanhVien,auth.idCoSo()),info.doiTuong());
        var hoatDongThe=hoaDon==null?Optional.<IDuLieuThanhToanDichVuRepository.ThongTinBaoHiemBenhNhan>empty():new DuLieuThanhToanHandler(sources).getBaoHiemDangHoatDongCuaBenhNhan(hoaDon.idBenhNhan());
        String doiTuong=switch(safe(info.doiTuong()).toUpperCase(Locale.ROOT)){
            case "BHYT"->"BHYT";case "THU_PHI","VIEN_PHI"->"Viện phí";
            case "MIEN_PHI"->"Miễn phí";case "DICH_VU_YEU_CAU"->"Dịch vụ";case "UU_TIEN"->"Ưu tiên";default->safe(info.doiTuong());};
        String soBhyt=!safe(info.soTheBHYT()).isEmpty()?info.soTheBHYT():(hoatDongThe.map(IDuLieuThanhToanDichVuRepository.ThongTinBaoHiemBenhNhan::soBaoHiem).orElse(""));
        int tyLeBhyt=patient.tyLeBhytThanhVien>0?patient.tyLeBhytThanhVien:hoatDongThe.map(IDuLieuThanhToanDichVuRepository.ThongTinBaoHiemBenhNhan::mucHuong).orElse(0);
        var bhytExp=info.ngayHetHanBHYT()!=null?info.ngayHetHanBHYT():hoatDongThe.map(IDuLieuThanhToanDichVuRepository.ThongTinBaoHiemBenhNhan::ngayHetHan).orElse(null);
        boolean duocChiTra="BHYT".equals(doiTuong)||(hoaDon!=null&&hoaDon.soTienBaoHiemDaTra()!=null&&hoaDon.soTienBaoHiemDaTra().signum()>0);
        return new ThanhToanKhamBenhDuLieu(info.tenBenhNhan(),info.maBenhNhan(),info.ngaySinh()==null?safe(patient.namSinhThanhVien):String.valueOf(info.ngaySinh().getYear()),
                safe(patient.hangDoiTuoi),safe(info.gioiTinh()).isEmpty()?safe(patient.gioiTinhThanhVien):"NAM".equalsIgnoreCase(info.gioiTinh())||"M".equalsIgnoreCase(info.gioiTinh())?"Nam":"Nữ",info.diaChi(),soBhyt,
                tyLeBhyt,bhytExp==null?"":"Hạn thẻ: "+bhytExp,hoaDon==null?safe(patient.maHoaDonThanhVien):hoaDon.soHoaDon(),hoaDon,cacDong,info.nguoiLayMau(),thongBao,duocChiTra?"BHYT":doiTuong);
    }

    /** Xuất nội dung XML chuẩn QĐ 4210/QĐ-BYT cho lượt khám hiện tại. */
    public static String buildXml4210(ThanhToanKhamBenhDuLieu data) {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        sb.append("<GIAMDINHHS xmlns:xsd=\"http://www.w3.org/2001/XMLSchema\">\n");
        sb.append("  <THONGTINDONVI><MACSKCB>27002</MACSKCB></THONGTINDONVI>\n");
        sb.append("  <THONGTINHOSO>\n");
        sb.append("    <NGAYLAP>").append(java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.BASIC_ISO_DATE)).append("</NGAYLAP>\n");
        sb.append("    <SOLUONGHOSO>1</SOLUONGHOSO>\n");
        sb.append("    <DANHSACHHOSO><HOSO>\n");
        sb.append("      <TONG_HOP>\n");
        sb.append("        <MA_LK>").append(data.invoice() != null ? data.invoice().idLuotKham() : 0).append("</MA_LK>\n");
        sb.append("        <MA_BN>").append(escapeXml(data.patientCode())).append("</MA_BN>\n");
        sb.append("        <HO_TEN>").append(escapeXml(data.patientName())).append("</HO_TEN>\n");
        sb.append("        <MA_THE>").append(escapeXml(data.insuranceNumber())).append("</MA_THE>\n");
        sb.append("        <MUC_HUONG>").append(data.insuranceRate()).append("</MUC_HUONG>\n");
        sb.append("        <T_TONGCHI>").append(data.invoice() != null ? data.invoice().tongSoTien() : BigDecimal.ZERO).append("</T_TONGCHI>\n");
        sb.append("        <T_BHTT>").append(data.invoice() != null ? data.invoice().soTienBaoHiemDaTra() : BigDecimal.ZERO).append("</T_BHTT>\n");
        sb.append("        <T_BNTT>").append(data.invoice() != null ? data.invoice().soTienBenhNhanDaTra() : BigDecimal.ZERO).append("</T_BNTT>\n");
        sb.append("      </TONG_HOP>\n");
        sb.append("      <CHI_TIET_DVKT>\n");
        int stt = 1;
        for (Dong dong : data.rows()) {
            sb.append("        <DVKT>\n");
            sb.append("          <STT>").append(stt++).append("</STT>\n");
            sb.append("          <MA_DICH_VU>").append(escapeXml(dong.equivalentCode())).append("</MA_DICH_VU>\n");
            sb.append("          <TEN_DICH_VU>").append(escapeXml(dong.description())).append("</TEN_DICH_VU>\n");
            sb.append("          <DON_VI_TINH>").append(escapeXml(dong.unit())).append("</DON_VI_TINH>\n");
            sb.append("          <SO_LUONG>").append(dong.quantity() != null ? dong.quantity() : BigDecimal.ONE).append("</SO_LUONG>\n");
            sb.append("          <DON_GIA>").append(dong.unitPrice() != null ? dong.unitPrice() : BigDecimal.ZERO).append("</DON_GIA>\n");
            sb.append("          <THANH_TIEN>").append(dong.amount() != null ? dong.amount() : BigDecimal.ZERO).append("</THANH_TIEN>\n");
            sb.append("          <DOI_TUONG>").append(escapeXml(dong.subject())).append("</DOI_TUONG>\n");
            sb.append("        </DVKT>\n");
        }
        sb.append("      </CHI_TIET_DVKT>\n");
        sb.append("    </HOSO></DANHSACHHOSO>\n");
        sb.append("  </THONGTINHOSO>\n");
        sb.append("</GIAMDINHHS>\n");
        return sb.toString();
    }

    // Xử lý ký tự dữ liệu XML
    private static String escapeXml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&apos;");
    }

}
