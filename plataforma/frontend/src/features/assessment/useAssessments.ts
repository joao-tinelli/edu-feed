import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  approveJustificationsApi,
  createAssessmentApi,
  draftJustificationsApi,
  getAssessmentApi,
  listClassroomAssessmentsApi,
  markAssessmentReadyApi,
  reopenAssessmentDraftApi,
  triggerAnswerSheetDownload,
  updateAssessmentApi,
} from '../../api/assessments';
import type { ApiError } from '../../api/client';
import type {
  AssessmentDetailDto,
  AssessmentSummaryDto,
  CreateAssessmentRequest,
  UpdateAssessmentRequest,
} from '../../api/types';
import { CLASSROOMS_KEY, classroomDetailKey } from '../classroom/useClassrooms';

export const classroomAssessmentsKey = (classroomId: number) =>
  ['teacher', 'classrooms', classroomId, 'assessments'] as const;

export const assessmentDetailKey = (assessmentId: number) =>
  ['teacher', 'assessments', assessmentId] as const;

export function useClassroomAssessmentsQuery(classroomId: number) {
  return useQuery<AssessmentSummaryDto[], ApiError>({
    queryKey: classroomAssessmentsKey(classroomId),
    queryFn: () => listClassroomAssessmentsApi(classroomId),
    enabled: Number.isFinite(classroomId) && classroomId > 0,
  });
}

export function useAssessmentDetailQuery(assessmentId: number) {
  return useQuery<AssessmentDetailDto, ApiError>({
    queryKey: assessmentDetailKey(assessmentId),
    queryFn: () => getAssessmentApi(assessmentId),
    enabled: Number.isFinite(assessmentId) && assessmentId > 0,
  });
}

export function useCreateAssessmentMutation(classroomId: number) {
  const qc = useQueryClient();
  return useMutation<AssessmentDetailDto, ApiError, CreateAssessmentRequest>({
    mutationFn: (payload) => createAssessmentApi(classroomId, payload),
    onSuccess: (created) => {
      qc.setQueryData(assessmentDetailKey(created.id), created);
      void qc.invalidateQueries({ queryKey: classroomAssessmentsKey(classroomId) });
      void qc.invalidateQueries({ queryKey: classroomDetailKey(classroomId) });
      void qc.invalidateQueries({ queryKey: CLASSROOMS_KEY });
    },
  });
}

export function useUpdateAssessmentMutation(assessmentId: number) {
  const qc = useQueryClient();
  return useMutation<AssessmentDetailDto, ApiError, UpdateAssessmentRequest>({
    mutationFn: (payload) => updateAssessmentApi(assessmentId, payload),
    onSuccess: (updated) => {
      qc.setQueryData(assessmentDetailKey(assessmentId), updated);
      void qc.invalidateQueries({ queryKey: classroomAssessmentsKey(updated.classroomId) });
    },
  });
}

export function useDraftJustificationsMutation(assessmentId: number) {
  const qc = useQueryClient();
  return useMutation<AssessmentDetailDto, ApiError, number>({
    mutationFn: (questionNumber) => draftJustificationsApi(assessmentId, questionNumber),
    onSuccess: (updated) => {
      qc.setQueryData(assessmentDetailKey(assessmentId), updated);
    },
  });
}

export function useApproveJustificationsMutation(assessmentId: number) {
  const qc = useQueryClient();
  return useMutation<AssessmentDetailDto, ApiError, number>({
    mutationFn: (questionNumber) => approveJustificationsApi(assessmentId, questionNumber),
    onSuccess: (updated) => {
      qc.setQueryData(assessmentDetailKey(assessmentId), updated);
    },
  });
}

export function useMarkAssessmentReadyMutation(assessmentId: number) {
  const qc = useQueryClient();
  return useMutation<AssessmentDetailDto, ApiError, void>({
    mutationFn: () => markAssessmentReadyApi(assessmentId),
    onSuccess: (updated) => {
      qc.setQueryData(assessmentDetailKey(assessmentId), updated);
      void qc.invalidateQueries({ queryKey: classroomAssessmentsKey(updated.classroomId) });
    },
  });
}

export function useReopenAssessmentDraftMutation(assessmentId: number) {
  const qc = useQueryClient();
  return useMutation<AssessmentDetailDto, ApiError, void>({
    mutationFn: () => reopenAssessmentDraftApi(assessmentId),
    onSuccess: (updated) => {
      qc.setQueryData(assessmentDetailKey(assessmentId), updated);
      void qc.invalidateQueries({ queryKey: classroomAssessmentsKey(updated.classroomId) });
    },
  });
}

export function useDownloadAnswerSheetMutation() {
  return useMutation<void, ApiError, void>({
    mutationFn: triggerAnswerSheetDownload,
  });
}
