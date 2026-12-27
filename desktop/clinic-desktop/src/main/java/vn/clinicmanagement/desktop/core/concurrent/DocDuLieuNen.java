package vn.clinicmanagement.desktop.core.concurrent;

import javax.swing.SwingWorker;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/** Tách thao tác đọc dữ liệu khỏi việc cập nhật Swing. */
public final class DocDuLieuNen {
    private DocDuLieuNen() {}

    // Tải dữ liệu giao diện
    public static <T> SwingWorker<T, Void> load(Callable<T> read, Consumer<T> loaded, Consumer<Throwable> failed) {
        SwingWorker<T, Void> tacVuNen = new SwingWorker<>() {
            @Override protected T doInBackground() throws Exception {
                return read.call();
            }

            @Override protected void done() {
                if (isCancelled()) return;
                T ketQua;
                try {
                    ketQua = get();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    return;
                } catch (ExecutionException ex) {
                    failed.accept(ex.getCause());
                    return;
                }
                loaded.accept(ketQua);
            }
        };
        tacVuNen.execute();
        return tacVuNen;
    }
}
