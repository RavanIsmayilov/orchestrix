import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation } from '@tanstack/react-query'
import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { z } from '@/shared/lib/zod'
import { Button } from '@/shared/ui/button'
import { TextField } from '@/shared/ui/field'
import { FormError } from '@/shared/ui/form-error'
import { createTeam, signIn } from './api'

const schema = z.object({
  email: z.email('Enter your email address'),
  password: z.string().min(1, 'Enter your password'),
  teamName: z.string(),
})

type Values = z.infer<typeof schema>

export function SignInForm({ onSignedIn }: { onSignedIn: () => void }) {
  const [needsTeam, setNeedsTeam] = useState(false)
  const { register, handleSubmit, formState, setError } = useForm<Values>({
    resolver: zodResolver(schema),
    defaultValues: { email: '', password: '', teamName: '' },
  })

  const submit = useMutation({
    mutationFn: async ({ teamName, ...credentials }: Values) => {
      if (!needsTeam) return signIn(credentials)
      await createTeam(credentials, teamName.trim())
      return 'signed-in' as const
    },
    onSuccess: (result) => (result === 'signed-in' ? onSignedIn() : setNeedsTeam(true)),
  })

  const onSubmit = handleSubmit((values) => {
    if (needsTeam && !values.teamName.trim()) {
      setError('teamName', { message: 'Enter a name for your team' })
      return
    }
    submit.mutate(values)
  })

  return (
    <form onSubmit={onSubmit} noValidate className="grid gap-3">
      <TextField
        label="Email"
        type="email"
        autoComplete="email"
        error={formState.errors.email?.message}
        {...register('email')}
      />
      <TextField
        label="Password"
        type="password"
        autoComplete="current-password"
        error={formState.errors.password?.message}
        {...register('password')}
      />
      {needsTeam && (
        <TextField
          label="Team name"
          hint="Your account has no team yet, so create one to continue."
          autoFocus
          error={formState.errors.teamName?.message}
          {...register('teamName')}
        />
      )}
      <FormError error={submit.error} />
      <Button type="submit" variant="primary" busy={submit.isPending}>
        {needsTeam ? 'Create team' : 'Sign in'}
      </Button>
    </form>
  )
}
