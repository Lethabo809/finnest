import { createContext, useCallback, useContext, useMemo, useState, type ReactNode } from 'react'
import { api, getToken, setToken } from './api'

const USER_KEY = 'finnest_user'

type User = { userId: string; email: string; fullName: string }

type AuthResponse = User & { token: string }

type AuthValue = {
  token: string | null
  user: User | null
  login: (email: string, password: string) => Promise<void>
  register: (fullName: string, email: string, password: string) => Promise<void>
  logout: () => void
}

const AuthContext = createContext<AuthValue | null>(null)

function readUser(): User | null {
  try {
    const raw = sessionStorage.getItem(USER_KEY)
    return raw ? (JSON.parse(raw) as User) : null
  } catch {
    return null
  }
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [token, setTokenState] = useState<string | null>(getToken())
  const [user, setUser] = useState<User | null>(readUser())

  const accept = useCallback((res: AuthResponse) => {
    const next = { userId: res.userId, email: res.email, fullName: res.fullName }
    setToken(res.token)
    sessionStorage.setItem(USER_KEY, JSON.stringify(next))
    setTokenState(res.token)
    setUser(next)
  }, [])

  const login = useCallback(
    async (email: string, password: string) => {
      accept(
        await api<AuthResponse>('/api/auth/login', {
          method: 'POST',
          body: JSON.stringify({ email, password }),
        }),
      )
    },
    [accept],
  )

  const register = useCallback(
    async (fullName: string, email: string, password: string) => {
      accept(
        await api<AuthResponse>('/api/auth/register', {
          method: 'POST',
          body: JSON.stringify({ fullName, email, password }),
        }),
      )
    },
    [accept],
  )

  const logout = useCallback(() => {
    setToken(null)
    sessionStorage.removeItem(USER_KEY)
    setTokenState(null)
    setUser(null)
  }, [])

  const value = useMemo(
    () => ({ token, user, login, register, logout }),
    [token, user, login, register, logout],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth(): AuthValue {
  const ctx = useContext(AuthContext)
  if (!ctx) {
    throw new Error('useAuth must be used inside AuthProvider')
  }
  return ctx
}