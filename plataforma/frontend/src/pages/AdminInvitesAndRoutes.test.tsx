import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it, vi } from 'vitest';
import { getAuthToken, setAuthToken } from '../api/tokenStore';
import type { InviteDto } from '../api/types';
import { renderAppAt } from '../test/renderApp';
import { MENSAGENS } from '../utils/mensagens';

describe('Guarda de rotas e Administração de convites', () => {

  it('redireciona usuário não autenticado para /login ao tentar acessar rota protegida', async () => {
    renderAppAt('/admin/convites');

    expect(
      await screen.findByRole('heading', { level: 1, name: MENSAGENS.login.titulo }),
    ).toBeInTheDocument();
  });

  it('CA-10.5: leva professor para a página "Acesso negado" ao tentar acessar rota de ADMIN', async () => {
    setAuthToken('jwt-professor');
    vi.spyOn(globalThis, 'fetch').mockResolvedValue(
      new Response(
        JSON.stringify({
          id: 5,
          name: 'Prof. João',
          email: 'joao@utfpr.edu.br',
          role: 'TEACHER',
          student: null,
        }),
        { status: 200, headers: { 'Content-Type': 'application/json' } },
      ),
    );

    renderAppAt('/admin/convites');

    expect(
      await screen.findByRole('heading', { level: 1, name: MENSAGENS.erros.acessoNegadoTitulo }),
    ).toBeInTheDocument();
  });

  it('CA-10.2: ADMIN lista convites com status, gera novo código e pode encerrar sessão', async () => {
    const user = userEvent.setup();
    setAuthToken('jwt-admin');

    const initialInvites: InviteDto[] = [
      {
        id: 1,
        code: 'ABCDEFGHJKMN',
        role: 'TEACHER',
        status: 'USED',
        createdAt: '2026-12-01T10:00:00Z',
        expiresAt: '2026-12-31T10:00:00Z',
        usedAt: '2026-12-02T11:00:00Z',
        usedByName: 'Profa. Helena',
        usedByEmail: 'helena@utfpr.edu.br',
      },
    ];

    const createdInvite: InviteDto = {
      id: 2,
      code: '23456789ABCD',
      role: 'TEACHER',
      status: 'PENDING',
      createdAt: '2026-12-10T10:00:00Z',
      expiresAt: '2027-01-09T10:00:00Z',
      usedAt: null,
      usedByName: null,
      usedByEmail: null,
    };

    vi.spyOn(globalThis, 'fetch').mockImplementation(async (input, init) => {
      const url = typeof input === 'string' ? input : input.toString();
      const method = init?.method ?? 'GET';
      if (url === '/api/me') {
        return new Response(
          JSON.stringify({
            id: 1,
            name: 'Administrador',
            email: 'admin@edufeed.local',
            role: 'ADMIN',
            student: null,
          }),
          { status: 200, headers: { 'Content-Type': 'application/json' } },
        );
      }
      if (url === '/api/admin/invites' && method === 'GET') {
        return new Response(JSON.stringify(initialInvites), {
          status: 200,
          headers: { 'Content-Type': 'application/json' },
        });
      }
      if (url === '/api/admin/invites' && method === 'POST') {
        initialInvites.unshift(createdInvite);
        return new Response(JSON.stringify(createdInvite), {
          status: 201,
          headers: { 'Content-Type': 'application/json' },
        });
      }
      return new Response('{}', { status: 404 });
    });

    renderAppAt('/admin/convites');

    expect(await screen.findByText('ABCDEFGHJKMN')).toBeInTheDocument();
    expect(screen.getByText(MENSAGENS.adminConvites.status.USED)).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: MENSAGENS.adminConvites.botaoGerar }));

    expect((await screen.findAllByText('23456789ABCD')).length).toBeGreaterThanOrEqual(1);
    expect(screen.getByText(MENSAGENS.adminConvites.status.PENDING)).toBeInTheDocument();

    // Logout limpa token da memória e do sessionStorage
    await user.click(screen.getByRole('button', { name: MENSAGENS.app.sair }));
    expect(getAuthToken()).toBeNull();
  });
});
