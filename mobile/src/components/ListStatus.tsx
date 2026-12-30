import { ActivityIndicator, Pressable, StyleSheet, Text, View } from 'react-native';
import { colors } from '../theme';

type Props = { loading: boolean; error: string | null; empty: string | null; onRetry: () => void };

/** Stan listy: ładowanie, błąd z ponowieniem albo pusta lista. */
export function ListStatus({ loading, error, empty, onRetry }: Props) {
  if (loading) return <ActivityIndicator style={styles.box} color={colors.purpleNight} />;
  if (error) {
    return (
      <View style={styles.box}>
        <Text accessibilityRole="alert" style={styles.error}>
          {error}
        </Text>
        <Pressable accessibilityRole="button" onPress={onRetry} style={styles.retry}>
          <Text style={styles.retryText}>Spróbuj ponownie</Text>
        </Pressable>
      </View>
    );
  }
  return empty ? <Text style={[styles.box, styles.empty]}>{empty}</Text> : null;
}

const styles = StyleSheet.create({
  box: { paddingVertical: 24, alignItems: 'center' },
  error: { fontSize: 15, color: colors.error, textAlign: 'center' },
  retry: { minHeight: 44, justifyContent: 'center' },
  retryText: { fontSize: 16, fontWeight: '600', color: colors.purpleNight },
  empty: { fontSize: 15, lineHeight: 21, color: colors.gray600, textAlign: 'center' },
});
