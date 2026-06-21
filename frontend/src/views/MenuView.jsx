import { useState } from 'react'
import { useWs } from '../ws/WsContext'

const API = 'http://localhost:8080'

export default function MenuView() {
  const { sendRequest } = useWs()
  const [menu, setMenu] = useState(null)
  const [loading, setLoading] = useState(false)
  const [loadingOrders, setLoadingOrders] = useState(false)
  const [dbOrders, setDbOrders] = useState(null)
  const [sessionOrders, setSessionOrders] = useState([])
  const [form, setForm] = useState({ name: 'Jan Kowalski', phone: '600100200' })

  async function fetchMenu() {
    setLoading(true)
    const reply = await sendRequest(`${API}/api/menu`, { label: 'GET_MENU' })
    if (reply?.success) setMenu(reply.data)
    setLoading(false)
  }

  async function quickOrder(item) {
    const payload = {
      customerName: form.name,
      customerPhone: form.phone,
      restaurantId: item.restaurantId,
      items: [{ menuItemId: item.id, quantity: 1 }],
    }
    const tempId = crypto.randomUUID().slice(0, 8)
    setSessionOrders(prev => [{ id: tempId, name: item.name, status: 'pending' }, ...prev])

    const reply = await sendRequest(`${API}/api/orders`, {
      method: 'POST', label: 'CREATE_ORDER', body: payload,
    })
    setSessionOrders(prev => prev.map(o =>
      o.id === tempId ? { ...o, status: reply?.success ? 'success' : 'error', data: reply?.data } : o
    ))
  }

  async function fetchOrders() {
    setLoadingOrders(true)
    setDbOrders(null)
    const reply = await sendRequest(`${API}/api/orders`, { label: 'GET_ORDERS' })
    if (reply?.success) setDbOrders(reply.data)
    else if (reply) setDbOrders([])
    setLoadingOrders(false)
  }

  return (
    <div>
      <div className="card">
        <div className="card-title">Dane klienta</div>
        <div className="form-row">
          <div style={{ flex: 1 }}>
            <label>Imię i nazwisko</label>
            <input className="input" value={form.name} onChange={e => setForm(f => ({ ...f, name: e.target.value }))} />
          </div>
          <div style={{ flex: 1 }}>
            <label>Telefon</label>
            <input className="input" value={form.phone} onChange={e => setForm(f => ({ ...f, phone: e.target.value }))} />
          </div>
        </div>
      </div>

      <div className="card">
        <div className="card-title">Menu</div>
        <div style={{ display: 'flex', gap: 8, marginBottom: 14 }}>
          <button className="btn btn-primary" onClick={fetchMenu} disabled={loading}>
            {loading ? 'Pobieranie...' : 'Pobierz menu (GET_MENU)'}
          </button>
          <button className="btn btn-ghost" onClick={fetchOrders} disabled={loadingOrders}>
            {loadingOrders ? 'Pobieranie...' : 'Lista zamówień (GET_ORDERS)'}
          </button>
        </div>

     
        {Array.isArray(menu) && menu.length === 0 && (
          <p style={{ color: 'var(--yellow)', fontSize: '0.85rem' }}>
            Baza danych pusta. Uruchom backend-processor — DataInitializer wypełni dane startowe.
          </p>
        )}

        {Array.isArray(menu) && menu.length > 0 && (
          <div className="menu-grid">
            {menu.map(item => (
              <div key={item.id} className="menu-item">
                <div className="menu-item-name">{item.name}</div>
                <div className="menu-item-price">{Number(item.price).toFixed(2)} zł</div>
                <button className="btn btn-success btn-sm" onClick={() => quickOrder(item)}>
                  + Zamów (CREATE_ORDER)
                </button>
              </div>
            ))}
          </div>
        )}
      </div>

      {dbOrders !== null && (
        <div className="card">
          <div className="card-title">Zamówienia z bazy</div>
          {dbOrders.length === 0 ? (
            <p style={{ color: 'var(--muted)', fontSize: '0.85rem' }}>Brak zamówień w bazie.</p>
          ) : (
            <table className="sim-table">
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Klient</th>
                  <th>Telefon</th>
                  <th>Status</th>
                  <th>Suma</th>
                  <th>Data</th>
                </tr>
              </thead>
              <tbody>
                {dbOrders.map(o => (
                  <tr key={o.id}>
                    <td>{o.id}</td>
                    <td>{o.customerName ?? '—'}</td>
                    <td>{o.customerPhone ?? '—'}</td>
                    <td><span className="badge badge-qry">{o.status}</span></td>
                    <td>{o.total != null ? `${Number(o.total).toFixed(2)} zł` : '—'}</td>
                    <td style={{ fontSize: '0.75rem', color: 'var(--muted)' }}>{o.createdAt ?? '—'}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>
      )}

      {sessionOrders.length > 0 && (
        <div className="card">
          <div className="card-title">Złożone w tej sesji</div>
          <table className="sim-table">
            <thead>
              <tr>
                <th>Danie</th>
                <th>Status</th>
                <th>Order ID</th>
              </tr>
            </thead>
            <tbody>
              {sessionOrders.map(o => (
                <tr key={o.id}>
                  <td>{o.name}</td>
                  <td>
                    {o.status === 'pending' && <span className="st-pending">oczekiwanie</span>}
                    {o.status === 'success' && <span className="st-success">przyjęto</span>}
                    {o.status === 'error'   && <span className="st-error">błąd</span>}
                  </td>
                  <td className="cid-cell">{o.data?.id ?? '—'}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  )
}
