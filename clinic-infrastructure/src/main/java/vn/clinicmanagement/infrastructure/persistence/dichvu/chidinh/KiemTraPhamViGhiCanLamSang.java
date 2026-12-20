package vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh;

import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenYeuCau;
import vn.clinicmanagement.application.cls.interfaces.IKiemTraPhamViGhiCanLamSang;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

import java.sql.SQLException;
import java.sql.Types;
import java.util.Locale;
import java.util.Objects;

public final class KiemTraPhamViGhiCanLamSang implements IKiemTraPhamViGhiCanLamSang {
    private final JdbcConnectionProvider nguonKetNoiThanhVien;
    private final PhanQuyenDichVu phanQuyenThanhVien;

    public KiemTraPhamViGhiCanLamSang(JdbcConnectionProvider connections, PhanQuyenDichVu authorization) {
        this.nguonKetNoiThanhVien = Objects.requireNonNull(connections);
        this.phanQuyenThanhVien = Objects.requireNonNull(authorization);
    }

    @Override public boolean coQuyenXem(PhanQuyenNguCanh context) { return hasQuyen(context,HanhDongQuyen.XEM); }
    @Override public java.util.Optional<PhamViXemDanhSach> getPhamViXemDanhSach(PhanQuyenNguCanh context) {
        if (context == null || !context.isValid()) return java.util.Optional.empty();
        // Vai tro chua chuan hoa tiep tuc di qua cach kiem tra tung chi dinh cu.
        if (!context.maVaiTro().equals(context.maVaiTro().trim().toUpperCase(Locale.ROOT))) return java.util.Optional.empty();
        var phamVi = phanQuyenThanhVien.getPhamViDuLieu(context, "CAN_LAM_SANG", HanhDongQuyen.XEM);
        if (phamVi.isEmpty()) return java.util.Optional.empty();
        boolean toanCoSo = "ADMIN".equals(context.maVaiTro())
                && phamVi.get() == vn.clinicmanagement.domain.common.enums.PhamViDuLieu.CO_SO;
        return java.util.Optional.of(new PhamViXemDanhSach(context.idCoSo(), context.idKhoa(),
                "DOCTOR".equals(context.maVaiTro()) ? context.idNhanVien() : null, toanCoSo));
    }

    @Override public boolean hasQuyenXem(PhanQuyenNguCanh context,int orderId) {
        if (context == null || !context.isValid()) return false;
        var phamVi = phanQuyenThanhVien.getPhamViDuLieu(context, "CAN_LAM_SANG", HanhDongQuyen.XEM);
        if (phamVi.isEmpty()) return false;
        boolean toanCoSo = "ADMIN".equalsIgnoreCase(context.maVaiTro().trim())
                && phamVi.get() == vn.clinicmanagement.domain.common.enums.PhamViDuLieu.CO_SO;
        return chiDinhTrongPhamVi(context, orderId, !"DOCTOR".equals(context.maVaiTro()), toanCoSo);
    }
    @Override
    public boolean hasQuyenChiDinhDichVu(PhanQuyenNguCanh context, int visitId, Integer performingRoomId) {
        var phamVi = context == null ? java.util.Optional.<vn.clinicmanagement.domain.common.enums.PhamViDuLieu>empty()
                : phanQuyenThanhVien.getPhamViDuLieu(context, "CAN_LAM_SANG", HanhDongQuyen.TAO);
        if (phamVi.isEmpty()) {
            return false;
        }
        String sql = """
                SELECT 1 FROM dbo.LuotKham v WITH (UPDLOCK,HOLDLOCK)
                WHERE v.id=? AND v.maCoSo=? AND (?=1 OR v.maKhoa=?) AND v.isDeleted=0
                  AND (?=0 OR v.maBacSi=?)
                  AND (? IS NULL OR EXISTS (
                      SELECT 1 FROM dbo.PhongKham p WITH (HOLDLOCK)
                      JOIN dbo.Khoa k WITH (HOLDLOCK) ON k.id=p.maKhoa
                      WHERE p.id=? AND k.maCoSo=v.maCoSo AND p.isDeleted=0 AND p.hoatDong=1
                        AND k.isDeleted=0 AND k.hoatDong=1
                  ))
                """;
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire(); var cauLenh = phienMuonKetNoi.connection().prepareStatement(sql)) {
            cauLenh.setInt(1, visitId);
            cauLenh.setInt(2, context.idCoSo());
            cauLenh.setInt(3, phamVi.get() == vn.clinicmanagement.domain.common.enums.PhamViDuLieu.CO_SO ? 1 : 0);
            cauLenh.setInt(4, context.idKhoa());
            boolean assigned = phamVi.get() == vn.clinicmanagement.domain.common.enums.PhamViDuLieu.PHAN_CONG;
            cauLenh.setInt(5, assigned ? 1 : 0);
            cauLenh.setInt(6, context.idNhanVien());
            cauLenh.setObject(7, performingRoomId, Types.INTEGER);
            cauLenh.setObject(8, performingRoomId, Types.INTEGER);
            try (var ketQua = cauLenh.executeQuery()) {
                return ketQua.next();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không kiểm tra được phạm vi chỉ định CLS.", ex);
        }
    }

    @Override
    public boolean hasQuyenHuyChiDinhDichVu(PhanQuyenNguCanh context, int orderId) {
        return hasQuyen(context, HanhDongQuyen.HUY_CHI_DINH) && chiDinhTrongPhamVi(context, orderId, false);
    }

    @Override
    public boolean hasQuyenGhiNhanKetQuaDichVu(PhanQuyenNguCanh context, int orderId) {
        return hasQuyen(context, HanhDongQuyen.NHAP_KET_QUA) && chiDinhTrongPhamVi(context, orderId, true);
    }

    @Override
    public boolean hasQuyenThucHien(PhanQuyenNguCanh context, int orderId, HanhDongQuyen action) {
        return switch (action) {
            case TIEP_NHAN, LAY_MAU, NHAP_KET_QUA, DUYET_KET_QUA ->
                    hasQuyen(context, action) && chiDinhTrongPhamVi(context, orderId, true);
            default -> false;
        };
    }

    private boolean hasQuyen(PhanQuyenNguCanh context, HanhDongQuyen action) {
        return context != null && context.isValid()
                && phanQuyenThanhVien.getPhamViDuLieu(context, "CAN_LAM_SANG", action).isPresent();
    }

    private boolean chiDinhTrongPhamVi(PhanQuyenNguCanh context, int orderId, boolean usePerformingRoom) {
        return chiDinhTrongPhamVi(context, orderId, usePerformingRoom, "ADMIN".equals(context.maVaiTro()));
    }

    private boolean chiDinhTrongPhamVi(PhanQuyenNguCanh context, int orderId, boolean usePerformingRoom, boolean toanCoSo) {
        // Quyen xem toan co so van gioi han theo co so cua luot kham.
        boolean assignedDoctor = !usePerformingRoom && "DOCTOR".equals(context.maVaiTro());
        String phamViMenhDe;
        if (toanCoSo) {
            phamViMenhDe = " AND (o.maPhongThucHien IS NULL OR (k.maCoSo=v.maCoSo AND p.isDeleted=0 AND k.isDeleted=0))";
        } else if (usePerformingRoom) {
            phamViMenhDe = """
                      AND COALESCE(p.maKhoa,v.maKhoa)=?
                      AND (o.maPhongThucHien IS NULL OR (k.maCoSo=v.maCoSo AND p.isDeleted=0 AND k.isDeleted=0))
                    """;
        } else {
            phamViMenhDe = assignedDoctor ? " AND v.maBacSi=?" : " AND v.maKhoa=?";
        }
        String sql = """
                SELECT 1 FROM dbo.ChiDinhDichVu o WITH (UPDLOCK,HOLDLOCK)
                JOIN dbo.LuotKham v WITH (UPDLOCK,HOLDLOCK) ON v.id=o.maLuotKham
                LEFT JOIN dbo.PhongKham p WITH (HOLDLOCK) ON p.id=o.maPhongThucHien
                LEFT JOIN dbo.Khoa k WITH (HOLDLOCK) ON k.id=p.maKhoa
                WHERE o.id=? AND v.maCoSo=? AND o.isDeleted=0 AND v.isDeleted=0
                """ + phamViMenhDe;
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire(); var cauLenh = phienMuonKetNoi.connection().prepareStatement(sql)) {
            cauLenh.setInt(1, orderId);
            cauLenh.setInt(2, context.idCoSo());
            if (!toanCoSo) {
                cauLenh.setInt(3, assignedDoctor ? context.idNhanVien() : context.idKhoa());
            }
            try (var ketQua = cauLenh.executeQuery()) {
                return ketQua.next();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không kiểm tra được phạm vi kết quả CLS.", ex);
        }
    }
}
