import { Collapsible } from '@base-ui/react/collapsible'
import { ChevronRight } from 'lucide-react'
import { formatJson } from '@/shared/lib/json'
import type { TaskExecution } from './types'

function JsonBlock({ label, value }: { label: string; value: unknown }) {
  return (
    <Collapsible.Root className="border-t border-smoke">
      <Collapsible.Trigger className="group flex w-full items-center gap-2 py-2.5 hover:text-white">
        <ChevronRight className="size-4 text-fog transition group-data-panel-open:rotate-90" />
        {label}
      </Collapsible.Trigger>
      <Collapsible.Panel>
        <pre className="mb-3 max-h-60 overflow-auto rounded-lg bg-void p-3 text-[13px] leading-5">
          {formatJson(value)}
        </pre>
      </Collapsible.Panel>
    </Collapsible.Root>
  )
}

const hasContent = (value: unknown) =>
  value !== undefined && value !== null && formatJson(value) !== '{}'

export const TaskData = ({ task }: { task: TaskExecution }) => (
  <div className="mt-4 empty:hidden">
    {hasContent(task.input) && <JsonBlock label="Input" value={task.input} />}
    {hasContent(task.output) && <JsonBlock label="Output" value={task.output} />}
  </div>
)
