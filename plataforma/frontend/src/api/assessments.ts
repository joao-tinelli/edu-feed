import { MENSAGENS } from '../utils/mensagens';
import { ApiError, apiFetch } from './client';
import { getAuthToken } from './tokenStore';
import type {
  AssessmentDetailDto,
  AssessmentSummaryDto,
  CreateAssessmentRequest,
  ProblemDetail,
  UpdateAssessmentRequest,
} from './types';

export function listClassroomAssessmentsApi(
  classroomId: number,
): Promise<AssessmentSummaryDto[]> {
  return apiFetch<AssessmentSummaryDto[]>(`/api/classrooms/${classroomId}/assessments`);
}

export function createAssessmentApi(
  classroomId: number,
  payload: CreateAssessmentRequest,
): Promise<AssessmentDetailDto> {
  return apiFetch<AssessmentDetailDto>(`/api/classrooms/${classroomId}/assessments`, {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function getAssessmentApi(assessmentId: number): Promise<AssessmentDetailDto> {
  return apiFetch<AssessmentDetailDto>(`/api/assessments/${assessmentId}`);
}

export function updateAssessmentApi(
  assessmentId: number,
  payload: UpdateAssessmentRequest,
): Promise<AssessmentDetailDto> {
  return apiFetch<AssessmentDetailDto>(`/api/assessments/${assessmentId}`, {
    method: 'PUT',
    body: JSON.stringify(payload),
  });
}

export function draftJustificationsApi(
  assessmentId: number,
  questionNumber: number,
): Promise<AssessmentDetailDto> {
  return apiFetch<AssessmentDetailDto>(
    `/api/assessments/${assessmentId}/questions/${questionNumber}/draft-justifications`,
    { method: 'POST' },
  );
}

export function approveJustificationsApi(
  assessmentId: number,
  questionNumber: number,
): Promise<AssessmentDetailDto> {
  return apiFetch<AssessmentDetailDto>(
    `/api/assessments/${assessmentId}/questions/${questionNumber}/approve-justifications`,
    { method: 'POST' },
  );
}

export function markAssessmentReadyApi(assessmentId: number): Promise<AssessmentDetailDto> {
  return apiFetch<AssessmentDetailDto>(`/api/assessments/${assessmentId}/ready`, {
    method: 'POST',
  });
}

export function reopenAssessmentDraftApi(assessmentId: number): Promise<AssessmentDetailDto> {
  return apiFetch<AssessmentDetailDto>(`/api/assessments/${assessmentId}/draft`, {
    method: 'POST',
  });
}

export async function downloadAnswerSheetTemplateBlobApi(): Promise<Blob> {
  const headers = new Headers({
    Accept: 'application/pdf, application/problem+json',
  });
  const token = getAuthToken();
  if (token) {
    headers.set('Authorization', `Bearer ${token}`);
  }

  let response: Response;
  try {
    response = await fetch('/api/answer-sheet-template.pdf', { method: 'GET', headers });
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

  return response.blob();
}

export async function triggerAnswerSheetDownload(): Promise<void> {
  const blob = await downloadAnswerSheetTemplateBlobApi();
  if (typeof URL.createObjectURL !== 'function') {
    return;
  }
  const objectUrl = URL.createObjectURL(blob);
  try {
    const anchor = document.createElement('a');
    anchor.href = objectUrl;
    anchor.download = 'folha_respostas_layout_1.2.pdf';
    document.body.appendChild(anchor);
    anchor.click();
    anchor.remove();
  } finally {
    URL.revokeObjectURL(objectUrl);
  }
}
