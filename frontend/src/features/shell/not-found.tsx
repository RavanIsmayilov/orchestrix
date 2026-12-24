import { Link } from '@tanstack/react-router'
import { buttonClass } from '@/shared/ui/button'
import { EmptyState } from '@/shared/ui/empty-state'

export const NotFound = () => (
  <main className="m-auto w-full max-w-xl p-6">
    <EmptyState
      title="This page does not exist"
      action={
        <Link to="/executions" className={buttonClass('primary')}>
          Open executions
        </Link>
      }
    >
      The link may be old, or the address may have a typing mistake.
    </EmptyState>
  </main>
)
