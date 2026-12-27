package vn.clinicmanagement.domain.common.events;

public interface IXuLySuKienMienNghiepVu<T extends ISuKienMienNghiepVu> {
    void handle(T event);
}
