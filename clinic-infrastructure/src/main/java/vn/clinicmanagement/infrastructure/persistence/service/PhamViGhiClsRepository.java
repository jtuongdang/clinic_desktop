package vn.clinicmanagement.infrastructure.persistence.service;

import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.cls.ports.PhamViGhiCls;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;

import java.sql.SQLException;
import java.sql.Types;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

public final class PhamViGhiClsRepository implements PhamViGhiCls {
    private static final Set<String> CHI_DINH_CAC_VAI_TRO = Set.of("DOCTOR", "ADMIN");
    private static final Set<String> KET_QUA_CAC_VAI_TRO = Set.of("LAB_TECH", "DOCTOR", "ADMIN");

    private final JdbcConnectionProvider nguonKetNoiThanhVien;
    private final PhanQuyenDichVu phanQuyenThanhVien;

    public PhamViGhiClsRepository(JdbcConnectionProvider connections, PhanQuyenDichVu authorization) {
        this.nguonKetNoiThanhVien = Objects.requireNonNull(connections);
        this.phanQuyenThanhVien = Objects.requireNonNull(authorization);
    }

    @Override
    public boolean coQuyenChiDinhDichVu(PhanQuyenNguCanh context, int visitId, Integer performingRoomId) {
        if (!assigned(context, CHI_DINH_CAC_VAI_TRO)) return false;
        String sql = """
                SELECT 1 FROM dbo.LuotKham v WITH (UPDLOCK,HOLDLOCK)
                WHERE v.id=? AND v.maCoSo=? AND v.maKhoa=? AND v.isDeleted=0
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
            cauLenh.setInt(3, context.idKhoa());
            cauLenh.setObject(4, performingRoomId, Types.INTEGER);
            cauLenh.setObject(5, performingRoomId, Types.INTEGER);
            try (var ketQua = cauLenh.executeQuery()) {
                return ketQua.next();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không kiểm tra được phạm vi chỉ định CLS.", ex);
        }
    }

    @Override
    public boolean coQuyenHuyChiDinhDichVu(PhanQuyenNguCanh context, int orderId) {
        return assigned(context, CHI_DINH_CAC_VAI_TRO) && orderInScope(context, orderId, false);
    }

    @Override
    public boolean coQuyenGhiNhanKetQuaDichVu(PhanQuyenNguCanh context, int orderId) {
        return assigned(context, KET_QUA_CAC_VAI_TRO) && orderInScope(context, orderId, true);
    }

    private boolean assigned(PhanQuyenNguCanh context, Set<String> roles) {
        return context != null && context.isValid() && roles.contains(context.maVaiTro().trim().toUpperCase(Locale.ROOT))
                && phanQuyenThanhVien.evaluateActiveAssignment(context).duocPhep();
    }

    private boolean orderInScope(PhanQuyenNguCanh context, int orderId, boolean usePerformingRoom) {
        String vaiTro = context.maVaiTro() != null ? context.maVaiTro().trim().toUpperCase(Locale.ROOT) : "";
        boolean toanCoSo = "ADMIN".equals(vaiTro);
        String phamViMenhDe;
        if (toanCoSo) {
            phamViMenhDe = " AND (o.maPhongThucHien IS NULL OR (k.maCoSo=v.maCoSo AND p.isDeleted=0 AND k.isDeleted=0))";
        } else if (usePerformingRoom) {
            phamViMenhDe = """
                      AND COALESCE(p.maKhoa,v.maKhoa)=?
                      AND (o.maPhongThucHien IS NULL OR (k.maCoSo=v.maCoSo AND p.isDeleted=0 AND k.isDeleted=0))
                    """;
        } else {
            phamViMenhDe = " AND v.maKhoa=?";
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
                cauLenh.setInt(3, context.idKhoa());
            }
            try (var ketQua = cauLenh.executeQuery()) {
                return ketQua.next();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không kiểm tra được phạm vi kết quả CLS.", ex);
        }
    }
}
