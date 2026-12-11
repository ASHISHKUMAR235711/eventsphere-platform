import React, { createContext, useContext, useEffect, useState, useCallback } from 'react';
import { api, setAccessToken, setSessionExpiredHandler } from '../lib/api';

export interface UserSummary {
  id: number;
  fullName: string;
  email: string;
  phoneNumber: string;
  emailVerified: boolean;
  preferredLanguage: string;
  preferredTheme: string;
  referralCode: string;
  roles: string[];
}

interface AuthContextValue {
  user: UserSummary | null;
  loading: boolean;
  inactivityWarning: boolean;
  loginSuccess: (accessToken: string, user: UserSummary) => void;
  logout: () => Promise<void>;
  extendActivity: () => void;
  hasRole: (role: string) => boolean;
}

const AuthContext = createContext<AuthContextValue | null>(null);

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [user, setUser] = useState<UserSummary | null>(() => {
    const saved = sessionStorage.getItem('es_user');
    return saved ? JSON.parse(saved) : null;
  });
  const [loading, setLoading] = useState(false);
  const [inactivityWarning, setInactivityWarning] = useState(false);
  const [lastActivity, setLastActivity] = useState(Date.now());

  const logout = useCallback(async () => {
    try {
      await api.post('/auth/logout');
    } catch {
      // ignore
    }
    setAccessToken(null);
    sessionStorage.removeItem('es_user');
    setUser(null);
    setInactivityWarning(false);
  }, []);

  useEffect(() => {
    setSessionExpiredHandler(() => {
      sessionStorage.removeItem('es_user');
      setUser(null);
    });
  }, []);

  // 15-minute inactivity timer with 2-minute warning
  useEffect(() => {
    if (!user) return;
    const reset = () => {
      setLastActivity(Date.now());
      setInactivityWarning(false);
    };
    window.addEventListener('mousemove', reset);
    window.addEventListener('keydown', reset);
    const interval = setInterval(() => {
      const idleMs = Date.now() - lastActivity;
      if (idleMs >= 15 * 60 * 1000) {
        logout();
      } else if (idleMs >= 13 * 60 * 1000) {
        setInactivityWarning(true);
      }
    }, 15000);
    return () => {
      window.removeEventListener('mousemove', reset);
      window.removeEventListener('keydown', reset);
      clearInterval(interval);
    };
  }, [user, lastActivity, logout]);

  const loginSuccess = (token: string, u: UserSummary) => {
    setAccessToken(token);
    sessionStorage.setItem('es_user', JSON.stringify(u));
    setUser(u);
    setLastActivity(Date.now());
  };

  const extendActivity = () => {
    setLastActivity(Date.now());
    setInactivityWarning(false);
  };

  const hasRole = (role: string) => Boolean(user?.roles?.includes(role));

  return (
    <AuthContext.Provider value={{ user, loading, inactivityWarning, loginSuccess, logout, extendActivity, hasRole }}>
      {children}
    </AuthContext.Provider>
  );
};

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used within AuthProvider');
  return ctx;
}
