const REFRESH_KEY = 'plomba.refreshToken';

// Access token (15 min) only in memory. Refresh token in sessionStorage: it survives a page reload,
// every tab has its own session, and closing the tab removes it.
let accessToken: string | null = null;

export const tokenStore = {
  getAccess: () => accessToken,
  getRefresh: () => sessionStorage.getItem(REFRESH_KEY),
  save(tokens: { accessToken: string; refreshToken: string }): void {
    accessToken = tokens.accessToken;
    sessionStorage.setItem(REFRESH_KEY, tokens.refreshToken);
  },
  clear(): void {
    accessToken = null;
    sessionStorage.removeItem(REFRESH_KEY);
  },
};
