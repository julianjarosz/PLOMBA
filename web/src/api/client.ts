import { tokenStore } from '../auth/tokenStore';

// Contract: contracts/openapi.yaml

export type Role = 'CITIZEN' | 'MANAGER' | 'ADMIN';

export type Me = {
  id: string;
  email: string;
  name: string | null;
  role: Role;
};

type AuthTokens = {
  accessToken: string;
  refreshToken: string;
  expiresIn: number;
  tokenType: 'Bearer';
};

/** API error in the application/problem+json format. React to `code`, not to `detail`. */
export class ApiError extends Error {
  readonly status: number;
  readonly code: string;

  constructor(status: number, code: string, message: string) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.code = code;
  }
}

/** Codes after which the session cannot be extended and the user has to sign in again. */
const SESSION_ENDED = new Set([
  'INVALID_REFRESH_TOKEN',
  'REFRESH_TOKEN_EXPIRED',
  'USER_NOT_FOUND',
  'TOKEN_REQUIRED',
]);

export function isSessionEnded(error: unknown): boolean {
  return error instanceof ApiError && SESSION_ENDED.has(error.code);
}

let onSessionEnded: () => void = () => {};

/** AuthProvider uses this to return to the login page when any request ends the session. */
export function setSessionEndedHandler(handler: () => void): void {
  onSessionEnded = handler;
}

function endSession(): void {
  tokenStore.clear();
  onSessionEnded();
}

async function toApiError(res: Response): Promise<ApiError> {
  let code = res.status === 401 ? 'AUTHENTICATION_REQUIRED' : 'INTERNAL_ERROR';
  let detail = `HTTP ${res.status}`;
  try {
    const body = await res.json();
    if (typeof body?.code === 'string') code = body.code;
    if (typeof body?.detail === 'string') detail = body.detail;
  } catch {
    // response without a JSON body
  }
  return new ApiError(res.status, code, detail);
}

async function postAuth(path: string, body: unknown): Promise<Response> {
  const res = await fetch(`/api/auth/${path}`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', Accept: 'application/json' },
    body: JSON.stringify(body),
  });
  if (!res.ok) throw await toApiError(res);
  return res;
}

/** POST /api/auth/google: exchanges a Google ID token for Plomba tokens. */
export async function loginWithGoogle(idToken: string): Promise<void> {
  const res = await postAuth('google', { idToken });
  tokenStore.save((await res.json()) as AuthTokens);
}

let refreshInFlight: Promise<void> | null = null;

/** The old refresh token stops working, so parallel calls wait for a single refresh. */
function refreshTokens(): Promise<void> {
  refreshInFlight ??= (async () => {
    try {
      const refreshToken = tokenStore.getRefresh();
      if (!refreshToken) throw new ApiError(401, 'TOKEN_REQUIRED', 'No refresh token');
      const res = await postAuth('refresh', { refreshToken });
      tokenStore.save((await res.json()) as AuthTokens);
    } catch (error) {
      if (isSessionEnded(error)) endSession();
      throw error;
    }
  })().finally(() => {
    refreshInFlight = null;
  });
  return refreshInFlight;
}

/** Request with the access token. An expired token is refreshed once and the request repeated. */
export async function apiRequest<T>(path: string, init: { method?: string; body?: unknown } = {}): Promise<T> {
  if (!tokenStore.getAccess()) await refreshTokens();

  const send = () =>
    fetch(path, {
      method: init.method ?? 'GET',
      headers: {
        Accept: 'application/json',
        Authorization: `Bearer ${tokenStore.getAccess()}`,
        ...(init.body === undefined ? {} : { 'Content-Type': 'application/json' }),
      },
      body: init.body === undefined ? undefined : JSON.stringify(init.body),
    });

  let res = await send();
  let error = res.ok ? null : await toApiError(res);
  if (error?.code === 'INVALID_ACCESS_TOKEN' || error?.code === 'AUTHENTICATION_REQUIRED') {
    await refreshTokens();
    res = await send();
    error = res.ok ? null : await toApiError(res);
  }
  if (error) {
    if (isSessionEnded(error)) endSession();
    throw error;
  }
  return (res.status === 204 ? undefined : await res.json()) as T;
}

/** GET /api/me: the signed-in user with the current role from the database. */
export function getMe(): Promise<Me> {
  return apiRequest<Me>('/api/me');
}

/** POST /api/auth/logout: revokes the refresh token. Local tokens are always removed. */
export async function logout(): Promise<void> {
  const refreshToken = tokenStore.getRefresh();
  tokenStore.clear();
  if (!refreshToken) return;
  try {
    await postAuth('logout', { refreshToken });
  } catch {
    // server unavailable, the user is signed out locally anyway
  }
}
