import type { ReactNode } from 'react';

/** Full-screen message, used when the user cannot enter the panel. */
export function MessagePage({ title, children }: { title: string; children: ReactNode }) {
  return (
    <div className="screen">
      <div className="card">
        <h1>{title}</h1>
        {children}
      </div>
    </div>
  );
}
