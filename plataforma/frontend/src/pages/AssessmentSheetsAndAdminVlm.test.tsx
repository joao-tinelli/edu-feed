import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it, vi } from 'vitest';
import { setAuthToken } from '../api/tokenStore';
import type {
  AnswerSheetSummaryDto,
  AssessmentDetailDto,
  UploadBatchResultDto,
  VlmCallPageDto,
} from '../api/types';
import { hasActiveQueueSheets } from '../features/sheet/useSheets';
import { renderAppAt } from '../test/renderApp';
import { MENSAGENS } from '../utils/mensagens';

function jsonResponse(body: unknown, status = 200) {
  return new Response(JSON.stringify(body), {
    status,
    headers: { 'Content-Type': 'application/json' },
  });
}

describe('Telas de envio/fila de folhas e auditoria VLM (Spec 13)', () => {
  it('CA-13.2 / CA-13.3 / CA-13.6: envia lote com lista de rejeitados, exibe contadores/polling e reprocessa folha FAILED', async () => {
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
      sheetCount: 1,
      canMarkReady: true,
      missingItems: [],
      questions: [],
      createdAt: '2026-12-16T12:00:00Z',
    };

    const sheets: AnswerSheetSummaryDto[] = [
      {
        id: 500,
        assessmentId: 77,
        batchId: 10,
        originalFilename: 'G002_ruim.jpg',
        imageKey: 'c'.repeat(64),
        status: 'AWAITING_REVIEW',
        attempts: 1,
        nextAttemptAt: '2026-12-16T12:00:00Z',
        lastError: null,
        studentId: 20,
        studentName: 'Maria Souza',
        studentRa: '9020139',
        raRead: '9020139',
        jsonValid: true,
        score: 8,
        flagCount: 2,
        createdAt: '2026-12-16T12:00:00Z',
      },
      {
        id: 501,
        assessmentId: 77,
        batchId: 10,
        originalFilename: 'folha_erro400.jpg',
        imageKey: 'a'.repeat(64),
        status: 'FAILED',
        attempts: 1,
        nextAttemptAt: '2026-12-16T12:00:00Z',
        lastError: 'Erro de configuração (HTTP 400).',
        studentId: null,
        studentName: null,
        studentRa: null,
        raRead: null,
        jsonValid: null,
        score: null,
        flagCount: 0,
        createdAt: '2026-12-16T12:00:00Z',
      },
    ];

    expect(hasActiveQueueSheets(sheets)).toBe(false);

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
      if (url === '/api/assessments/77/uploads' && method === 'POST') {
        const queued: AnswerSheetSummaryDto = {
          id: 502,
          assessmentId: 77,
          batchId: 11,
          originalFilename: 'G001_boa.jpg',
          imageKey: 'b'.repeat(64),
          status: 'QUEUED',
          attempts: 0,
          nextAttemptAt: '2026-12-16T12:05:00Z',
          lastError: null,
          studentId: null,
          studentName: null,
          studentRa: null,
          raRead: null,
          jsonValid: null,
          score: null,
          flagCount: 0,
          createdAt: '2026-12-16T12:05:00Z',
        };
        sheets.unshift(queued);

        const batchResult: UploadBatchResultDto = {
          batchId: 11,
          acceptedCount: 1,
          rejectedCount: 2,
          accepted: [queued],
          rejected: [
            {
              filename: 'falsa.jpg',
              reason: 'Formato de arquivo inválido. Envie apenas imagens JPEG ou PNG autênticas.',
            },
            {
              filename: 'duplicada.jpg',
              reason: 'Esta imagem já foi enviada para esta avaliação (arquivo duplicado).',
            },
          ],
        };
        return jsonResponse(batchResult);
      }
      if (url === '/api/sheets/501/reprocess' && method === 'POST') {
        const target = sheets.find((s) => s.id === 501)!;
        target.status = 'QUEUED';
        target.lastError = null;
        target.attempts = 0;
        return jsonResponse(target);
      }
      return jsonResponse({}, 404);
    });

    renderAppAt('/professor/avaliacoes/77/folhas');

    // Exibe orientação ao fotografar e folha com falha
    expect(
      await screen.findByText(/Posicione a folha inteira no quadro, reta e sem sombra/i),
    ).toBeInTheDocument();
    expect(await screen.findByText('folha_erro400.jpg')).toBeInTheDocument();
    expect(screen.getByText('Erro de configuração (HTTP 400).')).toBeInTheDocument();
    expect(screen.getByText('8 / 10')).toBeInTheDocument();
    expect(screen.getByText('2 sinal(is)')).toBeInTheDocument();

    // Seleciona e envia arquivos em lote (válido + inválido + duplicado)
    const fileInput = screen.getByLabelText(MENSAGENS.folhas.campoArquivos);
    const f1 = new File(['jpeg-bytes'], 'G001_boa.jpg', { type: 'image/jpeg' });
    const f2 = new File(['texto'], 'falsa.jpg', { type: 'image/jpeg' });
    const f3 = new File(['dup'], 'duplicada.jpg', { type: 'image/jpeg' });
    await user.upload(fileInput, [f1, f2, f3]);

    await user.click(screen.getByRole('button', { name: MENSAGENS.folhas.botaoEnviarFotos }));

    // Lista motivos de rejeição individuais e mostra polling ativo para o item na fila
    expect(
      await screen.findByText(/Envio processado: 1 foto\(s\) aceita\(s\) na fila e 2 rejeitada\(s\)/i),
    ).toBeInTheDocument();
    expect(screen.getByText(/Formato de arquivo inválido/i)).toBeInTheDocument();
    expect(screen.getByText(/arquivo duplicado/i)).toBeInTheDocument();
    expect(await screen.findByText('G001_boa.jpg')).toBeInTheDocument();
    expect(screen.getByText(MENSAGENS.folhas.pollingAtivo)).toBeInTheDocument();
    expect(hasActiveQueueSheets(sheets)).toBe(true);

    // CA-13.6: Reprocessar folha FAILED recoloca em QUEUED
    await user.click(screen.getByRole('button', { name: MENSAGENS.folhas.botaoReprocessar }));
    expect(await screen.findByText('Na fila: 2')).toBeInTheDocument();
  });

  it('RF05: administrador consulta tabela de VlmCall e filtra por modelo', async () => {
    const user = userEvent.setup();
    setAuthToken('jwt-admin');

    let lastRequestedUrl = '';

    vi.spyOn(globalThis, 'fetch').mockImplementation(async (input) => {
      const url = typeof input === 'string' ? input : input.toString();
      if (url === '/api/me') {
        return jsonResponse({
          id: 1,
          name: 'Admin EduFeed',
          email: 'admin@edufeed.local',
          role: 'ADMIN',
          student: null,
        });
      }
      if (url.startsWith('/api/admin/vlm-calls')) {
        lastRequestedUrl = url;
        const page: VlmCallPageDto = {
          content: [
            {
              id: 91,
              createdAt: '2026-12-16T14:00:00Z',
              pacificDay: '2026-12-16',
              purpose: 'READING',
              answerSheetId: 502,
              provider: 'simulated',
              modelRequested: 'gemma-4-31b-it',
              modelVersion: 'gemma-4-31b-it-simulated',
              promptVersion: 'leitura_v2',
              promptHash: 'f5482776eb49ac0c',
              attempt: 1,
              httpStatus: 200,
              outcome: 'OK',
              jsonValid: true,
              latencyMs: 340,
              tokensIn: 1500,
              tokensOut: 210,
              tokensThinking: 8,
              costUsd: 0,
              costEquivalentUsd: null,
              error: null,
            },
          ],
          page: 0,
          size: 20,
          totalElements: 1,
          totalPages: 1,
        };
        return jsonResponse(page);
      }
      return jsonResponse({}, 404);
    });

    renderAppAt('/admin/chamadas-vlm');

    expect(await screen.findByText('gemma-4-31b-it-simulated')).toBeInTheDocument();
    expect(screen.getByText('340 ms')).toBeInTheDocument();
    expect(screen.getByText('1500 / 210 / 8')).toBeInTheDocument();

    await user.type(
      screen.getByLabelText(MENSAGENS.adminChamadasVlm.filtroModelo),
      'gemma-4-31b-it',
    );
    expect(lastRequestedUrl).toContain('model=gemma-4-31b-it');
  });
});
