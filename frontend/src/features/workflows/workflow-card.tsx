import { Link } from '@tanstack/react-router'
import { TaskIcon } from '@/features/graph/task-icon'
import { mainTasks } from '@/features/graph/types'
import type { Workflow } from './types'

const VISIBLE_ICONS = 5

export const versionText = ({ currentVersion }: Workflow) =>
  currentVersion ? `Version ${currentVersion}` : 'Not published'

export function WorkflowCard({ workflow }: { workflow: Workflow }) {
  const tasks = workflow.draftGraph ? mainTasks(workflow.draftGraph) : []
  const hidden = tasks.length - VISIBLE_ICONS
  return (
    <Link
      to="/workflows/$workflowId"
      params={{ workflowId: workflow.id }}
      className="flex h-full flex-col rounded-2xl border border-transparent bg-surface p-5 transition hover:border-wire"
    >
      <h2 className="text-lg font-medium text-white">{workflow.name}</h2>
      <p className="mt-1 line-clamp-2 flex-1 text-fog">
        {workflow.description || 'No description'}
      </p>
      <div className="mt-5 flex items-center gap-1.5 text-white">
        {tasks.slice(0, VISIBLE_ICONS).map(({ taskKey }) => (
          <span key={taskKey} className="grid size-9 place-items-center rounded-lg bg-shell">
            <TaskIcon taskKey={taskKey} />
          </span>
        ))}
        {hidden > 0 && <span className="pl-1 whitespace-nowrap text-fog">and {hidden} more</span>}
      </div>
      <p className="mt-4 text-fog">
        {versionText(workflow)}, {tasks.length} {tasks.length === 1 ? 'task' : 'tasks'}
      </p>
    </Link>
  )
}
