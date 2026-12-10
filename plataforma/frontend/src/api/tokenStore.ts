const SESSION_STORAGE_KEY = 'edufeed.auth.token';

let memoryToken: string | null = null;

export function getAuthToken(): string | null {
  if (memoryToken) {
    return memoryToken;
  }
  try {
    const stored = window.sessionStorage.getItem(SESSION_STORAGE_KEY);
    memoryToken = stored;
    return stored;
  } catch {
    return null;
  }
}

export function setAuthToken(token: string): void {
  memoryToken = token;
  try {
    window.sessionStorage.setItem(SESSION_STORAGE_KEY, token);
  } catch {
    // Ignora ambientes sem sessionStorage disponível
  }
}

export function clearAuthToken(): void {
  memoryToken = null;
  try {
    window.sessionStorage.removeItem(SESSION_STORAGE_KEY);
  } catch {
    // Ignora ambientes sem sessionStorage disponível
  }
}
