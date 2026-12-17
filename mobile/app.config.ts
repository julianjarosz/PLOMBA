import type { ExpoConfig } from 'expo/config';

const iosUrlScheme = process.env.EXPO_PUBLIC_GOOGLE_IOS_URL_SCHEME;

const config: ExpoConfig = {
  name: 'Plomba',
  slug: 'plomba',
  scheme: 'plomba',
  version: '0.1.0',
  orientation: 'portrait',
  icon: './assets/icon.png',
  userInterfaceStyle: 'light',
  ios: {
    supportsTablet: false,
    bundleIdentifier: 'pl.warszawa.plomba',
  },
  android: {
    package: 'pl.warszawa.plomba',
    adaptiveIcon: {
      backgroundColor: '#DF8F33',
      foregroundImage: './assets/android-icon-foreground.png',
      backgroundImage: './assets/android-icon-background.png',
      monochromeImage: './assets/android-icon-monochrome.png',
    },
  },
  web: {
    favicon: './assets/favicon.png',
  },
  plugins: [
    'expo-secure-store',
    // login Google wymaga identyfikatora klienta iOS
    ...(iosUrlScheme
      ? [['@react-native-google-signin/google-signin', { iosUrlScheme }] as [string, object]]
      : []),
  ],
};

export default config;
