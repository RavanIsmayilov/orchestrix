import { createFileRoute } from '@tanstack/react-router'
import { useWorkflow } from '@/features/workflows/api'
import { WorkflowEditor } from '@/features/workflows/workflow-editor'
import { QueryBoundary } from '@/shared/ui/query-boundary'

export const Route = createFileRoute('/_app/workflows/$workflowId')({ component: WorkflowPage })

function WorkflowPage() {
  const { workflowId } = Route.useParams()
  const query = useWorkflow(workflowId)
  return (
    <main className="flex min-w-0 flex-1">
      <QueryBoundary query={query}>
        {(workflow) => <WorkflowEditor key={workflow.id} workflow={workflow} />}
      </QueryBoundary>
    </main>
  )
}
