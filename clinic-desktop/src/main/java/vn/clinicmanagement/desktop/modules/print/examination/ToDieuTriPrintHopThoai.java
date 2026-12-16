package vn.clinicmanagement.desktop.modules.print.examination;


import vn.clinicmanagement.desktop.modules.print.billing.*;
import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.util.function.Supplier;

/** Treatment viewer opens across the usable area of its owner's monitor. */
public class ToDieuTriPrintHopThoai extends JDialog {
    private ToDieuTriPrintDesktop previewPanel;
    private SwingWorker<ToDieuTriPrintDesktop.TreatmentSheetData,Void> loader;

    public ToDieuTriPrintHopThoai(Window owner, ToDieuTriPrintDesktop.TreatmentSheetData data) {
        super(owner,"JTuongTech - Bệnh Án Điện Tử — Tờ Điều Trị",ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);setResizable(true);
        if(data!=null)setPreview(data);else showMessage("Đang tải tờ điều trị...");
        fitToMonitor();
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ESCAPE"),"closeTreatment");
        getRootPane().getActionMap().put("closeTreatment",new AbstractAction(){@Override public void actionPerformed(ActionEvent e){dispose();}});
    }
    // Gán xem trước
    private void setPreview(ToDieuTriPrintDesktop.TreatmentSheetData data) {
        previewPanel=new ToDieuTriPrintDesktop(data);setContentPane(previewPanel);revalidate();repaint();
    }
    // Hiển thị thông báo
    private void showMessage(String text) {
        JLabel message=new JLabel(text,SwingConstants.CENTER);
        message.setFont(vn.clinicmanagement.desktop.core.config.UngDungPhongChu.BODY);
        JPanel panel=new JPanel(new BorderLayout());panel.setBackground(Color.WHITE);panel.add(message);setContentPane(panel);revalidate();repaint();
    }
    // Căn kích thước hộp thoại cân đối theo cửa sổ cha hoặc màn hình hiện tại
    private void fitToMonitor() {
        GraphicsConfiguration config = getOwner() != null ? getOwner().getGraphicsConfiguration() : getGraphicsConfiguration();
        if (config == null) config = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice().getDefaultConfiguration();
        Rectangle usable = usableBounds(config.getBounds(), Toolkit.getDefaultToolkit().getScreenInsets(config));
        int targetW = Math.min(Math.max(1060, (int) Math.round(usable.width * 0.84)), usable.width - 40);
        int targetH = Math.min(Math.max(680, (int) Math.round(usable.height * 0.86)), usable.height - 40);
        setMinimumSize(new Dimension(920, 600));
        setSize(targetW, targetH);
        setLocationRelativeTo(getOwner());
    }
    // Xử lý usable bounds
    public static Rectangle usableBounds(Rectangle monitor,Insets insets) {
        return new Rectangle(monitor.x+insets.left,monitor.y+insets.top,
                Math.max(1,monitor.width-insets.left-insets.right),Math.max(1,monitor.height-insets.top-insets.bottom));
    }
    // Hiển thị document
    @Override public void setVisible(boolean visible) {if(visible)fitToMonitor();super.setVisible(visible);}
    public static void showDocument(Window owner,Supplier<ToDieuTriPrintDesktop.TreatmentSheetData> source) {
        ToDieuTriPrintHopThoai dialog=new ToDieuTriPrintHopThoai(owner,null);
        dialog.loader=new SwingWorker<>() {
            @Override protected ToDieuTriPrintDesktop.TreatmentSheetData doInBackground(){return source.get();}
            @Override protected void done(){
                if(isCancelled())return;
                try {
                    var data=get();
                    if(data==null){dialog.showMessage("Không tìm thấy dữ liệu lượt khám để lập tờ điều trị.");return;}
                    dialog.setPreview(data);
                }catch(Exception ex){dialog.showMessage("Không tải được đầy đủ tờ điều trị. Đóng cửa sổ và thử lại.");}
            }
        };
        dialog.loader.execute();dialog.setVisible(true);
    }
    // Lấy xem trước khung
    @Override public void dispose(){if(loader!=null)loader.cancel(true);super.dispose();}
    public ToDieuTriPrintDesktop getPreviewPanel(){return previewPanel;}
}
