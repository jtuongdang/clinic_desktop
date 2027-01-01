package vn.clinicmanagement.web.common;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final java.util.Set<String> KHONG_CO_QUYEN = java.util.Set.of("AUTHORIZATION_DENIED", "AUTH_ACCESS_DENIED", "FORBIDDEN");

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Map<String, Object>> handleApi(ApiException ex) {
        // Handler nghiệp vụ trả mã lỗi quyền, còn nhiều API gói chung thành 400.
        int status = ex.status() == 400 && KHONG_CO_QUYEN.contains(ex.code()) ? 403 : ex.status();
        return ResponseEntity.status(status).body(Map.of(
                "code", ex.code(),
                "message", ex.getMessage() == null ? "Lỗi nghiệp vụ." : ex.getMessage(),
                "status", status
        ));
    }

    @ExceptionHandler(SecurityException.class)
    public ResponseEntity<Map<String, Object>> handleSecurity(SecurityException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
                "code", "FORBIDDEN",
                "message", ex.getMessage() == null ? "Không có quyền thực hiện thao tác này." : ex.getMessage(),
                "status", 403
        ));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleBadRequest(IllegalArgumentException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of(
                "code", "BAD_REQUEST",
                "message", ex.getMessage() == null ? "Dữ liệu đầu vào không hợp lệ." : ex.getMessage(),
                "status", 400
        ));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleUnexpected(Exception ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                "code", "INTERNAL_ERROR",
                "message", ex.getMessage() == null ? "Lỗi hệ thống máy chủ." : ex.getMessage(),
                "status", 500
        ));
    }
}
