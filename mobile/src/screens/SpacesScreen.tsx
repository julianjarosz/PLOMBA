import { FlatList, Pressable, StyleSheet, Text, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { getOpenSpaces, type Report } from '../api/client';
import { usePagedList } from '../api/usePagedList';
import { ListStatus } from '../components/ListStatus';
import { ScreenHeader } from '../components/ScreenHeader';
import { colors } from '../theme';

type Props = { onBack: () => void; onOpen: (space: Report) => void };

/** Miejsca, do których można zgłosić projekt (WF-A1). */
export function SpacesScreen({ onBack, onOpen }: Props) {
  const insets = useSafeAreaInsets();
  const { items, loading, error, refresh, loadMore } = usePagedList(getOpenSpaces);

  return (
    <View style={styles.screen}>
      <ScreenHeader title="Przestrzenie do zagospodarowania" onBack={onBack} />
      <FlatList
        data={items}
        keyExtractor={(space) => space.id}
        contentContainerStyle={[styles.list, { paddingBottom: insets.bottom + 24 }]}
        refreshing={loading && items.length > 0}
        onRefresh={refresh}
        onEndReached={loadMore}
        renderItem={({ item }) => (
          <Pressable
            accessibilityRole="button"
            onPress={() => onOpen(item)}
            style={({ pressed }) => [styles.card, pressed && styles.pressed]}
          >
            <Text style={styles.district}>{item.district ?? 'Warszawa'}</Text>
            <Text style={styles.description} numberOfLines={3}>
              {item.description}
            </Text>
            <Text style={styles.link}>Zobacz i zaproponuj projekt</Text>
          </Pressable>
        )}
        ListFooterComponent={
          <ListStatus
            loading={loading && items.length === 0}
            error={error}
            empty={items.length === 0 ? 'Teraz żadne miejsce nie czeka na projekt. Zajrzyj tu później.' : null}
            onRetry={refresh}
          />
        }
      />
    </View>
  );
}

const styles = StyleSheet.create({
  screen: { flex: 1, backgroundColor: colors.white },
  list: { paddingHorizontal: 24, paddingTop: 8, gap: 12 },
  card: { borderWidth: 1, borderColor: colors.gray200, borderRadius: 16, padding: 16, gap: 6 },
  pressed: { opacity: 0.7 },
  district: { fontSize: 13, color: colors.gray600 },
  description: { fontSize: 17, lineHeight: 23, color: colors.black },
  link: { fontSize: 15, fontWeight: '600', color: colors.purpleNight, marginTop: 4 },
});
