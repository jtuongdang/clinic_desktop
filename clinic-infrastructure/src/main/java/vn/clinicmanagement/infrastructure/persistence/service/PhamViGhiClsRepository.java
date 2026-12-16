package vn.clinicmanagement.infrastructure.persistence.service;

import vn.clinicmanagement.application.authorization.PhanQuyenDichVu;
import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.cls.PhamViGhiCls;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;

import java.sql.SQLException;
import java.sql.Types;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

public final class PhamViGhiClsRepository implements PhamViGhiCls {
    private static final Set<String> ORDER_ROLES = Set.of("DOCTOR", "ADMIN");
    private static final Set<String> RESULT_ROLES = Set.of("LAB_TECH", "DOCTOR", "ADMIN");

    private final JdbcConnectionProvider connections;
    private final PhanQuyenDichVu authorization;

    public PhamViGhiClsRepository(JdbcConnectionProvider connections, PhanQuyenDichVu authorization) {
        this.connections = Objects.requireNonNull(connections);
        this.authorization = Objects.requireNonNull(authorization);
    }

    @Override
    public boolean canOrder(PhanQuyenNguCanh context, int visitId, Integer performingRoomId) {
        if (!assigned(context, ORDER_ROLES)) return false;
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
        try (var lease = connections.acquire(); var statement = lease.connection().prepareStatement(sql)) {
            statement.setInt(1, visitId);
            statement.setInt(2, context.facilityId());
            statement.setInt(3, context.departmentId());
            statement.setObject(4, performingRoomId, Types.INTEGER);
            statement.setObject(5, performingRoomId, Types.INTEGER);
            try (var result = statement.executeQuery()) {
                return result.next();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không kiểm tra được phạm vi chỉ định CLS.", ex);
        }
    }

    @Override
    public boolean canCancel(PhanQuyenNguCanh context, int orderId) {
        return assigned(context, ORDER_ROLES) && orderInScope(context, orderId, false);
    }

    @Override
    public boolean canRecord(PhanQuyenNguCanh context, int orderId) {
        return assigned(context, RESULT_ROLES) && orderInScope(context, orderId, true);
    }

    private boolean assigned(PhanQuyenNguCanh context, Set<String> roles) {
        return context != null && context.isValid() && roles.contains(context.roleCode().trim().toUpperCase(Locale.ROOT))
                && authorization.evaluateActiveAssignment(context).allowed();
    }

    private boolean orderInScope(PhanQuyenNguCanh context, int orderId, boolean usePerformingRoom) {
        String role = context.roleCode() != null ? context.roleCode().trim().toUpperCase(Locale.ROOT) : "";
        boolean facilityWide = "ADMIN".equals(role);
        String scopeClause;
        if (facilityWide) {
            scopeClause = " AND (o.maPhongThucHien IS NULL OR (k.maCoSo=v.maCoSo AND p.isDeleted=0 AND k.isDeleted=0))";
        } else if (usePerformingRoom) {
            scopeClause = """
                      AND COALESCE(p.maKhoa,v.maKhoa)=?
                      AND (o.maPhongThucHien IS NULL OR (k.maCoSo=v.maCoSo AND p.isDeleted=0 AND k.isDeleted=0))
                    """;
        } else {
            scopeClause = " AND v.maKhoa=?";
        }
        String sql = """
                SELECT 1 FROM dbo.ChiDinhDichVu o WITH (UPDLOCK,HOLDLOCK)
                JOIN dbo.LuotKham v WITH (UPDLOCK,HOLDLOCK) ON v.id=o.maLuotKham
                LEFT JOIN dbo.PhongKham p WITH (HOLDLOCK) ON p.id=o.maPhongThucHien
                LEFT JOIN dbo.Khoa k WITH (HOLDLOCK) ON k.id=p.maKhoa
                WHERE o.id=? AND v.maCoSo=? AND o.isDeleted=0 AND v.isDeleted=0
                """ + scopeClause;
        try (var lease = connections.acquire(); var statement = lease.connection().prepareStatement(sql)) {
            statement.setInt(1, orderId);
            statement.setInt(2, context.facilityId());
            if (!facilityWide) {
                statement.setInt(3, context.departmentId());
            }
            try (var result = statement.executeQuery()) {
                return result.next();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không kiểm tra được phạm vi kết quả CLS.", ex);
        }
    }
}
