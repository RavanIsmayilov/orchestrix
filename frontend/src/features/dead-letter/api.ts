import { useQuery } from '@tanstack/react-query'
import type { ExecutionSummary, TaskExecution } from '@/features/executions/types'
import { request } from '@/shared/api/http'
import type { Page } from '@/shared/api/page'

const REFRESH_MS = 5_000

export interface DeadLetter {
  task: TaskExecution
  execution: ExecutionSummary
}

export const useDeadLetters = () =>
  useQuery({
    queryKey: ['dead-letter', 'list'],
    queryFn: ({ signal }) => request<Page<DeadLetter>>('/dead-letter?size=100', { signal }),
    refetchInterval: REFRESH_MS,
  })
