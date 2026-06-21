import { createContext, useCallback, useContext, useEffect, useRef, useState } from 'react'
import SockJS from 'sockjs-client'
import { Client } from '@stomp/stompjs'

const Ctx = createContext(null)

const CLIENT_TIMEOUT_MS = 6000

export function WsProvider({ children }) {
  const [connected, setConnected] = useState(false)
  const [log, setLog] = useState([])
  const stomp = useRef(null)
  const pending = useRef(new Map())
  const earlyReplies = useRef(new Map())

  function deliverReply(correlationId, reply) {
    const p = pending.current.get(correlationId)
    if (!p) return false
    pending.current.delete(correlationId)
    clearTimeout(p.timerId)
    const elapsed = Date.now() - p.startMs
    setLog(prev => prev.map(x => x.id === p.entryId ? {
      ...x,
      status: reply.success ? 'success' : (reply.error === 'timeout' ? 'timeout' : 'error'),
      elapsed,
      data: reply.data,
      error: reply.error,
    } : x))
    p.resolve(reply)
    return true
  }

  useEffect(() => {
    const c = new Client({
      webSocketFactory: () => new SockJS('http://localhost:8080/ws'),
      reconnectDelay: 4000,
      onConnect: () => {
        setConnected(true)
        c.subscribe('/topic/replies', msg => {
          const reply = JSON.parse(msg.body)
          const delivered = deliverReply(reply.correlationId, reply)
          if (!delivered) {
            earlyReplies.current.set(reply.correlationId, reply)
            setTimeout(() => earlyReplies.current.delete(reply.correlationId), 5000)
          }
        })
      },
      onDisconnect: () => setConnected(false),
    })
    c.activate()
    stomp.current = c
    return () => c.deactivate()
  }, []) // eslint-disable-line react-hooks/exhaustive-deps

  const sendRequest = useCallback(async (url, { method = 'GET', body, label } = {}) => {
    const startMs = Date.now()
    const entryId = crypto.randomUUID()
    const queue = method === 'GET' ? 'food.queries' : 'food.commands'

    setLog(prev => [{
      id: entryId, correlationId: null,
      type: label || url.split('/').pop(),
      queue, status: 'pending',
      startMs, elapsed: null,
      data: null, error: null,
      ts: new Date().toLocaleTimeString('pl-PL'),
    }, ...prev].slice(0, 100))

    let correlationId
    try {
      const res = await fetch(url, {
        method,
        headers: body ? { 'Content-Type': 'application/json' } : {},
        body: body ? JSON.stringify(body) : undefined,
      })
      ;({ correlationId } = await res.json())
    } catch {
      setLog(prev => prev.map(x => x.id === entryId
        ? { ...x, status: 'error', error: 'HTTP error', elapsed: Date.now() - startMs } : x))
      return null
    }

    setLog(prev => prev.map(x => x.id === entryId ? { ...x, correlationId } : x))

    if (!stomp.current?.connected) {
      setLog(prev => prev.map(x => x.id === entryId
        ? { ...x, status: 'error', error: 'WS offline', elapsed: Date.now() - startMs } : x))
      return null
    }

    const early = earlyReplies.current.get(correlationId)
    if (early) {
      earlyReplies.current.delete(correlationId)
      const elapsed = Date.now() - startMs
      setLog(prev => prev.map(x => x.id === entryId ? {
        ...x,
        status: early.success ? 'success' : (early.error === 'timeout' ? 'timeout' : 'error'),
        elapsed, data: early.data, error: early.error,
      } : x))
      return early
    }

    return new Promise(resolve => {
      const timerId = setTimeout(() => {
        if (!pending.current.has(correlationId)) return
        pending.current.delete(correlationId)
        const elapsed = Date.now() - startMs
        setLog(prev => prev.map(x => x.id === entryId
          ? { ...x, status: 'timeout', elapsed, error: 'timeout' } : x))
        resolve({ correlationId, success: false, data: null, error: 'timeout' })
      }, CLIENT_TIMEOUT_MS)

      pending.current.set(correlationId, { entryId, startMs, resolve, timerId })
    })
  }, [])

  return <Ctx.Provider value={{ connected, log, sendRequest }}>{children}</Ctx.Provider>
}

export const useWs = () => useContext(Ctx)
