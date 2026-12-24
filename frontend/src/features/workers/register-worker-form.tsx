import { zodResolver } from '@hookform/resolvers/zod'
import { useForm } from 'react-hook-form'
import { z } from '@/shared/lib/zod'
import { Button } from '@/shared/ui/button'
import { DialogActions } from '@/shared/ui/dialog'
import { TextField } from '@/shared/ui/field'
import { FormError } from '@/shared/ui/form-error'
import { useRegisterWorker } from './api'

const toQueues = (text: string) =>
  text
    .split(',')
    .map((queue) => queue.trim())
    .filter(Boolean)

const schema = z.object({
  name: z.string().trim().min(1, 'Enter a name'),
  queues: z.string().refine((text) => toQueues(text).length > 0, 'Enter at least one queue'),
  maxConcurrency: z.coerce.number<string>().int('Use a whole number').min(1, 'Use 1 or more'),
})

interface RegisterWorkerFormProps {
  onRegistered: (apiKey: string) => void
  onClose: () => void
}

export function RegisterWorkerForm({ onRegistered, onClose }: RegisterWorkerFormProps) {
  const registerWorker = useRegisterWorker()
  const { register, handleSubmit, formState } = useForm({
    resolver: zodResolver(schema),
    defaultValues: { name: '', queues: 'default', maxConcurrency: '5' },
  })
  const { errors } = formState

  const submit = handleSubmit(({ queues, ...worker }) =>
    registerWorker.mutate(
      { ...worker, queues: toQueues(queues) },
      { onSuccess: ({ rawKey }) => onRegistered(rawKey) },
    ),
  )

  return (
    <form onSubmit={submit} noValidate className="grid gap-3">
      <TextField
        label="Name"
        placeholder="shipping-1"
        error={errors.name?.message}
        {...register('name')}
      />
      <TextField
        label="Queues"
        hint="Separate them with commas"
        error={errors.queues?.message}
        {...register('queues')}
      />
      <TextField
        label="Tasks at once"
        inputMode="numeric"
        error={errors.maxConcurrency?.message}
        {...register('maxConcurrency')}
      />
      <FormError error={registerWorker.error} />
      <DialogActions>
        <Button onClick={onClose}>Close</Button>
        <Button type="submit" variant="primary" busy={registerWorker.isPending}>
          Add worker
        </Button>
      </DialogActions>
    </form>
  )
}
