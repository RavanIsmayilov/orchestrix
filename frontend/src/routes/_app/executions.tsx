import { createFileRoute, Outlet, useParams } from '@tanstack/react-router'
import { ExecutionList } from '@/features/executions/execution-list'
import { cn } from '@/shared/lib/cn'

export const Route = createFileRoute('/_app/executions')({ component: ExecutionsLayout })

function ExecutionsLayout() {
  const { executionId } = useParams({ strict: false })
  return (
    <>
      <aside
        className={cn(
          'flex w-full flex-col border-smoke md:w-[272px] md:shrink-0 md:border-r',
          executionId && 'max-md:hidden',
        )}
      >
        <ExecutionList />
      </aside>
      <main className={cn('flex min-w-0 flex-1', !executionId && 'max-md:hidden')}>
        <Outlet />
      </main>
    </>
  )
}
