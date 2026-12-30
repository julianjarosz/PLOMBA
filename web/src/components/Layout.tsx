import { NavLink, Outlet } from 'react-router';
import type { Me } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import logo from '../logo.png';
import { ROLE_LABEL, SECTIONS, type PanelRole } from '../navigation';

export function Layout({ user, role }: { user: Me; role: PanelRole }) {
  const { signOut } = useAuth();
  return (
    <div className="layout">
      <aside className="sidebar">
        <div className="brand">
          <img src={logo} alt="" />
          <span>
            <strong>Plomba</strong>
            Warszawska
          </span>
        </div>
        <nav aria-label="Menu główne">
          {SECTIONS[role].map(({ path, label }) => (
            <NavLink key={path} to={path}>
              {label}
            </NavLink>
          ))}
        </nav>
        <div className="account">
          <strong>{user.name ?? user.email}</strong>
          <span>{ROLE_LABEL[role]}</span>
          <button type="button" onClick={() => void signOut()}>
            Wyloguj się
          </button>
        </div>
      </aside>
      <main>
        <Outlet />
      </main>
    </div>
  );
}
