import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../api'
import { money, when } from '../util'

const blank = { title: '', description: '', venue: '', city: '', category: 'Music', startsAt: '', endsAt: '',
  tiers: [{ name: 'General', price: 0, capacity: 100 }] }

function Stats({ id }) {
  const [s, setS] = useState(null)
  useEffect(() => { api.stats(id).then(setS).catch(() => {}) }, [id])
  if (!s) return null
  return <p className="meta">{s.sold}/{s.capacity} sold · {money(s.revenueCents)} revenue · {s.checkedIn} checked in</p>
}

export default function Organizer() {
  const [events, setEvents] = useState([])
  const [form, setForm] = useState(blank)
  const [error, setError] = useState('')
  const [code, setCode] = useState('')
  const [scan, setScan] = useState(null)
  const load = () => api.orgEvents().then(setEvents).catch((e) => setError(e.message))
  useEffect(() => { load() }, [])

  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value })
  const setTier = (i, k) => (e) => setForm({ ...form, tiers: form.tiers.map((t, j) => (j === i ? { ...t, [k]: e.target.value } : t)) })

  async function create(e) {
    e.preventDefault(); setError('')
    try {
      await api.createEvent({
        ...form,
        startsAt: new Date(form.startsAt).toISOString(), endsAt: new Date(form.endsAt).toISOString(),
        tiers: form.tiers.map((t) => ({ name: t.name, priceCents: Math.round(Number(t.price) * 100), capacity: Number(t.capacity) })),
      })
      setForm(blank); load()
    } catch (err) { setError(err.message) }
  }

  async function checkIn(e) {
    e.preventDefault()
    try { const r = await api.checkIn(code); setScan({ ok: true, text: `Admitted: ${r.holder}, ${r.tierName} for ${r.eventTitle}` }); setCode('') }
    catch (err) { setScan({ ok: false, text: err.message }) }
  }

  return (
    <>
      <h1>Organizer</h1>
      {error && <p className="error" role="alert">{error}</p>}

      <section className="card">
        <h2>Door check-in</h2>
        <form className="row" onSubmit={checkIn}>
          <input placeholder="Scan or type a ticket code" value={code} onChange={(e) => setCode(e.target.value)} required />
          <button className="primary">Check in</button>
        </form>
        {scan && <p className={scan.ok ? 'ok' : 'error'} role="status">{scan.text}</p>}
      </section>

      <h2>Your events</h2>
      {events.length === 0 && <p className="empty">You haven't created an event yet. Use the form below.</p>}
      {events.map((e) => (
        <section className="card row spread" key={e.id}>
          <div>
            <h3><Link to={`/events/${e.id}`}>{e.title}</Link> <span className={`pill ${e.status}`}>{e.status.toLowerCase()}</span></h3>
            <p className="meta">{when(e.startsAt)} · {e.venue}, {e.city}</p>
            <Stats id={e.id} />
          </div>
          {e.status === 'DRAFT' && <button className="primary" onClick={() => api.publish(e.id).then(load).catch((x) => setError(x.message))}>Publish</button>}
        </section>
      ))}

      <h2>Create an event</h2>
      <form className="card" onSubmit={create}>
        <label>Title<input required maxLength={200} value={form.title} onChange={set('title')} /></label>
        <label>Description<textarea rows={4} maxLength={4000} value={form.description} onChange={set('description')} /></label>
        <div className="row">
          <label>Venue<input required value={form.venue} onChange={set('venue')} /></label>
          <label>City<input required value={form.city} onChange={set('city')} /></label>
          <label>Category<input required value={form.category} onChange={set('category')} /></label>
        </div>
        <div className="row">
          <label>Starts<input type="datetime-local" required value={form.startsAt} onChange={set('startsAt')} /></label>
          <label>Ends<input type="datetime-local" required value={form.endsAt} onChange={set('endsAt')} /></label>
        </div>
        <h3>Ticket types</h3>
        {form.tiers.map((t, i) => (
          <div className="row" key={i}>
            <label>Name<input required value={t.name} onChange={setTier(i, 'name')} /></label>
            <label>Price (₹)<input type="number" min="0" step="1" required value={t.price} onChange={setTier(i, 'price')} /></label>
            <label>Capacity<input type="number" min="1" required value={t.capacity} onChange={setTier(i, 'capacity')} /></label>
            {form.tiers.length > 1 && <button type="button" onClick={() => setForm({ ...form, tiers: form.tiers.filter((_, j) => j !== i) })}>Remove</button>}
          </div>
        ))}
        <div className="row">
          <button type="button" onClick={() => setForm({ ...form, tiers: [...form.tiers, { name: '', price: 0, capacity: 50 }] })}>Add ticket type</button>
          <button className="primary">Save as draft</button>
        </div>
      </form>
    </>
  )
}
