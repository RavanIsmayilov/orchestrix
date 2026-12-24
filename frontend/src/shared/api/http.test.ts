import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { request } from './http'
import { readSession, type Session, writeSession } from './session'

const OLD: Session = { accessToken: 'old', refreshToken: 'r1', tenantId: 't', role: 'OWNER' }
const NEW: Session = { ...OLD, accessToken: 'new', refreshToken: 'r2' }

const runOneAtATime = () => {
  let queue: Promise<unknown> = Promise.resolve()
  return (_name: string, task: () => Promise<unknown>) => {
    const result = queue.then(task)
    queue = result.catch(() => undefined)
    return result
  }
}

const server = vi.fn<typeof fetch>()
const callsTo = (path: string) => server.mock.calls.filter(([url]) => url === `/api/v1${path}`)

function answer(refreshResponse: () => Response) {
  server.mockImplementation(async (url, options) => {
    if (url === '/api/v1/auth/refresh') return refreshResponse()
    const token = new Headers(options?.headers).get('Authorization')
    return token === 'Bearer new'
      ? Response.json({ ok: true })
      : Response.json({ detail: 'Expired' }, { status: 401 })
  })
}

beforeEach(() => {
  vi.stubGlobal('fetch', server)
  vi.stubGlobal('navigator', { locks: { request: runOneAtATime() } })
  writeSession(OLD)
})

afterEach(() => {
  vi.unstubAllGlobals()
  server.mockReset()
})

test('requests that fail together renew the session once', async () => {
  answer(() => Response.json(NEW))

  await expect(Promise.all([request('/a'), request('/b')])).resolves.toEqual([
    { ok: true },
    { ok: true },
  ])

  expect(callsTo('/auth/refresh')).toHaveLength(1)
  expect(readSession()).toEqual(NEW)
})

test('the session ends when it cannot be renewed', async () => {
  answer(() => new Response(null, { status: 401 }))

  await expect(request('/a')).rejects.toThrow('Your session has ended')

  expect(readSession()).toBeNull()
})

test('the session stays when the server has a problem', async () => {
  answer(() => new Response(null, { status: 503 }))

  await expect(request('/a')).rejects.toThrow('The server has a problem')

  expect(readSession()).toEqual(OLD)
})
