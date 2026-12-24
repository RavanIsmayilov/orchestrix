import { queryOptions, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { request } from '@/shared/api/http'
import type { Page } from '@/shared/api/page'
import { useNotify } from '@/shared/ui/toaster'
import { isFinished } from './status'
import type { ExecutionDetail, ExecutionStatus, ExecutionSummary, TaskExecution } from './types'

const LIST_INTERVAL_MS = 5_000
const DETAIL_INTERVAL_MS = 2_000
const PAGE_SIZE = 30

export const executionKeys = {
  all: ['executions'] as const,
  list: (filter: ExecutionFilter) => ['executions', 'list', filter] as const,
  detail: (id: string) => ['executions', 'detail', id] as const,
}

export interface ExecutionFilter {
  status?: ExecutionStatus
  workflowId?: string
}

export const executionsQuery = (filter: ExecutionFilter = {}) =>
  queryOptions({
    queryKey: executionKeys.list(filter),
    queryFn: ({ signal }) => {
      const params = new URLSearchParams({ size: String(PAGE_SIZE), ...filter })
      return request<Page<ExecutionSummary>>(`/executions?${params}`, { signal })
    },
    refetchInterval: LIST_INTERVAL_MS,
  })

export const useExecution = (id: string) =>
  useQuery({
    queryKey: executionKeys.detail(id),
    queryFn: ({ signal }) => request<ExecutionDetail>(`/executions/${id}`, { signal }),
    refetchInterval: ({ state }) =>
      state.data && isFinished(state.data.summary.status) ? false : DETAIL_INTERVAL_MS,
  })

export function useStartExecution(workflowId: string) {
  const client = useQueryClient()
  return useMutation({
    mutationFn: ({ input, idempotencyKey }: { input: unknown; idempotencyKey: string }) =>
      request<{ id: string }>(`/workflows/${workflowId}/executions`, {
        method: 'POST',
        headers: { 'Idempotency-Key': idempotencyKey },
        body: { input },
      }),
    onSuccess: () => client.invalidateQueries({ queryKey: executionKeys.all }),
  })
}

export function useCancelExecution({ id, workflowId }: ExecutionSummary) {
  const client = useQueryClient()
  const notify = useNotify()
  return useMutation({
    mutationFn: () =>
      request(`/workflows/${workflowId}/executions/${id}/cancel`, { method: 'POST' }),
    onSuccess: () => notify.success('Cancelling. Running tasks finish first.'),
    onError: notify.error,
    onSettled: () => client.invalidateQueries({ queryKey: executionKeys.all }),
  })
}

export function useTaskAction() {
  const client = useQueryClient()
  const notify = useNotify()

  const refresh = () =>
    Promise.all([
      client.invalidateQueries({ queryKey: executionKeys.all }),
      client.invalidateQueries({ queryKey: ['dead-letter'] }),
    ])

  const retry = useMutation({
    mutationFn: (task: TaskExecution) => request(`/tasks/${task.id}/retry`, { method: 'POST' }),
    onSuccess: (_, task) => notify.success(`Retrying ${task.taskKey}`),
    onError: notify.error,
    onSettled: refresh,
  })

  const skip = useMutation({
    mutationFn: ({ task, reason }: { task: TaskExecution; reason: string }) =>
      request(`/tasks/${task.id}/skip`, { method: 'POST', body: { resolution: reason } }),
    onSuccess: (_, { task }) => notify.success(`Skipped ${task.taskKey}`),
    onSettled: refresh,
  })

  return { retry, skip }
}
