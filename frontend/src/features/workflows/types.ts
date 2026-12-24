import type { GraphDefinition } from '@/features/graph/types'

export type WorkflowStatus = 'DRAFT' | 'PUBLISHED' | 'ARCHIVED'

export interface Workflow {
  id: string
  name: string
  key: string
  description?: string
  status: WorkflowStatus
  currentVersion?: number
  concurrencyLimit?: number
  defaultTimeoutSeconds: number
  draftGraph?: GraphDefinition
  draftInputSchema?: Record<string, unknown>
  createdAt: string
  updatedAt: string
}

export interface WorkflowDraft {
  graph: GraphDefinition
  inputSchema?: Record<string, unknown>
}

export interface NewWorkflow {
  name: string
  key: string
  description: string
}
