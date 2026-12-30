import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import type { ReactNode } from 'react';
import { getMe, isSessionEnded, loginWithGoogle, logout, setSessionEndedHandler, type Me } from '../api/client';
import { googleSignOut } from './google';
import { tokenStore } from './tokenStore';

type AuthState = {
  user: Me | null;
  /** `failed`: there is a saved session, but the server could not confirm it. */
  status: 'restoring' | 'failed' | 'ready';
  restore: () => Promise<void>;
  signIn: (googleIdToken: string) => Promise<void>;
  signOut: () => Promise<void>;
};

const AuthContext = createContext<AuthState | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<Me | null>(null);
  const [status, setStatus] = useState<AuthState['status']>('restoring');

  const restore = useCallback(async () => {
    setStatus('restoring');
    try {
      if (tokenStore.getRefresh()) setUser(await getMe());
      setStatus('ready');
    } catch (error) {
      setStatus(isSessionEnded(error) ? 'ready' : 'failed');
    }
  }, []);

  useEffect(() => {
    setSessionEndedHandler(() => setUser(null));
    void restore();
  }, [restore]);

  const signIn = useCallback(async (googleIdToken: string) => {
    await loginWithGoogle(googleIdToken);
    setUser(await getMe());
  }, []);

  const signOut = useCallback(async () => {
    googleSignOut();
    await logout();
    setUser(null);
    setStatus('ready');
  }, []);

  const value = useMemo(
    () => ({ user, status, restore, signIn, signOut }),
    [user, status, restore, signIn, signOut],
  );
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthState {
  const context = useContext(AuthContext);
  if (!context) throw new Error('useAuth must be used inside AuthProvider');
  return context;
}
