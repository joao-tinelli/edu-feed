import { MENSAGENS } from '../utils/mensagens';
import { ApiError, apiFetch } from './client';
import { getAuthToken } from './tokenStore';
import type {
  AnswerSheetDetailDto,
  AnswerSheetStatus,
  AnswerSheetSummaryDto,
  ProblemDetail,
  PublishSheetsRequest,
  PublishSheetsResultDto,
  ReviewFlagType,
  UpdateQuestionFeedbackRequest,
  UpdateSheetAnswersRequest,
  UploadBatchResultDto,
} from './types';

export function uploadAnswerSheetsApi(
  assessmentId: number,
  files: File[],
): Promise<UploadBatchResultDto> {
  const formData = new FormData();
  for (const file of files) {
    formData.append('files', file);
  }
  return apiFetch<UploadBatchResultDto>(`/api/assessments/${assessmentId}/uploads`, {
    method: 'POST',
    body: formData,
  });
}

export function listAssessmentSheetsApi(
  assessmentId: number,
  status?: AnswerSheetStatus,
  flagType?: ReviewFlagType,
): Promise<AnswerSheetSummaryDto[]> {
  const params = new URLSearchParams();
  if (status) params.set('status', status);
  if (flagType) params.set('flagType', flagType);
  const qs = params.toString();
  return apiFetch<AnswerSheetSummaryDto[]>(
    `/api/assessments/${assessmentId}/sheets${qs ? `?${qs}` : ''}`,
  );
}

export function reprocessSheetApi(sheetId: number): Promise<AnswerSheetSummaryDto> {
  return apiFetch<AnswerSheetSummaryDto>(`/api/sheets/${sheetId}/reprocess`, {
    method: 'POST',
  });
}

export function getSheetDetailApi(sheetId: number): Promise<AnswerSheetDetailDto> {
  return apiFetch<AnswerSheetDetailDto>(`/api/sheets/${sheetId}`);
}

export async function fetchSheetImageSourceApi(
  sheetId: number,
): Promise<{ url: string; revoke: () => void }> {
  const headers = new Headers({
    Accept: 'image/jpeg, image/png, application/problem+json',
  });
  const token = getAuthToken();
  if (token) {
    headers.set('Authorization', `Bearer ${token}`);
  }

  let response: Response;
  try {
    response = await fetch(`/api/sheets/${sheetId}/image`, { method: 'GET', headers });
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

  const blob = await response.blob();
  if (typeof URL.createObjectURL === 'function') {
    const objectUrl = URL.createObjectURL(blob);
    return {
      url: objectUrl,
      revoke: () => URL.revokeObjectURL(objectUrl),
    };
  }

  const bytes = new Uint8Array(await blob.arrayBuffer());
  let binary = '';
  for (const byte of bytes) {
    binary += String.fromCharCode(byte);
  }
  const mime = blob.type || 'image/png';
  const base64 = typeof btoa === 'function' ? btoa(binary) : '';
  return {
    url: `data:${mime};base64,${base64}`,
    revoke: () => {},
  };
}

export function updateSheetAnswersApi(
  sheetId: number,
  payload: UpdateSheetAnswersRequest,
): Promise<AnswerSheetDetailDto> {
  return apiFetch<AnswerSheetDetailDto>(`/api/sheets/${sheetId}/answers`, {
    method: 'PUT',
    body: JSON.stringify(payload),
  });
}

export function updateQuestionFeedbackApi(
  sheetId: number,
  questionNumber: number,
  payload: UpdateQuestionFeedbackRequest,
): Promise<AnswerSheetDetailDto> {
  return apiFetch<AnswerSheetDetailDto>(
    `/api/sheets/${sheetId}/feedback/${questionNumber}`,
    {
      method: 'PUT',
      body: JSON.stringify(payload),
    },
  );
}

export function regenerateSheetFeedbackApi(
  sheetId: number,
  replaceTeacherEdits = false,
): Promise<AnswerSheetDetailDto> {
  return apiFetch<AnswerSheetDetailDto>(
    `/api/sheets/${sheetId}/feedback/regenerate?replaceTeacherEdits=${replaceTeacherEdits}`,
    {
      method: 'POST',
      body: JSON.stringify({ replaceTeacherEdits }),
    },
  );
}

export function markSheetReviewedApi(sheetId: number): Promise<AnswerSheetDetailDto> {
  return apiFetch<AnswerSheetDetailDto>(`/api/sheets/${sheetId}/review`, {
    method: 'POST',
  });
}

export function publishAssessmentSheetsApi(
  assessmentId: number,
  payload?: PublishSheetsRequest,
): Promise<PublishSheetsResultDto> {
  return apiFetch<PublishSheetsResultDto>(`/api/assessments/${assessmentId}/publish`, {
    method: 'POST',
    body: payload ? JSON.stringify(payload) : undefined,
  });
}

export function unpublishSheetApi(sheetId: number): Promise<AnswerSheetDetailDto> {
  return apiFetch<AnswerSheetDetailDto>(`/api/sheets/${sheetId}/unpublish`, {
    method: 'POST',
  });
}
