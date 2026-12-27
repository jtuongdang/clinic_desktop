export interface HisSession {
  sessionId: string;
  userId: number;
  username: string;
  fullName: string;
  roleId: number;
  roleCode: string;
  roleName: string;
  facilityId: number;
  facilityName: string;
  departmentId: number;
  departmentName: string;
}

export interface RoleOption {
  id: number;
  ma?: string;
  ten?: string;
  tenVaiTro?: string;
  moTa?: string;
}

export interface WorkScopeOption {
  idCoSo?: number;
  maCoSo?: number;
  tenCoSo: string;
  idKhoa?: number;
  maKhoa?: number;
  tenKhoa?: string;
}

export type LoginResponse =
  | {
      step: 'AUTHENTICATED';
      token: string;
      session: HisSession;
      allowedModules: string[];
    }
  | {
      step: 'SELECT_SCOPE';
      preAuthToken: string;
      user: { id: number; username: string; fullName: string };
      roles: RoleOption[];
      workScopes: WorkScopeOption[];
    };
