import { useQueryClient } from '@tanstack/react-query'
import { useEffect } from 'react'
import { Link, Navigate, Route, Routes } from 'react-router'
import { LoginPage } from './auth/LoginPage'
import { setSession, useSession } from './auth/session'
import { BoardPage } from './board/BoardPage'
import { HomePage } from './home/HomePage'

export function App() {
  const session = useSession()
  const queryClient = useQueryClient()
  const userId = session?.user.id

  // Forget loaded data after logging out, so the next user never sees it.
  useEffect(() => {
    if (!userId) queryClient.clear()
  }, [userId, queryClient])

  if (!session) return <LoginPage />

  return (
    <div className="flex h-dvh flex-col">
      <header className="flex items-center justify-between bg-white px-4 py-2 shadow-sm">
        <Link to="/" className="text-lg font-bold text-indigo-700">
          Tasklane
        </Link>
        <div className="flex items-center gap-2 text-sm text-slate-600">
          <span>{session.user.displayName}</span>
          <button className="btn-quiet" onClick={() => setSession(null)}>
            Log out
          </button>
        </div>
      </header>
      <main className="min-h-0 flex-1 overflow-auto" key={userId}>
        <Routes>
          <Route path="/" element={<HomePage />} />
          <Route path="/boards/:boardId" element={<BoardPage token={session.token} />} />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </main>
    </div>
  )
}
