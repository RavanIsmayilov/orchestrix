import {
  Bell,
  Box,
  Braces,
  ClipboardCheck,
  CreditCard,
  Database,
  FileText,
  type LucideIcon,
  Mail,
  Package,
  Truck,
  Undo2,
} from 'lucide-react'

const ICONS: [RegExp, LucideIcon][] = [
  [/undo|cancel|refund|release|rollback/, Undo2],
  [/valid|check|verify|review|test/, ClipboardCheck],
  [/pay|charge|card|billing/, CreditCard],
  [/ship|courier|deliver|dispatch/, Truck],
  [/pack|box/, Package],
  [/stock|reserve|inventory/, Box],
  [/invoice|report|document|render|receipt/, FileText],
  [/mail/, Mail],
  [/notify|alert|message/, Bell],
  [/load|extract|sync|import|export|backup|database|fetch/, Database],
]

export function TaskIcon({ taskKey }: { taskKey: string }) {
  const Icon = ICONS.find(([pattern]) => pattern.test(taskKey))?.[1] ?? Braces
  return <Icon aria-hidden className="size-[22px]" strokeWidth={1.6} />
}
