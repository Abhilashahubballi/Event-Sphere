import { useEffect, useState } from 'react'
import { api } from '../api'
import { money, when } from '../util'

function Qr({ code }) {
  const [src, setSrc] = useState('')
  useEffect(() => {
    let url
    api.qr(code).then((u) => { url = u; setSrc(u) }).catch(() => {})
    return () => url && URL.revokeObjectURL(url)
  }, [code])
  return src ? <img src={src} alt={`QR code for ticket ${code}`} width="120" height="120" /> : <div className="qr-ph" />
}

export default function MyTickets() {
  const [list, setList] = useState(null)
  const [error, setError] = useState('')
  const load = () => api.myBookings().then(setList).catch((e) => setError(e.message))
  useEffect(() => { load() }, [])

  async function cancel(b) {
    if (!confirm(`Cancel ${b.quantity} ticket(s) for ${b.eventTitle}? You'll be refunded ${money(b.totalCents, b.currency)}.`)) return
    try { await api.cancel(b.id); setError(''); load() } catch (e) { setError(e.message) }
  }

  if (!list) return <p className="empty">{error || 'Loading your tickets…'}</p>
  return (
    <>
      <h1>My tickets</h1>
      {error && <p className="error" role="alert">{error}</p>}
      {list.length === 0 && <p className="empty">You haven't booked anything yet. Browse events to get your first ticket.</p>}
      {list.map((b) => (
        <section key={b.id} className={`card booking ${b.status === 'CANCELLED' ? 'dim' : ''}`}>
          <div className="booking-head">
            <div>
              <h3>{b.eventTitle}</h3>
              <p className="meta">{when(b.eventStartsAt)} · {b.venue}</p>
              <p className="meta">{b.quantity} × {b.tierName} · {money(b.totalCents, b.currency)}{b.status === 'CANCELLED' ? ' · Cancelled' : ''}</p>
            </div>
            {b.status === 'CONFIRMED' && <button onClick={() => cancel(b)}>Cancel booking</button>}
          </div>
          {b.status === 'CONFIRMED' && (
            <div className="tickets">
              {b.tickets.map((t) => (
                <div className="ticket" key={t.id}>
                  <Qr code={t.code} />
                  <code>{t.code}</code>
                  {t.checkedIn && <span className="meta">Used</span>}
                </div>
              ))}
            </div>
          )}
        </section>
      ))}
    </>
  )
}
