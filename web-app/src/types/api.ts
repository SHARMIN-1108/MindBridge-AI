export type UserRole = 'patient' | 'caregiver' | 'family' | string;

export interface AuthUser {
  id: number;
  name: string;
  email: string;
  role: UserRole;
  phone?: string | null;
  patient_id?: number | null;
}

export interface ApiResponse<T = unknown> {
  status?: string;
  success?: boolean;
  message?: string;
  data?: T;
}

export interface AuthResponse {
  status?: string;
  success?: boolean;
  message?: string;
  token?: string;
  user?: AuthUser;
  data?: {
    token?: string;
    user?: AuthUser;
  };
}

export function isCaregiverRole(role?: string | null): boolean {
  const normalized = (role ?? '').trim().toLowerCase();
  return normalized === 'caregiver' || normalized === 'family';
}
