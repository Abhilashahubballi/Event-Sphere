import { useEffect, useRef, useState } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import { api } from '../api'
import { useAuth } from '../auth'
import { money, newKey, when } from '../util'

export default function EventDetail() {
  const { id } = useParams()
  const { user } = useAuth()
  const nav = useNavigate()
  const [event, setEvent] = useState(null)
  const [qty, setQty] = useState({})
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const keys = useRef({}) // one idempotency key per tier+quantity, so a double-click or retry can't double-book

  const load = () => api.event(id).then(setEvent).catch((e) => setError(e.message))
  useEffect(() => { load() }, [id])

  async function book(tier) {
    if (!user) return nav('/signin')
    const quantity = qty[tier.id] || 1
    const k = `${tier.id}:${quantity}`
    keys.current[k] ||= newKey()
    setBusy(true); setError('')
    try {
      await api.book({ tierId: tier.id, quantity, idempotencyKey: keys.current[k] })
      nav('/tickets')
    } catch (e) {
      setError(e.message); delete keys.current[k]; load()
    } finally { setBusy(false) }
  }

  if (error && !event) return <p className="error">{error}</p>
  if (!event) return <p className="empty">Loading…</p>
  return (
    <article className="detail">
      <p className="meta">{event.category} · {event.city}</p>
      <h1>{event.title}</h1>
      <p className="when">{when(event.startsAt)} · {event.venue}</p>
      {event.status === 'DRAFT' && <p className="notice">Draft. Only you can see this until you publish it.</p>}
      <p className="desc">{event.description}</p>
      <p className="meta">Hosted by {event.organizerName}</p>
      {error && <p className="error" role="alert">{error}</p>}
      <h2>Tickets</h2>
      <ul className="tiers">
        {event.tiers.map((t) => (
          <li key={t.id}>
            <div>
              <b>{t.name}</b>
              <span className="meta">{t.remaining === 0 ? 'Sold out' : `${t.remaining} left`}</span>
            </div>
            <span className="price">{money(t.priceCents, t.currency)}</span>
            <select aria-label={`Quantity for ${t.name}`} disabled={t.remaining === 0}
              value={qty[t.id] || 1} onChange={(e) => setQty({ ...qty, [t.id]: Number(e.target.value) })}>
              {Array.from({ length: Math.min(10, t.remaining) }, (_, i) => <option key={i}>{i + 1}</option>)}
            </select>
            <button className="primary" disabled={busy || t.remaining === 0 || event.status !== 'PUBLISHED'} onClick={() => book(t)}>
              {busy ? 'Booking…' : 'Book tickets'}
            </button>
          </li>
        ))}
      </ul>
    </article>
  )
}
