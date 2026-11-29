import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react'
import type { ReactNode } from 'react'
import { api } from '../api/client'

export type Role = 'PATIENT' | 'PRACTITIONER' | 'ADMIN'
export type Account = { userId: number; email: string; role: Role }
type AuthValue = { account: Account | null; loading: boolean; acceptToken: (token: string, email: string, role: string) => Promise<void>; logout: () => void }
const Context = createContext<AuthValue | null>(null)
function tokenExpired(token: string) {
  try { const payload = JSON.parse(atob(token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/'))); return !payload.exp || payload.exp * 1000 <= Date.now() } catch { return true }
}
export function AuthProvider({ children }: { children: ReactNode }) {
  const [account, setAccount] = useState<Account | null>(null)
  const [loading, setLoading] = useState(true)
  const logout = useCallback(() => { sessionStorage.removeItem('carewell.token'); sessionStorage.removeItem('carewell.account'); setAccount(null) }, [])
  const acceptToken = useCallback(async (token: string, email: string, role: string) => {
    if (tokenExpired(token)) throw new Error('The server returned an expired access token. Please sign in again.')
    sessionStorage.setItem('carewell.token', token)
    let current
    try { current = await api.get<Account>('/api/auth/me') }
    catch (error) { sessionStorage.removeItem('carewell.token'); throw error }
    const normalizedRole = (current.data.role || role).toUpperCase() as Role
    const next = { userId: current.data.userId, email: current.data.email || email, role: normalizedRole }
    sessionStorage.setItem('carewell.account', JSON.stringify(next)); setAccount(next)
  }, [])
  useEffect(() => {
    const restore = async () => {
      const token = sessionStorage.getItem('carewell.token')
      if (!token || tokenExpired(token)) { logout(); setLoading(false); return }
      try {
        const cached = sessionStorage.getItem('carewell.account')
        const me = await api.get<Account>('/api/auth/me')
        const role = (me.data.role || '').toUpperCase() as Role
        const next = { userId: me.data.userId, email: me.data.email, role }
        setAccount(next); sessionStorage.setItem('carewell.account', JSON.stringify(next))
        if (!cached) sessionStorage.setItem('carewell.account', JSON.stringify(next))
      } catch { logout() } finally { setLoading(false) }
    }
    void restore()
    const onExpired = () => logout()
    window.addEventListener('carewell:expired', onExpired)
    const timer = window.setInterval(() => { const token = sessionStorage.getItem('carewell.token'); if (token && tokenExpired(token)) logout() }, 15000)
    return () => { window.removeEventListener('carewell:expired', onExpired); window.clearInterval(timer) }
  }, [logout])
  const value = useMemo(() => ({ account, loading, acceptToken, logout }), [account, loading, acceptToken, logout])
  return <Context.Provider value={value}>{children}</Context.Provider>
}
export function useAuth() { const value = useContext(Context); if (!value) throw new Error('useAuth must be used within AuthProvider'); return value }
