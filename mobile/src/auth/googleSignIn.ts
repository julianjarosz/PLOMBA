import {
  GoogleSignin,
  isErrorWithCode,
  isSuccessResponse,
  statusCodes,
} from '@react-native-google-signin/google-signin';
import { Platform } from 'react-native';
import { GOOGLE_IOS_CLIENT_ID, GOOGLE_WEB_CLIENT_ID } from '../config';

let configured = false;

// Konfiguracja dopiero przy pierwszym logowaniu, żeby brak ID klienta nie wywracał aplikacji przy starcie.
function ensureConfigured(): void {
  if (configured) return;
  if (Platform.OS === 'ios' && !GOOGLE_IOS_CLIENT_ID) {
    throw new Error('Brak EXPO_PUBLIC_GOOGLE_IOS_CLIENT_ID w pliku .env.');
  }
  // webClientId sprawia, że ID token ma "aud" = klient webowy, którego akceptuje backend.
  GoogleSignin.configure({
    webClientId: GOOGLE_WEB_CLIENT_ID,
    iosClientId: GOOGLE_IOS_CLIENT_ID || undefined,
  });
  configured = true;
}

/** Zwraca ID token Google albo null, gdy użytkownik zamknął okno logowania. */
export async function getGoogleIdToken(): Promise<string | null> {
  ensureConfigured();
  try {
    await GoogleSignin.hasPlayServices();
    const response = await GoogleSignin.signIn();
    if (!isSuccessResponse(response)) return null;
    if (!response.data.idToken) throw new Error('Google nie zwrócił ID tokenu');
    return response.data.idToken;
  } catch (error) {
    if (isErrorWithCode(error) && error.code === statusCodes.IN_PROGRESS) return null;
    throw error;
  }
}

export async function googleSignOut(): Promise<void> {
  try {
    ensureConfigured();
    await GoogleSignin.signOut();
  } catch {
    // brak sesji Google – nic do zrobienia
  }
}