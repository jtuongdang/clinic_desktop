package vn.clinicmanagement.desktop.modules.system.dichvu;


import vn.clinicmanagement.desktop.modules.system.HeThongTieuDe;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

/** Owned maximized dialog; closes with its System screen rather than creating a new app frame. */
public final class DanhSachDichVuKyThuatHopThoai extends JDialog {
    private final DanhSachDichVuKyThuatManHinh cmpHeThongDanhSachDichVuManHinh;
    public DanhSachDichVuKyThuatHopThoai(Window owner){
        super(owner, HeThongTieuDe.DICH_VU_KY_THUAT, ModalityType.APPLICATION_MODAL);
        cmpHeThongDanhSachDichVuManHinh=new DanhSachDichVuKyThuatManHinh();setContentPane(cmpHeThongDanhSachDichVuManHinh);setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        GraphicsConfiguration config=owner!=null?owner.getGraphicsConfiguration():getGraphicsConfiguration();
        if(config==null)config=GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice().getDefaultConfiguration();
        Rectangle vung=config.getBounds();Insets le=Toolkit.getDefaultToolkit().getScreenInsets(config);
        int khaDungChieuRong = vung.width - le.left - le.right;
        int khaDungChieuCao = vung.height - le.top - le.bottom;
        setSize(Math.min(1260, (int) (khaDungChieuRong * 0.90)), Math.min(760, (int) (khaDungChieuCao * 0.88)));
        setLocationRelativeTo(owner);
        addWindowListener(new WindowAdapter(){@Override public void windowClosing(WindowEvent e){dispose();}});
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ESCAPE"),"closeServiceList");
        getRootPane().getActionMap().put("closeServiceList",new AbstractAction(){@Override public void actionPerformed(ActionEvent e){dispose();}});
    }
    @Override public void setVisible(boolean visible){if(visible)cmpHeThongDanhSachDichVuManHinh.refreshData();super.setVisible(visible);}
    @Override public void dispose(){if(cmpHeThongDanhSachDichVuManHinh!=null&&!cmpHeThongDanhSachDichVuManHinh.canClose())return;if(cmpHeThongDanhSachDichVuManHinh!=null)cmpHeThongDanhSachDichVuManHinh.onHide();super.dispose();}
}
