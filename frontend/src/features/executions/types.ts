import type { GraphDefinition } from '@/features/graph/types'

export type ExecutionStatus =
  | 'QUEUED'
  | 'RUNNING'
  | 'SUCCEEDED'
  | 'FAILED'
  | 'CANCELLING'
  | 'CANCELLED'
  | 'TIMED_OUT'
  | 'COMPENSATING'
  | 'COMPENSATED'

export type TaskStatus =
  | 'BLOCKED'
  | 'READY'
  | 'LEASED'
  | 'RUNNING'
  | 'SUCCEEDED'
  | 'FAILED'
  | 'RETRY_WAIT'
  | 'CANCELLED'
  | 'TIMED_OUT'
  | 'DEAD_LETTERED'
  | 'COMPENSATING'
  | 'COMPENSATED'

export type AttemptStatus = 'RUNNING' | 'SUCCEEDED' | 'FAILED' | 'LEASE_EXPIRED' | 'CANCELLED'

export interface TaskError {
  code?: string | null
  message?: string | null
}

export interface TaskExecution {
  id: string
  workflowExecutionId: string
  taskKey: string
  taskType: string
  status: TaskStatus
  attempt: number
  compensation: boolean
  input?: unknown
  output?: unknown
  error?: TaskError
  availableAt?: string
  startedAt?: string
  completedAt?: string
}

export interface TaskAttempt {
  attempt: number
  status: AttemptStatus
  workerName?: string
  error?: TaskError
  startedAt: string
  finishedAt?: string
}

export interface TaskRun {
  task: TaskExecution
  attempts: TaskAttempt[]
}

export interface ExecutionSummary {
  id: string
  workflowId: string
  workflowName: string
  versionNumber: number
  status: ExecutionStatus
  createdAt: string
  startedAt?: string
  completedAt?: string
}

export interface ExecutionDetail {
  summary: ExecutionSummary
  input?: unknown
  output?: unknown
  error?: string
  deadlineAt?: string
  graph: GraphDefinition
  tasks: TaskRun[]
}
