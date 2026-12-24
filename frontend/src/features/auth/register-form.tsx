import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation } from '@tanstack/react-query'
import { useForm } from 'react-hook-form'
import { z } from '@/shared/lib/zod'
import { Button } from '@/shared/ui/button'
import { TextField } from '@/shared/ui/field'
import { FormError } from '@/shared/ui/form-error'
import { createTeam, register as registerUser } from './api'

const MIN_PASSWORD_LENGTH = 10

const schema = z.object({
  fullName: z.string().trim().min(1, 'Enter your name'),
  email: z.email('Enter your email address'),
  password: z.string().min(MIN_PASSWORD_LENGTH, `Use at least ${MIN_PASSWORD_LENGTH} characters`),
  teamName: z.string().trim().min(1, 'Enter a name for your team'),
})

type Values = z.infer<typeof schema>

export function RegisterForm({ onSignedIn }: { onSignedIn: () => void }) {
  const { register, handleSubmit, formState } = useForm<Values>({
    resolver: zodResolver(schema),
    defaultValues: { fullName: '', email: '', password: '', teamName: '' },
  })
  const { errors } = formState

  const submit = useMutation({
    mutationFn: async ({ fullName, teamName, ...credentials }: Values) => {
      await registerUser({ fullName, ...credentials })
      await createTeam(credentials, teamName)
    },
    onSuccess: onSignedIn,
  })

  return (
    <form
      onSubmit={handleSubmit((values) => submit.mutate(values))}
      noValidate
      className="grid gap-3"
    >
      <TextField
        label="Your name"
        autoComplete="name"
        error={errors.fullName?.message}
        {...register('fullName')}
      />
      <TextField
        label="Email"
        type="email"
        autoComplete="email"
        error={errors.email?.message}
        {...register('email')}
      />
      <TextField
        label="Password"
        type="password"
        autoComplete="new-password"
        hint={`At least ${MIN_PASSWORD_LENGTH} characters`}
        error={errors.password?.message}
        {...register('password')}
      />
      <TextField
        label="Team name"
        autoComplete="organization"
        error={errors.teamName?.message}
        {...register('teamName')}
      />
      <FormError error={submit.error} />
      <Button type="submit" variant="primary" busy={submit.isPending}>
        Create account
      </Button>
    </form>
  )
}
