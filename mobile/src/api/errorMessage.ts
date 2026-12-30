import { ApiError } from './client';

/** Komunikat dla użytkownika. Błędy API rozpoznajemy po `code`, nie po `detail`. */
export function errorMessage(error: unknown): string {
  if (error instanceof ApiError) {
    switch (error.code) {
      case 'REPORT_NOT_OPEN_FOR_PROPOSALS':
        return 'To miejsce nie przyjmuje już propozycji.';
      case 'REPORT_NOT_FOUND':
        return 'To miejsce nie jest już dostępne.';
      case 'INVALID_PROPOSAL':
        return 'Podaj tytuł i opis projektu.';
      case 'ACCESS_DENIED':
        return 'Propozycje może zgłaszać tylko mieszkaniec.';
    }
    if (error.status === 401) return 'Sesja wygasła. Wyloguj się i zaloguj ponownie.';
    if (error.status >= 500) return 'Serwer ma chwilowy problem. Spróbuj za moment.';
  }
  if (error instanceof TypeError) return 'Brak połączenia z serwerem. Sprawdź internet.';
  return 'Coś poszło nie tak. Spróbuj ponownie.';
}
