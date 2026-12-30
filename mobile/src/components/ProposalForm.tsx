import { useState } from 'react';
import { ActivityIndicator, Pressable, StyleSheet, Text, TextInput, View } from 'react-native';
import { createProposal } from '../api/client';
import { errorMessage } from '../api/errorMessage';
import { colors } from '../theme';

/** Formularz propozycji zagospodarowania jednego miejsca (WF-A3). */
export function ProposalForm({ reportId, onCreated }: { reportId: string; onCreated: () => void }) {
  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [sending, setSending] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [sent, setSent] = useState(false);

  async function onSubmit() {
    setSent(false);
    if (!title.trim() || !description.trim()) {
      setError('Podaj tytuł i opis projektu.');
      return;
    }
    setError(null);
    setSending(true);
    try {
      await createProposal(reportId, { title: title.trim(), description: description.trim() });
      setTitle('');
      setDescription('');
      setSent(true);
      onCreated();
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setSending(false);
    }
  }

  return (
    <View style={styles.form}>
      <Text accessibilityRole="header" style={styles.heading}>
        Zaproponuj projekt
      </Text>
      <Text style={styles.label}>Tytuł</Text>
      <TextInput
        accessibilityLabel="Tytuł"
        value={title}
        onChangeText={setTitle}
        editable={!sending}
        placeholder="Np. Mural z ptakami"
        placeholderTextColor={colors.gray600}
        style={styles.input}
      />
      <Text style={styles.label}>Opis</Text>
      <TextInput
        accessibilityLabel="Opis"
        value={description}
        onChangeText={setDescription}
        editable={!sending}
        multiline
        placeholder="Co chcesz zrobić i jak to będzie wyglądać?"
        placeholderTextColor={colors.gray600}
        style={[styles.input, styles.multiline]}
      />
      {error ? (
        <Text accessibilityRole="alert" style={styles.error}>
          {error}
        </Text>
      ) : null}
      {sent ? (
        <Text accessibilityRole="alert" style={styles.sent}>
          Propozycja wysłana. Czeka na decyzję zarządcy.
        </Text>
      ) : null}
      <Pressable
        accessibilityRole="button"
        accessibilityLabel="Wyślij propozycję"
        onPress={onSubmit}
        disabled={sending}
        style={({ pressed }) => [styles.button, pressed && styles.pressed]}
      >
        {sending ? <ActivityIndicator color={colors.white} /> : <Text style={styles.buttonText}>Wyślij propozycję</Text>}
      </Pressable>
    </View>
  );
}

const styles = StyleSheet.create({
  form: { gap: 8 },
  heading: { fontSize: 20, fontWeight: '700', color: colors.black },
  label: { fontSize: 14, color: colors.gray600, marginTop: 4 },
  input: {
    minHeight: 48,
    borderWidth: 1,
    borderColor: colors.gray200,
    borderRadius: 12,
    paddingHorizontal: 14,
    paddingVertical: 12,
    fontSize: 16,
    color: colors.black,
  },
  multiline: { minHeight: 112, textAlignVertical: 'top' },
  error: { fontSize: 14, color: colors.error },
  sent: { fontSize: 14, fontWeight: '600', color: colors.purpleNight },
  button: {
    marginTop: 8,
    height: 52,
    borderRadius: 14,
    backgroundColor: colors.black,
    alignItems: 'center',
    justifyContent: 'center',
  },
  pressed: { opacity: 0.85 },
  buttonText: { color: colors.white, fontSize: 16, fontWeight: '600' },
});
