package vn.clinicmanagement.application.events;

import vn.clinicmanagement.domain.common.events.ISuKienMienNghiepVu;
import vn.clinicmanagement.domain.common.events.IXuLySuKienMienNghiepVu;
import vn.clinicmanagement.domain.common.events.IBoPhatSuKienMienNghiepVu;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Phát sự kiện miền đồng bộ tới các handler đã đăng ký đúng lớp sự kiện. Đăng ký chỉ thuộc publisher hiện tại và được thực hiện theo thứ tự đăng ký.
 */
public final class BoPhatSuKienMienNghiepVuTrongTienTrinh implements IBoPhatSuKienMienNghiepVu {
    private final Map<Class<? extends ISuKienMienNghiepVu>, List<Consumer<ISuKienMienNghiepVu>>> loaiCacBoXuLyTheoSuKien =
            new HashMap<>();

    /**
     * Đăng ký handler có kiểu cho sự kiện có lớp lúc chạy đúng bằng {@code eventType}. @throws NullPointerException nếu {@code eventType} hoặc {@code handler} là {@code null}.
     */
    public <T extends ISuKienMienNghiepVu> void registerHandler(
            Class<T> eventType,
            IXuLySuKienMienNghiepVu<? super T> handler) {
        Objects.requireNonNull(eventType, "eventType must not be null");
        Objects.requireNonNull(handler, "handler must not be null");

        loaiCacBoXuLyTheoSuKien.computeIfAbsent(eventType, ignored -> new ArrayList<>())
                .add(event -> handler.handle(eventType.cast(event)));
    }

    /**
     * Phát đồng bộ trên luồng gọi. Ngoại lệ từ handler được giữ nguyên và dừng việc phát; sự kiện không có đăng ký đúng lớp sẽ bị bỏ qua. @throws NullPointerException nếu {@code event} là {@code null}.
     */
    @Override
    public void publish(ISuKienMienNghiepVu event) {
        Objects.requireNonNull(event, "event must not be null");

        List<Consumer<ISuKienMienNghiepVu>> cacBoXuLy = loaiCacBoXuLyTheoSuKien.get(event.getClass());
        if (cacBoXuLy == null) {
            return;
        }

        for (Consumer<ISuKienMienNghiepVu> boXuLy : cacBoXuLy) {
            boXuLy.accept(event);
        }
    }
}
