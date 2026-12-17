// W przeglądarce pokazujemy sam ekran; logowanie Google działa w aplikacji na telefonie.
export async function getGoogleIdToken(): Promise<string | null> {
  throw new Error('Logowanie przez Google działa w aplikacji na telefonie.');
}

export async function googleSignOut(): Promise<void> {}
