package vn.clinicmanagement.application.common;

import java.util.Objects;
import java.util.Optional;

/** Kết quả chuẩn cho use case, gồm giá trị thành công hoặc lỗi có mã ổn định. */
public final class KetQua<T> {
    private final T giaTriThanhVien;
    private final ApplicationError loiThanhVien;

    private KetQua(T value, ApplicationError error) {
        this.giaTriThanhVien = value;
        this.loiThanhVien = error;
    }

    public static <T> KetQua<T> success(T value) {
        return new KetQua<>(value, null);
    }

    public static <T> KetQua<T> failure(String code, String message) {
        return new KetQua<>(null, new ApplicationError(code, message));
    }

    public boolean isSuccess() { return loiThanhVien == null; }
    public boolean isFailure() { return !isSuccess(); }
    public Optional<T> getValue() { return Optional.ofNullable(giaTriThanhVien); }
    public Optional<ApplicationError> getError() { return Optional.ofNullable(loiThanhVien); }
    public Optional<String> getErrorCode() { return getError().map(ApplicationError::ma); }

    public T valueOrThrow() {
        if (isFailure()) throw new IllegalStateException(loiThanhVien.ma() + ": " + loiThanhVien.thongDiep());
        return giaTriThanhVien;
    }

    public record ApplicationError(String ma, String thongDiep) {
        public ApplicationError {
            Objects.requireNonNull(ma, "code");
            Objects.requireNonNull(thongDiep, "message");
        }
    }
}
