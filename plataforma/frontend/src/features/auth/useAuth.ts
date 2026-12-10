import { useCallback, useEffect, useSyncExternalStore } from 'react';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { getMeApi } from '../../api/auth';
import { ApiError } from '../../api/client';
import {
  clearAuthToken,
  getAuthToken,
  setAuthToken,
  subscribeAuthToken,
} from '../../api/tokenStore';
import type { AuthResponse, MeResponse, Role } from '../../api/types';

export function getDefaultRouteForRole(role: Role): string {
  switch (role) {
    case 'ADMIN':
      return '/admin/convites';
    case 'TEACHER':
      return '/professor/turmas';
    case 'STUDENT':
      return '/aluno';
  }
}

export function useAuth() {
  const queryClient = useQueryClient();
  const token = useSyncExternalStore(subscribeAuthToken, getAuthToken, () => null);

  const meQuery = useQuery<MeResponse, ApiError>({
    queryKey: ['auth', 'me', token],
    queryFn: getMeApi,
    enabled: Boolean(token),
    retry: false,
    staleTime: 5 * 60 * 1000,
  });

  useEffect(() => {
    if (meQuery.error instanceof ApiError && meQuery.error.status === 401) {
      clearAuthToken();
      queryClient.removeQueries({ queryKey: ['auth'] });
    }
  }, [meQuery.error, queryClient]);

  const completeAuth = useCallback(
    (response: AuthResponse) => {
      setAuthToken(response.token);
      queryClient.setQueryData(['auth', 'me', response.token], response.user);
    },
    [queryClient],
  );

  const logout = useCallback(() => {
    clearAuthToken();
    queryClient.clear();
  }, [queryClient]);

  return {
    token,
    user: token ? (meQuery.data ?? null) : null,
    isAuthenticated: Boolean(token && meQuery.data),
    isLoading: Boolean(token) && meQuery.isPending,
    error: meQuery.error ?? null,
    completeAuth,
    logout,
  };
}
