import { Toast } from '@base-ui/react/toast'
import { CircleAlert, CircleCheck, X } from 'lucide-react'
import type { ReactNode } from 'react'

const VISIBLE_MS = 6_000

function ToastList() {
  const { toasts } = Toast.useToastManager()
  return toasts.map((toast) => (
    <Toast.Root
      key={toast.id}
      toast={toast}
      className="mt-3 flex items-start gap-3 rounded-xl border border-smoke bg-shell p-4 text-white shadow-popup transition duration-300 data-ending-style:translate-y-2 data-ending-style:opacity-0 data-starting-style:translate-y-4 data-starting-style:opacity-0"
    >
      {toast.type === 'error' ? (
        <CircleAlert className="mt-0.5 size-5 shrink-0 text-flare" />
      ) : (
        <CircleCheck className="mt-0.5 size-5 shrink-0 text-mint" />
      )}
      <Toast.Title className="flex-1 font-normal" />
      <Toast.Close aria-label="Dismiss" className="rounded p-0.5 text-fog hover:text-white">
        <X className="size-4" />
      </Toast.Close>
    </Toast.Root>
  ))
}

export function Toaster({ children }: { children: ReactNode }) {
  return (
    <Toast.Provider timeout={VISIBLE_MS}>
      {children}
      <Toast.Portal>
        <Toast.Viewport className="fixed right-4 bottom-4 z-50 w-[calc(100vw-2rem)] max-w-sm">
          <ToastList />
        </Toast.Viewport>
      </Toast.Portal>
    </Toast.Provider>
  )
}

export function useNotify() {
  const { add } = Toast.useToastManager()
  return {
    success: (title: string) => add({ title, type: 'success' }),
    error: (error: Error) => add({ title: error.message, type: 'error', priority: 'high' }),
  }
}
