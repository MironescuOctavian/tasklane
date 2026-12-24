import { Client } from '@stomp/stompjs'
import { useQueryClient } from '@tanstack/react-query'
import { useEffect, useState } from 'react'
import { WS_URL } from '../api/client'

/**
 * Listens for changes to a board over a WebSocket and reloads it when something happens.
 * Returns whether the live connection is up.
 */
export function useLiveBoard(boardId: string, token: string): boolean {
  const queryClient = useQueryClient()
  const [connected, setConnected] = useState(false)

  useEffect(() => {
    const reload = () => void queryClient.invalidateQueries({ queryKey: ['board', boardId] })
    const client = new Client({
      brokerURL: WS_URL,
      // Browsers can't set headers on a WebSocket request, so the token goes in STOMP's first message.
      connectHeaders: { Authorization: `Bearer ${token}` },
      reconnectDelay: 3000,
      onConnect: () => {
        client.subscribe(`/topic/boards/${boardId}`, reload)
        setConnected(true)
        // Catch up on anything that changed while we were not connected.
        reload()
      },
      onWebSocketClose: () => setConnected(false),
    })
    client.activate()
    return () => {
      void client.deactivate()
    }
  }, [boardId, token, queryClient])

  return connected
}
