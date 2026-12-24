import { useMutation } from '@tanstack/react-query'
import { useState } from 'react'

interface Props {
  label: string
  button: string
  maxLength: number
  onSubmit: (text: string) => Promise<unknown>
}

/** One text field and a button. Clears itself once the text has been saved. */
export function InlineForm({ label, button, maxLength, onSubmit }: Props) {
  const [text, setText] = useState('')
  const save = useMutation({ mutationFn: onSubmit, onSuccess: () => setText('') })

  return (
    <form
      onSubmit={(event) => {
        event.preventDefault()
        if (text.trim() && !save.isPending) save.mutate(text.trim())
      }}
    >
      <div className="flex gap-2">
        <input
          className="input"
          aria-label={label}
          placeholder={label}
          maxLength={maxLength}
          value={text}
          onChange={(event) => setText(event.target.value)}
        />
        <button className="btn shrink-0" disabled={save.isPending || !text.trim()}>
          {button}
        </button>
      </div>
      {save.error && (
        <p role="alert" className="mt-1 text-sm text-red-700">
          {save.error.message}
        </p>
      )}
    </form>
  )
}
