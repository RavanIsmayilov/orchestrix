import { useNavigate } from '@tanstack/react-router'
import { type FormEvent, useState } from 'react'
import { parseJson } from '@/shared/lib/json'
import { Button } from '@/shared/ui/button'
import { Dialog, DialogActions } from '@/shared/ui/dialog'
import { CodeField } from '@/shared/ui/field'
import { FormError } from '@/shared/ui/form-error'
import { useStartExecution } from './api'

interface StartExecutionDialogProps {
  workflowId: string
  workflowName: string
  open: boolean
  onOpenChange: (open: boolean) => void
}

export function StartExecutionDialog({
  workflowId,
  workflowName,
  open,
  onOpenChange,
}: StartExecutionDialogProps) {
  const [input, setInput] = useState('{}')
  const start = useStartExecution(workflowId)
  const navigate = useNavigate()
  const json = parseJson(input)

  const submit = (event: FormEvent) => {
    event.preventDefault()
    if (!json.ok) return
    start.mutate(
      { input: json.value, idempotencyKey: crypto.randomUUID() },
      {
        onSuccess: ({ id }) => {
          onOpenChange(false)
          navigate({ to: '/executions/$executionId', params: { executionId: id } })
        },
      },
    )
  }

  return (
    <Dialog
      open={open}
      onOpenChange={onOpenChange}
      title={`Start ${workflowName}`}
      description="Runs the published version of the workflow."
    >
      <form onSubmit={submit} className="grid gap-3">
        <CodeField
          label="Input"
          hint="JSON that the tasks can read"
          rows={7}
          value={input}
          error={json.ok ? undefined : json.error}
          onChange={(event) => setInput(event.target.value)}
        />
        <FormError error={start.error} />
        <DialogActions>
          <Button onClick={() => onOpenChange(false)}>Close</Button>
          <Button type="submit" variant="primary" disabled={!json.ok} busy={start.isPending}>
            Start execution
          </Button>
        </DialogActions>
      </form>
    </Dialog>
  )
}
