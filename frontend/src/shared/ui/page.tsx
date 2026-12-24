import type { ReactNode } from 'react'

interface PageHeaderProps {
  title: string
  description?: ReactNode
  actions?: ReactNode
}

export const PageHeader = ({ title, description, actions }: PageHeaderProps) => (
  <header className="flex flex-wrap items-start justify-between gap-4">
    <div className="min-w-0">
      <h1 className="text-[32px] leading-tight font-light tracking-tight text-white">{title}</h1>
      {description && <p className="mt-1 text-fog">{description}</p>}
    </div>
    {actions && <div className="flex flex-wrap gap-2">{actions}</div>}
  </header>
)

export const Page = ({ children }: { children: ReactNode }) => (
  <div className="flex-1 overflow-y-auto">
    <div className="mx-auto grid max-w-6xl gap-7 px-4 py-7 sm:px-8">{children}</div>
  </div>
)
