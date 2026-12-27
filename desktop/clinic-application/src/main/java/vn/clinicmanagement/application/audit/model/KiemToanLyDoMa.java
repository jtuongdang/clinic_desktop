package vn.clinicmanagement.application.audit.model;

/** Danh sach ma ly do cua hanh dong bi loi hoac tu choi. */
public enum KiemToanLyDoMa {
    // Thong tin xac thuc khong hop le
    AUTH_INVALID,
    // Dang nhap vuot gioi han tan suat
    AUTH_THROTTLED,
    // Tai khoan khong co vai tro
    AUTH_NO_ROLE,
    // Tai khoan khong co pham vi
    AUTH_NO_SCOPE,
    // Khong duoc phep thuc hien thao tac
    AUTH_FORBIDDEN,
    // Pham vi thao tac khong khop
    SCOPE_MISMATCH,
    // Tai khoan da bi thu hoi
    ACCOUNT_REVOKED,
    // Benh an dang bi khoa
    EMR_LOCKED,
    // Mo lai benh an de bo sung thong tin lam sang
    REOPEN_CLINICAL_ADDENDUM
}
