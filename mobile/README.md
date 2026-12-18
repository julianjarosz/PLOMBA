# Plomba – Mobile App (Expo / React Native)

Google Sign-In screen → backend (`POST /api/auth/google`) → home screen populated from `GET /api/me`.

## Structure

```text
App.tsx                     # SafeArea + AuthProvider, screen switch
src/
  config.ts                 # EXPO_PUBLIC_* environment variables
  theme.ts                  # Design tokens from Figma
  api/client.ts             # API client, token refresh, RFC 9457 problem+json errors
  auth/tokenStore.ts        # Access token in memory, refresh token in SecureStore
  auth/googleSignIn.ts      # Native Google Sign-In (iOS/Android)
  auth/googleSignIn.web.ts  # Stub for web UI preview
  auth/AuthContext.tsx      # Session state
  assets/panorama.ts        # Warsaw skyline SVG
  components/GoogleButton.tsx
  screens/LoginScreen.tsx
  screens/HomeScreen.tsx
__tests__/client.test.ts    # API client unit tests
```

## Running Locally

```bash
cd mobile
npm install
cp .env.example .env        # fill in values
npm test                    # run tests
npm run typecheck
npx expo start --web        # UI preview in browser (without Google Sign-In)
```

Native Google Sign-In requires a development build (not Expo Go):

```bash
npx expo run:ios            # requires Xcode
npx expo run:android        # requires Android Studio
```

## Google Cloud Configuration

1. Google Cloud Console → **APIs & Services → OAuth consent screen** (Testing mode; add test users).
2. **Credentials** → create a **Web client** → set its ID in `EXPO_PUBLIC_GOOGLE_WEB_CLIENT_ID` and on the backend (`PLOMBA_AUTH_GOOGLE_CLIENT_IDS`), because the ID token `aud` matches the web client.
3. **Credentials** → create an **iOS client** with bundle ID `pl.warszawa.plomba` → set its ID in `EXPO_PUBLIC_GOOGLE_IOS_CLIENT_ID` and its URL scheme in `EXPO_PUBLIC_GOOGLE_IOS_URL_SCHEME`.
4. On a physical phone, `EXPO_PUBLIC_API_URL` cannot be `localhost` — use the production URL or your computer's LAN IP.
