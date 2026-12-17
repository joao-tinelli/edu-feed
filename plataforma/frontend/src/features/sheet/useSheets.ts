import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import type { ApiError } from '../../api/client';
import {
  getSheetDetailApi,
  listAssessmentSheetsApi,
  markSheetReviewedApi,
  publishAssessmentSheetsApi,
  regenerateSheetFeedbackApi,
  reprocessSheetApi,
  unpublishSheetApi,
  updateQuestionFeedbackApi,
  updateSheetAnswersApi,
  uploadAnswerSheetsApi,
} from '../../api/sheets';
import type {
  AnswerSheetDetailDto,
  AnswerSheetSummaryDto,
  PublishSheetsRequest,
  PublishSheetsResultDto,
  UpdateQuestionFeedbackRequest,
  UpdateSheetAnswersRequest,
  UploadBatchResultDto,
} from '../../api/types';
import { assessmentDetailKey } from '../assessment/useAssessments';

export const SHEETS_POLL_INTERVAL_MS = 5000;

export const assessmentSheetsKey = (assessmentId: number) =>
  ['teacher', 'assessments', assessmentId, 'sheets'] as const;

export const sheetDetailKey = (sheetId: number) =>
  ['teacher', 'sheets', sheetId] as const;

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

export function useSheetDetailQuery(sheetId: number) {
  return useQuery<AnswerSheetDetailDto, ApiError>({
    queryKey: sheetDetailKey(sheetId),
    queryFn: () => getSheetDetailApi(sheetId),
    enabled: Number.isFinite(sheetId) && sheetId > 0,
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
    onSuccess: (_, sheetId) => {
      void qc.invalidateQueries({ queryKey: assessmentSheetsKey(assessmentId) });
      void qc.invalidateQueries({ queryKey: sheetDetailKey(sheetId) });
    },
  });
}

export function useUpdateSheetAnswersMutation(sheetId: number) {
  const qc = useQueryClient();
  return useMutation<AnswerSheetDetailDto, ApiError, UpdateSheetAnswersRequest>({
    mutationFn: (payload) => updateSheetAnswersApi(sheetId, payload),
    onSuccess: (updated) => {
      qc.setQueryData(sheetDetailKey(sheetId), updated);
      void qc.invalidateQueries({ queryKey: assessmentSheetsKey(updated.assessmentId) });
    },
  });
}

export function useUpdateQuestionFeedbackMutation(sheetId: number) {
  const qc = useQueryClient();
  return useMutation<
    AnswerSheetDetailDto,
    ApiError,
    { questionNumber: number; payload: UpdateQuestionFeedbackRequest }
  >({
    mutationFn: ({ questionNumber, payload }) =>
      updateQuestionFeedbackApi(sheetId, questionNumber, payload),
    onSuccess: (updated) => {
      qc.setQueryData(sheetDetailKey(sheetId), updated);
      void qc.invalidateQueries({ queryKey: assessmentSheetsKey(updated.assessmentId) });
    },
  });
}

export function useRegenerateSheetFeedbackMutation(sheetId: number) {
  const qc = useQueryClient();
  return useMutation<AnswerSheetDetailDto, ApiError, boolean>({
    mutationFn: (replaceTeacherEdits) =>
      regenerateSheetFeedbackApi(sheetId, replaceTeacherEdits),
    onSuccess: (updated) => {
      qc.setQueryData(sheetDetailKey(sheetId), updated);
      void qc.invalidateQueries({ queryKey: assessmentSheetsKey(updated.assessmentId) });
    },
  });
}

export function useMarkSheetReviewedMutation(sheetId: number) {
  const qc = useQueryClient();
  return useMutation<AnswerSheetDetailDto, ApiError, void>({
    mutationFn: () => markSheetReviewedApi(sheetId),
    onSuccess: (updated) => {
      qc.setQueryData(sheetDetailKey(sheetId), updated);
      void qc.invalidateQueries({ queryKey: assessmentSheetsKey(updated.assessmentId) });
    },
  });
}

export function usePublishAssessmentSheetsMutation(assessmentId: number) {
  const qc = useQueryClient();
  return useMutation<PublishSheetsResultDto, ApiError, PublishSheetsRequest | undefined>({
    mutationFn: (payload) => publishAssessmentSheetsApi(assessmentId, payload),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: assessmentSheetsKey(assessmentId) });
      void qc.invalidateQueries({ queryKey: ['teacher', 'sheets'] });
    },
  });
}

export function useUnpublishSheetMutation(assessmentId?: number) {
  const qc = useQueryClient();
  return useMutation<AnswerSheetDetailDto, ApiError, number>({
    mutationFn: (sheetId) => unpublishSheetApi(sheetId),
    onSuccess: (updated, sheetId) => {
      qc.setQueryData(sheetDetailKey(sheetId), updated);
      const targetAssessmentId = assessmentId ?? updated.assessmentId;
      void qc.invalidateQueries({ queryKey: assessmentSheetsKey(targetAssessmentId) });
    },
  });
}
