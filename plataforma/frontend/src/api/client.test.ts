import { afterEach, describe, expect, it, vi } from 'vitest';
import { ApiError, apiFetch } from './client';
import { clearAuthToken, setAuthToken } from './tokenStore';

describe('apiFetch', () => {
  afterEach(() => {
    clearAuthToken();
    vi.restoreAllMocks();
  });

  it('envia cabeçalho Authorization Bearer quando há token salvo', async () => {
    setAuthToken('jwt-de-teste');
    const fetchSpy = vi.spyOn(globalThis, 'fetch').mockResolvedValue(
      new Response(JSON.stringify({ ok: true }), {
        status: 200,
        headers: { 'Content-Type': 'application/json' },
      }),
    );

    const data = await apiFetch<{ ok: boolean }>('/api/me');

    expect(data).toEqual({ ok: true });
    const [, init] = fetchSpy.mock.calls[0]!;
    const headers = new Headers(init?.headers);
    expect(headers.get('Authorization')).toBe('Bearer jwt-de-teste');
  });

  it('converte resposta ProblemDetail em ApiError com mensagem do campo detail', async () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValue(
      new Response(
        JSON.stringify({
          title: 'Não autenticado',
          status: 401,
          detail: 'É preciso entrar no sistema para acessar este recurso.',
          code: 'UNAUTHORIZED',
        }),
        {
          status: 401,
          headers: { 'Content-Type': 'application/problem+json' },
        },
      ),
    );

    await expect(apiFetch('/api/me')).rejects.toMatchObject({
      name: 'ApiError',
      status: 401,
      code: 'UNAUTHORIZED',
      message: 'É preciso entrar no sistema para acessar este recurso.',
    });
  });

  it('converte falha de rede em ApiError amigável em português', async () => {
    vi.spyOn(globalThis, 'fetch').mockRejectedValue(new TypeError('Failed to fetch'));

    await expect(apiFetch('/api/me')).rejects.toBeInstanceOf(ApiError);
    await expect(apiFetch('/api/me')).rejects.toMatchObject({
      code: 'NETWORK_ERROR',
    });
  });
});
