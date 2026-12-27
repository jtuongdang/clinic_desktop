package vn.clinicmanagement.application.examination.interfaces;

import java.sql.SQLException;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;

public interface IMoLaiBenhAnRepository {
    KetQuaMoLai reopenBenhAn(int maLuotKham, PhanQuyenNguCanh nguCanhPhanQuyen, CheDo cheDo) throws SQLException;

    public enum CheDo { HUY_XU_TRI, XU_TRI_LAI, MO_TAM }

    public enum KetQuaMoLai { DA_MO, KHONG_HOP_LE, KHONG_CAP_NHAT, DA_TIEP_NHAN_DIEU_TRI }
}
