package vn.clinicmanagement.application.payroll;

import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;

import vn.clinicmanagement.application.payroll.interfaces.IGhiKiemToanKhoaKyLuong;
import vn.clinicmanagement.application.payroll.audit.TienLuongKyDaKhoaKiemToan;
import vn.clinicmanagement.domain.payroll.repository.ITienLuongRepository;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.domain.payroll.BangLuong;
import vn.clinicmanagement.domain.payroll.KyLuong;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

final class TienLuongHandlerTestHoTro {
    private TienLuongHandlerTestHoTro() {}

    static KyLuong period(int id, int month, int year, boolean locked) {
        KyLuong ky = new KyLuong();
        ky.setId(id);
        ky.setTenKy(month + "/" + year);
        ky.setThang(month);
        ky.setNam(year);
        ky.setDaChot(locked);
        return ky;
    }

    static PhanQuyenNguCanh authorization(String roleCode) {
        return PhanQuyenTestFixture.nguCanh(10, 2, roleCode, 1, 3, UUID.randomUUID());
    }

    static KiemToanTacNhanNguCanh actor(String roleCode) {
        return new KiemToanTacNhanNguCanh(10, 2, roleCode, 1, 3, "PAYROLL-TEST", UUID.randomUUID());
    }

    static final class InMemoryPayrollRepository implements ITienLuongRepository {
        final Map<Integer, KyLuong> cacKyThanhVien = new HashMap<>();
        final List<BangLuong> cacBangLuongThanhVien = new ArrayList<>();
        private int bangLuongIdTrinhTu = 1;

        @Override
        public Optional<KyLuong> getKyLuongTheoMa(int periodId) {
            return Optional.ofNullable(cacKyThanhVien.get(periodId));
        }

        @Override
        public Optional<KyLuong> getKyLuongTheoThangNam(int month, int year) {
            return cacKyThanhVien.values().stream()
                    .filter(period -> period.getThang() == month && period.getNam() == year)
                    .findFirst();
        }

        @Override
        public KyLuong saveKyLuong(KyLuong period) {
            cacKyThanhVien.put(period.getId(), period);
            return period;
        }

        @Override
        public BangLuong saveBangLuong(BangLuong payroll) {
            payroll.setId(bangLuongIdTrinhTu++);
            cacBangLuongThanhVien.add(payroll);
            return payroll;
        }

        @Override
        public List<BangLuong> getBangLuongTheoMaKyLuong(int periodId) {
            return cacBangLuongThanhVien.stream().filter(payroll -> payroll.getMaKyLuong() == periodId).toList();
        }
    }

    static final class RecordingPayrollAuditPort implements IGhiKiemToanKhoaKyLuong {
        final List<TienLuongKyDaKhoaKiemToan> cacBanGhiThanhVien = new ArrayList<>();

        @Override
        public void recordNhatKyKhoaKyLuongDocLap(TienLuongKyDaKhoaKiemToan entry) {
            cacBanGhiThanhVien.add(entry);
        }
    }
}
