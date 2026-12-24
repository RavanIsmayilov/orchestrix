import { cn } from '@/shared/lib/cn'

export type Tone = 'success' | 'active' | 'waiting' | 'danger' | 'idle'

const DOTS: Record<Tone, string> = {
  success: 'bg-mint',
  active: 'bg-signal-soft animate-pulse-soft',
  waiting: 'bg-ember',
  danger: 'bg-flare',
  idle: 'bg-fog',
}

export const TONE_TEXT: Record<Tone, string> = {
  success: 'text-mint',
  active: 'text-signal-soft',
  waiting: 'text-ember-soft',
  danger: 'text-flare-soft',
  idle: 'text-fog',
}

export const StatusDot = ({ tone, className }: { tone: Tone; className?: string }) => (
  <span aria-hidden className={cn('size-2.5 shrink-0 rounded-full', DOTS[tone], className)} />
)

export const StatusLabel = ({ tone, children }: { tone: Tone; children: string }) => (
  <span className={cn('inline-flex items-center gap-2 whitespace-nowrap', TONE_TEXT[tone])}>
    <StatusDot tone={tone} />
    {children}
  </span>
)
