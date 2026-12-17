import { useEffect, useRef, useState } from 'react';
import { Animated, Image, StyleSheet, Text, View, useWindowDimensions } from 'react-native';
import { SvgXml } from 'react-native-svg';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { ApiError } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import { GoogleButton } from '../components/GoogleButton';
import { PANORAMA_HEIGHT, PANORAMA_WIDTH, panoramaSvg } from '../assets/panorama';
import { colors } from '../theme';

function errorMessage(error: unknown): string {
  if (error instanceof ApiError) {
    if (error.code === 'INVALID_GOOGLE_TOKEN') return 'Google nie potwierdził logowania. Spróbuj ponownie.';
    if (error.status >= 500) return 'Serwer ma chwilowy problem. Spróbuj za moment.';
    return 'Nie udało się zalogować. Spróbuj ponownie.';
  }
  if (error instanceof TypeError) return 'Brak połączenia z serwerem. Sprawdź internet.';
  if (error instanceof Error) return error.message;
  return 'Nie udało się zalogować. Spróbuj ponownie.';
}

export function LoginScreen() {
  const { signIn } = useAuth();
  const insets = useSafeAreaInsets();
  const { width } = useWindowDimensions();
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  // Animacja wejścia: panorama „wyrasta”, a arkusz logowania wjeżdża od dołu.
  const rise = useRef(new Animated.Value(0)).current;
  const sheet = useRef(new Animated.Value(0)).current;
  useEffect(() => {
    Animated.sequence([
      Animated.timing(rise, { toValue: 1, duration: 700, useNativeDriver: true }),
      Animated.spring(sheet, { toValue: 1, friction: 8, useNativeDriver: true }),
    ]).start();
  }, [rise, sheet]);

  const panoramaHeight = (width * PANORAMA_HEIGHT) / PANORAMA_WIDTH;

  async function onGooglePress() {
    setError(null);
    setLoading(true);
    try {
      await signIn();
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setLoading(false);
    }
  }

  return (
    <View style={styles.screen}>
      <View style={[styles.logo, { marginTop: insets.top + 24 }]}>
        <Image source={require('../../assets/logo.png')} style={styles.logoMark} accessibilityIgnoresInvertColors />
        <View>
          <Text style={styles.logoTitle}>Plomba</Text>
          <Text style={styles.logoSubtitle}>Warszawska</Text>
        </View>
      </View>

      <Animated.View
        style={{
          opacity: rise,
          transform: [{ translateY: rise.interpolate({ inputRange: [0, 1], outputRange: [60, 0] }) }],
        }}
      >
        <SvgXml xml={panoramaSvg} width={width} height={panoramaHeight} />
      </Animated.View>

      <Animated.View
        style={[
          styles.sheet,
          { paddingBottom: insets.bottom + 24 },
          { transform: [{ translateY: sheet.interpolate({ inputRange: [0, 1], outputRange: [400, 0] }) }] },
        ]}
      >
        <Text style={styles.title}>Witaj w Plombie</Text>
        <Text style={styles.subtitle}>
          Zgłaszaj drobne uszczerbki w Warszawie i głosuj, które miejsca zasługują na artystyczną plombę.
        </Text>
        <GoogleButton onPress={onGooglePress} loading={loading} />
        {error ? (
          <Text accessibilityRole="alert" style={styles.error}>
            {error}
          </Text>
        ) : null}
      </Animated.View>
    </View>
  );
}

const styles = StyleSheet.create({
  screen: { flex: 1, backgroundColor: colors.orange19115, justifyContent: 'flex-end' },
  logo: { position: 'absolute', top: 0, left: 29, flexDirection: 'row', alignItems: 'center', gap: 12 },
  logoMark: { width: 88, height: 88 },
  logoTitle: { fontSize: 30, fontWeight: '700', color: colors.purpleNight, lineHeight: 34 },
  logoSubtitle: { fontSize: 13, fontWeight: '600', color: colors.purpleNight },
  sheet: {
    backgroundColor: colors.white,
    borderTopLeftRadius: 28,
    borderTopRightRadius: 28,
    paddingHorizontal: 24,
    paddingTop: 32,
    gap: 16,
    marginTop: -14,
  },
  title: { fontSize: 24, fontWeight: '700', color: colors.black },
  subtitle: { fontSize: 15, lineHeight: 21, color: colors.gray600, marginBottom: 8 },
  error: { fontSize: 14, color: colors.error, textAlign: 'center' },
});
