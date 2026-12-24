import { zodResolver } from '@hookform/resolvers/zod'
import { useNavigate } from '@tanstack/react-router'
import { useForm } from 'react-hook-form'
import { z } from '@/shared/lib/zod'
import { Button } from '@/shared/ui/button'
import { Dialog, DialogActions } from '@/shared/ui/dialog'
import { TextField } from '@/shared/ui/field'
import { FormError } from '@/shared/ui/form-error'
import { useCreateWorkflow } from './api'

const schema = z.object({
  name: z.string().trim().min(1, 'Enter a name'),
  key: z
    .string()
    .regex(/^[a-z0-9][a-z0-9_-]{1,126}[a-z0-9]$/, 'Use 3 or more small letters, digits, - or _'),
  description: z.string().trim(),
})

type Values = z.infer<typeof schema>

const toKey = (name: string) =>
  name
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, '-')
    .replace(/^-|-$/g, '')

interface NewWorkflowDialogProps {
  open: boolean
  onOpenChange: (open: boolean) => void
}

export function NewWorkflowDialog({ open, onOpenChange }: NewWorkflowDialogProps) {
  const create = useCreateWorkflow()
  const navigate = useNavigate()
  const { register, handleSubmit, formState, setValue } = useForm<Values>({
    resolver: zodResolver(schema),
    defaultValues: { name: '', key: '', description: '' },
  })
  const { errors, dirtyFields } = formState

  const submit = handleSubmit((values) =>
    create.mutate(values, {
      onSuccess: ({ id }) => navigate({ to: '/workflows/$workflowId', params: { workflowId: id } }),
    }),
  )

  return (
    <Dialog
      open={open}
      onOpenChange={onOpenChange}
      title="New workflow"
      description="It starts with three example tasks that you can change."
    >
      <form onSubmit={submit} noValidate className="grid gap-3">
        <TextField
          label="Name"
          placeholder="Order fulfilment"
          error={errors.name?.message}
          {...register('name', {
            onChange: (event) => {
              if (!dirtyFields.key) setValue('key', toKey(event.target.value))
            },
          })}
        />
        <TextField
          label="Key"
          hint="Used in the API and cannot change later"
          error={errors.key?.message}
          {...register('key')}
        />
        <TextField label="Description" {...register('description')} />
        <FormError error={create.error} />
        <DialogActions>
          <Button onClick={() => onOpenChange(false)}>Close</Button>
          <Button type="submit" variant="primary" busy={create.isPending}>
            Create workflow
          </Button>
        </DialogActions>
      </form>
    </Dialog>
  )
}
