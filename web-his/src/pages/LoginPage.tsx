import React, { useState } from 'react';
import { authApi, setStoredToken } from '../lib/api';
import type { HisSession, RoleOption, WorkScopeOption } from '../types/auth';

interface Props {
  onAuthenticated: (session: HisSession, allowedModules: string[]) => void;
}

export const LoginPage: React.FC<Props> = ({ onAuthenticated }) => {
  const [username, setUsername] = useState('tiennv');
  const [password, setPassword] = useState('Password123!');
  const [remember, setRemember] = useState(true);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  // Step 2: scope selection
  const [preAuthToken, setPreAuthToken] = useState<string | null>(null);
  const [fullName, setFullName] = useState('');
  const [roles, setRoles] = useState<RoleOption[]>([]);
  const [scopes, setScopes] = useState<WorkScopeOption[]>([]);
  const [roleId, setRoleId] = useState<number>(0);
  const [scopeIdx, setScopeIdx] = useState<number>(0);

  const handleLogin = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const res = await authApi.login(username.trim(), password);
      if (res.step === 'AUTHENTICATED') {
        setStoredToken(res.token);
        onAuthenticated(res.session, res.allowedModules);
      } else {
        const autoRoleId = res.roles[0]?.id ?? 0;
        const uniqueFacilities: WorkScopeOption[] = [];
        const seen = new Set<number>();
        for (const s of res.workScopes) {
          const fid = s.idCoSo ?? s.maCoSo ?? 0;
          if (!seen.has(fid)) {
            seen.add(fid);
            uniqueFacilities.push(s);
          }
        }
        // Nếu chỉ có 1 cơ sở duy nhất thì tự vào luôn, không cần hỏi
        if (uniqueFacilities.length === 1) {
          const only = uniqueFacilities[0];
          const done = await authApi.selectScope(
            res.preAuthToken,
            autoRoleId,
            only.idCoSo ?? only.maCoSo ?? 0,
            only.idKhoa ?? only.maKhoa ?? 0,
          );
          setStoredToken(done.token);
          onAuthenticated(done.session, done.allowedModules);
          return;
        }
        setPreAuthToken(res.preAuthToken);
        setFullName(res.user.fullName);
        setRoles(res.roles);
        setScopes(uniqueFacilities);
        setRoleId(autoRoleId);
        setScopeIdx(0);
      }
    } catch (err) {
      setError((err as Error).message || 'Đăng nhập thất bại.');
    } finally {
      setLoading(false);
    }
  };

  const handleSelectScope = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!preAuthToken) return;
    const sc = scopes[scopeIdx];
    if (!sc) return;
    setError('');
    setLoading(true);
    try {
      const autoRoleId = roleId || roles[0]?.id || 0;
      const facilityId = sc.idCoSo ?? sc.maCoSo ?? 0;
      const departmentId = sc.idKhoa ?? sc.maKhoa ?? 0;
      const res = await authApi.selectScope(preAuthToken, autoRoleId, facilityId, departmentId);
      setStoredToken(res.token);
      onAuthenticated(res.session, res.allowedModules);
    } catch (err) {
      setError((err as Error).message || 'Không thể chọn cơ sở làm việc.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="sw-login-screen">
      <div className="sw-login-box">
        <div
          style={{
            background: 'linear-gradient(135deg, #0f3d7a 0%, #1d6ec2 100%)',
            color: '#fff',
            padding: '16px 20px',
            display: 'flex',
            alignItems: 'center',
            gap: 12,
          }}
        >
          <img
            src="/images/jtuongtech_login_logo.png"
            alt="JTuongTech Logo"
            style={{ width: 46, height: 46, objectFit: 'contain', background: '#fff', borderRadius: 6, padding: 3 }}
          />
          <div>
            <div style={{ fontWeight: 700, fontSize: 15, letterSpacing: 0.3 }}>JTUONGTECH HIS 2026</div>
            <div style={{ fontSize: 11.5, opacity: 0.9 }}>Hệ Thống Quản Lý Phòng Khám Đa Khoa</div>
          </div>
        </div>

        <div style={{ padding: '18px 20px 20px' }}>
          {error && (
            <div className="sw-notice err" style={{ marginBottom: 12, border: '1px solid #fca5a5', borderRadius: 3 }}>
              {error}
            </div>
          )}

          {!preAuthToken ? (
            <form onSubmit={handleLogin} style={{ display: 'flex', flexDirection: 'column', gap: 11 }}>
              <div>
                <div style={{ fontWeight: 600, marginBottom: 4 }}>Tên đăng nhập:</div>
                <input
                  className="sw-input"
                  style={{ width: '100%', height: 32 }}
                  value={username}
                  onChange={(e) => setUsername(e.target.value)}
                  autoFocus
                />
              </div>
              <div>
                <div style={{ fontWeight: 600, marginBottom: 4 }}>Mật khẩu:</div>
                <input
                  type="password"
                  className="sw-input"
                  style={{ width: '100%', height: 32 }}
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                />
              </div>
              <label style={{ display: 'flex', alignItems: 'center', gap: 6, fontSize: 12, color: '#374151' }}>
                <input type="checkbox" checked={remember} onChange={(e) => setRemember(e.target.checked)} />
                Ghi nhớ tài khoản trên máy này
              </label>
              <button
                type="submit"
                className="sw-btn sw-btn-primary"
                style={{ height: 34, fontSize: 13, marginTop: 4 }}
                disabled={loading}
              >
                {loading ? 'Đang xác thực...' : 'Đăng Nhập Hệ Thống'}
              </button>
            </form>
          ) : (
            <form onSubmit={handleSelectScope} style={{ display: 'flex', flexDirection: 'column', gap: 11 }}>
              <div style={{ fontWeight: 600, color: '#1e3a8a' }}>Xin chào {fullName} — Chọn cơ sở làm việc:</div>
              <div>
                <div style={{ fontWeight: 600, marginBottom: 4 }}>Cơ sở làm việc:</div>
                <select className="sw-select" style={{ width: '100%', height: 32 }} value={scopeIdx} onChange={(e) => setScopeIdx(Number(e.target.value))}>
                  {scopes.map((s, idx) => (
                    <option key={s.idCoSo ?? s.maCoSo ?? idx} value={idx}>
                      {s.tenCoSo}
                    </option>
                  ))}
                </select>
              </div>
              <div style={{ display: 'flex', gap: 8, marginTop: 4 }}>
                <button type="button" className="sw-btn" style={{ height: 32 }} onClick={() => setPreAuthToken(null)}>
                  Quay lại
                </button>
                <button type="submit" className="sw-btn sw-btn-primary" style={{ flex: 1, height: 32 }} disabled={loading}>
                  {loading ? 'Đang vào hệ thống...' : 'Vào Phiên Làm Việc'}
                </button>
              </div>
            </form>
          )}
        </div>
      </div>
    </div>
  );
};
