package vn.clinicmanagement.desktop.modules.print.khambenh.benhan;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.print.khambenh.benhan.ToDieuTriXemTruocKhung.TreatmentSheetData;
import javax.swing.*;
import java.awt.*;
import java.awt.font.*;
import java.awt.geom.Rectangle2D;
import java.text.AttributedString;
import java.util.ArrayList;
import java.util.List;

/** A4 treatment page with wrapping text and independent signatures below each column. */
public final class ToDieuTriTrangIn extends JPanel {
    static final int CHIEU_RONG_THANH_VIEN = 844, CHIEU_CAO = 1194;
    private static final int BANG_X = 44, BANG_TREN = 208, CHIEU_RONG_NGAY = 98, CHIEU_RONG_TIEN_DO = 300, CHIEU_RONG_CAC_CHI_DINH = 360;
    private final TreatmentSheetData duLieuThanhVien;
    private final List<Paragraph> tienDo = new ArrayList<>(), cacChiDinhThanhVien = new ArrayList<>();
    private final FontRenderContext cacChiSoThanhVien = new FontRenderContext(null,true,true);
    private int chieuCaoThan, chieuCaoTuoiBenhNhan, bangYThanhVien, duongCoSoKhoa, chanDoanTren;
    private double hienThiTyLe = 1;
    private Rectangle2D traiChuKy, phaiChuKy;
    private record Paragraph(String prefix, String text, Font font) {}

    public ToDieuTriTrangIn(TreatmentSheetData data) {
        this.duLieuThanhVien = data;
        setBackground(Color.WHITE);
        add(tienDo,"Lý do khám: ",data.reasonText(),UngDungPhongChu.TO_DIEU_TRI_VAN_BAN);
        add(tienDo,"Diễn biến: ",data.diseaseProgress(),UngDungPhongChu.TO_DIEU_TRI_VAN_BAN);
        add(tienDo,"Tiền sử bản thân: ",data.personalHistory(),UngDungPhongChu.TO_DIEU_TRI_VAN_BAN);
        add(tienDo,"Tiền sử gia đình: ",data.familyHistory(),UngDungPhongChu.TO_DIEU_TRI_VAN_BAN);
        add(tienDo,"Phương pháp điều trị: ",data.treatmentMethod(),UngDungPhongChu.TO_DIEU_TRI_VAN_BAN);
        add(tienDo,"CĐ: ",data.diagnosisText(),UngDungPhongChu.TO_DIEU_TRI_VAN_BAN);
        section("Thuốc:",data.medicationLines(),UngDungPhongChu.TO_DIEU_TRI_NGHIENG);
        section("Vật tư:",data.supplyLines(),UngDungPhongChu.TO_DIEU_TRI_NGHIENG);
        section("Xét nghiệm / CLS:",data.clsLines(),UngDungPhongChu.TO_DIEU_TRI_VAN_BAN);
        measurePage(); setDisplayScale(1);
        setToolTipText("Tờ điều trị từ dữ liệu lượt khám đã lưu");
    }
    // Thêm dữ liệu giao diện
    private static void add(List<Paragraph> target,String prefix,String text,Font font) {
        if(text != null && !text.isBlank()) target.add(new Paragraph(prefix,text,font));
    }
    // Tạo mục
    private void section(String title,List<String> lines,Font font) {
        if(lines == null || lines.isEmpty()) return;
        if(!cacChiDinhThanhVien.isEmpty()) cacChiDinhThanhVien.add(new Paragraph(""," ",UngDungPhongChu.TO_DIEU_TRI_VAN_BAN));
        cacChiDinhThanhVien.add(new Paragraph(title,"",UngDungPhongChu.TO_DIEU_TRI_DAM));
        for(String dongChiTiet:lines) add(cacChiDinhThanhVien,"",dongChiTiet,font);
    }
    // Xử lý measure trang
    private void measurePage() {
        double chieuCaoBenhNhan = paragraph(null,new Paragraph("- Họ tên người bệnh: ",duLieuThanhVien.patientName(),UngDungPhongChu.TO_DIEU_TRI_DAM),0,0,478);
        duongCoSoKhoa = 107 + (int)Math.ceil(chieuCaoBenhNhan) + 24;
        chanDoanTren = duongCoSoKhoa + 10;
        double chieuCaoChanDoan = paragraph(null,new Paragraph("- Chẩn đoán: ",duLieuThanhVien.diagnosisText(),UngDungPhongChu.TO_DIEU_TRI_VAN_BAN),0,0,744);
        bangYThanhVien = Math.max(BANG_TREN,chanDoanTren + (int)Math.ceil(chieuCaoChanDoan) + 20);
        double chieuCaoTienDo = renderParagraphs(null,tienDo,0,0,CHIEU_RONG_TIEN_DO-16);
        double chieuCaoChiDinh = renderParagraphs(null,cacChiDinhThanhVien,0,0,CHIEU_RONG_CAC_CHI_DINH-16);
        int vanBanY = bangYThanhVien+34;
        traiChuKy = new Rectangle2D.Double(BANG_X+CHIEU_RONG_NGAY+12,vanBanY+chieuCaoTienDo+8,CHIEU_RONG_TIEN_DO-24,78);
        phaiChuKy = new Rectangle2D.Double(BANG_X+CHIEU_RONG_NGAY+CHIEU_RONG_TIEN_DO+12,vanBanY+chieuCaoChiDinh+8,CHIEU_RONG_CAC_CHI_DINH-24,78);
        chieuCaoThan = Math.max(372,(int)Math.ceil(Math.max(traiChuKy.getMaxY(),phaiChuKy.getMaxY())+43-(bangYThanhVien+28)));
        chieuCaoTuoiBenhNhan = Math.max(CHIEU_CAO,bangYThanhVien+28+chieuCaoThan+100);
    }
    // Gán display scale
    void setDisplayScale(double scale) {
        hienThiTyLe = scale;
        setPreferredSize(new Dimension((int)Math.round(CHIEU_RONG_THANH_VIEN*scale),(int)Math.round(chieuCaoTuoiBenhNhan*scale)));
        setMinimumSize(getPreferredSize());setMaximumSize(getPreferredSize());
        revalidate();repaint();
    }
    // Xử lý ngưỡng tham chiếu chiều cao
    public int referenceHeight() { return chieuCaoTuoiBenhNhan; }
    // Xử lý bên trái chữ ký bounds
    public Rectangle2D leftSignatureBounds() { return (Rectangle2D)traiChuKy.clone(); }
    // Xử lý bên phải chữ ký bounds
    public Rectangle2D rightSignatureBounds() { return (Rectangle2D)phaiChuKy.clone(); }
    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g=(Graphics2D)graphics.create();g.scale(hienThiTyLe,hienThiTyLe);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(Color.WHITE);g.fillRect(0,0,CHIEU_RONG_THANH_VIEN,chieuCaoTuoiBenhNhan);
        g.setColor(new Color(160,160,160));g.drawRect(0,0,CHIEU_RONG_THANH_VIEN-1,chieuCaoTuoiBenhNhan-1);
        g.setColor(Color.BLACK);
        var coSo = vn.clinicmanagement.desktop.core.print.ThongTinCoSoIn.current();
        Font daiLyKieuChu = UngDungPhongChu.TO_DIEU_TRI_DAI_LY.deriveFont(14f);
        Font nhoDam = UngDungPhongChu.TO_DIEU_TRI_DAM.deriveFont(15f);
        Font vanBanNho = UngDungPhongChu.TO_DIEU_TRI_VAN_BAN.deriveFont(15f);
        text(g, coSo.upperGoverningBody(), 44, 38, daiLyKieuChu);
        paragraph(g, new Paragraph("", coSo.upperFacilityName(), daiLyKieuChu), 44, 46, 260);
        centered(g, "TỜ ĐIỀU TRỊ", 445, 48, UngDungPhongChu.TO_DIEU_TRI_TIEU_DE.deriveFont(24f));
        centered(g, "Số: " + (duLieuThanhVien.sheetNumber().isBlank() ? "_____" : duLieuThanhVien.sheetNumber()), 445, 76, vanBanNho);
        text(g, "MS: 3BBV-01", 635, 38, nhoDam);
        text(g, "Số vào viện: " + duLieuThanhVien.visitId(), 635, 62, vanBanNho);
        paragraph(g, new Paragraph("- Họ tên người bệnh: ", duLieuThanhVien.patientName(), UngDungPhongChu.TO_DIEU_TRI_DAM), 44, 107, 460);
        text(g, "Tuổi: " + duLieuThanhVien.ageText(), 525, 125, UngDungPhongChu.TO_DIEU_TRI_VAN_BAN);
        text(g, duLieuThanhVien.gender(), 720, 125, UngDungPhongChu.TO_DIEU_TRI_VAN_BAN);
        text(g, "- Khoa: " + duLieuThanhVien.departmentName(), 44, duongCoSoKhoa, UngDungPhongChu.TO_DIEU_TRI_VAN_BAN);
        text(g, "Buồng: " + duLieuThanhVien.roomName(), 360, duongCoSoKhoa, UngDungPhongChu.TO_DIEU_TRI_VAN_BAN);
        text(g, "Giường: " + duLieuThanhVien.bedName(), 655, duongCoSoKhoa, UngDungPhongChu.TO_DIEU_TRI_VAN_BAN);
        paragraph(g, new Paragraph("- Chẩn đoán: ", duLieuThanhVien.diagnosisText(), UngDungPhongChu.TO_DIEU_TRI_VAN_BAN), 44, chanDoanTren, 756);
        int chieuRongBang = CHIEU_RONG_NGAY + CHIEU_RONG_TIEN_DO + CHIEU_RONG_CAC_CHI_DINH;
        g.setStroke(new BasicStroke(1.2f)); g.drawRect(BANG_X, bangYThanhVien, chieuRongBang, 28 + chieuCaoThan);
        g.drawLine(BANG_X, bangYThanhVien + 28, BANG_X + chieuRongBang, bangYThanhVien + 28);
        g.drawLine(BANG_X + CHIEU_RONG_NGAY, bangYThanhVien, BANG_X + CHIEU_RONG_NGAY, bangYThanhVien + 28 + chieuCaoThan);
        g.drawLine(BANG_X + CHIEU_RONG_NGAY + CHIEU_RONG_TIEN_DO, bangYThanhVien, BANG_X + CHIEU_RONG_NGAY + CHIEU_RONG_TIEN_DO, bangYThanhVien + 28 + chieuCaoThan);
        centered(g, "NGÀY GIỜ", BANG_X + CHIEU_RONG_NGAY / 2, bangYThanhVien + 20, nhoDam);
        centered(g, "DIỄN BIẾN BỆNH", BANG_X + CHIEU_RONG_NGAY + CHIEU_RONG_TIEN_DO / 2, bangYThanhVien + 20, nhoDam);
        centered(g, "Y LỆNH", BANG_X + CHIEU_RONG_NGAY + CHIEU_RONG_TIEN_DO + CHIEU_RONG_CAC_CHI_DINH / 2, bangYThanhVien + 20, nhoDam);
        paragraph(g,new Paragraph("",duLieuThanhVien.examDate(),UngDungPhongChu.TO_DIEU_TRI_VAN_BAN),BANG_X+7,bangYThanhVien+33,CHIEU_RONG_NGAY-12);
        renderParagraphs(g,tienDo,BANG_X+CHIEU_RONG_NGAY+8,bangYThanhVien+34,CHIEU_RONG_TIEN_DO-16);
        renderParagraphs(g,cacChiDinhThanhVien,BANG_X+CHIEU_RONG_NGAY+CHIEU_RONG_TIEN_DO+8,bangYThanhVien+34,CHIEU_RONG_CAC_CHI_DINH-16);
        signature(g,traiChuKy);signature(g,phaiChuKy);
        g.dispose();
    }
    // Xử lý chữ ký
    private void signature(Graphics2D g,Rectangle2D r) {
        g.setColor(Color.BLACK);centered(g,duLieuThanhVien.doctorName(),(int)r.getCenterX(),(int)r.getMaxY()+33,UngDungPhongChu.TO_DIEU_TRI_DAM);
    }
    // Hiển thị paragraphs
    private double renderParagraphs(Graphics2D g,List<Paragraph> paragraphs,double x,double y,int width) {
        double banGoc=y;
        for(Paragraph p:paragraphs)y+=paragraph(g,p,x,y,width);
        return y-banGoc;
    }
    // Xử lý paragraph
    private double paragraph(Graphics2D g,Paragraph p,double x,double y,int width) {
        String dayDu=p.prefix()+p.text();double banDau=y;
        int doLech=0;
        for(String dongChiTiet:dayDu.split("\\R",-1)) {
            if(dongChiTiet.isEmpty()){y+=22;doLech++;continue;}
            AttributedString attributed=new AttributedString(dongChiTiet);
            attributed.addAttribute(TextAttribute.FONT,p.font());
            int tienToDoDai=Math.max(0,Math.min(dongChiTiet.length(),p.prefix().length()-doLech));
            if(tienToDoDai>0)attributed.addAttribute(TextAttribute.FONT,UngDungPhongChu.TO_DIEU_TRI_DAM,0,tienToDoDai);
            LineBreakMeasurer boDo=new LineBreakMeasurer(attributed.getIterator(),cacChiSoThanhVien);
            while(boDo.getPosition()<dongChiTiet.length()) {
                TextLayout boCuc=boDo.nextLayout(width);
                if(boCuc==null)break;
                double doCao=boCuc.getAscent(), chieuCao=Math.max(22,doCao+boCuc.getDescent()+boCuc.getLeading());
                if(g!=null){g.setColor(Color.BLACK);boCuc.draw(g,(float)x,(float)(y+doCao));}
                y+=chieuCao;
            } doLech+=dongChiTiet.length()+1;
        }
        return y-banDau;
    }
    // Xử lý chuỗi hiển thị
    private static void text(Graphics2D g,String value,int x,int baseline,Font font) {
        g.setFont(font);g.drawString(value==null?"":value,x,baseline);
    }
    // Xử lý căn giữa
    private static void centered(Graphics2D g,String text,int center,int baseline,Font font) {
        g.setFont(font);g.drawString(text,center-g.getFontMetrics().stringWidth(text)/2,baseline);
    }
}
