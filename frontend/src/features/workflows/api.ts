import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import type { GraphDefinition } from '@/features/graph/types'
import { ApiError, request } from '@/shared/api/http'
import type { Page } from '@/shared/api/page'
import { useNotify } from '@/shared/ui/toaster'
import { starterGraph } from './template'
import type { NewWorkflow, Workflow, WorkflowDraft } from './types'

const workflowKeys = {
  all: ['workflows'] as const,
  detail: (id: string) => ['workflows', id] as const,
}

export const useWorkflows = () =>
  useQuery({
    queryKey: workflowKeys.all,
    queryFn: ({ signal }) => request<Page<Workflow>>('/workflows?size=100', { signal }),
  })

export const useWorkflow = (id: string) =>
  useQuery({
    queryKey: workflowKeys.detail(id),
    queryFn: ({ signal }) => request<Workflow>(`/workflows/${id}`, { signal }),
  })

export function useCreateWorkflow() {
  const client = useQueryClient()
  return useMutation({
    mutationFn: (workflow: NewWorkflow) =>
      request<Workflow>('/workflows', {
        method: 'POST',
        body: { ...workflow, graph: starterGraph },
      }),
    onSuccess: () => client.invalidateQueries({ queryKey: workflowKeys.all }),
  })
}

async function saveDraft({ id, name, ...workflow }: Workflow, draft: WorkflowDraft) {
  const check = await request<{ valid: boolean; error?: string }>(
    `/workflows/${id}/versions/validate`,
    { method: 'POST', body: draft.graph },
  )
  if (!check.valid) throw new ApiError(400, check.error ?? 'The definition is not valid.')
  return request<Workflow>(`/workflows/${id}/draft`, {
    method: 'PUT',
    body: {
      name,
      description: workflow.description,
      concurrencyLimit: workflow.concurrencyLimit,
      defaultTimeoutSeconds: workflow.defaultTimeoutSeconds,
      ...draft,
    },
  })
}

export function useWorkflowEditor(workflow: Workflow) {
  const client = useQueryClient()
  const notify = useNotify()
  const refresh = () => client.invalidateQueries({ queryKey: workflowKeys.all })

  const save = useMutation({
    mutationFn: (graph: GraphDefinition) =>
      saveDraft(workflow, { graph, inputSchema: workflow.draftInputSchema }),
    onSuccess: () => notify.success('Draft saved'),
    onSettled: refresh,
  })

  const publish = useMutation({
    mutationFn: async (graph: GraphDefinition) => {
      await saveDraft(workflow, { graph, inputSchema: workflow.draftInputSchema })
      return request<{ versionNumber: number }>(`/workflows/${workflow.id}/versions/publish`, {
        method: 'POST',
      })
    },
    onSuccess: ({ versionNumber }) => notify.success(`Version ${versionNumber} published`),
    onSettled: refresh,
  })

  return { save, publish }
}
