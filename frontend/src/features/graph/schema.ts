import { parseJson } from '@/shared/lib/json'
import { z } from '@/shared/lib/zod'
import type { GraphDefinition } from './types'

const taskSchema = z.looseObject({
  taskKey: z.string().min(1),
  taskType: z.string().min(1),
  queue: z.string().min(1),
  dependsOn: z.array(z.string()).nullish(),
})

const graphSchema = z.object({ tasks: z.array(taskSchema).min(1, 'Add at least one task') })

type GraphResult =
  { graph: GraphDefinition; error?: undefined } | { graph?: undefined; error: string }

export function parseGraph(text: string): GraphResult {
  const json = parseJson(text)
  if (!json.ok) return { error: json.error }

  const result = graphSchema.safeParse(json.value)
  if (!result.success) {
    const issue = result.error.issues[0]
    return { error: issue ? `${issue.path.join('.')}: ${issue.message}` : 'Invalid definition' }
  }

  const keys = result.data.tasks.map((task) => task.taskKey)
  const duplicate = keys.find((key, index) => keys.indexOf(key) !== index)
  if (duplicate) return { error: `Two tasks have the key ${duplicate}` }

  return { graph: json.value as GraphDefinition }
}
