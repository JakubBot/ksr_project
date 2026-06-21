import { useState } from 'react'
import { WsProvider, useWs } from './ws/WsContext'
import MenuView from './views/MenuView'
import SimView from './views/SimView'
import LiveLog from './components/LiveLog'
import './App.css'

const TABS = [
  { id: 'menu', label: 'Menu & Zamówienia' },
  { id: 'sim',  label: 'Symulacja' },
]

function Inner() {
  const [tab, setTab] = useState('menu')
  const { connected } = useWs()

  return (
    <div className="app">
      <header className="header">
        <span className="logo">Food Order <span>System</span></span>
        <nav className="tabs">
          {TABS.map(t => (
            <button key={t.id} className={`tab${tab === t.id ? ' active' : ''}`} onClick={() => setTab(t.id)}>
              {t.label}
            </button>
          ))}
        </nav>
        <div className="ws-badge">
          <div className={`dot${connected ? ' on' : ''}`} />
          {connected ? 'WebSocket: połączony' : 'WebSocket: offline'}
        </div>
      </header>
      <div className="body">
        <div className="content">
          {tab === 'menu' && <MenuView />}
          {tab === 'sim'  && <SimView />}
        </div>
        <LiveLog />
      </div>
    </div>
  )
}

export default function App() {
  return <WsProvider><Inner /></WsProvider>
}
