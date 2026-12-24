import { useDroppable } from '@dnd-kit/core'
import { SortableContext, verticalListSortingStrategy } from '@dnd-kit/sortable'
import type { Column } from '../api/types'
import { InlineForm } from '../InlineForm'
import { CardTile } from './CardTile'

interface Props {
  column: Column
  canEdit: boolean
  canMove: boolean
  onAddCard: (title: string) => Promise<unknown>
}

export function BoardColumn({ column, canEdit, canMove, onAddCard }: Props) {
  // The column itself is a drop target too, so cards can be dropped into an empty one.
  const { setNodeRef } = useDroppable({ id: column.id })

  return (
    <section
      ref={setNodeRef}
      aria-label={column.name}
      className="flex max-h-full w-72 shrink-0 flex-col gap-3 rounded-xl bg-slate-200 p-3"
    >
      <h2 className="flex justify-between text-sm font-semibold">
        <span className="wrap-anywhere">{column.name}</span>
        <span className="font-normal text-slate-600">{column.cards.length}</span>
      </h2>
      <SortableContext items={column.cards.map((card) => card.id)} strategy={verticalListSortingStrategy}>
        <ul className="min-h-12 space-y-2 overflow-y-auto">
          {column.cards.map((card) => (
            <CardTile key={card.id} card={card} canMove={canMove} />
          ))}
        </ul>
      </SortableContext>
      {canEdit && <InlineForm label="New card" button="Add" maxLength={200} onSubmit={onAddCard} />}
    </section>
  )
}
