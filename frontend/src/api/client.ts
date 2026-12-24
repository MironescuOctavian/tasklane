import { getSession, setSession } from '../auth/session'
import type { Board, BoardSummary, Card, Session, Workspace } from './types'

const API_URL: string = import.meta.env.VITE_API_URL ?? 'http://localhost:8080'
export const WS_URL = API_URL.replace(/^http/, 'ws') + '/ws'

export class ApiError extends Error {
  readonly status: number

  constructor(status: number, message: string) {
    super(message)
    this.status = status
  }
}

async function request<T>(method: string, path: string, body?: unknown): Promise<T> {
  const token = getSession()?.token
  const headers: Record<string, string> = {}
  if (token) headers.Authorization = `Bearer ${token}`
  if (body !== undefined) headers['Content-Type'] = 'application/json'

  let response: Response
  try {
    response = await fetch(API_URL + path, { method, headers, body: JSON.stringify(body) })
  } catch {
    throw new ApiError(0, "Can't reach the server. Is the backend running?")
  }

  if (!response.ok) {
    // The token expired or is no longer valid: go back to the login page.
    if (response.status === 401 && token && getSession()?.token === token) setSession(null)
    // Errors come as RFC 9457 problem details, with a readable "detail".
    const problem = await response.json().catch(() => null)
    throw new ApiError(response.status, problem?.detail ?? `Request failed (${response.status})`)
  }
  return response.status === 204 ? (undefined as T) : response.json()
}

export const api = {
  login: (email: string, password: string) =>
    request<Session>('POST', '/api/auth/login', { email, password }),
  register: (email: string, displayName: string, password: string) =>
    request<Session>('POST', '/api/auth/register', { email, displayName, password }),

  workspaces: () => request<Workspace[]>('GET', '/api/workspaces'),
  workspace: (id: string) => request<Workspace>('GET', `/api/workspaces/${id}`),
  createWorkspace: (name: string) => request<Workspace>('POST', '/api/workspaces', { name }),

  boards: (workspaceId: string) => request<BoardSummary[]>('GET', `/api/workspaces/${workspaceId}/boards`),
  createBoard: (workspaceId: string, name: string) =>
    request<Board>('POST', `/api/workspaces/${workspaceId}/boards`, { name }),
  board: (id: string) => request<Board>('GET', `/api/boards/${id}`),

  createCard: (boardId: string, columnId: string, title: string) =>
    request<Card>('POST', `/api/boards/${boardId}/cards`, { columnId, title }),
  moveCard: (cardId: string, columnId: string, index: number, version: number) =>
    request<Card>('POST', `/api/cards/${cardId}/move`, { columnId, index, version }),
}
