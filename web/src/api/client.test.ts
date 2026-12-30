import { beforeEach, expect, test, vi } from 'vitest';
import { tokenStore } from '../auth/tokenStore';
import { apiRequest } from './client';

const json = (body: unknown, status = 200) => new Response(JSON.stringify(body), { status });

beforeEach(() => tokenStore.clear());

test('parallel requests with an expired token share one refresh', async () => {
  tokenStore.save({ accessToken: 'old', refreshToken: 'r1' });
  const fetchMock = vi.fn(async (url: string, init: RequestInit) => {
    if (url === '/api/auth/refresh') return json({ accessToken: 'new', refreshToken: 'r2' });
    const { Authorization } = init.headers as Record<string, string>;
    return Authorization === 'Bearer new' ? json({ ok: true }) : json({ code: 'INVALID_ACCESS_TOKEN' }, 401);
  });
  vi.stubGlobal('fetch', fetchMock);

  await Promise.all([apiRequest('/api/a'), apiRequest('/api/b')]);

  expect(fetchMock.mock.calls.filter(([url]) => url === '/api/auth/refresh')).toHaveLength(1);
  expect(tokenStore.getRefresh()).toBe('r2');
});

test('a 403 is reported without a refresh and keeps the session', async () => {
  tokenStore.save({ accessToken: 'a1', refreshToken: 'r1' });
  const fetchMock = vi.fn(async () => json({ code: 'ACCESS_DENIED' }, 403));
  vi.stubGlobal('fetch', fetchMock);

  await expect(apiRequest('/api/admin/x')).rejects.toMatchObject({ status: 403, code: 'ACCESS_DENIED' });
  expect(fetchMock).toHaveBeenCalledTimes(1);
  expect(tokenStore.getRefresh()).toBe('r1');
});
