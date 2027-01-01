import type { HisSession, LoginResponse } from '../types/auth';

const TOKEN_KEY = 'his_jwt_token';

export function getStoredToken(): string | null {
  return localStorage.getItem(TOKEN_KEY);
}

export function setStoredToken(token: string | null): void {
  if (token) localStorage.setItem(TOKEN_KEY, token);
  else localStorage.removeItem(TOKEN_KEY);
}

export function withAuthToken(url: string): string {
  const token = getStoredToken();
  if (!token || !url.startsWith('/api/')) return url;
  const sep = url.includes('?') ? '&' : '?';
  return `${url}${sep}token=${encodeURIComponent(token)}`;
}

/** Lỗi nghiệp vụ từ API; `code` để màn hình phân biệt cảnh báo cần xác nhận với lỗi thật. */
export class ApiRequestError extends Error {
  constructor(message: string, readonly status: number, readonly code: string) {
    super(message);
  }
}

export async function apiRequest<T>(path: string, init: RequestInit = {}): Promise<T> {
  const token = getStoredToken();
  const headers = new Headers(init.headers || {});
  if (!headers.has('Content-Type') && init.body && !(init.body instanceof FormData)) {
    headers.set('Content-Type', 'application/json');
  }
  if (token) {
    headers.set('Authorization', `Bearer ${token}`);
  }
  const resp = await fetch(path, { ...init, headers });
  const text = await resp.text();
  let data: unknown = null;
  try {
    data = text ? JSON.parse(text) : null;
  } catch {
    data = { message: text };
  }
  if (!resp.ok) {
    const msg =
      (data && typeof data === 'object' && 'message' in data && String((data as { message: unknown }).message)) ||
      `HTTP ${resp.status}`;
    const code = data && typeof data === 'object' && 'code' in data ? String((data as { code: unknown }).code) : '';
    throw new ApiRequestError(String(msg), resp.status, code);
  }
  return data as T;
}

/** Lấy hết mọi trang của một danh sách, để tệp xuất ra không chỉ có trang đang xem. */
export async function fetchAllPages<T>(path: string, params: Record<string, string>, key = 'items'): Promise<T[]> {
  const all: T[] = [];
  for (let page = 1; page <= 500; page += 1) {
    const q = new URLSearchParams({ ...params, page: String(page), pageSize: '200' });
    const res = await apiRequest<Record<string, unknown>>(`${path}?${q.toString()}`);
    const items = (res[key] as T[]) || [];
    all.push(...items);
    if (items.length === 0 || all.length >= Number(res.total || 0)) break;
  }
  return all;
}

export const authApi = {
  login(username: string, password: string) {
    return apiRequest<LoginResponse>('/api/his/auth/login', {
      method: 'POST',
      body: JSON.stringify({ username, password }),
    });
  },
  selectScope(preAuthToken: string, roleId: number, facilityId: number, departmentId: number) {
    return apiRequest<{ step: 'AUTHENTICATED'; token: string; session: HisSession; allowedModules: string[] }>(
      '/api/his/auth/select-scope',
      {
        method: 'POST',
        body: JSON.stringify({ preAuthToken, roleId, facilityId, departmentId }),
      }
    );
  },
  me() {
    return apiRequest<{ session: HisSession; allowedModules: string[] }>('/api/his/auth/me');
  },
  logout() {
    return apiRequest<{ ok: boolean }>('/api/his/auth/logout', { method: 'POST' }).catch(() => ({ ok: true }));
  },
};

/** Ảnh do AI tạo mang tên order_{phiếu}_ai_{phiên}.png; ảnh tải lên luôn có mốc thời gian sau mã phiếu. */
export function isAiImage(url: string): boolean {
  const path = url.split('?')[0];
  return path.includes('/ai/') || /(^|\/)order_\d+_ai_[^/]*$/.test(path);
}
