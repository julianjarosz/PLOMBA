import { StatusBar } from 'expo-status-bar';
import { useState } from 'react';
import { ActivityIndicator, StyleSheet, View } from 'react-native';
import { SafeAreaProvider } from 'react-native-safe-area-context';
import { AuthProvider, useAuth } from './src/auth/AuthContext';
import { HomeScreen } from './src/screens/HomeScreen';
import { LoginScreen } from './src/screens/LoginScreen';
import { SpaceDetailsScreen } from './src/screens/SpaceDetailsScreen';
import { SpacesScreen } from './src/screens/SpacesScreen';
import type { Report } from './src/api/client';
import { colors } from './src/theme';

function Root() {
  const { user, restoring } = useAuth();
  if (restoring) {
    return (
      <View style={styles.center}>
        <ActivityIndicator color={colors.purpleNight} />
      </View>
    );
  }
  // Klucz zeruje nawigację, gdy zaloguje się inna osoba.
  return user ? <SignedIn key={user.id} /> : <LoginScreen />;
}

type Screen = { name: 'home' } | { name: 'spaces' } | { name: 'space'; space: Report };

function SignedIn() {
  const [screen, setScreen] = useState<Screen>({ name: 'home' });
  switch (screen.name) {
    case 'home':
      return <HomeScreen onOpenSpaces={() => setScreen({ name: 'spaces' })} />;
    case 'spaces':
      return (
        <SpacesScreen
          onBack={() => setScreen({ name: 'home' })}
          onOpen={(space) => setScreen({ name: 'space', space })}
        />
      );
    case 'space':
      return <SpaceDetailsScreen space={screen.space} onBack={() => setScreen({ name: 'spaces' })} />;
  }
}

export default function App() {
  return (
    <SafeAreaProvider>
      <AuthProvider>
        <StatusBar style="dark" />
        <Root />
      </AuthProvider>
    </SafeAreaProvider>
  );
}

const styles = StyleSheet.create({
  center: { flex: 1, alignItems: 'center', justifyContent: 'center', backgroundColor: colors.orange19115 },
});
