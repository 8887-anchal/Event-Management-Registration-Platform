import React, { createContext, useContext, useEffect, useState } from 'react';
import { api, storageKeys } from '../api/client';
import type { AuthResponse, Organization } from '../types';

interface AuthContextValue {
  organization: Organization | null;
  token: string | null;
  loading: boolean;
  setSession: (auth: AuthResponse) => void;
  refreshProfile: () => Promise<void>;
  logout: () => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [token, setToken] = useState<string | null>(() => localStorage.getItem(storageKeys.TOKEN_KEY));
  const [organization, setOrganization] = useState<Organization | null>(() => {
    const raw = localStorage.getItem(storageKeys.ORG_KEY);
    if (!raw) return null;
    try {
      return JSON.parse(raw);
    } catch {
      return null;
    }
  });
  const [loading, setLoading] = useState<boolean>(!!token);

  const setSession = (auth: AuthResponse) => {
    localStorage.setItem(storageKeys.TOKEN_KEY, auth.token);
    localStorage.setItem(storageKeys.ORG_KEY, JSON.stringify(auth.organization));
    setToken(auth.token);
    setOrganization(auth.organization);
  };

  const refreshProfile = async () => {
    const currentToken = localStorage.getItem(storageKeys.TOKEN_KEY);
    if (!currentToken) {
      setLoading(false);
      return;
    }
    try {
      const res = await api.get<Organization>('/api/auth/me');
      setOrganization(res.data);
      localStorage.setItem(storageKeys.ORG_KEY, JSON.stringify(res.data));
    } catch {
      localStorage.removeItem(storageKeys.TOKEN_KEY);
      localStorage.removeItem(storageKeys.ORG_KEY);
      setToken(null);
      setOrganization(null);
    } finally {
      setLoading(false);
    }
  };

  const logout = async () => {
    try {
      if (localStorage.getItem(storageKeys.TOKEN_KEY)) {
        await api.post('/api/auth/logout');
      }
    } catch {
      // Clear local session regardless of network state
    } finally {
      localStorage.removeItem(storageKeys.TOKEN_KEY);
      localStorage.removeItem(storageKeys.ORG_KEY);
      setToken(null);
      setOrganization(null);
    }
  };

  useEffect(() => {
    refreshProfile();
  }, []);

  return (
    <AuthContext.Provider value={{ organization, token, loading, setSession, refreshProfile, logout }}>
      {children}
    </AuthContext.Provider>
  );
};

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
}
