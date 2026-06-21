import { useEffect, useState } from 'react'
import { useWs } from '../ws/WsContext'

const STATUS_LABEL = { pending: '...', success: 'ok', error: 'err', timeout: 'timeout' }

export default function LiveLog() {
  const { log } = useWs()
  const [, tick] = useState(0)

  useEffect(() => {
    const id = setInterval(() => tick(t => t + 1), 500)
    return () => clearInterval(id)
  }, [])

  return (
    <aside className="log-panel">
      <div className="log-header">
        <span>Live Log ({log.length})</span>
      </div>
      <div className="log-entries">
        {log.length === 0 && (
          <div style={{ padding: '16px', color: 'var(--muted)', fontSize: '0.78rem' }}>
            Brak wiadomości. Wyślij request.
          </div>
        )}
        {log.map(e => {
          const elapsed = e.status === 'pending' ? Date.now() - e.startMs : e.elapsed
          const pct = e.status === 'pending' ? Math.min((elapsed / 5000) * 100, 100) : 100
          return (
            <div key={e.id} className="log-entry">
              <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                <span className={`log-type st-${e.status}`}>{e.type}</span>
                <span className="log-ts">{e.ts}</span>
              </div>
              <div className="log-queue">
                <span className={`badge ${e.queue === 'food.commands' ? 'badge-cmd' : 'badge-qry'}`}>
                  {e.queue}
                </span>
              </div>
              {e.correlationId && (
                <div className="log-cid">{e.correlationId}</div>
              )}
              <div className="log-status">
                {e.status === 'pending' ? (
                  <span className="st-pending">oczekiwanie... {(elapsed / 1000).toFixed(1)}s</span>
                ) : (
                  <span className={`log-elapsed st-${e.status}`}>{elapsed}ms</span>
                )}
                {e.error && <span className="st-error"> · {e.error}</span>}
              </div>
              {e.status === 'success' && e.data != null && (
                <pre style={{
                  marginTop: 6, padding: '6px 8px', background: 'var(--surf2)',
                  borderRadius: 4, fontSize: '0.65rem', color: 'var(--green)',
                  overflow: 'auto', maxHeight: 80, whiteSpace: 'pre-wrap', wordBreak: 'break-all',
                }}>
                  {JSON.stringify(e.data, null, 2)}
                </pre>
              )}
              {e.status === 'pending' && (
                <div className="timer-bar">
                  <div className="timer-fill" style={{ width: `${pct}%` }} />
                </div>
              )}
            </div>
          )
        })}
      </div>
    </aside>
  )
}
