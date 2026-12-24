import { formatDuration, secondsUntil } from '@/shared/lib/time'
import { TASK_STATUS } from './status'
import type { TaskAttempt, TaskRun, TaskStatus } from './types'

export const attemptDuration = ({ startedAt, finishedAt }: TaskAttempt, now: number) =>
  (finishedAt ? Date.parse(finishedAt) : now) - Date.parse(startedAt)

export const isSkipped = ({ task }: TaskRun) =>
  typeof task.output === 'object' &&
  task.output !== null &&
  'skipped' in task.output &&
  task.output.skipped === true

export function describeRun(run: TaskRun, now: number) {
  const { status, availableAt } = run.task
  const attempt = run.attempts.at(-1)
  if (isSkipped(run)) return 'Skipped'
  if (status === 'SUCCEEDED' && attempt)
    return `Done in ${formatDuration(attemptDuration(attempt, now))}`
  if (status === 'RUNNING' && attempt)
    return `Running for ${formatDuration(attemptDuration(attempt, now))}`
  if (status === 'RETRY_WAIT' && availableAt) return `Retry in ${secondsUntil(availableAt, now)} s`
  if (status === 'DEAD_LETTERED') return `Failed ${countAttempts(run.task.attempt)}`
  return TASK_STATUS[status].label
}

const countAttempts = (count: number) => (count === 1 ? 'once' : `${count} times`)

const ATTENTION_ORDER: TaskStatus[] = ['DEAD_LETTERED', 'RETRY_WAIT', 'RUNNING', 'LEASED', 'READY']

export function runToShowFirst(runs: TaskRun[]) {
  for (const status of ATTENTION_ORDER) {
    const match = runs.find((run) => run.task.status === status)
    if (match) return match
  }
  return runs.filter((run) => run.attempts.length > 0).at(-1) ?? runs[0]
}
