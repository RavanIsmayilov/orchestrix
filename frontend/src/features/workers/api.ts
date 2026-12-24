import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { request } from '@/shared/api/http'
import { useNotify } from '@/shared/ui/toaster'
import type { NewWorker, Worker } from './types'

const WORKERS = ['workers']
const REFRESH_MS = 5_000

export const useWorkers = () =>
  useQuery({
    queryKey: WORKERS,
    queryFn: ({ signal }) => request<Worker[]>('/workers', { signal }),
    refetchInterval: REFRESH_MS,
  })

export function useRegisterWorker() {
  const client = useQueryClient()
  return useMutation({
    mutationFn: async (worker: NewWorker) => {
      const { id, name } = await request<Worker>('/workers', { method: 'POST', body: worker })
      return request<{ rawKey: string }>(`/workers/${id}/api-keys`, {
        method: 'POST',
        body: { name },
      })
    },
    onSettled: () => client.invalidateQueries({ queryKey: WORKERS }),
  })
}

export function useDrainWorker() {
  const client = useQueryClient()
  const notify = useNotify()
  return useMutation({
    mutationFn: ({ id }: Worker) => request(`/workers/${id}/drain`, { method: 'POST' }),
    onSuccess: (_, { name }) => notify.success(`${name} takes no new tasks`),
    onError: notify.error,
    onSettled: () => client.invalidateQueries({ queryKey: WORKERS }),
  })
}
