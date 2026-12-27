package vn.clinicmanagement.application.reception.handler;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import vn.clinicmanagement.application.reception.interfaces.ITiepDonBangTheoDoiRepository;
import vn.clinicmanagement.application.reception.interfaces.ITiepDonBangTheoDoiRepository.Luot;
import vn.clinicmanagement.application.reception.interfaces.ITiepDonBangTheoDoiRepository.RoomQueueInfo;

public final class TiepDonBangTheoDoiHandler {
    private final ITiepDonBangTheoDoiRepository duLieu;

    public TiepDonBangTheoDoiHandler(ITiepDonBangTheoDoiRepository duLieu) {
        this.duLieu = Objects.requireNonNull(duLieu, "duLieu");
    }

    // Lay bang theo doi tiep don
    public List<RoomQueueInfo> getBangTheoDoiTiepDon(int maCoSo) throws SQLException {
        return duLieu.getBangTheoDoiTiepDon(maCoSo);
    }

    // Lay luot kham theo khoang thoi gian
    public List<Luot> getLuotKhamTheoKhoangThoiGian(int maCoSo,
             LocalDateTime tuThoiDiem,
             LocalDateTime denThoiDiem,
             String trangThaiLoc) throws SQLException {
        return duLieu.getLuotKhamTheoKhoangThoiGian(maCoSo, tuThoiDiem, denThoiDiem, trangThaiLoc);
    }

}
