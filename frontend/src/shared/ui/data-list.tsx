import type { ReactNode } from 'react'
import { cn } from '@/shared/lib/cn'

export interface Column<T> {
  header: string
  cell: (row: T) => ReactNode
  className?: string
}

interface DataListProps<T> {
  label: string
  rows: T[]
  rowKey: (row: T) => string
  columns: Column<T>[]
}

export function DataList<T>({ label, rows, rowKey, columns }: DataListProps<T>) {
  return (
    <table aria-label={label} className="w-full rounded-2xl bg-surface max-md:block">
      <thead className="max-md:sr-only">
        <tr>
          {columns.map((column) => (
            <th
              key={column.header}
              scope="col"
              className={cn('px-5 py-3.5 text-left font-normal text-fog', column.className)}
            >
              {column.header}
            </th>
          ))}
        </tr>
      </thead>
      <tbody className="max-md:block">
        {rows.map((row) => (
          <tr
            key={rowKey(row)}
            className="border-t border-smoke max-md:grid max-md:gap-2 max-md:p-4 max-md:first:border-0"
          >
            {columns.map((column) => (
              <td
                key={column.header}
                className={cn('px-5 py-4 align-middle max-md:p-0', column.className)}
              >
                {column.cell(row)}
              </td>
            ))}
          </tr>
        ))}
      </tbody>
    </table>
  )
}
