import { useState } from 'react';
import { ActivityIndicator, Pressable, StyleSheet, Text, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import type { Role } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import { colors } from '../theme';

const ROLE_LABEL: Record<Role, string> = {
  CITIZEN: 'Mieszkaniec',
  MANAGER: 'Zarządca przestrzeni',
  ADMIN: 'Administrator',
};

// Ekran po zalogowaniu: dane z GET /api/me (backend → baza danych).
export function HomeScreen({ onOpenSpaces }: { onOpenSpaces: () => void }) {
  const { user, signOut } = useAuth();
  const insets = useSafeAreaInsets();
  const [busy, setBusy] = useState(false);
  if (!user) return null;

  async function onSignOut() {
    setBusy(true);
    try {
      await signOut();
    } finally {
      setBusy(false);
    }
  }

  return (
    <View style={[styles.screen, { paddingTop: insets.top + 32, paddingBottom: insets.bottom + 24 }]}>
      <Text style={styles.hello}>Cześć, {user.name ?? user.email}!</Text>
      <View style={styles.card}>
        <Text style={styles.label}>E-mail</Text>
        <Text style={styles.value}>{user.email}</Text>
        <Text style={styles.label}>Rola</Text>
        <Text style={styles.value}>{ROLE_LABEL[user.role]}</Text>
      </View>
      {/* Projekty zgłasza tylko mieszkaniec (ADR 1). */}
      {user.role === 'CITIZEN' ? (
        <Pressable
          accessibilityRole="button"
          onPress={onOpenSpaces}
          style={({ pressed }) => [styles.artist, pressed && styles.pressed]}
        >
          <Text style={styles.artistTitle}>Przestrzenie do zagospodarowania</Text>
          <Text style={styles.artistText}>Znajdź miejsce i zaproponuj swój projekt.</Text>
        </Pressable>
      ) : null}
      <Pressable
        accessibilityRole="button"
        onPress={onSignOut}
        disabled={busy}
        style={({ pressed }) => [styles.button, pressed && styles.pressed]}
      >
        {busy ? <ActivityIndicator color={colors.white} /> : <Text style={styles.buttonText}>Wyloguj się</Text>}
      </Pressable>
    </View>
  );
}

const styles = StyleSheet.create({
  screen: { flex: 1, backgroundColor: colors.white, paddingHorizontal: 24, gap: 24 },
  hello: { fontSize: 28, fontWeight: '700', color: colors.purpleNight },
  card: { borderWidth: 1, borderColor: colors.gray200, borderRadius: 16, padding: 16, gap: 4 },
  label: { fontSize: 13, color: colors.gray600, marginTop: 8 },
  value: { fontSize: 16, color: colors.black },
  artist: { backgroundColor: colors.purpleNight, borderRadius: 16, padding: 20, gap: 4 },
  artistTitle: { fontSize: 18, fontWeight: '700', color: colors.white },
  artistText: { fontSize: 15, color: colors.white },
  button: {
    marginTop: 'auto',
    height: 52,
    borderRadius: 14,
    backgroundColor: colors.black,
    alignItems: 'center',
    justifyContent: 'center',
  },
  pressed: { opacity: 0.85 },
  buttonText: { color: colors.white, fontSize: 16, fontWeight: '600' },
});
