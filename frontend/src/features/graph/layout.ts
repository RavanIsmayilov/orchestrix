import { Graph, layout } from '@dagrejs/dagre'

export const NODE_WIDTH = 232
export const NODE_HEIGHT = 74

const COLUMN_GAP = 56
const ROW_GAP = 48

type TaskLink = [taskKey: string, dependsOn: string[]]

export function layoutTasks(links: TaskLink[]) {
  const graph = new Graph()
    .setGraph({ rankdir: 'LR', nodesep: ROW_GAP, ranksep: COLUMN_GAP })
    .setDefaultEdgeLabel(() => ({}))

  for (const [taskKey] of links) {
    graph.setNode(taskKey, { width: NODE_WIDTH, height: NODE_HEIGHT })
  }
  for (const [taskKey, dependsOn] of links) {
    for (const source of dependsOn) if (graph.hasNode(source)) graph.setEdge(source, taskKey)
  }
  layout(graph)

  return new Map(
    links.map(([taskKey]) => {
      const { x, y } = graph.node(taskKey) as { x: number; y: number }
      return [taskKey, { x: x - NODE_WIDTH / 2, y: y - NODE_HEIGHT / 2 }]
    }),
  )
}
