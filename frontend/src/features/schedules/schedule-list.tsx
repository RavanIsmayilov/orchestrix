import { useWorkflows } from '@/features/workflows/api'
import { useHasRole } from '@/shared/api/session'
import { formatDateTime } from '@/shared/lib/time'
import { Button } from '@/shared/ui/button'
import { type Column, DataList } from '@/shared/ui/data-list'
import { StatusLabel, type Tone } from '@/shared/ui/status'
import { useToggleSchedule } from './api'
import { describeCron } from './cron'
import type { Schedule, ScheduleStatus } from './types'

const STATUS: Record<ScheduleStatus, { label: string; tone: Tone }> = {
  ACTIVE: { label: 'Active', tone: 'success' },
  PAUSED: { label: 'Paused', tone: 'idle' },
  COMPLETED: { label: 'Completed', tone: 'idle' },
}

function ToggleButton({ schedule }: { schedule: Schedule }) {
  const toggle = useToggleSchedule()
  const allowed = useHasRole('OWNER', 'ADMIN')
  if (!allowed || schedule.status === 'COMPLETED') return null
  return (
    <Button busy={toggle.isPending} onClick={() => toggle.mutate(schedule)}>
      {schedule.status === 'ACTIVE' ? 'Pause' : 'Resume'}
    </Button>
  )
}

export function ScheduleList({ schedules }: { schedules: Schedule[] }) {
  const { data } = useWorkflows()
  const workflowNames = new Map(data?.content.map(({ id, name }) => [id, name]))

  const columns: Column<Schedule>[] = [
    {
      header: 'Schedule',
      cell: ({ name, workflowDefinitionId }) => (
        <>
          <span className="block font-medium text-white">{name}</span>
          <span className="text-fog">{workflowNames.get(workflowDefinitionId)}</span>
        </>
      ),
    },
    {
      header: 'Repeats',
      cell: ({ cronExpression, timezone }) => (
        <>
          <span className="block">{cronExpression ? describeCron(cronExpression) : 'Once'}</span>
          <span className="text-fog">{timezone.replaceAll('_', ' ')}</span>
        </>
      ),
    },
    {
      header: 'Next run',
      cell: ({ nextFireAt, status }) =>
        nextFireAt && status === 'ACTIVE' ? formatDateTime(nextFireAt) : 'None',
    },
    {
      header: 'Status',
      cell: ({ status }) => (
        <StatusLabel tone={STATUS[status].tone}>{STATUS[status].label}</StatusLabel>
      ),
    },
    {
      header: 'Actions',
      className: 'md:text-right',
      cell: (schedule) => <ToggleButton schedule={schedule} />,
    },
  ]

  return <DataList label="Schedules" rows={schedules} rowKey={({ id }) => id} columns={columns} />
}
