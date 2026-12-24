import { Select as BaseSelect } from '@base-ui/react/select'
import { Check, ChevronDown } from 'lucide-react'
import { cn } from '@/shared/lib/cn'

export interface SelectOption<T extends string> {
  value: T
  label: string
}

interface SelectProps<T extends string> {
  label: string
  hideLabel?: boolean
  options: SelectOption<T>[]
  value: T
  onChange: (value: T) => void
  className?: string
}

export function Select<T extends string>({
  label,
  hideLabel = false,
  options,
  value,
  onChange,
  className,
}: SelectProps<T>) {
  return (
    <div className={cn('grid gap-1.5', className)}>
      <BaseSelect.Root
        items={options}
        value={value}
        onValueChange={(next) => next !== null && onChange(next as T)}
      >
        <BaseSelect.Label className={cn('font-medium text-white', hideLabel && 'sr-only')}>
          {label}
        </BaseSelect.Label>
        <BaseSelect.Trigger className="flex h-10 w-full items-center justify-between gap-3 rounded-lg border border-smoke bg-void px-3 text-white transition hover:border-fog/60">
          <BaseSelect.Value className="truncate" />
          <BaseSelect.Icon>
            <ChevronDown className="size-4 text-fog" />
          </BaseSelect.Icon>
        </BaseSelect.Trigger>
        <BaseSelect.Portal>
          <BaseSelect.Positioner sideOffset={6} alignItemWithTrigger={false} className="z-50">
            <BaseSelect.Popup className="min-w-(--anchor-width) origin-(--transform-origin) rounded-xl border border-smoke bg-surface p-1 shadow-popup transition data-ending-style:scale-98 data-ending-style:opacity-0 data-starting-style:scale-98 data-starting-style:opacity-0">
              <BaseSelect.List className="max-h-72 overflow-y-auto">
                {options.map((option) => (
                  <BaseSelect.Item
                    key={option.value}
                    value={option.value}
                    className="flex cursor-pointer items-center justify-between gap-4 rounded-lg px-3 py-2 outline-none select-none data-highlighted:bg-shell data-highlighted:text-white"
                  >
                    <BaseSelect.ItemText>{option.label}</BaseSelect.ItemText>
                    <BaseSelect.ItemIndicator>
                      <Check className="size-4 text-ember" />
                    </BaseSelect.ItemIndicator>
                  </BaseSelect.Item>
                ))}
              </BaseSelect.List>
            </BaseSelect.Popup>
          </BaseSelect.Positioner>
        </BaseSelect.Portal>
      </BaseSelect.Root>
    </div>
  )
}
