import { expect, test } from 'vitest'
import { describeRun, runToShowFirst } from './task-run'
import type { TaskExecution, TaskRun, TaskStatus } from './types'

const NOW = Date.parse('2026-01-01T12:00:00Z')

const run = (status: TaskStatus, task: Partial<TaskExecution> = {}, seconds?: number): TaskRun => ({
  task: {
    id: status,
    workflowExecutionId: 'execution',
    taskKey: status,
    taskType: 'demo',
    status,
    attempt: 1,
    compensation: false,
    ...task,
  },
  attempts: [
    {
      attempt: 1,
      status: 'RUNNING',
      startedAt: '2026-01-01T11:59:50Z',
      finishedAt: seconds ? new Date(NOW - 10_000 + seconds * 1000).toISOString() : undefined,
    },
  ],
})

test.each([
  ['Done in 2.0 s', run('SUCCEEDED', {}, 2)],
  ['Skipped', run('SUCCEEDED', { output: { skipped: true } }, 2)],
  ['Running for 10 s', run('RUNNING')],
  ['Retry in 4 s', run('RETRY_WAIT', { availableAt: '2026-01-01T12:00:04Z' }, 2)],
  ['Failed once', run('DEAD_LETTERED', {}, 2)],
  ['Failed 3 times', run('DEAD_LETTERED', { attempt: 3 }, 2)],
])('%s', (text, taskRun) => {
  expect(describeRun(taskRun, NOW)).toBe(text)
})

test('the task that needs a person is shown first', () => {
  const runs = [run('SUCCEEDED'), run('RUNNING'), run('DEAD_LETTERED')]
  expect(runToShowFirst(runs)?.task.status).toBe('DEAD_LETTERED')
})
