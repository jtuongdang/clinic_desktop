package vn.clinicmanagement.desktop.core.config;

import javax.swing.text.JTextComponent;
import java.awt.AWTEvent;
import java.awt.Component;
import java.awt.GraphicsEnvironment;
import java.awt.KeyboardFocusManager;
import java.awt.Toolkit;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.im.InputContext;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Khắc phục lỗi bộ gõ tiếng Việt (macOS Telex/VNI, OpenKey, EVKey...) trên Java Swing:
 * khi đang gõ dở một từ có gạch chân (uncommitted IME composition) ở ô nhập A rồi
 * bấm chuột / nhấn Tab chuyển sang ô nhập B, Swing không tự chốt phiên gõ nên chữ
 * gạch chân ở ô A bị đẩy sang dán vào ô B.
 *
 * Giải pháp: tự động gọi {@link InputContext#endComposition()} trên ô nhập cũ
 * NGAY TRƯỚC khi focus chuyển đi (MousePressed / Tab / Enter / FocusLost).
 */
public final class BoXuLyNhapTiengViet {

    private static final AtomicBoolean DA_CAI_DAT = new AtomicBoolean(false);

    private BoXuLyNhapTiengViet() {}

    // Cài đặt áp dụng cho toàn bộ giao diện ứng dụng
    public static void installGlobally() {
        if (GraphicsEnvironment.isHeadless() || !DA_CAI_DAT.compareAndSet(false, true)) {
            return;
        }
        try {
            long che = AWTEvent.MOUSE_EVENT_MASK
                    | AWTEvent.FOCUS_EVENT_MASK
                    | AWTEvent.KEY_EVENT_MASK;

            Toolkit.getDefaultToolkit().addAWTEventListener(event -> {
                if (event instanceof MouseEvent me && me.getID() == MouseEvent.MOUSE_PRESSED) {
                    Component thanhPhanDangNhanTieuDiem = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
                    if (thanhPhanDangNhanTieuDiem instanceof JTextComponent && thanhPhanDangNhanTieuDiem != me.getSource()) {
                        flushComposition(thanhPhanDangNhanTieuDiem);
                    }
                } else if (event instanceof KeyEvent ke && ke.getID() == KeyEvent.KEY_PRESSED) {
                    int ma = ke.getKeyCode();
                    if (ma == KeyEvent.VK_TAB || ma == KeyEvent.VK_ENTER || ma == KeyEvent.VK_ESCAPE) {
                        Component src = ke.getComponent();
                        if (src instanceof JTextComponent) {
                            flushComposition(src);
                        }
                    }
                } else if (event instanceof FocusEvent fe && fe.getID() == FocusEvent.FOCUS_LOST && !fe.isTemporary()) {
                    Component src = fe.getComponent();
                    if (src instanceof JTextComponent) {
                        flushComposition(src);
                    }
                }
            }, che);
        } catch (Throwable ignored) {
            // An toàn trong môi trường bị hạn chế quyền AWTEventListener hoặc test headless
        }
    }

    // Đẩy hoàn tất bộ gõ
    private static void flushComposition(Component component) {
        if (component == null) return;
        try {
            InputContext ic = component.getInputContext();
            if (ic != null) {
                ic.endComposition();
            }
        } catch (Throwable ignored) {
            // Bỏ qua nếu input context đã bị hủy
        }
    }
}
