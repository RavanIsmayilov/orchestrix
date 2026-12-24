import { useQuery } from '@tanstack/react-query'
import { createFileRoute, Link, Navigate } from '@tanstack/react-router'
import { executionsQuery } from '@/features/executions/api'
import { useMediaQuery } from '@/shared/lib/use-media-query'
import { buttonClass } from '@/shared/ui/button'
import { EmptyState } from '@/shared/ui/empty-state'

export const Route = createFileRoute('/_app/executions/')({ component: NewestExecution })

function NewestExecution() {
  const wide = useMediaQuery('(min-width: 48rem)')
  const { data } = useQuery(executionsQuery())
  const newest = data?.content[0]

  if (!data || !wide) return null
  if (newest) {
    return <Navigate to="/executions/$executionId" params={{ executionId: newest.id }} replace />
  }
  return (
    <div className="m-auto w-full max-w-xl p-6">
      <EmptyState
        title="No executions yet"
        action={
          <Link to="/workflows" className={buttonClass('primary')}>
            Open workflows
          </Link>
        }
      >
        Publish a workflow and start it. Every task then shows up here while it runs.
      </EmptyState>
    </div>
  )
}
