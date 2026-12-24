import { isFinished } from '@/features/executions/status'
import type { ExecutionDetail, TaskRun } from '@/features/executions/types'
import type { GraphDefinition } from '@/features/graph/types'
import type { Workflow } from '@/features/workflows/types'
import { ApiError } from '@/shared/api/http'
import { createId, type DemoStore, toInstant } from './store'

const MAX_EXECUTIONS = 30

export function startExecution(store: DemoStore, workflow: Workflow, input: unknown) {
  const graph = store.publishedGraphs[workflow.id]
  if (!graph) throw new ApiError(409, 'Publish the workflow first.')
  const id = createId(store)
  const execution: ExecutionDetail = {
    summary: {
      id,
      workflowId: workflow.id,
      workflowName: workflow.name,
      versionNumber: workflow.currentVersion ?? 1,
      status: 'RUNNING',
      createdAt: toInstant(store.now),
      startedAt: toInstant(store.now),
    },
    input,
    graph,
    tasks: createRuns(store, id, graph),
  }
  store.executions = [execution, ...store.executions].filter(
    ({ summary }, index) => index < MAX_EXECUTIONS || !isFinished(summary.status),
  )
  return execution
}

const createRuns = (store: DemoStore, executionId: string, { tasks }: GraphDefinition) =>
  tasks.map<TaskRun>(({ taskKey, taskType }) => ({
    task: {
      id: createId(store),
      workflowExecutionId: executionId,
      taskKey,
      taskType,
      status: 'BLOCKED',
      attempt: 0,
      compensation: false,
    },
    attempts: [],
  }))

export function findExecution(store: DemoStore, id: string) {
  const execution = store.executions.find(({ summary }) => summary.id === id)
  if (!execution) throw new ApiError(404, 'This execution does not exist.')
  return execution
}

function resume(store: DemoStore, taskId: string) {
  for (const execution of store.executions) {
    const run = execution.tasks.find(({ task }) => task.id === taskId)
    if (!run) continue
    if (run.task.status !== 'DEAD_LETTERED' && run.task.status !== 'RETRY_WAIT') break
    execution.summary.status = 'RUNNING'
    execution.summary.completedAt = undefined
    execution.error = undefined
    for (const { task } of execution.tasks) {
      if (task.status === 'CANCELLED')
        Object.assign(task, { status: 'BLOCKED', completedAt: undefined })
    }
    return run
  }
  throw new ApiError(409, 'This task does not wait for you any more.')
}

export function retryTask(store: DemoStore, taskId: string) {
  const { task } = resume(store, taskId)
  return Object.assign(task, { status: 'READY', completedAt: undefined })
}

export function skipTask(store: DemoStore, taskId: string, resolution: string) {
  const { task } = resume(store, taskId)
  return Object.assign(task, {
    status: 'SUCCEEDED',
    output: { skipped: true, resolution },
    completedAt: toInstant(store.now),
  })
}

export function cancelExecution(store: DemoStore, id: string) {
  const { summary } = findExecution(store, id)
  if (summary.status !== 'RUNNING') throw new ApiError(409, 'This execution has already ended.')
  summary.status = 'CANCELLING'
  return summary
}

export const openDeadLetters = ({ executions }: DemoStore) =>
  executions.flatMap(({ summary, tasks }) =>
    tasks
      .filter(({ task }) => task.status === 'DEAD_LETTERED')
      .map(({ task }) => ({ task, execution: summary })),
  )
