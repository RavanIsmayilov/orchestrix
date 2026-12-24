import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { request } from '@/shared/api/http'
import type { Page } from '@/shared/api/page'
import { useNotify } from '@/shared/ui/toaster'
import type { NewSchedule, Schedule } from './types'

const SCHEDULES = ['schedules']
const REFRESH_MS = 15_000

export const useSchedules = () =>
  useQuery({
    queryKey: SCHEDULES,
    queryFn: ({ signal }) => request<Page<Schedule>>('/schedules?size=100', { signal }),
    refetchInterval: REFRESH_MS,
  })

export function useCreateSchedule() {
  const client = useQueryClient()
  return useMutation({
    mutationFn: (schedule: NewSchedule) =>
      request<Schedule>('/schedules', { method: 'POST', body: schedule }),
    onSuccess: () => client.invalidateQueries({ queryKey: SCHEDULES }),
  })
}

export function useToggleSchedule() {
  const client = useQueryClient()
  const notify = useNotify()
  return useMutation({
    mutationFn: ({ id, status }: Schedule) =>
      request(`/schedules/${id}/${status === 'ACTIVE' ? 'pause' : 'resume'}`, { method: 'POST' }),
    onSuccess: (_, { name, status }) =>
      notify.success(`${status === 'ACTIVE' ? 'Paused' : 'Resumed'} ${name}`),
    onError: notify.error,
    onSettled: () => client.invalidateQueries({ queryKey: SCHEDULES }),
  })
}
