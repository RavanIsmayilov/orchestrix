import { ApiError } from '@/shared/api/http'

const MINUTE = 60_000
const MINUTES_PER_YEAR = 366 * 24 * 60

const FIELDS = [
  { min: 0, max: 59, read: (date: Date) => date.getMinutes() },
  { min: 0, max: 23, read: (date: Date) => date.getHours() },
  { min: 1, max: 31, read: (date: Date) => date.getDate() },
  { min: 1, max: 12, read: (date: Date) => date.getMonth() + 1 },
  { min: 0, max: 7, read: (date: Date) => date.getDay() },
]

const invalid = (expression: string) =>
  new ApiError(400, `Invalid cron expression '${expression}'. Example: 30 6 * * 1-5`)

function parsePart(part: string, min: number, max: number) {
  const match = /^(?:\*|(\d+)(?:-(\d+))?)(?:\/([1-9]\d*))?$/.exec(part)
  if (!match) return null
  const [, from, to, step] = match
  const start = from === undefined ? min : Number(from)
  const end = to === undefined ? (from === undefined || step ? max : start) : Number(to)
  if (start < min || end > max || start > end) return null
  return { start, end, step: Number(step ?? 1) }
}

function parse(expression: string) {
  const parts = expression.trim().split(/\s+/)
  if (parts.length !== FIELDS.length) throw invalid(expression)
  return FIELDS.map(({ min, max, read }, index) => {
    const ranges = (parts[index] ?? '').split(',').map((part) => {
      const range = parsePart(part, min, max)
      if (!range) throw invalid(expression)
      return range
    })
    const accepts = (value: number) =>
      ranges.some(({ start, end, step }) => {
        return value >= start && value <= end && (value - start) % step === 0
      })
    const isWeekday = max === 7
    return (date: Date) => accepts(read(date)) || (isWeekday && date.getDay() === 0 && accepts(7))
  })
}

export function nextCronTime(expression: string, after: number) {
  const fields = parse(expression)
  const first = (Math.floor(after / MINUTE) + 1) * MINUTE
  for (let minute = 0; minute < MINUTES_PER_YEAR; minute += 1) {
    const time = first + minute * MINUTE
    const date = new Date(time)
    if (fields.every((matches) => matches(date))) return time
  }
  throw invalid(expression)
}
