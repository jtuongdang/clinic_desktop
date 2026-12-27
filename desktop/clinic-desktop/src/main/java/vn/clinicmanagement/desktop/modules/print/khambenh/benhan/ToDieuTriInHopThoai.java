package vn.clinicmanagement.desktop.modules.print.khambenh.benhan;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.util.function.Supplier;

/** Treatment viewer opens across the usable area of its owner's monitor. */
public class ToDieuTriInHopThoai extends JDialog {
    public static final String TEN_PHIEU = "Tờ Điều Trị";
    private ToDieuTriXemTruocKhung cmpInKhamBenhDenDieuTriInXemTruoc;
    private SwingWorker<ToDieuTriXemTruocKhung.TreatmentSheetData,Void> boTai;

    public ToDieuTriInHopThoai(Window owner, ToDieuTriXemTruocKhung.TreatmentSheetData data) {
        super(owner,"In — " + TEN_PHIEU,ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);setResizable(true);
        if(data!=null)setPreview(data);else showMessage("Đang tải tờ điều trị...");
        fitToMonitor();
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ESCAPE"),"closeTreatment");
        getRootPane().getActionMap().put("closeTreatment",new AbstractAction(){@Override public void actionPerformed(ActionEvent e){dispose();}});
    }
    // Gán xem trước
    private void setPreview(ToDieuTriXemTruocKhung.TreatmentSheetData data) {
        cmpInKhamBenhDenDieuTriInXemTruoc = new ToDieuTriXemTruocKhung(data);
        String code = data != null && data.patientCode() != null && !data.patientCode().isBlank()
                ? data.patientCode().replaceAll("[^a-zA-Z0-9_-]", "_")
                : "ToDieuTri";
        vn.clinicmanagement.desktop.core.print.KhungXemTruocInChuan khung =
                new vn.clinicmanagement.desktop.core.print.KhungXemTruocInChuan(
                        cmpInKhamBenhDenDieuTriInXemTruoc.toPrintable(),
                        1,
                        "ToDieuTri_" + code,
                        "ToDieuTri_" + code + ".pdf");
        setContentPane(khung);
        revalidate();
        repaint();
    }
    // Hiển thị thông báo
    private void showMessage(String text) {
        JLabel lblInKhamBenhDenDieuTriInThongBao=new JLabel(text,SwingConstants.CENTER);
        lblInKhamBenhDenDieuTriInThongBao.setFont(vn.clinicmanagement.desktop.core.config.UngDungPhongChu.THAN);
        JPanel pnlInKhamBenhDenDieuTriInNoiDung=new JPanel(new BorderLayout());pnlInKhamBenhDenDieuTriInNoiDung.setBackground(Color.WHITE);pnlInKhamBenhDenDieuTriInNoiDung.add(lblInKhamBenhDenDieuTriInThongBao);setContentPane(pnlInKhamBenhDenDieuTriInNoiDung);revalidate();repaint();
    }
    // Căn kích thước hộp thoại cân đối theo cửa sổ cha hoặc màn hình hiện tại
    private void fitToMonitor() {
        GraphicsConfiguration config = getOwner() != null ? getOwner().getGraphicsConfiguration() : getGraphicsConfiguration();
        if (config == null) config = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice().getDefaultConfiguration();
        Rectangle suDungDuoc = usableBounds(config.getBounds(), Toolkit.getDefaultToolkit().getScreenInsets(config));
        int dichChieuRong = Math.min(Math.max(1060, (int) Math.round(suDungDuoc.width * 0.84)), suDungDuoc.width - 40);
        int dichChieuCao = Math.min(Math.max(680, (int) Math.round(suDungDuoc.height * 0.86)), suDungDuoc.height - 40);
        setMinimumSize(new Dimension(920, 600));
        setSize(dichChieuRong, dichChieuCao);
        setLocationRelativeTo(getOwner());
    }
    // Xử lý usable bounds
    public static Rectangle usableBounds(Rectangle monitor,Insets insets) {
        return new Rectangle(monitor.x+insets.left,monitor.y+insets.top,
                Math.max(1,monitor.width-insets.left-insets.right),Math.max(1,monitor.height-insets.top-insets.bottom));
    }
    // Hiển thị document
    @Override public void setVisible(boolean visible) {if(visible)fitToMonitor();super.setVisible(visible);}
    public static void openHopThoaiInToDieuTri(Window owner,Supplier<ToDieuTriXemTruocKhung.TreatmentSheetData> source) {
        ToDieuTriInHopThoai hopThoai=new ToDieuTriInHopThoai(owner,null);
        hopThoai.boTai=new SwingWorker<>() {
            @Override protected ToDieuTriXemTruocKhung.TreatmentSheetData doInBackground(){return source.get();}
            @Override protected void done(){
                if(isCancelled())return;
                try {
                    var duLieu=get();
                    if(duLieu==null){hopThoai.showMessage("Không tìm thấy dữ liệu lượt khám để lập tờ điều trị.");return;}
                    hopThoai.setPreview(duLieu);
                }catch(Exception ex){hopThoai.showMessage("Không tải được đầy đủ tờ điều trị. Đóng cửa sổ và thử lại.");}
            }
        };
        hopThoai.boTai.execute();hopThoai.setVisible(true);
    }
    // Lấy xem trước khung
    @Override public void dispose(){if(boTai!=null)boTai.cancel(true);super.dispose();}
    public ToDieuTriXemTruocKhung getPreviewPanel(){return cmpInKhamBenhDenDieuTriInXemTruoc;}
}
