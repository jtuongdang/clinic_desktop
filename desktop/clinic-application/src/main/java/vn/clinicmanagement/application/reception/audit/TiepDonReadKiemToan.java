package vn.clinicmanagement.application.reception.audit;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenQuyetDinh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenYeuCau;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

import java.time.Instant;
import vn.clinicmanagement.application.authorization.KiemTraQuyen;

/** Dùng chung cơ chế mặc định từ chối, kiểm tra tác nhân cho từng thao tác và ghi kiểm toán độc lập khi đọc. */
public final class TiepDonReadKiemToan {
    private TiepDonReadKiemToan() {}

    public static PhanQuyenQuyetDinh evaluate(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor,
                                          PhanQuyenDichVu authorization, String module) {
        if (authorization == null || !sameActor(context, actor)) {
            return PhanQuyenQuyetDinh.deny(PhanQuyenQuyetDinh.ReasonCode.INVALID_CONTEXT);
        }
        return authorization.evaluate(new PhanQuyenYeuCau(context, module, HanhDongQuyen.XEM,
                context.idCoSo(), context.idKhoa()));
    }

    public static boolean toanCoSo(PhanQuyenNguCanh context, PhanQuyenDichVu authorization) {
        return context != null && authorization != null && (authorization.getPhamViDuLieu(context, "TIEP_DON", HanhDongQuyen.TAO)
                .filter(vn.clinicmanagement.domain.common.enums.PhamViDuLieu.CO_SO::equals).isPresent()
                || authorization.getPhamViDuLieu(context, "TIEP_DON", HanhDongQuyen.XEM)
                .filter(vn.clinicmanagement.domain.common.enums.PhamViDuLieu.CO_SO::equals).isPresent()
                || authorization.evaluate(new PhanQuyenYeuCau(
                context, "TIEP_DON", HanhDongQuyen.TIEP_DON_TOAN_CO_SO,
                context.idCoSo(), context.idKhoa())).duocPhep());
    }

    public static boolean sameActor(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        return KiemTraQuyen.isSameActor(context, actor);
    }

    public static void success(IKiemToanWriteRepository audit, KiemToanTacNhanNguCanh actor, KiemToanHanhDongMa action) {
        audit.recordDocLap(entry(actor, action, KiemToanKetQua.SUCCESS, null));
    }

    public static void denied(IKiemToanWriteRepository audit, KiemToanTacNhanNguCanh actor, PhanQuyenQuyetDinh decision) {
        if (audit == null || actor == null) return;
        KiemToanLyDoMa lyDo = decision != null && (decision.maLyDo() == PhanQuyenQuyetDinh.ReasonCode.SCOPE_INVALID
                || decision.maLyDo() == PhanQuyenQuyetDinh.ReasonCode.TARGET_MISMATCH)
                ? KiemToanLyDoMa.SCOPE_MISMATCH : KiemToanLyDoMa.AUTH_FORBIDDEN;
        try {
            audit.recordDocLap(entry(actor, KiemToanHanhDongMa.AUTH_ACCESS_DENIED, KiemToanKetQua.DENIED, lyDo));
        } catch (RuntimeException ignored) {
            // Khi kho kiểm toán độc lập không khả dụng, yêu cầu bị từ chối an toàn.
        }
    }

    private static HeThongKiemToanNhapLieu entry(KiemToanTacNhanNguCanh actor, KiemToanHanhDongMa action,
                                          KiemToanKetQua outcome, KiemToanLyDoMa reason) {
        return new HeThongKiemToanNhapLieu(actor.idNhanVien(), actor.idVaiTro(), actor.maVaiTro(), actor.idCoSo(),
                actor.idKhoa(), action, null, null, outcome, reason, Instant.now(),
                actor.idMayTram(), actor.maTuongQuan());
    }
}
