import { apiFetch } from './client';
import type {
  AuthResponse,
  InviteDto,
  InvitePreview,
  LoginRequest,
  MeResponse,
  RegisterRequest,
} from './types';

export function loginApi(payload: LoginRequest): Promise<AuthResponse> {
  return apiFetch<AuthResponse>('/api/auth/login', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function registerApi(payload: RegisterRequest): Promise<AuthResponse> {
  return apiFetch<AuthResponse>('/api/auth/register', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function inspectInviteApi(code: string): Promise<InvitePreview> {
  const normalized = encodeURIComponent(code.trim().toUpperCase());
  return apiFetch<InvitePreview>(`/api/auth/invites/${normalized}`);
}

export function getMeApi(): Promise<MeResponse> {
  return apiFetch<MeResponse>('/api/me');
}

export function createTeacherInviteApi(): Promise<InviteDto> {
  return apiFetch<InviteDto>('/api/admin/invites', {
    method: 'POST',
  });
}

export function listTeacherInvitesApi(): Promise<InviteDto[]> {
  return apiFetch<InviteDto[]>('/api/admin/invites');
}
