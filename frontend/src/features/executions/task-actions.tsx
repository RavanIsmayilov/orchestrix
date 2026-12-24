import { useState } from 'react'
import { useHasRole } from '@/shared/api/session'
import { Button } from '@/shared/ui/button'
import { useTaskAction } from './api'
import { SkipTaskDialog } from './skip-task-dialog'
import { needsOperator } from './status'
import type { TaskExecution } from './types'

export function TaskActions({ task }: { task: TaskExecution }) {
  const [skipping, setSkipping] = useState(false)
  const { retry } = useTaskAction()
  const allowed = useHasRole('OWNER', 'ADMIN', 'OPERATOR')

  if (!allowed || !needsOperator(task.status)) return null

  return (
    <div className="flex flex-wrap gap-2">
      <Button variant="primary" busy={retry.isPending} onClick={() => retry.mutate(task)}>
        Retry now
      </Button>
      <Button onClick={() => setSkipping(true)}>Skip task</Button>
      <SkipTaskDialog task={task} open={skipping} onOpenChange={setSkipping} />
    </div>
  )
}
