import { Handle, type Node, type NodeProps, Position } from '@xyflow/react'
import { TASK_STATUS } from '@/features/executions/status'
import { describeRun } from '@/features/executions/task-run'
import type { TaskRun } from '@/features/executions/types'
import { cn } from '@/shared/lib/cn'
import { useNow } from '@/shared/lib/use-now'
import { TONE_TEXT, type Tone } from '@/shared/ui/status'
import { NODE_HEIGHT, NODE_WIDTH } from './layout'
import { TaskIcon } from './task-icon'
import type { TaskDefinition } from './types'

export type TaskNodeType = Node<{ definition: TaskDefinition; run?: TaskRun }, 'task'>

const FRAME: Record<Tone, string> = {
  success: 'border-smoke',
  active: 'border-signal ring-1 ring-signal',
  waiting: 'border-ember ring-1 ring-ember shadow-ember',
  danger: 'border-flare ring-1 ring-flare shadow-ember',
  idle: 'border-smoke border-dashed',
}

const ICON: Record<Tone, string> = {
  success: 'bg-shell',
  active: 'bg-signal-icon',
  waiting: 'bg-ember-icon',
  danger: 'bg-ember-icon',
  idle: 'bg-shell text-fog',
}

const TICKING = new Set(['RUNNING', 'RETRY_WAIT'])

const handleClass = '!size-[11px] !min-h-0 !min-w-0 !rounded-full !border-2 !border-wire !bg-void'

function RunText({ run }: { run: TaskRun }) {
  const now = useNow(1000, TICKING.has(run.task.status))
  return describeRun(run, now)
}

export function TaskNode({ data: { definition, run }, selected }: NodeProps<TaskNodeType>) {
  const tone = run ? TASK_STATUS[run.task.status].tone : 'success'
  return (
    <div
      style={{ width: NODE_WIDTH, height: NODE_HEIGHT }}
      className={cn(
        'flex items-center gap-3 rounded-xl border bg-surface px-3 text-left transition-colors',
        FRAME[tone],
        selected && 'bg-shell',
      )}
    >
      <Handle
        type="target"
        position={Position.Left}
        isConnectable={false}
        className={handleClass}
      />
      <span
        className={cn(
          'grid size-[42px] shrink-0 place-items-center rounded-[9px] text-white',
          ICON[tone],
        )}
      >
        <TaskIcon taskKey={definition.taskKey} />
      </span>
      <span className="min-w-0">
        <span className="block truncate font-medium text-white">{definition.taskKey}</span>
        <span className={cn('block truncate text-[13.5px]', run ? TONE_TEXT[tone] : 'text-fog')}>
          {run ? <RunText run={run} /> : `Queue ${definition.queue}`}
        </span>
      </span>
      <Handle
        type="source"
        position={Position.Right}
        isConnectable={false}
        className={handleClass}
      />
    </div>
  )
}
