package vn.clinicmanagement.domain.repositories;

import vn.clinicmanagement.domain.patient.BaoHiem;

import java.util.List;
import java.util.Optional;

public interface IBaoHiemRepository {
    Optional<BaoHiem> findTheoId(int id);
    Optional<BaoHiem> findBaoHiemMoiNhatTheoBenhNhan(int patientId);
    List<BaoHiem> getBaoHiemTheoBenhNhan(int patientId);
    void them(BaoHiem insurance);
    void capNhat(BaoHiem insurance);
}
