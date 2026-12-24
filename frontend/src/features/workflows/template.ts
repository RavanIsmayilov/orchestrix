import type { GraphDefinition } from '@/features/graph/types'

export const starterGraph: GraphDefinition = {
  tasks: [
    { taskKey: 'validate-order', taskType: 'http', queue: 'default' },
    {
      taskKey: 'charge-card',
      taskType: 'http',
      queue: 'default',
      dependsOn: ['validate-order'],
      retryPolicy: {
        maxAttempts: 5,
        initialDelaySeconds: 5,
        multiplier: 2,
        maximumDelaySeconds: 60,
        jitterFactor: 0.2,
      },
    },
    { taskKey: 'send-invoice', taskType: 'http', queue: 'default', dependsOn: ['charge-card'] },
  ],
}
