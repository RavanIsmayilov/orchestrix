import { createFileRoute, Link, redirect, useNavigate } from '@tanstack/react-router'
import { AuthLayout } from '@/features/auth/auth-layout'
import { RegisterForm } from '@/features/auth/register-form'
import { readSession } from '@/shared/api/session'

export const Route = createFileRoute('/register')({
  beforeLoad: () => {
    if (readSession()) throw redirect({ to: '/executions' })
  },
  component: RegisterPage,
})

function RegisterPage() {
  const navigate = useNavigate()
  return (
    <AuthLayout
      title="Create an account"
      footer={
        <>
          Already have an account?{' '}
          <Link to="/sign-in" className="text-white underline underline-offset-4">
            Sign in
          </Link>
        </>
      }
    >
      <RegisterForm onSignedIn={() => navigate({ to: '/executions' })} />
    </AuthLayout>
  )
}
