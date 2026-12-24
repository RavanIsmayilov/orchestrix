import { Link } from '@tanstack/react-router'
import { TaskActions } from '@/features/executions/task-actions'
import { formatAge } from '@/shared/lib/time'
import { useNow } from '@/shared/lib/use-now'
import { type Column, DataList } from '@/shared/ui/data-list'
import type { DeadLetter } from './api'

const describeError = ({ task: { error } }: DeadLetter) =>
  error?.message ?? error?.code ?? 'No error message'

export function DeadLetterList({ letters }: { letters: DeadLetter[] }) {
  const now = useNow(5_000)

  const columns: Column<DeadLetter>[] = [
    {
      header: 'Task',
      cell: ({ task, execution }) => (
        <>
          <Link
            to="/executions/$executionId"
            params={{ executionId: execution.id }}
            search={{ task: task.taskKey }}
            className="block font-medium text-white underline-offset-4 hover:underline"
          >
            {task.taskKey}
          </Link>
          <span className="text-fog">{execution.workflowName}</span>
        </>
      ),
    },
    {
      header: 'Error',
      cell: (letter) => <span className="text-flare-soft">{describeError(letter)}</span>,
    },
    {
      header: 'Attempts',
      cell: ({ task }) => (
        <>
          {task.attempt}
          <span className="md:hidden"> {task.attempt === 1 ? 'attempt' : 'attempts'}</span>
        </>
      ),
    },
    {
      header: 'Failed',
      cell: ({ task }) => (task.completedAt ? formatAge(task.completedAt, now) : ''),
    },
    {
      header: 'Actions',
      className: 'md:*:justify-end md:text-right',
      cell: ({ task }) => <TaskActions task={task} />,
    },
  ]

  return (
    <DataList label="Dead letter" rows={letters} rowKey={({ task }) => task.id} columns={columns} />
  )
}
