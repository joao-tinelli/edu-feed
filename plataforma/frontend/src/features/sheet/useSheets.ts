import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import type { ApiError } from '../../api/client';
import {
  listAssessmentSheetsApi,
  reprocessSheetApi,
  uploadAnswerSheetsApi,
} from '../../api/sheets';
import type { AnswerSheetSummaryDto, UploadBatchResultDto } from '../../api/types';
import { assessmentDetailKey } from '../assessment/useAssessments';

export const SHEETS_POLL_INTERVAL_MS = 5000;

export const assessmentSheetsKey = (assessmentId: number) =>
  ['teacher', 'assessments', assessmentId, 'sheets'] as const;

export function hasActiveQueueSheets(sheets: AnswerSheetSummaryDto[] | undefined): boolean {
  if (!sheets || sheets.length === 0) {
    return false;
  }
  return sheets.some(
    (s) => s.status === 'QUEUED' || s.status === 'PROCESSING' || s.status === 'UNAVAILABLE',
  );
}

export function useAssessmentSheetsQuery(assessmentId: number) {
  return useQuery<AnswerSheetSummaryDto[], ApiError>({
    queryKey: assessmentSheetsKey(assessmentId),
    queryFn: () => listAssessmentSheetsApi(assessmentId),
    enabled: Number.isFinite(assessmentId) && assessmentId > 0,
    refetchInterval: (query) =>
      hasActiveQueueSheets(query.state.data) ? SHEETS_POLL_INTERVAL_MS : false,
  });
}

export function useUploadAnswerSheetsMutation(assessmentId: number) {
  const qc = useQueryClient();
  return useMutation<UploadBatchResultDto, ApiError, File[]>({
    mutationFn: (files) => uploadAnswerSheetsApi(assessmentId, files),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: assessmentSheetsKey(assessmentId) });
      void qc.invalidateQueries({ queryKey: assessmentDetailKey(assessmentId) });
    },
  });
}

export function useReprocessSheetMutation(assessmentId: number) {
  const qc = useQueryClient();
  return useMutation<AnswerSheetSummaryDto, ApiError, number>({
    mutationFn: (sheetId) => reprocessSheetApi(sheetId),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: assessmentSheetsKey(assessmentId) });
    },
  });
}
