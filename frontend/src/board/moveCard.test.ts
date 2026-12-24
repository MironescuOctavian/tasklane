import { describe, expect, it } from 'vitest'
import type { Board } from '../api/types'
import { findCard, moveCard } from './moveCard'

const card = (id: string, columnId: string) => ({ id, columnId, title: id, description: null, version: 0 })

const board: Board = {
  id: 'board',
  workspaceId: 'workspace',
  name: 'Sprint 1',
  columns: [
    { id: 'todo', name: 'To do', cards: [card('a', 'todo'), card('b', 'todo'), card('c', 'todo')] },
    { id: 'doing', name: 'In progress', cards: [card('d', 'doing')] },
    { id: 'done', name: 'Done', cards: [] },
  ],
}

const titles = (b: Board) => b.columns.map((column) => column.cards.map((c) => c.title).join(''))

describe('moveCard', () => {
  it('reorders within a column, counting the index without the moved card', () => {
    expect(titles(moveCard(board, 'a', 'todo', 2))).toEqual(['bca', 'd', ''])
    expect(titles(moveCard(board, 'a', 'todo', 1))).toEqual(['bac', 'd', ''])
    expect(titles(moveCard(board, 'c', 'todo', 0))).toEqual(['cab', 'd', ''])
  })

  it('moves to another column, including an empty one', () => {
    expect(titles(moveCard(board, 'b', 'doing', 0))).toEqual(['ac', 'bd', ''])
    const moved = moveCard(board, 'b', 'done', 0)
    expect(titles(moved)).toEqual(['ac', 'd', 'b'])
    expect(findCard(moved, 'b')).toMatchObject({ columnId: 'done', index: 0, card: { columnId: 'done' } })
  })

  it('treats an index past the end as "last"', () => {
    expect(titles(moveCard(board, 'a', 'doing', 99))).toEqual(['bc', 'da', ''])
  })

  it('leaves the original board alone and ignores unknown cards and columns', () => {
    moveCard(board, 'a', 'done', 0)
    expect(titles(board)).toEqual(['abc', 'd', ''])
    expect(moveCard(board, 'missing', 'done', 0)).toBe(board)
    expect(moveCard(board, 'a', 'missing', 0)).toBe(board)
  })
})
