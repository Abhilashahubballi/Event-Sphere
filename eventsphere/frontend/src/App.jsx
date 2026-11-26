import { Link, NavLink, Navigate, Route, Routes } from 'react-router-dom'
import { useAuth } from './auth'
import Events from './pages/Events'
import EventDetail from './pages/EventDetail'
import AuthPage from './pages/AuthPage'
import MyTickets from './pages/MyTickets'
import Organizer from './pages/Organizer'

function Guard({ children, organizer }) {
  const { user, isOrganizer } = useAuth()
  if (!user) return <Navigate to="/signin" replace />
  if (organizer && !isOrganizer) return <Navigate to="/" replace />
  return children
}

export default function App() {
  const { user, logout, isOrganizer } = useAuth()
  return (
    <>
      <header className="top">
        <Link to="/" className="brand">EventSphere</Link>
        <nav>
          <NavLink to="/">Events</NavLink>
          {user && <NavLink to="/tickets">My tickets</NavLink>}
          {isOrganizer && <NavLink to="/organizer">Organizer</NavLink>}
          {user ? (
            <button className="link" onClick={logout}>Sign out ({user.name.split(' ')[0]})</button>
          ) : (
            <NavLink to="/signin">Sign in</NavLink>
          )}
        </nav>
      </header>
      <main>
        <Routes>
          <Route path="/" element={<Events />} />
          <Route path="/events/:id" element={<EventDetail />} />
          <Route path="/signin" element={<AuthPage />} />
          <Route path="/tickets" element={<Guard><MyTickets /></Guard>} />
          <Route path="/organizer" element={<Guard organizer><Organizer /></Guard>} />
          <Route path="*" element={<p className="empty">That page doesn't exist. <Link to="/">Browse events</Link></p>} />
        </Routes>
      </main>
    </>
  )
}
