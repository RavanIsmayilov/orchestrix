import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import type { DeadLetter } from '@/features/dead-letter/api'
import type { ExecutionDetail } from '@/features/executions/types'
import type { Workflow } from '@/features/workflows/types'
import { request } from '@/shared/api/http'
import type { Page } from '@/shared/api/page'
import { startDemo } from '.'
import { nextCronTime } from './cron'

const MINUTE = 60_000
const post = <T>(path: string, body: unknown = {}) => request<T>(path, { method: 'POST', body })

async function send<T>(call: Promise<T>) {
  await vi.advanceTimersByTimeAsync(200)
  return call
}

const chance = (value: number) => vi.spyOn(Math, 'random').mockReturnValue(value)

async function startOrder() {
  const { content } = await send(request<Page<Workflow>>('/workflows'))
  const orders = content.find(({ key }) => key === 'order-fulfilment')
  const { id } = await send(post<{ id: string }>(`/workflows/${orders?.id}/executions`))
  return `/executions/${id}`
}

beforeEach(() => {
  vi.useFakeTimers()
  sessionStorage.clear()
})

afterEach(() => {
  vi.useRealTimers()
  vi.restoreAllMocks()
})

test('an order runs to the end', async () => {
  chance(0.9)
  startDemo()
  const path = await startOrder()
  await vi.advanceTimersByTimeAsync(MINUTE)
  const { summary, tasks } = await send(request<ExecutionDetail>(path))
  expect(summary.status).toBe('SUCCEEDED')
  expect(tasks.every(({ task }) => task.status === 'SUCCEEDED')).toBe(true)
})

test('a courier that keeps failing waits in dead letter until a retry', async () => {
  chance(0.5)
  startDemo()
  const path = await startOrder()
  await vi.advanceTimersByTimeAsync(MINUTE)
  expect((await send(request<ExecutionDetail>(path))).summary.status).toBe('FAILED')

  const { content } = await send(request<Page<DeadLetter>>('/dead-letter'))
  const letter = content.find(({ execution }) => path.endsWith(execution.id))
  await send(post(`/tasks/${letter?.task.id}/retry`))
  await vi.advanceTimersByTimeAsync(MINUTE)

  const { summary, tasks } = await send(request<ExecutionDetail>(path))
  expect(summary.status).toBe('SUCCEEDED')
  expect(tasks.find(({ task }) => task.taskKey === 'book-courier')?.attempts).toHaveLength(4)
})

test('a cancelled order starts no new tasks', async () => {
  chance(0.9)
  startDemo()
  const path = await startOrder()
  await send(post(`/workflows/any${path}/cancel`))
  await vi.advanceTimersByTimeAsync(MINUTE)
  expect((await send(request<ExecutionDetail>(path))).summary.status).toBe('CANCELLED')
})

test.each([
  ['*/5 * * * *', new Date(2026, 0, 1, 10, 5)],
  ['30 6 * * 1-5', new Date(2026, 0, 2, 6, 30)],
  ['0 9 * * 7', new Date(2026, 0, 4, 9, 0)],
])('%s fires next at %s', (expression, expected) => {
  const thursday = new Date(2026, 0, 1, 10, 2).getTime()
  expect(nextCronTime(expression, thursday)).toBe(expected.getTime())
})

test.each(['nope', '61 * * * *', '* * * *', '0 0 31 2 *'])('%s is not valid', (expression) => {
  expect(() => nextCronTime(expression, 0)).toThrow('Invalid cron expression')
})
