package vn.clinicmanagement.application.audit.model;

/** Danh sach ma hanh dong duoc ghi vao nhat ky. */
public enum KiemToanHanhDongMa {
    // Dang nhap thanh cong
    AUTH_LOGIN_SUCCESS,
    // Dang nhap that bai
    AUTH_LOGIN_FAILED,
    // Tu choi dang nhap do khong co vai tro
    AUTH_LOGIN_DENIED_NO_ROLE,
    // Tu choi dang nhap do khong co pham vi
    AUTH_LOGIN_DENIED_NO_SCOPE,
    // Khoa phien do het thoi gian khong hoat dong
    AUTH_SESSION_LOCKED_IDLE,
    // Het han phien toi da
    AUTH_SESSION_EXPIRED_ABSOLUTE,
    // Xac thuc lai thanh cong
    AUTH_REAUTH_SUCCESS,
    // Xac thuc lai that bai
    AUTH_REAUTH_FAILED,
    // Dang xuat
    AUTH_LOGOUT,
    // Thu hoi phien
    AUTH_SESSION_REVOKED,
    // Tu choi truy cap
    AUTH_ACCESS_DENIED,
    // Xem thong tin benh nhan
    PATIENT_VIEW,
    // Tim kiem benh nhan
    PATIENT_SEARCH,
    // Xem danh muc
    CATALOG_VIEW,
    // Xem benh an dien tu
    EMR_VIEW,
    // In benh an dien tu
    EMR_PRINT,
    // Xuat benh an dien tu ra DOCX
    EMR_EXPORT_DOCX,
    EMR_EXPORT_PDF,
    // In don thuoc
    PRESCRIPTION_PRINT,
    // Xuat don thuoc ra DOCX
    PRESCRIPTION_EXPORT_DOCX,
    PRESCRIPTION_EXPORT_PDF,
    // Tao benh nhan
    PATIENT_CREATED,
    // Cap nhat benh nhan
    PATIENT_UPDATED,
    // Xoa mem benh nhan
    PATIENT_SOFT_DELETED,
    // Tao the bao hiem
    INSURANCE_CREATED,
    // Cap nhat the bao hiem
    INSURANCE_UPDATED,
    // Dang ky luot kham
    VISIT_REGISTERED,
    // Chuyen luot kham
    VISIT_TRANSFERRED,
    // Bat dau benh an
    EMR_STARTED,
    // Cap nhat benh an
    EMR_UPDATED,
    // Hoan tat benh an
    EMR_COMPLETED,
    // Khoa benh an
    EMR_LOCKED,
    // Mo lai benh an
    EMR_REOPENED,
    // Tao don thuoc
    RX_CREATED,
    // Cap nhat don thuoc
    RX_UPDATED,
    // Duyet don thuoc
    RX_APPROVED,
    // Huy don thuoc
    RX_CANCELLED,
    // Cap phat thuoc
    RX_DISPENSED,
    // Tao mat hang ton kho
    INV_ITEM_CREATED,
    // Cap nhat mat hang ton kho
    INV_ITEM_UPDATED,
    // Tao phieu nhap kho
    INV_RECEIPT_CREATED,
    // Tao phieu xuat kho
    INV_ISSUE_CREATED,
    // Duyet phieu chuyen kho
    INV_TRANSFER_APPROVED,
    // Xuat hang chuyen kho
    INV_TRANSFER_ISSUED,
    // Nhan hang chuyen kho
    INV_TRANSFER_RECEIVED,
    // Huy phieu chuyen kho
    INV_TRANSFER_CANCELLED,
    // Dao nguoc giao dich chuyen kho
    INV_TRANSFER_REVERSED,
    // Cap nhat dinh muc tu truc
    INV_CABINET_PAR_UPDATED,
    // Cap nhat pham vi tu truc
    INV_CABINET_SCOPE_UPDATED,
    // Duyet kiem ke ton kho
    INV_STOCKTAKE_APPROVED,
    // Chi dinh dich vu
    SERVICE_ORDERED,
    // Ghi nhan ket qua dich vu
    SERVICE_RESULT_RECORDED,
    // Huy dich vu
    SERVICE_CANCELLED,
    // Tao hoa don
    BILL_INVOICE_CREATED,
    // Thu tien thanh toan
    BILL_PAYMENT_COLLECTED,
    // Lap phieu hoan tien
    BILL_REFUND_ISSUED,
    // Ap dung giam gia
    BILL_DISCOUNT_APPLIED,
    // Tao nguoi dung
    USER_CREATED,
    // Cap nhat nguoi dung
    USER_UPDATED,
    // Vo hieu hoa nguoi dung
    USER_DEACTIVATED,
    // Doi mat khau nguoi dung
    USER_PASSWORD_CHANGED,
    // Thay doi phan cong vai tro
    ROLE_ASSIGNMENT_CHANGED,
    // Thay doi phan cong pham vi
    SCOPE_ASSIGNMENT_CHANGED,
    // Cap nhat ma tran quyen
    PERMISSION_MATRIX_UPDATED,
    // Cap nhat tham so he thong
    SYSTEM_PARAM_UPDATED,
    // Cap nhat danh muc dich vu
    SERVICE_CATALOG_UPDATED,
    // Ghi nhan vat tu tieu hao dich vu
    SERVICE_CONSUMPTION_POSTED,
    // Cho xu ly vat tu tieu hao dich vu
    SERVICE_CONSUMPTION_PENDING,
    // Dieu chinh cham cong
    ATTENDANCE_ADJUSTED,
    // Tinh bang luong
    PAYROLL_CALCULATED,
    // Khoa ky luong
    PAYROLL_PERIOD_LOCKED,
    // Mo lai ky luong
    PAYROLL_PERIOD_REOPENED,
    // Dieu chinh dong luong
    PAYROLL_LINE_ADJUSTED
}
