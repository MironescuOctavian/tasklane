import { useMutation } from '@tanstack/react-query'
import { useState } from 'react'
import { api } from '../api/client'
import { setSession } from './session'

export function LoginPage() {
  const [isNew, setIsNew] = useState(false)
  const submit = useMutation({
    mutationFn: (form: FormData) => {
      const field = (name: string) => String(form.get(name) ?? '')
      return isNew
        ? api.register(field('email'), field('displayName'), field('password'))
        : api.login(field('email'), field('password'))
    },
    onSuccess: setSession,
  })

  return (
    <main className="grid min-h-dvh place-items-center p-4">
      <form
        className="w-full max-w-sm space-y-4 rounded-xl bg-white p-6 shadow"
        onSubmit={(event) => {
          event.preventDefault()
          submit.mutate(new FormData(event.currentTarget))
        }}
      >
        <div>
          <h1 className="text-2xl font-bold text-indigo-700">Tasklane</h1>
          <p className="text-sm text-slate-600">{isNew ? 'Create an account' : 'Log in to your boards'}</p>
        </div>
        <label className="block space-y-1 text-sm font-medium">
          <span>Email</span>
          <input className="input" name="email" type="email" autoComplete="email" required />
        </label>
        {isNew && (
          <label className="block space-y-1 text-sm font-medium">
            <span>Name</span>
            <input className="input" name="displayName" autoComplete="name" maxLength={100} required />
          </label>
        )}
        <label className="block space-y-1 text-sm font-medium">
          <span>Password</span>
          <input
            className="input"
            name="password"
            type="password"
            autoComplete={isNew ? 'new-password' : 'current-password'}
            minLength={isNew ? 8 : undefined}
            required
          />
        </label>
        {submit.error && (
          <p role="alert" className="text-sm text-red-700">
            {submit.error.message}
          </p>
        )}
        <button className="btn w-full" disabled={submit.isPending}>
          {isNew ? 'Create account' : 'Log in'}
        </button>
        <button
          type="button"
          className="btn-quiet w-full"
          onClick={() => {
            setIsNew(!isNew)
            submit.reset()
          }}
        >
          {isNew ? 'I already have an account' : 'Create an account'}
        </button>
      </form>
    </main>
  )
}
