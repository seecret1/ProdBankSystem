import { createContext, useContext, useEffect, useMemo, useState, type ReactNode } from 'react'
import { signInByEmail, signInByUsername, signOut as apiSignOut, signUp } from '../api/auth'
import { tokenStore } from '../api/client'
import { fetchCurrentUser } from '../api/profile'
import type { SignInByEmailRequest, SignInByUsernameRequest, SignUpRequest, UserStatus } from '../types/bank'

interface SessionUser {
  firstName: string
  lastName: string
  email: string
  status: UserStatus
}

interface AuthContextValue {
  user: SessionUser | null
  isAuthenticated: boolean
  loginByEmail: (payload: SignInByEmailRequest) => Promise<void>
  loginByUsername: (payload: SignInByUsernameRequest) => Promise<void>
  register: (payload: SignUpRequest) => Promise<void>
  markProfileComplete: () => void
  logout: () => Promise<void>
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined)

const USER_KEY = 'prodbank.user'

function readStoredUser(): SessionUser | null {
  const raw = localStorage.getItem(USER_KEY)
  if (!raw) {
    return tokenStore.getAccess()
      ? { firstName: 'Клиент', lastName: '', email: '', status: 'ACTIVE' }
      : null
  }
  try {
    const stored = JSON.parse(raw) as Partial<SessionUser>
    return {
      firstName: stored.firstName ?? 'Клиент',
      lastName: stored.lastName ?? '',
      email: stored.email ?? '',
      status: stored.status ?? 'ACTIVE',
    }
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
        try {
          const currentUser = await fetchCurrentUser()
          persist({ firstName: currentUser.firstName, lastName: currentUser.lastName, email: currentUser.email, status: currentUser.status })
        } catch (error) {
          tokenStore.clear()
          throw error
        }
      },
      loginByUsername: async (payload) => {
        await signInByUsername(payload)
        try {
          const currentUser = await fetchCurrentUser()
          persist({ firstName: currentUser.firstName, lastName: currentUser.lastName, email: currentUser.email, status: currentUser.status })
        } catch (error) {
          tokenStore.clear()
          throw error
        }
      },
      register: async (payload) => {
        await signUp(payload)
      },
      markProfileComplete: () => {
        if (user) persist({ ...user, status: 'ACTIVE' })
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
