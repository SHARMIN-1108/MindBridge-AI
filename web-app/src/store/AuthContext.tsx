import React, { createContext, useCallback, useEffect, useMemo, useState } from 'react';
import { authService, SignupPayload } from '../services/authService';
import { profileService } from '../services/profileService';
import { AuthResponse, AuthUser, isCaregiverRole } from '../types/api';
import { authStorage } from '../utilities/storage';

export interface AuthContextValue {
  user: AuthUser | null;
  token: string | null;
  isAuthenticated: boolean;
  isCaregiver: boolean;
  activePatientId: number | null;
  isLoading: boolean;
  isBootstrapping: boolean;
  login: (email: string, password: string) => Promise<AuthUser>;
  signup: (payload: SignupPayload) => Promise<AuthUser>;
  logout: () => Promise<void>;
  refreshSession: () => Promise<void>;
}

export const AuthContext = createContext<AuthContextValue | undefined>(undefined);

function extractAuth(res: AuthResponse): { token: string; user: AuthUser } {
  const token = res.token ?? res.data?.token;
  const user = res.user ?? res.data?.user;
  if (!token || !user) {
    throw new Error(res.message || 'Invalid authentication response from server.');
  }
  return { token, user };
}

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [user, setUser] = useState<AuthUser | null>(() => authStorage.getUser<AuthUser>());
  const [token, setToken] = useState<string | null>(() => authStorage.getToken());
  const [isLoading, setIsLoading] = useState(false);
  const [isBootstrapping, setIsBootstrapping] = useState(() => Boolean(authStorage.getToken()));

  useEffect(() => {
    const onUnauthorized = () => {
      setToken(null);
      setUser(null);
    };
    window.addEventListener('mindbridge:unauthorized', onUnauthorized);
    return () => window.removeEventListener('mindbridge:unauthorized', onUnauthorized);
  }, []);

  const refreshSession = useCallback(async () => {
    const currentToken = authStorage.getToken();
    if (!currentToken) {
      setIsBootstrapping(false);
      return;
    }
    try {
      const res = await profileService.fetchProfile();
      const profile = res.profile ?? res.user ?? res.data;
      if (profile && profile.id) {
        const updatedUser: AuthUser = {
          id: profile.id,
          name: profile.name,
          email: profile.email,
          role: profile.role,
          phone: profile.phone_number ?? profile.phone ?? null,
          patient_id: profile.patient_id ?? null,
        };
        authStorage.setUser(updatedUser);
        setUser(updatedUser);
      }
    } catch {
      // 401 is handled by apiClient interceptor (clears storage & fires unauthorized event)
    } finally {
      setIsBootstrapping(false);
    }
  }, []);

  useEffect(() => {
    refreshSession();
  }, [refreshSession]);

  const login = useCallback(async (email: string, password: string) => {
    setIsLoading(true);
    try {
      const data = await authService.login(email, password);
      const parsed = extractAuth(data);
      authStorage.setToken(parsed.token);
      authStorage.setUser(parsed.user);
      setToken(parsed.token);
      setUser(parsed.user);
      return parsed.user;
    } finally {
      setIsLoading(false);
    }
  }, []);

  const signup = useCallback(async (payload: SignupPayload) => {
    setIsLoading(true);
    try {
      const data = await authService.signup(payload);
      const parsed = extractAuth(data);
      authStorage.setToken(parsed.token);
      authStorage.setUser(parsed.user);
      setToken(parsed.token);
      setUser(parsed.user);
      return parsed.user;
    } finally {
      setIsLoading(false);
    }
  }, []);

  const logout = useCallback(async () => {
    try {
      if (token) {
        await authService.logout();
      }
    } catch {
      // Ignore 404/network errors if backend has no logout endpoint
    } finally {
      authStorage.clear();
      setToken(null);
      setUser(null);
    }
  }, [token]);

  const value = useMemo<AuthContextValue>(() => {
    const caregiver = isCaregiverRole(user?.role);
    const activePatientId = caregiver ? (user?.patient_id ?? null) : (user?.id ?? null);
    return {
      user,
      token,
      isAuthenticated: Boolean(token && user),
      isCaregiver: caregiver,
      activePatientId,
      isLoading,
      isBootstrapping,
      login,
      signup,
      logout,
      refreshSession,
    };
  }, [user, token, isLoading, isBootstrapping, login, signup, logout, refreshSession]);

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
