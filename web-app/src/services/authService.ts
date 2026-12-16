import { ApiResponse, AuthResponse } from '../types/api';
import { apiPostJson } from './apiClient';

export interface SignupPayload {
  name: string;
  email: string;
  password: string;
  role: 'patient' | 'caregiver';
}

export interface ForgotPasswordResponse extends ApiResponse {
  debug_reset_token?: string;
}

export const authService = {
  login(email: string, password: string) {
    return apiPostJson<AuthResponse>('/auth/login.php', { email, password });
  },

  signup(payload: SignupPayload) {
    return apiPostJson<AuthResponse>('/auth/signup.php', payload);
  },

  forgotPassword(email: string) {
    return apiPostJson<ForgotPasswordResponse>('/auth/forgot_password.php', { email });
  },

  resetPassword(payload: { token: string; new_password: string }) {
    return apiPostJson<ApiResponse>('/auth/reset_password.php', payload);
  },

  logout() {
    return apiPostJson<ApiResponse>('/auth/logout.php');
  },
};
