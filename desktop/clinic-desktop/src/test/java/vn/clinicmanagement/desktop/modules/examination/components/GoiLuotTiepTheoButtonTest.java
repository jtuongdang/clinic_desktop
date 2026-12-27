package vn.clinicmanagement.desktop.modules.examination.components;

import javax.swing.*;
import java.awt.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GoiLuotTiepTheoButtonTest {
    @Test void nextButtonFiresCallbackAndIsDisabledWhileClaiming() throws Exception {
        SwingUtilities.invokeAndWait(()-> {
            var panel=new KhamBenhHangDoiThanhBen(p->{},(c,x,y,r,p)->{});
            var calls=new AtomicInteger();
            panel.setOnCallNext(calls::incrementAndGet);
            JButton button=find(panel);
            assertNotNull(button);button.doClick();assertEquals(1,calls.get());
            panel.setCallingNext(true);button.doClick();assertEquals(1,calls.get());
            panel.setCallingNext(false);button.doClick();assertEquals(2,calls.get());
        });
    }
    private static JButton find(Container container) {
        for (Component component:container.getComponents()) {
            if (component instanceof JButton b && "callNextVisit".equals(b.getName())) return b;
            if (component instanceof Container child) { JButton b=find(child);if (b!=null) return b; }
        }
        return null;
    }
}
