import { useQueryClient } from '@tanstack/react-query'
import { Link, type LinkProps, useLocation } from '@tanstack/react-router'
import { LogOut } from 'lucide-react'
import { useEffect, useRef } from 'react'
import { signOut } from '@/features/auth/api'
import { type Role, readSession, useSession } from '@/shared/api/session'
import { Logo } from '@/shared/ui/logo'
import { useOpenDeadLetters, useTeam } from './api'

interface NavItem {
  to: LinkProps['to']
  label: string
  roles?: Role[]
}

const NAV_ITEMS: NavItem[] = [
  { to: '/executions', label: 'Executions' },
  { to: '/workflows', label: 'Workflows' },
  { to: '/schedules', label: 'Schedules' },
  { to: '/workers', label: 'Workers', roles: ['OWNER', 'ADMIN', 'OPERATOR', 'VIEWER'] },
  { to: '/dead-letter', label: 'Dead letter', roles: ['OWNER', 'ADMIN', 'OPERATOR'] },
]

function DeadLetterCount() {
  const count = useOpenDeadLetters()
  if (!count) return null
  return (
    <span className="ml-1.5 rounded-full bg-flare px-1.5 text-[12.5px] font-semibold text-void">
      {count}
    </span>
  )
}

function SignOutButton() {
  const client = useQueryClient()
  const leave = async () => {
    const session = readSession()
    client.clear()
    if (session) await signOut(session.refreshToken).catch(() => undefined)
  }
  return (
    <button
      type="button"
      aria-label="Sign out"
      onClick={leave}
      className="grid size-9 place-items-center rounded-lg text-fog hover:bg-shell hover:text-white"
    >
      <LogOut className="size-4.5" />
    </button>
  )
}

function useVisibleActiveLink() {
  const navigation = useRef<HTMLElement>(null)
  const { pathname } = useLocation()
  useEffect(() => {
    const active = navigation.current?.querySelector(`a[href="/${pathname.split('/')[1]}"]`)
    active?.scrollIntoView({ block: 'nearest', inline: 'center' })
  }, [pathname])
  return navigation
}

export function AppHeader() {
  const navigation = useVisibleActiveLink()
  const session = useSession()
  const team = useTeam(session?.tenantId)
  const items = NAV_ITEMS.filter(({ roles }) => !roles || (session && roles.includes(session.role)))

  return (
    <header className="flex shrink-0 flex-wrap items-center gap-x-7 border-b border-smoke px-4 sm:px-6 md:h-[66px]">
      <Link to="/executions" className="py-3.5" aria-label="orchestrix">
        <Logo />
      </Link>
      <nav
        ref={navigation}
        aria-label="Main"
        className="flex gap-5 overflow-x-auto [scrollbar-width:none] max-md:order-last max-md:w-full"
      >
        {items.map(({ to, label }) => (
          <Link
            key={label}
            to={to}
            className="py-2.5 whitespace-nowrap hover:text-white max-md:pt-0"
            activeProps={{ className: 'text-white font-medium' }}
          >
            {label}
            {to === '/dead-letter' && <DeadLetterCount />}
          </Link>
        ))}
      </nav>
      <div className="ml-auto flex items-center gap-2">
        <span className="max-w-40 truncate text-fog">{team.data?.name}</span>
        <SignOutButton />
      </div>
    </header>
  )
}
