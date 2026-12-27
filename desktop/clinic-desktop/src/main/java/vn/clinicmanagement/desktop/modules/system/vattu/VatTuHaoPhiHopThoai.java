package vn.clinicmanagement.desktop.modules.system.vattu;

import vn.clinicmanagement.desktop.modules.system.dichvu.CapNhatDichVuHopThoai;
import vn.clinicmanagement.desktop.modules.system.dichvu.DichVuDanhMucNguon;

import vn.clinicmanagement.application.catalog.config.VatTuHaoPhiCauHinh;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.function.Consumer;

public final class VatTuHaoPhiHopThoai extends JDialog {
    private final VatTuHaoPhiBieuMau cmpHeThongVatTuHaoPhiManHinh;
    public VatTuHaoPhiHopThoai(Window owner,DichVuDanhMucNguon source,String definition,String legacy,Consumer<VatTuHaoPhiCauHinh> accepted){
        super(owner, "Vật Tư Hao Phí", ModalityType.DOCUMENT_MODAL);
        cmpHeThongVatTuHaoPhiManHinh=new VatTuHaoPhiBieuMau(source,definition,legacy,value->{accepted.accept(value);dispose();});setContentPane(cmpHeThongVatTuHaoPhiManHinh);setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        var config=owner==null?getGraphicsConfiguration():owner.getGraphicsConfiguration();if(config==null)config=GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice().getDefaultConfiguration();
        setBounds(CapNhatDichVuHopThoai.usableBounds(config.getBounds(),Toolkit.getDefaultToolkit().getScreenInsets(config)));
        addWindowListener(new WindowAdapter(){public void windowClosing(WindowEvent e){dispose();}});
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ESCAPE"),"closeMaterials");
        getRootPane().getActionMap().put("closeMaterials",new AbstractAction(){public void actionPerformed(ActionEvent e){dispose();}});
    }
    @Override public void dispose(){if(cmpHeThongVatTuHaoPhiManHinh!=null&&!cmpHeThongVatTuHaoPhiManHinh.canClose())return;if(cmpHeThongVatTuHaoPhiManHinh!=null)cmpHeThongVatTuHaoPhiManHinh.dispose();super.dispose();}
}
