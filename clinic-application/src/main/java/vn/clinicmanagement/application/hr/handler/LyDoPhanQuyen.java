package vn.clinicmanagement.application.hr.handler;

final class LyDoPhanQuyen {
    private LyDoPhanQuyen() {}
    static String kiemTra(String reason) {
        if (reason == null || reason.isBlank() || reason.trim().length() > 500)
            throw new IllegalArgumentException("Vui lòng nhập lý do từ 1 đến 500 ký tự.");
        return reason.trim();
    }
}
