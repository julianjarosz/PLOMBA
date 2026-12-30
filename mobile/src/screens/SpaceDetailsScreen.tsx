import { useCallback } from 'react';
import { KeyboardAvoidingView, Linking, Platform, Pressable, ScrollView, StyleSheet, Text, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { getProposals, type ProposalStatus, type Report } from '../api/client';
import { usePagedList } from '../api/usePagedList';
import { useAuth } from '../auth/AuthContext';
import { ListStatus } from '../components/ListStatus';
import { ProposalForm } from '../components/ProposalForm';
import { ScreenHeader } from '../components/ScreenHeader';
import { colors } from '../theme';

const STATUS_LABEL: Record<ProposalStatus, string> = {
  PENDING: 'Czeka na decyzję',
  ACCEPTED: 'Zaakceptowana',
  REJECTED: 'Odrzucona',
  WITHDRAWN: 'Wycofana',
  AWAITING_VERIFICATION: 'Czeka na odbiór',
  COMPLETED: 'Zrealizowana',
};

export function SpaceDetailsScreen({ space, onBack }: { space: Report; onBack: () => void }) {
  const insets = useSafeAreaInsets();
  const { user } = useAuth();
  const load = useCallback((page: number) => getProposals(space.id, page), [space.id]);
  const { items, loading, error, hasMore, refresh, loadMore } = usePagedList(load);

  function openMap() {
    const place = `${space.latitude},${space.longitude}`;
    Linking.openURL(`https://www.google.com/maps/search/?api=1&query=${place}`).catch(() => {});
  }

  return (
    <KeyboardAvoidingView style={styles.screen} behavior={Platform.OS === 'ios' ? 'padding' : undefined}>
      <ScreenHeader title={space.district ?? 'Warszawa'} onBack={onBack} />
      <ScrollView
        keyboardShouldPersistTaps="handled"
        contentContainerStyle={[styles.content, { paddingBottom: insets.bottom + 24 }]}
      >
        <Text style={styles.description}>{space.description}</Text>
        <Pressable accessibilityRole="link" onPress={openMap} style={styles.map}>
          <Text style={styles.link}>Pokaż na mapie</Text>
        </Pressable>

        <ProposalForm reportId={space.id} onCreated={refresh} />

        <Text accessibilityRole="header" style={styles.section}>
          Zgłoszone propozycje
        </Text>
        {items.map((proposal) => (
          <View key={proposal.id} style={styles.card}>
            <Text style={styles.cardTitle}>{proposal.title}</Text>
            <Text style={styles.cardText}>{proposal.description}</Text>
            <Text style={styles.cardStatus}>
              {proposal.authorId === user?.id ? 'Twoja propozycja · ' : ''}
              {STATUS_LABEL[proposal.status]}
            </Text>
          </View>
        ))}
        <ListStatus
          loading={loading}
          error={error}
          empty={items.length === 0 ? 'Nikt jeszcze nie zgłosił projektu. Twój może być pierwszy.' : null}
          onRetry={refresh}
        />
        {hasMore && !loading && !error ? (
          <Pressable accessibilityRole="button" onPress={loadMore} style={styles.map}>
            <Text style={styles.link}>Pokaż więcej</Text>
          </Pressable>
        ) : null}
      </ScrollView>
    </KeyboardAvoidingView>
  );
}

const styles = StyleSheet.create({
  screen: { flex: 1, backgroundColor: colors.white },
  content: { paddingHorizontal: 24, gap: 12 },
  description: { fontSize: 17, lineHeight: 24, color: colors.black },
  map: { minHeight: 44, justifyContent: 'center', alignSelf: 'flex-start' },
  link: { fontSize: 16, fontWeight: '600', color: colors.purpleNight },
  section: { fontSize: 20, fontWeight: '700', color: colors.black, marginTop: 16 },
  card: { borderWidth: 1, borderColor: colors.gray200, borderRadius: 16, padding: 16, gap: 6 },
  cardTitle: { fontSize: 17, fontWeight: '600', color: colors.black },
  cardText: { fontSize: 15, lineHeight: 21, color: colors.black },
  cardStatus: { fontSize: 13, color: colors.gray600 },
});
