import { useQuery, useQueryClient } from '@tanstack/react-query'
import { Link } from 'react-router'
import { api } from '../api/client'
import type { Workspace } from '../api/types'
import { InlineForm } from '../InlineForm'

export function HomePage() {
  const queryClient = useQueryClient()
  const workspaces = useQuery({ queryKey: ['workspaces'], queryFn: api.workspaces })

  return (
    <div className="mx-auto max-w-3xl space-y-6 p-4 sm:p-6">
      <h1 className="text-2xl font-bold">Your workspaces</h1>
      {workspaces.isPending && <p>Loading…</p>}
      {workspaces.error && <p role="alert">{workspaces.error.message}</p>}
      {workspaces.data?.length === 0 && <p>You have no workspaces yet. Create one to get started.</p>}
      {workspaces.data?.map((workspace) => (
        <WorkspaceSection key={workspace.id} workspace={workspace} />
      ))}
      <div className="max-w-sm">
        <InlineForm
          label="New workspace name"
          button="Create"
          maxLength={100}
          onSubmit={async (name) => {
            await api.createWorkspace(name)
            await queryClient.invalidateQueries({ queryKey: ['workspaces'] })
          }}
        />
      </div>
    </div>
  )
}

function WorkspaceSection({ workspace }: { workspace: Workspace }) {
  const queryClient = useQueryClient()
  const queryKey = ['boards', workspace.id]
  const boards = useQuery({ queryKey, queryFn: () => api.boards(workspace.id) })
  const canCreate = workspace.myRole === 'OWNER' || workspace.myRole === 'ADMIN'

  return (
    <section className="space-y-3 rounded-xl bg-white p-4 shadow-sm">
      <h2 className="font-semibold">
        {workspace.name}{' '}
        <span className="text-xs font-normal text-slate-500">{workspace.myRole.toLowerCase()}</span>
      </h2>
      {boards.error && <p role="alert">{boards.error.message}</p>}
      {boards.data?.length === 0 && <p className="text-sm text-slate-600">No boards yet.</p>}
      <ul className="grid gap-3 sm:grid-cols-3">
        {boards.data?.map((board) => (
          <li key={board.id}>
            <Link
              to={`/boards/${board.id}`}
              className="block rounded-lg bg-indigo-50 p-4 font-medium wrap-anywhere text-indigo-900 hover:bg-indigo-100"
            >
              {board.name}
            </Link>
          </li>
        ))}
      </ul>
      {canCreate && (
        <div className="max-w-sm">
          <InlineForm
            label="New board name"
            button="Add board"
            maxLength={100}
            onSubmit={async (name) => {
              await api.createBoard(workspace.id, name)
              await queryClient.invalidateQueries({ queryKey })
            }}
          />
        </div>
      )}
    </section>
  )
}
