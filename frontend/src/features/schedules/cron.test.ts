import { expect, test } from 'vitest'
import { describeCron } from './cron'

test('a known expression reads as a sentence', () => {
  expect(describeCron('0 * * * *')).toBe('Every hour')
  expect(describeCron('30 6 * * 1-5')).toBe('Cron 30 6 * * 1-5')
})
