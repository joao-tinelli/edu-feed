import { apiFetch } from './client';
import type { AdminVlmCallsFilter, VlmCallPageDto } from './types';

export function listAdminVlmCallsApi(
  filter: AdminVlmCallsFilter = {},
): Promise<VlmCallPageDto> {
  const params = new URLSearchParams();
  if (filter.from && filter.from.trim()) {
    params.set('from', filter.from.trim());
  }
  if (filter.to && filter.to.trim()) {
    params.set('to', filter.to.trim());
  }
  if (filter.purpose) {
    params.set('purpose', filter.purpose);
  }
  if (filter.model && filter.model.trim()) {
    params.set('model', filter.model.trim());
  }
  params.set('page', String(filter.page ?? 0));
  params.set('size', String(filter.size ?? 20));

  const query = params.toString();
  return apiFetch<VlmCallPageDto>(`/api/admin/vlm-calls?${query}`);
}
