import { useWorkflows } from '@/features/workflows/api'
import type { Workflow } from '@/features/workflows/types'
import { Dialog } from '@/shared/ui/dialog'
import { NewScheduleForm } from './new-schedule-form'

interface NewScheduleDialogProps {
  open: boolean
  onOpenChange: (open: boolean) => void
}

const hasItems = (workflows: Workflow[]): workflows is [Workflow, ...Workflow[]] =>
  workflows.length > 0

export function NewScheduleDialog({ open, onOpenChange }: NewScheduleDialogProps) {
  const { data } = useWorkflows()
  const published = data?.content.filter(({ status }) => status === 'PUBLISHED') ?? []

  return (
    <Dialog open={open} onOpenChange={onOpenChange} title="New schedule">
      {hasItems(published) ? (
        <NewScheduleForm workflows={published} onClose={() => onOpenChange(false)} />
      ) : (
        <p>Publish a workflow first. Only a published workflow can have a schedule.</p>
      )}
    </Dialog>
  )
}
