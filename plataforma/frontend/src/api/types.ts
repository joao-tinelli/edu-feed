export type Role = 'TEACHER' | 'STUDENT' | 'ADMIN';

export type InviteStatus = 'PENDING' | 'USED' | 'EXPIRED';

export type StudentAccountStatus = 'NO_INVITE' | 'INVITE_PENDING' | 'LINKED';

export type AssessmentStatus = 'DRAFT' | 'READY';

export type JustificationStatus = 'DRAFT_LLM' | 'APPROVED';

export type OptionLetter = 'A' | 'B' | 'C' | 'D' | 'E';

export type Mark = OptionLetter | 'BLANK' | 'MULTIPLE' | 'ILLEGIBLE';

export type AnswerSource = 'VLM' | 'TEACHER';

export type FeedbackSource = 'LLM' | 'TEACHER';

export type ReviewFlagType =
  | 'RA_INVALID'
  | 'RA_NOT_FOUND'
  | 'RA_DUPLICATE'
  | 'MULTIPLE'
  | 'ILLEGIBLE'
  | 'JSON_INVALID'
  | 'LOW_CONFIDENCE'
  | 'FEEDBACK_PENDING';

export type AnswerSheetStatus =
  | 'QUEUED'
  | 'PROCESSING'
  | 'UNAVAILABLE'
  | 'FAILED'
  | 'AWAITING_REVIEW'
  | 'REVIEWED'
  | 'PUBLISHED';

export type VlmPurpose = 'READING' | 'FEEDBACK' | 'JUSTIFICATION_DRAFT';

export type VlmOutcome =
  | 'OK'
  | 'UNAVAILABLE'
  | 'QUOTA_DAY'
  | 'RATE_LIMITED'
  | 'CONFIG_ERROR'
  | 'NETWORK';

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

export interface AnswerSheetSummaryDto {
  id: number;
  assessmentId: number;
  batchId: number;
  originalFilename: string;
  imageKey: string;
  status: AnswerSheetStatus;
  attempts: number;
  nextAttemptAt: string;
  lastError: string | null;
  studentId: number | null;
  studentName: string | null;
  studentRa: string | null;
  raRead: string | null;
  jsonValid: boolean | null;
  score: number | null;
  flagCount: number;
  unresolvedFlagTypes?: ReviewFlagType[];
  minConfidence?: number | null;
  reviewedAt?: string | null;
  publishedAt?: string | null;
  createdAt: string;
}

export interface ReviewFlagDto {
  id: number;
  type: ReviewFlagType;
  questionNumber: number | null;
  resolved: boolean;
}

export interface SheetReadingDto {
  id: number;
  vlmCallId: number;
  jsonValid: boolean;
  raRead: string | null;
  raFormatValid: boolean;
  raConfidence: number | null;
  createdAt: string;
}

export interface QuestionFeedbackDto {
  paragraph: string;
  source: FeedbackSource;
  stale: boolean;
  vlmCallId: number | null;
  updatedAt: string;
}

export interface SheetQuestionReviewDto {
  questionNumber: number;
  statement: string;
  correctOption: OptionLetter;
  readingMark: Mark | null;
  readingConfidence: number | null;
  currentMark: Mark;
  answerSource: AnswerSource;
  correct: boolean;
  deterministicBlock: string;
  feedback: QuestionFeedbackDto | null;
  flags: ReviewFlagDto[];
}

export interface AnswerSheetDetailDto {
  id: number;
  assessmentId: number;
  assessmentTitle: string;
  classroomId: number;
  classroomName: string;
  classroomTerm: string;
  originalFilename: string;
  imageMime: string;
  status: AnswerSheetStatus;
  attempts: number;
  lastError: string | null;
  studentId: number | null;
  studentName: string | null;
  studentRa: string | null;
  raFinal: string | null;
  score: number | null;
  reviewedByName: string | null;
  reviewedAt: string | null;
  publishedAt: string | null;
  createdAt: string;
  reading: SheetReadingDto | null;
  sheetFlags: ReviewFlagDto[];
  questions: SheetQuestionReviewDto[];
  canMarkReviewed: boolean;
  reviewBlockers: string[];
  previousSheetId: number | null;
  nextSheetId: number | null;
  nextPendingSheetId: number | null;
}

export interface QuestionMarkInput {
  questionNumber: number;
  mark: Mark;
}

export interface UpdateSheetAnswersRequest {
  studentId?: number | null;
  answers?: QuestionMarkInput[];
}

export interface UpdateQuestionFeedbackRequest {
  paragraph: string;
}

export interface PublishSheetsRequest {
  sheetIds?: number[];
}

export interface SkippedPublishSheetDto {
  sheetId: number;
  originalFilename: string;
  status: AnswerSheetStatus;
  reason: string;
}

export interface PublishSheetsResultDto {
  publishedCount: number;
  skippedCount: number;
  publishedSheetIds: number[];
  skipped: SkippedPublishSheetDto[];
}

export interface UploadRejectedFileDto {
  filename: string;
  reason: string;
}

export interface UploadBatchResultDto {
  batchId: number | null;
  acceptedCount: number;
  rejectedCount: number;
  accepted: AnswerSheetSummaryDto[];
  rejected: UploadRejectedFileDto[];
}

export interface VlmCallDto {
  id: number;
  createdAt: string;
  pacificDay: string;
  purpose: VlmPurpose;
  answerSheetId: number | null;
  provider: string;
  modelRequested: string;
  modelVersion: string | null;
  promptVersion: string;
  promptHash: string;
  attempt: number;
  httpStatus: number | null;
  outcome: VlmOutcome;
  jsonValid: boolean | null;
  latencyMs: number;
  tokensIn: number | null;
  tokensOut: number | null;
  tokensThinking: number | null;
  costUsd: number;
  costEquivalentUsd: number | null;
  error: string | null;
}

export interface VlmCallPageDto {
  content: VlmCallDto[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface AdminVlmCallsFilter {
  from?: string;
  to?: string;
  purpose?: VlmPurpose | '';
  model?: string;
  page?: number;
  size?: number;
}
