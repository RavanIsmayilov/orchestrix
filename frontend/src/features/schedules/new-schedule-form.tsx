import { zodResolver } from '@hookform/resolvers/zod'
import { Controller, useForm } from 'react-hook-form'
import type { Workflow } from '@/features/workflows/types'
import { z } from '@/shared/lib/zod'
import { Button } from '@/shared/ui/button'
import { DialogActions } from '@/shared/ui/dialog'
import { TextField } from '@/shared/ui/field'
import { FormError } from '@/shared/ui/form-error'
import { Select } from '@/shared/ui/select'
import { useCreateSchedule } from './api'
import { CUSTOM, FREQUENCIES } from './cron'
import type { MisfirePolicy } from './types'

const MISFIRE_OPTIONS: { value: MisfirePolicy; label: string }[] = [
  { value: 'SKIP', label: 'Skip it' },
  { value: 'FIRE_ONCE', label: 'Run once when possible' },
  { value: 'CATCH_UP_LIMITED', label: 'Run the missed ones, up to 5' },
]

const schema = z
  .object({
    name: z.string().trim().min(1, 'Enter a name'),
    workflowDefinitionId: z.string(),
    frequency: z.string(),
    cronExpression: z.string().trim(),
    misfirePolicy: z.enum(['SKIP', 'FIRE_ONCE', 'CATCH_UP_LIMITED']),
  })
  .refine(({ frequency, cronExpression }) => frequency !== CUSTOM || cronExpression !== '', {
    path: ['cronExpression'],
    message: 'Enter a cron expression',
  })

type Values = z.infer<typeof schema>

interface NewScheduleFormProps {
  workflows: [Workflow, ...Workflow[]]
  onClose: () => void
}

export function NewScheduleForm({ workflows, onClose }: NewScheduleFormProps) {
  const create = useCreateSchedule()
  const { timeZone } = Intl.DateTimeFormat().resolvedOptions()
  const { control, register, handleSubmit, formState, watch } = useForm<Values>({
    resolver: zodResolver(schema),
    defaultValues: {
      name: '',
      workflowDefinitionId: workflows[0].id,
      frequency: '0 * * * *',
      cronExpression: '',
      misfirePolicy: 'SKIP',
    },
  })
  const { errors } = formState

  const submit = handleSubmit(({ frequency, cronExpression, ...schedule }) =>
    create.mutate(
      {
        ...schedule,
        scheduleType: 'CRON',
        cronExpression: frequency === CUSTOM ? cronExpression : frequency,
        timezone: timeZone,
      },
      { onSuccess: onClose },
    ),
  )

  return (
    <form onSubmit={submit} noValidate className="grid gap-4">
      <TextField label="Name" error={errors.name?.message} {...register('name')} />
      <Controller
        control={control}
        name="workflowDefinitionId"
        render={({ field }) => (
          <Select
            label="Workflow"
            options={workflows.map(({ id, name }) => ({ value: id, label: name }))}
            value={field.value}
            onChange={field.onChange}
          />
        )}
      />
      <Controller
        control={control}
        name="frequency"
        render={({ field }) => (
          <Select
            label="Repeat"
            options={FREQUENCIES}
            value={field.value}
            onChange={field.onChange}
          />
        )}
      />
      {watch('frequency') === CUSTOM && (
        <TextField
          label="Cron expression"
          hint="Minute, hour, day of month, month, day of week"
          placeholder="30 6 * * 1-5"
          error={errors.cronExpression?.message}
          {...register('cronExpression')}
        />
      )}
      <Controller
        control={control}
        name="misfirePolicy"
        render={({ field }) => (
          <Select
            label="If a run is missed"
            options={MISFIRE_OPTIONS}
            value={field.value}
            onChange={field.onChange}
          />
        )}
      />
      <p className="text-fog">Times are in {timeZone.replaceAll('_', ' ')}.</p>
      <FormError error={create.error} />
      <DialogActions>
        <Button onClick={onClose}>Close</Button>
        <Button type="submit" variant="primary" busy={create.isPending}>
          Create schedule
        </Button>
      </DialogActions>
    </form>
  )
}
