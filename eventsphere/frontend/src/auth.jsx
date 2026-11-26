import { createContext, useContext, useEffect, useState } from 'react'
import { api, getToken, setToken } from './api'

const Ctx = createContext(null)
export const useAuth = () => useContext(Ctx)

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    try { return getToken() ? JSON.parse(localStorage.getItem('es_user')) : null } catch { return null }
  })
  useEffect(() => {
    const out = () => setUser(null)
    window.addEventListener('es-logout', out)
    return () => window.removeEventListener('es-logout', out)
  }, [])
  const done = (res) => { setToken(res.token); localStorage.setItem('es_user', JSON.stringify(res.user)); setUser(res.user) }
  const value = {
    user,
    login: async (b) => done(await api.login(b)),
    register: async (b) => done(await api.register(b)),
    logout: () => { setToken(null); localStorage.removeItem('es_user'); setUser(null) },
    isOrganizer: user && (user.role === 'ORGANIZER' || user.role === 'ADMIN'),
  }
  return <Ctx.Provider value={value}>{children}</Ctx.Provider>
}
