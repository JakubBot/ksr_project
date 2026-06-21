import { useEffect, useRef, useState } from 'react'
import { useWs } from '../ws/WsContext'

const API = 'http://localhost:8080'

const DEMO_ORDER = {
  customerName: 'Demo User',
  customerPhone: '600000000',
  restaurantId: 1,
  items: [{ menuItemId: 1, quantity: 1 }],
}

export default function SimView() {
  const { sendRequest, log } = useWs()
  const [runningScenario, setRunningScenario] = useState(null)
  const [n, setN] = useState(5)
  const [, tick] = useState(0)
  const sessionRef = useRef(new Set())

  useEffect(() => {
    const id = setInterval(() => tick(t => t + 1), 500)
    return () => clearInterval(id)
  }, [])

  const entries = log.filter(e => sessionRef.current.has(e.id))

  const stats = entries.reduce(
    (a, e) => {
      if (e.status === 'success') a.ok++
      else if (e.status === 'error') a.err++
      else if (e.status === 'timeout') a.timeout++
      else a.pending++
      if (e.elapsed) { a.totalMs += e.elapsed; a.counted++ }
      return a
    },
    { ok: 0, err: 0, timeout: 0, pending: 0, totalMs: 0, counted: 0 }
  )
  const avgMs = stats.counted > 0 ? Math.round(stats.totalMs / stats.counted) : null

  function newSession() {
    sessionRef.current = new Set()
  }

  async function run(scenario, requests) {
    newSession()
    setRunningScenario(scenario)
    const tracked = requests.map(r => {
      const p = sendRequest(r.url, r.opts)
      return p
    })
    await Promise.allSettled(tracked)
    setRunningScenario(null)
  }

  function buildOrders(count) {
    return Array.from({ length: count }, (_, i) => ({
      url: `${API}/api/orders`,
      opts: { method: 'POST', label: 'CREATE_ORDER', body: { ...DEMO_ORDER, customerName: `Klient ${i + 1}` } },
    }))
  }

  function buildQueries(count) {
    return Array.from({ length: count }, () => ({
      url: `${API}/api/menu`,
      opts: { label: 'GET_MENU' },
    }))
  }

  const scenarios = [
    { id: 'orders',  label: 'Komendy',   desc: () => `${n}x CREATE_ORDER → food.commands`, requests: () => buildOrders(n) },
    { id: 'queries', label: 'Zapytania', desc: () => `${n}x GET_MENU → food.queries`,       requests: () => buildQueries(n) },
  ]

  return (
    <div>
      <div className="card">
        <div className="card-title">Scenariusze</div>
        <div style={{ display: 'flex', gap: 8, alignItems: 'center', marginBottom: 14, flexWrap: 'wrap' }}>
          <span style={{ color: 'var(--muted)', fontSize: '0.82rem' }}>Liczba requestów:</span>
          {[3, 5, 10, 20].map(v => (
            <button key={v} className={`btn btn-sm ${n === v ? 'btn-primary' : 'btn-ghost'}`} onClick={() => setN(v)}>{v}</button>
          ))}
        </div>
        <div className="scenario-grid">
          {scenarios.map(s => (
            <div
              key={s.id}
              className={`scenario-card${runningScenario === s.id ? ' running' : ''}`}
              onClick={() => !runningScenario && run(s.id, s.requests())}
            >
              <div className="scenario-name">{s.label}</div>
              <div className="scenario-desc">{s.desc()}</div>
            </div>
          ))}
        </div>
      </div>

      {entries.length > 0 && (
        <div className="card">
          <div className="stat-row">
            <div className="stat">
              <div className="stat-val" style={{ color: 'var(--text)' }}>{entries.length}</div>
              <div className="stat-lbl">Razem</div>
            </div>
            <div className="stat">
              <div className="stat-val" style={{ color: 'var(--green)' }}>{stats.ok}</div>
              <div className="stat-lbl">Sukces</div>
            </div>
            <div className="stat">
              <div className="stat-val" style={{ color: 'var(--yellow)' }}>{stats.pending}</div>
              <div className="stat-lbl">Oczekuje</div>
            </div>
            <div className="stat">
              <div className="stat-val" style={{ color: 'var(--red)' }}>{stats.err + stats.timeout}</div>
              <div className="stat-lbl">Błędy</div>
            </div>
            {avgMs && (
              <div className="stat">
                <div className="stat-val" style={{ color: 'var(--blue)' }}>{avgMs}ms</div>
                <div className="stat-lbl">Śr. czas</div>
              </div>
            )}
          </div>

          <table className="sim-table">
            <thead>
              <tr>
                <th>#</th>
                <th>Typ</th>
                <th>Kolejka</th>
                <th>CorrelationID</th>
                <th>Czas</th>
                <th>Status</th>
              </tr>
            </thead>
            <tbody>
              {entries.map((e, i) => {
                const elapsed = e.status === 'pending' ? Date.now() - e.startMs : e.elapsed
                const pct = e.status === 'pending' ? Math.min((elapsed / 5000) * 100, 100) : 0
                return (
                  <tr key={e.id}>
                    <td style={{ color: 'var(--muted)' }}>{entries.length - i}</td>
                    <td>
                      <span className={`badge ${e.queue === 'food.commands' ? 'badge-cmd' : 'badge-qry'}`}>
                        {e.type}
                      </span>
                    </td>
                    <td style={{ color: 'var(--muted)', fontSize: '0.75rem' }}>{e.queue}</td>
                    <td className="cid-cell">{e.correlationId ?? '...'}</td>
                    <td style={{ width: 120 }}>
                      {e.status === 'pending' ? (
                        <div>
                          <span className="st-pending">{(elapsed / 1000).toFixed(1)}s</span>
                          <div className="timer-bar"><div className="timer-fill" style={{ width: `${pct}%` }} /></div>
                        </div>
                      ) : (
                        <span className={`st-${e.status}`}>{elapsed}ms</span>
                      )}
                    </td>
                    <td>
                      {e.status === 'pending' && <span className="st-pending">pending</span>}
                      {e.status === 'success' && <span className="st-success">ok</span>}
                      {e.status === 'error'   && <span className="st-error">{e.error}</span>}
                      {e.status === 'timeout' && <span className="st-timeout">timeout</span>}
                    </td>
                  </tr>
                )
              })}
            </tbody>
          </table>
        </div>
      )}
    </div>
  )
}
