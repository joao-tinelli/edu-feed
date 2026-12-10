import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it, vi } from 'vitest';
import { getAuthToken } from '../api/tokenStore';
import { renderAppAt } from '../test/renderApp';
import { MENSAGENS } from '../utils/mensagens';

describe('LoginPage', () => {

  it('valida campos obrigatórios em português', async () => {
    const user = userEvent.setup();
    renderAppAt('/login');

    await user.click(screen.getByRole('button', { name: MENSAGENS.login.botaoEntrar }));

    expect(await screen.findByText(MENSAGENS.validacao.emailObrigatorio)).toBeInTheDocument();
    expect(screen.getByText(MENSAGENS.validacao.senhaObrigatoria)).toBeInTheDocument();
  });

  it('CA-10.6 / CA-10.7: exibe detail do ProblemDetail quando credenciais falham ou conta está bloqueada', async () => {
    const user = userEvent.setup();
    vi.spyOn(globalThis, 'fetch').mockResolvedValue(
      new Response(
        JSON.stringify({
          title: 'Login temporariamente bloqueado',
          status: 429,
          detail: 'Muitas tentativas malsucedidas. Aguarde 5 minutos antes de tentar novamente.',
          code: 'LOGIN_LOCKED',
        }),
        { status: 429, headers: { 'Content-Type': 'application/problem+json' } },
      ),
    );

    renderAppAt('/login');

    await user.type(screen.getByLabelText(MENSAGENS.login.campoEmail), 'docente@utfpr.edu.br');
    await user.type(screen.getByLabelText(MENSAGENS.login.campoSenha), 'SenhaErrada1');
    await user.click(screen.getByRole('button', { name: MENSAGENS.login.botaoEntrar }));

    expect(await screen.findByRole('alert')).toHaveTextContent(
      'Muitas tentativas malsucedidas. Aguarde 5 minutos antes de tentar novamente.',
    );
  });

  it('autentica professor, salva token e redireciona para a área do professor', async () => {
    const user = userEvent.setup();
    vi.spyOn(globalThis, 'fetch').mockImplementation(async (input) => {
      const url = typeof input === 'string' ? input : input.toString();
      if (url === '/api/auth/login') {
        return new Response(
          JSON.stringify({
            token: 'jwt-docente-123',
            user: {
              id: 10,
              name: 'Prof. Marcos',
              email: 'marcos@utfpr.edu.br',
              role: 'TEACHER',
              student: null,
            },
          }),
          { status: 200, headers: { 'Content-Type': 'application/json' } },
        );
      }
      if (url === '/api/classrooms') {
        return new Response(JSON.stringify([]), {
          status: 200,
          headers: { 'Content-Type': 'application/json' },
        });
      }
      return new Response('{}', { status: 404 });
    });

    renderAppAt('/login');

    await user.type(screen.getByLabelText(MENSAGENS.login.campoEmail), 'marcos@utfpr.edu.br');
    await user.type(screen.getByLabelText(MENSAGENS.login.campoSenha), 'Senha1234');
    await user.click(screen.getByRole('button', { name: MENSAGENS.login.botaoEntrar }));

    expect(
      await screen.findByRole('heading', { level: 1, name: MENSAGENS.turmas.titulo }),
    ).toBeInTheDocument();
    expect(getAuthToken()).toBe('jwt-docente-123');
  });
});
