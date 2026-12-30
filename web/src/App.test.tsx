import { cleanup, render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router';
import { afterEach, beforeEach, expect, test, vi } from 'vitest';
import type { Role } from './api/client';
import { App } from './App';
import { AuthProvider } from './auth/AuthContext';
import { renderGoogleButton } from './auth/google';
import { tokenStore } from './auth/tokenStore';

vi.mock('./auth/google', () => ({
  renderGoogleButton: vi.fn(async () => {}),
  googleSignOut: vi.fn(),
}));

const json = (body: unknown, status = 200) => new Response(JSON.stringify(body), { status });
const tokens = { accessToken: 'a1', refreshToken: 'r1', expiresIn: 900, tokenType: 'Bearer' };

function mockApi(role: Role) {
  const fetchMock = vi.fn(async (url: string) => {
    if (url === '/api/me') return json({ id: '1', email: 'jan@example.org', name: 'Jan', role });
    if (url === '/api/auth/logout') return new Response(null, { status: 204 });
    return json(tokens);
  });
  vi.stubGlobal('fetch', fetchMock);
  return fetchMock;
}

function open(path: string) {
  render(
    <MemoryRouter initialEntries={[path]}>
      <AuthProvider>
        <App />
      </AuthProvider>
    </MemoryRouter>,
  );
}

const heading = (name: string) => screen.findByRole('heading', { name });

beforeEach(() => tokenStore.clear());
afterEach(cleanup);

test('without a session shows the login page and signs in with the Google token', async () => {
  const fetchMock = mockApi('ADMIN');
  open('/admin/users');
  await heading('Panel Plomby');
  expect(fetchMock).not.toHaveBeenCalled();

  vi.mocked(renderGoogleButton).mock.lastCall![1]('google-id-token');

  await heading('Użytkownicy');
  expect(fetchMock).toHaveBeenCalledWith(
    '/api/auth/google',
    expect.objectContaining({ body: JSON.stringify({ idToken: 'google-id-token' }) }),
  );
});

test.each([
  ['ADMIN', 'Weryfikacja zgłoszeń', 'Zgody na projekty'],
  ['MANAGER', 'Miejsca', 'Użytkownicy'],
] as const)('%s starts on their own page and sees only their menu', async (role, start, foreign) => {
  tokenStore.save(tokens);
  mockApi(role);
  open('/');
  await heading(start);
  expect(screen.queryByRole('link', { name: foreign })).toBeNull();
});

test.each([
  ['ADMIN', '/manager/proposals'],
  ['MANAGER', '/admin/users'],
] as const)('%s has no access to %s', async (role, path) => {
  tokenStore.save(tokens);
  mockApi(role);
  open(path);
  await heading('Brak dostępu');
});

test('CITIZEN cannot enter the panel and can sign out', async () => {
  tokenStore.save(tokens);
  const fetchMock = mockApi('CITIZEN');
  open('/admin/reports');
  await heading('Brak dostępu');
  expect(screen.queryByRole('navigation')).toBeNull();

  await userEvent.click(screen.getByRole('button', { name: 'Wyloguj się' }));

  await heading('Panel Plomby');
  expect(tokenStore.getRefresh()).toBeNull();
  expect(fetchMock).toHaveBeenCalledWith('/api/auth/logout', expect.anything());
});

test('keeps the session when the server is unavailable', async () => {
  tokenStore.save(tokens);
  vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('Failed to fetch')));
  open('/');
  await heading('Nie udało się połączyć');
  expect(tokenStore.getRefresh()).toBe('r1');

  mockApi('ADMIN');
  await userEvent.click(screen.getByRole('button', { name: 'Spróbuj ponownie' }));
  await heading('Weryfikacja zgłoszeń');
});

test('returns to the login page when the refresh token is no longer valid', async () => {
  tokenStore.save(tokens);
  vi.stubGlobal(
    'fetch',
    vi.fn(async (url: string) =>
      json({ code: url === '/api/me' ? 'INVALID_ACCESS_TOKEN' : 'INVALID_REFRESH_TOKEN' }, 401),
    ),
  );
  open('/');
  await heading('Panel Plomby');
  expect(tokenStore.getRefresh()).toBeNull();
});
