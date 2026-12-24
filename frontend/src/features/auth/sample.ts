import type { TaskRun, TaskStatus } from '@/features/executions/types'
import type { GraphDefinition } from '@/features/graph/types'

const edges: Record<string, string[]> = {
  'validate-order': [],
  'reserve-stock': ['validate-order'],
  'charge-card': ['validate-order'],
  'pack-order': ['reserve-stock'],
  'book-courier': ['charge-card'],
}

export const sampleGraph: GraphDefinition = {
  tasks: Object.entries(edges).map(([taskKey, dependsOn]) => ({
    taskKey,
    dependsOn,
    taskType: 'sample',
    queue: 'sample',
  })),
}

const statuses: Record<string, [TaskStatus, number]> = {
  'validate-order': ['SUCCEEDED', 400],
  'reserve-stock': ['SUCCEEDED', 1_200],
  'charge-card': ['SUCCEEDED', 2_100],
  'pack-order': ['RUNNING', 0],
  'book-courier': ['DEAD_LETTERED', 1_600],
}

export function sampleRuns(): TaskRun[] {
  const now = Date.now()
  return Object.entries(statuses).map(([taskKey, [status, duration]]) => ({
    task: {
      id: taskKey,
      workflowExecutionId: 'sample',
      taskKey,
      taskType: 'sample',
      status,
      attempt: 1,
      compensation: false,
    },
    attempts: [
      {
        attempt: 1,
        status: status === 'RUNNING' ? 'RUNNING' : 'SUCCEEDED',
        startedAt: new Date(now - duration).toISOString(),
        finishedAt: status === 'RUNNING' ? undefined : new Date(now).toISOString(),
      },
    ],
  }))
}
