import type { Board, Card } from '../api/types'

export interface CardPlace {
  card: Card
  columnId: string
  /** Position in the column, 0 = top. */
  index: number
}

export function findCard(board: Board, cardId: string): CardPlace | undefined {
  for (const column of board.columns) {
    const index = column.cards.findIndex((card) => card.id === cardId)
    const card = column.cards[index]
    if (card) return { card, columnId: column.id, index }
  }
}

/**
 * Returns a copy of the board with the card moved. Like the backend, `index` is counted among the
 * other cards of the target column, and an index past the end means "last".
 */
export function moveCard(board: Board, cardId: string, toColumnId: string, index: number): Board {
  const from = findCard(board, cardId)
  if (!from || !board.columns.some((column) => column.id === toColumnId)) return board

  return {
    ...board,
    columns: board.columns.map((column) => {
      if (column.id !== from.columnId && column.id !== toColumnId) return column
      const cards = column.cards.filter((card) => card.id !== cardId)
      if (column.id === toColumnId) cards.splice(index, 0, { ...from.card, columnId: toColumnId })
      return { ...column, cards }
    }),
  }
}
