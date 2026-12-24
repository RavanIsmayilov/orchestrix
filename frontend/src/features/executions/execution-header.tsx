import { useState } from 'react'
import { useHasRole } from '@/shared/api/session'
import { formatAge } from '@/shared/lib/time'
import { useNow } from '@/shared/lib/use-now'
import { Button } from '@/shared/ui/button'
import { StatusLabel } from '@/shared/ui/status'
import { useCancelExecution } from './api'
import { StartExecutionDialog } from './start-execution-dialog'
import { EXECUTION_STATUS, isCancellable } from './status'
import type { ExecutionSummary } from './types'

export function ExecutionHeader({ summary }: { summary: ExecutionSummary }) {
  const [starting, setStarting] = useState(false)
  const cancel = useCancelExecution(summary)
  const mayCancel = useHasRole('OWNER', 'ADMIN', 'OPERATOR')
  const mayStart = useHasRole('OWNER', 'ADMIN', 'DEVELOPER', 'OPERATOR')
  const now = useNow()
  const { label, tone } = EXECUTION_STATUS[summary.status]

  return (
    <header className="flex flex-wrap items-start justify-between gap-4 px-4 pt-6 pb-3 sm:px-7">
      <div className="min-w-0">
        <h1 className="text-[32px] leading-tight font-light tracking-tight break-words text-white">
          {summary.workflowName}
        </h1>
        <p className="mt-1.5 flex flex-wrap gap-x-4 text-fog">
          <StatusLabel tone={tone}>{label}</StatusLabel>
          <span>
            Version {summary.versionNumber}, started {formatAge(summary.createdAt, now)}
          </span>
        </p>
      </div>
      <div className="flex gap-2">
        {mayCancel && isCancellable(summary.status) && (
          <Button busy={cancel.isPending} onClick={() => cancel.mutate()}>
            Cancel
          </Button>
        )}
        {mayStart && (
          <Button variant="primary" onClick={() => setStarting(true)}>
            Start execution
          </Button>
        )}
      </div>
      <StartExecutionDialog
        workflowId={summary.workflowId}
        workflowName={summary.workflowName}
        open={starting}
        onOpenChange={setStarting}
      />
    </header>
  )
}
