import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it, vi } from 'vitest';
import { setAuthToken } from '../api/tokenStore';
import type { ClassroomDto, CsvImportResultDto, StudentDto } from '../api/types';
import { renderAppAt } from '../test/renderApp';
import { MENSAGENS } from '../utils/mensagens';

function mockTeacherMeResponse() {
  return new Response(
    JSON.stringify({
      id: 10,
      name: 'Prof. Ricardo',
      email: 'ricardo@utfpr.edu.br',
      role: 'TEACHER',
      student: null,
    }),
    { status: 200, headers: { 'Content-Type': 'application/json' } },
  );
}

describe('Telas de turmas e alunos (Spec 11)', () => {
  it('lista turmas, cria nova turma e navega para os alunos da turma', async () => {
    const user = userEvent.setup();
    setAuthToken('jwt-docente');

    const classrooms: ClassroomDto[] = [
      {
        id: 1,
        name: 'Algoritmos 1',
        term: '2027/1',
        studentCount: 2,
        assessmentCount: 0,
        createdAt: '2026-12-10T10:00:00Z',
      },
    ];

    vi.spyOn(globalThis, 'fetch').mockImplementation(async (input, init) => {
      const url = typeof input === 'string' ? input : input.toString();
      const method = init?.method ?? 'GET';
      if (url === '/api/me') return mockTeacherMeResponse();
      if (url === '/api/classrooms' && method === 'GET') {
        return new Response(JSON.stringify(classrooms), {
          status: 200,
          headers: { 'Content-Type': 'application/json' },
        });
      }
      if (url === '/api/classrooms' && method === 'POST') {
        const body = JSON.parse(String(init?.body)) as { name: string; term: string };
        const created: ClassroomDto = {
          id: 2,
          name: body.name,
          term: body.term,
          studentCount: 0,
          assessmentCount: 0,
          createdAt: '2026-12-10T11:00:00Z',
        };
        classrooms.unshift(created);
        return new Response(JSON.stringify(created), {
          status: 201,
          headers: { 'Content-Type': 'application/json' },
        });
      }
      return new Response('{}', { status: 404 });
    });

    renderAppAt('/professor/turmas');

    expect(await screen.findByText('Algoritmos 1')).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: MENSAGENS.turmas.botaoNova }));
    const dialog = await screen.findByRole('dialog');
    await user.type(within(dialog).getByLabelText(MENSAGENS.turmas.campoNome), 'Compiladores');
    await user.type(within(dialog).getByLabelText(MENSAGENS.turmas.campoPeriodo), '2027/2');
    await user.click(within(dialog).getByRole('button', { name: MENSAGENS.app.salvar }));

    expect(await screen.findByText('Compiladores')).toBeInTheDocument();
  });

  it('CA-11.2 / CA-11.3 / CA-11.4 / CA-11.5: valida RA, importa CSV com relatório, gera convite e copia pendentes', async () => {
    const user = userEvent.setup();
    setAuthToken('jwt-docente');

    const classroom: ClassroomDto = {
      id: 7,
      name: 'Estrutura de Dados',
      term: '2027/1',
      studentCount: 2,
      assessmentCount: 0,
      createdAt: '2026-12-10T10:00:00Z',
    };

    const students: StudentDto[] = [
      {
        id: 101,
        classroomId: 7,
        name: 'Alice Moura',
        ra: '1063269',
        accountStatus: 'NO_INVITE',
        pendingInviteCode: null,
        pendingInviteExpiresAt: null,
        associatedSheetsCount: 0,
        createdAt: '2026-12-10T10:05:00Z',
      },
      {
        id: 102,
        classroomId: 7,
        name: 'Camila Rocha',
        ra: '0281266',
        accountStatus: 'LINKED',
        pendingInviteCode: null,
        pendingInviteExpiresAt: null,
        associatedSheetsCount: 0,
        createdAt: '2026-12-10T10:06:00Z',
      },
    ];

    vi.spyOn(globalThis, 'fetch').mockImplementation(async (input, init) => {
      const url = typeof input === 'string' ? input : input.toString();
      const method = init?.method ?? 'GET';
      if (url === '/api/me') return mockTeacherMeResponse();
      if (url === '/api/classrooms/7' && method === 'GET') {
        return new Response(JSON.stringify(classroom), {
          status: 200,
          headers: { 'Content-Type': 'application/json' },
        });
      }
      if (url === '/api/classrooms/7/students' && method === 'GET') {
        return new Response(JSON.stringify(students), {
          status: 200,
          headers: { 'Content-Type': 'application/json' },
        });
      }
      if (url === '/api/classrooms/7/students/import' && method === 'POST') {
        const importedStudent: StudentDto = {
          id: 103,
          classroomId: 7,
          name: 'Breno Farias',
          ra: '9020139',
          accountStatus: 'NO_INVITE',
          pendingInviteCode: null,
          pendingInviteExpiresAt: null,
          associatedSheetsCount: 0,
          createdAt: '2026-12-10T10:10:00Z',
        };
        students.push(importedStudent);
        const csvResult: CsvImportResultDto = {
          acceptedCount: 1,
          rejectedCount: 1,
          imported: [importedStudent],
          rejected: [
            {
              lineNumber: 3,
              rawLine: 'Invalido;ABC12',
              reason: 'O RA deve conter exatamente 7 dígitos numéricos.',
            },
          ],
        };
        return new Response(JSON.stringify(csvResult), {
          status: 200,
          headers: { 'Content-Type': 'application/json' },
        });
      }
      if (url === '/api/students/101/invite' && method === 'POST') {
        students[0] = {
          ...students[0]!,
          accountStatus: 'INVITE_PENDING',
          pendingInviteCode: 'ABCDEFGHJKMN',
          pendingInviteExpiresAt: '2027-01-09T10:00:00Z',
        };
        return new Response(
          JSON.stringify({
            studentId: 101,
            studentName: 'Alice Moura',
            ra: '1063269',
            code: 'ABCDEFGHJKMN',
            expiresAt: '2027-01-09T10:00:00Z',
          }),
          { status: 201, headers: { 'Content-Type': 'application/json' } },
        );
      }
      return new Response('{}', { status: 404 });
    });

    renderAppAt('/professor/turmas/7');

    // CA-11.5: exibe situações "Sem convite" e "Vinculado"
    expect(await screen.findByText('Alice Moura')).toBeInTheDocument();
    expect(screen.getByText(MENSAGENS.alunos.situacao.NO_INVITE)).toBeInTheDocument();
    expect(screen.getByText(MENSAGENS.alunos.situacao.LINKED)).toBeInTheDocument();

    // CA-11.2: validação de RA no formulário individual
    await user.click(screen.getByRole('button', { name: MENSAGENS.alunos.botaoNovoAluno }));
    const studentDialog = await screen.findByRole('dialog');
    await user.type(within(studentDialog).getByLabelText(MENSAGENS.alunos.campoNome), 'Teste');
    await user.type(within(studentDialog).getByLabelText(MENSAGENS.alunos.campoRa), '12345');
    await user.click(within(studentDialog).getByRole('button', { name: MENSAGENS.app.salvar }));
    expect(await within(studentDialog).findByText(MENSAGENS.validacao.raFormato)).toBeInTheDocument();
    await user.click(within(studentDialog).getByRole('button', { name: MENSAGENS.app.cancelar }));

    // CA-11.3: importação CSV mostra aceitas e motivo da linha rejeitada
    await user.click(screen.getByRole('button', { name: MENSAGENS.alunos.botaoImportarCsv }));
    const csvDialog = await screen.findByRole('dialog');
    const csvFile = new File(['nome;ra\nBreno Farias;9020139\nInvalido;ABC12'], 'alunos.csv', {
      type: 'text/csv',
    });
    await user.upload(
      within(csvDialog).getByLabelText(MENSAGENS.alunos.csv.campoArquivo),
      csvFile,
    );
    await user.click(
      within(csvDialog).getByRole('button', { name: MENSAGENS.alunos.csv.botaoEnviar }),
    );
    expect(
      await within(csvDialog).findByText(/Linha 3: O RA deve conter exatamente 7 dígitos/i),
    ).toBeInTheDocument();
    await user.click(within(csvDialog).getByRole('button', { name: MENSAGENS.app.fechar }));
    expect(await screen.findByText('Breno Farias')).toBeInTheDocument();

    // CA-11.4: gera convite para Alice e habilita "Copiar todos os convites pendentes"
    const inviteButtons = await screen.findAllByRole('button', {
      name: MENSAGENS.alunos.botaoGerarConvite,
    });
    await user.click(inviteButtons[0]!);
    expect(await screen.findByText(MENSAGENS.alunos.situacao.INVITE_PENDING)).toBeInTheDocument();

    await user.click(
      screen.getByRole('button', { name: MENSAGENS.alunos.botaoCopiarPendentes }),
    );
    const bulkDialog = await screen.findByRole('dialog');
    expect(within(bulkDialog).getByText('Alice Moura → ABCDEFGHJKMN')).toBeInTheDocument();
  });
});
