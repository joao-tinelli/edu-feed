export type Role = 'TEACHER' | 'STUDENT' | 'ADMIN';

export type InviteStatus = 'PENDING' | 'USED' | 'EXPIRED';

export type StudentAccountStatus = 'NO_INVITE' | 'INVITE_PENDING' | 'LINKED';

export type AssessmentStatus = 'DRAFT' | 'READY';

export type JustificationStatus = 'DRAFT_LLM' | 'APPROVED';

export type OptionLetter = 'A' | 'B' | 'C' | 'D' | 'E';

export interface ProblemDetail {
  type?: string;
  title?: string;
  status?: number;
  detail?: string;
  instance?: string;
  code?: string;
  errors?: Record<string, string>;
  missingItems?: string[];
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

export interface ClassroomRequest {
  name: string;
  term: string;
}

export interface ClassroomDto {
  id: number;
  name: string;
  term: string;
  studentCount: number;
  assessmentCount: number;
  createdAt: string;
}

export interface CreateStudentRequest {
  name: string;
  ra: string;
}

export interface UpdateStudentRequest {
  name: string;
  ra: string;
  confirmRaChange?: boolean;
}

export interface StudentDto {
  id: number;
  classroomId: number;
  name: string;
  ra: string;
  accountStatus: StudentAccountStatus;
  pendingInviteCode: string | null;
  pendingInviteExpiresAt: string | null;
  associatedSheetsCount: number;
  createdAt: string;
}

export interface StudentInviteDto {
  studentId: number;
  studentName: string;
  ra: string;
  code: string;
  expiresAt: string;
}

export interface CsvRejectedLineDto {
  lineNumber: number;
  rawLine: string;
  reason: string;
}

export interface CsvImportResultDto {
  acceptedCount: number;
  rejectedCount: number;
  imported: StudentDto[];
  rejected: CsvRejectedLineDto[];
}

export interface CreateAssessmentRequest {
  title: string;
  appliedOn: string | null;
}

export interface UpdateOptionInput {
  letter: OptionLetter;
  text: string;
  justification: string;
}

export interface UpdateQuestionInput {
  number: number;
  statement: string;
  correctOption: OptionLetter | null;
  options: UpdateOptionInput[];
}

export interface UpdateAssessmentRequest {
  title: string;
  appliedOn: string | null;
  questions: UpdateQuestionInput[];
}

export interface OptionDto {
  id: number;
  letter: OptionLetter;
  text: string;
  justification: string;
  justificationStatus: JustificationStatus | null;
  draftVlmCallId: number | null;
}

export interface QuestionDto {
  id: number;
  number: number;
  statement: string;
  correctOption: OptionLetter | null;
  justificationsApproved: boolean;
  options: OptionDto[];
}

export interface AssessmentSummaryDto {
  id: number;
  classroomId: number;
  title: string;
  appliedOn: string | null;
  layoutVersion: string;
  status: AssessmentStatus;
  sheetCount: number;
  createdAt: string;
}

export interface AssessmentDetailDto {
  id: number;
  classroomId: number;
  classroomName: string;
  classroomTerm: string;
  title: string;
  appliedOn: string | null;
  layoutVersion: string;
  status: AssessmentStatus;
  sheetCount: number;
  canMarkReady: boolean;
  missingItems: string[];
  questions: QuestionDto[];
  createdAt: string;
}
