import { useSyncExternalStore } from 'react'

export type Role = 'OWNER' | 'ADMIN' | 'DEVELOPER' | 'OPERATOR' | 'VIEWER'

export interface Session {
  accessToken: string
  refreshToken: string
  tenantId: string
  role: Role
}

const STORAGE_KEY = 'orchestrix.session'
const listeners = new Set<() => void>()

let cachedText: string | null = null
let cachedSession: Session | null = null

export function readSession(): Session | null {
  const text = localStorage.getItem(STORAGE_KEY)
  if (text !== cachedText) {
    cachedText = text
    cachedSession = text ? (JSON.parse(text) as Session) : null
  }
  return cachedSession
}

export function writeSession(session: Session | null) {
  if (session) localStorage.setItem(STORAGE_KEY, JSON.stringify(session))
  else localStorage.removeItem(STORAGE_KEY)
  for (const listener of listeners) listener()
}

function subscribe(listener: () => void) {
  listeners.add(listener)
  window.addEventListener('storage', listener)
  return () => {
    listeners.delete(listener)
    window.removeEventListener('storage', listener)
  }
}

export const useSession = () => useSyncExternalStore(subscribe, readSession)

export function useHasRole(...roles: Role[]) {
  const session = useSession()
  return session !== null && roles.includes(session.role)
}
