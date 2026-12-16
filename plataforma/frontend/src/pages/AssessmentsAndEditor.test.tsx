import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it, vi } from 'vitest';
import { setAuthToken } from '../api/tokenStore';
import type {
  AssessmentDetailDto,
  AssessmentSummaryDto,
  OptionLetter,
  QuestionDto,
} from '../api/types';
import { renderAppAt } from '../test/renderApp';
import { MENSAGENS } from '../utils/mensagens';

const LETTERS: OptionLetter[] = ['A', 'B', 'C', 'D', 'E'];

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

function buildAssessmentDetail(overrides?: Partial<AssessmentDetailDto>): AssessmentDetailDto {
  const questions: QuestionDto[] = Array.from({ length: 10 }, (_, idx) => {
    const number = idx + 1;
    const isQ1 = number === 1;
    return {
      id: 100 + number,
      number,
      statement: `Enunciado da questão ${number}`,
      correctOption: 'C',
      justificationsApproved: !isQ1,
      options: LETTERS.map((letter, optIdx) => ({
        id: number * 10 + optIdx,
        letter,
        text: `Alternativa ${letter} da Q${number}`,
        justification: isQ1 ? `Justificativa inicial ${letter}` : `Justificativa aprovada ${letter}`,
        justificationStatus: isQ1 ? null : 'APPROVED',
        draftVlmCallId: null,
      })),
    };
  });

  return {
    id: 55,
    classroomId: 7,
    classroomName: 'Estrutura de Dados',
    classroomTerm: '2027/1',
    title: 'Prova 1 — Árvores e Grafos',
    appliedOn: '2027-05-20',
    layoutVersion: '1.2',
    status: 'DRAFT',
    sheetCount: 0,
    canMarkReady: false,
    missingItems: [
      'Questão 1: justificativa pendente de aprovação nas alternativas A, B, C, D, E.',
    ],
    questions,
    createdAt: '2026-12-16T10:00:00Z',
    ...overrides,
  };
}

describe('Telas de avaliações e editor de questões (Spec 12)', () => {
  it('CA-12.6: lista avaliações da turma, valida criação e baixa o PDF da folha de respostas', async () => {
    const user = userEvent.setup();
    setAuthToken('jwt-docente');

    const summaries: AssessmentSummaryDto[] = [
      {
        id: 55,
        classroomId: 7,
        title: 'Prova 1 — Árvores e Grafos',
        appliedOn: '2027-05-20',
        layoutVersion: '1.2',
        status: 'DRAFT',
        sheetCount: 0,
        createdAt: '2026-12-16T10:00:00Z',
      },
    ];

    let pdfRequestedWithAuth = '';

    vi.spyOn(globalThis, 'fetch').mockImplementation(async (input, init) => {
      const url = typeof input === 'string' ? input : input.toString();
      const method = init?.method ?? 'GET';
      if (url === '/api/me') return mockTeacherMeResponse();
      if (url === '/api/classrooms/7') {
        return new Response(
          JSON.stringify({
            id: 7,
            name: 'Estrutura de Dados',
            term: '2027/1',
            studentCount: 3,
            assessmentCount: summaries.length,
            createdAt: '2026-12-10T10:00:00Z',
          }),
          { status: 200, headers: { 'Content-Type': 'application/json' } },
        );
      }
      if (url === '/api/classrooms/7/assessments' && method === 'GET') {
        return new Response(JSON.stringify(summaries), {
          status: 200,
          headers: { 'Content-Type': 'application/json' },
        });
      }
      if (url === '/api/classrooms/7/assessments' && method === 'POST') {
        const body = JSON.parse(String(init?.body)) as {
          title: string;
          appliedOn: string | null;
        };
        const created = buildAssessmentDetail({
          id: 56,
          title: body.title,
          appliedOn: body.appliedOn,
        });
        summaries.unshift({
          id: 56,
          classroomId: 7,
          title: body.title,
          appliedOn: body.appliedOn,
          layoutVersion: '1.2',
          status: 'DRAFT',
          sheetCount: 0,
          createdAt: '2026-12-16T11:00:00Z',
        });
        return new Response(JSON.stringify(created), {
          status: 201,
          headers: { 'Content-Type': 'application/json' },
        });
      }
      if (url === '/api/answer-sheet-template.pdf' && method === 'GET') {
        const headers = new Headers(init?.headers);
        pdfRequestedWithAuth = headers.get('Authorization') ?? '';
        return new Response(new Blob(['%PDF-1.4-fake'], { type: 'application/pdf' }), {
          status: 200,
          headers: { 'Content-Type': 'application/pdf' },
        });
      }
      return new Response('{}', { status: 404 });
    });

    renderAppAt('/professor/turmas/7/avaliacoes');

    expect(await screen.findByText('Prova 1 — Árvores e Grafos')).toBeInTheDocument();
    expect(screen.getByText('20/05/2027')).toBeInTheDocument();
    expect(screen.getByText(MENSAGENS.avaliacoes.status.DRAFT)).toBeInTheDocument();

    // Valida título obrigatório e cria nova avaliação
    await user.click(screen.getByRole('button', { name: MENSAGENS.avaliacoes.botaoNova }));
    const dialog = await screen.findByRole('dialog');
    await user.click(within(dialog).getByRole('button', { name: MENSAGENS.app.salvar }));
    expect(
      await within(dialog).findByText(MENSAGENS.validacao.avaliacaoTituloObrigatorio),
    ).toBeInTheDocument();

    await user.type(
      within(dialog).getByLabelText(MENSAGENS.avaliacoes.campoTitulo),
      'Prova 2 — Hash e Heaps',
    );
    await user.click(within(dialog).getByRole('button', { name: MENSAGENS.app.salvar }));
    expect(await screen.findByText('Prova 2 — Hash e Heaps')).toBeInTheDocument();

    // Download autenticado da folha de respostas (aguarda encerramento da transição do Dialog)
    const anchorClickSpy = vi
      .spyOn(HTMLAnchorElement.prototype, 'click')
      .mockImplementation(() => {});
    const downloadButton = await screen.findByRole('button', {
      name: MENSAGENS.avaliacoes.botaoBaixarFolha,
    });
    await user.click(downloadButton);
    expect(pdfRequestedWithAuth).toBe('Bearer jwt-docente');
    expect(anchorClickSpy).toHaveBeenCalled();
    anchorClickSpy.mockRestore();
  });

  it(
    'CA-12.2 / CA-12.3 / CA-12.4: editor exibe 10 cartões, preserva justificativas em erro de JSON do LLM, gera rascunho, aprova e marca como pronta',
    async () => {
    const user = userEvent.setup();
    setAuthToken('jwt-docente');

    let current = buildAssessmentDetail();
    let failNextDraftWithInvalidJson = true;

    vi.spyOn(globalThis, 'fetch').mockImplementation(async (input, init) => {
      const url = typeof input === 'string' ? input : input.toString();
      const method = init?.method ?? 'GET';
      if (url === '/api/me') return mockTeacherMeResponse();

      if (url === '/api/assessments/55' && method === 'GET') {
        return new Response(JSON.stringify(current), {
          status: 200,
          headers: { 'Content-Type': 'application/json' },
        });
      }

      if (url === '/api/assessments/55/ready' && method === 'POST') {
        if (!current.canMarkReady) {
          return new Response(
            JSON.stringify({
              status: 409,
              code: 'ASSESSMENT_NOT_READY',
              title: 'Avaliação incompleta',
              detail:
                'A avaliação ainda não pode ser marcada como pronta. Questão 1 pendente de aprovação.',
              missingItems: current.missingItems,
            }),
            { status: 409, headers: { 'Content-Type': 'application/problem+json' } },
          );
        }
        current = { ...current, status: 'READY' };
        return new Response(JSON.stringify(current), {
          status: 200,
          headers: { 'Content-Type': 'application/json' },
        });
      }

      if (url === '/api/assessments/55/questions/1/draft-justifications' && method === 'POST') {
        if (failNextDraftWithInvalidJson) {
          failNextDraftWithInvalidJson = false;
          return new Response(
            JSON.stringify({
              status: 502,
              code: 'VLM_INVALID_JSON',
              title: 'Resposta inválida do modelo',
              detail:
                'O modelo retornou um formato inválido ao gerar o rascunho das justificativas. Suas justificativas já escritas foram mantidas; tente novamente.',
            }),
            { status: 502, headers: { 'Content-Type': 'application/problem+json' } },
          );
        }

        current = {
          ...current,
          questions: current.questions.map((q) =>
            q.number !== 1
              ? q
              : {
                  ...q,
                  justificationsApproved: false,
                  options: q.options.map((o) => ({
                    ...o,
                    justification:
                      o.letter === 'C'
                        ? 'A alternativa está correta porque usa busca em largura.'
                        : `A alternativa está errada porque distrator ${o.letter}.`,
                    justificationStatus: 'DRAFT_LLM',
                    draftVlmCallId: 900,
                  })),
                },
          ),
        };
        return new Response(JSON.stringify(current), {
          status: 200,
          headers: { 'Content-Type': 'application/json' },
        });
      }

      if (url === '/api/assessments/55/questions/1/approve-justifications' && method === 'POST') {
        current = {
          ...current,
          canMarkReady: true,
          missingItems: [],
          questions: current.questions.map((q) =>
            q.number !== 1
              ? q
              : {
                  ...q,
                  justificationsApproved: true,
                  options: q.options.map((o) => ({
                    ...o,
                    justificationStatus: 'APPROVED',
                  })),
                },
          ),
        };
        return new Response(JSON.stringify(current), {
          status: 200,
          headers: { 'Content-Type': 'application/json' },
        });
      }

      return new Response('{}', { status: 404 });
    });

    renderAppAt('/professor/avaliacoes/55');

    // Renderiza os 10 cartões de questão e o indicador do que falta (CA-12.2)
    expect(await screen.findByTestId('question-card-1')).toBeInTheDocument();
    expect(screen.getByTestId('question-card-10')).toBeInTheDocument();
    expect(
      screen.getByText(
        /Questão 1: justificativa pendente de aprovação nas alternativas A, B, C, D, E\./i,
      ),
    ).toBeInTheDocument();

    // CA-12.2: tentar marcar como pronta enquanto Q1 está pendente mostra erro
    await user.click(
      screen.getByRole('button', { name: MENSAGENS.avaliacoes.editor.botaoMarcarPronta }),
    );
    expect(
      await screen.findByText(/A avaliação ainda não pode ser marcada como pronta/i),
    ).toBeInTheDocument();

    const card1 = screen.getByTestId('question-card-1');

    // CA-12.4: erro de JSON inválido do LLM exibe mensagem amigável e mantém justificativa já escrita
    await user.click(
      within(card1).getByRole('button', {
        name: MENSAGENS.avaliacoes.editor.botaoGerarRascunho,
      }),
    );
    expect(
      await within(card1).findByText(/Suas justificativas já escritas foram mantidas/i),
    ).toBeInTheDocument();
    expect(
      within(card1).getByLabelText(
        MENSAGENS.avaliacoes.editor.campoJustificativaAlternativa(1, 'A'),
      ),
    ).toHaveValue('Justificativa inicial A');

    // CA-12.3: segunda chamada gera rascunho como DRAFT_LLM sem alterar status da avaliação
    await user.click(
      within(card1).getByRole('button', {
        name: MENSAGENS.avaliacoes.editor.botaoGerarRascunho,
      }),
    );
    expect(
      await within(card1).findByDisplayValue(
        'A alternativa está correta porque usa busca em largura.',
      ),
    ).toBeInTheDocument();
    expect(
      within(card1).getAllByText(MENSAGENS.avaliacoes.editor.statusJustificativa.DRAFT_LLM),
    ).toHaveLength(5);

    // Aprovar justificativas da Q1 deixa a avaliação apta e permite marcar como pronta
    await user.click(
      within(card1).getByRole('button', {
        name: MENSAGENS.avaliacoes.editor.botaoAprovarJustificativas,
      }),
    );
    expect(
      await screen.findByText(MENSAGENS.avaliacoes.editor.prontaParaMarcar),
    ).toBeInTheDocument();

    await user.click(
      screen.getByRole('button', { name: MENSAGENS.avaliacoes.editor.botaoMarcarPronta }),
    );
    expect(
      await screen.findByText(MENSAGENS.avaliacoes.editor.avaliacaoProntaAviso),
    ).toBeInTheDocument();
    expect(screen.getByText(MENSAGENS.avaliacoes.status.READY)).toBeInTheDocument();
    },
    15000,
  );
});
