import { useState } from 'react'
import { StartExecutionDialog } from '@/features/executions/start-execution-dialog'
import { parseGraph } from '@/features/graph/schema'
import type { GraphDefinition } from '@/features/graph/types'
import { WorkflowGraph } from '@/features/graph/workflow-graph'
import { useHasRole } from '@/shared/api/session'
import { formatJson } from '@/shared/lib/json'
import { Button } from '@/shared/ui/button'
import { CodeField } from '@/shared/ui/field'
import { FormError } from '@/shared/ui/form-error'
import { PageHeader } from '@/shared/ui/page'
import { useWorkflowEditor } from './api'
import type { Workflow } from './types'
import { versionText } from './workflow-card'

const EMPTY_GRAPH: GraphDefinition = { tasks: [] }

export function WorkflowEditor({ workflow }: { workflow: Workflow }) {
  const savedText = formatJson(workflow.draftGraph ?? EMPTY_GRAPH)
  const [text, setText] = useState(savedText)
  const [lastValid, setLastValid] = useState(workflow.draftGraph ?? EMPTY_GRAPH)
  const [starting, setStarting] = useState(false)
  const { save, publish } = useWorkflowEditor(workflow)
  const mayEdit = useHasRole('OWNER', 'ADMIN', 'DEVELOPER')
  const mayStart = useHasRole('OWNER', 'ADMIN', 'DEVELOPER', 'OPERATOR')
  const { graph, error } = parseGraph(text)
  const busy = save.isPending || publish.isPending

  const edit = (next: string) => {
    setText(next)
    const parsed = parseGraph(next)
    if (parsed.graph) setLastValid(parsed.graph)
    save.reset()
    publish.reset()
  }

  return (
    <div className="flex min-w-0 flex-1 flex-col max-lg:overflow-y-auto">
      <div className="px-4 pt-6 pb-5 sm:px-7">
        <PageHeader
          title={workflow.name}
          description={[versionText(workflow), workflow.description].filter(Boolean).join('. ')}
          actions={
            <>
              {mayEdit && (
                <Button
                  disabled={!graph || text === savedText || busy}
                  busy={save.isPending}
                  onClick={() => graph && save.mutate(graph)}
                >
                  Save draft
                </Button>
              )}
              {mayEdit && (
                <Button
                  disabled={!graph || busy}
                  busy={publish.isPending}
                  onClick={() => graph && publish.mutate(graph)}
                >
                  Publish
                </Button>
              )}
              {mayStart && (
                <Button
                  variant="primary"
                  disabled={!workflow.currentVersion}
                  onClick={() => setStarting(true)}
                >
                  Start execution
                </Button>
              )}
            </>
          }
        />
      </div>
      <div className="grid min-h-0 flex-1 border-t border-smoke max-lg:shrink-0 lg:grid-cols-[1fr_minmax(360px,440px)]">
        <div className="h-[340px] min-w-0 lg:h-auto">
          <WorkflowGraph graph={lastValid} />
        </div>
        <div className="flex min-h-0 flex-col gap-3 border-smoke bg-surface p-5 max-lg:border-t lg:border-l">
          <FormError error={save.error ?? publish.error} />
          <CodeField
            label="Definition"
            hint="The drawing follows your changes"
            error={error}
            readOnly={!mayEdit}
            value={text}
            onChange={(event) => edit(event.target.value)}
            fieldClassName="min-h-0 flex-1 grid-rows-[auto_1fr_auto]"
            className="min-h-80 resize-none"
          />
        </div>
      </div>
      <StartExecutionDialog
        workflowId={workflow.id}
        workflowName={workflow.name}
        open={starting}
        onOpenChange={setStarting}
      />
    </div>
  )
}
