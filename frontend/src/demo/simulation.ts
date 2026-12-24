import { isFinished } from '@/features/executions/status'
import type { ExecutionDetail, TaskRun, TaskStatus } from '@/features/executions/types'
import { maxAttemptsOf } from '@/features/graph/types'
import { nextCronTime } from './cron'
import { startExecution } from './executions'
import { FLAKY_TASK, SAMPLE_WORKFLOWS, SLOW_TASK } from './sample-workflows'
import { type DemoStore, toInstant } from './store'

const STEP_MS = 250
const MAX_CATCH_UP_MS = 10 * 60_000
const ORDER_INTERVAL_MS = 45_000
const FAILURE_RATE = 0.55
const OTHER_WORKFLOW_RATE = 0.4

const SAMPLE_KEYS = new Set(SAMPLE_WORKFLOWS.map(({ key }) => key))

const between = (from: number, to: number) => from + Math.random() * (to - from)

const definitionOf = ({ graph }: ExecutionDetail, { task }: TaskRun) =>
  graph.tasks.find(({ taskKey }) => taskKey === task.taskKey)

function startAttempt(store: DemoStore, execution: ExecutionDetail, run: TaskRun) {
  const definition = definitionOf(execution, run)
  const worker = store.workers.find(
    ({ status, queues, activeTaskCount, maxConcurrency }) =>
      status === 'ONLINE' &&
      queues.includes(definition?.queue ?? '') &&
      activeTaskCount < maxConcurrency,
  )
  if (!worker) return
  const { task, attempts } = run
  const startedAt = toInstant(store.now)
  const attempt = task.attempt + 1
  worker.activeTaskCount += 1
  attempts.push({ attempt, status: 'RUNNING', workerName: worker.name, startedAt })
  Object.assign(task, { status: 'RUNNING', attempt, startedAt, error: undefined })
  store.plans[task.id] = {
    endsAt: store.now + (task.taskKey === SLOW_TASK ? between(8_000, 14_000) : between(600, 3_000)),
    fails:
      task.taskKey === FLAKY_TASK &&
      attempt <= maxAttemptsOf(definition) &&
      Math.random() < FAILURE_RATE,
    workerId: worker.id,
  }
}

function finishAttempt(store: DemoStore, execution: ExecutionDetail, run: TaskRun) {
  const { task, attempts } = run
  const plan = store.plans[task.id]
  const attempt = attempts.at(-1)
  if (!plan || !attempt || plan.endsAt > store.now) return
  delete store.plans[task.id]
  const worker = store.workers.find(({ id }) => id === plan.workerId)
  if (worker) worker.activeTaskCount -= 1

  const finishedAt = toInstant(plan.endsAt)
  if (!plan.fails) {
    Object.assign(attempt, { status: 'SUCCEEDED', finishedAt })
    Object.assign(task, { status: 'SUCCEEDED', output: { ok: true }, completedAt: finishedAt })
    return
  }
  const error = { code: 'COURIER_TIMEOUT', message: 'Courier API timed out' }
  Object.assign(attempt, { status: 'FAILED', finishedAt, error })
  const policy = definitionOf(execution, run)?.retryPolicy
  if (policy && task.attempt < policy.maxAttempts) {
    const delay = policy.initialDelaySeconds * policy.multiplier ** (task.attempt - 1)
    const availableAt = toInstant(store.now + delay * 1000)
    Object.assign(task, { status: 'RETRY_WAIT', error, availableAt })
  } else {
    Object.assign(task, { status: 'DEAD_LETTERED', error, completedAt: finishedAt })
  }
}

function unblock(execution: ExecutionDetail, run: TaskRun) {
  const done = new Set(
    execution.tasks
      .filter(({ task }) => task.status === 'SUCCEEDED')
      .map(({ task }) => task.taskKey),
  )
  const dependsOn = definitionOf(execution, run)?.dependsOn ?? []
  if (dependsOn.every((key) => done.has(key))) run.task.status = 'READY'
}

function cancelWaiting(store: DemoStore, { task }: TaskRun) {
  if (task.status === 'SUCCEEDED' || task.status === 'DEAD_LETTERED') return
  Object.assign(task, { status: 'CANCELLED', completedAt: toInstant(store.now) })
}

function advanceTask(store: DemoStore, execution: ExecutionDetail, run: TaskRun) {
  const { task } = run
  if (task.status === 'RUNNING') return
  if (execution.summary.status === 'CANCELLING') cancelWaiting(store, run)
  else if (task.status === 'READY') startAttempt(store, execution, run)
  else if (task.status === 'BLOCKED') unblock(execution, run)
  else if (task.status === 'RETRY_WAIT' && Date.parse(task.availableAt ?? '') <= store.now)
    task.status = 'READY'
}

function settle(store: DemoStore, { summary, tasks }: ExecutionDetail) {
  const has = (...statuses: TaskStatus[]) =>
    tasks.some(({ task }) => statuses.includes(task.status))
  if (has('RUNNING', 'READY', 'RETRY_WAIT')) return

  if (summary.status === 'CANCELLING') summary.status = 'CANCELLED'
  else if (has('DEAD_LETTERED')) {
    for (const run of tasks) cancelWaiting(store, run)
    summary.status = 'FAILED'
  } else if (!has('BLOCKED')) summary.status = 'SUCCEEDED'
  if (isFinished(summary.status)) summary.completedAt = toInstant(store.now)
}

function advanceExecutions(store: DemoStore) {
  for (const execution of store.executions) {
    if (isFinished(execution.summary.status)) continue
    for (const run of execution.tasks) {
      if (run.task.status === 'RUNNING') finishAttempt(store, execution, run)
    }
    for (const run of execution.tasks) advanceTask(store, execution, run)
    settle(store, execution)
  }
}

const startNamed = (store: DemoStore, workflowId?: string) => {
  const workflow = store.workflows.find(({ id }) => id === workflowId)
  if (workflow) startExecution(store, workflow, { orderId: Math.floor(between(10_000, 99_999)) })
}

function receiveOrders(store: DemoStore) {
  if (store.now < store.nextOrderAt) return
  store.nextOrderAt = store.now + ORDER_INTERVAL_MS
  const [orders, ...others] = store.workflows.filter(({ key }) => SAMPLE_KEYS.has(key))
  startNamed(store, orders?.id)
  if (Math.random() < OTHER_WORKFLOW_RATE) {
    startNamed(store, others[Math.floor(Math.random() * others.length)]?.id)
  }
}

function fireSchedules(store: DemoStore) {
  for (const schedule of store.schedules) {
    const { status, nextFireAt, cronExpression, workflowDefinitionId } = schedule
    if (status !== 'ACTIVE' || !cronExpression || !nextFireAt) continue
    if (Date.parse(nextFireAt) > store.now) continue
    startNamed(store, workflowDefinitionId)
    schedule.nextFireAt = toInstant(nextCronTime(cronExpression, store.now))
  }
}

export function advanceTo(store: DemoStore, time: number) {
  store.now = Math.max(store.now, time - MAX_CATCH_UP_MS)
  while (store.now + STEP_MS <= time) {
    store.now += STEP_MS
    receiveOrders(store)
    fireSchedules(store)
    advanceExecutions(store)
  }
  const lastHeartbeatAt = toInstant(time)
  for (const worker of store.workers) worker.lastHeartbeatAt = lastHeartbeatAt
}
