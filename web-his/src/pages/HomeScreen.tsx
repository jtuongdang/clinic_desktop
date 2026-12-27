import React from 'react';
import type { HisSession } from '../types/auth';
import { SWING_NAV_ITEMS, type ModuleKey } from '../components/SwingShell';

interface Props {
  session: HisSession;
  allowedModules: string[];
  onOpen: (key: ModuleKey) => void;
}

/** 1:1 Replica of Desktop Chào Mừng / Trang Chủ screen */
export const HomeScreen: React.FC<Props> = ({ session, allowedModules, onOpen }) => {
  const items = SWING_NAV_ITEMS.filter(
    (i) => i.key !== 'TRANG_CHU' && (allowedModules.includes(i.requiredGrant) || session.roleCode === 'ADMIN')
  );

  return (
    <div
      style={{
        flex: 1,
        background: '#eef3f9',
        display: 'flex',
        flexDirection: 'column',
        alignItems: 'center',
        justifyContent: 'center',
        padding: 20,
        overflow: 'auto',
      }}
    >
      <div
        style={{
          width: '100%',
          maxWidth: 980,
          background: '#ffffff',
          border: '1px solid #c5cad1',
          borderRadius: 4,
          overflow: 'hidden',
          boxShadow: '0 2px 10px rgba(0,0,0,0.06)',
        }}
      >
        <div
          style={{
            height: 220,
            background: `#0f3d7a url('/images/jtuongtech_home_hero.png') center/cover no-repeat`,
            position: 'relative',
            display: 'flex',
            alignItems: 'flex-end',
          }}
        >
          <div
            style={{
              width: '100%',
              background: 'linear-gradient(180deg, transparent, rgba(15, 36, 72, 0.85))',
              color: '#ffffff',
              padding: '16px 20px',
            }}
          >
            <div style={{ fontSize: 18, fontWeight: 700 }}>{session.facilityName}</div>
            <div style={{ fontSize: 12.5, opacity: 0.92 }}>
              Nhân viên: <strong>{session.fullName}</strong> · Khoa: <strong>{session.departmentName}</strong> · Vai trò:{' '}
              <strong>{session.roleName}</strong>
            </div>
          </div>
        </div>

        <div
          style={{
            padding: 16,
            display: 'grid',
            gridTemplateColumns: 'repeat(5, 1fr)',
            gap: 10,
          }}
        >
          {items.map((item) => (
            <button
              key={item.key}
              type="button"
              className="sw-btn"
              style={{
                height: 68,
                flexDirection: 'column',
                gap: 6,
                background: '#fafafa',
                borderColor: '#d1d5db',
              }}
              onClick={() => onOpen(item.key)}
            >
              <span style={{ color: item.color, transform: 'scale(1.35)' }}>{item.icon}</span>
              <span style={{ fontWeight: 600, fontSize: 12 }}>{item.label}</span>
            </button>
          ))}
        </div>
      </div>
    </div>
  );
};
