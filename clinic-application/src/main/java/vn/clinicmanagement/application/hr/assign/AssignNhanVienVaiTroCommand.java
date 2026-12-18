package vn.clinicmanagement.application.hr.assign;

import vn.clinicmanagement.application.common.Command;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public record AssignNhanVienVaiTroCommand(int idTacNhan, int idNhanVien, List<Integer> dsIdVaiTro)
        implements Command<AssignNhanVienVaiTroBienNhan> {
    public AssignNhanVienVaiTroCommand {
        dsIdVaiTro = dsIdVaiTro == null ? List.of()
                : Collections.unmodifiableList(new ArrayList<>(dsIdVaiTro));
    }
}
