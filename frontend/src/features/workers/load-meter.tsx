import { Meter } from '@base-ui/react/meter'
import type { Worker } from './types'

export const LoadMeter = ({ worker }: { worker: Worker }) => (
  <Meter.Root
    value={worker.activeTaskCount}
    max={worker.maxConcurrency}
    aria-label={`Load of ${worker.name}`}
    getAriaValueText={(_, value) => `${value} of ${worker.maxConcurrency} tasks`}
    className="grid w-40 gap-1.5"
  >
    <span aria-hidden>
      {worker.activeTaskCount} of {worker.maxConcurrency} tasks
    </span>
    <Meter.Track className="h-1.5 overflow-hidden rounded-full bg-smoke">
      <Meter.Indicator className="h-full rounded-full bg-signal transition-all" />
    </Meter.Track>
  </Meter.Root>
)
