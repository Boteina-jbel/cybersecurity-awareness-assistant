import { Platform } from 'react-native';

/**
 * Resolves the Spring Boot REST API base URL.
 * Priority:
 *  1. EXPO_PUBLIC_API_BASE_URL from .env (required for physical devices on LAN)
 *  2. Android Emulator loopback alias (10.0.2.2 -> host machine localhost)
 *  3. iOS Simulator / Web localhost
 */
export function resolveApiBaseUrl(): string {
  const configured = process.env.EXPO_PUBLIC_API_BASE_URL;
  if (configured && configured.trim().length > 0) {
    return configured.trim().replace(/\/+$/, '');
  }
  if (Platform.OS === 'android') {
    return 'http://10.0.2.2:8080/api/v1';
  }
  return 'http://localhost:8080/api/v1';
}

export const API_BASE_URL = resolveApiBaseUrl();
export const REQUEST_TIMEOUT_MS = 45_000;
