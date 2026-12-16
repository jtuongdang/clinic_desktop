package vn.clinicmanagement.desktop.modules.billing.examination;

import vn.clinicmanagement.application.audit.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.billing.*;
import vn.clinicmanagement.application.billing.get.GetHoaDonTheoLuotKhamQuery;
import vn.clinicmanagement.application.billing.payer.ChangeChiTietHoaDonDoiTuongBienNhan;
import vn.clinicmanagement.application.billing.payer.ChangeChiTietHoaDonDoiTuongCommand;
import vn.clinicmanagement.application.billing.payer.ChangeChiTietHoaDonDoiTuongHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.desktop.modules.billing.VienPhiCompositionRoot;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhDesktop.AdminPatientItem;
import vn.clinicmanagement.infrastructure.persistence.*;
import vn.clinicmanagement.infrastructure.persistence.billing.*;
import vn.clinicmanagement.infrastructure.persistence.examination.LuotKhamRepository;
import vn.clinicmanagement.infrastructure.persistence.system.JdbcKiemToanRepository;
import java.math.BigDecimal;
import java.util.*;
import static vn.clinicmanagement.desktop.modules.billing.examination.ThanhToanKhamBenhDuLieu.*;

/** Loads the selected visit and executes per-line payer changes against the database. */
public final class ThanhToanKhamBenhNguonDuLieu {
    private ThanhToanKhamBenhNguonDuLieu() { }
    // Tải dữ liệu giao diện
    public static ThanhToanKhamBenhDuLieu load(AdminPatientItem patient,PhanQuyenNguCanh auth) {
        if(patient==null||patient.visitId<=0)throw new IllegalArgumentException("Chọn lượt khám để xem thanh toán.");
        if(auth==null||!auth.isValid())throw new IllegalStateException("Phiên đăng nhập không hợp lệ.");
        var tx=new JdbcGiaoDichQuanLy();var provider=new JdbcConnectionProvider(tx);
        var read=new VienPhiManHinhRepository(provider);
        var info=read.getByVisit(patient.visitId,auth.facilityId()).orElseThrow(()->new IllegalStateException("Không tìm thấy lượt khám tại cơ sở hiện tại."));
        var audit=new JdbcKiemToanRepository(provider,SqlConnection::getConnection);
        var services=VienPhiCompositionRoot.create(new HoaDonRepository(provider),new LuotKhamRepository(provider),audit,tx);
        var actor=new KiemToanTacNhanNguCanh(auth.employeeId(),auth.roleId(),auth.roleCode(),auth.facilityId(),auth.departmentId(),NguoiDungPhien.getInstance().getWorkstationId(),UUID.randomUUID());
        return load(patient,auth,services,new ThanhToanDichVuRepository(provider),info,actor);
    }
    // Thay đổi payer
    public static KetQua<ChangeChiTietHoaDonDoiTuongBienNhan> changePayer(
            int invoiceId,int lineId,String targetPayerType,
            BigDecimal fallbackServicePrice,BigDecimal fallbackInsurancePrice,Integer overrideCoverageRate,
            PhanQuyenNguCanh auth){
        if(auth==null||!auth.isValid())return KetQua.failure("AUTH_INVALID","Phiên đăng nhập không hợp lệ.");
        var tx=new JdbcGiaoDichQuanLy();var provider=new JdbcConnectionProvider(tx);
        var audit=new JdbcKiemToanRepository(provider,SqlConnection::getConnection);
        var handler=new ChangeChiTietHoaDonDoiTuongHandler(
                new HoaDonRepository(provider),
                new ThanhToanDichVuRepository(provider),
                audit,
                tx
        );
        var actor=new KiemToanTacNhanNguCanh(auth.employeeId(),auth.roleId(),auth.roleCode(),auth.facilityId(),auth.departmentId(),NguoiDungPhien.getInstance().getWorkstationId(),UUID.randomUUID());
        return handler.handle(new ChangeChiTietHoaDonDoiTuongCommand(
                invoiceId,lineId,targetPayerType,fallbackServicePrice,fallbackInsurancePrice,overrideCoverageRate,auth,actor));
    }
    // Tải dữ liệu giao diện
    static ThanhToanKhamBenhDuLieu load(AdminPatientItem patient,PhanQuyenNguCanh auth,VienPhiCompositionRoot.Services services,
            ThanhToanDichVuReadConnection sources,VienPhiManHinhReadConnection.ThongTin info,KiemToanTacNhanNguCanh actor){
        var response=services.getInvoiceByVisit().handle(new GetHoaDonTheoLuotKhamQuery(patient.visitId,auth,actor));
        HoaDonDuLieu invoice=null;String message="";
        if(response.isSuccess())invoice=response.valueOrThrow();
        else {var error=response.getError().orElse(null);if(error==null||!"INVOICE_NOT_FOUND".equals(error.code()))throw new IllegalStateException(error==null?"Không tải được hóa đơn.":error.message());message="Lượt khám chưa có hóa đơn.";}
        if(invoice!=null&&invoice.facilityId()!=auth.facilityId())throw new IllegalStateException("Hóa đơn không thuộc cơ sở hiện tại.");
        var rows=invoice==null?List.<Dong>of():mapRows(invoice,sources.getByInvoice(invoice.id(),patient.visitId,auth.facilityId()),info.subject());
        var activeCard=invoice==null?Optional.<ThanhToanDichVuReadConnection.ThongTinBaoHiemBenhNhan>empty():sources.getActiveInsuranceByPatient(invoice.patientId());
        String subject=switch(safe(info.subject()).toUpperCase(Locale.ROOT)){
            case "BHYT"->"BHYT";case "THU_PHI","VIEN_PHI"->"Viện phí";
            case "MIEN_PHI"->"Miễn phí";case "DICH_VU_YEU_CAU"->"Dịch vụ";case "UU_TIEN"->"Ưu tiên";default->safe(info.subject());};
        String bhytNumber=!safe(info.bhytNumber()).isEmpty()?info.bhytNumber():(activeCard.map(ThanhToanDichVuReadConnection.ThongTinBaoHiemBenhNhan::soBaoHiem).orElse(""));
        int bhytRate=patient.bhytRate>0?patient.bhytRate:activeCard.map(ThanhToanDichVuReadConnection.ThongTinBaoHiemBenhNhan::mucHuong).orElse(0);
        var bhytExp=info.bhytExpiry()!=null?info.bhytExpiry():activeCard.map(ThanhToanDichVuReadConnection.ThongTinBaoHiemBenhNhan::ngayHetHan).orElse(null);
        boolean covered="BHYT".equals(subject)||(invoice!=null&&invoice.insurancePaidAmount()!=null&&invoice.insurancePaidAmount().signum()>0);
        return new ThanhToanKhamBenhDuLieu(info.patientName(),info.patientCode(),info.birthDate()==null?safe(patient.birthYear):String.valueOf(info.birthDate().getYear()),
                safe(patient.queueAge),safe(info.gender()).isEmpty()?safe(patient.gender):"NAM".equalsIgnoreCase(info.gender())||"M".equalsIgnoreCase(info.gender())?"Nam":"Nữ",info.address(),bhytNumber,
                bhytRate,bhytExp==null?"":"Hạn thẻ: "+bhytExp,invoice==null?safe(patient.invoiceCode):invoice.invoiceNumber(),invoice,rows,info.collectors(),message,covered?"BHYT":subject);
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
        sb.append("        <MA_LK>").append(data.invoice() != null ? data.invoice().visitId() : 0).append("</MA_LK>\n");
        sb.append("        <MA_BN>").append(escapeXml(data.patientCode())).append("</MA_BN>\n");
        sb.append("        <HO_TEN>").append(escapeXml(data.patientName())).append("</HO_TEN>\n");
        sb.append("        <MA_THE>").append(escapeXml(data.insuranceNumber())).append("</MA_THE>\n");
        sb.append("        <MUC_HUONG>").append(data.insuranceRate()).append("</MUC_HUONG>\n");
        sb.append("        <T_TONGCHI>").append(data.invoice() != null ? data.invoice().totalAmount() : BigDecimal.ZERO).append("</T_TONGCHI>\n");
        sb.append("        <T_BHTT>").append(data.invoice() != null ? data.invoice().insurancePaidAmount() : BigDecimal.ZERO).append("</T_BHTT>\n");
        sb.append("        <T_BNTT>").append(data.invoice() != null ? data.invoice().patientPaidAmount() : BigDecimal.ZERO).append("</T_BNTT>\n");
        sb.append("      </TONG_HOP>\n");
        sb.append("      <CHI_TIET_DVKT>\n");
        int stt = 1;
        for (Dong row : data.rows()) {
            sb.append("        <DVKT>\n");
            sb.append("          <STT>").append(stt++).append("</STT>\n");
            sb.append("          <MA_DICH_VU>").append(escapeXml(row.equivalentCode())).append("</MA_DICH_VU>\n");
            sb.append("          <TEN_DICH_VU>").append(escapeXml(row.description())).append("</TEN_DICH_VU>\n");
            sb.append("          <DON_VI_TINH>").append(escapeXml(row.unit())).append("</DON_VI_TINH>\n");
            sb.append("          <SO_LUONG>").append(row.quantity() != null ? row.quantity() : BigDecimal.ONE).append("</SO_LUONG>\n");
            sb.append("          <DON_GIA>").append(row.unitPrice() != null ? row.unitPrice() : BigDecimal.ZERO).append("</DON_GIA>\n");
            sb.append("          <THANH_TIEN>").append(row.amount() != null ? row.amount() : BigDecimal.ZERO).append("</THANH_TIEN>\n");
            sb.append("          <DOI_TUONG>").append(escapeXml(row.subject())).append("</DOI_TUONG>\n");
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
