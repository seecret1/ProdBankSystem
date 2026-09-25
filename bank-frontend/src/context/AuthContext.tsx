import { createContext, useContext, useEffect, useMemo, useState, type ReactNode } from 'react'
import { signInByEmail, signInByUsername, signOut as apiSignOut, signUp } from '../api/auth'
import { tokenStore } from '../api/client'
import type { SignInByEmailRequest, SignInByUsernameRequest, SignUpRequest } from '../types/bank'

interface SessionUser {
  firstName: string
  lastName: string
  email: string
}

interface AuthContextValue {
  user: SessionUser | null
  isAuthenticated: boolean
  loginByEmail: (payload: SignInByEmailRequest) => Promise<void>
  loginByUsername: (payload: SignInByUsernameRequest) => Promise<void>
  register: (payload: SignUpRequest) => Promise<void>
  logout: () => Promise<void>
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined)

const USER_KEY = 'prodbank.user'

function readStoredUser(): SessionUser | null {
  const raw = localStorage.getItem(USER_KEY)
  if (!raw) {
    return tokenStore.getAccess()
      ? { firstName: 'Клиент', lastName: '', email: '' }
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

  useEffect(() => {
    const expireSession = () => persist(null)
    window.addEventListener('prodbank:session-expired', expireSession)
    return () => window.removeEventListener('prodbank:session-expired', expireSession)
  }, [])

  const value = useMemo<AuthContextValue>(
    () => ({
      user,
      isAuthenticated: Boolean(user),
      loginByEmail: async (payload) => {
        await signInByEmail(payload)
        persist({
          firstName: payload.email.split('@')[0],
          lastName: '',
          email: payload.email,
        })
      },
      loginByUsername: async (payload) => {
        await signInByUsername(payload)
        persist({
          firstName: payload.username,
          lastName: '',
          email: '',
        })
      },
      register: async (payload) => {
        await signUp(payload)
        persist({
          firstName: payload.firstName,
          lastName: payload.lastName,
          email: payload.email,
        })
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

// oxlint-disable-next-line react/only-export-components -- context hook intentionally shares its provider module
export function useAuth() {
  const ctx = useContext(AuthContext)
  if (!ctx) {
    throw new Error('useAuth must be used inside AuthProvider')
  }
  return ctx
}
