import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  createClassroomApi,
  createStudentApi,
  deleteClassroomApi,
  deleteStudentApi,
  generateStudentInviteApi,
  getClassroomApi,
  importStudentsCsvApi,
  listClassroomsApi,
  listStudentsApi,
  updateClassroomApi,
  updateStudentApi,
} from '../../api/classrooms';
import type { ApiError } from '../../api/client';
import type {
  ClassroomDto,
  ClassroomRequest,
  CreateStudentRequest,
  CsvImportResultDto,
  StudentDto,
  StudentInviteDto,
  UpdateStudentRequest,
} from '../../api/types';

export const CLASSROOMS_KEY = ['teacher', 'classrooms'] as const;
export const classroomDetailKey = (id: number) => ['teacher', 'classrooms', id] as const;
export const classroomStudentsKey = (id: number) =>
  ['teacher', 'classrooms', id, 'students'] as const;

export function useClassroomsQuery() {
  return useQuery<ClassroomDto[], ApiError>({
    queryKey: CLASSROOMS_KEY,
    queryFn: listClassroomsApi,
  });
}

export function useClassroomDetailQuery(classroomId: number) {
  return useQuery<ClassroomDto, ApiError>({
    queryKey: classroomDetailKey(classroomId),
    queryFn: () => getClassroomApi(classroomId),
    enabled: Number.isFinite(classroomId) && classroomId > 0,
  });
}

export function useStudentsQuery(classroomId: number) {
  return useQuery<StudentDto[], ApiError>({
    queryKey: classroomStudentsKey(classroomId),
    queryFn: () => listStudentsApi(classroomId),
    enabled: Number.isFinite(classroomId) && classroomId > 0,
  });
}

export function useCreateClassroomMutation() {
  const qc = useQueryClient();
  return useMutation<ClassroomDto, ApiError, ClassroomRequest>({
    mutationFn: createClassroomApi,
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: CLASSROOMS_KEY });
    },
  });
}

export function useUpdateClassroomMutation() {
  const qc = useQueryClient();
  return useMutation<ClassroomDto, ApiError, { id: number; payload: ClassroomRequest }>({
    mutationFn: ({ id, payload }) => updateClassroomApi(id, payload),
    onSuccess: (_, vars) => {
      void qc.invalidateQueries({ queryKey: CLASSROOMS_KEY });
      void qc.invalidateQueries({ queryKey: classroomDetailKey(vars.id) });
    },
  });
}

export function useDeleteClassroomMutation() {
  const qc = useQueryClient();
  return useMutation<void, ApiError, number>({
    mutationFn: deleteClassroomApi,
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: CLASSROOMS_KEY });
    },
  });
}

export function useCreateStudentMutation(classroomId: number) {
  const qc = useQueryClient();
  return useMutation<StudentDto, ApiError, CreateStudentRequest>({
    mutationFn: (payload) => createStudentApi(classroomId, payload),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: classroomStudentsKey(classroomId) });
      void qc.invalidateQueries({ queryKey: classroomDetailKey(classroomId) });
      void qc.invalidateQueries({ queryKey: CLASSROOMS_KEY });
    },
  });
}

export function useUpdateStudentMutation(classroomId: number) {
  const qc = useQueryClient();
  return useMutation<StudentDto, ApiError, { studentId: number; payload: UpdateStudentRequest }>({
    mutationFn: ({ studentId, payload }) => updateStudentApi(studentId, payload),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: classroomStudentsKey(classroomId) });
    },
  });
}

export function useDeleteStudentMutation(classroomId: number) {
  const qc = useQueryClient();
  return useMutation<void, ApiError, number>({
    mutationFn: deleteStudentApi,
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: classroomStudentsKey(classroomId) });
      void qc.invalidateQueries({ queryKey: classroomDetailKey(classroomId) });
      void qc.invalidateQueries({ queryKey: CLASSROOMS_KEY });
    },
  });
}

export function useImportStudentsCsvMutation(classroomId: number) {
  const qc = useQueryClient();
  return useMutation<CsvImportResultDto, ApiError, File>({
    mutationFn: (file) => importStudentsCsvApi(classroomId, file),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: classroomStudentsKey(classroomId) });
      void qc.invalidateQueries({ queryKey: classroomDetailKey(classroomId) });
      void qc.invalidateQueries({ queryKey: CLASSROOMS_KEY });
    },
  });
}

export function useGenerateStudentInviteMutation(classroomId: number) {
  const qc = useQueryClient();
  return useMutation<StudentInviteDto, ApiError, number>({
    mutationFn: (studentId) => generateStudentInviteApi(studentId),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: classroomStudentsKey(classroomId) });
    },
  });
}
