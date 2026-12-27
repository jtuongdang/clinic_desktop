package vn.clinicmanagement.application.common.interfaces;

import vn.clinicmanagement.application.common.KetQua;

import java.util.function.Supplier;

/** Ranh giới transaction do Infrastructure hiện thực; lỗi Result phải rollback. */
public interface ITransactionBoundary {
    <T> KetQua<T> inTransaction(Supplier<KetQua<T>> operation);
}
