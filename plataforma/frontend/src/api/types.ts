export type Role = 'TEACHER' | 'STUDENT' | 'ADMIN';

export type InviteStatus = 'PENDING' | 'USED' | 'EXPIRED';

export interface ProblemDetail {
  type?: string;
  title?: string;
  status?: number;
  detail?: string;
  instance?: string;
  code?: string;
  errors?: Record<string, string>;
}

export interface StudentProfile {
  studentId: number;
  studentName: string;
  ra: string;
  classroomId: number;
  classroomName: string;
  classroomTerm: string;
}

export interface MeResponse {
  id: number;
  name: string;
  email: string;
  role: Role;
  student: StudentProfile | null;
}

export interface AuthResponse {
  token: string;
  user: MeResponse;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface RegisterRequest {
  code: string;
  name: string;
  email: string;
  password: string;
}

export interface InvitePreview {
  code: string;
  role: Role;
  expiresAt: string;
  studentName: string | null;
  classroomName: string | null;
  classroomTerm: string | null;
}

export interface InviteDto {
  id: number;
  code: string;
  role: Role;
  status: InviteStatus;
  createdAt: string;
  expiresAt: string;
  usedAt: string | null;
  usedByName: string | null;
  usedByEmail: string | null;
}
