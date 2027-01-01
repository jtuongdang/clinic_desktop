import React, { useEffect, useState } from 'react';
import { setPrintFacility } from './lib/printExport';
import { authApi, getStoredToken, setStoredToken } from './lib/api';
import type { HisSession } from './types/auth';
import { LoginPage } from './pages/LoginPage';
import { HomeScreen } from './pages/HomeScreen';
import { SwingShell, type ModuleKey } from './components/SwingShell';
import { ReceptionScreen } from './modules/ReceptionScreen';
import { ExaminationScreen } from './modules/ExaminationScreen';
import { BillingScreen } from './modules/BillingScreen';
import { PharmacyScreen } from './modules/PharmacyScreen';
import { SpecimenScreen } from './modules/SpecimenScreen';
import { LabScreen } from './modules/LabScreen';
import { ImagingScreen } from './modules/ImagingScreen';
import { HrScreen } from './modules/HrScreen';
import { ReportsScreen } from './modules/ReportsScreen';
import { SystemScreen } from './modules/SystemScreen';

export const App: React.FC = () => {
  const [session, setSession] = useState<HisSession | null>(null);
  const [allowedModules, setAllowedModules] = useState<string[]>([]);
  const [activeModule, setActiveModule] = useState<ModuleKey>('TRANG_CHU');
  const [openTabs, setOpenTabs] = useState<ModuleKey[]>(['TRANG_CHU']);
  const [booting, setBooting] = useState(true);
  setPrintFacility(session?.facilityName || '');

  useEffect(() => {
    const token = getStoredToken();
    if (!token) { setBooting(false); return; }
    authApi
      .me()
      .then((res) => { setSession(res.session); setAllowedModules(res.allowedModules); })
      .catch(() => setStoredToken(null))
      .finally(() => setBooting(false));
  }, []);

  const openModule = (key: ModuleKey) => {
    setActiveModule(key);
    setOpenTabs((prev) => (prev.includes(key) ? prev : [...prev, key]));
  };

  const closeTab = (key: ModuleKey) => {
    if (key === 'TRANG_CHU') return;
    setOpenTabs((prev) => {
      const next = prev.filter((k) => k !== key);
      if (activeModule === key) setActiveModule(next[next.length - 1] || 'TRANG_CHU');
      return next;
    });
  };

  const handleLogout = async () => {
    await authApi.logout();
    setStoredToken(null);
    setSession(null);
    setAllowedModules([]);
    setActiveModule('TRANG_CHU');
    setOpenTabs(['TRANG_CHU']);
  };

  if (booting) {
    return (
      <div className="sw-login-screen">
        <div className="sw-login-box" style={{ padding: 24, textAlign: 'center', fontWeight: 600 }}>
          Đang khôi phục phiên làm việc JTuongTech HIS...
        </div>
      </div>
    );
  }

  if (!session) {
    return (
      <LoginPage
        onAuthenticated={(s, mods) => {
          setSession(s);
          setAllowedModules(mods);
          setActiveModule('TRANG_CHU');
          setOpenTabs(['TRANG_CHU']);
        }}
      />
    );
  }

  return (
    <SwingShell
      session={session}
      allowedModules={allowedModules}
      activeModule={activeModule}
      openTabs={openTabs}
      onSelect={openModule}
      onCloseTab={closeTab}
      onLogout={handleLogout}
    >
      {activeModule === 'TRANG_CHU' && <HomeScreen session={session} allowedModules={allowedModules} onOpen={openModule} />}
      {activeModule === 'TIEP_DON' && <ReceptionScreen facilityName={session.facilityName} />}
      {activeModule === 'KHAM_BENH' && <ExaminationScreen session={session} />}
      {activeModule === 'VIEN_PHI' && <BillingScreen session={session} />}
      {activeModule === 'NHA_THUOC' && <PharmacyScreen />}
      {activeModule === 'LAY_MAU' && <SpecimenScreen />}
      {activeModule === 'XET_NGHIEM' && <LabScreen session={session} />}
      {activeModule === 'CDHA' && <ImagingScreen session={session} />}
      {activeModule === 'NHAN_SU' && <HrScreen session={session} />}
      {activeModule === 'BAO_CAO' && <ReportsScreen roleCode={session.roleCode} />}
      {activeModule === 'HE_THONG' && <SystemScreen />}
    </SwingShell>
  );
};
