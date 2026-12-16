import { MENSAGENS } from '../utils/mensagens';
import { getAuthToken } from './tokenStore';
import type { ProblemDetail } from './types';

export class ApiError extends Error {
  readonly status: number;
  readonly code: string;
  readonly title: string;
  readonly fieldErrors: Record<string, string>;
  readonly missingItems: string[];

  constructor(problem: ProblemDetail, fallbackStatus: number) {
    super(problem.detail ?? MENSAGENS.erros.inesperado);
    this.name = 'ApiError';
    this.status = problem.status ?? fallbackStatus;
    this.code = problem.code ?? 'UNKNOWN_ERROR';
    this.title = problem.title ?? MENSAGENS.erros.inesperado;
    this.fieldErrors = problem.errors ?? {};
    this.missingItems = problem.missingItems ?? [];
  }
}

export async function apiFetch<T>(path: string, init: RequestInit = {}): Promise<T> {
  const headers = new Headers(init.headers);
  if (!headers.has('Accept')) {
    headers.set('Accept', 'application/json, application/problem+json');
  }
  if (init.body && !(init.body instanceof FormData) && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json');
  }

  const token = getAuthToken();
  if (token && !headers.has('Authorization')) {
    headers.set('Authorization', `Bearer ${token}`);
  }

  let response: Response;
  try {
    response = await fetch(path, { ...init, headers });
  } catch {
    throw new ApiError({ detail: MENSAGENS.erros.rede, code: 'NETWORK_ERROR' }, 0);
  }

  if (!response.ok) {
    let problem: ProblemDetail;
    try {
      problem = (await response.json()) as ProblemDetail;
    } catch {
      problem = { detail: MENSAGENS.erros.inesperado };
    }
    throw new ApiError(problem, response.status);
  }

  if (response.status === 204) {
    return undefined as T;
  }

  return (await response.json()) as T;
}
