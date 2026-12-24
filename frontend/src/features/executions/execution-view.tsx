import { useMemo } from 'react'
import { WorkflowGraph } from '@/features/graph/workflow-graph'
import { ExecutionHeader } from './execution-header'
import { TaskPanel } from './task-panel'
import { runToShowFirst } from './task-run'
import { Timeline } from './timeline'
import type { ExecutionDetail } from './types'

interface ExecutionViewProps {
  execution: ExecutionDetail
  selectedKey?: string
  onSelect: (taskKey: string) => void
}

export function ExecutionView({ execution, selectedKey, onSelect }: ExecutionViewProps) {
  const { summary, graph, tasks } = execution
  const runs = useMemo(() => inGraphOrder(execution), [execution])
  const runsByKey = useMemo(() => new Map(tasks.map((run) => [run.task.taskKey, run])), [tasks])
  const selected = (selectedKey && runsByKey.get(selectedKey)) || runToShowFirst(runs)
  const activeKey = selected?.task.taskKey ?? null

  return (
    <div className="flex min-w-0 flex-1 flex-col max-lg:overflow-y-auto">
      <ExecutionHeader summary={summary} />
      <div className="h-[380px] shrink-0 lg:h-auto lg:min-h-0 lg:flex-1">
        <WorkflowGraph graph={graph} runs={runsByKey} selectedKey={activeKey} onSelect={onSelect} />
      </div>
      <div className="grid shrink-0 border-t border-smoke bg-surface lg:h-[310px] lg:grid-cols-[1fr_minmax(340px,404px)]">
        <div className="min-w-0 overflow-y-auto px-4 py-5 sm:px-7">
          <Timeline summary={summary} runs={runs} selectedKey={activeKey} onSelect={onSelect} />
        </div>
        {selected && (
          <div className="overflow-y-auto border-smoke px-4 py-5 max-lg:border-t sm:px-6 lg:border-l">
            <TaskPanel run={selected} graph={graph} />
          </div>
        )}
      </div>
    </div>
  )
}

function inGraphOrder({ graph, tasks }: ExecutionDetail) {
  const order = new Map(graph.tasks.map((task, index) => [task.taskKey, index]))
  const position = (key: string) => order.get(key) ?? graph.tasks.length
  return tasks.toSorted((a, b) => position(a.task.taskKey) - position(b.task.taskKey))
}
