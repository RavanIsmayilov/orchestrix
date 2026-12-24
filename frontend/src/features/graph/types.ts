export interface RetryPolicy {
  maxAttempts: number
  initialDelaySeconds: number
  multiplier: number
  maximumDelaySeconds: number
  jitterFactor: number
  retryableErrorCodes?: string[]
}

export interface TaskDefinition {
  taskKey: string
  taskType: string
  queue: string
  dependsOn?: string[]
  timeoutSeconds?: number
  retryPolicy?: RetryPolicy
  condition?: string
  compensationTaskKey?: string
  priority?: number
  inputMapping?: Record<string, unknown>
  outputMapping?: Record<string, unknown>
}

export interface GraphDefinition {
  tasks: TaskDefinition[]
}

const DEFAULT_MAX_ATTEMPTS = 3

export const maxAttemptsOf = (task?: TaskDefinition) =>
  task?.retryPolicy?.maxAttempts ?? DEFAULT_MAX_ATTEMPTS

export function mainTasks({ tasks }: GraphDefinition) {
  const undoKeys = new Set(tasks.map((task) => task.compensationTaskKey))
  return tasks.filter((task) => !undoKeys.has(task.taskKey))
}
