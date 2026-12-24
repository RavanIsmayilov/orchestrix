import type { ExecutionDetail } from '@/features/executions/types'
import type { GraphDefinition } from '@/features/graph/types'
import type { Schedule } from '@/features/schedules/types'
import type { Worker } from '@/features/workers/types'
import type { Workflow } from '@/features/workflows/types'

export interface PlannedAttempt {
  endsAt: number
  fails: boolean
  workerId: string
}

export interface DemoStore {
  now: number
  lastId: number
  nextOrderAt: number
  teamName: string
  workflows: Workflow[]
  publishedGraphs: Record<string, GraphDefinition>
  workers: Worker[]
  schedules: Schedule[]
  executions: ExecutionDetail[]
  plans: Record<string, PlannedAttempt>
}

const STORAGE_KEY = 'orchestrix.demo'

export function createId(store: DemoStore) {
  store.lastId += 1
  return `demo-${store.lastId}`
}

export const toInstant = (time: number) => new Date(time).toISOString()

export function readStore(): DemoStore | null {
  const text = sessionStorage.getItem(STORAGE_KEY)
  return text ? (JSON.parse(text) as DemoStore) : null
}

export const saveStore = (store: DemoStore) =>
  sessionStorage.setItem(STORAGE_KEY, JSON.stringify(store))
