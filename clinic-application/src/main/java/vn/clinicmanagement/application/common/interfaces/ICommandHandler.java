package vn.clinicmanagement.application.common.interfaces;

import vn.clinicmanagement.application.common.KetQua;

@FunctionalInterface
public interface ICommandHandler<TCommand extends ICommand<TResult>, TResult> {
    KetQua<TResult> handle(TCommand command);
}
