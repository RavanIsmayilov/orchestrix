import { expect, test } from 'vitest'
import { layoutTasks } from './layout'
import { parseGraph } from './schema'
import { mainTasks } from './types'

const task = (taskKey: string, options = {}) => ({
  taskKey,
  taskType: 'demo',
  queue: 'default',
  ...options,
})
const parse = (...tasks: unknown[]) => parseGraph(JSON.stringify({ tasks }))

test('a definition keeps the fields that the editor does not know', () => {
  expect(parse(task('a', { heartbeatSeconds: 5 })).graph?.tasks[0]).toHaveProperty(
    'heartbeatSeconds',
    5,
  )
})

test.each([
  ['broken JSON', parseGraph('{'), /./],
  ['no tasks', parse(), 'Add at least one task'],
  ['a task without a queue', parse({ taskKey: 'a', taskType: 'demo' }), /^tasks\.0\.queue/],
  ['a repeated key', parse(task('a'), task('a')), 'Two tasks have the key a'],
])('%s is an error', (_name, { error }, message) => {
  expect(error).toMatch(message)
})

test('undo tasks are not part of the drawing', () => {
  const tasks = [task('charge', { compensationTaskKey: 'refund' }), task('refund')]
  expect(mainTasks({ tasks }).map(({ taskKey }) => taskKey)).toEqual(['charge'])
})

test('a task stands to the right of the tasks it waits for', () => {
  const positions = layoutTasks([
    ['c', ['a', 'b', 'missing']],
    ['a', []],
    ['b', []],
  ])
  const x = (key: string) => positions.get(key)?.x ?? Number.NaN
  expect(x('a')).toBe(x('b'))
  expect(x('c')).toBeGreaterThan(x('a'))
})
