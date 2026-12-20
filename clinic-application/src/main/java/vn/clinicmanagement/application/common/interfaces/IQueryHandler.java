package vn.clinicmanagement.application.common.interfaces;

import vn.clinicmanagement.application.common.KetQua;

@FunctionalInterface
public interface IQueryHandler<TQuery extends IQuery<TResult>, TResult> {
    KetQua<TResult> handle(TQuery query);
}
