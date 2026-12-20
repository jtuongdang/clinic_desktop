package vn.clinicmanagement.domain.repositories;

import vn.clinicmanagement.domain.common.BaseEntity;
import vn.clinicmanagement.domain.common.IAggregateRoot;

import java.util.List;
import java.util.Optional;

public interface IRepository<T extends BaseEntity<Integer> & IAggregateRoot> {
    Optional<T> findTheoId(int id);
    List<T> getTatCa();
    PhanTrangKetQua<T> getTheoTrang(int pageIndex, int pageSize, ITieuChiLoc<T> specification);
    List<T> findTheoTieuChi(ITieuChiLoc<T> specification);
    boolean tonTaiTheoTieuChi(ITieuChiLoc<T> specification);
    int demTheoTieuChi(ITieuChiLoc<T> specification);
    void them(T entity);
    void capNhat(T entity);
    void xoa(T entity);
}
