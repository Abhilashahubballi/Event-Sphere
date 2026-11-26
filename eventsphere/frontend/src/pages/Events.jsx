import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../api'
import { day, money } from '../util'

const CATEGORIES = ['Music', 'Tech', 'Comedy', 'Sports', 'Food', 'Arts', 'Workshop']

export default function Events() {
  const [filters, setFilters] = useState({ q: '', city: '', category: '' })
  const [data, setData] = useState(null)
  const [page, setPage] = useState(0)
  const [error, setError] = useState('')

  useEffect(() => {
    const t = setTimeout(() => {
      api.events({ ...filters, page, size: 12 }).then((d) => { setData(d); setError('') }).catch((e) => setError(e.message))
    }, 250)
    return () => clearTimeout(t)
  }, [filters, page])

  const set = (k) => (e) => { setPage(0); setFilters({ ...filters, [k]: e.target.value }) }

  return (
    <>
      <section className="hero">
        <h1>Find something to be in the room for.</h1>
        <div className="filters">
          <input placeholder="Search events" value={filters.q} onChange={set('q')} aria-label="Search events" />
          <input placeholder="City" value={filters.city} onChange={set('city')} aria-label="City" />
          <select value={filters.category} onChange={set('category')} aria-label="Category">
            <option value="">All categories</option>
            {CATEGORIES.map((c) => <option key={c}>{c}</option>)}
          </select>
        </div>
      </section>
      {error && <p className="error">{error}</p>}
      {!data && !error && <p className="empty">Loading events…</p>}
      {data && data.content.length === 0 && <p className="empty">No events match those filters. Try a different city or category.</p>}
      <div className="grid">
        {data?.content.map((e) => {
          const from = Math.min(...e.tiers.map((t) => t.priceCents))
          const left = e.tiers.reduce((n, t) => n + t.remaining, 0)
          return (
            <Link to={`/events/${e.id}`} className="stub" key={e.id}>
              <div className="stub-date"><b>{day(e.startsAt).split(' ')[0]}</b><span>{day(e.startsAt).split(' ')[1]}</span></div>
              <div className="stub-body">
                <h3>{e.title}</h3>
                <p>{e.venue}, {e.city}</p>
                <p className="meta">{e.category} · {left === 0 ? 'Sold out' : `from ${money(from, e.tiers[0]?.currency)}`}</p>
              </div>
            </Link>
          )
        })}
      </div>
      {data && data.totalPages > 1 && (
        <div className="pager">
          <button disabled={data.first} onClick={() => setPage(page - 1)}>Previous</button>
          <span>Page {data.number + 1} of {data.totalPages}</span>
          <button disabled={data.last} onClick={() => setPage(page + 1)}>Next</button>
        </div>
      )}
    </>
  )
}
