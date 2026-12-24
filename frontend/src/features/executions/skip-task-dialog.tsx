import { type FormEvent, useState } from 'react'
import { Button } from '@/shared/ui/button'
import { Dialog, DialogActions } from '@/shared/ui/dialog'
import { TextField } from '@/shared/ui/field'
import { FormError } from '@/shared/ui/form-error'
import { useTaskAction } from './api'
import type { TaskExecution } from './types'

interface SkipTaskDialogProps {
  task: TaskExecution
  open: boolean
  onOpenChange: (open: boolean) => void
}

export function SkipTaskDialog({ task, open, onOpenChange }: SkipTaskDialogProps) {
  const [reason, setReason] = useState('')
  const { skip } = useTaskAction()

  const submit = (event: FormEvent) => {
    event.preventDefault()
    skip.mutate({ task, reason: reason.trim() }, { onSuccess: () => onOpenChange(false) })
  }

  return (
    <Dialog
      open={open}
      onOpenChange={onOpenChange}
      title={`Skip ${task.taskKey}?`}
      description="The task counts as done, and the tasks after it can start."
    >
      <form onSubmit={submit} className="grid gap-3">
        <TextField
          label="Reason"
          hint="Saved in the audit log"
          placeholder="Courier booked by phone"
          value={reason}
          onChange={(event) => setReason(event.target.value)}
        />
        <FormError error={skip.error} />
        <DialogActions>
          <Button onClick={() => onOpenChange(false)}>Keep task</Button>
          <Button type="submit" variant="primary" busy={skip.isPending}>
            Skip task
          </Button>
        </DialogActions>
      </form>
    </Dialog>
  )
}
