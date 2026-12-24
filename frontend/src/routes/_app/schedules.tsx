import { createFileRoute } from '@tanstack/react-router'
import { useState } from 'react'
import { useSchedules } from '@/features/schedules/api'
import { NewScheduleDialog } from '@/features/schedules/new-schedule-dialog'
import { ScheduleList } from '@/features/schedules/schedule-list'
import { useHasRole } from '@/shared/api/session'
import { Button } from '@/shared/ui/button'
import { EmptyState } from '@/shared/ui/empty-state'
import { Page, PageHeader } from '@/shared/ui/page'
import { QueryBoundary } from '@/shared/ui/query-boundary'

export const Route = createFileRoute('/_app/schedules')({ component: SchedulesPage })

function SchedulesPage() {
  const query = useSchedules()
  const [creating, setCreating] = useState(false)
  const mayCreate = useHasRole('OWNER', 'ADMIN')

  return (
    <Page>
      <PageHeader
        title="Schedules"
        description="Workflows that start by themselves"
        actions={
          mayCreate && (
            <Button variant="primary" onClick={() => setCreating(true)}>
              New schedule
            </Button>
          )
        }
      />
      <QueryBoundary query={query}>
        {({ content }) =>
          content.length > 0 ? (
            <ScheduleList schedules={content} />
          ) : (
            <EmptyState title="No schedules yet">
              Let a workflow run every hour, every day or on your own cron expression.
            </EmptyState>
          )
        }
      </QueryBoundary>
      <NewScheduleDialog open={creating} onOpenChange={setCreating} />
    </Page>
  )
}
