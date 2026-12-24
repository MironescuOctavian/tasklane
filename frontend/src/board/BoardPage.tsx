import {
  closestCorners,
  DndContext,
  type DragEndEvent,
  type DragOverEvent,
  DragOverlay,
  KeyboardSensor,
  MouseSensor,
  TouchSensor,
  useSensor,
  useSensors,
} from '@dnd-kit/core'
import { sortableKeyboardCoordinates } from '@dnd-kit/sortable'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { Link, useParams } from 'react-router'
import { api, ApiError } from '../api/client'
import type { Board } from '../api/types'
import { BoardColumn } from './BoardColumn'
import { CardPreview } from './CardTile'
import { type CardPlace, findCard, moveCard } from './moveCard'
import { useLiveBoard } from './useLiveBoard'

export function BoardPage({ token }: { token: string }) {
  const { boardId = '' } = useParams()
  const board = useQuery({ queryKey: ['board', boardId], queryFn: () => api.board(boardId) })

  if (board.data) return <BoardView key={boardId} board={board.data} token={token} />
  if (board.error) {
    return (
      <div className="space-y-2 p-6">
        <p role="alert">{board.error.message}</p>
        <Link to="/" className="text-indigo-700 underline">
          Back to your workspaces
        </Link>
      </div>
    )
  }
  return <p className="p-6">Loading…</p>
}

function BoardView({ board, token }: { board: Board; token: string }) {
  const queryClient = useQueryClient()
  const queryKey = ['board', board.id]
  const connected = useLiveBoard(board.id, token)
  const workspace = useQuery({
    queryKey: ['workspace', board.workspaceId],
    queryFn: () => api.workspace(board.workspaceId),
  })
  const canEdit = workspace.data !== undefined && workspace.data.myRole !== 'VIEWER'

  // While a card is dragged we show our own copy of the board, so a live update can't make cards
  // jump under the pointer.
  const [drag, setDrag] = useState<{ start: CardPlace; preview: Board } | null>(null)
  const shown = drag?.preview ?? board

  const move = useMutation({
    mutationFn: ({ card, columnId, index }: CardPlace) => api.moveCard(card.id, columnId, index, card.version),
    // Show the result right away instead of waiting for the server.
    onMutate: async ({ card, columnId, index }) => {
      await queryClient.cancelQueries({ queryKey })
      queryClient.setQueryData<Board>(queryKey, (old) => old && moveCard(old, card.id, columnId, index))
    },
    // Then load the truth: this also puts the card back if the server said no.
    onSettled: () => queryClient.invalidateQueries({ queryKey }),
  })

  const sensors = useSensors(
    useSensor(MouseSensor, { activationConstraint: { distance: 5 } }),
    // On phones, press and hold to drag, so a normal swipe still scrolls.
    useSensor(TouchSensor, { activationConstraint: { delay: 200, tolerance: 5 } }),
    useSensor(KeyboardSensor, { coordinateGetter: sortableKeyboardCoordinates }),
  )

  /** Where the dragged card would land if dropped now. `over` is either a card or a column. */
  function target(preview: Board, overId: string) {
    const overCard = findCard(preview, overId)
    if (overCard) return { columnId: overCard.columnId, index: overCard.index }
    const column = preview.columns.find((c) => c.id === overId)
    return column && { columnId: column.id, index: column.cards.length }
  }

  function onDragOver({ active, over }: DragOverEvent) {
    if (!drag || !over) return
    const cardId = String(active.id)
    const to = target(drag.preview, String(over.id))
    // Inside one column dnd-kit animates the order itself; we only step in when the column changes.
    if (to && to.columnId !== findCard(drag.preview, cardId)?.columnId) {
      setDrag({ ...drag, preview: moveCard(drag.preview, cardId, to.columnId, to.index) })
    }
  }

  function onDragEnd({ active, over }: DragEndEvent) {
    setDrag(null)
    if (!drag || !over) return
    const cardId = String(active.id)
    const to = target(drag.preview, String(over.id))
    if (!to) return
    const end = findCard(moveCard(drag.preview, cardId, to.columnId, to.index), cardId)
    if (!end || (end.columnId === drag.start.columnId && end.index === drag.start.index)) return
    move.mutate({ ...end, card: drag.start.card })
  }

  return (
    <div className="flex h-full flex-col">
      <div className="flex flex-wrap items-center gap-3 px-4 pt-4">
        <h1 className="text-xl font-bold wrap-anywhere">{board.name}</h1>
        <span
          role="status"
          className={`rounded-full px-2 py-0.5 text-xs font-medium ${connected ? 'bg-green-100 text-green-800' : 'bg-amber-100 text-amber-900'}`}
        >
          {connected ? 'Live' : 'Connecting…'}
        </span>
        {workspace.data?.myRole === 'VIEWER' && <span className="text-sm text-slate-600">View only</span>}
        {move.error && (
          <p role="alert" className="text-sm text-red-700">
            {move.error instanceof ApiError && move.error.status === 409
              ? 'Someone else just changed this card, so your move was undone. You now see the latest board.'
              : move.error.message}
          </p>
        )}
      </div>
      <DndContext
        sensors={sensors}
        collisionDetection={closestCorners}
        onDragStart={({ active }) => {
          const start = findCard(board, String(active.id))
          if (start) setDrag({ start, preview: board })
        }}
        onDragOver={onDragOver}
        onDragEnd={onDragEnd}
        onDragCancel={() => setDrag(null)}
      >
        <div className="flex min-h-0 flex-1 items-start gap-4 overflow-x-auto p-4">
          {shown.columns.map((column) => (
            <BoardColumn
              key={column.id}
              column={column}
              canEdit={canEdit}
              // Wait for the last move to finish: the next one needs the card's new version.
              canMove={canEdit && !move.isPending}
              onAddCard={async (title) => {
                await api.createCard(board.id, column.id, title)
                await queryClient.invalidateQueries({ queryKey })
              }}
            />
          ))}
        </div>
        <DragOverlay>{drag && <CardPreview card={drag.start.card} />}</DragOverlay>
      </DndContext>
    </div>
  )
}
