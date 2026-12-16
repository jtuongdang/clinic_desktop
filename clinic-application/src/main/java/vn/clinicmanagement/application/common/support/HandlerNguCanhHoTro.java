package vn.clinicmanagement.application.common.support;

import vn.clinicmanagement.application.audit.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.common.TransactionBoundary;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.UngDungThatBaiChanDoanLoi;

import java.util.function.Supplier;

/**
 * Tiện ích trích xuất correlationId, ghi nhận lỗi không mong muốn và cung cấp ranh giới giao dịch trực tiếp.
 */
public final class HandlerNguCanhHoTro {
    private static final TransactionBoundary DIRECT_TRANSACTION = new TransactionBoundary() {
        @Override
        public <T> KetQua<T> inTransaction(Supplier<KetQua<T>> operation) {
            return operation.get();
        }
    };

    private HandlerNguCanhHoTro() {}

    public static String correlationId(KiemToanTacNhanNguCanh actor) {
        return actor == null || actor.correlationId() == null ? null : actor.correlationId().toString();
    }

    public static <T> KetQua<T> failUnexpected(
            String operation, String errorCode, KiemToanTacNhanNguCanh actor, Throwable ex, String userMessage) {
        UngDungThatBaiChanDoanLoi.logUnexpectedFailure(operation, errorCode, correlationId(actor), ex);
        return KetQua.failure(errorCode, userMessage);
    }

    public static TransactionBoundary directTransaction() {
        return DIRECT_TRANSACTION;
    }
}
