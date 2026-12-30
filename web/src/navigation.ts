import type { Role } from './api/client';

export type PanelRole = Exclude<Role, 'CITIZEN'>;

export const ROLE_LABEL: Record<Role, string> = {
  CITIZEN: 'Mieszkaniec',
  MANAGER: 'Zarządca przestrzeni',
  ADMIN: 'Administrator',
};

export type Section = { path: string; label: string; description: string };

/** Pages of each role (ADR 1). The menu, the routes and the start page all come from this list. */
export const SECTIONS: Record<PanelRole, [Section, ...Section[]]> = {
  ADMIN: [
    {
      path: '/admin/reports',
      label: 'Weryfikacja zgłoszeń',
      description: 'Tu pojawią się zgłoszenia, które przekroczyły próg głosów i czekają na sprawdzenie.',
    },
    {
      path: '/admin/users',
      label: 'Użytkownicy',
      description: 'Tu pojawi się lista użytkowników i ich role.',
    },
  ],
  MANAGER: [
    {
      path: '/manager/spaces',
      label: 'Miejsca',
      description: 'Tu pojawią się miejsca, które można otworzyć na propozycje, i dozwolone w nich działania.',
    },
    {
      path: '/manager/proposals',
      label: 'Zgody na projekty',
      description: 'Tu pojawią się propozycje projektów czekające na decyzję.',
    },
  ],
};

export function isPanelRole(role: Role): role is PanelRole {
  return role !== 'CITIZEN';
}
