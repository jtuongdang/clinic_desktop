package vn.clinicmanagement.web.paraclinical;

import jakarta.servlet.http.HttpServletRequest;
import vn.clinicmanagement.application.cls.record.RecordDichVuKetQuaHandler;
import vn.clinicmanagement.application.cls.record.RecordDichVuKetQuaCommand;
import vn.clinicmanagement.application.cls.record.XetNghiemKetQuaMatHangDauVao;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.cls.dto.PhieuXetNghiem;
import vn.clinicmanagement.application.cls.interfaces.IKiemTraPhamViGhiCanLamSang;
import vn.clinicmanagement.infrastructure.persistence.dichvu.DichVuCauHinhRepository;
import vn.clinicmanagement.infrastructure.persistence.dichvu.xetnghiem.XetNghiemRepository;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.web.common.ApiException;
import vn.clinicmanagement.web.security.HisAuthFilter;
import vn.clinicmanagement.web.security.HisSessionPrincipal;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api/his/paraclinical")
public class HisParaclinicalController {

    public record TransitionRequest(int visitId, String barcode, int orderId) {}

    public record LabIndicatorInput(
            String tenChiSo,
            String giaTri,
            String donViDo,
            String khoangThamChieu,
            String danhGia) {}

    public record SaveLabResultRequest(
            int orderId,
            String conclusion,
            boolean approveFinal,
            List<LabIndicatorInput> indicators) {}

    public record SaveImagingResultRequest(String ketQua, String ketLuan, boolean complete) {}

    public record AttachAiImageRequest(String examId) {}

    private final XetNghiemRepository labRepo;
    private final RecordDichVuKetQuaHandler resultHandler;
    private final CxrAiClient cxrAiClient;
    private final IKiemTraPhamViGhiCanLamSang phamViGhi;

    public HisParaclinicalController(
            XetNghiemRepository labRepo,
            RecordDichVuKetQuaHandler resultHandler,
            CxrAiClient cxrAiClient,
            IKiemTraPhamViGhiCanLamSang phamViGhi) {
        this.labRepo = labRepo;
        this.resultHandler = resultHandler;
        this.cxrAiClient = cxrAiClient;
        this.phamViGhi = phamViGhi;
    }

    // ==================== 1. LẤY MẪU BỆNH PHẨM (LAY_MAU) ====================

    @GetMapping("/specimens")
    public Map<String, Object> listSpecimens(
            HttpServletRequest req,
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to,
            @RequestParam(defaultValue = "0") int dateType,
            @RequestParam(defaultValue = "ALL") String status,
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "50") int pageSize) {
        PhanQuyenNguCanh ctx = requireContext(req);
        LocalDate fromDate = parseDateOr(from, LocalDate.now().minusDays(7));
        LocalDate toDate = parseDateOr(to, LocalDate.now());

        List<PhieuXetNghiem> all = labRepo.getDanhSachPhieuXetNghiem(ctx, fromDate, toDate, dateType);
        List<PhieuXetNghiem> filtered = filterLabSlips(all, status, keyword);
        int safePage = Math.max(1, page);
        int safeSize = Math.max(1, Math.min(200, pageSize));
        int fromIdx = Math.min((safePage - 1) * safeSize, filtered.size());
        int toIdx = Math.min(fromIdx + safeSize, filtered.size());
        return Map.of(
                "items", filtered.subList(fromIdx, toIdx),
                "total", filtered.size(),
                "page", safePage,
                "pageSize", safeSize
        );
    }

    @PostMapping("/specimens/collect")
    public Map<String, Object> collectSpecimen(HttpServletRequest req, @RequestBody TransitionRequest body) {
        PhanQuyenNguCanh ctx = requireContext(req);
        if (body == null || body.visitId() <= 0 || body.orderId() <= 0) {
            throw new ApiException(400, "INVALID_REQUEST", "Thiếu thông tin phiếu cần lấy mẫu.");
        }
        boolean ok = labRepo.markDaLayMau(body.visitId(), safe(body.barcode()), body.orderId(), ctx);
        if (!ok) {
            throw new ApiException(409, "TRANSITION_FAILED", "Không thể đánh dấu đã lấy mẫu (trạng thái phiếu đã thay đổi hoặc ngoài phạm vi).");
        }
        return Map.of("ok", true);
    }

    // ==================== 2. XÉT NGHIỆM (XET_NGHIEM) ====================

    @GetMapping("/lab/queue")
    public Map<String, Object> listLabQueue(
            HttpServletRequest req,
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to,
            @RequestParam(defaultValue = "0") int dateType,
            @RequestParam(defaultValue = "ALL") String status,
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "50") int pageSize) {
        PhanQuyenNguCanh ctx = requireContext(req);
        LocalDate fromDate = parseDateOr(from, LocalDate.now().minusDays(7));
        LocalDate toDate = parseDateOr(to, LocalDate.now());

        List<PhieuXetNghiem> all = labRepo.getMauDaThuChoXetNghiem(ctx, fromDate, toDate, dateType);
        List<PhieuXetNghiem> filtered = filterLabSlips(all, status, keyword);
        int safePage = Math.max(1, page);
        int safeSize = Math.max(1, Math.min(200, pageSize));
        int fromIdx = Math.min((safePage - 1) * safeSize, filtered.size());
        int toIdx = Math.min(fromIdx + safeSize, filtered.size());
        return Map.of(
                "items", filtered.subList(fromIdx, toIdx),
                "total", filtered.size(),
                "page", safePage,
                "pageSize", safeSize
        );
    }

    @GetMapping("/lab/orders/{orderId}/indicators")
    public Map<String, Object> getLabIndicators(HttpServletRequest req, @PathVariable int orderId) throws SQLException {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        List<Map<String, Object>> rows = new ArrayList<>();
        String serviceName = "";
        String defaultUnit = "";
        String defaultRange = "";

        try (Connection conn = SqlConnection.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT dv.tenDichVu, c.giaTriXml FROM dbo.ChiDinhDichVu cd "
                            + "JOIN dbo.LuotKham lk ON lk.id = cd.maLuotKham "
                            + "JOIN dbo.DanhMucDichVu dv ON dv.id = cd.maDichVu "
                            + "LEFT JOIN dbo.DichVuCauHinh c ON c.maDichVu = cd.maDichVu "
                            + "WHERE cd.id = ? AND lk.maCoSo = ? AND cd.isDeleted = 0")) {
                ps.setInt(1, orderId);
                ps.setInt(2, p.facilityId());
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new ApiException(404, "ORDER_NOT_FOUND", "Không tìm thấy chỉ định xét nghiệm #" + orderId);
                    }
                    serviceName = safe(rs.getString(1));
                    String xml = rs.getString(2);
                    if (xml != null && !xml.isBlank()) {
                        var cfg = DichVuCauHinhRepository.decode(xml);
                        defaultUnit = safe(cfg.get("labUnit"));
                        defaultRange = safe(cfg.get("labNormalText"));
                    }
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT id, tenChiSo, giaTri, donViDo, khoangThamChieu, danhGia "
                            + "FROM dbo.ChiTietKetQuaXetNghiem WHERE maChiDinhDichVu = ? AND isDeleted = 0 ORDER BY id ASC")) {
                ps.setInt(1, orderId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Map<String, Object> m = new LinkedHashMap<>();
                        m.put("id", rs.getInt("id"));
                        m.put("tenChiSo", safe(rs.getString("tenChiSo")));
                        m.put("giaTri", safe(rs.getString("giaTri")));
                        m.put("donViDo", safe(rs.getString("donViDo")));
                        m.put("khoangThamChieu", safe(rs.getString("khoangThamChieu")));
                        m.put("danhGia", safe(rs.getString("danhGia")));
                        rows.add(m);
                    }
                }
            }
        }

        if (rows.isEmpty()) {
            Map<String, Object> def = new LinkedHashMap<>();
            def.put("id", 0);
            def.put("tenChiSo", serviceName);
            def.put("giaTri", "");
            def.put("donViDo", defaultUnit);
            def.put("khoangThamChieu", defaultRange);
            def.put("danhGia", "");
            rows.add(def);
        }

        return Map.of("orderId", orderId, "serviceName", serviceName, "indicators", rows);
    }

    @PostMapping("/lab/start")
    public Map<String, Object> startLab(HttpServletRequest req, @RequestBody TransitionRequest body) {
        PhanQuyenNguCanh ctx = requireContext(req);
        boolean ok = labRepo.markDangXetNghiem(body.visitId(), safe(body.barcode()), body.orderId(), ctx);
        if (!ok) throw new ApiException(409, "TRANSITION_FAILED", "Không thể tiếp nhận chạy xét nghiệm.");
        return Map.of("ok", true);
    }

    @PostMapping("/lab/cancel-exec")
    public Map<String, Object> cancelLabExec(HttpServletRequest req, @RequestBody TransitionRequest body) {
        PhanQuyenNguCanh ctx = requireContext(req);
        boolean ok = labRepo.cancelThucHienXetNghiem(body.visitId(), safe(body.barcode()), body.orderId(), ctx);
        if (!ok) throw new ApiException(409, "TRANSITION_FAILED", "Không thể hủy thực hiện xét nghiệm.");
        return Map.of("ok", true);
    }

    @PostMapping("/lab/release")
    public Map<String, Object> releaseLab(HttpServletRequest req, @RequestBody TransitionRequest body) {
        PhanQuyenNguCanh ctx = requireContext(req);
        boolean ok = labRepo.releaseKetQuaDaDuyet(body.visitId(), safe(body.barcode()), body.orderId(), ctx);
        if (!ok) throw new ApiException(409, "TRANSITION_FAILED", "Không thể trả kết quả đã duyệt.");
        return Map.of("ok", true);
    }

    @PostMapping("/lab/reopen")
    public Map<String, Object> reopenLab(HttpServletRequest req, @RequestBody TransitionRequest body) {
        PhanQuyenNguCanh ctx = requireContext(req);
        boolean ok = labRepo.reopenVeDangXetNghiem(body.visitId(), safe(body.barcode()), body.orderId(), ctx);
        if (!ok) throw new ApiException(409, "TRANSITION_FAILED", "Không thể mở lại phiếu xét nghiệm.");
        return Map.of("ok", true);
    }

    @PostMapping("/lab/results")
    public Map<String, Object> saveLabResults(HttpServletRequest req, @RequestBody SaveLabResultRequest body) throws SQLException {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        if (body == null || body.orderId() <= 0) {
            throw new ApiException(400, "INVALID_BODY", "Thiếu mã chỉ định xét nghiệm.");
        }
        List<LabIndicatorInput> list = body.indicators() == null ? List.of() : body.indicators();

        var indicators = list.stream().map(row -> new XetNghiemKetQuaMatHangDauVao(
                safe(row.tenChiSo()), safe(row.giaTri()), safe(row.donViDo()),
                safe(row.khoangThamChieu()), safe(row.danhGia()))).toList();
        var result = resultHandler.handle(new RecordDichVuKetQuaCommand(body.orderId(), "", safe(body.conclusion()),
                null, indicators, p.toPhanQuyenNguCanh(), p.toKiemToanTacNhanNguCanh(),
                List.of(), UUID.randomUUID(), body.approveFinal()));
        if (result.isFailure()) {
            var error = result.getError().orElseThrow();
            throw new ApiException(400, error.ma(), error.thongDiep());
        }
        return Map.of("ok", true, "approved", body.approveFinal());
    }

    @GetMapping("/lab/history")
    public List<XetNghiemRepository.LichSuKetQuaDong> getLabHistory(
            HttpServletRequest req,
            @RequestParam String patientCode) {
        PhanQuyenNguCanh ctx = requireContext(req);
        return labRepo.getLichSuXetNghiemBenhNhan(ctx, ctx.idCoSo(), safe(patientCode));
    }

    // ==================== 3. CĐHA & THĂM DÒ (CDHA) ====================

    @GetMapping("/imaging")
    public Map<String, Object> listImagingOrders(
            HttpServletRequest req,
            @RequestParam(defaultValue = "ALL") String status,
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "50") int pageSize) throws SQLException {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        int safePage = Math.max(1, page);
        int safeSize = Math.min(200, Math.max(10, pageSize));
        int offset = (safePage - 1) * safeSize;

        StringBuilder where = new StringBuilder(
                "FROM dbo.ChiDinhDichVu cd "
                        + "JOIN dbo.DanhMucDichVu dv ON cd.maDichVu = dv.id "
                        + "JOIN dbo.LuotKham lk ON cd.maLuotKham = lk.id "
                        + "JOIN dbo.BenhNhan bn ON lk.maBenhNhan = bn.id "
                        + "LEFT JOIN dbo.NhanVien bs ON cd.maBacSiChiDinh = bs.id "
                        + "LEFT JOIN dbo.NhanVien th ON cd.bacSiThucHien = th.id "
                        + "LEFT JOIN dbo.PhongKham pk ON pk.id = COALESCE(cd.maPhongThucHien, lk.maPhongKham) "
                        + "WHERE cd.isDeleted = 0 AND lk.isDeleted = 0 AND lk.maCoSo = ? "
                        + "AND dv.loaiDichVu IN ('CDHA', 'CHAN_DOAN_HINH_ANH', 'DICH_VU_KY_THUAT') ");

        List<Object> params = new ArrayList<>();
        params.add(p.facilityId());

        if (!"ALL".equalsIgnoreCase(status)) {
            where.append("AND cd.trangThai = ? ");
            params.add(status.trim());
        }
        String kw = keyword.trim();
        if (!kw.isEmpty()) {
            where.append("AND (ISNULL(bn.maBenhNhanFormat,'') LIKE ? OR (ISNULL(bn.ho,N'') + N' ' + ISNULL(bn.ten,N'')) LIKE ? OR dv.tenDichVu LIKE ? OR ISNULL(cd.maPhieuChiDinh,'') LIKE ?) ");
            String like = "%" + kw + "%";
            params.add(like);
            params.add(like);
            params.add(like);
            params.add(like);
        }

        long total = 0;
        List<Map<String, Object>> items = new ArrayList<>();
        try (Connection conn = SqlConnection.getConnection()) {
            try (PreparedStatement cnt = conn.prepareStatement("SELECT COUNT(*) " + where)) {
                bindParams(cnt, params);
                try (ResultSet rs = cnt.executeQuery()) {
                    if (rs.next()) total = rs.getLong(1);
                }
            }

            String dataSql = "SELECT cd.id, cd.maLuotKham, ISNULL(cd.maPhieuChiDinh, CONCAT('CDHA-', cd.id)) AS maPhieu, "
                    + "ISNULL(bn.maBenhNhanFormat, CONCAT('BN-', bn.id)) AS maBenhNhan, "
                    + "LTRIM(RTRIM(CONCAT(ISNULL(bn.ho, N''), N' ', ISNULL(bn.ten, N'')))) AS tenBenhNhan, "
                    + "bn.ngaySinh, bn.gioiTinh, ISNULL(bn.diaChi, N'') AS diaChi, "
                    + "dv.maDichVu, dv.tenDichVu, ISNULL(dv.nhomDichVu, N'CĐHA') AS nhomDichVu, "
                    + "ISNULL(pk.tenPhong, N'Phòng CĐHA') AS tenPhong, "
                    + "LTRIM(RTRIM(CONCAT(ISNULL(bs.ho, N''), N' ', ISNULL(bs.ten, N'')))) AS bacSiChiDinh, "
                    + "LTRIM(RTRIM(CONCAT(ISNULL(th.ho, N''), N' ', ISNULL(th.ten, N'')))) AS bacSiThucHien, "
                    + "cd.trangThai, cd.thoiGianChiDinh, cd.thoiGianThucHien, cd.thoiGianTraKetQua, "
                    + "ISNULL(cd.ketQua, N'') AS ketQua, ISNULL(cd.ketLuan, N'') AS ketLuan, "
                    + "ISNULL(cd.danhSachHinhAnhUrl, '') AS danhSachHinhAnhUrl, "
                    + "ISNULL(cd.ghiChuChiDinh, N'') AS ghiChu, lk.doiTuongKham, "
                    + "ISNULL(lk.lyDoKham, N'') AS lyDoKham "
                    + where
                    + "ORDER BY CASE WHEN cd.trangThai IN ('CHO_THUC_HIEN','DA_CHI_DINH') THEN 0 "
                    + "              WHEN cd.trangThai = 'DANG_THUC_HIEN' THEN 1 ELSE 2 END ASC, cd.id DESC "
                    + "OFFSET ? ROWS FETCH NEXT ? ROWS ONLY";

            try (PreparedStatement ps = conn.prepareStatement(dataSql)) {
                int idx = bindParams(ps, params);
                ps.setInt(idx++, offset);
                ps.setInt(idx, safeSize);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Map<String, Object> m = new LinkedHashMap<>();
                        m.put("id", rs.getInt("id"));
                        m.put("visitId", rs.getInt("maLuotKham"));
                        m.put("maPhieu", safe(rs.getString("maPhieu")));
                        m.put("maBenhNhan", safe(rs.getString("maBenhNhan")));
                        m.put("tenBenhNhan", safe(rs.getString("tenBenhNhan")));
                        var dob = rs.getDate("ngaySinh");
                        m.put("ngaySinh", dob == null ? "" : dob.toString());
                        m.put("gioiTinh", safe(rs.getString("gioiTinh")));
                        m.put("diaChi", safe(rs.getString("diaChi")));
                        m.put("maDichVu", safe(rs.getString("maDichVu")));
                        m.put("tenDichVu", safe(rs.getString("tenDichVu")));
                        m.put("nhomDichVu", safe(rs.getString("nhomDichVu")));
                        m.put("tenPhong", safe(rs.getString("tenPhong")));
                        m.put("bacSiChiDinh", safe(rs.getString("bacSiChiDinh")));
                        m.put("bacSiThucHien", safe(rs.getString("bacSiThucHien")));
                        m.put("trangThai", safe(rs.getString("trangThai")));
                        var tOrd = rs.getTimestamp("thoiGianChiDinh");
                        var tRes = rs.getTimestamp("thoiGianTraKetQua");
                        m.put("thoiGianChiDinh", tOrd == null ? "" : tOrd.toLocalDateTime().toString());
                        m.put("thoiGianTraKetQua", tRes == null ? "" : tRes.toLocalDateTime().toString());
                        m.put("ketQua", safe(rs.getString("ketQua")));
                        m.put("ketLuan", safe(rs.getString("ketLuan")));
                        m.put("imageUrls", parseImageUrls(rs.getString("danhSachHinhAnhUrl")));
                        m.put("ghiChu", safe(rs.getString("ghiChu")));
                        m.put("doiTuongKham", safe(rs.getString("doiTuongKham")));
                        m.put("lyDoKham", safe(rs.getString("lyDoKham")));
                        items.add(m);
                    }
                }
            }
        }

        return Map.of("items", items, "total", total, "page", safePage, "pageSize", safeSize);
    }

    @PutMapping("/imaging/{orderId}/result")
    public Map<String, Object> saveImagingResult(
            HttpServletRequest req,
            @PathVariable int orderId,
            @RequestBody SaveImagingResultRequest body) {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        if (body == null) throw new ApiException(400, "INVALID_BODY", "Thiếu nội dung kết quả CĐHA.");
        var result = resultHandler.handle(new RecordDichVuKetQuaCommand(orderId, safe(body.ketQua()),
                safe(body.ketLuan()), null, List.of(), p.toPhanQuyenNguCanh(), p.toKiemToanTacNhanNguCanh(),
                List.of(), UUID.randomUUID(), body.complete()));
        if (result.isFailure()) {
            var error = result.getError().orElseThrow();
            throw new ApiException(400, error.ma(), error.thongDiep());
        }
        return Map.of("ok", true, "status", result.valueOrThrow().trangThai());
    }

    @PostMapping("/imaging/{orderId}/ai-attach")
    public Map<String, Object> attachImagingAiArtifact(
            HttpServletRequest req,
            @PathVariable int orderId,
            @RequestBody AttachAiImageRequest body) throws SQLException, IOException {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        String examId = body == null || body.examId() == null ? "" : body.examId().trim();
        if (examId.isEmpty()) {
            throw new ApiException(400, "MISSING_EXAM_ID", "Thiếu mã phiên phân tích AI (examId).");
        }
        if (!phamViGhi.hasQuyenGhiNhanKetQuaDichVu(p.toPhanQuyenNguCanh(), orderId)) {
            throw new ApiException(403, "AUTH_ACCESS_DENIED", "Không có quyền ghi kết quả cho phiếu CĐHA này.");
        }
        List<String> urls = attachAiImage(orderId, p.facilityId(), p.userId(), examId);
        return Map.of("ok", true, "imageUrls", urls);
    }

    /** Đính kèm ảnh khoanh vùng của một phiên AI, thay cho ảnh AI cũ của phiếu. */
    private static List<String> attachAiImage(int orderId, int facilityId, int userId, String examId)
            throws SQLException, IOException {
        String safeExam = examId.replaceAll("[^a-zA-Z0-9_-]", "_");
        // Không lấy ảnh "raw": ảnh gốc mang nhãn "khoanh vùng" sẽ khiến bác sĩ hiểu nhầm.
        Path source = null;
        for (String tag : List.of("composite", "det", "seg")) {
            source = resolveExistingCdhaFile("order_" + orderId + "_" + safeExam + "_" + tag + ".png", true);
            if (source != null) break;
        }
        if (source == null) {
            throw new ApiException(404, "AI_IMAGE_NOT_FOUND",
                    "Không tìm thấy ảnh khoanh vùng của phiên AI này. Vui lòng chạy lại phân tích AI.");
        }
        // Tên theo từng phiên để trình duyệt không hiện lại ảnh cũ đã lưu đệm.
        String destName = "order_" + orderId + "_ai_" + safeExam + ".png";

        List<String> images = new ArrayList<>();
        try (Connection conn = SqlConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String status;
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT ISNULL(cd.danhSachHinhAnhUrl, ''), cd.trangThai FROM dbo.ChiDinhDichVu cd WITH (UPDLOCK) "
                                + "JOIN dbo.LuotKham lk ON lk.id = cd.maLuotKham "
                                + "WHERE cd.id = ? AND lk.maCoSo = ? AND cd.isDeleted = 0")) {
                    ps.setInt(1, orderId);
                    ps.setInt(2, facilityId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new ApiException(404, "ORDER_NOT_FOUND", "Không tìm thấy phiếu CĐHA #" + orderId);
                        }
                        for (String path : parseRawImagePaths(rs.getString(1))) {
                            if (!isAiImage(path)) images.add(path);
                        }
                        status = safe(rs.getString(2));
                    }
                }
                if (Set.of("DA_CO_KET_QUA", "DA_DUYET_KET_QUA", "DA_HUY").contains(status)) {
                    throw new ApiException(409, "ORDER_CLOSED", "Phiếu CĐHA đã trả kết quả hoặc đã hủy, không thể đính kèm thêm ảnh AI.");
                }
                Files.createDirectories(CDHA_UPLOAD_DIR);
                Files.copy(source, CDHA_UPLOAD_DIR.resolve(destName), StandardCopyOption.REPLACE_EXISTING);
                images.add("uploads/cdha/" + destName);
                try (PreparedStatement upd = conn.prepareStatement(
                        "UPDATE dbo.ChiDinhDichVu SET danhSachHinhAnhUrl = ?, updatedAt = GETDATE(), updatedBy = ? WHERE id = ? AND isDeleted = 0")) {
                    upd.setString(1, String.join(";", images));
                    upd.setInt(2, userId);
                    upd.setInt(3, orderId);
                    upd.executeUpdate();
                }
                conn.commit();
            } catch (SQLException | IOException | RuntimeException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
        return images.stream().map(HisParaclinicalController::toWebImageUrl).toList();
    }

    /** Ảnh do AI tạo mang tên order_{phiếu}_ai_{phiên}.png; ảnh tải lên luôn có mốc thời gian sau mã phiếu. */
    private static boolean isAiImage(String path) {
        String normalized = path.replace('\\', '/');
        return normalized.contains("/ai/") || normalized.substring(normalized.lastIndexOf('/') + 1).matches("order_\\d+_ai_.*");
    }

    private static final Path CDHA_UPLOAD_DIR = Path.of(System.getProperty("user.dir"), "uploads", "cdha");
    private static final Path CDHA_AI_ARTIFACT_DIR = CDHA_UPLOAD_DIR.resolve("ai");

    public record AnalyzeImagingAiRequest(String filename) {}

    @GetMapping("/imaging/ai/health")
    public Map<String, Object> checkImagingAiHealth(HttpServletRequest req) {
        HisAuthFilter.requirePrincipal(req);
        return cxrAiClient.checkHealth();
    }

    @PostMapping("/imaging/{orderId}/ai-analyze")
    public Map<String, Object> analyzeImagingWithAi(
            HttpServletRequest req,
            @PathVariable int orderId,
            @RequestBody(required = false) AnalyzeImagingAiRequest body) throws SQLException, IOException {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        List<String> attached;
        try (Connection conn = SqlConnection.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT ISNULL(cd.danhSachHinhAnhUrl, '') FROM dbo.ChiDinhDichVu cd "
                            + "JOIN dbo.LuotKham lk ON lk.id = cd.maLuotKham "
                            + "WHERE cd.id = ? AND lk.maCoSo = ? AND cd.isDeleted = 0")) {
                ps.setInt(1, orderId);
                ps.setInt(2, p.facilityId());
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new ApiException(404, "ORDER_NOT_FOUND", "Không tìm thấy phiếu CĐHA #" + orderId);
                    }
                    attached = parseRawImagePaths(rs.getString(1));
                }
            }
        }
        if (attached.isEmpty()) {
            throw new ApiException(400, "NO_IMAGE", "Phiếu CĐHA chưa có ảnh để phân tích AI.");
        }

        String requested = (body == null || body.filename() == null) ? "" : body.filename().trim();
        String targetFilename;
        if (requested.isEmpty()) {
            targetFilename = attached.stream()
                    .map(path -> Path.of(path).getFileName().toString())
                    .filter(fn -> !isAiImage(fn))
                    .findFirst()
                    .orElseThrow(() -> new ApiException(400, "NO_IMAGE", "Phiếu CĐHA chưa có phim gốc để phân tích AI."));
        } else {
            String candidate = Path.of(requested).getFileName().toString();
            boolean belongs = attached.stream()
                    .map(path -> Path.of(path).getFileName().toString())
                    .anyMatch(fn -> fn.equals(candidate));
            if (!belongs) {
                throw new ApiException(400, "IMAGE_NOT_ATTACHED", "Ảnh yêu cầu không thuộc phiếu CĐHA #" + orderId);
            }
            if (isAiImage(candidate)) {
                throw new ApiException(400, "AI_IMAGE_SOURCE", "Đây là ảnh AI đã khoanh vùng. Hãy chọn phim gốc để phân tích.");
            }
            targetFilename = candidate;
        }

        Path imagePath = resolveExistingCdhaFile(targetFilename, false);
        if (imagePath == null) {
            throw new ApiException(404, "IMAGE_NOT_FOUND", "Không tìm thấy tệp ảnh trên máy chủ.");
        }
        byte[] bytes = Files.readAllBytes(imagePath);
        return cxrAiClient.analyze(orderId, targetFilename, bytes, CDHA_AI_ARTIFACT_DIR);
    }

    @GetMapping("/imaging/ai/artifacts/{filename:.+}")
    public ResponseEntity<Resource> serveAiArtifact(HttpServletRequest req, @PathVariable String filename) throws IOException {
        HisAuthFilter.requirePrincipal(req);
        if (filename == null || filename.contains("..") || filename.contains("/") || filename.contains("\\")) {
            throw new ApiException(400, "INVALID_FILENAME", "Tên tệp không hợp lệ.");
        }
        Path file = resolveExistingCdhaFile(filename, true);
        if (file == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).body(new UrlResource(file.toUri()));
    }

    @PostMapping(value = "/imaging/{orderId}/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> uploadImagingFiles(
            HttpServletRequest req,
            @PathVariable int orderId,
            @RequestParam("files") MultipartFile[] files) throws SQLException, IOException {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        if (files == null || files.length == 0) {
            throw new ApiException(400, "NO_FILES", "Vui lòng chọn ít nhất 1 tệp hình ảnh.");
        }
        Files.createDirectories(CDHA_UPLOAD_DIR);

        List<String> current = new ArrayList<>();
        try (Connection conn = SqlConnection.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT ISNULL(cd.danhSachHinhAnhUrl, '') FROM dbo.ChiDinhDichVu cd "
                            + "JOIN dbo.LuotKham lk ON lk.id = cd.maLuotKham "
                            + "WHERE cd.id = ? AND lk.maCoSo = ? AND cd.isDeleted = 0")) {
                ps.setInt(1, orderId);
                ps.setInt(2, p.facilityId());
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) throw new ApiException(404, "ORDER_NOT_FOUND", "Không tìm thấy phiếu CĐHA #" + orderId);
                    current.addAll(parseRawImagePaths(rs.getString(1)));
                }
            }

            for (MultipartFile mf : files) {
                if (mf == null || mf.isEmpty()) continue;
                String orig = mf.getOriginalFilename() == null ? "image.png" : mf.getOriginalFilename();
                String clean = orig.replaceAll("[^a-zA-Z0-9._-]", "_");
                String destName = "order_" + orderId + "_" + System.currentTimeMillis() + "_" + clean;
                Path dest = CDHA_UPLOAD_DIR.resolve(destName);
                try (var in = mf.getInputStream()) {
                    Files.copy(in, dest, StandardCopyOption.REPLACE_EXISTING);
                }
                current.add("uploads/cdha/" + destName);
            }

            try (PreparedStatement upd = conn.prepareStatement(
                    "UPDATE dbo.ChiDinhDichVu SET danhSachHinhAnhUrl = ?, updatedAt = GETDATE(), updatedBy = ? WHERE id = ? AND isDeleted = 0")) {
                upd.setString(1, String.join(";", current));
                upd.setInt(2, p.userId());
                upd.setInt(3, orderId);
                upd.executeUpdate();
            }
        }
        return Map.of("ok", true, "imageUrls", current.stream().map(HisParaclinicalController::toWebImageUrl).toList());
    }

    @DeleteMapping("/imaging/{orderId}/images")
    public Map<String, Object> deleteImagingFile(
            HttpServletRequest req,
            @PathVariable int orderId,
            @RequestParam String filename) throws SQLException {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        String target = filename == null ? "" : Path.of(filename).getFileName().toString();
        List<String> remaining = new ArrayList<>();

        try (Connection conn = SqlConnection.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT ISNULL(cd.danhSachHinhAnhUrl, '') FROM dbo.ChiDinhDichVu cd "
                            + "JOIN dbo.LuotKham lk ON lk.id = cd.maLuotKham "
                            + "WHERE cd.id = ? AND lk.maCoSo = ? AND cd.isDeleted = 0")) {
                ps.setInt(1, orderId);
                ps.setInt(2, p.facilityId());
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) throw new ApiException(404, "ORDER_NOT_FOUND", "Không tìm thấy phiếu CĐHA #" + orderId);
                    for (String path : parseRawImagePaths(rs.getString(1))) {
                        String fn = Path.of(path).getFileName().toString();
                        if (!fn.equals(target)) remaining.add(path);
                    }
                }
            }

            try (PreparedStatement upd = conn.prepareStatement(
                    "UPDATE dbo.ChiDinhDichVu SET danhSachHinhAnhUrl = ?, updatedAt = GETDATE(), updatedBy = ? WHERE id = ? AND isDeleted = 0")) {
                upd.setString(1, String.join(";", remaining));
                upd.setInt(2, p.userId());
                upd.setInt(3, orderId);
                upd.executeUpdate();
            }
        }
        return Map.of("ok", true, "imageUrls", remaining.stream().map(HisParaclinicalController::toWebImageUrl).toList());
    }

    @GetMapping("/images/{filename:.+}")
    public ResponseEntity<Resource> serveImagingFile(HttpServletRequest req, @PathVariable String filename) throws IOException {
        HisAuthFilter.requirePrincipal(req);
        if (filename == null || filename.contains("..") || filename.contains("/") || filename.contains("\\")) {
            throw new ApiException(400, "INVALID_FILENAME", "Tên tệp không hợp lệ.");
        }
        Path file = resolveExistingCdhaFile(filename, false);
        if (file == null) {
            return ResponseEntity.notFound().build();
        }
        String contentType = Files.probeContentType(file);
        MediaType mt = contentType != null ? MediaType.parseMediaType(contentType) : MediaType.IMAGE_PNG;
        return ResponseEntity.ok().contentType(mt).body(new UrlResource(file.toUri()));
    }

    private static Path resolveExistingCdhaFile(String filename, boolean aiSubdir) {
        if (filename == null || filename.isBlank() || filename.contains("..") || filename.contains("/") || filename.contains("\\")) {
            return null;
        }
        String base = System.getProperty("user.dir", ".");
        List<Path> roots = List.of(
                Path.of(base, "uploads", "cdha"),
                Path.of(base, "..", "uploads", "cdha"),
                Path.of(base, "desktop", "uploads", "cdha"));
        for (Path root : roots) {
            Path dir = (aiSubdir ? root.resolve("ai") : root).normalize();
            Path candidate = dir.resolve(filename).normalize();
            if (candidate.startsWith(dir) && Files.exists(candidate)) {
                return candidate;
            }
        }
        return null;
    }

    private static List<String> parseRawImagePaths(String raw) {
        if (raw == null || raw.isBlank()) return List.of();
        return Arrays.stream(raw.split("[;\n]+")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    public static List<String> parseImageUrls(String raw) {
        return parseRawImagePaths(raw).stream().map(HisParaclinicalController::toWebImageUrl).toList();
    }

    private static String toWebImageUrl(String storedPath) {
        if (storedPath.startsWith("http://") || storedPath.startsWith("https://") || storedPath.startsWith("/api/")) {
            return storedPath;
        }
        String normalized = storedPath.replace('\\', '/');
        String fn = Path.of(normalized).getFileName().toString();
        if (normalized.contains("/ai/")) {
            return "/api/his/paraclinical/imaging/ai/artifacts/" + fn;
        }
        return "/api/his/paraclinical/images/" + fn;
    }

    // ==================== HELPERS ====================

    private static PhanQuyenNguCanh requireContext(HttpServletRequest req) {
        HisAuthFilter.requirePrincipal(req);
        PhanQuyenNguCanh ctx = HisAuthFilter.currentContext();
        if (ctx == null || !ctx.isValid()) {
            throw new ApiException(401, "UNAUTHORIZED", "Phiên làm việc không hợp lệ.");
        }
        return ctx;
    }

    private static List<PhieuXetNghiem> filterLabSlips(List<PhieuXetNghiem> all, String status, String keyword) {
        String kw = keyword.trim().toLowerCase(Locale.ROOT);
        return all.stream().filter(item -> {
            if (!"ALL".equalsIgnoreCase(status) && !safe(item.trangThai()).equalsIgnoreCase(status)) {
                return false;
            }
            if (!kw.isEmpty()) {
                String hay = (safe(item.maChiDinh()) + " " + safe(item.maVach()) + " "
                        + safe(item.maBenhNhan()) + " " + safe(item.tenBenhNhan()) + " "
                        + safe(item.tenDichVu())).toLowerCase(Locale.ROOT);
                return hay.contains(kw);
            }
            return true;
        }).toList();
    }

    private static int bindParams(PreparedStatement ps, List<Object> params) throws SQLException {
        int i = 1;
        for (Object val : params) {
            if (val instanceof Integer iv) ps.setInt(i++, iv);
            else ps.setString(i++, String.valueOf(val));
        }
        return i;
    }

    private static LocalDate parseDateOr(String raw, LocalDate fallback) {
        if (raw == null || raw.isBlank()) return fallback;
        try { return LocalDate.parse(raw.trim()); } catch (Exception e) { return fallback; }
    }

    private static String safe(String s) { return s == null ? "" : s.trim(); }
}
