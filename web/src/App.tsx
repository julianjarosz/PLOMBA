import { Link, Navigate, Route, Routes, useLocation } from 'react-router';
import { useAuth } from './auth/AuthContext';
import { Layout } from './components/Layout';
import { isPanelRole, SECTIONS, type PanelRole, type Section } from './navigation';
import { LoginPage } from './pages/LoginPage';
import { MessagePage } from './pages/MessagePage';

const ALL_SECTIONS = (Object.keys(SECTIONS) as PanelRole[]).flatMap((role) =>
  SECTIONS[role].map((section) => ({ role, section })),
);

function SectionPage({ section }: { section: Section }) {
  return (
    <>
      <h1>{section.label}</h1>
      <p className="empty">{section.description}</p>
    </>
  );
}

function ForbiddenPage({ home }: { home: string }) {
  return (
    <>
      <h1>Brak dostępu</h1>
      <p>Twoja rola nie ma dostępu do tej strony.</p>
      <Link to={home}>Wróć do panelu</Link>
    </>
  );
}

/**
 * Hiding pages here is only for convenience. The API must check the role on every request.
 */
export function App() {
  const { user, status, restore, signOut } = useAuth();
  const { pathname } = useLocation();

  if (status === 'restoring') {
    return (
      <div className="screen">
        <p role="status">Wczytuję…</p>
      </div>
    );
  }
  if (status === 'failed') {
    return (
      <MessagePage title="Nie udało się połączyć">
        <p>Serwer nie odpowiada. Twoja sesja jest zachowana.</p>
        <button type="button" onClick={() => void restore()}>
          Spróbuj ponownie
        </button>
      </MessagePage>
    );
  }
  // The address stays the same, so after sign-in the user lands on the page they opened.
  if (!user) return <LoginPage />;

  const { role } = user;
  if (!isPanelRole(role)) {
    return (
      <MessagePage title="Brak dostępu">
        <p>
          Konto {user.email} nie ma dostępu do panelu. Panel jest dla administratorów i zarządców przestrzeni.
          Zgłoszenia i propozycje dodasz w aplikacji mobilnej.
        </p>
        <button type="button" onClick={() => void signOut()}>
          Wyloguj się
        </button>
      </MessagePage>
    );
  }

  const home = SECTIONS[role][0].path;
  return (
    <Routes>
      <Route path="/" element={<Navigate to={home} replace />} />
      <Route element={<Layout user={user} role={role} />}>
        {ALL_SECTIONS.map(({ role: allowed, section }) => (
          <Route
            key={section.path}
            path={section.path}
            element={role === allowed ? <SectionPage section={section} /> : <ForbiddenPage home={home} />}
          />
        ))}
        <Route
          path="*"
          element={
            <>
              <h1>Nie ma takiej strony</h1>
              <p>Adres {pathname} nie istnieje.</p>
              <Link to={home}>Wróć do panelu</Link>
            </>
          }
        />
      </Route>
    </Routes>
  );
}
