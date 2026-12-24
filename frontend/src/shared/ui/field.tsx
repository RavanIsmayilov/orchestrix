import { type ComponentProps, type ReactNode, useId } from 'react'
import { cn } from '@/shared/lib/cn'

export const controlClass = cn(
  'w-full rounded-lg border border-smoke bg-void px-3 text-white transition placeholder:text-fog/70',
  'hover:border-fog/60 aria-invalid:border-flare',
)

interface FieldProps {
  label: string
  hint?: ReactNode
  error?: string
  className?: string
  children: (control: {
    id: string
    'aria-invalid': boolean
    'aria-describedby': string
  }) => ReactNode
}

export function Field({ label, hint, error, className, children }: FieldProps) {
  const id = useId()
  const noteId = `${id}-note`
  return (
    <div className={cn('grid gap-1.5', className)}>
      <label htmlFor={id} className="font-medium text-white">
        {label}
      </label>
      {children({ id, 'aria-invalid': Boolean(error), 'aria-describedby': noteId })}
      <p id={noteId} className={cn('text-sm', error ? 'text-flare-soft' : 'text-fog')}>
        {error ?? hint}
      </p>
    </div>
  )
}

interface TextFieldProps extends ComponentProps<'input'> {
  label: string
  hint?: ReactNode
  error?: string
}

export function TextField({ label, hint, error, className, ...input }: TextFieldProps) {
  return (
    <Field label={label} hint={hint} error={error}>
      {(control) => (
        <input {...control} {...input} className={cn(controlClass, 'h-10', className)} />
      )}
    </Field>
  )
}

interface CodeFieldProps extends ComponentProps<'textarea'> {
  label: string
  hint?: ReactNode
  error?: string
  fieldClassName?: string
}

export function CodeField({
  label,
  hint,
  error,
  className,
  fieldClassName,
  ...textarea
}: CodeFieldProps) {
  return (
    <Field label={label} hint={hint} error={error} className={fieldClassName}>
      {(control) => (
        <textarea
          {...control}
          {...textarea}
          spellCheck={false}
          className={cn(controlClass, 'resize-y py-2 font-mono text-[13px] leading-6', className)}
        />
      )}
    </Field>
  )
}
