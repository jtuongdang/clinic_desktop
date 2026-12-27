import React, { useCallback, useEffect, useState } from 'react';
import { History, RefreshCw, Save, Search, Settings, Shield, Users } from 'lucide-react';
import { apiRequest } from '../lib/api';
import { SwingPager } from '../components/SwingPager';

type SysTab = 'EMP' | 'ROLES' | 'AUDIT' | 'SETTINGS';

export const SystemScreen: React.FC = () => {
  const [tab, setTab] = useState<SysTab>('EMP');
  const [kw, setKw] = useState('');
  const [page, setPage] = useState(1);
  const [size, setSize] = useState(50);
  const [total, setTotal] = useState(0);
  const [emps, setEmps] = useState<{ id: number; maNV: string; hoTen: string; username: string; chucVu: string; sdt: string; hoatDong: boolean }[]>([]);
  const [roles, setRoles] = useState<{ id: number; tenVaiTro: string; moTa: string }[]>([]);
  const [roleId, setRoleId] = useState(0);
  const [perms, setPerms] = useState<{ id: number; phanHe: string; hanhDong: string; phamViDuLieu: string; duocPhep: boolean }[]>([]);
  const [audits, setAudits] = useState<{ id: number; thoiGian: string; actor: string; hanhDong: string; loaiDoiTuong: string; maDoiTuong: string; ketQua: string }[]>([]);
  const [settings, setSettings] = useState<{ id: number; maThamSo: string; tenThamSo: string; giaTri: string; moTa: string }[]>([]);
  const [draft, setDraft] = useState<Record<string, string>>({});
  const [notice, setNotice] = useState<{ type: 'ok' | 'err'; text: string } | null>(null);

  const load = useCallback(() => {
    if (tab === 'EMP') {
      apiRequest<{ items: typeof emps; total: number }>(`/api/his/system/employees?keyword=${encodeURIComponent(kw)}&page=${page}&pageSize=${size}`)
        .then((r) => { setEmps(r.items || []); setTotal(r.total || 0); }).catch(() => {});
    } else if (tab === 'ROLES') {
      apiRequest<typeof roles>('/api/his/system/roles').then((r) => { setRoles(r); if (r[0] && roleId === 0) setRoleId(r[0].id); }).catch(() => {});
    } else if (tab === 'AUDIT') {
      apiRequest<{ items: typeof audits; total: number }>(`/api/his/system/audit?keyword=${encodeURIComponent(kw)}&page=${page}&pageSize=${size}`)
        .then((r) => { setAudits(r.items || []); setTotal(r.total || 0); }).catch(() => {});
    } else {
      apiRequest<typeof settings>('/api/his/system/settings').then((r) => {
        setSettings(r);
        const m: Record<string, string> = {};
        r.forEach((s) => { m[s.maThamSo] = s.giaTri; });
        setDraft(m);
      }).catch(() => {});
    }
  }, [tab, kw, page, size, roleId]);

  useEffect(() => { load(); }, [load]);
  useEffect(() => {
    if (tab === 'ROLES' && roleId > 0) {
      apiRequest<typeof perms>(`/api/his/system/roles/${roleId}/permissions`).then(setPerms).catch(() => {});
    }
  }, [tab, roleId]);

  const saveSetting = async (key: string) => {
    try {
      await apiRequest(`/api/his/system/settings/${encodeURIComponent(key)}`, { method: 'PUT', body: JSON.stringify({ value: draft[key] ?? '' }) });
      setNotice({ type: 'ok', text: `Đã lưu tham số ${key}.` });
    } catch (e) { setNotice({ type: 'err', text: (e as Error).message }); }
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', flex: 1, minHeight: 0, overflow: 'hidden' }}>
      <div className="sw-ribbon">
        <button type="button" className="sw-ribbon-btn" onClick={() => { setTab('EMP'); setPage(1); }}><Users size={20} color="#2563eb" /><span>Nhân Sự</span></button>
        <button type="button" className="sw-ribbon-btn" onClick={() => setTab('ROLES')}><Shield size={20} color="#15803d" /><span>Phân Quyền</span></button>
        <button type="button" className="sw-ribbon-btn" onClick={() => { setTab('AUDIT'); setPage(1); }}><History size={20} color="#d97706" /><span>Nhật Ký</span></button>
        <button type="button" className="sw-ribbon-btn" onClick={() => setTab('SETTINGS')}><Settings size={20} color="#475569" /><span>Tham Số</span></button>
        <div className="sw-ribbon-sep" />
        <button type="button" className="sw-ribbon-btn" onClick={load}><RefreshCw size={20} color="#0284c7" /><span>Làm Mới</span></button>
      </div>

      {notice && <div className={`sw-notice ${notice.type}`}>{notice.text}</div>}

      {(tab === 'EMP' || tab === 'AUDIT') && (
        <div className="sw-search-bar"><input placeholder="Tìm kiếm..." value={kw} onChange={(e) => { setKw(e.target.value); setPage(1); }} /><Search size={14} color="#2563eb" /></div>
      )}

      {tab === 'EMP' && (
        <>
          <div className="sw-table-wrap">
            <table className="sw-table">
              <thead><tr><th>Mã NV</th><th>Họ Tên</th><th>Tài Khoản</th><th>Chức Vụ</th><th>SĐT</th><th>Trạng Thái</th></tr></thead>
              <tbody>{emps.map((e) => (<tr key={e.id}><td>{e.maNV}</td><td><strong>{e.hoTen}</strong></td><td>{e.username}</td><td>{e.chucVu}</td><td>{e.sdt}</td><td style={{ color: e.hoatDong ? '#15803d' : '#b91c1c', fontWeight: 600 }}>{e.hoatDong ? 'Hoạt động' : 'Đã khóa'}</td></tr>))}</tbody>
            </table>
          </div>
          <SwingPager page={page} pageSize={size} total={total} onChange={(p, s) => { setPage(p); setSize(s); }} />
        </>
      )}

      {tab === 'ROLES' && (
        <div className="sw-split">
          <div className="sw-left-pane" style={{ width: 260 }}>
            <div className="sw-left-header-bar">Vai Trò ({roles.length})</div>
            {roles.map((r) => (
              <div key={r.id} className={`sw-tree-node ${roleId === r.id ? 'active' : ''}`} onClick={() => setRoleId(r.id)}>
                {r.tenVaiTro}
              </div>
            ))}
          </div>
          <div className="sw-table-wrap">
            <table className="sw-table">
              <thead><tr><th>Phân Hệ</th><th>Hành Động</th><th>Phạm Vi Dữ Liệu</th><th>Trạng Thái</th></tr></thead>
              <tbody>{perms.map((p) => (<tr key={p.id}><td><strong>{p.phanHe}</strong></td><td>{p.hanhDong}</td><td>{p.phamViDuLieu}</td><td style={{ color: p.duocPhep ? '#15803d' : '#b91c1c', fontWeight: 600 }}>{p.duocPhep ? 'Cho phép' : 'Từ chối'}</td></tr>))}</tbody>
            </table>
          </div>
        </div>
      )}

      {tab === 'AUDIT' && (
        <>
          <div className="sw-table-wrap">
            <table className="sw-table">
              <thead><tr><th>Thời Gian</th><th>Người Thực Hiện</th><th>Hành Động</th><th>Đối Tượng</th><th>Kết Quả</th></tr></thead>
              <tbody>{audits.map((a) => (<tr key={a.id}><td>{a.thoiGian.replace('T', ' ').slice(0, 19)}</td><td><strong>{a.actor}</strong></td><td>{a.hanhDong}</td><td>{a.loaiDoiTuong} #{a.maDoiTuong}</td><td style={{ color: a.ketQua === 'SUCCESS' ? '#15803d' : '#b91c1c' }}>{a.ketQua}</td></tr>))}</tbody>
            </table>
          </div>
          <SwingPager page={page} pageSize={size} total={total} onChange={(p, s) => { setPage(p); setSize(s); }} />
        </>
      )}

      {tab === 'SETTINGS' && (
        <div className="sw-table-wrap">
          <table className="sw-table">
            <thead><tr><th>Mã Tham Số</th><th>Tên Tham Số</th><th style={{ width: 280 }}>Giá Trị</th><th>Mô Tả</th><th style={{ width: 70 }}></th></tr></thead>
            <tbody>
              {settings.map((s) => (
                <tr key={s.id}>
                  <td><code>{s.maThamSo}</code></td><td><strong>{s.tenThamSo}</strong></td>
                  <td><input className="sw-input" style={{ width: '100%' }} value={draft[s.maThamSo] ?? ''} onChange={(e) => setDraft((p) => ({ ...p, [s.maThamSo]: e.target.value }))} /></td>
                  <td>{s.moTa}</td>
                  <td><button type="button" className="sw-btn sw-btn-blue" onClick={() => saveSetting(s.maThamSo)}><Save size={11} /> Lưu</button></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
};
