import type { APIRequestContext } from '@playwright/test'
import { expect } from '@playwright/test'

const PROTOCOL = '/api/v1/worker-protocol/tasks'

interface ClaimedTask {
  taskExecutionId: string
  taskKey: string
  leaseToken: string
}

export function connectWorker(request: APIRequestContext, key: string, queue: string) {
  const headers = { 'X-Api-Key': key }

  const post = async (path: string, data: unknown) => {
    const response = await request.post(PROTOCOL + path, { headers, data })
    expect(response.ok(), await response.text()).toBe(true)
    return response
  }

  const claim = async () => {
    const response = await post('/claim', { queues: [queue], maxTasks: 1 })
    const [task] = (await response.json()) as ClaimedTask[]
    return task
  }

  const start = async (taskKey: string) => {
    let claimed: ClaimedTask | undefined
    await expect(async () => {
      claimed = await claim()
      expect(claimed?.taskKey).toBe(taskKey)
    }).toPass()
    if (!claimed) throw new Error(`No task ${taskKey}`)
    const { taskExecutionId, leaseToken } = claimed
    await post(`/${taskExecutionId}/start`, { leaseToken })
    return {
      path: `/${taskExecutionId}`,
      body: { leaseToken, completionId: crypto.randomUUID() },
    }
  }

  return {
    async complete(taskKey: string) {
      const { path, body } = await start(taskKey)
      await post(`${path}/complete`, { ...body, output: { ok: true } })
    },
    async fail(taskKey: string, errorMessage: string) {
      const { path, body } = await start(taskKey)
      await post(`${path}/fail`, { ...body, errorCode: 'TIMEOUT', errorMessage })
    },
  }
}
