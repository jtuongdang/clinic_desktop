package vn.clinicmanagement.domain.common;

import vn.clinicmanagement.domain.common.events.ISuKienMienNghiepVu;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Enterprise BaseEntity hỗ trợ Generic Id, Audit Trail, Soft Delete,
 * Optimistic Concurrency Locking (version) và Domain Event Hub.
 */
public abstract class BaseEntity<TId> {
    private TId id;
    private Long phienBanThanhVien = 0L;

    private LocalDateTime thoiDiemTao;
    private Integer nguoiTao;
    private LocalDateTime thoiDiemCapNhat;
    private Integer nguoiCapNhat;

    private boolean daXoaThanhVien;
    private LocalDateTime thoiDiemXoa;
    private Integer nguoiXoa;

    private transient List<ISuKienMienNghiepVu> nghiepVuCacSuKien = new ArrayList<>();

    protected BaseEntity() {
        this.thoiDiemTao = LocalDateTime.now();
        this.daXoaThanhVien = false;
        this.phienBanThanhVien = 0L;
    }

    public TId getId() { return id; }
    public void setId(TId id) { this.id = id; }

    public Long getVersion() { return phienBanThanhVien; }
    public void setVersion(Long version) { this.phienBanThanhVien = version; }

    public LocalDateTime getCreatedAt() { return thoiDiemTao; }
    public void setCreatedAt(LocalDateTime createdAt) { this.thoiDiemTao = createdAt; }

    public Integer getCreatedBy() { return nguoiTao; }
    public void setCreatedBy(Integer createdBy) {
        if (createdBy != null && createdBy <= 0) {
            throw new IllegalArgumentException("Người tạo bản ghi phải là người dùng hợp lệ.");
        }
        this.nguoiTao = createdBy;
    }

    public LocalDateTime getUpdatedAt() { return thoiDiemCapNhat; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.thoiDiemCapNhat = updatedAt; }

    public Integer getUpdatedBy() { return nguoiCapNhat; }
    public void setUpdatedBy(Integer updatedBy) {
        validateNullableActor(updatedBy, "Người cập nhật bản ghi phải là người dùng hợp lệ.");
        this.nguoiCapNhat = updatedBy;
    }

    public boolean isDeleted() { return daXoaThanhVien; }
    public void setDeleted(boolean deleted) { daXoaThanhVien = deleted; }

    public LocalDateTime getDeletedAt() { return thoiDiemXoa; }
    public void setDeletedAt(LocalDateTime deletedAt) { this.thoiDiemXoa = deletedAt; }

    public Integer getDeletedBy() { return nguoiXoa; }
    public void setDeletedBy(Integer deletedBy) {
        validateNullableActor(deletedBy, "Người xóa bản ghi phải là người dùng hợp lệ.");
        this.nguoiXoa = deletedBy;
    }

    public void markAsUpdated(int updatedBy) {
        validateActor(updatedBy, "Người cập nhật bản ghi phải là người dùng hợp lệ.");
        this.thoiDiemCapNhat = LocalDateTime.now();
        this.nguoiCapNhat = updatedBy;
    }

    public void softDelete(int deletedBy) {
        validateActor(deletedBy, "Người xóa bản ghi phải là người dùng hợp lệ.");
        if (this.daXoaThanhVien) return;
        this.daXoaThanhVien = true;
        this.thoiDiemXoa = LocalDateTime.now();
        this.nguoiXoa = deletedBy;
    }

    public void restore() {
        if (!this.daXoaThanhVien) return;
        this.daXoaThanhVien = false;
        this.thoiDiemXoa = null;
        this.nguoiXoa = null;
    }

    private static void validateNullableActor(Integer actorId, String message) {
        if (actorId != null) validateActor(actorId, message);
    }

    private static void validateActor(int actorId, String message) {
        if (actorId <= 0) throw new IllegalArgumentException(message);
    }

    public void registerDomainEvent(ISuKienMienNghiepVu event) {
        Objects.requireNonNull(event, "event must not be null");
        if (this.nghiepVuCacSuKien == null) this.nghiepVuCacSuKien = new ArrayList<>();
        this.nghiepVuCacSuKien.add(event);
    }

    public List<ISuKienMienNghiepVu> getDomainEvents() {
        if (this.nghiepVuCacSuKien == null) return Collections.emptyList();
        return Collections.unmodifiableList(new ArrayList<>(this.nghiepVuCacSuKien));
    }

    public List<ISuKienMienNghiepVu> pullDomainEvents() {
        if (this.nghiepVuCacSuKien == null || this.nghiepVuCacSuKien.isEmpty()) {
            return Collections.emptyList();
        }
        List<ISuKienMienNghiepVu> cacSuKien = new ArrayList<>(this.nghiepVuCacSuKien);
        this.nghiepVuCacSuKien.clear();
        return Collections.unmodifiableList(cacSuKien);
    }

    public void clearDomainEvents() {
        if (this.nghiepVuCacSuKien != null) this.nghiepVuCacSuKien.clear();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        BaseEntity<?> doiTuongSoSanh = (BaseEntity<?>) o;
        return id != null && Objects.equals(id, doiTuongSoSanh.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
