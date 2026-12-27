package vn.clinicmanagement.application.cls.handler;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Map;
import java.util.LinkedHashMap;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.cls.interfaces.IChiTietXetNghiemRepository;
import vn.clinicmanagement.application.cls.interfaces.IChiTietXetNghiemRepository.ChiTiet;
import vn.clinicmanagement.domain.common.enums.LoaiDichVu;
import vn.clinicmanagement.domain.repositories.IChiDinhDichVuRepository;
import vn.clinicmanagement.domain.service.ChiDinhDichVu;
import vn.clinicmanagement.domain.service.ChiTietKetQuaXetNghiem;
import vn.clinicmanagement.domain.service.DanhMucDichVu;
import vn.clinicmanagement.domain.service.ThietLapThucHienDichVu;


public final class ChiDinhCanLamSangHandler extends vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen {
    private final IChiDinhDichVuRepository repository;

    public ChiDinhCanLamSangHandler(IChiDinhDichVuRepository repository) {
        this.repository = Objects.requireNonNull(repository, "repository");
    }

    public Optional<ChiDinhDichVu> findChiDinhTheoId(int maChiDinh) {
        return chiDinhTrongPhamVi(nguCanhHienTai(),maChiDinh) ? repository.findTheoId(maChiDinh) : Optional.empty();
    }

    public List<ChiDinhDichVu> getTatCaChiDinh() {
        return repository.getTatCa().stream().filter(o -> o.getId()!=null && chiDinhTrongPhamVi(nguCanhHienTai(),o.getId())).toList();
    }

    public List<ChiTietKetQuaXetNghiem> getKetQuaTheoChiDinh(int maChiDinh) {
        return chiDinhTrongPhamVi(nguCanhHienTai(),maChiDinh) ? repository.getKetQuaTheoChiDinh(maChiDinh) : List.of();
    }

    public ThietLapThucHienDichVu getCauHinhThucHienDichVu(int maChiDinh) {
        if (!chiDinhTrongPhamVi(nguCanhHienTai(),maChiDinh)) throw new SecurityException("Chỉ định ngoài phạm vi được phân công.");
        return repository.getCauHinhThucHienDichVu(maChiDinh);
    }

    /** Tai du ket qua va cau hinh cua phieu, khong tra du lieu khi co chi dinh ngoai pham vi. */
    public Map<Integer, ChiTiet> getChiTietXetNghiem(List<Integer> cacMaChiDinh, PhanQuyenNguCanh auth) {
        if (auth == null || !auth.isValid()) throw new SecurityException("Phiên làm việc không hợp lệ.");
        if (cacMaChiDinh == null || cacMaChiDinh.size() > 1000
                || cacMaChiDinh.stream().anyMatch(id -> id == null || id <= 0))
            throw new IllegalArgumentException("Danh sách chỉ định không hợp lệ.");
        var cacMa = cacMaChiDinh.stream().distinct().toList();
        if (cacMa.isEmpty()) return Map.of();
        var phamVi = phamViXemDanhSachCanLamSang(auth);
        Map<Integer, ChiTiet> ketQua = new LinkedHashMap<>();
        if (phamVi.isPresent() && repository instanceof IChiTietXetNghiemRepository khoDoc) {
            var p = phamVi.get();
            if (!p.khopVoi(auth))
                throw new SecurityException("Chỉ định ngoài phạm vi được phân công.");
            for (int i = 0; i < cacMa.size(); i += 100) {
                var nhom = cacMa.subList(i, Math.min(i + 100, cacMa.size()));
                var duLieu = khoDoc.getChiTietXetNghiem(nhom, p);
                if (!duLieu.keySet().equals(new java.util.HashSet<>(nhom)))
                    throw new SecurityException("Chỉ định ngoài phạm vi được phân công.");
                ketQua.putAll(duLieu);
            }
        } else {
            // Kho khac van kiem tra quyen tung chi dinh, dung mot lan cho ca hai phan du lieu.
            for (int id : cacMa) {
                if (!chiDinhTrongPhamVi(auth, id)) throw new SecurityException("Chỉ định ngoài phạm vi được phân công.");
                ketQua.put(id, new ChiTiet(repository.getKetQuaTheoChiDinh(id), repository.getCauHinhThucHienDichVu(id)));
            }
        }
        return java.util.Collections.unmodifiableMap(ketQua);
    }

    public List<DanhMucDichVu> findDichVu(String tuKhoa, LoaiDichVu loaiDichVu) {
        yeuCauQuyen("DANH_MUC",vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM);
        return repository.findDichVu(tuKhoa, loaiDichVu);
    }
}
