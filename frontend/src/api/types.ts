// The shapes the backend sends and accepts. They mirror the *Dtos.java records.

export type Role = 'OWNER' | 'ADMIN' | 'MEMBER' | 'VIEWER'

export interface User {
  id: string
  email: string
  displayName: string
}

export interface Session {
  token: string
  user: User
}

export interface Workspace {
  id: string
  name: string
  myRole: Role
}

export interface BoardSummary {
  id: string
  name: string
}

export interface Card {
  id: string
  columnId: string
  title: string
  description: string | null
  /** Sent back with every change, so the server can spot that someone else changed the card first. */
  version: number
}

export interface Column {
  id: string
  name: string
  cards: Card[]
}

export interface Board {
  id: string
  workspaceId: string
  name: string
  columns: Column[]
}
