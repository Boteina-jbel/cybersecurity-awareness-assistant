import { apiClient } from '../api/apiClient';
import { AuthResponse, SupportedLanguage, UserProfile } from '../../types/api';

export const authService = {
  async register(payload: {
    fullName: string;
    email: string;
    password: string;
    preferredLanguage: SupportedLanguage;
  }): Promise<AuthResponse> {
    const { data } = await apiClient.post<AuthResponse>('/auth/register', payload);
    return data;
  },

  async login(payload: { email: string; password: string }): Promise<AuthResponse> {
    const { data } = await apiClient.post<AuthResponse>('/auth/login', payload);
    return data;
  },

  async logout(refreshToken: string): Promise<void> {
    await apiClient.post('/auth/logout', { refreshToken });
  },

  async getProfile(): Promise<UserProfile> {
    const { data } = await apiClient.get<UserProfile>('/users/me');
    return data;
  },

  async updateProfile(payload: {
    fullName?: string;
    preferredLanguage?: SupportedLanguage;
  }): Promise<UserProfile> {
    const { data } = await apiClient.patch<UserProfile>('/users/me', payload);
    return data;
  },
};
