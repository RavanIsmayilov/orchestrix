import type { TaskRun } from '@/features/executions/types'
import { WorkflowGraph } from '@/features/graph/workflow-graph'
import { sampleGraph, sampleRuns } from './sample'

const noop = () => {}

const runsByKey = new Map<string, TaskRun>(sampleRuns().map((run) => [run.task.taskKey, run]))

export const AuthPreview = () => (
  <section
    aria-label="Example of a running workflow"
    className="relative hidden border-l border-smoke lg:block"
  >
    <WorkflowGraph graph={sampleGraph} runs={runsByKey} selectedKey={null} onSelect={noop} still />
    <p className="absolute inset-x-12 bottom-12 max-w-md text-2xl leading-snug font-light text-white">
      See every task of a workflow, and fix the one that fails.
    </p>
  </section>
)
