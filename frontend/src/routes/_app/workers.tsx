import { createFileRoute } from '@tanstack/react-router'
import { useState } from 'react'
import { useWorkers } from '@/features/workers/api'
import { WorkerDialog } from '@/features/workers/worker-dialog'
import { WorkerList } from '@/features/workers/worker-list'
import { useHasRole } from '@/shared/api/session'
import { Button } from '@/shared/ui/button'
import { EmptyState } from '@/shared/ui/empty-state'
import { Page, PageHeader } from '@/shared/ui/page'
import { QueryBoundary } from '@/shared/ui/query-boundary'

export const Route = createFileRoute('/_app/workers')({ component: WorkersPage })

function WorkersPage() {
  const query = useWorkers()
  const [adding, setAdding] = useState(false)
  const mayAdd = useHasRole('OWNER', 'ADMIN')

  return (
    <Page>
      <PageHeader
        title="Workers"
        description="Programs that run the tasks"
        actions={
          mayAdd && (
            <Button variant="primary" onClick={() => setAdding(true)}>
              Add worker
            </Button>
          )
        }
      />
      <QueryBoundary query={query}>
        {(workers) =>
          workers.length > 0 ? (
            <WorkerList workers={workers} />
          ) : (
            <EmptyState title="No workers yet">
              Tasks wait in their queue until a worker asks for them.
            </EmptyState>
          )
        }
      </QueryBoundary>
      <WorkerDialog open={adding} onOpenChange={setAdding} />
    </Page>
  )
}
