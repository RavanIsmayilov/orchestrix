import { expect, test } from 'vitest'
import { formatAge, formatDuration, secondsUntil } from './time'

const NOW = Date.parse('2026-01-01T12:00:00Z')

test.each([
  [-50, '0.0 s'],
  [2_340, '2.3 s'],
  [42_400, '42 s'],
  [60_000, '1 min'],
  [95_000, '1 min 35 s'],
  [5_400_000, '1 h 30 min'],
  [172_800_000, '2 d'],
])('%i ms reads as %s', (milliseconds, text) => {
  expect(formatDuration(milliseconds)).toBe(text)
})

test.each([
  ['2026-01-01T11:59:58Z', 'just now'],
  ['2026-01-01T11:59:20Z', '40 s ago'],
  ['2026-01-01T09:00:00Z', '3 h ago'],
])('%s reads as %s', (instant, text) => {
  expect(formatAge(instant, NOW)).toBe(text)
})

test('a time in the past has no seconds left', () => {
  expect(secondsUntil('2026-01-01T11:00:00Z', NOW)).toBe(0)
  expect(secondsUntil('2026-01-01T12:00:02.500Z', NOW)).toBe(3)
})
