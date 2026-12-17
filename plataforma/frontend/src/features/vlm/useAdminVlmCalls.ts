import { useQuery } from '@tanstack/react-query';
import { listAdminVlmCallsApi } from '../../api/adminVlmCalls';
import type { ApiError } from '../../api/client';
import type { AdminVlmCallsFilter, VlmCallPageDto } from '../../api/types';

export const adminVlmCallsKey = (filter: AdminVlmCallsFilter) =>
  ['admin', 'vlm-calls', filter] as const;

export function useAdminVlmCallsQuery(filter: AdminVlmCallsFilter) {
  return useQuery<VlmCallPageDto, ApiError>({
    queryKey: adminVlmCallsKey(filter),
    queryFn: () => listAdminVlmCallsApi(filter),
  });
}
