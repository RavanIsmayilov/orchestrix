import { Button as BaseButton } from '@base-ui/react/button'
import type { ComponentProps } from 'react'
import { cn } from '@/shared/lib/cn'

const VARIANTS = {
  primary: 'bg-ember text-white hover:brightness-110',
  secondary: 'border border-smoke bg-shell text-white hover:border-fog',
  quiet: 'text-ash hover:bg-shell hover:text-white',
}

interface ButtonProps extends ComponentProps<typeof BaseButton> {
  variant?: keyof typeof VARIANTS
  busy?: boolean
}

export const buttonClass = (variant: keyof typeof VARIANTS, className?: string) =>
  cn(
    'inline-flex h-10 shrink-0 items-center justify-center gap-2 rounded-lg px-4 font-medium whitespace-nowrap transition',
    'disabled:cursor-not-allowed disabled:opacity-50',
    VARIANTS[variant],
    className,
  )

export function Button({
  variant = 'secondary',
  busy = false,
  disabled,
  className,
  ...props
}: ButtonProps) {
  return (
    <BaseButton
      disabled={disabled || busy}
      aria-busy={busy}
      className={buttonClass(variant, className as string)}
      {...props}
    />
  )
}
