import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it, vi } from 'vitest';
import { renderAppAt } from '../test/renderApp';
import { MENSAGENS } from '../utils/mensagens';

describe('RegisterPage', () => {

  it('CA-10.3: exibe erro em português quando o convite está expirado', async () => {
    const user = userEvent.setup();
    vi.spyOn(globalThis, 'fetch').mockResolvedValue(
      new Response(
        JSON.stringify({
          title: 'Convite expirado',
          status: 410,
          detail: 'Este código de convite expirou. Solicite um novo convite.',
          code: 'INVITE_EXPIRED',
        }),
        { status: 410, headers: { 'Content-Type': 'application/problem+json' } },
      ),
    );

    renderAppAt('/cadastro');

    await user.type(screen.getByLabelText(MENSAGENS.cadastro.campoCodigo), 'ABCDEFGHJKMN');
    await user.click(screen.getByRole('button', { name: MENSAGENS.cadastro.botaoValidarCodigo }));

    expect(await screen.findByRole('alert')).toHaveTextContent(
      'Este código de convite expirou. Solicite um novo convite.',
    );
  });

  it('CA-10.4: valida convite de aluno, mostra nome e turma sem campo de RA e conclui cadastro', async () => {
    const user = userEvent.setup();
    const fetchSpy = vi
      .spyOn(globalThis, 'fetch')
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify({
            code: 'PQRSTUVWXYZ2',
            role: 'STUDENT',
            expiresAt: '2027-01-15T12:00:00Z',
            studentName: 'Ana Clara Ribeiro',
            classroomName: 'Algoritmos',
            classroomTerm: '2027/1',
          }),
          { status: 200, headers: { 'Content-Type': 'application/json' } },
        ),
      )
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify({
            token: 'jwt-aluna-456',
            user: {
              id: 25,
              name: 'Ana Clara Ribeiro',
              email: 'ana@alunos.utfpr.edu.br',
              role: 'STUDENT',
              student: {
                studentId: 7,
                studentName: 'Ana Clara Ribeiro',
                ra: '2345678',
                classroomId: 3,
                classroomName: 'Algoritmos',
                classroomTerm: '2027/1',
              },
            },
          }),
          { status: 201, headers: { 'Content-Type': 'application/json' } },
        ),
      );

    renderAppAt('/cadastro');

    await user.type(screen.getByLabelText(MENSAGENS.cadastro.campoCodigo), 'pqrstuvwxyz2');
    await user.click(screen.getByRole('button', { name: MENSAGENS.cadastro.botaoValidarCodigo }));

    // Exibe papel, nome da estudante e turma
    expect(await screen.findByText('Aluno')).toBeInTheDocument();
    expect(screen.getByText(/Algoritmos \(2027\/1\)/)).toBeInTheDocument();
    expect(screen.getByLabelText(MENSAGENS.cadastro.campoNome)).toHaveValue('Ana Clara Ribeiro');

    // Não existe nenhum campo para o aluno digitar RA
    expect(screen.queryByLabelText(/\bRA\b/i)).toBeNull();

    await user.type(
      screen.getByLabelText(MENSAGENS.cadastro.campoEmail),
      'ana@alunos.utfpr.edu.br',
    );
    await user.type(screen.getByLabelText(MENSAGENS.cadastro.campoSenha), 'Senha1234');
    await user.click(screen.getByRole('button', { name: MENSAGENS.cadastro.botaoCadastrar }));

    // Redireciona para a área do estudante exibindo RA e turma vinculados
    expect(
      await screen.findByRole('heading', { level: 1, name: MENSAGENS.areas.alunoTitulo }),
    ).toBeInTheDocument();
    expect(screen.getByText(/2345678/)).toBeInTheDocument();
    expect(fetchSpy).toHaveBeenCalledTimes(2);
  });
});
