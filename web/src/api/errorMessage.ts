import { ApiError } from './client';

export function errorMessage(error: unknown): string {
  if (error instanceof ApiError) {
    if (error.code === 'INVALID_GOOGLE_TOKEN') return 'Google nie potwierdził logowania. Spróbuj ponownie.';
    if (error.status >= 500) return 'Serwer ma chwilowy problem. Spróbuj za moment.';
  }
  if (error instanceof TypeError) return 'Brak połączenia z serwerem. Sprawdź internet.';
  return 'Coś poszło nie tak. Spróbuj ponownie.';
}
