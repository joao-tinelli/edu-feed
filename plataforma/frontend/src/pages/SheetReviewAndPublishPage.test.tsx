import { act, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { setAuthToken } from '../api/tokenStore';
import type {
  AnswerSheetDetailDto,
  AnswerSheetSummaryDto,
  AssessmentDetailDto,
  PublishSheetsResultDto,
  SheetQuestionReviewDto,
  StudentDto,
} from '../api/types';
import { renderAppAt } from '../test/renderApp';
import { MENSAGENS } from '../utils/mensagens';

function jsonResponse(body: unknown, status = 200) {
  return new Response(JSON.stringify(body), {
    status,
    headers: { 'Content-Type': 'application/json' },
  });
}

function pngResponse() {
  const bytes = new Uint8Array([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]);
  return new Response(bytes, {
    status: 200,
    headers: { 'Content-Type': 'image/png' },
  });
}

function buildTenQuestions(q5Mark: 'B' | 'E', q5Stale: boolean): SheetQuestionReviewDto[] {
  const list: SheetQuestionReviewDto[] = [];
  for (let n = 1; n <= 10; n++) {
    const isQ5 = n === 5;
    const currentMark = isQ5 ? q5Mark : 'A';
    const correctOption = isQ5 ? 'E' : 'A';
    list.push({
      questionNumber: n,
      statement: `Enunciado da questão ${n}`,
      correctOption,
      readingMark: isQ5 ? 'B' : 'A',
      readingConfidence: isQ5 ? 0.65 : 0.95,
      currentMark,
      answerSource: isQ5 && q5Mark === 'E' ? 'TEACHER' : 'VLM',
      correct: currentMark === correctOption,
      deterministicBlock: `Questão ${n}. Enunciado da questão ${n}\nSua resposta: ${currentMark}.`,
      feedback: {
        paragraph:
          isQ5 && !q5Stale && q5Mark === 'E'
            ? 'Você acertou: a alternativa E é a correta.'
            : `Parágrafo inicial da questão ${n}.`,
        source: 'LLM',
        stale: isQ5 ? q5Stale : false,
        vlmCallId: 40,
        updatedAt: q5Stale ? '2026-12-17T12:05:00Z' : '2026-12-17T12:10:00Z',
      },
      flags: isQ5
        ? [{ id: 500 + n, type: 'LOW_CONFIDENCE', questionNumber: n, resolved: false }]
        : [],
    });
  }
  return list;
}

describe('Revisão de folha e publicação de resultados (Spec 16)', () => {
  const originalInnerWidth = window.innerWidth;

  afterEach(() => {
    Object.defineProperty(window, 'innerWidth', {
      configurable: true,
      writable: true,
      value: originalInnerWidth,
    });
    act(() => {
      window.dispatchEvent(new Event('resize'));
    });
  });

  it('CA-16.5: exibe foto e leitura lado a lado em 1280 px e alterna para abas em 360 px', async () => {
    const user = userEvent.setup();
    setAuthToken('jwt-docente');

    Object.defineProperty(window, 'innerWidth', {
      configurable: true,
      writable: true,
      value: 1280,
    });

    const sheetDetail: AnswerSheetDetailDto = {
      id: 901,
      assessmentId: 77,
      assessmentTitle: 'Avaliação fictícia — Algoritmos',
      classroomId: 7,
      classroomName: 'Algoritmos e Estruturas de Dados',
      classroomTerm: '2027/1',
      originalFilename: 'G001_igor.png',
      imageMime: 'image/png',
      status: 'AWAITING_REVIEW',
      attempts: 1,
      lastError: null,
      studentId: 301,
      studentName: 'Igor Almeida',
      studentRa: '7160001',
      raFinal: '7160001',
      score: 9,
      reviewedByName: null,
      reviewedAt: null,
      publishedAt: null,
      createdAt: '2026-12-17T12:00:00Z',
      reading: {
        id: 800,
        vlmCallId: 39,
        jsonValid: true,
        raRead: '7160001',
        raFormatValid: true,
        raConfidence: 0.96,
        createdAt: '2026-12-17T12:00:00Z',
      },
      sheetFlags: [],
      questions: buildTenQuestions('B', false),
      canMarkReviewed: true,
      reviewBlockers: [],
      previousSheetId: null,
      nextSheetId: null,
      nextPendingSheetId: null,
    };

    vi.spyOn(globalThis, 'fetch').mockImplementation(async (input, init) => {
      const url = typeof input === 'string' ? input : input.toString();
      const method = init?.method ?? 'GET';
      if (url === '/api/me') {
        return jsonResponse({
          id: 10,
          name: 'Prof. Ricardo',
          email: 'ricardo@utfpr.edu.br',
          role: 'TEACHER',
          student: null,
        });
      }
      if (url === '/api/sheets/901' && method === 'GET') {
        return jsonResponse(sheetDetail);
      }
      if (url === '/api/sheets/901/image' && method === 'GET') {
        return pngResponse();
      }
      if (url === '/api/classrooms/7/students' && method === 'GET') {
        return jsonResponse([]);
      }
      return jsonResponse({}, 404);
    });

    renderAppAt('/professor/folhas/901/revisao');

    // Em 1280 px: foto e leitura lado a lado visíveis simultaneamente
    expect(await screen.findByTestId('review-layout-side-by-side')).toBeInTheDocument();
    expect(
      await screen.findByAltText(MENSAGENS.revisao.fotoAlt('G001_igor.png')),
    ).toBeInTheDocument();
    expect(screen.getByText('Questão 5')).toBeInTheDocument();
    expect(screen.queryByRole('tablist')).not.toBeInTheDocument();

    // Em 360 px: foto e leitura em abas
    Object.defineProperty(window, 'innerWidth', {
      configurable: true,
      writable: true,
      value: 360,
    });
    act(() => {
      window.dispatchEvent(new Event('resize'));
    });

    expect(await screen.findByTestId('review-layout-tabs')).toBeInTheDocument();
    expect(
      await screen.findByAltText(MENSAGENS.revisao.fotoAlt('G001_igor.png')),
    ).toBeInTheDocument();
    expect(screen.getByRole('tablist')).toBeInTheDocument();
    expect(screen.queryByText('Questão 5')).not.toBeInTheDocument();

    await user.click(screen.getByRole('tab', { name: MENSAGENS.revisao.abaLeitura }));
    expect(await screen.findByText('Questão 5')).toBeInTheDocument();
  });

  it(
    'CA-16.2 / CA-16.3: bloqueia revisão sem aluno ou com feedback desatualizado, corrige Q5 atualizando nota e conclui revisão',
    async () => {
    const user = userEvent.setup();
    setAuthToken('jwt-docente');

    Object.defineProperty(window, 'innerWidth', {
      configurable: true,
      writable: true,
      value: 1280,
    });

    const students: StudentDto[] = [
      {
        id: 301,
        classroomId: 7,
        name: 'Igor Almeida',
        ra: '7160001',
        accountStatus: 'LINKED',
        pendingInviteCode: null,
        pendingInviteExpiresAt: null,
        associatedSheetsCount: 0,
        createdAt: '2026-12-16T10:00:00Z',
      },
    ];

    let sheetState: AnswerSheetDetailDto = {
      id: 901,
      assessmentId: 77,
      assessmentTitle: 'Avaliação fictícia — Algoritmos',
      classroomId: 7,
      classroomName: 'Algoritmos e Estruturas de Dados',
      classroomTerm: '2027/1',
      originalFilename: 'G001_igor.png',
      imageMime: 'image/png',
      status: 'AWAITING_REVIEW',
      attempts: 1,
      lastError: null,
      studentId: null,
      studentName: null,
      studentRa: null,
      raFinal: null,
      score: 9,
      reviewedByName: null,
      reviewedAt: null,
      publishedAt: null,
      createdAt: '2026-12-17T12:00:00Z',
      reading: {
        id: 800,
        vlmCallId: 39,
        jsonValid: true,
        raRead: '12?4567',
        raFormatValid: false,
        raConfidence: 0.62,
        createdAt: '2026-12-17T12:00:00Z',
      },
      sheetFlags: [{ id: 1, type: 'RA_INVALID', questionNumber: null, resolved: false }],
      questions: buildTenQuestions('B', false),
      canMarkReviewed: false,
      reviewBlockers: ['A folha não possui aluno associado (selecione um aluno da turma).'],
      previousSheetId: null,
      nextSheetId: null,
      nextPendingSheetId: null,
    };

    vi.spyOn(globalThis, 'fetch').mockImplementation(async (input, init) => {
      const url = typeof input === 'string' ? input : input.toString();
      const method = init?.method ?? 'GET';

      if (url === '/api/me') {
        return jsonResponse({
          id: 10,
          name: 'Prof. Ricardo',
          email: 'ricardo@utfpr.edu.br',
          role: 'TEACHER',
          student: null,
        });
      }
      if (url === '/api/sheets/901' && method === 'GET') {
        return jsonResponse(sheetState);
      }
      if (url === '/api/sheets/901/image' && method === 'GET') {
        return pngResponse();
      }
      if (url === '/api/classrooms/7/students' && method === 'GET') {
        return jsonResponse(students);
      }
      if (url === '/api/sheets/901/answers' && method === 'PUT') {
        const body = JSON.parse(String(init?.body ?? '{}')) as {
          studentId?: number;
          answers?: { questionNumber: number; mark: 'B' | 'E' }[];
        };
        if (body.studentId === 301) {
          sheetState = {
            ...sheetState,
            studentId: 301,
            studentName: 'Igor Almeida',
            studentRa: '7160001',
            raFinal: '7160001',
            sheetFlags: [{ id: 1, type: 'RA_INVALID', questionNumber: null, resolved: true }],
            canMarkReviewed: true,
            reviewBlockers: [],
          };
        }
        if (body.answers?.some((a) => a.questionNumber === 5 && a.mark === 'E')) {
          sheetState = {
            ...sheetState,
            score: 10,
            questions: buildTenQuestions('E', true),
            canMarkReviewed: false,
            reviewBlockers: [
              'Questão 5: parágrafo de feedback desatualizado após alteração da marcação.',
            ],
          };
        }
        return jsonResponse(sheetState);
      }
      if (url.startsWith('/api/sheets/901/feedback/regenerate') && method === 'POST') {
        sheetState = {
          ...sheetState,
          questions: buildTenQuestions('E', false),
          canMarkReviewed: true,
          reviewBlockers: [],
        };
        return jsonResponse(sheetState);
      }
      if (url === '/api/sheets/901/review' && method === 'POST') {
        sheetState = {
          ...sheetState,
          status: 'REVIEWED',
          reviewedByName: 'Prof. Ricardo',
          reviewedAt: '2026-12-17T12:15:00Z',
        };
        return jsonResponse(sheetState);
      }
      return jsonResponse({}, 404);
    });

    renderAppAt('/professor/folhas/901/revisao');

    // CA-16.2: sem aluno associado, botão "Marcar como revisada" está desabilitado e exibe pendência
    expect(
      await screen.findByText(/A folha não possui aluno associado/i),
    ).toBeInTheDocument();
    expect(
      screen.getByRole('button', { name: MENSAGENS.revisao.botaoMarcarRevisada }),
    ).toBeDisabled();

    // Associa o aluno Igor Almeida (7160001)
    const studentCombo = screen.getByLabelText(MENSAGENS.revisao.campoSelecionarAluno);
    await user.click(studentCombo);
    await user.click(await screen.findByText('Igor Almeida (7160001)'));
    await user.click(screen.getByRole('button', { name: MENSAGENS.revisao.botaoAssociarAluno }));

    expect(
      await screen.findByText('Aluno associado: Igor Almeida (7160001)'),
    ).toBeInTheDocument();

    // CA-16.3: corrige a marcação da questão 5 de B para E -> nota vai para 10 / 10, Q5 fica desatualizada e leitura original mantém B
    const q5Card = screen.getByTestId('review-question-card-5');
    await user.click(within(q5Card).getByRole('button', { name: 'E' }));

    expect(await screen.findByText('Nota: 10 / 10')).toBeInTheDocument();
    expect(
      await screen.findByText(MENSAGENS.revisao.avisoParagrafoDesatualizado),
    ).toBeInTheDocument();
    expect(within(screen.getByTestId('review-question-card-5')).getByText(/Lido VLM: B/i)).toBeInTheDocument();
    expect(
      screen.getByRole('button', { name: MENSAGENS.revisao.botaoMarcarRevisada }),
    ).toBeDisabled();

    // Regenera o feedback para resolver o parágrafo desatualizado e marca como revisada
    await user.click(screen.getByRole('button', { name: MENSAGENS.revisao.botaoRegenerarFeedback }));
    expect(
      await screen.findByDisplayValue('Você acertou: a alternativa E é a correta.'),
    ).toBeInTheDocument();

    const markReviewedBtn = screen.getByRole('button', {
      name: MENSAGENS.revisao.botaoMarcarRevisada,
    });
    expect(markReviewedBtn).toBeEnabled();
    await user.click(markReviewedBtn);

    expect(await screen.findByText('Revisada')).toBeInTheDocument();
  },
  15000);

  it('exibe resumo de publicação na fila da avaliação, publica revisadas e permite despublicar', async () => {
    const user = userEvent.setup();
    setAuthToken('jwt-docente');

    const readyAssessment: AssessmentDetailDto = {
      id: 77,
      classroomId: 7,
      classroomName: 'Algoritmos e Estruturas de Dados',
      classroomTerm: '2027/1',
      title: 'Avaliação fictícia — Algoritmos',
      appliedOn: '2027-06-10',
      layoutVersion: '1.2',
      status: 'READY',
      sheetCount: 2,
      canMarkReady: true,
      missingItems: [],
      questions: [],
      createdAt: '2026-12-16T12:00:00Z',
    };

    const sheets: AnswerSheetSummaryDto[] = [
      {
        id: 901,
        assessmentId: 77,
        batchId: 10,
        originalFilename: 'G001_revisada.png',
        imageKey: 'a'.repeat(64),
        status: 'REVIEWED',
        attempts: 1,
        nextAttemptAt: '2026-12-17T12:00:00Z',
        lastError: null,
        studentId: 301,
        studentName: 'Igor Almeida',
        studentRa: '7160001',
        raRead: '7160001',
        jsonValid: true,
        score: 10,
        flagCount: 0,
        unresolvedFlagTypes: [],
        minConfidence: 0.94,
        createdAt: '2026-12-17T12:00:00Z',
      },
      {
        id: 902,
        assessmentId: 77,
        batchId: 10,
        originalFilename: 'G002_pendente.png',
        imageKey: 'b'.repeat(64),
        status: 'AWAITING_REVIEW',
        attempts: 1,
        nextAttemptAt: '2026-12-17T12:00:00Z',
        lastError: null,
        studentId: null,
        studentName: null,
        studentRa: null,
        raRead: '9998887',
        jsonValid: true,
        score: 8,
        flagCount: 1,
        unresolvedFlagTypes: ['RA_NOT_FOUND'],
        minConfidence: 0.88,
        createdAt: '2026-12-17T12:01:00Z',
      },
    ];

    vi.spyOn(globalThis, 'fetch').mockImplementation(async (input, init) => {
      const url = typeof input === 'string' ? input : input.toString();
      const method = init?.method ?? 'GET';

      if (url === '/api/me') {
        return jsonResponse({
          id: 10,
          name: 'Prof. Ricardo',
          email: 'ricardo@utfpr.edu.br',
          role: 'TEACHER',
          student: null,
        });
      }
      if (url === '/api/assessments/77' && method === 'GET') {
        return jsonResponse(readyAssessment);
      }
      if (url === '/api/assessments/77/sheets' && method === 'GET') {
        return jsonResponse(sheets);
      }
      if (url === '/api/assessments/77/publish' && method === 'POST') {
        if (sheets[0]) {
          sheets[0].status = 'PUBLISHED';
        }
        const res: PublishSheetsResultDto = {
          publishedCount: 1,
          skippedCount: 1,
          publishedSheetIds: [901],
          skipped: [
            {
              sheetId: 902,
              originalFilename: 'G002_pendente.png',
              status: 'AWAITING_REVIEW',
              reason: 'Aguardando revisão do professor.',
            },
          ],
        };
        return jsonResponse(res);
      }
      if (url === '/api/sheets/901/unpublish' && method === 'POST') {
        if (sheets[0]) {
          sheets[0].status = 'AWAITING_REVIEW';
        }
        return jsonResponse({
          id: 901,
          assessmentId: 77,
          status: 'AWAITING_REVIEW',
        });
      }
      return jsonResponse({}, 404);
    });

    renderAppAt('/professor/avaliacoes/77/folhas');

    expect(await screen.findByText('Revisadas: 1')).toBeInTheDocument();
    expect(screen.getByText('Pendentes: 1')).toBeInTheDocument();
    expect(screen.getByText('Publicadas: 0')).toBeInTheDocument();

    await user.click(
      screen.getByRole('button', { name: MENSAGENS.folhas.publicacao.botaoPublicarRevisadas }),
    );

    expect(
      await screen.findByText(
        /Publicação concluída: 1 folha\(s\) publicada\(s\) e 1 mantida\(s\) fora da publicação/i,
      ),
    ).toBeInTheDocument();
    expect(screen.getByText(/Aguardando revisão do professor/i)).toBeInTheDocument();
    expect(await screen.findByText('Publicadas: 1')).toBeInTheDocument();

    // Despublica a folha 901
    await user.click(screen.getByRole('button', { name: MENSAGENS.folhas.botaoDespublicar }));
    expect(await screen.findByText('Publicadas: 0')).toBeInTheDocument();
    expect(screen.getByText('Pendentes: 2')).toBeInTheDocument();
  });
});
