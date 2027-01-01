package vn.clinicmanagement.infrastructure.persistence.dichvu.xetnghiem;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.cls.interfaces.IKiemTraPhamViGhiCanLamSang;
import vn.clinicmanagement.application.common.KetQua;

import vn.clinicmanagement.application.cls.dto.PhieuXetNghiem;
import vn.clinicmanagement.application.cls.dto.PhieuXetNghiem.DongXetNghiem;
import vn.clinicmanagement.domain.common.enums.TrangThaiChiDinhDichVu;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import java.sql.*;
import java.math.BigDecimal;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** Existing laboratory queue query shared by the two distinct screens, upgraded for V20 specimen workflow. */
public final class XetNghiemRepository {
    private final boolean coCsdl;
    private final JdbcConnectionProvider nguonKetNoiThanhVien;
    private final JdbcGiaoDichQuanLy quanLyGiaoDichThanhVien;
    private final IKiemTraPhamViGhiCanLamSang phamViGhiThanhVien;

    public XetNghiemRepository(boolean databaseBacked, JdbcConnectionProvider connections,
                               JdbcGiaoDichQuanLy transactions, IKiemTraPhamViGhiCanLamSang writeScope) {
        this.coCsdl = databaseBacked;
        this.nguonKetNoiThanhVien = Objects.requireNonNull(connections);
        this.quanLyGiaoDichThanhVien = Objects.requireNonNull(transactions);
        this.phamViGhiThanhVien = Objects.requireNonNull(writeScope);
    }

    public List<PhieuXetNghiem> getDanhSachPhieuXetNghiem(PhanQuyenNguCanh context, LocalDate start, LocalDate end, int dateTypeIdx) {
        if (!coCsdl || context == null || !context.isValid()) {
            return List.of();
        }
        var phamViDoc = phamViGhiThanhVien.getPhamViXemDanhSach(context);
        if (phamViDoc.isEmpty() && !phamViGhiThanhVien.coQuyenXem(context)) return List.of();
        if (phamViDoc.isPresent()) {
            var phamVi = phamViDoc.get();
            if (!phamVi.khopVoi(context)) return List.of();
        }
        String ngayCot = switch (dateTypeIdx) {
            case 1 -> "COALESCE(cd.thoiGianBatDauLayMau, cd.thoiGianThucHien, cd.thoiGianChiDinh)";
            case 2 -> "COALESCE(cd.thoiGianTraKetQua, cd.thoiGianChiDinh)";
            default -> "cd.thoiGianChiDinh";
        };
        String vaiTro = context.maVaiTro() != null ? context.maVaiTro().trim() : "";
        boolean toanCoSo = phamViDoc.map(v -> v.toanCoSo()).orElse(false);
        String khoaMenhDe = toanCoSo
                ? "AND (cd.maPhongThucHien IS NULL OR EXISTS (SELECT 1 FROM dbo.PhongKham rp JOIN dbo.Khoa rk ON rk.id=rp.maKhoa WHERE rp.id=cd.maPhongThucHien AND rp.isDeleted=0 AND rk.isDeleted=0 AND rk.maCoSo=lk.maCoSo)) "
                : "DOCTOR".equalsIgnoreCase(vaiTro)
                ? "AND lk.maBacSi=? AND ?>0 "
                : "AND (cd.maPhongThucHien IS NULL AND lk.maKhoa=? OR EXISTS ("
                + "    SELECT 1 FROM dbo.PhongKham rp JOIN dbo.Khoa rk ON rk.id=rp.maKhoa "
                + "    WHERE rp.id=cd.maPhongThucHien AND rp.isDeleted=0 AND rk.isDeleted=0 AND rk.maCoSo=lk.maCoSo AND rk.id=?)) ";
        String sql = "SELECT cd.id, cd.maLuotKham, cd.soLuong, cd.trangThai, cd.ketQua, cd.ketLuan, "
                + "cd.thoiGianChiDinh, cd.thoiGianThucHien, cd.thoiGianTraKetQua, "
                + "cd.maPhieuChiDinh, cd.soBarcode, cd.thoiGianBatDauLayMau, cd.thoiGianKetThucLayMau, "
                + "ISNULL(cd.noiLayMau, N'Lấy mẫu sinh hóa') AS noiLayMau, ISNULL(cd.ghiChuChiDinh, N'') AS ghiChuChiDinh, "
                + "ISNULL(dv.maDichVu, CONCAT('XN-', dv.id)) AS maDichVu, dv.tenDichVu, ISNULL(dv.nhomDichVu, N'Hóa sinh') AS nhomDichVu, "
                + "COALESCE(NULLIF(dv.loaiBenhPham, N''), dv.nhomDichVu, N'Máu hóa sinh, miễn dịch') AS loaiBenhPham, "
                + "ISNULL(lk.soThuTu, 0) AS soThuTu, lk.doiTuongKham, lk.hinhThucDieuTri, "
                + "ISNULL(bn.maBenhNhanFormat, CONCAT('BN-', bn.id)) AS maBenhNhan, "
                + "LTRIM(RTRIM(CONCAT(ISNULL(bn.ho, N''), N' ', ISNULL(bn.ten, N'')))) AS tenBenhNhan, "
                + "bn.ngaySinh, bn.gioiTinh, ISNULL(bn.diaChi, N'') AS diaChi, "
                + "ISNULL(k.tenKhoa, N'Khoa Khám Bệnh') AS tenKhoa, "
                + "ISNULL(pk.tenPhong, N'Phòng Xét Nghiệm') AS tenPhong, "
                + "LTRIM(RTRIM(CONCAT(ISNULL(bs.ho, N''), N' ', ISNULL(bs.ten, N'')))) AS tenBacSi, "
                + "LTRIM(RTRIM(CONCAT(ISNULL(lm.ho, N''), N' ', ISNULL(lm.ten, N'')))) AS tenNguoiLayMau, "
                + "LTRIM(RTRIM(CONCAT(ISNULL(th.ho, N''), N' ', ISNULL(th.ten, N'')))) AS tenNguoiThucHien, "
                + "ISNULL(bh.soBaoHiem, N'') AS soBaoHiem, ISNULL(bh.mucHuong, 0) AS mucHuong, bh.ngayHetHan, "
                + "COALESCE(NULLIF(diag.chanDoanDisplay, N''), lk.lyDoKham, N'') AS chanDoan, "
                + "CASE WHEN lk.doiTuongKham = 'BHYT' OR NOT EXISTS ("
                + "     SELECT 1 FROM dbo.HoaDon h WHERE h.maLuotKham = lk.id AND h.isDeleted = 0 AND h.trangThai <> 'DA_HUY' AND h.daThanhToan < h.soTienBenhNhanChiTra"
                + ") THEN 1 ELSE 0 END AS isPaid "
                + "FROM dbo.ChiDinhDichVu cd "
                + "JOIN dbo.DanhMucDichVu dv ON dv.id = cd.maDichVu AND dv.loaiDichVu = 'XET_NGHIEM' "
                + "JOIN dbo.LuotKham lk ON lk.id = cd.maLuotKham AND lk.isDeleted = 0 "
                + "JOIN dbo.BenhNhan bn ON bn.id = lk.maBenhNhan AND bn.isDeleted = 0 "
                + "LEFT JOIN dbo.Khoa k ON k.id = lk.maKhoa "
                + "LEFT JOIN dbo.PhongKham pk ON pk.id = COALESCE(cd.maPhongThucHien, lk.maPhongKham) "
                + "LEFT JOIN dbo.NhanVien bs ON bs.id = cd.maBacSiChiDinh "
                + "LEFT JOIN dbo.NhanVien lm ON lm.id = COALESCE(cd.nguoiLayMau, cd.bacSiThucHien) "
                + "LEFT JOIN dbo.NhanVien th ON th.id = cd.bacSiThucHien "
                + "OUTER APPLY (SELECT TOP 1 b.soBaoHiem, b.mucHuong, b.ngayHetHan FROM dbo.BaoHiem b "
                + "             WHERE b.maBenhNhan = bn.id AND b.isDeleted = 0 ORDER BY b.ngayHetHan DESC, b.id DESC) bh "
                + "OUTER APPLY (SELECT TOP 1 CASE WHEN icd.maICD IS NOT NULL AND icd.maICD <> '' "
                + "             THEN icd.maICD + N'-' + c2.chanDoanText ELSE c2.chanDoanText END AS chanDoanDisplay "
                + "             FROM dbo.ChanDoan c2 LEFT JOIN dbo.ICD icd ON icd.id = c2.maICD "
                + "             WHERE c2.maLuotKham = lk.id AND c2.isDeleted = 0 ORDER BY c2.laChinh DESC, c2.id DESC) diag "
                + "WHERE cd.isDeleted = 0 AND lk.isDeleted=0 AND lk.maCoSo = ? "
                + khoaMenhDe
                + "AND " + ngayCot + " >= ? AND " + ngayCot + " < ? "
                + "ORDER BY CASE WHEN cd.trangThai IN ('CHO_THUC_HIEN', 'DA_CHI_DINH') THEN 0 "
                + "              WHEN cd.trangThai IN ('DA_LAY_MAU', 'DANG_THUC_HIEN', 'CHO_KET_QUA', 'DA_DUYET_KET_QUA') THEN 1 "
                + "              WHEN cd.trangThai = 'DA_CO_KET_QUA' THEN 2 ELSE 3 END ASC, "
                + "cd.thoiGianChiDinh DESC, cd.id ASC";

        Map<String, PhieuXetNghiem> daNhom = new LinkedHashMap<>();
        try (var phien = nguonKetNoiThanhVien.acquire();
             PreparedStatement lenhTruyVan = phien.connection().prepareStatement(sql)) {
            int p = 1;
            lenhTruyVan.setInt(p++, phamViDoc.map(v -> v.maCoSo()).orElse(context.idCoSo()));
            if (!toanCoSo) {
                lenhTruyVan.setInt(p++, phamViDoc.map(v -> v.maBacSi() != null ? v.maBacSi() : v.maKhoa())
                        .orElse("DOCTOR".equalsIgnoreCase(vaiTro) ? context.idNhanVien() : context.idKhoa()));
                lenhTruyVan.setInt(p++, phamViDoc.map(v -> v.maKhoa()).orElse(context.idKhoa()));
            }
            lenhTruyVan.setTimestamp(p++, Timestamp.valueOf(start.atStartOfDay()));
            lenhTruyVan.setTimestamp(p++, Timestamp.valueOf(end.plusDays(1).atStartOfDay()));
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                DateTimeFormatter maDay = DateTimeFormatter.ofPattern("yyMMdd");
                while (ketQuaTruyVan.next()) {
                    // Pham vi doc da duoc ap dung ngay trong SQL, khong truy van lai tung dong.
                    if (phamViDoc.isEmpty() && !phamViGhiThanhVien.hasQuyenXem(context,ketQuaTruyVan.getInt("id"))) continue;
                    int id = ketQuaTruyVan.getInt("id");
                    int maLuotKham2 = ketQuaTruyVan.getInt("maLuotKham");
                    LocalDateTime ordAt = ts(ketQuaTruyVan, "thoiGianChiDinh");
                    String dayPhan = ordAt != null ? ordAt.format(maDay) : start.format(maDay);
                    String maDb = str(ketQuaTruyVan, "maPhieuChiDinh");
                    String ma = !maDb.isEmpty() ? maDb : ("XN" + dayPhan + "." + id);
                    String dbThanh = str(ketQuaTruyVan, "soBarcode");
                    String barcode = !dbThanh.isEmpty() ? dbThanh : ("H" + String.format("%05d", id));
                    String khoaNhom = maLuotKham2 + "::" + barcode;

                    String ghiChu = str(ketQuaTruyVan, "ghiChuChiDinh");
                    if (ghiChu.isEmpty()) ghiChu = str(ketQuaTruyVan, "ketLuan");
                    LocalDateTime batDauLayMau = ts(ketQuaTruyVan, "thoiGianBatDauLayMau");
                    if (batDauLayMau == null) batDauLayMau = ts(ketQuaTruyVan, "thoiGianThucHien");
                    LocalDateTime ketThucLayMau = ts(ketQuaTruyVan, "thoiGianKetThucLayMau");
                    LocalDateTime resAt = ts(ketQuaTruyVan, "thoiGianTraKetQua");
                    String nguoiThucHien = str(ketQuaTruyVan, "tenNguoiThucHien");
                    String boThu = str(ketQuaTruyVan, "tenNguoiLayMau");
                    TrangThaiChiDinhDichVu trangThaiDongChiTiet = TrangThaiChiDinhDichVu.fromCode(str(ketQuaTruyVan, "trangThai"));
                    DongXetNghiem dongChiTiet = new DongXetNghiem(
                            id,
                            str(ketQuaTruyVan, "maDichVu"),
                            str(ketQuaTruyVan, "tenDichVu"),
                            ketQuaTruyVan.getBigDecimal("soLuong") != null ? ketQuaTruyVan.getBigDecimal("soLuong") : BigDecimal.ONE,
                            str(ketQuaTruyVan, "loaiBenhPham"),
                            ghiChu,
                            trangThaiDongChiTiet,
                            str(ketQuaTruyVan, "ketQua"),
                            str(ketQuaTruyVan, "ketLuan"),
                            resAt,
                            nguoiThucHien);

                    PhieuXetNghiem existing = daNhom.get(khoaNhom);
                    if (existing != null) {
                        List<DongXetNghiem> merged = new ArrayList<>(existing.xetNghiem());
                        merged.add(dongChiTiet);
                        TrangThaiChiDinhDichVu trangThaiTongHop = tongHopTrangThaiXetNghiem(merged);
                        LocalDateTime tongHopDaThu = existing.thoiDiemThuMau() != null ? existing.thoiDiemThuMau() : batDauLayMau;
                        LocalDateTime tongHopThuKetThuc = existing.thoiDiemKetThucLayMau() != null ? existing.thoiDiemKetThucLayMau() : ketThucLayMau;
                        LocalDateTime tongHopKetQuaTai = existing.thoiDiemCoKetQua() != null ? existing.thoiDiemCoKetQua() : resAt;
                        String tongHopNguoiThucHien = !existing.tenNguoiThucHien().isBlank() ? existing.tenNguoiThucHien() : nguoiThucHien;
                        String tongHopBoThu = !existing.tenNguoiThuMau().isBlank() ? existing.tenNguoiThuMau() : boThu;
                        String tongHopNoiDungKetQua = !existing.ketQuaDangChu().isBlank() ? existing.ketQuaDangChu() : dongChiTiet.ketQuaDangChu();
                        String tongHopKetLuan = !existing.ketLuanDangChu().isBlank() ? existing.ketLuanDangChu() : dongChiTiet.ketLuanDangChu();
                        daNhom.put(khoaNhom, new PhieuXetNghiem(
                                existing.idChiDinh(), existing.idLuotKham(), existing.maChiDinh(), existing.maVach(),
                                existing.soThuTu(), existing.maBenhNhan(), existing.tenBenhNhan(),
                                existing.ngaySinh(), existing.gioiTinh(), existing.diaChi(), existing.doiTuong(),
                                existing.soTheBHYT(), existing.tyLeBHYT(), existing.ngayHetHanBHYT(),
                                existing.loaiDieuTri(), existing.tenKhoa(), existing.tenPhong(),
                                existing.chanDoan(), existing.tenDichVu(), existing.soLuong(),
                                existing.loaiBenhPham(), existing.ghiChu(), trangThaiTongHop,
                                existing.thoiDiemChiDinh(), tongHopDaThu, tongHopKetQuaTai,
                                existing.tenNguoiChiDinh(), tongHopNguoiThucHien, tongHopNoiDungKetQua,
                                tongHopKetLuan, existing.noiLayMau(), existing.tenNhomXetNghiem(),
                                tongHopThuKetThuc, tongHopBoThu, existing.daThanhToan(), List.copyOf(merged)));
                    } else {
                        daNhom.put(khoaNhom, new PhieuXetNghiem(
                                id, maLuotKham2, ma, barcode, ketQuaTruyVan.getInt("soThuTu"),
                                str(ketQuaTruyVan, "maBenhNhan"), str(ketQuaTruyVan, "tenBenhNhan"), date(ketQuaTruyVan, "ngaySinh"),
                                str(ketQuaTruyVan, "gioiTinh"), str(ketQuaTruyVan, "diaChi"), str(ketQuaTruyVan, "doiTuongKham"),
                                str(ketQuaTruyVan, "soBaoHiem"), ketQuaTruyVan.getInt("mucHuong"), date(ketQuaTruyVan, "ngayHetHan"),
                                str(ketQuaTruyVan, "hinhThucDieuTri"), str(ketQuaTruyVan, "tenKhoa"), str(ketQuaTruyVan, "tenPhong"),
                                str(ketQuaTruyVan, "chanDoan"), dongChiTiet.tenDichVu(), dongChiTiet.soLuong(),
                                dongChiTiet.loaiBenhPham(), dongChiTiet.ghiChu(), trangThaiDongChiTiet,
                                ordAt, batDauLayMau, resAt,
                                str(ketQuaTruyVan, "tenBacSi"), nguoiThucHien,
                                dongChiTiet.ketQuaDangChu(), dongChiTiet.ketLuanDangChu(),
                                str(ketQuaTruyVan, "noiLayMau"), str(ketQuaTruyVan, "nhomDichVu"),
                                ketThucLayMau, boThu, ketQuaTruyVan.getInt("isPaid") == 1,
                                List.of(dongChiTiet)));
                    }
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Lỗi truy vấn danh sách xét nghiệm.", ex);
        }
        return new ArrayList<>(daNhom.values());
    }

    public List<PhieuXetNghiem> getMauDaThuChoXetNghiem(PhanQuyenNguCanh context, LocalDate start, LocalDate end, int dateTypeIdx) {
        return getDanhSachPhieuXetNghiem(context, start, end, dateTypeIdx).stream()
                .filter(p -> p.statusEnum().isVisibleInLabWorkspace())
                .toList();
    }

    private static TrangThaiChiDinhDichVu tongHopTrangThaiXetNghiem(List<DongXetNghiem> lines) {
        boolean tatCaDaHuy = true;
        boolean tatCaDaHoanTat = true;
        boolean tatCaDaDuyetHoacHoanTat = true;
        boolean batKyDangThucThi = false;
        boolean batKyDaDuyet = false;
        boolean batKyDaThu = false;
        for (DongXetNghiem l : lines) {
            TrangThaiChiDinhDichVu st = l.statusEnum();
            if (!st.isCancelled()) {
                tatCaDaHuy = false;
                if (!st.isResultReleased()) {
                    tatCaDaHoanTat = false;
                }
                if (!(st.isApproved() || st.isResultReleased())) {
                    tatCaDaDuyetHoacHoanTat = false;
                }
                if (st.isExecuting()) {
                    batKyDangThucThi = true;
                } else if (st.isApproved()) {
                    batKyDaDuyet = true;
                    batKyDaThu = true;
                } else if (st.isSampleCollectedWaitingExec() || st.isResultReleased()) {
                    batKyDaThu = true;
                }
            }
        }
        if (tatCaDaHuy) return TrangThaiChiDinhDichVu.DA_HUY;
        if (tatCaDaHoanTat) return TrangThaiChiDinhDichVu.DA_CO_KET_QUA;
        if (tatCaDaDuyetHoacHoanTat && batKyDaDuyet) return TrangThaiChiDinhDichVu.DA_DUYET_KET_QUA;
        if (batKyDangThucThi) return TrangThaiChiDinhDichVu.DANG_THUC_HIEN;
        if (batKyDaDuyet) return TrangThaiChiDinhDichVu.DA_DUYET_KET_QUA;
        if (batKyDaThu) return TrangThaiChiDinhDichVu.DA_LAY_MAU;
        return TrangThaiChiDinhDichVu.CHO_THUC_HIEN;
    }

    public boolean markDaLayMau(int visitId, String barcode, int orderId, PhanQuyenNguCanh context) {
        return chuyenTrangThaiXetNghiem(context, visitId, barcode, orderId, Transition.COLLECT);
    }

    public boolean markDangXetNghiem(int visitId, String barcode, int orderId, PhanQuyenNguCanh context) {
        return chuyenTrangThaiXetNghiem(context, visitId, barcode, orderId, Transition.START);
    }

    public boolean cancelThucHienXetNghiem(int visitId, String barcode, int orderId, PhanQuyenNguCanh context) {
        return chuyenTrangThaiXetNghiem(context, visitId, barcode, orderId, Transition.CANCEL_EXECUTION);
    }

    public boolean releaseKetQuaDaDuyet(int visitId, String barcode, int orderId, PhanQuyenNguCanh context) {
        return chuyenTrangThaiXetNghiem(context, visitId, barcode, orderId, Transition.RELEASE);
    }

    public boolean reopenVeDangXetNghiem(int visitId, String barcode, int orderId, PhanQuyenNguCanh context) {
        return chuyenTrangThaiXetNghiem(context, visitId, barcode, orderId, Transition.REOPEN);
    }

    private enum Transition {
        COLLECT("DA_LAY_MAU", "DA_CHI_DINH", "CHO_THUC_HIEN", """
                thoiGianBatDauLayMau=COALESCE(o.thoiGianBatDauLayMau,SYSDATETIME()),
                thoiGianKetThucLayMau=SYSDATETIME(),nguoiLayMau=a.id
                """),
        START("DANG_THUC_HIEN", "DA_LAY_MAU", "DA_LAY_MAU", "thoiGianThucHien=SYSDATETIME(),bacSiThucHien=a.id"),
        CANCEL_EXECUTION("DA_LAY_MAU", "DANG_THUC_HIEN", "DANG_THUC_HIEN", "thoiGianThucHien=NULL,thoiGianTraKetQua=NULL"),
        RELEASE("DA_CO_KET_QUA", "DA_DUYET_KET_QUA", "DA_DUYET_KET_QUA", "thoiGianTraKetQua=SYSDATETIME()"),
        REOPEN("DANG_THUC_HIEN", "DA_DUYET_KET_QUA", "DA_CO_KET_QUA", "thoiGianTraKetQua=NULL");

        private final String trangThaiThanhVien2;
        private final String truocDoThanhVien;
        private final String thayTheTruocDo;
        private final String cacNgayThanhVien;

        Transition(String status, String prior, String alternatePrior, String dates) {
            this.trangThaiThanhVien2 = status;
            this.truocDoThanhVien = prior;
            this.thayTheTruocDo = alternatePrior;
            this.cacNgayThanhVien = dates;
        }
    }

    private boolean chuyenTrangThaiXetNghiem(PhanQuyenNguCanh context, int visitId, String barcode, int orderId,
                               Transition change) {
        if (!coCsdl || context == null || !context.isValid() || visitId <= 0 || orderId <= 0) return false;
        return quanLyGiaoDichThanhVien.inTransaction(() -> {
            var action = switch (change) {
                case COLLECT -> vn.clinicmanagement.domain.common.enums.HanhDongQuyen.LAY_MAU;
                case START -> vn.clinicmanagement.domain.common.enums.HanhDongQuyen.TIEP_NHAN;
                case RELEASE, REOPEN -> vn.clinicmanagement.domain.common.enums.HanhDongQuyen.DUYET_KET_QUA;
                case CANCEL_EXECUTION -> vn.clinicmanagement.domain.common.enums.HanhDongQuyen.NHAP_KET_QUA;
            };
            if (!phamViGhiThanhVien.hasQuyenThucHien(context, orderId, action)) {
                return KetQua.failure("AUTH_ACCESS_DENIED", "Phiếu xét nghiệm ngoài phạm vi của phiên.");
            }
            String vaiTro = context.maVaiTro() != null ? context.maVaiTro().trim() : "";
            boolean toanCoSoXetNghiem = "ADMIN".equals(context.maVaiTro());
            String khoaPhamViMenhDe = toanCoSoXetNghiem ? "" : " AND COALESCE(p.maKhoa,v.maKhoa)=? ";
            // Barcode của chỉ định gốc xác định nhóm mẫu. Chỉ ADMIN có phạm vi toàn cơ sở; các dòng chung barcode vẫn phải thuộc khoa thực hiện.
            String sql = """
                    UPDATE o SET trangThai=?,updatedAt=SYSDATETIME(),updatedBy=a.id,version=o.version+1,%s
                    FROM dbo.ChiDinhDichVu o
                    JOIN dbo.ChiDinhDichVu anchor ON anchor.maLuotKham=o.maLuotKham
                         AND (o.id=anchor.id OR (NULLIF(anchor.soBarcode,'') IS NOT NULL AND o.soBarcode=anchor.soBarcode))
                    JOIN dbo.LuotKham v ON v.id=o.maLuotKham
                    JOIN dbo.DanhMucDichVu d ON d.id=o.maDichVu AND d.loaiDichVu='XET_NGHIEM'
                    LEFT JOIN dbo.PhongKham p ON p.id=o.maPhongThucHien
                    LEFT JOIN dbo.Khoa k ON k.id=p.maKhoa
                    CROSS JOIN (SELECT CAST(? AS INT) id) a
                    WHERE anchor.id=? AND o.maLuotKham=? AND (NULLIF(anchor.soBarcode,'') IS NULL OR anchor.soBarcode=?)
                      AND anchor.isDeleted=0 AND o.isDeleted=0 AND v.isDeleted=0 AND v.maCoSo=?
                      %s
                      AND (o.maPhongThucHien IS NULL OR (k.maCoSo=v.maCoSo AND p.isDeleted=0 AND k.isDeleted=0))
                      AND o.trangThai IN (?,?)
                    """.formatted(change.cacNgayThanhVien, khoaPhamViMenhDe);
            try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire(); var cauLenh = phienMuonKetNoi.connection().prepareStatement(sql)) {
                int p = 1;
                cauLenh.setString(p++, change.trangThaiThanhVien2);
                cauLenh.setInt(p++, context.idNhanVien());
                cauLenh.setInt(p++, orderId);
                cauLenh.setInt(p++, visitId);
                cauLenh.setString(p++, barcode);
                cauLenh.setInt(p++, context.idCoSo());
                if (!toanCoSoXetNghiem) {
                    cauLenh.setInt(p++, context.idKhoa());
                }
                cauLenh.setString(p++, change.truocDoThanhVien);
                cauLenh.setString(p++, change.thayTheTruocDo);
                if (cauLenh.executeUpdate() == 0) {
                    return KetQua.failure("INVALID_STATE", "Trạng thái phiếu đã thay đổi hoặc mã mẫu không khớp.");
                }
                if (change == Transition.RELEASE || change == Transition.REOPEN) {
                    syncTrangThaiLuotKham(phienMuonKetNoi.connection(), visitId, context.idNhanVien(), change == Transition.REOPEN);
                }
                return KetQua.success(Boolean.TRUE);
            } catch (SQLException ex) {
                throw new IllegalStateException("Không cập nhật được trạng thái mẫu xét nghiệm.", ex);
            }
        }).isSuccess();
    }

    private static void syncTrangThaiLuotKham(Connection c, int visitId, int employeeId, boolean reopening)
            throws SQLException {
        String sql = reopening ? """
                UPDATE dbo.LuotKham SET trangThai='CHO_CLS',updatedAt=SYSDATETIME(),updatedBy=?,version=version+1
                WHERE id=? AND isDeleted=0 AND trangThai='DANG_KHAM'
                """ : """
                UPDATE dbo.LuotKham SET trangThai='DANG_KHAM',updatedAt=SYSDATETIME(),updatedBy=?,version=version+1
                WHERE id=? AND isDeleted=0 AND trangThai='CHO_CLS'
                  AND NOT EXISTS (
                      SELECT 1 FROM dbo.ChiDinhDichVu o JOIN dbo.DanhMucDichVu d ON d.id=o.maDichVu
                      WHERE o.maLuotKham=LuotKham.id AND o.isDeleted=0 AND d.loaiDichVu NOT IN ('KHAM_BENH','KHAM')
                        AND o.trangThai NOT IN ('DA_CO_KET_QUA','DA_HUY')
                  )
                """;
        try (var lenhTruyVan = c.prepareStatement(sql)) {
            lenhTruyVan.setInt(1, employeeId);
            lenhTruyVan.setInt(2, visitId);
            lenhTruyVan.executeUpdate();
        }
    }

    public record LichSuKetQuaDong(
            LocalDateTime orderedAt,
            String orderCode,
            String serviceName,
            String indicatorName,
            String resultValue,
            String unit,
            String referenceRange,
            String evaluation) {}

    public List<LichSuKetQuaDong> getLichSuXetNghiemBenhNhan(int facilityId, String patientCode) { return List.of(); }
    public List<LichSuKetQuaDong> getLichSuXetNghiemBenhNhan(PhanQuyenNguCanh context,int facilityId,String patientCode) {
        if (!coCsdl || context == null || !context.isValid() || context.idCoSo() != facilityId
                || patientCode == null || patientCode.isBlank()) {
            return List.of();
        }
        var phamVi = phamViGhiThanhVien.getPhamViXemDanhSach(context);
        if (phamVi.isEmpty() && !phamViGhiThanhVien.coQuyenXem(context)) return List.of();
        if (phamVi.isPresent()) {
            var p = phamVi.get();
            if (!p.khopVoi(context)) return List.of();
        }
        String locPhamVi = phamVi.isEmpty() ? "" : phamVi.get().toanCoSo()
                ? "AND (cd.maPhongThucHien IS NULL OR (rk.maCoSo=lk.maCoSo AND rp.isDeleted=0 AND rk.isDeleted=0)) "
                : phamVi.get().maBacSi() != null ? "AND lk.maBacSi=? "
                : "AND COALESCE(rp.maKhoa,lk.maKhoa)=? "
                + "AND (cd.maPhongThucHien IS NULL OR (rk.maCoSo=lk.maCoSo AND rp.isDeleted=0 AND rk.isDeleted=0)) ";
        String sql = "SELECT cd.id, cd.thoiGianChiDinh, cd.maPhieuChiDinh, dv.tenDichVu, "
                + "COALESCE(NULLIF(ct.tenChiSo, N''), dv.tenDichVu) AS tenChiSo, "
                + "COALESCE(NULLIF(ct.giaTri, N''), cd.ketQua, N'') AS giaTri, "
                + "ISNULL(ct.donViDo, N'') AS donViDo, "
                + "ISNULL(ct.khoangThamChieu, N'') AS khoangThamChieu, "
                + "COALESCE(NULLIF(ct.danhGia, N''), cd.ketLuan, N'') AS danhGia "
                + "FROM dbo.ChiDinhDichVu cd "
                + "JOIN dbo.DanhMucDichVu dv ON dv.id = cd.maDichVu AND dv.loaiDichVu = 'XET_NGHIEM' "
                + "JOIN dbo.LuotKham lk ON lk.id = cd.maLuotKham AND lk.isDeleted = 0 "
                + "JOIN dbo.BenhNhan bn ON bn.id = lk.maBenhNhan AND bn.isDeleted = 0 "
                + "LEFT JOIN dbo.PhongKham rp ON rp.id=cd.maPhongThucHien "
                + "LEFT JOIN dbo.Khoa rk ON rk.id=rp.maKhoa "
                + "LEFT JOIN dbo.ChiTietKetQuaXetNghiem ct ON ct.maChiDinhDichVu = cd.id AND ct.isDeleted = 0 "
                + "WHERE cd.isDeleted = 0 AND lk.maCoSo = ? "
                + "AND ISNULL(bn.maBenhNhanFormat, CONCAT('BN-', bn.id)) = ? "
                + "AND (cd.trangThai = 'DA_CO_KET_QUA' OR ISNULL(cd.ketQua, N'') <> N'' OR ISNULL(ct.giaTri, N'') <> N'') "
                + locPhamVi
                + "ORDER BY cd.thoiGianChiDinh ASC, cd.id ASC, ct.id ASC";
        List<LichSuKetQuaDong> cacDong = new ArrayList<>();
        DateTimeFormatter maDay = DateTimeFormatter.ofPattern("yyMMdd");
        try (var phien = nguonKetNoiThanhVien.acquire();
             PreparedStatement lenhTruyVan = phien.connection().prepareStatement(sql)) {
            lenhTruyVan.setInt(1, facilityId);
            lenhTruyVan.setString(2, patientCode.trim());
            if (phamVi.isPresent() && !phamVi.get().toanCoSo()) lenhTruyVan.setInt(3,
                    phamVi.get().maBacSi() != null ? phamVi.get().maBacSi() : phamVi.get().maKhoa());
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    if (phamVi.isEmpty() && !phamViGhiThanhVien.hasQuyenXem(context,ketQuaTruyVan.getInt("id"))) continue;
                    String val = str(ketQuaTruyVan, "giaTri");
                    if (val.isEmpty()) continue;
                    int id = ketQuaTruyVan.getInt("id");
                    LocalDateTime ordAt = ts(ketQuaTruyVan, "thoiGianChiDinh");
                    String maDb = str(ketQuaTruyVan, "maPhieuChiDinh");
                    String ma = !maDb.isEmpty() ? maDb
                            : ("XN" + (ordAt != null ? ordAt.format(maDay) : "") + "." + id);
                    cacDong.add(new LichSuKetQuaDong(
                            ordAt,
                            ma,
                            str(ketQuaTruyVan, "tenDichVu"),
                            str(ketQuaTruyVan, "tenChiSo"),
                            val,
                            str(ketQuaTruyVan, "donViDo"),
                            str(ketQuaTruyVan, "khoangThamChieu"),
                            str(ketQuaTruyVan, "danhGia")));
                }
            }
        } catch (SQLException ignored) {
            return List.of();
        }
        return cacDong;
    }

    private static String str(ResultSet rs, String col) throws SQLException {
        return Objects.toString(rs.getString(col), "").trim();
    }

    private static LocalDate date(ResultSet rs, String col) throws SQLException {
        java.sql.Date d = rs.getDate(col);
        return d != null ? d.toLocalDate() : null;
    }

    private static LocalDateTime ts(ResultSet rs, String col) throws SQLException {
        Timestamp t = rs.getTimestamp(col);
        return t != null ? t.toLocalDateTime() : null;
    }
}
