import { beforeEach, expect, jest, test } from '@jest/globals';
import { ApiError, createProposal, getMe, getOpenSpaces, loginWithGoogle, logout, refreshTokens } from '../src/api/client';
import { tokenStore } from '../src/auth/tokenStore';

jest.mock('../src/auth/tokenStore', () => {
  let access: string | null = null;
  let refresh: string | null = null;
  return {
    tokenStore: {
      getAccess: jest.fn(() => access),
      setAccess: jest.fn((t: string | null) => {
        access = t;
      }),
      getRefresh: jest.fn(async () => refresh),
      setRefresh: jest.fn(async (t: string) => {
        refresh = t;
      }),
      clear: jest.fn(async () => {
        access = null;
        refresh = null;
      }),
    },
  };
});

const fetchMock = jest.fn<typeof fetch>();
globalThis.fetch = fetchMock as unknown as typeof fetch;

function json(status: number, body: unknown): Response {
  return {
    ok: status >= 200 && status < 300,
    status,
    json: async () => body,
  } as Response;
}

const tokens = (n: number) => ({
  accessToken: `access-${n}`,
  refreshToken: `refresh-${n}`,
  expiresIn: 900,
  tokenType: 'Bearer',
});
const me = { id: '1', email: 'ola@example.com', name: 'Ola', role: 'CITIZEN' };

beforeEach(async () => {
  fetchMock.mockReset();
  await tokenStore.clear();
});

test('logowanie Google zapisuje access token w pamięci i refresh token w magazynie', async () => {
  fetchMock.mockResolvedValueOnce(json(200, tokens(1)));

  await loginWithGoogle('google-id-token');

  expect(fetchMock).toHaveBeenCalledWith(
    expect.stringContaining('/api/auth/google'),
    expect.objectContaining({ method: 'POST', body: JSON.stringify({ idToken: 'google-id-token' }) }),
  );
  expect(tokenStore.getAccess()).toBe('access-1');
  expect(await tokenStore.getRefresh()).toBe('refresh-1');
});

test('przy wygasłym access tokenie odświeża tokeny i ponawia GET /api/me', async () => {
  tokenStore.setAccess('access-1');
  await tokenStore.setRefresh('refresh-1');
  fetchMock
    .mockResolvedValueOnce(json(401, { status: 401, code: 'INVALID_ACCESS_TOKEN' }))
    .mockResolvedValueOnce(json(200, tokens(2)))
    .mockResolvedValueOnce(json(200, me));

  await expect(getMe()).resolves.toEqual(me);

  expect(fetchMock.mock.calls[1][1]?.body).toBe(JSON.stringify({ refreshToken: 'refresh-1' }));
  expect((fetchMock.mock.calls[2][1]?.headers as Record<string, string>).Authorization).toBe('Bearer access-2');
  expect(await tokenStore.getRefresh()).toBe('refresh-2');
});

test('wygasły refresh token kończy sesję i czyści tokeny', async () => {
  await tokenStore.setRefresh('refresh-old');
  fetchMock.mockResolvedValueOnce(json(401, { status: 401, code: 'REFRESH_TOKEN_EXPIRED' }));

  await expect(refreshTokens()).rejects.toMatchObject({ code: 'REFRESH_TOKEN_EXPIRED' });
  expect(await tokenStore.getRefresh()).toBeNull();
});

test('błąd odczytuje kod z application/problem+json', async () => {
  fetchMock.mockResolvedValueOnce(json(401, { status: 401, code: 'INVALID_GOOGLE_TOKEN', detail: 'Invalid' }));

  const error = await loginWithGoogle('zly').catch((e: unknown) => e);

  expect(error).toBeInstanceOf(ApiError);
  expect(error).toMatchObject({ status: 401, code: 'INVALID_GOOGLE_TOKEN' });
});

test('wylogowanie unieważnia refresh token na serwerze i czyści go lokalnie', async () => {
  await tokenStore.setRefresh('refresh-1');
  fetchMock.mockResolvedValueOnce({ ok: true, status: 204, json: async () => undefined } as Response);

  await logout();

  expect(fetchMock).toHaveBeenCalledWith(
    expect.stringContaining('/api/auth/logout'),
    expect.objectContaining({ body: JSON.stringify({ refreshToken: 'refresh-1' }) }),
  );
  expect(await tokenStore.getRefresh()).toBeNull();
});

test('lista przestrzeni prosi tylko o miejsca otwarte na propozycje', async () => {
  tokenStore.setAccess('access-1');
  const page = { content: [], page: 1, size: 20, totalElements: 0, totalPages: 0 };
  fetchMock.mockResolvedValueOnce(json(200, page));

  await expect(getOpenSpaces(1)).resolves.toEqual(page);

  expect(fetchMock).toHaveBeenCalledWith(
    expect.stringContaining('/api/reports?status=OPEN_FOR_PROPOSALS&page=1&size=20'),
    expect.objectContaining({ method: 'GET', body: undefined }),
  );
});

test('propozycja po odświeżeniu tokenu jest wysyłana ponownie z tą samą treścią', async () => {
  tokenStore.setAccess('access-1');
  await tokenStore.setRefresh('refresh-1');
  const proposal = { title: 'Mural', description: 'Ptaki' };
  fetchMock
    .mockResolvedValueOnce(json(401, { status: 401, code: 'INVALID_ACCESS_TOKEN' }))
    .mockResolvedValueOnce(json(200, tokens(2)))
    .mockResolvedValueOnce(json(201, { id: 'p1', ...proposal }));

  await expect(createProposal('r1', proposal)).resolves.toMatchObject({ id: 'p1' });

  const [url, init] = fetchMock.mock.calls[2];
  expect(url).toContain('/api/reports/r1/proposals');
  expect(init).toMatchObject({ method: 'POST', body: JSON.stringify(proposal) });
  expect((init?.headers as Record<string, string>).Authorization).toBe('Bearer access-2');
});

test('zamknięte miejsce zwraca kod REPORT_NOT_OPEN_FOR_PROPOSALS', async () => {
  tokenStore.setAccess('access-1');
  fetchMock.mockResolvedValueOnce(json(409, { status: 409, code: 'REPORT_NOT_OPEN_FOR_PROPOSALS' }));

  await expect(createProposal('r1', { title: 'Mural', description: 'Ptaki' })).rejects.toMatchObject({
    status: 409,
    code: 'REPORT_NOT_OPEN_FOR_PROPOSALS',
  });
});
