import { useHasRole } from '@/shared/api/session'
import { formatAge } from '@/shared/lib/time'
import { useNow } from '@/shared/lib/use-now'
import { Button } from '@/shared/ui/button'
import { type Column, DataList } from '@/shared/ui/data-list'
import { StatusLabel, type Tone } from '@/shared/ui/status'
import { useDrainWorker } from './api'
import { LoadMeter } from './load-meter'
import type { Worker, WorkerStatus } from './types'

const STATUS: Record<WorkerStatus, { label: string; tone: Tone }> = {
  ONLINE: { label: 'Online', tone: 'success' },
  DRAINING: { label: 'Finishing its tasks', tone: 'waiting' },
  OFFLINE: { label: 'Offline', tone: 'idle' },
}

function DrainButton({ worker }: { worker: Worker }) {
  const drain = useDrainWorker()
  const allowed = useHasRole('OWNER', 'ADMIN', 'OPERATOR')
  if (!allowed || worker.status !== 'ONLINE') return null
  return (
    <Button busy={drain.isPending} onClick={() => drain.mutate(worker)}>
      Stop new tasks
    </Button>
  )
}

export function WorkerList({ workers }: { workers: Worker[] }) {
  const now = useNow(5_000)

  const columns: Column<Worker>[] = [
    {
      header: 'Worker',
      cell: ({ name, queues }) => (
        <>
          <span className="block font-medium text-white">{name}</span>
          <span className="text-fog">Queues: {queues.join(', ')}</span>
        </>
      ),
    },
    {
      header: 'Status',
      cell: ({ status }) => (
        <StatusLabel tone={STATUS[status].tone}>{STATUS[status].label}</StatusLabel>
      ),
    },
    { header: 'Load', cell: (worker) => <LoadMeter worker={worker} /> },
    {
      header: 'Last seen',
      cell: ({ lastHeartbeatAt }) => (lastHeartbeatAt ? formatAge(lastHeartbeatAt, now) : 'Never'),
    },
    {
      header: 'Actions',
      className: 'text-right max-md:text-left',
      cell: (worker) => <DrainButton worker={worker} />,
    },
  ]

  return <DataList label="Workers" rows={workers} rowKey={({ id }) => id} columns={columns} />
}
