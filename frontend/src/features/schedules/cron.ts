import type { SelectOption } from '@/shared/ui/select'

export const CUSTOM = 'custom'

export const FREQUENCIES: SelectOption<string>[] = [
  { value: '*/5 * * * *', label: 'Every 5 minutes' },
  { value: '0 * * * *', label: 'Every hour' },
  { value: '0 9 * * *', label: 'Every day at 09:00' },
  { value: '0 9 * * 1', label: 'Every Monday at 09:00' },
  { value: CUSTOM, label: 'Custom cron expression' },
]

export const describeCron = (expression: string) =>
  FREQUENCIES.find(({ value }) => value === expression)?.label ?? `Cron ${expression}`
