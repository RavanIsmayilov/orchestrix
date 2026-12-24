import type { ReactNode } from 'react'
import { Logo } from '@/shared/ui/logo'
import { AuthPreview } from './auth-preview'

interface AuthLayoutProps {
  title: string
  children: ReactNode
  footer: ReactNode
}

export const AuthLayout = ({ title, children, footer }: AuthLayoutProps) => (
  <main className="grid min-h-dvh lg:grid-cols-[minmax(420px,1fr)_1.4fr]">
    <div className="flex flex-col px-6 py-8 sm:px-12">
      <Logo />
      <div className="m-auto w-full max-w-sm py-10">
        <h1 className="text-[34px] leading-tight font-light tracking-tight text-white">{title}</h1>
        <div className="mt-7">{children}</div>
        <p className="mt-6 text-fog">{footer}</p>
      </div>
    </div>
    <AuthPreview />
  </main>
)
