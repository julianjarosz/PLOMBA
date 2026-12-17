import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import type { ReactNode } from 'react';
import { getMe, isSessionEnded, loginWithGoogle, logout, type Me } from '../api/client';
import { tokenStore } from './tokenStore';
import { getGoogleIdToken, googleSignOut } from './googleSignIn';

type AuthState = {
  user: Me | null;
  restoring: boolean;
  signIn: () => Promise<boolean>;
  signOut: () => Promise<void>;
};

const AuthContext = createContext<AuthState | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<Me | null>(null);
  const [restoring, setRestoring] = useState(true);

  // Po uruchomieniu aplikacji: jeśli jest zapisany refresh token, przywróć sesję.
  useEffect(() => {
    (async () => {
      try {
        if (await tokenStore.getRefresh()) setUser(await getMe());
      } catch (error) {
        if (isSessionEnded(error)) await tokenStore.clear();
      } finally {
        setRestoring(false);
      }
    })();
  }, []);

  /** Zwraca false, gdy użytkownik przerwał logowanie Google. */
  const signIn = useCallback(async () => {
    const idToken = await getGoogleIdToken();
    if (!idToken) return false;
    await loginWithGoogle(idToken);
    setUser(await getMe());
    return true;
  }, []);

  const signOut = useCallback(async () => {
    await logout();
    await googleSignOut();
    setUser(null);
  }, []);

  const value = useMemo(() => ({ user, restoring, signIn, signOut }), [user, restoring, signIn, signOut]);
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthState {
  const context = useContext(AuthContext);
  if (!context) throw new Error('useAuth must be used inside AuthProvider');
  return context;
}
