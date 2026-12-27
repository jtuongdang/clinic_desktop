package vn.clinicmanagement.api.service;

import vn.clinicmanagement.api.service.ClinicPortalService.ApiException;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.*;
import java.text.NumberFormat;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Enumeration;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Cổng thanh toán VNPay-QR mô phỏng dùng cho demo & kiểm thử Thu ngân.
 * Có đầy đủ chữ ký HMAC-SHA256 (vnp_SecureHash), hết hạn 15 phút, chống xác nhận lặp,
 * lưu vào bảng dbo.GiaoDichThanhToan (và dự phòng bộ nhớ nếu DB tạm tắt).
 */
public final class MockVnPayService {
    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final long TTL_SECONDS = 15 * 60L;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final byte[] hashSecret;
    private final int port;
    private final Map<String, TxnState> store = new ConcurrentHashMap<>();
    private final java.util.concurrent.ExecutorService dbWriter = java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "vnpay-mock-db");
        t.setDaemon(true);
        return t;
    });
    private volatile boolean tableEnsured = false;

    public MockVnPayService(String secret, int port) {
        if (secret == null || secret.isBlank()) {
            byte[] generated = new byte[32];
            new java.security.SecureRandom().nextBytes(generated);
            this.hashSecret = generated;
        } else {
            this.hashSecret = secret.trim().getBytes(StandardCharsets.UTF_8);
        }
        this.port = port;
    }

    public record CreateRequest(int invoiceId, BigDecimal amount, String orderInfo, String patientName) {}

    public record TxnResponse(
            String txnRef,
            int invoiceId,
            BigDecimal amount,
            String orderInfo,
            String patientName,
            String status,
            String transactionNo,
            String secureHash,
            String payUrl,
            String localPayUrl,
            long expiresAtEpochSec,
            String paidAt) {}

    public record ConfirmRequest(String action, String secureHash) {}

    private static final class TxnState {
        final String txnRef;
        final int invoiceId;
        final BigDecimal amount;
        final String orderInfo;
        final String patientName;
        final String secureHash;
        final long expiresAtEpochSec;
        volatile String status; // CHO_THANH_TOAN, THANH_CONG, DA_HUY, HET_HAN
        volatile String transactionNo;
        volatile String paidAt;

        TxnState(String txnRef, int invoiceId, BigDecimal amount, String orderInfo,
                 String patientName, String secureHash, long expiresAtEpochSec) {
            this.txnRef = txnRef;
            this.invoiceId = invoiceId;
            this.amount = amount;
            this.orderInfo = orderInfo;
            this.patientName = patientName;
            this.secureHash = secureHash;
            this.expiresAtEpochSec = expiresAtEpochSec;
            this.status = "CHO_THANH_TOAN";
        }
    }

    public TxnResponse create(CreateRequest req) {
        if (req == null || req.amount() == null || req.amount().signum() <= 0) {
            throw new ApiException(400, "VALIDATION_ERROR", "Số tiền thanh toán phải lớn hơn 0.");
        }
        String ts = LocalDateTime.now(ZONE).format(DateTimeFormatter.ofPattern("yyMMddHHmmss"));
        String txnRef = "VNP" + ts + String.format("%04d", RANDOM.nextInt(10000));
        String orderInfo = (req.orderInfo() != null && !req.orderInfo().isBlank())
                ? req.orderInfo().trim()
                : "Thanh toán viện phí HĐ #" + req.invoiceId();
        String patientName = (req.patientName() != null && !req.patientName().isBlank())
                ? req.patientName().trim()
                : "Khách hàng";
        long expiresAt = Instant.now().getEpochSecond() + TTL_SECONDS;
        String secureHash = sign(txnRef, req.invoiceId(), req.amount());

        TxnState state = new TxnState(txnRef, req.invoiceId(), req.amount(), orderInfo, patientName, secureHash, expiresAt);
        store.put(txnRef, state);
        persistInsertBestEffort(state);
        return toResponse(state);
    }

    public TxnResponse getStatus(String txnRef) {
        TxnState state = findTxn(txnRef);
        refreshExpiry(state);
        return toResponse(state);
    }

    public TxnResponse confirm(String txnRef, ConfirmRequest req) {
        TxnState state = findTxn(txnRef);
        synchronized (state) {
            refreshExpiry(state);
            if (req == null || req.secureHash() == null
                    || !MessageDigest.isEqual(state.secureHash.getBytes(StandardCharsets.UTF_8),
                    req.secureHash().trim().getBytes(StandardCharsets.UTF_8))) {
                throw new ApiException(403, "INVALID_SIGNATURE", "Chữ ký vnp_SecureHash không hợp lệ.");
            }
            if ("HET_HAN".equals(state.status)) {
                throw new ApiException(409, "EXPIRED", "Giao dịch đã hết hạn. Vui lòng tạo mã QR mới.");
            }
            if ("THANH_CONG".equals(state.status) || "DA_HUY".equals(state.status)) {
                return toResponse(state); // Idempotent
            }
            String action = req.action() != null ? req.action().trim().toUpperCase(Locale.ROOT) : "PAY";
            if ("CANCEL".equals(action)) {
                state.status = "DA_HUY";
            } else {
                state.status = "THANH_CONG";
                state.transactionNo = "14" + String.format("%06d", RANDOM.nextInt(1_000_000));
                state.paidAt = LocalDateTime.now(ZONE).format(DateTimeFormatter.ofPattern("HH:mm:ss dd/MM/yyyy"));
            }
            persistUpdateBestEffort(state);
            return toResponse(state);
        }
    }

    public String renderCheckoutHtml(String txnRef) {
        TxnState state = findTxn(txnRef);
        refreshExpiry(state);
        NumberFormat nf = NumberFormat.getInstance(Locale.forLanguageTag("vi-VN"));
        String amountText = nf.format(state.amount) + " ₫";
        long remainingSec = Math.max(0, state.expiresAtEpochSec - Instant.now().getEpochSecond());

        return """
                <!doctype html>
                <html lang="vi">
                <head>
                  <meta charset="utf-8">
                  <meta name="viewport" content="width=device-width, initial-scale=1">
                  <title>VNPay-QR Mô Phỏng | %s</title>
                  <style>
                    * { box-sizing: border-box; font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif; }
                    body { margin: 0; min-height: 100vh; background: linear-gradient(155deg, #005baa 0%%, #003b73 100%%); display: flex; align-items: center; justify-content: center; padding: 16px; color: #1e293b; }
                    .card { width: 100%%; max-width: 420px; background: #fff; border-radius: 16px; box-shadow: 0 24px 60px rgba(0,0,0,0.28); overflow: hidden; }
                    .top { background: #f8fafc; padding: 18px 22px; border-bottom: 1px solid #e2e8f0; display: flex; align-items: center; justify-content: space-between; }
                    .brand { font-weight: 800; font-size: 20px; letter-spacing: -0.02em; }
                    .brand span:first-child { color: #e51c23; }
                    .brand span:last-child { color: #005baa; }
                    .badge { font-size: 11px; font-weight: 700; background: #e0f2fe; color: #0369a1; padding: 4px 10px; border-radius: 99px; }
                    .body { padding: 22px; }
                    .amount-box { text-align: center; background: #f0f9ff; border: 1px solid #bae6fd; border-radius: 12px; padding: 16px; margin-bottom: 18px; }
                    .amount-box small { color: #475569; font-size: 13px; display: block; }
                    .amount-box strong { color: #005baa; font-size: 28px; display: block; margin-top: 4px; }
                    dl { margin: 0 0 18px; display: grid; grid-template-columns: 42%% 58%%; gap: 10px 8px; font-size: 14px; }
                    dt { color: #64748b; }
                    dd { margin: 0; font-weight: 600; text-align: right; word-break: break-word; }
                    .mono { font-family: ui-monospace, SFMono-Regular, Menlo, monospace; font-size: 12px; }
                    .timer { text-align: center; font-size: 13px; color: #b45309; background: #fffbeb; border: 1px solid #fde68a; border-radius: 8px; padding: 8px; margin-bottom: 16px; }
                    .actions { display: grid; gap: 10px; }
                    button { height: 48px; border-radius: 10px; border: 0; font-size: 15px; font-weight: 700; cursor: pointer; transition: opacity 0.15s; }
                    button:disabled { opacity: 0.5; cursor: not-allowed; }
                    .pay { background: #005baa; color: #fff; }
                    .pay:hover:not(:disabled) { background: #00498a; }
                    .cancel { background: #f1f5f9; color: #b91c1c; }
                    .cancel:hover:not(:disabled) { background: #fee2e2; }
                    .result { text-align: center; padding: 14px; border-radius: 10px; font-weight: 600; font-size: 15px; }
                    .ok { background: #ecfdf5; color: #047857; border: 1px solid #a7f3d0; }
                    .err { background: #fef2f2; color: #b91c1c; border: 1px solid #fecaca; }
                  </style>
                </head>
                <body>
                  <div class="card">
                    <div class="top">
                      <div class="brand"><span>VN</span><span>PAY-QR</span></div>
                      <span class="badge">MÔI TRƯỜNG MÔ PHỎNG</span>
                    </div>
                    <div class="body">
                      <div class="amount-box">
                        <small>Phòng khám Đa khoa Cần Thơ</small>
                        <strong>%s</strong>
                      </div>
                      <dl>
                        <dt>Mã giao dịch</dt><dd class="mono">%s</dd>
                        <dt>Hóa đơn</dt><dd>#%d</dd>
                        <dt>Bệnh nhân</dt><dd>%s</dd>
                        <dt>Nội dung</dt><dd>%s</dd>
                        <dt>Chữ ký HMAC</dt><dd class="mono">%s…</dd>
                      </dl>
                      <div id="statusArea"></div>
                      <div id="actionArea">
                        <div class="timer">Giao dịch hết hạn sau: <b id="countdown">--:--</b></div>
                        <div class="actions">
                          <button class="pay" id="btnPay" onclick="submitAction('PAY')">✓ Xác nhận thanh toán thành công</button>
                          <button class="cancel" id="btnCancel" onclick="submitAction('CANCEL')">Hủy giao dịch</button>
                        </div>
                      </div>
                    </div>
                  </div>
                  <script>
                    const txnRef = %s;
                    const secureHash = %s;
                    const initialStatus = %s;
                    const initialTxnNo = %s;
                    let remaining = %d;

                    function renderDone(status, txnNo) {
                      document.getElementById('actionArea').style.display = 'none';
                      const area = document.getElementById('statusArea');
                      if (status === 'THANH_CONG') {
                        area.innerHTML = '<div class="result ok">✓ Thanh toán thành công!<br><small>Mã VNPay: ' + (txnNo || '') + '<br>Màn hình Thu ngân sẽ tự động cập nhật ngay.</small></div>';
                      } else if (status === 'DA_HUY') {
                        area.innerHTML = '<div class="result err">✕ Giao dịch đã bị hủy.</div>';
                      } else if (status === 'HET_HAN') {
                        area.innerHTML = '<div class="result err">⏱ Giao dịch đã hết hạn. Vui lòng tạo mã QR mới tại quầy.</div>';
                      }
                    }

                    if (initialStatus !== 'CHO_THANH_TOAN') {
                      renderDone(initialStatus, initialTxnNo);
                    } else {
                      const tick = () => {
                        if (remaining <= 0) { renderDone('HET_HAN', ''); return; }
                        const m = String(Math.floor(remaining / 60)).padStart(2, '0');
                        const s = String(remaining %% 60).padStart(2, '0');
                        document.getElementById('countdown').textContent = m + ':' + s;
                        remaining--;
                        setTimeout(tick, 1000);
                      };
                      tick();
                    }

                    async function submitAction(action) {
                      document.getElementById('btnPay').disabled = true;
                      document.getElementById('btnCancel').disabled = true;
                      try {
                        const r = await fetch('/api/vnpay-mock/confirm/' + encodeURIComponent(txnRef), {
                          method: 'POST',
                          headers: { 'Content-Type': 'application/json' },
                          body: JSON.stringify({ action, secureHash })
                        });
                        const data = await r.json();
                        if (!r.ok) throw new Error(data.message || 'Lỗi xác nhận giao dịch');
                        renderDone(data.status, data.transactionNo);
                      } catch (e) {
                        document.getElementById('statusArea').innerHTML = '<div class="result err">' + e.message + '</div>';
                        document.getElementById('btnPay').disabled = false;
                        document.getElementById('btnCancel').disabled = false;
                      }
                    }
                  </script>
                </body>
                </html>
                """.formatted(
                esc(state.txnRef),
                esc(amountText),
                esc(state.txnRef),
                state.invoiceId,
                esc(state.patientName),
                esc(state.orderInfo),
                esc(state.secureHash.substring(0, Math.min(16, state.secureHash.length()))),
                jsStr(state.txnRef),
                jsStr(state.secureHash),
                jsStr(state.status),
                jsStr(state.transactionNo != null ? state.transactionNo : ""),
                remainingSec
        );
    }

    private TxnState findTxn(String txnRef) {
        if (txnRef == null || txnRef.isBlank()) {
            throw new ApiException(404, "NOT_FOUND", "Không tìm thấy mã giao dịch.");
        }
        TxnState state = store.get(txnRef.trim());
        if (state == null) {
            throw new ApiException(404, "NOT_FOUND", "Không tìm thấy giao dịch: " + txnRef);
        }
        return state;
    }

    private void refreshExpiry(TxnState state) {
        if ("CHO_THANH_TOAN".equals(state.status) && Instant.now().getEpochSecond() > state.expiresAtEpochSec) {
            state.status = "HET_HAN";
            persistUpdateBestEffort(state);
        }
    }

    private TxnResponse toResponse(TxnState s) {
        String lanHost = detectLanIp();
        String payUrl = "http://" + lanHost + ":" + port + "/pay/" + s.txnRef;
        String localPayUrl = "http://127.0.0.1:" + port + "/pay/" + s.txnRef;
        return new TxnResponse(
                s.txnRef, s.invoiceId, s.amount, s.orderInfo, s.patientName,
                s.status, s.transactionNo, s.secureHash, payUrl, localPayUrl,
                s.expiresAtEpochSec, s.paidAt);
    }

    private String sign(String txnRef, int invoiceId, BigDecimal amount) {
        try {
            String data = "vnp_TxnRef=" + txnRef + "&vnp_OrderInfo=HD" + invoiceId
                    + "&vnp_Amount=" + amount.stripTrailingZeros().toPlainString();
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(hashSecret, "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("Không thể ký giao dịch.", e);
        }
    }

    private void ensureTableBestEffort(Connection conn) throws SQLException {
        if (tableEnsured) return;
        try (Statement st = conn.createStatement()) {
            st.execute("""
                    IF OBJECT_ID('dbo.GiaoDichThanhToan', 'U') IS NULL
                    CREATE TABLE dbo.GiaoDichThanhToan (
                        id INT IDENTITY(1,1) PRIMARY KEY,
                        maGiaoDich VARCHAR(64) NOT NULL UNIQUE,
                        maHoaDon INT NOT NULL,
                        soTien DECIMAL(18,2) NOT NULL,
                        congThanhToan VARCHAR(32) NOT NULL DEFAULT 'VNPAY_MOCK',
                        noiDung NVARCHAR(300) NULL,
                        trangThai VARCHAR(32) NOT NULL DEFAULT 'CHO_THANH_TOAN',
                        maThamChieuNgoai VARCHAR(64) NULL,
                        chuKyHash VARCHAR(128) NOT NULL,
                        hetHanLuc DATETIME2 NOT NULL,
                        thanhToanLuc DATETIME2 NULL,
                        createdAt DATETIME2 NOT NULL DEFAULT SYSDATETIME()
                    )
                    """);
            tableEnsured = true;
        }
    }

    private void persistInsertBestEffort(TxnState s) {
        dbWriter.submit(() -> {
            try (Connection conn = SqlConnection.getConnection()) {
                ensureTableBestEffort(conn);
                try (PreparedStatement ps = conn.prepareStatement("""
                        INSERT INTO dbo.GiaoDichThanhToan
                            (maGiaoDich, maHoaDon, soTien, congThanhToan, noiDung, trangThai, chuKyHash, hetHanLuc)
                        VALUES (?, ?, ?, 'VNPAY_MOCK', ?, ?, ?, ?)
                        """)) {
                    ps.setString(1, s.txnRef);
                    ps.setInt(2, s.invoiceId);
                    ps.setBigDecimal(3, s.amount);
                    ps.setString(4, s.orderInfo);
                    ps.setString(5, s.status);
                    ps.setString(6, s.secureHash);
                    ps.setTimestamp(7, Timestamp.from(Instant.ofEpochSecond(s.expiresAtEpochSec)));
                    ps.executeUpdate();
                }
            } catch (Exception ignored) {
                // Giữ trạng thái trong bộ nhớ để demo vẫn chạy mượt kể cả khi DB tạm ngắt
            }
        });
    }

    private void persistUpdateBestEffort(TxnState s) {
        dbWriter.submit(() -> {
            try (Connection conn = SqlConnection.getConnection()) {
                ensureTableBestEffort(conn);
                try (PreparedStatement ps = conn.prepareStatement("""
                        UPDATE dbo.GiaoDichThanhToan
                        SET trangThai = ?, maThamChieuNgoai = ?,
                            thanhToanLuc = CASE WHEN ? = 'THANH_CONG' THEN SYSDATETIME() ELSE thanhToanLuc END
                        WHERE maGiaoDich = ?
                        """)) {
                    ps.setString(1, s.status);
                    ps.setString(2, s.transactionNo);
                    ps.setString(3, s.status);
                    ps.setString(4, s.txnRef);
                    ps.executeUpdate();
                }
            } catch (Exception ignored) {
            }
        });
    }

    private static String detectLanIp() {
        try {
            Enumeration<NetworkInterface> nics = NetworkInterface.getNetworkInterfaces();
            while (nics != null && nics.hasMoreElements()) {
                NetworkInterface nic = nics.nextElement();
                if (!nic.isUp() || nic.isLoopback() || nic.isVirtual()) continue;
                Enumeration<InetAddress> addrs = nic.getInetAddresses();
                while (addrs.hasMoreElements()) {
                    InetAddress addr = addrs.nextElement();
                    if (addr instanceof Inet4Address && addr.isSiteLocalAddress()) {
                        return addr.getHostAddress();
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return "127.0.0.1";
    }

    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private static String jsStr(String s) {
        if (s == null) return "\"\"";
        return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + "\"";
    }
}
