import { createFileRoute } from '@tanstack/react-router'
import { useState } from 'react'
import { useWorkflows } from '@/features/workflows/api'
import { NewWorkflowDialog } from '@/features/workflows/new-workflow-dialog'
import { WorkflowCard } from '@/features/workflows/workflow-card'
import { useHasRole } from '@/shared/api/session'
import { Button } from '@/shared/ui/button'
import { EmptyState } from '@/shared/ui/empty-state'
import { Page, PageHeader } from '@/shared/ui/page'
import { QueryBoundary } from '@/shared/ui/query-boundary'

export const Route = createFileRoute('/_app/workflows/')({ component: WorkflowsPage })

function WorkflowsPage() {
  const query = useWorkflows()
  const [creating, setCreating] = useState(false)
  const mayCreate = useHasRole('OWNER', 'ADMIN', 'DEVELOPER')

  const newButton = mayCreate && (
    <Button variant="primary" onClick={() => setCreating(true)}>
      New workflow
    </Button>
  )

  return (
    <Page>
      <PageHeader
        title="Workflows"
        description="Tasks and the order they run in"
        actions={newButton}
      />
      <QueryBoundary query={query}>
        {({ content }) => {
          const workflows = content.filter(({ status }) => status !== 'ARCHIVED')
          return workflows.length > 0 ? (
            <ul className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
              {workflows.map((workflow) => (
                <li key={workflow.id}>
                  <WorkflowCard workflow={workflow} />
                </li>
              ))}
            </ul>
          ) : (
            <EmptyState title="No workflows yet">
              Create one, change its tasks and publish it. Then you can start it.
            </EmptyState>
          )
        }}
      </QueryBoundary>
      <NewWorkflowDialog open={creating} onOpenChange={setCreating} />
    </Page>
  )
}
