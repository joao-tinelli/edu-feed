import { apiFetch } from './client';
import type {
  AnswerSheetStatus,
  AnswerSheetSummaryDto,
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
): Promise<AnswerSheetSummaryDto[]> {
  const qs = status ? `?status=${encodeURIComponent(status)}` : '';
  return apiFetch<AnswerSheetSummaryDto[]>(`/api/assessments/${assessmentId}/sheets${qs}`);
}

export function reprocessSheetApi(sheetId: number): Promise<AnswerSheetSummaryDto> {
  return apiFetch<AnswerSheetSummaryDto>(`/api/sheets/${sheetId}/reprocess`, {
    method: 'POST',
  });
}
