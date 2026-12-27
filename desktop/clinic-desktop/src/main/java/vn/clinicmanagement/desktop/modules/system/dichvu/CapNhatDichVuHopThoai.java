package vn.clinicmanagement.desktop.modules.system.dichvu;


import vn.clinicmanagement.application.catalog.config.DichVuCauHinh;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.function.Consumer;

/** Owned editor fills the usable monitor area, including when launched from the service-list dialog. */
public final class CapNhatDichVuHopThoai extends JDialog {
    private final CapNhatDichVuBieuMau cmpHeThongCapNhatDichVuManHinh;
    public CapNhatDichVuHopThoai(Window owner,DichVuHang item,DichVuDanhMucNguon source,Consumer<DichVuCauHinh> saved){
        super(owner, "Cập Nhật Dịch Vụ", ModalityType.DOCUMENT_MODAL);
        cmpHeThongCapNhatDichVuManHinh=new CapNhatDichVuBieuMau(item,source,saved);setContentPane(cmpHeThongCapNhatDichVuManHinh);setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        var config=owner==null?getGraphicsConfiguration():owner.getGraphicsConfiguration();
        if(config==null)config=GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice().getDefaultConfiguration();
        setBounds(usableBounds(config.getBounds(),Toolkit.getDefaultToolkit().getScreenInsets(config)));
        addWindowListener(new WindowAdapter(){@Override public void windowClosing(WindowEvent e){dispose();}});
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ESCAPE"),"closeEditor");
        getRootPane().getActionMap().put("closeEditor",new AbstractAction(){public void actionPerformed(ActionEvent e){dispose();}});
    }
    // Xử lý usable bounds
    public static Rectangle usableBounds(Rectangle monitor,Insets insets){return new Rectangle(monitor.x+insets.left,monitor.y+insets.top,
            monitor.width-insets.left-insets.right,monitor.height-insets.top-insets.bottom);}
    @Override public void dispose(){if(cmpHeThongCapNhatDichVuManHinh!=null&&!cmpHeThongCapNhatDichVuManHinh.canClose())return;if(cmpHeThongCapNhatDichVuManHinh!=null)cmpHeThongCapNhatDichVuManHinh.dispose();super.dispose();}
}
