import { GOOGLE_CLIENT_ID } from '../config';

// Google Identity Services: https://developers.google.com/identity/gsi/web/reference/js-reference
type GoogleId = {
  initialize(config: { client_id: string; callback: (response: { credential: string }) => void }): void;
  renderButton(parent: HTMLElement, options: Record<string, string | number>): void;
  disableAutoSelect(): void;
};

declare global {
  interface Window {
    google?: { accounts: { id: GoogleId } };
  }
}

const SCRIPT_URL = 'https://accounts.google.com/gsi/client';

let loading: Promise<GoogleId> | null = null;
let onIdToken: (idToken: string) => void = () => {};

function loadGoogle(): Promise<GoogleId> {
  loading ??= new Promise<GoogleId>((resolve, reject) => {
    const script = document.createElement('script');
    script.src = SCRIPT_URL;
    script.async = true;
    script.onload = () => {
      const id = window.google?.accounts.id;
      if (!id) return reject(new Error('Google sign-in is not available'));
      // initialize() may run only once per page, so the current handler is read at call time.
      id.initialize({ client_id: GOOGLE_CLIENT_ID, callback: ({ credential }) => onIdToken(credential) });
      resolve(id);
    };
    script.onerror = () => {
      script.remove();
      reject(new Error('Google sign-in script did not load'));
    };
    document.head.append(script);
  }).catch((error: unknown) => {
    loading = null;
    throw error;
  });
  return loading;
}

/** Draws the official Google button. `handler` receives the ID token after sign-in. */
export async function renderGoogleButton(parent: HTMLElement, handler: (idToken: string) => void): Promise<void> {
  onIdToken = handler;
  const id = await loadGoogle();
  parent.replaceChildren();
  id.renderButton(parent, { theme: 'outline', size: 'large', text: 'signin_with', locale: 'pl', width: 320 });
}

export function googleSignOut(): void {
  window.google?.accounts.id.disableAutoSelect();
}
