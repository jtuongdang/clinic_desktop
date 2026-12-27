package vn.clinicmanagement.application.common.support;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.UngDungThatBaiChanDoanLoi;

import java.util.function.Supplier;

/**
 * Tiện ích trích xuất correlationId, ghi nhận lỗi không mong muốn và cung cấp ranh giới giao dịch trực tiếp.
 */
public final class XuLyLoiVaGiaoDich {
    private static final ITransactionBoundary TRUC_TIEP_GIAO_DICH = new ITransactionBoundary() {
        @Override
        public <T> KetQua<T> inTransaction(Supplier<KetQua<T>> operation) {
            return operation.get();
        }
    };

    private XuLyLoiVaGiaoDich() {}

    public static String correlationId(KiemToanTacNhanNguCanh actor) {
        return actor == null || actor.maTuongQuan() == null ? null : actor.maTuongQuan().toString();
    }

    public static <T> KetQua<T> failUnexpected(
            String operation, String errorCode, KiemToanTacNhanNguCanh actor, Throwable ex, String userMessage) {
        UngDungThatBaiChanDoanLoi.logUnexpectedFailure(operation, errorCode, correlationId(actor), ex);
        return KetQua.failure(errorCode, userMessage);
    }

    public static ITransactionBoundary directTransaction() {
        return TRUC_TIEP_GIAO_DICH;
    }
}
