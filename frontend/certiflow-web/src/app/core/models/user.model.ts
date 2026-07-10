export interface User {
  id: string;
  email: string;
  name: string;
  role: UserRole;
  permissions: string[];
  tenantId: string;
  active: boolean;
  createdAt: string;
  updatedAt: string;
}

export enum UserRole {
  ADMIN = 'ADMIN',
  REVIEWER = 'REVIEWER',
  MANAGER = 'MANAGER',
  SUPPLIER = 'SUPPLIER',
  AUDITOR = 'AUDITOR',
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface LoginResponse {
  token: string;
  user: User;
}

export interface UserInvitation {
  email: string;
  name: string;
  role: UserRole;
}

export interface UserUpdateRequest {
  name?: string;
  role?: UserRole;
  active?: boolean;
}

export interface PasswordResetRequest {
  email: string;
}

export interface PasswordChangeRequest {
  currentPassword: string;
  newPassword: string;
}
