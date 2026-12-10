const SESSION_STORAGE_KEY = 'edufeed.auth.token';

let memoryToken: string | null = null;
let hydrated = false;
const listeners = new Set<() => void>();

function notifyListeners(): void {
  for (const listener of listeners) {
    listener();
  }
}

export function getAuthToken(): string | null {
  if (memoryToken !== null || hydrated) {
    return memoryToken;
  }
  hydrated = true;
  try {
    memoryToken = window.sessionStorage.getItem(SESSION_STORAGE_KEY);
    return memoryToken;
  } catch {
    return null;
  }
}

export function setAuthToken(token: string): void {
  memoryToken = token;
  hydrated = true;
  try {
    window.sessionStorage.setItem(SESSION_STORAGE_KEY, token);
  } catch {
    // Ignora ambientes sem sessionStorage disponível
  }
  notifyListeners();
}

export function clearAuthToken(): void {
  memoryToken = null;
  hydrated = true;
  try {
    window.sessionStorage.removeItem(SESSION_STORAGE_KEY);
  } catch {
    // Ignora ambientes sem sessionStorage disponível
  }
  notifyListeners();
}

export function subscribeAuthToken(listener: () => void): () => void {
  listeners.add(listener);
  return () => {
    listeners.delete(listener);
  };
}
