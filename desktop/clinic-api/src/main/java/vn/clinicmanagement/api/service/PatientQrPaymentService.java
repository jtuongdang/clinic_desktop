package vn.clinicmanagement.api.service;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import vn.clinicmanagement.api.service.ClinicPortalService.ApiException;
import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.billing.record.RecordThanhToanHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.infrastructure.persistence.hethong.KiemToanWriteRepository;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.vienphi.hoadon.HoaDonRepository;

/** Giao dịch VNPay-QR mô phỏng của bệnh nhân, độc lập với phiên thu ngân tại quầy. */
public final class PatientQrPaymentService {
    private static final String GATEWAY = "VNPAY_PATIENT_MOCK";
    private static final String PENDING = "CHO_THANH_TOAN";
    private static final String PAID = "THANH_CONG";
    private static final String COLLECTOR_CODE = "SYS-VNPAY-QR";
    private static final String COLLECTOR_LOGIN = "system-vnpay-qr";
    private static final String INVOICE_COLUMNS = """
            h.id, h.soHoaDon, h.maLuotKham, h.maBenhNhan, h.trangThai, h.daThanhToan,
            CONVERT(varchar(10), lk.ngayKham, 23) AS visitDate,
            h.soTienBenhNhanChiTra - h.daThanhToan AS balance
            """;
    private static final String VISIT_JOIN = """
            JOIN dbo.LuotKham lk ON lk.id = h.maLuotKham AND lk.maCoSo = h.maCoSo
                AND lk.maBenhNhan = h.maBenhNhan AND lk.isDeleted = 0
                AND ISNULL(lk.trangThai, '') <> 'DA_HUY'
            """;
    private static final String PAYMENT_COLUMNS = """
            maGiaoDich, maHoaDon, soTien, chuKyHash,
            CASE WHEN trangThai = 'CHO_THANH_TOAN' AND hetHanLuc <= SYSUTCDATETIME()
                THEN 'HET_HAN' ELSE trangThai END AS status
            """;

    private final int facilityId;
    private final int port;
    private final JdbcGiaoDichQuanLy transactions = new JdbcGiaoDichQuanLy();
    private final JdbcConnectionProvider connections = new JdbcConnectionProvider(transactions);
    private final KiemToanWriteRepository audit = new KiemToanWriteRepository(connections, SqlConnection::getConnection);
    private final RecordThanhToanHandler receipts = new RecordThanhToanHandler(new HoaDonRepository(connections), audit, transactions);

    public PatientQrPaymentService(int facilityId, int port) {
        this.facilityId = facilityId;
        this.port = port;
    }

    public record Invoice(int id, String number, int visitId, String visitDate, BigDecimal amountDue, BigDecimal amountPaid) {}
    public record Payment(String reference, int invoiceId, BigDecimal amount, String status, String payUrl) {}
    private record PaymentRow(String reference, int invoiceId, BigDecimal amount, String status, String proof) {}
    private record InvoiceRow(Invoice invoice, int patientId, String status) {}

    public List<Invoice> invoices(int patientId, Integer visitId) throws SQLException {
        String sql = "SELECT TOP (100) " + INVOICE_COLUMNS + " FROM dbo.HoaDon h " + VISIT_JOIN + """
                WHERE h.maBenhNhan = ? AND h.maCoSo = ? AND h.isDeleted = 0 AND h.trangThai <> 'DA_HUY'
                """ + (visitId != null ? " AND h.maLuotKham = ? " : "") + " ORDER BY h.ngayLap DESC, h.id DESC";
        try (Connection connection = SqlConnection.getConnection(); var statement = connection.prepareStatement(sql)) {
            statement.setInt(1, patientId);
            statement.setInt(2, facilityId);
            if (visitId != null) statement.setInt(3, visitId);
            List<Invoice> invoices = new ArrayList<>();
            try (var rows = statement.executeQuery()) {
                while (rows.next()) invoices.add(invoiceRow(rows).invoice());
            }
            return invoices;
        }
    }

    public Payment create(int patientId, int invoiceId) {
        return write(connection -> {
            InvoiceRow row = invoice(connection, invoiceId, patientId, true);
            BigDecimal amount = payableAmount(row);
            try (var statement = connection.prepareStatement("SELECT TOP (1) " + PAYMENT_COLUMNS + """
                    FROM dbo.GiaoDichThanhToan
                    WHERE maHoaDon = ? AND congThanhToan = ? AND soTien = ?
                        AND trangThai = 'CHO_THANH_TOAN' AND hetHanLuc > SYSUTCDATETIME()
                    ORDER BY id DESC
                    """)) {
                statement.setInt(1, invoiceId);
                statement.setString(2, GATEWAY);
                statement.setBigDecimal(3, amount);
                try (var rows = statement.executeQuery()) {
                    if (rows.next()) return view(paymentRow(rows));
                }
            }
            String reference = UUID.randomUUID().toString();
            String proof = UUID.randomUUID().toString();
            try (var statement = connection.prepareStatement("""
                    INSERT INTO dbo.GiaoDichThanhToan
                        (maGiaoDich, maHoaDon, soTien, congThanhToan, noiDung, chuKyHash, hetHanLuc)
                    VALUES (?, ?, ?, ?, N'VNPay-QR mô phỏng qua cổng bệnh nhân', ?, DATEADD(minute, 15, SYSUTCDATETIME()))
                    """)) {
                statement.setString(1, reference);
                statement.setInt(2, invoiceId);
                statement.setBigDecimal(3, amount);
                statement.setString(4, GATEWAY);
                statement.setString(5, proof);
                statement.executeUpdate();
            }
            return view(new PaymentRow(reference, invoiceId, amount, PENDING, proof));
        });
    }

    public Payment status(int patientId, String reference) throws SQLException {
        try (Connection connection = SqlConnection.getConnection()) {
            PaymentRow payment = payment(connection, reference);
            invoice(connection, payment.invoiceId(), patientId, false);
            return view(payment);
        }
    }

    public Payment checkout(String reference, String proof) throws SQLException {
        try (Connection connection = SqlConnection.getConnection()) {
            PaymentRow payment = payment(connection, reference);
            checkProof(payment, proof);
            invoice(connection, payment.invoiceId(), null, false);
            return view(payment);
        }
    }

    public Payment confirm(String reference, Integer patientId, String proof) {
        return write(connection -> {
            PaymentRow payment = payment(connection, reference);
            if (patientId == null) checkProof(payment, proof);
            InvoiceRow invoice = invoice(connection, payment.invoiceId(), patientId, true);
            payment = payment(connection, reference);
            if (!PENDING.equals(payment.status())) return view(payment);
            if (payableAmount(invoice).compareTo(payment.amount()) != 0) {
                throw new ApiException(409, "INVOICE_CHANGED", "Số tiền còn nợ đã thay đổi. Vui lòng tạo mã QR mới.");
            }

            int collector = systemCollector(connection);
            UUID requestId = UUID.fromString(reference);
            var receipt = receipts.recordPatientQr(payment.invoiceId(), payment.amount(), facilityId,
                    invoice.patientId(), collector, requestId, "VNPay-QR mô phỏng | " + reference);
            if (receipt.isFailure()) throw new ApiException(409, "PAYMENT_CONFLICT",
                    receipt.getError().orElseThrow().thongDiep());

            try (var statement = connection.prepareStatement("""
                    UPDATE dbo.GiaoDichThanhToan
                    SET trangThai = 'THANH_CONG', thanhToanLuc = SYSUTCDATETIME(), maThamChieuNgoai = ?
                    WHERE maGiaoDich = ? AND congThanhToan = ?
                    """)) {
                statement.setString(1, String.valueOf(receipt.valueOrThrow().idPhieuThu()));
                statement.setString(2, reference);
                statement.setString(3, GATEWAY);
                statement.executeUpdate();
            }
            audit.recordTrongGiaoDichHienTai(new HeThongKiemToanNhapLieu(
                    collector, null, null, facilityId, null,
                    KiemToanHanhDongMa.BILL_PAYMENT_COLLECTED, KiemToanTaiNguyenLoai.INVOICE, payment.invoiceId(),
                    KiemToanKetQua.SUCCESS, null, Instant.now(), "VNPAY-QR-MOCK", requestId));
            return view(new PaymentRow(reference, payment.invoiceId(), payment.amount(), PAID, payment.proof()));
        });
    }

    private InvoiceRow invoice(Connection connection, int invoiceId, Integer patientId, boolean lock) throws SQLException {
        String sql = "SELECT " + INVOICE_COLUMNS + " FROM dbo.HoaDon h "
                + (lock ? "WITH (UPDLOCK, HOLDLOCK) " : "") + VISIT_JOIN
                + " WHERE h.id = ? AND h.maCoSo = ? AND h.isDeleted = 0"
                + (patientId != null ? " AND h.maBenhNhan = ?" : "");
        try (var statement = connection.prepareStatement(sql)) {
            statement.setInt(1, invoiceId);
            statement.setInt(2, facilityId);
            if (patientId != null) statement.setInt(3, patientId);
            try (var row = statement.executeQuery()) {
                if (row.next()) return invoiceRow(row);
            }
        }
        throw new ApiException(404, "INVOICE_NOT_FOUND", "Không tìm thấy hóa đơn.");
    }

    private static InvoiceRow invoiceRow(ResultSet row) throws SQLException {
        return new InvoiceRow(new Invoice(row.getInt("id"), row.getString("soHoaDon"), row.getInt("maLuotKham"),
                row.getString("visitDate"), row.getBigDecimal("balance").max(BigDecimal.ZERO), row.getBigDecimal("daThanhToan")),
                row.getInt("maBenhNhan"), row.getString("trangThai"));
    }

    private static BigDecimal payableAmount(InvoiceRow row) {
        BigDecimal amount = row.invoice().amountDue();
        if (amount.signum() <= 0 || "DA_HUY".equals(row.status()) || "DA_THANH_TOAN".equals(row.status())) {
            throw new ApiException(409, "INVOICE_NOT_PAYABLE", "Hóa đơn không còn khoản phải thanh toán.");
        }
        return amount;
    }

    private static PaymentRow payment(Connection connection, String reference) throws SQLException {
        try (var statement = connection.prepareStatement("SELECT " + PAYMENT_COLUMNS
                + " FROM dbo.GiaoDichThanhToan WHERE maGiaoDich = ? AND congThanhToan = ?")) {
            statement.setString(1, reference);
            statement.setString(2, GATEWAY);
            try (var row = statement.executeQuery()) {
                if (row.next()) return paymentRow(row);
            }
        }
        throw new ApiException(404, "PAYMENT_NOT_FOUND", "Không tìm thấy giao dịch QR.");
    }

    private static PaymentRow paymentRow(ResultSet row) throws SQLException {
        return new PaymentRow(row.getString("maGiaoDich"), row.getInt("maHoaDon"), row.getBigDecimal("soTien"),
                row.getString("status"), row.getString("chuKyHash"));
    }

    private static void checkProof(PaymentRow payment, String proof) {
        if (proof == null || !MessageDigest.isEqual(payment.proof().getBytes(StandardCharsets.UTF_8),
                proof.getBytes(StandardCharsets.UTF_8))) {
            throw new ApiException(404, "PAYMENT_NOT_FOUND", "Không tìm thấy giao dịch QR.");
        }
    }

    private Payment view(PaymentRow payment) {
        String configuredBase = System.getenv("CLINIC_QR_PUBLIC_BASE_URL");
        String base = configuredBase == null || configuredBase.isBlank()
                ? "http://" + MockVnPayService.detectLanIp() + ":" + port
                : configuredBase.strip().replaceAll("/+$", "");
        String url = PENDING.equals(payment.status())
                ? base + "/pay/patient/" + payment.reference() + "?proof=" + payment.proof() : null;
        return new Payment(payment.reference(), payment.invoiceId(), payment.amount(), payment.status(), url);
    }

    private static int systemCollector(Connection connection) throws SQLException {
        // Phiếu thu hiện yêu cầu mã người thu. Bản ghi dịch vụ không có mật khẩu hoặc quyền đăng nhập.
        try (var statement = connection.prepareStatement("""
                SELECT id, hoatDong, username, passwordHash FROM dbo.NhanVien WITH (UPDLOCK, HOLDLOCK)
                WHERE maNhanVien = ?
                """)) {
            statement.setString(1, COLLECTOR_CODE);
            try (var row = statement.executeQuery()) {
                if (row.next()) {
                    if (row.getBoolean("hoatDong") || !COLLECTOR_LOGIN.equals(row.getString("username"))
                            || row.getString("passwordHash") != null) {
                        throw new IllegalStateException("Invalid VNPay-QR service receiver.");
                    }
                    return row.getInt("id");
                }
            }
        }
        try (var statement = connection.prepareStatement("""
                INSERT INTO dbo.NhanVien (maNhanVien, ho, ten, username, hoatDong)
                OUTPUT INSERTED.id VALUES (?, N'Hệ thống', N'VNPay-QR', ?, 0)
                """)) {
            statement.setString(1, COLLECTOR_CODE);
            statement.setString(2, COLLECTOR_LOGIN);
            try (var row = statement.executeQuery()) {
                if (row.next()) return row.getInt(1);
            }
        }
        throw new IllegalStateException("Could not create VNPay-QR service receiver.");
    }

    private <T> T write(SqlOperation<T> operation) {
        var result = transactions.inTransaction(() -> {
            try (var lease = connections.acquire()) {
                return KetQua.success(operation.run(lease.connection()));
            } catch (ApiException error) {
                return KetQua.<T>failure(error.code(), error.getMessage());
            } catch (SQLException error) {
                throw new IllegalStateException("Could not update the simulated QR payment.", error);
            }
        });
        if (result.isFailure()) {
            var error = result.getError().orElseThrow();
            int status = switch (error.ma()) {
                case "PAYMENT_NOT_FOUND", "INVOICE_NOT_FOUND" -> 404;
                case "INVOICE_CHANGED", "INVOICE_NOT_PAYABLE", "PAYMENT_CONFLICT" -> 409;
                default -> 503;
            };
            throw new ApiException(status, error.ma(), error.thongDiep());
        }
        return result.valueOrThrow();
    }

    @FunctionalInterface
    private interface SqlOperation<T> {
        T run(Connection connection) throws SQLException;
    }
}
