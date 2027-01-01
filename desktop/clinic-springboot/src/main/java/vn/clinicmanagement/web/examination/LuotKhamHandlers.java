package vn.clinicmanagement.web.examination;

import vn.clinicmanagement.application.billing.payer.ChangeChiTietHoaDonDoiTuongHandler;
import vn.clinicmanagement.application.examination.cancel.CancelLuotKhamHandler;
import vn.clinicmanagement.application.examination.handler.MoLaiBenhAnHandler;
import vn.clinicmanagement.application.examination.handler.ThaoTacHangDoiKhamBenhHandler;
import vn.clinicmanagement.application.examination.lock.KhoaEMRHandler;
import vn.clinicmanagement.application.examination.start.StartKhamHandler;
import vn.clinicmanagement.application.examination.transfer.TransferLuotKhamHandler;

/** Các nghiệp vụ lượt khám dùng chung với bản desktop, đã gắn quyền của phiên web. */
public record LuotKhamHandlers(
        ThaoTacHangDoiKhamBenhHandler thaoTac,
        StartKhamHandler start,
        KhoaEMRHandler lock,
        TransferLuotKhamHandler transfer,
        CancelLuotKhamHandler cancel,
        MoLaiBenhAnHandler reopen,
        ChangeChiTietHoaDonDoiTuongHandler payer) {}
