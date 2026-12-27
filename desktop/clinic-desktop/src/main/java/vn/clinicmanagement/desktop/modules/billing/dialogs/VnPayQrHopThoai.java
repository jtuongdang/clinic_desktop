package vn.clinicmanagement.desktop.modules.billing.dialogs;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Hộp thoại thanh toán VNPay-QR mô phỏng cho màn hình Thu ngân.
 * Gọi clinic-api tạo giao dịch, vẽ mã QR (quét được bằng điện thoại cùng Wi-Fi hoặc mở trên trình duyệt),
 * tự động kiểm tra trạng thái mỗi 1.5 giây và báo về cho Thu ngân gạch nợ tự động.
 */
public final class VnPayQrHopThoai extends JDialog {
    public record VnPayResult(String txnRef, String transactionNo) {}

    private static final String DEFAULT_API = "http://127.0.0.1:8080";
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final String apiBase;
    private final int invoiceId;
    private final BigDecimal amount;
    private final String orderInfo;
    private final String patientName;
    private final Consumer<VnPayResult> onPaid;

    private final JLabel lblQr = new JLabel("Đang tạo mã QR VNPay…", SwingConstants.CENTER);
    private final JLabel lblStatus = new JLabel("Đang kết nối cổng VNPay-QR mô phỏng…", SwingConstants.CENTER);
    private final JLabel lblTxnRef = new JLabel("—");
    private final JButton btnOpenBrowser = new JButton("Mở trang thanh toán trên trình duyệt");
    private final JButton btnClose = new JButton("Đóng");

    private volatile String txnRef;
    private volatile String payUrl;
    private volatile String localPayUrl;
    private volatile long expiresAtEpochSec;
    private Timer pollTimer;
    private boolean finished = false;

    public VnPayQrHopThoai(
            Window owner,
            int invoiceId,
            BigDecimal amount,
            String orderInfo,
            String patientName,
            Consumer<VnPayResult> onPaid) {
        super(owner, "Thanh toán VNPay-QR (Mô phỏng)", ModalityType.APPLICATION_MODAL);
        String env = System.getenv("CLINIC_API_URL");
        this.apiBase = (env != null && !env.isBlank()) ? env.trim().replaceAll("/+$", "") : DEFAULT_API;
        this.invoiceId = invoiceId;
        this.amount = amount;
        this.orderInfo = orderInfo != null ? orderInfo : ("Thanh toán viện phí HĐ #" + invoiceId);
        this.patientName = patientName != null ? patientName : "Khách hàng";
        this.onPaid = onPaid;

        buildUi();
        setSize(450, 560);
        setResizable(false);
        setLocationRelativeTo(owner);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        createTransactionAsync();
    }

    private void buildUi() {
        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(Color.WHITE);
        root.setBorder(new EmptyBorder(16, 20, 16, 20));

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel title = new JLabel("<html><span style='color:#e51c23;font-weight:bold'>VN</span><span style='color:#005baa;font-weight:bold'>PAY-QR</span> · Phòng khám Đa khoa Cần Thơ</html>");
        title.setFont(new Font("Arial", Font.BOLD, 16));
        header.add(title, BorderLayout.WEST);
        root.add(header, BorderLayout.NORTH);

        // Center: QR + Info
        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));

        NumberFormat nf = NumberFormat.getInstance(Locale.forLanguageTag("vi-VN"));
        JLabel lblAmount = new JLabel(nf.format(amount) + " ₫", SwingConstants.CENTER);
        lblAmount.setFont(new Font("Arial", Font.BOLD, 24));
        lblAmount.setForeground(new Color(0, 91, 170));
        lblAmount.setAlignmentX(Component.CENTER_ALIGNMENT);
        center.add(lblAmount);
        center.add(Box.createVerticalStrut(10));

        lblQr.setPreferredSize(new Dimension(260, 260));
        lblQr.setMaximumSize(new Dimension(260, 260));
        lblQr.setMinimumSize(new Dimension(260, 260));
        lblQr.setAlignmentX(Component.CENTER_ALIGNMENT);
        lblQr.setBorder(BorderFactory.createLineBorder(new Color(205, 218, 232), 1));
        lblQr.setOpaque(true);
        lblQr.setBackground(new Color(248, 250, 252));
        center.add(lblQr);
        center.add(Box.createVerticalStrut(10));

        JPanel infoGrid = new JPanel(new GridLayout(3, 2, 8, 4));
        infoGrid.setOpaque(false);
        infoGrid.setMaximumSize(new Dimension(400, 72));
        infoGrid.add(mutedLabel("Hóa đơn:"));
        infoGrid.add(boldLabel("#" + invoiceId + " · " + patientName));
        infoGrid.add(mutedLabel("Mã giao dịch:"));
        lblTxnRef.setFont(new Font("Monospaced", Font.BOLD, 12));
        infoGrid.add(lblTxnRef);
        infoGrid.add(mutedLabel("Nội dung:"));
        infoGrid.add(boldLabel(orderInfo));
        center.add(infoGrid);
        center.add(Box.createVerticalStrut(10));

        lblStatus.setFont(new Font("Arial", Font.BOLD, 13));
        lblStatus.setForeground(new Color(180, 83, 9));
        lblStatus.setAlignmentX(Component.CENTER_ALIGNMENT);
        center.add(lblStatus);

        root.add(center, BorderLayout.CENTER);

        // Footer buttons
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        footer.setOpaque(false);
        btnOpenBrowser.setEnabled(false);
        btnOpenBrowser.addActionListener(e -> openCheckoutInBrowser());
        btnClose.addActionListener(e -> dispose());
        footer.add(btnOpenBrowser);
        footer.add(btnClose);
        root.add(footer, BorderLayout.SOUTH);

        setContentPane(root);
    }

    private void createTransactionAsync() {
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                String json = "{"
                        + "\"invoiceId\":" + invoiceId + ","
                        + "\"amount\":" + amount.stripTrailingZeros().toPlainString() + ","
                        + "\"orderInfo\":\"" + escJson(orderInfo) + "\","
                        + "\"patientName\":\"" + escJson(patientName) + "\""
                        + "}";
                HttpRequest req = HttpRequest.newBuilder()
                        .uri(URI.create(apiBase + "/api/vnpay-mock/create"))
                        .header("Content-Type", "application/json")
                        .timeout(Duration.ofSeconds(6))
                        .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
                        .build();
                HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
                if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
                    throw new IllegalStateException("Cổng VNPay mô phỏng trả lỗi HTTP " + resp.statusCode());
                }
                return resp.body();
            }

            @Override
            protected void done() {
                try {
                    String body = get();
                    txnRef = jsonString(body, "txnRef");
                    payUrl = jsonString(body, "payUrl");
                    localPayUrl = jsonString(body, "localPayUrl");
                    expiresAtEpochSec = jsonLong(body, "expiresAtEpochSec");
                    lblTxnRef.setText(txnRef);
                    lblQr.setText("");
                    lblQr.setIcon(new ImageIcon(renderQr(payUrl, 252)));
                    btnOpenBrowser.setEnabled(true);
                    lblStatus.setText("Quét mã QR bằng điện thoại hoặc bấm mở trình duyệt để thanh toán");
                    startPolling();
                } catch (Exception ex) {
                    lblQr.setText("<html><center>Không kết nối được<br><b>clinic-api (" + apiBase + ")</b><br>Hãy chạy ./run-api.sh</center></html>");
                    lblStatus.setForeground(new Color(185, 28, 28));
                    lblStatus.setText("Lỗi kết nối cổng VNPay mô phỏng");
                }
            }
        }.execute();
    }

    private void startPolling() {
        pollTimer = new Timer(1500, e -> pollOnce());
        pollTimer.start();
    }

    private void pollOnce() {
        if (finished || txnRef == null || txnRef.isBlank()) return;
        long remain = Math.max(0, expiresAtEpochSec - Instant.now().getEpochSecond());
        lblStatus.setText(String.format("Đang chờ xác nhận thanh toán… (%02d:%02d)", remain / 60, remain % 60));

        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                HttpRequest req = HttpRequest.newBuilder()
                        .uri(URI.create(apiBase + "/api/vnpay-mock/status/" + txnRef))
                        .timeout(Duration.ofSeconds(4))
                        .GET()
                        .build();
                HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
                return resp.statusCode() == 200 ? resp.body() : "";
            }

            @Override
            protected void done() {
                if (finished) return;
                try {
                    String body = get();
                    if (body == null || body.isBlank()) return;
                    String status = jsonString(body, "status");
                    if ("THANH_CONG".equals(status)) {
                        finished = true;
                        stopPolling();
                        String txnNo = jsonString(body, "transactionNo");
                        lblStatus.setForeground(new Color(4, 120, 87));
                        lblStatus.setText("✓ Thanh toán thành công! Mã VNPay: " + txnNo);
                        dispose();
                        if (onPaid != null) {
                            onPaid.accept(new VnPayResult(txnRef, txnNo));
                        }
                    } else if ("DA_HUY".equals(status)) {
                        finished = true;
                        stopPolling();
                        lblStatus.setForeground(new Color(185, 28, 28));
                        lblStatus.setText("✕ Khách hàng đã hủy giao dịch.");
                    } else if ("HET_HAN".equals(status)) {
                        finished = true;
                        stopPolling();
                        lblStatus.setForeground(new Color(185, 28, 28));
                        lblStatus.setText("⏱ Mã QR đã hết hạn. Vui lòng tạo lại.");
                    }
                } catch (Exception ignored) {
                }
            }
        }.execute();
    }

    private void openCheckoutInBrowser() {
        String url = (localPayUrl != null && !localPayUrl.isBlank()) ? localPayUrl : payUrl;
        if (url == null || url.isBlank()) return;
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(URI.create(url));
            } else {
                JOptionPane.showMessageDialog(this, "Mở đường dẫn sau trên trình duyệt:\n" + url);
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Mở đường dẫn sau trên trình duyệt:\n" + url);
        }
    }

    private void stopPolling() {
        if (pollTimer != null) {
            pollTimer.stop();
            pollTimer = null;
        }
    }

    @Override
    public void dispose() {
        finished = true;
        stopPolling();
        super.dispose();
    }

    private static BufferedImage renderQr(String text, int size) throws Exception {
        BitMatrix matrix = new QRCodeWriter().encode(
                text,
                BarcodeFormat.QR_CODE,
                size,
                size,
                Map.of(EncodeHintType.MARGIN, 1, EncodeHintType.CHARACTER_SET, "UTF-8"));
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
        for (int x = 0; x < size; x++) {
            for (int y = 0; y < size; y++) {
                img.setRGB(x, y, matrix.get(x, y) ? 0xFF003B73 : 0xFFFFFFFF);
            }
        }
        return img;
    }

    private static JLabel mutedLabel(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(new Color(100, 116, 139));
        l.setFont(new Font("Arial", Font.PLAIN, 12));
        return l;
    }

    private static JLabel boldLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Arial", Font.BOLD, 12));
        return l;
    }

    private static String escJson(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ");
    }

    private static String jsonString(String json, String key) {
        Matcher m = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*\"([^\"]*)\"").matcher(json);
        return m.find() ? m.group(1) : "";
    }

    private static long jsonLong(String json, String key) {
        Matcher m = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*(\\d+)").matcher(json);
        return m.find() ? Long.parseLong(m.group(1)) : Instant.now().getEpochSecond() + 900;
    }
}
