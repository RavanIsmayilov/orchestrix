import { useQuery } from '@tanstack/react-query'
import { Link } from '@tanstack/react-router'
import { useState } from 'react'
import { formatAge } from '@/shared/lib/time'
import { useNow } from '@/shared/lib/use-now'
import { QueryBoundary } from '@/shared/ui/query-boundary'
import { Select, type SelectOption } from '@/shared/ui/select'
import { StatusDot } from '@/shared/ui/status'
import { executionsQuery } from './api'
import { EXECUTION_STATUS } from './status'
import type { ExecutionStatus, ExecutionSummary } from './types'

type StatusFilter = ExecutionStatus | 'ALL'

const FILTERS: SelectOption<StatusFilter>[] = [
  { value: 'ALL', label: 'All executions' },
  { value: 'RUNNING', label: 'Running' },
  { value: 'SUCCEEDED', label: 'Succeeded' },
  { value: 'FAILED', label: 'Failed' },
  { value: 'COMPENSATED', label: 'Failed and undone' },
  { value: 'CANCELLED', label: 'Cancelled' },
]

function ExecutionLink({ execution, now }: { execution: ExecutionSummary; now: number }) {
  const { label, tone } = EXECUTION_STATUS[execution.status]
  return (
    <Link
      to="/executions/$executionId"
      params={{ executionId: execution.id }}
      className="grid grid-cols-[auto_1fr] items-baseline gap-x-3 rounded-xl px-3 py-2.5 hover:bg-surface"
      activeProps={{ className: 'bg-shell hover:bg-shell' }}
    >
      <StatusDot tone={tone} />
      <span className="truncate text-white">{execution.workflowName}</span>
      <span className="col-start-2 text-[13.5px] text-fog">
        {label}, {formatAge(execution.createdAt, now)}
      </span>
    </Link>
  )
}

export function ExecutionList() {
  const [status, setStatus] = useState<StatusFilter>('ALL')
  const query = useQuery(executionsQuery(status === 'ALL' ? {} : { status }))
  const now = useNow(5_000)

  return (
    <div className="flex min-h-0 flex-1 flex-col gap-3 p-3.5">
      <Select
        label="Show"
        hideLabel
        options={FILTERS}
        value={status}
        onChange={setStatus}
        className="px-0.5 pt-1"
      />
      <nav aria-label="Executions" className="-mx-1 min-h-0 flex-1 overflow-y-auto px-1">
        <QueryBoundary query={query}>
          {({ content }) =>
            content.length > 0 ? (
              <ul className="grid gap-1">
                {content.map((execution) => (
                  <li key={execution.id}>
                    <ExecutionLink execution={execution} now={now} />
                  </li>
                ))}
              </ul>
            ) : (
              <p className="px-3 py-2 text-fog">Nothing here yet.</p>
            )
          }
        </QueryBoundary>
      </nav>
    </div>
  )
}
