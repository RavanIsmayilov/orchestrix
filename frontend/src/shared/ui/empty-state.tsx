import type { ReactNode } from 'react'

interface EmptyStateProps {
  title: string
  children: ReactNode
  action?: ReactNode
}

export const EmptyState = ({ title, children, action }: EmptyStateProps) => (
  <section className="grid justify-items-center gap-2 rounded-2xl border border-dashed border-smoke px-6 py-14 text-center">
    <h2 className="text-lg font-medium text-white">{title}</h2>
    <p className="max-w-md text-fog">{children}</p>
    {action && <div className="mt-4">{action}</div>}
  </section>
)
