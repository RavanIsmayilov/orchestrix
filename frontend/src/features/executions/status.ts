import type { Tone } from '@/shared/ui/status'
import type { ExecutionStatus, TaskStatus } from './types'

interface StatusView {
  label: string
  tone: Tone
}

export const EXECUTION_STATUS: Record<ExecutionStatus, StatusView> = {
  QUEUED: { label: 'Queued', tone: 'idle' },
  RUNNING: { label: 'Running', tone: 'active' },
  SUCCEEDED: { label: 'Succeeded', tone: 'success' },
  FAILED: { label: 'Failed', tone: 'danger' },
  CANCELLING: { label: 'Cancelling', tone: 'waiting' },
  CANCELLED: { label: 'Cancelled', tone: 'idle' },
  TIMED_OUT: { label: 'Timed out', tone: 'danger' },
  COMPENSATING: { label: 'Undoing', tone: 'waiting' },
  COMPENSATED: { label: 'Failed and undone', tone: 'danger' },
}

export const TASK_STATUS: Record<TaskStatus, StatusView> = {
  BLOCKED: { label: 'Waits for other tasks', tone: 'idle' },
  READY: { label: 'Waits for a worker', tone: 'active' },
  LEASED: { label: 'Starting', tone: 'active' },
  RUNNING: { label: 'Running', tone: 'active' },
  SUCCEEDED: { label: 'Done', tone: 'success' },
  FAILED: { label: 'Failed', tone: 'danger' },
  RETRY_WAIT: { label: 'Waits for a retry', tone: 'waiting' },
  CANCELLED: { label: 'Cancelled', tone: 'idle' },
  TIMED_OUT: { label: 'Timed out', tone: 'danger' },
  DEAD_LETTERED: { label: 'In dead letter', tone: 'danger' },
  COMPENSATING: { label: 'Undoing', tone: 'waiting' },
  COMPENSATED: { label: 'Undone', tone: 'idle' },
}

const FINISHED = new Set<ExecutionStatus>([
  'SUCCEEDED',
  'FAILED',
  'CANCELLED',
  'TIMED_OUT',
  'COMPENSATED',
])

const CANCELLABLE = new Set<ExecutionStatus>(['QUEUED', 'RUNNING'])

const NEEDS_OPERATOR = new Set<TaskStatus>(['DEAD_LETTERED', 'RETRY_WAIT'])

export const isFinished = (status: ExecutionStatus) => FINISHED.has(status)
export const isCancellable = (status: ExecutionStatus) => CANCELLABLE.has(status)
export const needsOperator = (status: TaskStatus) => NEEDS_OPERATOR.has(status)
