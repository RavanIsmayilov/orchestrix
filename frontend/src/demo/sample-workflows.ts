import type { TaskDefinition } from '@/features/graph/types'

const retryPolicy = {
  maxAttempts: 3,
  initialDelaySeconds: 4,
  multiplier: 1.5,
  maximumDelaySeconds: 60,
  jitterFactor: 0.2,
}

const task = (taskKey: string, queue: string, ...dependsOn: string[]): TaskDefinition => ({
  taskKey,
  taskType: 'demo',
  queue,
  dependsOn,
  retryPolicy,
})

export const FLAKY_TASK = 'book-courier'
export const SLOW_TASK = 'pack-order'

export const SAMPLE_WORKFLOWS = [
  {
    name: 'Order fulfilment',
    key: 'order-fulfilment',
    description: 'From a paid order to a parcel at the door',
    tasks: [
      task('validate-order', 'orders'),
      task('reserve-stock', 'warehouse', 'validate-order'),
      task('charge-card', 'payments', 'validate-order'),
      task(SLOW_TASK, 'warehouse', 'reserve-stock'),
      task('send-invoice', 'orders', 'charge-card'),
      task(FLAKY_TASK, 'shipping', 'charge-card'),
      task('notify-customer', 'orders', SLOW_TASK, FLAKY_TASK),
    ],
  },
  {
    name: 'Refund payment',
    key: 'refund-payment',
    description: 'Gives the money back and takes the stock in again',
    tasks: [
      task('check-refund', 'orders'),
      task('return-stock', 'warehouse', 'check-refund'),
      task('refund-card', 'payments', 'check-refund'),
      task('mail-receipt', 'orders', 'refund-card', 'return-stock'),
    ],
  },
  {
    name: 'Nightly report',
    key: 'nightly-report',
    description: 'Collects the sales of the day for the finance team',
    tasks: [
      task('export-orders', 'orders'),
      task('export-payments', 'payments'),
      task('render-report', 'orders', 'export-orders', 'export-payments'),
      task('mail-report', 'orders', 'render-report'),
    ],
  },
]

export const SAMPLE_WORKERS = [
  { name: 'orders-1', queues: ['orders', 'default'] },
  { name: 'payments-1', queues: ['payments'] },
  { name: 'warehouse-1', queues: ['warehouse'] },
  { name: 'warehouse-2', queues: ['warehouse'] },
  { name: 'shipping-1', queues: ['shipping'] },
]
