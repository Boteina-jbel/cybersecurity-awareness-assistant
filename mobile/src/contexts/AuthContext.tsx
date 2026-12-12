import React, { createContext, useContext, useEffect, useState, useCallback } from 'react';
import { SupportedLanguage, UserProfile } from '../types/api';
import { tokenStorage } from '../services/storage/tokenStorage';
import { authService } from '../services/auth/authService';
import { registerSessionExpiredListener } from '../services/api/apiClient';

interface AuthContextValue {
  user: UserProfile | null;
  isLoading: boolean;
  isOnboarded: boolean;
  completeOnboarding: () => Promise<void>;
  login: (email: string, password: string) => Promise<void>;
  register: (fullName: string, email: string, password: string, language: SupportedLanguage) => Promise<void>;
  logout: () => Promise<void>;
  updateUserProfile: (updates: { fullName?: string; preferredLanguage?: SupportedLanguage }) => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [user, setUser] = useState<UserProfile | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [isOnboarded, setIsOnboarded] = useState(false);

  const handleSessionExpired = useCallback(() => {
    setUser(null);
  }, []);

  useEffect(() => {
    registerSessionExpiredListener(handleSessionExpired);
    const bootstrap = async () => {
      try {
        const [onboarded, token] = await Promise.all([
          tokenStorage.hasCompletedOnboarding(),
          tokenStorage.getAccessToken(),
        ]);
        setIsOnboarded(onboarded);
        if (token) {
          const profile = await authService.getProfile();
          setUser(profile);
        }
      } catch {
        await tokenStorage.clearTokens();
        setUser(null);
      } finally {
        setIsLoading(false);
      }
    };
    bootstrap();
  }, [handleSessionExpired]);

  const completeOnboarding = async () => {
    await tokenStorage.markOnboarded();
    setIsOnboarded(true);
  };

  const login = async (email: string, password: string) => {
    const resp = await authService.login({ email: email.trim().toLowerCase(), password });
    await tokenStorage.saveTokens(resp.accessToken, resp.refreshToken);
    setUser(resp.user);
  };

  const register = async (
    fullName: string,
    email: string,
    password: string,
    preferredLanguage: SupportedLanguage
  ) => {
    const resp = await authService.register({
      fullName: fullName.trim(),
      email: email.trim().toLowerCase(),
      password,
      preferredLanguage,
    });
    await tokenStorage.saveTokens(resp.accessToken, resp.refreshToken);
    setUser(resp.user);
  };

  const logout = async () => {
    try {
      const refreshToken = await tokenStorage.getRefreshToken();
      if (refreshToken) {
        await authService.logout(refreshToken);
      }
    } catch {
      // Clear local session even if server logout call fails offline
    } finally {
      await tokenStorage.clearTokens();
      setUser(null);
    }
  };

  const updateUserProfile = async (updates: {
    fullName?: string;
    preferredLanguage?: SupportedLanguage;
  }) => {
    const updated = await authService.updateProfile(updates);
    setUser(updated);
  };

  return (
    <AuthContext.Provider
      value={{
        user,
        isLoading,
        isOnboarded,
        completeOnboarding,
        login,
        register,
        logout,
        updateUserProfile,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
};

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth must be used inside AuthProvider');
  }
  return ctx;
}
