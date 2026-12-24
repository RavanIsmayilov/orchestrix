import { ApiError, replaceTransport } from '@/shared/api/http'
import { readSession, writeSession } from '@/shared/api/session'
import { DEMO_SESSION, matchRoute } from './routes'
import { createSampleStore } from './sample-store'
import { advanceTo } from './simulation'
import { readStore, saveStore } from './store'

const API_ROOT = '/api/v1'
const LATENCY_MS = 120

const wait = (milliseconds: number) => new Promise((resolve) => setTimeout(resolve, milliseconds))

export function startDemo() {
  const store = readStore() ?? createSampleStore(Date.now())
  if (!readSession()) writeSession(DEMO_SESSION)

  replaceTransport(async (url, { method = 'GET', body }) => {
    await wait(LATENCY_MS)
    const { pathname, searchParams: query } = new URL(url, location.origin)
    advanceTo(store, Date.now())
    try {
      const { handler, id } = matchRoute(method, pathname.slice(API_ROOT.length))
      const result = handler({ store, id, query, body: body ? JSON.parse(String(body)) : null })
      saveStore(store)
      return Response.json(result ?? null)
    } catch (error) {
      if (!(error instanceof ApiError)) throw error
      return Response.json({ detail: error.message }, { status: error.status })
    }
  })
}
