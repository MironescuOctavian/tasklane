import { useSortable } from '@dnd-kit/sortable'
import { CSS } from '@dnd-kit/utilities'
import type { Card } from '../api/types'

const LOOK = 'rounded-lg border border-slate-200 bg-white p-3 text-sm shadow-sm'

export function CardTile({ card, canMove }: { card: Card; canMove: boolean }) {
  const { attributes, listeners, setNodeRef, transform, transition, isDragging } = useSortable({
    id: card.id,
    disabled: !canMove,
  })

  return (
    <li
      ref={setNodeRef}
      style={{ transform: CSS.Translate.toString(transform), transition }}
      className={`${LOOK} ${canMove ? 'cursor-grab' : ''} ${isDragging ? 'opacity-40' : ''} focus-visible:outline-2 focus-visible:outline-indigo-600`}
      {...(canMove ? { ...attributes, ...listeners } : {})}
    >
      <CardContent card={card} />
    </li>
  )
}

/** The copy that follows the pointer while dragging. */
export function CardPreview({ card }: { card: Card }) {
  return (
    <div className={`${LOOK} rotate-2 cursor-grabbing shadow-lg`}>
      <CardContent card={card} />
    </div>
  )
}

function CardContent({ card }: { card: Card }) {
  return (
    <>
      <p className="font-medium wrap-anywhere">{card.title}</p>
      {card.description && <p className="mt-1 line-clamp-3 wrap-anywhere text-slate-600">{card.description}</p>}
    </>
  )
}
