package vn.clinicmanagement.desktop.modules.paraclinical;

import vn.clinicmanagement.infrastructure.persistence.service.XetNghiemRepository;

import java.awt.GraphicsEnvironment;

final class XetNghiemDuLieuNguon {
    private XetNghiemDuLieuNguon() {}

    static XetNghiemRepository repository() {
        return new XetNghiemRepository(
                !GraphicsEnvironment.isHeadless() && System.getProperty("surefire.test.class.path") == null);
    }
}
