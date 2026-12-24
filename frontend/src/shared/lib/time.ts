const SECOND = 1000
const MINUTE = 60 * SECOND
const HOUR = 60 * MINUTE
const DAY = 24 * HOUR

const dateTime = new Intl.DateTimeFormat('en-GB', { dateStyle: 'medium', timeStyle: 'short' })

export const formatDateTime = (instant: string) => dateTime.format(new Date(instant))

export function formatDuration(milliseconds: number) {
  const value = Math.max(0, milliseconds)
  if (value < 10 * SECOND) return `${(value / SECOND).toFixed(1)} s`
  if (value < MINUTE) return `${Math.round(value / SECOND)} s`
  if (value < HOUR) {
    const seconds = Math.floor((value % MINUTE) / SECOND)
    return seconds ? `${Math.floor(value / MINUTE)} min ${seconds} s` : `${value / MINUTE} min`
  }
  if (value < DAY) return `${Math.floor(value / HOUR)} h ${Math.floor((value % HOUR) / MINUTE)} min`
  return `${Math.floor(value / DAY)} d`
}

export function formatAge(instant: string, now: number) {
  const age = now - Date.parse(instant)
  if (age < 5 * SECOND) return 'just now'
  if (age < MINUTE) return `${Math.floor(age / SECOND)} s ago`
  if (age < HOUR) return `${Math.floor(age / MINUTE)} min ago`
  if (age < DAY) return `${Math.floor(age / HOUR)} h ago`
  return `${Math.floor(age / DAY)} d ago`
}

export const secondsUntil = (instant: string, now: number) =>
  Math.max(0, Math.ceil((Date.parse(instant) - now) / SECOND))
