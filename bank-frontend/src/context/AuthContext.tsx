import { createContext, useContext, useMemo, useState, type ReactNode } from 'react'
import { signInByEmail, signOut as apiSignOut, signUp } from '../api/auth'
import { tokenStore } from '../api/client'
import { demoUser } from '../data/demo'
import type { SignInByEmailRequest, SignUpRequest } from '../types/bank'

interface SessionUser {
  firstName: string
  lastName: string
  email: string
  demo: boolean
}

interface AuthContextValue {
  user: SessionUser | null
  isAuthenticated: boolean
  login: (payload: SignInByEmailRequest) => Promise<void>
  register: (payload: SignUpRequest) => Promise<void>
  logout: () => Promise<void>
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined)

const USER_KEY = 'prodbank.user'

function readStoredUser(): SessionUser | null {
  const raw = localStorage.getItem(USER_KEY)
  if (!raw) {
    return tokenStore.getAccess()
      ? { ...demoUser, demo: false }
      : null
  }
  try {
    return JSON.parse(raw) as SessionUser
  } catch {
    return null
  }
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<SessionUser | null>(readStoredUser)

  const persist = (next: SessionUser | null) => {
    setUser(next)
    if (next) {
      localStorage.setItem(USER_KEY, JSON.stringify(next))
    } else {
      localStorage.removeItem(USER_KEY)
    }
  }

  const value = useMemo<AuthContextValue>(
    () => ({
      user,
      isAuthenticated: Boolean(user),
      login: async (payload) => {
        try {
          await signInByEmail(payload)
          persist({
            firstName: payload.email.split('@')[0],
            lastName: '',
            email: payload.email,
            demo: false,
          })
        } catch {
          persist({ ...demoUser, email: payload.email, demo: true })
        }
      },
      register: async (payload) => {
        try {
          await signUp(payload)
          persist({
            firstName: payload.firstName,
            lastName: payload.lastName,
            email: payload.email,
            demo: false,
          })
        } catch {
          persist({
            firstName: payload.firstName,
            lastName: payload.lastName,
            email: payload.email,
            demo: true,
          })
        }
      },
      logout: async () => {
        try {
          await apiSignOut()
        } finally {
          persist(null)
        }
      },
    }),
    [user],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth() {
  const ctx = useContext(AuthContext)
  if (!ctx) {
    throw new Error('useAuth must be used inside AuthProvider')
  }
  return ctx
}
