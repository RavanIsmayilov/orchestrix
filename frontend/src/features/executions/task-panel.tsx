import { motion } from 'motion/react'
import { type GraphDefinition, maxAttemptsOf, type TaskDefinition } from '@/features/graph/types'
import { formatDuration } from '@/shared/lib/time'
import { useNow } from '@/shared/lib/use-now'
import { TONE_TEXT } from '@/shared/ui/status'
import { TASK_STATUS } from './status'
import { TaskActions } from './task-actions'
import { TaskData } from './task-data'
import { attemptDuration, describeRun } from './task-run'
import type { TaskAttempt, TaskRun } from './types'

function AttemptItem({ attempt, now }: { attempt: TaskAttempt; now: number }) {
  const error =
    attempt.status === 'LEASE_EXPIRED'
      ? 'The worker stopped answering'
      : (attempt.error?.message ?? attempt.error?.code)
  return (
    <li className="border-t border-smoke py-2.5">
      <div className="flex justify-between gap-4">
        <span>
          Attempt {attempt.attempt}
          {attempt.workerName && <span className="text-fog"> on {attempt.workerName}</span>}
        </span>
        <span className="whitespace-nowrap">{formatDuration(attemptDuration(attempt, now))}</span>
      </div>
      {error && <p className="text-sm break-words text-flare-soft">{error}</p>}
    </li>
  )
}

function attemptsText(run: TaskRun, definition?: TaskDefinition) {
  const limit = maxAttemptsOf(definition)
  const { attempt } = run.task
  if (attempt === 0) return `Up to ${limit} attempts`
  return attempt <= limit ? `Attempt ${attempt} of ${limit}` : `Attempt ${attempt}, started by hand`
}

export function TaskPanel({ run, graph }: { run: TaskRun; graph: GraphDefinition }) {
  const { task, attempts } = run
  const now = useNow(1000)
  const definition = graph.tasks.find(({ taskKey }) => taskKey === task.taskKey)
  const undoStep = definition?.compensationTaskKey

  return (
    <motion.section
      key={task.id}
      aria-label={`Task ${task.taskKey}`}
      initial={{ opacity: 0, x: 12 }}
      animate={{ opacity: 1, x: 0 }}
      transition={{ duration: 0.2 }}
    >
      <h2 className="text-lg font-medium break-words text-white">{task.taskKey}</h2>
      <p className="mt-0.5 mb-3">
        <span className={TONE_TEXT[TASK_STATUS[task.status].tone]}>{describeRun(run, now)}</span>
        <span className="text-fog">. {attemptsText(run, definition)}</span>
      </p>
      <div className="mb-4 empty:hidden">
        <TaskActions task={task} />
      </div>
      <ul>
        {attempts.toReversed().map((attempt) => (
          <AttemptItem key={attempt.attempt} attempt={attempt} now={now} />
        ))}
        {undoStep && (
          <li className="flex justify-between gap-4 border-t border-smoke py-2.5">
            Undo step <span className="text-fog">{undoStep}</span>
          </li>
        )}
      </ul>
      <TaskData task={task} />
    </motion.section>
  )
}
