import { API_URL } from '../config';
import { tokenStore } from '../auth/tokenStore';

// Kontrakt: contracts/openapi.yaml

export type Role = 'CITIZEN' | 'MANAGER' | 'ADMIN';

export type AuthTokens = {
  accessToken: string;
  refreshToken: string;
  expiresIn: number;
  tokenType: 'Bearer';
};

export type Me = {
  id: string;
  email: string;
  name: string | null;
  role: Role;
};

export type ReportStatus =
  | 'PUBLISHED'
  | 'OPEN_FOR_PROPOSALS'
  | 'REJECTED'
  | 'AWAITING_REALIZATION'
  | 'AWAITING_VERIFICATION'
  | 'COMPLETED';

export type Report = {
  id: string;
  authorId: string | null;
  description: string;
  latitude: number;
  longitude: number;
  district: string | null;
  status: ReportStatus;
  createdAt: string;
  updatedAt: string;
  photoKeys: string[];
};

export type ProposalStatus =
  | 'PENDING'
  | 'ACCEPTED'
  | 'REJECTED'
  | 'WITHDRAWN'
  | 'AWAITING_VERIFICATION'
  | 'COMPLETED';

export type Proposal = {
  id: string;
  reportId: string;
  authorId: string | null;
  title: string;
  description: string;
  status: ProposalStatus;
  createdAt: string;
  updatedAt: string;
};

export type Page<T> = {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
};

/** Błąd API w formacie application/problem+json. Front reaguje na `code`, nie na `detail`. */
export class ApiError extends Error {
  constructor(
    readonly status: number,
    readonly code: string,
    message: string,
  ) {
    super(message);
    this.name = 'ApiError';
  }
}

/** Kody, po których sesji nie da się już przedłużyć – trzeba zalogować się ponownie. */
const SESSION_ENDED = new Set([
  'INVALID_REFRESH_TOKEN',
  'REFRESH_TOKEN_EXPIRED',
  'USER_NOT_FOUND',
  'TOKEN_REQUIRED',
]);

export function isSessionEnded(error: unknown): boolean {
  return error instanceof ApiError && SESSION_ENDED.has(error.code);
}

async function toApiError(res: Response): Promise<ApiError> {
  let code = res.status === 401 ? 'AUTHENTICATION_REQUIRED' : 'INTERNAL_ERROR';
  let detail = `HTTP ${res.status}`;
  try {
    const body = await res.json();
    if (typeof body?.code === 'string') code = body.code;
    if (typeof body?.detail === 'string') detail = body.detail;
  } catch {
    // odpowiedź bez treści JSON
  }
  return new ApiError(res.status, code, detail);
}

async function postJson<T>(path: string, body: unknown): Promise<T> {
  const res = await fetch(`${API_URL}${path}`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', Accept: 'application/json' },
    body: JSON.stringify(body),
  });
  if (!res.ok) throw await toApiError(res);
  if (res.status === 204) return undefined as T;
  return (await res.json()) as T;
}

async function saveTokens(tokens: AuthTokens): Promise<void> {
  tokenStore.setAccess(tokens.accessToken);
  await tokenStore.setRefresh(tokens.refreshToken);
}

/** POST /api/auth/google – wymienia ID token Google na tokeny Plomby. */
export async function loginWithGoogle(idToken: string): Promise<void> {
  const tokens = await postJson<AuthTokens>('/api/auth/google', { idToken });
  await saveTokens(tokens);
}

let refreshInFlight: Promise<void> | null = null;

/**
 * POST /api/auth/refresh – nowa para tokenów. Stary refresh token przestaje działać,
 * więc równoległe wywołania czekają na jedno odświeżenie.
 */
export function refreshTokens(): Promise<void> {
  if (!refreshInFlight) {
    refreshInFlight = (async () => {
      const refreshToken = await tokenStore.getRefresh();
      if (!refreshToken) {
        throw new ApiError(401, 'TOKEN_REQUIRED', 'No refresh token');
      }
      try {
        await saveTokens(await postJson<AuthTokens>('/api/auth/refresh', { refreshToken }));
      } catch (error) {
        if (isSessionEnded(error)) await tokenStore.clear();
        throw error;
      }
    })().finally(() => {
      refreshInFlight = null;
    });
  }
  return refreshInFlight;
}

/** Zapytanie z access tokenem; przy wygasłym tokenie odświeża go raz i ponawia zapytanie. */
async function authorizedRequest<T>(path: string, body?: unknown): Promise<T> {
  if (!tokenStore.getAccess()) await refreshTokens();

  const send = () =>
    fetch(`${API_URL}${path}`, {
      method: body === undefined ? 'GET' : 'POST',
      headers: {
        Accept: 'application/json',
        Authorization: `Bearer ${tokenStore.getAccess()}`,
        ...(body === undefined ? {} : { 'Content-Type': 'application/json' }),
      },
      body: body === undefined ? undefined : JSON.stringify(body),
    });

  let res = await send();
  if (res.status === 401) {
    const error = await toApiError(res);
    if (error.code !== 'INVALID_ACCESS_TOKEN' && error.code !== 'AUTHENTICATION_REQUIRED') {
      if (isSessionEnded(error)) await tokenStore.clear();
      throw error;
    }
    await refreshTokens();
    res = await send();
  }
  if (!res.ok) {
    const error = await toApiError(res);
    if (isSessionEnded(error)) await tokenStore.clear();
    throw error;
  }
  return (await res.json()) as T;
}

export function authorizedGet<T>(path: string): Promise<T> {
  return authorizedRequest<T>(path);
}

/** GET /api/reports – miejsca, do których można zgłaszać projekty. */
export function getOpenSpaces(page: number): Promise<Page<Report>> {
  return authorizedGet(`/api/reports?status=OPEN_FOR_PROPOSALS&page=${page}&size=20`);
}

/** GET /api/reports/{id}/proposals – propozycje do miejsca, od najnowszej. */
export function getProposals(reportId: string, page: number): Promise<Page<Proposal>> {
  return authorizedGet(`/api/reports/${encodeURIComponent(reportId)}/proposals?page=${page}&size=20`);
}

/** POST /api/reports/{id}/proposals – nowa propozycja zagospodarowania. */
export function createProposal(
  reportId: string,
  proposal: { title: string; description: string },
): Promise<Proposal> {
  return authorizedRequest(`/api/reports/${encodeURIComponent(reportId)}/proposals`, proposal);
}

/** GET /api/me – zalogowany użytkownik. */
export function getMe(): Promise<Me> {
  return authorizedGet<Me>('/api/me');
}

/** POST /api/auth/logout – unieważnia refresh token. Lokalnie czyścimy tokeny zawsze. */
export async function logout(): Promise<void> {
  const refreshToken = await tokenStore.getRefresh();
  await tokenStore.clear();
  if (!refreshToken) return;
  try {
    await postJson<void>('/api/auth/logout', { refreshToken });
  } catch {
    // serwer niedostępny – lokalnie i tak jesteśmy wylogowani
  }
}
