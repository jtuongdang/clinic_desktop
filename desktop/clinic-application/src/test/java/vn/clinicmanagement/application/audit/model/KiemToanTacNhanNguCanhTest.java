package vn.clinicmanagement.application.audit.model;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.reception.register.RegisterBenhNhanCommand;
import vn.clinicmanagement.domain.common.enums.DoiTuongKham;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class KiemToanTacNhanNguCanhTest {
    private static final UUID MA_LIEN_KET =
            UUID.fromString("123e4567-e89b-12d3-a456-426614174000");

    @Test
    void acceptsOnlyTypedNormalizedActorAndScopeMetadata() {
        KiemToanTacNhanNguCanh nguCanh = new KiemToanTacNhanNguCanh(
                7, 31, "RECEPTION", 11, 21, "station-01", MA_LIEN_KET);

        assertEquals(7, nguCanh.idNhanVien());
        assertEquals(31, nguCanh.idVaiTro());
        assertEquals("RECEPTION", nguCanh.maVaiTro());
        assertEquals(11, nguCanh.idCoSo());
        assertEquals(21, nguCanh.idKhoa());
        assertEquals("station-01", nguCanh.idMayTram());
        assertEquals(MA_LIEN_KET, nguCanh.maTuongQuan());
    }

    @Test
    void permitsAnAbsentOrBlankOptionalWorkstation() {
        assertNull(new KiemToanTacNhanNguCanh(7, 31, "RECEPTION", 11, 21, null, MA_LIEN_KET).idMayTram());
        assertNull(new KiemToanTacNhanNguCanh(7, 31, "RECEPTION", 11, 21, " ", MA_LIEN_KET).idMayTram());
    }

    @Test
    void rejectsInvalidIdentifiersRoleCodeWorkstationAndCorrelation() {
        assertThrows(IllegalArgumentException.class,
                () -> new KiemToanTacNhanNguCanh(0, 31, "RECEPTION", 11, 21, null, MA_LIEN_KET));
        assertThrows(IllegalArgumentException.class,
                () -> new KiemToanTacNhanNguCanh(7, 0, "RECEPTION", 11, 21, null, MA_LIEN_KET));
        assertThrows(IllegalArgumentException.class,
                () -> new KiemToanTacNhanNguCanh(7, 31, "Reception", 11, 21, null, MA_LIEN_KET));
        assertThrows(IllegalArgumentException.class,
                () -> new KiemToanTacNhanNguCanh(7, 31, "RECEPTION", 0, 21, null, MA_LIEN_KET));
        assertThrows(IllegalArgumentException.class,
                () -> new KiemToanTacNhanNguCanh(7, 31, "RECEPTION", 11, 0, null, MA_LIEN_KET));
        assertThrows(IllegalArgumentException.class,
                () -> new KiemToanTacNhanNguCanh(7, 31, "RECEPTION", 11, 21, "station 01", MA_LIEN_KET));
        assertThrows(IllegalArgumentException.class,
                () -> new KiemToanTacNhanNguCanh(7, 31, "RECEPTION", 11, 21, null, null));
    }

    @Test
    void registrationCommandRequiresItsCreatorToMatchTheAuthorizedActor() {
        PhanQuyenNguCanh nguCanh = new PhanQuyenNguCanh(7, 31, "RECEPTION", 11, 21, MA_LIEN_KET);

        assertThrows(IllegalArgumentException.class, () -> new RegisterBenhNhanCommand(
                null, null, 3, "synthetic", "synthetic", DoiTuongKham.THU_PHI, false, 9, nguCanh,
                new KiemToanTacNhanNguCanh(7, 31, "RECEPTION", 11, 21, null, MA_LIEN_KET)));
    }
}
