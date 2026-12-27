package vn.clinicmanagement.desktop.modules.print.khambenh.benhan;

import vn.clinicmanagement.application.examination.handler.HangDoiKhamBenhHandler;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.cls.get.GetDichVuTheoLuotKhamQuery;
import vn.clinicmanagement.application.prescription.get.GetDonThuocTheoLuotKhamQuery;
import vn.clinicmanagement.domain.common.enums.LoaiMatHang;
import vn.clinicmanagement.domain.common.enums.TrangThaiDonThuoc;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhCompositionRoot;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhManHinh.AdminPatientItem;
import vn.clinicmanagement.desktop.modules.print.khambenh.benhan.ToDieuTriXemTruocKhung.TreatmentSheetData;
import java.util.*;

/** Compose the document from persisted visit and existing protected order queries. */
public final class ToDieuTriDuLieuNap {
    private ToDieuTriDuLieuNap() {}
    // Tải dữ liệu giao diện
    public static TreatmentSheetData load(KhamBenhCompositionRoot.Services services,AdminPatientItem patient,PhanQuyenNguCanh auth) {
        if(auth==null||!auth.isValid())throw new IllegalStateException("Phiên không hợp lệ.");
        var luotKham=vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new HangDoiKhamBenhHandler(services.examQueue())).getChiTietLuotKham(patient.maLuotKhamThanhVien).orElseThrow();
        if(luotKham.getMaCoSo()!=auth.idCoSo())throw new IllegalStateException("Lượt khám ngoài phạm vi.");
        TreatmentSheetData coSo=ToDieuTriXemTruocKhung.fromVisit(luotKham,patient);
        var cacDonThuoc=services.getPrescriptionByVisit().handle(new GetDonThuocTheoLuotKhamQuery(patient.maLuotKhamThanhVien,auth));
        KiemToanTacNhanNguCanh nguoiThucHien=new KiemToanTacNhanNguCanh(auth.idNhanVien(),auth.idVaiTro(),auth.maVaiTro(),auth.idCoSo(),auth.idKhoa(),"DESKTOP",UUID.randomUUID());
        var cacChiDinh=services.getServicesByVisit().handle(new GetDichVuTheoLuotKhamQuery(patient.maLuotKhamThanhVien,auth,nguoiThucHien));
        if(cacDonThuoc==null||!cacDonThuoc.isSuccess()||cacChiDinh==null||!cacChiDinh.isSuccess())throw new IllegalStateException("Không đọc được đầy đủ chỉ định.");
        List<String> meds=new ArrayList<>(),vatTu=new ArrayList<>(),cls=new ArrayList<>();
        for(var chiDinh:cacDonThuoc.getValue().orElse(List.of())) {
            if(chiDinh.trangThai()==TrangThaiDonThuoc.HUY||chiDinh.cacMatHang()==null)continue;
            for(var phanTu:chiDinh.cacMatHang()) {
                boolean vatTu2=chiDinh.isSupplyOrder()||phanTu.loaiMatHang()==LoaiMatHang.VAT_TU;
                String dongChiTiet="- "+safe(phanTu.tenMatHang())+" x "+(phanTu.soLuongKe()==null?"":phanTu.soLuongKe().stripTrailingZeros().toPlainString())+" "+safe(phanTu.donViTinh());
                if(!vatTu2) {
                    if(!safe(phanTu.duongDung()).isBlank())dongChiTiet+=", "+phanTu.duongDung();
                    if(!safe(phanTu.lieuDung()).isBlank())dongChiTiet+=", "+phanTu.lieuDung();
                    if(!safe(phanTu.huongDan()).isBlank())dongChiTiet+=", "+phanTu.huongDan();
                }
                (vatTu2?vatTu:meds).add(dongChiTiet);
            }
        }
        for(var chiDinh:cacChiDinh.getValue().orElse(List.of()))
            if(!"DA_HUY".equals(chiDinh.trangThai())&&!"KHAM".equals(chiDinh.loaiDichVu()))cls.add(safe(chiDinh.tenDichVu()));
        return new TreatmentSheetData(coSo.sheetNumber(),coSo.visitId(),coSo.patientCode(),coSo.patientName(),coSo.ageText(),coSo.gender(),coSo.subjectType(),coSo.address(),
                coSo.departmentName(),coSo.roomName(),coSo.bedName(),coSo.diagnosisText(),coSo.examDate(),coSo.reasonText(),coSo.diseaseProgress(),coSo.personalHistory(),coSo.familyHistory(),
                coSo.treatmentMethod(),meds,vatTu,cls,coSo.doctorName(),coSo.birthYear(),coSo.insuranceNumber(),coSo.insuranceRate(),coSo.insuranceRemaining());
    }
    // Lấy giá trị an toàn
    private static String safe(String text){return text==null?"":text.trim();}
}
