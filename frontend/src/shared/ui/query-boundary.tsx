import type { UseQueryResult } from '@tanstack/react-query'
import type { ReactNode } from 'react'
import { Button } from './button'

interface QueryBoundaryProps<T> {
  query: UseQueryResult<T, Error>
  children: (data: T) => ReactNode
}

export function QueryBoundary<T>({ query, children }: QueryBoundaryProps<T>) {
  if (query.data !== undefined) return children(query.data)
  if (query.isError) {
    return (
      <div role="alert" className="grid justify-items-start gap-3 p-6">
        <p className="text-flare-soft">{query.error.message}</p>
        <Button onClick={() => query.refetch()}>Try again</Button>
      </div>
    )
  }
  return (
    <div role="status" className="animate-pulse-soft p-6 text-fog">
      Loading
    </div>
  )
}
