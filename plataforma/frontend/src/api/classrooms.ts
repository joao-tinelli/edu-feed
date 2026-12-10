import { apiFetch } from './client';
import type {
  ClassroomDto,
  ClassroomRequest,
  CreateStudentRequest,
  CsvImportResultDto,
  StudentDto,
  StudentInviteDto,
  UpdateStudentRequest,
} from './types';

export function listClassroomsApi(): Promise<ClassroomDto[]> {
  return apiFetch<ClassroomDto[]>('/api/classrooms');
}

export function createClassroomApi(payload: ClassroomRequest): Promise<ClassroomDto> {
  return apiFetch<ClassroomDto>('/api/classrooms', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function getClassroomApi(classroomId: number): Promise<ClassroomDto> {
  return apiFetch<ClassroomDto>(`/api/classrooms/${classroomId}`);
}

export function updateClassroomApi(
  classroomId: number,
  payload: ClassroomRequest,
): Promise<ClassroomDto> {
  return apiFetch<ClassroomDto>(`/api/classrooms/${classroomId}`, {
    method: 'PUT',
    body: JSON.stringify(payload),
  });
}

export function deleteClassroomApi(classroomId: number): Promise<void> {
  return apiFetch<void>(`/api/classrooms/${classroomId}`, {
    method: 'DELETE',
  });
}

export function listStudentsApi(classroomId: number): Promise<StudentDto[]> {
  return apiFetch<StudentDto[]>(`/api/classrooms/${classroomId}/students`);
}

export function createStudentApi(
  classroomId: number,
  payload: CreateStudentRequest,
): Promise<StudentDto> {
  return apiFetch<StudentDto>(`/api/classrooms/${classroomId}/students`, {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function importStudentsCsvApi(
  classroomId: number,
  file: File,
): Promise<CsvImportResultDto> {
  const formData = new FormData();
  formData.append('file', file);
  return apiFetch<CsvImportResultDto>(`/api/classrooms/${classroomId}/students/import`, {
    method: 'POST',
    body: formData,
  });
}

export function updateStudentApi(
  studentId: number,
  payload: UpdateStudentRequest,
): Promise<StudentDto> {
  return apiFetch<StudentDto>(`/api/students/${studentId}`, {
    method: 'PUT',
    body: JSON.stringify(payload),
  });
}

export function deleteStudentApi(studentId: number): Promise<void> {
  return apiFetch<void>(`/api/students/${studentId}`, {
    method: 'DELETE',
  });
}

export function generateStudentInviteApi(studentId: number): Promise<StudentInviteDto> {
  return apiFetch<StudentInviteDto>(`/api/students/${studentId}/invite`, {
    method: 'POST',
  });
}
