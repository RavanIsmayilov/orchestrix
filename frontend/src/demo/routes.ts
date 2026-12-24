import type { GraphDefinition } from '@/features/graph/types'
import type { NewSchedule, Schedule } from '@/features/schedules/types'
import type { NewWorker, Worker } from '@/features/workers/types'
import type { NewWorkflow, Workflow, WorkflowDraft } from '@/features/workflows/types'
import { ApiError } from '@/shared/api/http'
import type { Page } from '@/shared/api/page'
import type { Session } from '@/shared/api/session'
import { nextCronTime } from './cron'
import {
  cancelExecution,
  findExecution,
  openDeadLetters,
  retryTask,
  skipTask,
  startExecution,
} from './executions'
import { findGraphProblem } from './graph-problem'
import { createId, type DemoStore, toInstant } from './store'

export interface DemoRequest {
  store: DemoStore
  id: string
  query: URLSearchParams
  body: unknown
}

type Handler = (request: DemoRequest) => unknown

export const DEMO_SESSION: Session = {
  accessToken: 'demo',
  refreshToken: 'demo',
  tenantId: 'demo',
  role: 'OWNER',
}

const page = <T>(content: T[]): Page<T> => ({ content })

function find<T extends { id: string }>(items: T[], id: string) {
  const item = items.find((candidate) => candidate.id === id)
  if (!item) throw new ApiError(404, 'This page does not exist any more.')
  return item
}

function createWorkflow({ store, body }: DemoRequest) {
  const { graph, ...workflow } = body as NewWorkflow & WorkflowDraft
  if (store.workflows.some(({ key }) => key === workflow.key)) {
    throw new ApiError(409, `The key '${workflow.key}' is already in use.`)
  }
  const now = toInstant(store.now)
  const created: Workflow = {
    ...workflow,
    id: createId(store),
    status: 'DRAFT',
    defaultTimeoutSeconds: 3600,
    draftGraph: graph,
    createdAt: now,
    updatedAt: now,
  }
  store.workflows.unshift(created)
  return created
}

function saveDraft({ store, id, body }: DemoRequest) {
  const { graph } = body as WorkflowDraft
  return Object.assign(find(store.workflows, id), {
    draftGraph: graph,
    updatedAt: toInstant(store.now),
  })
}

function publish({ store, id }: DemoRequest) {
  const workflow = find(store.workflows, id)
  if (!workflow.draftGraph) throw new ApiError(409, 'Add at least one task first.')
  store.publishedGraphs[id] = structuredClone(workflow.draftGraph)
  workflow.currentVersion = (workflow.currentVersion ?? 0) + 1
  workflow.status = 'PUBLISHED'
  return { versionNumber: workflow.currentVersion }
}

function createSchedule({ store, body }: DemoRequest) {
  const schedule = body as NewSchedule
  const nextFireAt = toInstant(nextCronTime(schedule.cronExpression ?? '', store.now))
  const created: Schedule = { ...schedule, id: createId(store), status: 'ACTIVE', nextFireAt }
  store.schedules.unshift(created)
  return created
}

function resumeSchedule({ store, id }: DemoRequest) {
  const schedule = find(store.schedules, id)
  schedule.nextFireAt = toInstant(nextCronTime(schedule.cronExpression ?? '', store.now))
  schedule.status = 'ACTIVE'
  return schedule
}

function registerWorker({ store, body }: DemoRequest) {
  const worker: Worker = {
    ...(body as NewWorker),
    id: createId(store),
    status: 'ONLINE',
    activeTaskCount: 0,
    lastHeartbeatAt: toInstant(store.now),
  }
  store.workers.unshift(worker)
  return worker
}

function listExecutions({ store, query }: DemoRequest) {
  const status = query.get('status')
  const workflowId = query.get('workflowId')
  return page(
    store.executions
      .map(({ summary }) => summary)
      .filter((summary) => !status || summary.status === status)
      .filter((summary) => !workflowId || summary.workflowId === workflowId),
  )
}

const ROUTES: Record<string, Handler> = {
  'POST /auth/register': () => ({}),
  'POST /auth/login': () => DEMO_SESSION,
  'POST /auth/refresh': () => DEMO_SESSION,
  'POST /auth/logout': () => ({}),
  'POST /tenants': ({ store, body }) => {
    store.teamName = (body as { name: string }).name
  },
  'GET /tenants/:id': ({ store }) => ({ name: store.teamName }),
  'GET /ops/summary': ({ store }) => ({ deadLetteredTasks: openDeadLetters(store).length }),
  'GET /dead-letter': ({ store }) => page(openDeadLetters(store)),
  'GET /executions': listExecutions,
  'GET /executions/:id': ({ store, id }) => findExecution(store, id),
  'POST /workflows/:id/executions': ({ store, id, body }) =>
    startExecution(store, find(store.workflows, id), (body as { input: unknown }).input).summary,
  'POST /workflows/:workflow/executions/:id/cancel': ({ store, id }) => cancelExecution(store, id),
  'POST /tasks/:id/retry': ({ store, id }) => retryTask(store, id),
  'POST /tasks/:id/skip': ({ store, id, body }) =>
    skipTask(store, id, (body as { resolution: string }).resolution),
  'GET /workflows': ({ store }) => page(store.workflows),
  'POST /workflows': createWorkflow,
  'GET /workflows/:id': ({ store, id }) => find(store.workflows, id),
  'PUT /workflows/:id/draft': saveDraft,
  'POST /workflows/:id/versions/publish': publish,
  'POST /workflows/:id/versions/validate': ({ body }) => {
    const error = findGraphProblem(body as GraphDefinition)
    return { valid: !error, error }
  },
  'GET /schedules': ({ store }) => page(store.schedules),
  'POST /schedules': createSchedule,
  'POST /schedules/:id/pause': ({ store, id }) =>
    Object.assign(find(store.schedules, id), { status: 'PAUSED' }),
  'POST /schedules/:id/resume': resumeSchedule,
  'GET /workers': ({ store }) => store.workers,
  'POST /workers': registerWorker,
  'POST /workers/:id/api-keys': () => ({ rawKey: `ork_demo_${crypto.randomUUID()}` }),
  'POST /workers/:id/drain': ({ store, id }) =>
    Object.assign(find(store.workers, id), { status: 'DRAINING' }),
}

const PATTERNS = Object.entries(ROUTES).map(([route, handler]) => ({
  pattern: new RegExp(`^${route.replace(/:(\w+)/g, '(?<$1>[^/]+)')}$`),
  handler,
}))

export function matchRoute(method: string, path: string) {
  for (const { pattern, handler } of PATTERNS) {
    const match = pattern.exec(`${method} ${path}`)
    if (match) return { handler, id: match.groups?.id ?? '' }
  }
  throw new ApiError(404, 'The demo does not have this page.')
}
