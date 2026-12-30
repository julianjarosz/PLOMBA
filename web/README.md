# Plomba web panel

Panel for administrators (`ADMIN`) and space managers (`MANAGER`), see [ADR 1](../docs/architecture/adrs/0001-system-roles.md) and [ADR 4](../docs/architecture/adrs/0004-mobile-app-react-native-expo.md). React, TypeScript, Vite.

```bash
just install    # once, installs packages
just dev        # database + API
just panel      # panel on http://localhost:5173 (second terminal)
just test-web   # tests and type check
```

No configuration is needed. To change the API address or the Google client ID, copy `.env.example` to `.env.local`.

## How it works

- **API:** the panel calls `/api` on its own address. Locally Vite forwards it to `localhost:8080`, so CORS is not needed.
- **Session:** the access token is kept in memory and the refresh token in `sessionStorage`. The session survives a reload and ends when the tab is closed. Each tab signs in separately.
- **Roles:** pages and menu items of each role are listed in `src/navigation.ts`. This only hides pages, so the API must check the role on every request. `CITIZEN` sees "Brak dostępu".

## Google Cloud configuration

In **Google Cloud > APIs & Services > Credentials**, open the **web** OAuth client that is in `plomba.auth.google-client-ids` and add to **Authorized JavaScript origins**:

- `http://localhost`
- `http://localhost:5173`
- the production address, e.g. `https://139-99-100-8.sslip.io`

Redirect URIs are not needed.

## Getting a panel role locally

A new account is always `CITIZEN`. Sign in once, then change the role in the local database:

```bash
docker compose -f PLOMBA/plomba/compose.yaml exec postgres \
  psql -U plomba -d plomba -c "UPDATE users SET role = 'ADMIN' WHERE email = 'you@example.com'"
```

Reload the page to see the change.
