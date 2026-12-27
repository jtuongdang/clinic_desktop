package vn.clinicmanagement.infrastructure.persistence.dicu;

import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertFalse;

class CoSoDuLieuResetCongCuTest {

    @Test
    void resetTransactionalDataFailsGracefullyWhenConnectionThrows() {
        boolean ketQua = CoSoDuLieuResetCongCu.resetTransactionalData(() -> {
            throw new SQLException("Synthetic connection failure for testing");
        });
        assertFalse(ketQua, "Reset tool should fail gracefully when connection is unavailable");
    }
}
