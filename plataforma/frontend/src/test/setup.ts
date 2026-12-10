import '@testing-library/jest-dom/vitest';
import { cleanup } from '@testing-library/react';
import { afterEach, vi } from 'vitest';
import { clearAuthToken } from '../api/tokenStore';

afterEach(() => {
  cleanup();
  clearAuthToken();
  vi.restoreAllMocks();
});
