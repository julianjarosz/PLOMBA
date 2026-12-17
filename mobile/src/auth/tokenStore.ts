import * as SecureStore from 'expo-secure-store';
import { Platform } from 'react-native';

const REFRESH_KEY = 'plomba.refreshToken';

// Access token (15 min) tylko w pamięci; refresh token (90 dni) w bezpiecznym magazynie systemu.
let accessToken: string | null = null;

const web = Platform.OS === 'web';

export const tokenStore = {
  getAccess(): string | null {
    return accessToken;
  },
  setAccess(token: string | null): void {
    accessToken = token;
  },
  async getRefresh(): Promise<string | null> {
    if (web) {
      try {
        return globalThis.localStorage?.getItem(REFRESH_KEY) ?? null;
      } catch {
        return null;
      }
    }
    return SecureStore.getItemAsync(REFRESH_KEY);
  },
  async setRefresh(token: string): Promise<void> {
    if (web) {
      try {
        globalThis.localStorage?.setItem(REFRESH_KEY, token);
      } catch {
        // przeglądarka bez dostępu do localStorage – sesja tylko do odświeżenia strony
      }
      return;
    }
    await SecureStore.setItemAsync(REFRESH_KEY, token);
  },
  async clear(): Promise<void> {
    accessToken = null;
    if (web) {
      try {
        globalThis.localStorage?.removeItem(REFRESH_KEY);
      } catch {
        // nic do usunięcia
      }
      return;
    }
    await SecureStore.deleteItemAsync(REFRESH_KEY);
  },
};
