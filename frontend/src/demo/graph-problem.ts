import type { GraphDefinition } from '@/features/graph/types'

export function findGraphProblem({ tasks }: GraphDefinition) {
  const keys = new Set(tasks.map(({ taskKey }) => taskKey))
  for (const { taskKey, dependsOn } of tasks) {
    const missing = dependsOn?.find((key) => !keys.has(key))
    if (missing) return `Task '${taskKey}' depends on unknown task '${missing}'`
  }

  const sorted = new Set<string>()
  let waiting = tasks
  while (waiting.length > 0) {
    const ready = waiting.filter(
      ({ dependsOn }) => dependsOn?.every((key) => sorted.has(key)) ?? true,
    )
    if (ready.length === 0) return 'The tasks depend on each other in a circle'
    for (const { taskKey } of ready) sorted.add(taskKey)
    waiting = waiting.filter(({ taskKey }) => !sorted.has(taskKey))
  }
  return null
}
