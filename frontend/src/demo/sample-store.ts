import type { Workflow } from '@/features/workflows/types'
import { nextCronTime } from './cron'
import { openDeadLetters } from './executions'
import { SAMPLE_WORKERS, SAMPLE_WORKFLOWS } from './sample-workflows'
import { advanceTo } from './simulation'
import { createId, type DemoStore, toInstant } from './store'

const HISTORY_MS = 8 * 60_000
const DAY_MS = 24 * 60 * 60_000
const MAX_TRIES = 20
const NIGHTLY = '0 2 * * *'

const emptyStore = (now: number): DemoStore => ({
  now,
  lastId: 0,
  nextOrderAt: now,
  teamName: 'Northwind Shop',
  workflows: [],
  publishedGraphs: {},
  workers: [],
  schedules: [],
  executions: [],
  plans: {},
})

function addWorkflows(store: DemoStore) {
  const createdAt = toInstant(store.now - DAY_MS)
  store.workflows = SAMPLE_WORKFLOWS.map<Workflow>(({ tasks, ...workflow }) => ({
    ...workflow,
    id: createId(store),
    status: 'PUBLISHED',
    currentVersion: 1,
    defaultTimeoutSeconds: 3600,
    draftGraph: { tasks },
    createdAt,
    updatedAt: createdAt,
  }))
  for (const { id, draftGraph } of store.workflows) {
    if (draftGraph) store.publishedGraphs[id] = draftGraph
  }
}

function addSchedule(store: DemoStore) {
  const report = store.workflows.find(({ key }) => key === 'nightly-report')
  if (!report) return
  store.schedules.push({
    id: createId(store),
    workflowDefinitionId: report.id,
    name: 'Every night',
    scheduleType: 'CRON',
    cronExpression: NIGHTLY,
    timezone: Intl.DateTimeFormat().resolvedOptions().timeZone,
    misfirePolicy: 'SKIP',
    status: 'ACTIVE',
    nextFireAt: toInstant(nextCronTime(NIGHTLY, store.now)),
  })
}

function simulateHistory(now: number) {
  const store = emptyStore(now - HISTORY_MS)
  addWorkflows(store)
  addSchedule(store)
  store.workers = SAMPLE_WORKERS.map((worker) => ({
    ...worker,
    id: createId(store),
    status: 'ONLINE',
    maxConcurrency: 4,
    activeTaskCount: 0,
  }))
  advanceTo(store, now)
  return store
}

export function createSampleStore(now: number) {
  let store = simulateHistory(now)
  for (let tries = 1; tries < MAX_TRIES && openDeadLetters(store).length === 0; tries += 1) {
    store = simulateHistory(now)
  }
  return store
}
