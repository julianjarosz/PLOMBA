import { useEffect, useRef, useState } from 'react';
import { errorMessage } from '../api/errorMessage';
import { useAuth } from '../auth/AuthContext';
import { renderGoogleButton } from '../auth/google';
import logo from '../logo.png';

export function LoginPage() {
  const { signIn } = useAuth();
  const button = useRef<HTMLDivElement>(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    async function onIdToken(idToken: string) {
      setError(null);
      setBusy(true);
      try {
        await signIn(idToken);
      } catch (e) {
        setError(errorMessage(e));
        setBusy(false);
      }
    }
    if (!button.current) return;
    renderGoogleButton(button.current, (idToken) => void onIdToken(idToken)).catch(() =>
      setError('Nie udało się wczytać logowania Google. Sprawdź internet i odśwież stronę.'),
    );
  }, [signIn]);

  return (
    <div className="screen">
      <div className="card">
        <img src={logo} alt="" className="card-logo" />
        <h1>Panel Plomby</h1>
        <p>Dla administratorów i zarządców przestrzeni.</p>
        <div ref={button} className="google" hidden={busy} />
        {busy && <p role="status">Loguję…</p>}
        {error && (
          <p role="alert" className="error">
            {error}
          </p>
        )}
      </div>
    </div>
  );
}
