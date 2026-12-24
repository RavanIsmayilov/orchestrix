import { publicRequest } from '@/shared/api/http'
import { type Session, writeSession } from '@/shared/api/session'

interface Credentials {
  email: string
  password: string
}

interface Registration extends Credentials {
  fullName: string
}

type LoginResponse = Session | { accessToken: string; tenantId?: undefined }

const login = (credentials: Credentials) =>
  publicRequest<LoginResponse>('/auth/login', { method: 'POST', body: credentials })

const slugify = (name: string) => {
  const base = name
    .toLowerCase()
    .normalize('NFKD')
    .replace(/[^a-z0-9]+/g, '-')
    .replace(/^-|-$/g, '')
    .slice(0, 40)
  return `${base || 'team'}-${crypto.randomUUID().slice(0, 6)}`
}

export async function signIn(credentials: Credentials) {
  const response = await login(credentials)
  if (!response.tenantId) return 'needs-team' as const
  writeSession(response)
  return 'signed-in' as const
}

export async function createTeam(credentials: Credentials, teamName: string) {
  const { accessToken } = await login(credentials)
  await publicRequest('/tenants', {
    method: 'POST',
    headers: { Authorization: `Bearer ${accessToken}` },
    body: {
      name: teamName,
      slug: slugify(teamName),
      timezone: Intl.DateTimeFormat().resolvedOptions().timeZone,
    },
  })
  await signIn(credentials)
}

export const register = (registration: Registration) =>
  publicRequest('/auth/register', { method: 'POST', body: registration })

export async function signOut(refreshToken: string) {
  writeSession(null)
  await publicRequest('/auth/logout', { method: 'POST', body: { refreshToken } })
}
