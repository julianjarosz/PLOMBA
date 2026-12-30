# Plomba – Mobile App (Expo / React Native)

Google Sign-In screen → backend (`POST /api/auth/google`) → home screen populated from `GET /api/me`.

## Structure

```text
App.tsx                     # SafeArea + AuthProvider, screen switch
src/
  config.ts                 # EXPO_PUBLIC_* environment variables
  theme.ts                  # Design tokens from Figma
  api/client.ts             # API client, token refresh, RFC 9457 problem+json errors
  api/usePagedList.ts       # Paged list state (load more, refresh, errors)
  api/errorMessage.ts       # User messages for API error codes
  auth/tokenStore.ts        # Access token in memory, refresh token in SecureStore
  auth/googleSignIn.ts      # Native Google Sign-In (iOS/Android)
  auth/googleSignIn.web.ts  # Stub for web UI preview
  auth/AuthContext.tsx      # Session state
  assets/panorama.ts        # Warsaw skyline SVG
  components/GoogleButton.tsx
  screens/LoginScreen.tsx
  screens/HomeScreen.tsx
  screens/SpacesScreen.tsx        # Places open for proposals
  screens/SpaceDetailsScreen.tsx  # Place details, proposals and proposal form
__tests__/client.test.ts    # API client unit tests
```

## Running Locally

Set up the project with `just install` ([main README](../README.md#first-time-setup)), then:

```bash
just test-mobile            # tests and type check
just web                    # UI preview in browser (without Google Sign-In)
just ios                    # iOS simulator, requires Xcode
just phone                  # iPhone or Android phone connected by cable
```

Native Google Sign-In requires a development build, which `just ios` and `just phone` create. Expo Go does not work.

## Google Cloud Configuration

1. Google Cloud Console → **APIs & Services → OAuth consent screen** (Testing mode; add test users).
2. **Credentials** → create a **Web client** → set its ID in `EXPO_PUBLIC_GOOGLE_WEB_CLIENT_ID` and on the backend (`PLOMBA_AUTH_GOOGLE_CLIENT_IDS`), because the ID token `aud` matches the web client.
3. **Credentials** → create an **iOS client** with bundle ID `pl.warszawa.plomba` → set its ID in `EXPO_PUBLIC_GOOGLE_IOS_CLIENT_ID` and its URL scheme in `EXPO_PUBLIC_GOOGLE_IOS_URL_SCHEME`.
4. **Credentials** → create an **Android client** with package name `pl.warszawa.plomba` and SHA-1 `5E:8F:16:06:2E:A3:CD:2C:4A:0D:54:78:76:BA:A6:F3:8C:AB:F6:25`. It is the debug key from the Expo template, so one client covers every developer. No ID goes into `.env`.
5. Local development keeps `EXPO_PUBLIC_API_URL=http://localhost:8080`; `just phone` sets the address the phone needs.
