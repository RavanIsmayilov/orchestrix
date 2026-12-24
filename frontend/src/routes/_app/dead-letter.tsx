import { createFileRoute } from '@tanstack/react-router'
import { useDeadLetters } from '@/features/dead-letter/api'
import { DeadLetterList } from '@/features/dead-letter/dead-letter-list'
import { EmptyState } from '@/shared/ui/empty-state'
import { Page, PageHeader } from '@/shared/ui/page'
import { QueryBoundary } from '@/shared/ui/query-boundary'

export const Route = createFileRoute('/_app/dead-letter')({ component: DeadLetterPage })

function DeadLetterPage() {
  const query = useDeadLetters()
  return (
    <Page>
      <PageHeader
        title="Dead letter"
        description="Tasks that used all their attempts and wait for you"
      />
      <QueryBoundary query={query}>
        {({ content }) =>
          content.length > 0 ? (
            <DeadLetterList letters={content} />
          ) : (
            <EmptyState title="Nothing to fix">
              A task lands here when its last attempt fails.
            </EmptyState>
          )
        }
      </QueryBoundary>
    </Page>
  )
}
