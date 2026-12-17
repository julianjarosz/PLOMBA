# Plomba – aplikacja mobilna (Expo / React Native)

Ekran logowania przez Google → backend (`POST /api/auth/google`) → ekran powitalny z danymi z `GET /api/me`.

## Struktura

```
App.tsx                     # SafeArea + AuthProvider, wybór ekranu
src/
  config.ts                 # zmienne EXPO_PUBLIC_*
  theme.ts                  # kolory z Figmy
  api/client.ts             # wywołania API, odświeżanie tokenów, błędy problem+json
  auth/tokenStore.ts        # access token w pamięci, refresh token w SecureStore
  auth/googleSignIn.ts      # natywne logowanie Google (iOS/Android)
  auth/googleSignIn.web.ts  # zaślepka dla podglądu w przeglądarce
  auth/AuthContext.tsx      # stan sesji
  assets/panorama.ts        # panorama Warszawy (SVG z Figmy)
  components/GoogleButton.tsx
  screens/LoginScreen.tsx
  screens/HomeScreen.tsx
__tests__/client.test.ts    # testy klienta API
```

## Uruchomienie

```bash
cd mobile
npm install
cp .env.example .env        # uzupełnij wartości
npm test                    # testy
npm run typecheck
npx expo start --web        # podgląd UI w przeglądarce (bez logowania Google)
```

Logowanie Google działa tylko w buildzie deweloperskim (nie w Expo Go):

```bash
npx expo run:ios            # wymaga Xcode
npx expo run:android        # wymaga Android Studio
```

## Konfiguracja Google Cloud

1. Google Cloud Console → APIs & Services → OAuth consent screen (tryb testowy, dodaj testerów).
2. Credentials → utwórz **Web client** → jego ID wpisz w `EXPO_PUBLIC_GOOGLE_WEB_CLIENT_ID`.
   To samo ID musi akceptować backend (`PLOMBA_AUTH_GOOGLE_CLIENT_IDS`), bo token ma `aud` = web client.
3. Credentials → utwórz **iOS client** z bundle ID `pl.warszawa.plomba` →
   ID wpisz w `EXPO_PUBLIC_GOOGLE_IOS_CLIENT_ID`, a „iOS URL scheme” w `EXPO_PUBLIC_GOOGLE_IOS_URL_SCHEME`.
4. Na telefonie fizycznym `EXPO_PUBLIC_API_URL` nie może być `localhost` – podaj adres serwera lub IP komputera w sieci.
