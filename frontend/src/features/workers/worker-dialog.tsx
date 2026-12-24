import { useState } from 'react'
import { Button } from '@/shared/ui/button'
import { Dialog, DialogActions } from '@/shared/ui/dialog'
import { useNotify } from '@/shared/ui/toaster'
import { RegisterWorkerForm } from './register-worker-form'

interface WorkerDialogProps {
  open: boolean
  onOpenChange: (open: boolean) => void
}

export function WorkerDialog({ open, onOpenChange }: WorkerDialogProps) {
  const [apiKey, setApiKey] = useState<string | null>(null)
  const notify = useNotify()

  const changeOpen = (next: boolean) => {
    if (!next) setApiKey(null)
    onOpenChange(next)
  }

  const copy = () =>
    navigator.clipboard
      .writeText(apiKey ?? '')
      .then(() => notify.success('Key copied'), notify.error)

  if (!apiKey) {
    return (
      <Dialog
        open={open}
        onOpenChange={changeOpen}
        title="Add a worker"
        description="A worker is your program. It asks for tasks with its own key."
      >
        <RegisterWorkerForm onRegistered={setApiKey} onClose={() => changeOpen(false)} />
      </Dialog>
    )
  }

  return (
    <Dialog
      open={open}
      onOpenChange={changeOpen}
      title="Copy the key of the worker"
      description="It is shown only now. Send it in the X-Api-Key header."
    >
      <code className="block rounded-lg bg-void p-3 text-[13px] break-all text-white">
        {apiKey}
      </code>
      <div className="mt-4">
        <DialogActions>
          <Button onClick={copy}>Copy key</Button>
          <Button variant="primary" onClick={() => changeOpen(false)}>
            Done
          </Button>
        </DialogActions>
      </div>
    </Dialog>
  )
}
