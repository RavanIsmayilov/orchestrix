import { useQuery } from '@tanstack/react-query'
import { request } from '@/shared/api/http'
import { useHasRole } from '@/shared/api/session'

const COUNT_INTERVAL_MS = 10_000

export const useTeam = (tenantId?: string) =>
  useQuery({
    queryKey: ['team', tenantId],
    queryFn: () => request<{ name: string }>(`/tenants/${tenantId}`),
    enabled: Boolean(tenantId),
    staleTime: Number.POSITIVE_INFINITY,
  })

export function useOpenDeadLetters() {
  const allowed = useHasRole('OWNER', 'ADMIN', 'OPERATOR')
  const { data } = useQuery({
    queryKey: ['dead-letter', 'count'],
    queryFn: () => request<{ deadLetteredTasks: number }>('/ops/summary'),
    refetchInterval: COUNT_INTERVAL_MS,
    enabled: allowed,
  })
  return data?.deadLetteredTasks ?? 0
}
