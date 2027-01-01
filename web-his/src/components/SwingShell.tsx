import React, { useEffect, useState } from 'react';
import {
  BarChart3,
  Bell,
  ClipboardList,
  FlaskConical,
  HelpCircle,
  Home,
  LogOut,
  Pill,
  ScanLine,
  Settings,
  Stethoscope,
  TestTube,
  UserPlus,
  Users,
} from 'lucide-react';
import type { HisSession } from '../types/auth';

export type ModuleKey =
  | 'TRANG_CHU'
  | 'TIEP_DON'
  | 'KHAM_BENH'
  | 'VIEN_PHI'
  | 'NHA_THUOC'
  | 'LAY_MAU'
  | 'XET_NGHIEM'
  | 'CDHA'
  | 'NHAN_SU'
  | 'BAO_CAO'
  | 'HE_THONG';

export interface SwingNavItem {
  key: ModuleKey;
  label: string;
  tabLabel: string;
  requiredGrant: string;
  color: string;
  icon: React.ReactNode;
}

export const SWING_NAV_ITEMS: SwingNavItem[] = [
  { key: 'TRANG_CHU', label: 'Trang Chủ', tabLabel: 'Chào Mừng', requiredGrant: 'TRANG_CHU', color: '#d97706', icon: <Home size={14} /> },
  { key: 'TIEP_DON', label: 'Đón Tiếp', tabLabel: 'Đăng Ký Khám Bệnh', requiredGrant: 'TIEP_DON', color: '#2563eb', icon: <UserPlus size={14} /> },
  { key: 'KHAM_BENH', label: 'Khám Bệnh', tabLabel: 'Khám Bệnh', requiredGrant: 'BENH_AN_DIEN_TU', color: '#0d9488', icon: <Stethoscope size={14} /> },
  { key: 'VIEN_PHI', label: 'Thu Ngân', tabLabel: 'Danh Sách Viện Phí', requiredGrant: 'VIEN_PHI', color: '#ca8a04', icon: <ClipboardList size={14} /> },
  { key: 'NHA_THUOC', label: 'Nhà Thuốc', tabLabel: 'Nhà Thuốc', requiredGrant: 'KHO', color: '#7c3aed', icon: <Pill size={14} /> },
  { key: 'LAY_MAU', label: 'Lấy Mẫu Bệnh Phẩm', tabLabel: 'Lấy Mẫu Bệnh Phẩm', requiredGrant: 'CAN_LAM_SANG', color: '#dc2626', icon: <TestTube size={14} /> },
  { key: 'XET_NGHIEM', label: 'Xét Nghiệm', tabLabel: 'Xét Nghiệm', requiredGrant: 'CAN_LAM_SANG', color: '#16a34a', icon: <FlaskConical size={14} /> },
  { key: 'CDHA', label: 'CĐHA & Thăm Dò', tabLabel: 'CĐHA & Thăm Dò', requiredGrant: 'CAN_LAM_SANG', color: '#1e3a8a', icon: <ScanLine size={14} /> },
  { key: 'NHAN_SU', label: 'Nhân Sự', tabLabel: 'Nhân Sự & Lịch Trực', requiredGrant: 'TRANG_CHU', color: '#0f766e', icon: <Users size={14} /> },
  { key: 'BAO_CAO', label: 'Báo Cáo', tabLabel: 'Báo Cáo', requiredGrant: 'BAO_CAO', color: '#0284c7', icon: <BarChart3 size={14} /> },
  { key: 'HE_THONG', label: 'Quản Lý Hệ Thống', tabLabel: 'Quản Lý Hệ Thống', requiredGrant: 'HE_THONG', color: '#475569', icon: <Settings size={14} /> },
];

interface Props {
  session: HisSession;
  allowedModules: string[];
  activeModule: ModuleKey;
  openTabs: ModuleKey[];
  onSelect: (key: ModuleKey) => void;
  onCloseTab: (key: ModuleKey) => void;
  onLogout: () => void;
  children: React.ReactNode;
}

export const SwingShell: React.FC<Props> = ({
  session,
  allowedModules,
  activeModule,
  openTabs,
  onSelect,
  onCloseTab,
  onLogout,
  children,
}) => {
  const [clock, setClock] = useState('');

  useEffect(() => {
    const tick = () => {
      const d = new Date();
      const wd = ['Chủ nhật', 'Thứ 2', 'Thứ 3', 'Thứ 4', 'Thứ 5', 'Thứ 6', 'Thứ 7'][d.getDay()];
      const p = (n: number) => String(n).padStart(2, '0');
      setClock(`${wd}, ${p(d.getDate())}/${p(d.getMonth() + 1)}/${d.getFullYear()} ${p(d.getHours())}:${p(d.getMinutes())}:${p(d.getSeconds())}`);
    };
    tick();
    const id = setInterval(tick, 1000);
    return () => clearInterval(id);
  }, []);

  const visible = SWING_NAV_ITEMS.filter(
    (item) => item.key === 'TRANG_CHU' || item.key === 'NHAN_SU' || allowedModules.includes(item.requiredGrant) || session.roleCode === 'ADMIN'
  );

  return (
    <div className="sw-frame">
      <div className="sw-titlebar">PHẦN MỀM QUẢN LÝ PHÒNG KHÁM JTUONGTECH - 2026</div>

      <div className="sw-top-modules" role="navigation" aria-label="Thanh phân hệ HIS">
        {visible.map((item) => (
          <button
            key={item.key}
            type="button"
            className={`sw-mod-btn ${activeModule === item.key ? 'active' : ''}`}
            onClick={() => onSelect(item.key)}
          >
            <span style={{ color: item.color, display: 'inline-flex' }}>{item.icon}</span>
            <span>{item.label}</span>
          </button>
        ))}
        <button type="button" className="sw-mod-btn logout" onClick={onLogout}>
          <LogOut size={14} />
          <span>Đăng Xuất</span>
        </button>
      </div>

      <main className="sw-body">{children}</main>

      <div className="sw-bottom-tabs" role="tablist">
        {openTabs.map((key) => {
          const item = SWING_NAV_ITEMS.find((i) => i.key === key);
          if (!item) return null;
          return (
            <div
              key={key}
              role="tab"
              aria-selected={activeModule === key}
              className={`sw-btab ${activeModule === key ? 'active' : ''}`}
              onClick={() => onSelect(key)}
            >
              <span>{item.tabLabel}</span>
              {key !== 'TRANG_CHU' && (
                <button
                  type="button"
                  className="sw-btab-x"
                  onClick={(e) => {
                    e.stopPropagation();
                    onCloseTab(key);
                  }}
                >
                  ×
                </button>
              )}
            </div>
          );
        })}
      </div>

      <footer className="sw-statusbar">
        <div className="sw-status-part">
          <span>Đã đăng ký</span>
          <span className="sw-status-sep">|</span>
          <span>[JTuongTech] - {session.fullName}</span>
        </div>
        <div style={{ fontWeight: 700, color: '#111827' }}>
          {session.facilityName.toUpperCase()}
        </div>
        <div className="sw-status-part">
          <span>Sổ thu:</span>
          <span className="sw-status-sep">|</span>
          <span>DB: clinicDb_Demo</span>
          <span className="sw-status-sep">|</span>
          <span>VN</span>
          <span className="sw-status-sep">|</span>
          <span style={{ fontVariantNumeric: 'tabular-nums' }}>{clock}</span>
          <span className="sw-status-sep">|</span>
          <span style={{ display: 'inline-flex', alignItems: 'center', gap: 3 }}>
            <Bell size={11} /> Thông báo (0)
          </span>
          <span className="sw-status-sep">|</span>
          <span style={{ display: 'inline-flex', alignItems: 'center', gap: 3 }}>
            <HelpCircle size={11} /> Trợ giúp
          </span>
        </div>
      </footer>
    </div>
  );
};
