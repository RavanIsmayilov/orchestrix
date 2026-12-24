import { Tooltip } from '@base-ui/react/tooltip'
import { motion } from 'motion/react'
import { cn } from '@/shared/lib/cn'
import { formatDuration } from '@/shared/lib/time'
import { useNow } from '@/shared/lib/use-now'
import { isFinished } from './status'
import { attemptDuration } from './task-run'
import type { AttemptStatus, ExecutionSummary, TaskAttempt, TaskRun } from './types'

const BAR: Record<AttemptStatus, string> = {
  RUNNING: 'bg-signal',
  SUCCEEDED: 'bg-mint-deep',
  FAILED: 'bg-flare',
  LEASE_EXPIRED: 'bg-flare',
  CANCELLED: 'bg-fog',
}

const OUTCOME: Record<AttemptStatus, string> = {
  RUNNING: 'running',
  SUCCEEDED: 'succeeded',
  FAILED: 'failed',
  LEASE_EXPIRED: 'lost its worker',
  CANCELLED: 'cancelled',
}

interface Scale {
  start: number
  length: number
  now: number
}

function AttemptBar({ attempt, scale }: { attempt: TaskAttempt; scale: Scale }) {
  const duration = attemptDuration(attempt, scale.now)
  const text = `Attempt ${attempt.attempt} ${OUTCOME[attempt.status]}, ${formatDuration(duration)}`
  return (
    <Tooltip.Root>
      <Tooltip.Trigger
        aria-label={text}
        className="absolute inset-y-0 flex min-w-1.5 items-center"
        style={{
          left: `${((Date.parse(attempt.startedAt) - scale.start) / scale.length) * 100}%`,
          width: `${(duration / scale.length) * 100}%`,
        }}
      >
        <motion.span
          initial={{ scaleX: 0 }}
          animate={{ scaleX: 1 }}
          transition={{ duration: 0.35, ease: 'easeOut' }}
          className={cn('h-3 w-full origin-left rounded-md', BAR[attempt.status])}
        />
      </Tooltip.Trigger>
      <Tooltip.Portal>
        <Tooltip.Positioner sideOffset={4}>
          <Tooltip.Popup className="rounded-lg border border-smoke bg-shell px-3 py-1.5 text-sm text-white shadow-popup">
            {text}
          </Tooltip.Popup>
        </Tooltip.Positioner>
      </Tooltip.Portal>
    </Tooltip.Root>
  )
}

interface TimelineProps {
  summary: ExecutionSummary
  runs: TaskRun[]
  selectedKey: string | null
  onSelect: (taskKey: string) => void
}

export function Timeline({ summary, runs, selectedKey, onSelect }: TimelineProps) {
  const now = useNow(1000, !isFinished(summary.status))
  const start = Date.parse(summary.startedAt ?? summary.createdAt)
  const end = summary.completedAt ? Date.parse(summary.completedAt) : now
  const scale = { start, length: Math.max(end - start, 1), now }

  return (
    <section aria-label="Timeline" className="min-w-0">
      <header className="flex items-baseline justify-between gap-4">
        <h2 className="text-lg font-medium text-white">Timeline</h2>
        <span className="text-fog">{formatDuration(scale.length)}</span>
      </header>
      <Tooltip.Provider delay={100}>
        <ul className="mt-3 grid">
          {runs.map(({ task, attempts }) => (
            <li
              key={task.id}
              className="grid grid-cols-[minmax(96px,170px)_1fr] items-center gap-4"
            >
              <button
                type="button"
                onClick={() => onSelect(task.taskKey)}
                className={cn(
                  'truncate py-1.5 text-left hover:text-white',
                  task.taskKey === selectedKey && 'text-white',
                )}
              >
                {task.taskKey}
              </button>
              <div className="relative h-6">
                {attempts.map((attempt) => (
                  <AttemptBar key={attempt.attempt} attempt={attempt} scale={scale} />
                ))}
              </div>
            </li>
          ))}
        </ul>
      </Tooltip.Provider>
    </section>
  )
}
