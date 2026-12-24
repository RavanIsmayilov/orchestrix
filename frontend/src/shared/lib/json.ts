export type JsonResult = { ok: true; value: unknown } | { ok: false; error: string }

export function parseJson(text: string): JsonResult {
  try {
    return { ok: true, value: JSON.parse(text) }
  } catch (error) {
    return { ok: false, error: error instanceof Error ? error.message : 'This is not valid JSON' }
  }
}

export const formatJson = (value: unknown) => JSON.stringify(value, null, 2)

export const isJsonObject = (value: unknown): value is Record<string, unknown> =>
  typeof value === 'object' && value !== null && !Array.isArray(value)
