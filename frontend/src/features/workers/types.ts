export type WorkerStatus = 'ONLINE' | 'DRAINING' | 'OFFLINE'

export interface Worker {
  id: string
  name: string
  queues: string[]
  status: WorkerStatus
  maxConcurrency: number
  activeTaskCount: number
  lastHeartbeatAt?: string
}

export interface NewWorker {
  name: string
  queues: string[]
  maxConcurrency: number
}
