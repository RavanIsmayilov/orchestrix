import { createFileRoute, Navigate, Outlet, redirect } from '@tanstack/react-router'
import { AppHeader } from '@/features/shell/app-header'
import { DemoNote } from '@/features/shell/demo-note'
import { readSession, useSession } from '@/shared/api/session'

export const Route = createFileRoute('/_app')({
  beforeLoad: () => {
    if (!readSession()) throw redirect({ to: '/sign-in' })
  },
  component: AppLayout,
})

function AppLayout() {
  const session = useSession()
  if (!session) return <Navigate to="/sign-in" />
  return (
    <div className="flex h-dvh flex-col">
      {import.meta.env.MODE === 'demo' && <DemoNote />}
      <AppHeader />
      <div className="flex min-h-0 flex-1">
        <Outlet />
      </div>
    </div>
  )
}
