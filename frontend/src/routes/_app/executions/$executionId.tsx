import { createFileRoute, Link } from '@tanstack/react-router'
import { ArrowLeft } from 'lucide-react'
import { useExecution } from '@/features/executions/api'
import { ExecutionView } from '@/features/executions/execution-view'
import { z } from '@/shared/lib/zod'
import { QueryBoundary } from '@/shared/ui/query-boundary'

export const Route = createFileRoute('/_app/executions/$executionId')({
  validateSearch: z.object({ task: z.string().optional() }),
  component: ExecutionPage,
})

function ExecutionPage() {
  const { executionId } = Route.useParams()
  const { task } = Route.useSearch()
  const navigate = Route.useNavigate()
  const query = useExecution(executionId)

  return (
    <div className="flex min-w-0 flex-1 flex-col">
      <Link
        to="/executions"
        className="flex items-center gap-2 border-b border-smoke px-4 py-3 hover:text-white md:hidden"
      >
        <ArrowLeft className="size-4" /> All executions
      </Link>
      <div className="flex min-h-0 flex-1">
        <QueryBoundary query={query}>
          {(execution) => (
            <ExecutionView
              key={execution.summary.id}
              execution={execution}
              selectedKey={task}
              onSelect={(taskKey) => navigate({ search: { task: taskKey }, replace: true })}
            />
          )}
        </QueryBoundary>
      </div>
    </div>
  )
}
