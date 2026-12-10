import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { createTeacherInviteApi, listTeacherInvitesApi } from '../../api/auth';
import type { ApiError } from '../../api/client';
import type { InviteDto } from '../../api/types';

export const ADMIN_INVITES_QUERY_KEY = ['admin', 'invites'] as const;

export function useTeacherInvitesQuery() {
  return useQuery<InviteDto[], ApiError>({
    queryKey: ADMIN_INVITES_QUERY_KEY,
    queryFn: listTeacherInvitesApi,
  });
}

export function useCreateTeacherInviteMutation() {
  const queryClient = useQueryClient();
  return useMutation<InviteDto, ApiError, void>({
    mutationFn: () => createTeacherInviteApi(),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ADMIN_INVITES_QUERY_KEY });
    },
  });
}
