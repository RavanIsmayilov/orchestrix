import { Background, type Edge, type NodeChangeset, ReactFlow } from '@xyflow/react'
import { useMemo } from 'react'
import type { TaskRun } from '@/features/executions/types'
import { useMediaQuery } from '@/shared/lib/use-media-query'
import { fitViewOptions, GraphControls } from './graph-controls'
import { layoutTasks, NODE_HEIGHT, NODE_WIDTH } from './layout'
import { TaskNode, type TaskNodeType } from './task-node'
import { type GraphDefinition, mainTasks } from './types'

const READABLE_ZOOM = 0.75
const nodeTypes = { task: TaskNode }

interface WorkflowGraphProps {
  graph: GraphDefinition
  runs?: ReadonlyMap<string, TaskRun>
  selectedKey?: string | null
  onSelect?: (taskKey: string) => void
  still?: boolean
}

export function WorkflowGraph({ graph, runs, selectedKey, onSelect, still }: WorkflowGraphProps) {
  const tasks = useMemo(() => mainTasks(graph), [graph])
  const shape = JSON.stringify(tasks.map(({ taskKey, dependsOn }) => [taskKey, dependsOn ?? []]))
  const positions = useMemo(() => layoutTasks(JSON.parse(shape)), [shape])

  const wide = useMediaQuery('(min-width: 40rem)')
  const initialView =
    wide || !selectedKey ? fitViewOptions : { nodes: [{ id: selectedKey }], maxZoom: READABLE_ZOOM }

  const selectNode = (changes: NodeChangeset<TaskNodeType>) => {
    const selection = changes.getByType('select').find(({ selected }) => selected)
    if (selection) onSelect?.(selection.id)
  }

  const nodes = tasks.map<TaskNodeType>((definition) => ({
    id: definition.taskKey,
    type: 'task',
    position: positions.get(definition.taskKey) ?? { x: 0, y: 0 },
    data: { definition, run: runs?.get(definition.taskKey) },
    selected: definition.taskKey === selectedKey,
    width: NODE_WIDTH,
    height: NODE_HEIGHT,
  }))

  const edges = tasks.flatMap((task) =>
    (task.dependsOn ?? []).map<Edge>((source) => {
      const reached = !runs || runs.get(source)?.task.status === 'SUCCEEDED'
      return {
        id: `${source}>${task.taskKey}`,
        source,
        target: task.taskKey,
        style: {
          strokeWidth: 2,
          stroke: reached ? 'var(--color-wire)' : 'var(--color-smoke)',
          strokeDasharray: reached ? undefined : '4 6',
        },
      }
    }),
  )

  return (
    <ReactFlow
      key={shape}
      nodes={nodes}
      edges={edges}
      nodeTypes={nodeTypes}
      onNodesChange={selectNode}
      fitView
      fitViewOptions={initialView}
      minZoom={0.25}
      maxZoom={1.5}
      nodesDraggable={false}
      nodesConnectable={false}
      edgesFocusable={false}
      elementsSelectable={!still}
      nodesFocusable={!still}
      panOnDrag={!still}
      zoomOnScroll={false}
      zoomOnPinch={!still}
      zoomOnDoubleClick={false}
      preventScrolling={false}
    >
      <Background gap={22} size={1.4} color="var(--color-smoke)" />
      {!still && <GraphControls />}
    </ReactFlow>
  )
}
