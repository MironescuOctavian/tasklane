import { useSyncExternalStore } from 'react'
import type { Session } from '../api/types'

// The logged-in user, kept in localStorage so a page refresh doesn't log you out.
// Trade-off: any script running on this page could read the token, so never render untrusted HTML.
const KEY = 'tasklane.session'
const listeners = new Set<() => void>()
let current = read()

function read(): Session | null {
  try {
    return JSON.parse(localStorage.getItem(KEY) ?? 'null')
  } catch {
    return null
  }
}

function changed(next: Session | null) {
  current = next
  listeners.forEach((listener) => listener())
}

// Logging in or out in one tab applies to the others too.
window.addEventListener('storage', (event) => {
  if (event.key === KEY || event.key === null) changed(read())
})

export const getSession = () => current

export function setSession(session: Session | null) {
  if (session) localStorage.setItem(KEY, JSON.stringify(session))
  else localStorage.removeItem(KEY)
  changed(session)
}

function subscribe(listener: () => void) {
  listeners.add(listener)
  return () => {
    listeners.delete(listener)
  }
}

export const useSession = () => useSyncExternalStore(subscribe, getSession)
