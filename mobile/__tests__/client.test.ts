import { beforeEach, expect, jest, test } from '@jest/globals';
import { ApiError, getMe, loginWithGoogle, logout, refreshTokens } from '../src/api/client';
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
