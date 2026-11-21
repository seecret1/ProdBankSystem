import { createContext, useContext, useEffect, useMemo, useState, type ReactNode } from 'react'
import { signInByEmail, signInByUsername, signOut as apiSignOut, signUp } from '../api/auth'
import { SESSION_EXPIRED_EVENT, tokenStore, TOKENS_UPDATED_EVENT } from '../api/client'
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
const MAX_TIMEOUT_DELAY = 2_147_483_647

function getJwtExpiration(token: string): number | null {
  try {
    const encodedPayload = token.split('.')[1]
    if (!encodedPayload) return null

    const normalizedPayload = encodedPayload
      .replace(/-/g, '+')
      .replace(/_/g, '/')
      .padEnd(Math.ceil(encodedPayload.length / 4) * 4, '=')
    const payload = JSON.parse(atob(normalizedPayload)) as { exp?: unknown }

    return typeof payload.exp === 'number' ? payload.exp * 1000 : null
  } catch {
    return null
  }
}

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
    let expirationTimer: number | undefined

    const expireSession = () => {
      tokenStore.clear()
      setUser(null)
      localStorage.removeItem(USER_KEY)
    }

    const scheduleSessionExpiration = () => {
      if (expirationTimer !== undefined) {
        window.clearTimeout(expirationTimer)
        expirationTimer = undefined
      }

      const refreshToken = tokenStore.getRefresh()
      if (!refreshToken) {
        expireSession()
        return
      }

      const expiresAt = getJwtExpiration(refreshToken)
      if (expiresAt === null || expiresAt <= Date.now()) {
        expireSession()
        return
      }

      expirationTimer = window.setTimeout(
        scheduleSessionExpiration,
        Math.min(expiresAt - Date.now(), MAX_TIMEOUT_DELAY),
      )
    }

    const handleStorageChange = (event: StorageEvent) => {
      if (event.storageArea === localStorage) scheduleSessionExpiration()
    }

    window.addEventListener(SESSION_EXPIRED_EVENT, expireSession)
    window.addEventListener(TOKENS_UPDATED_EVENT, scheduleSessionExpiration)
    window.addEventListener('storage', handleStorageChange)
    scheduleSessionExpiration()

    return () => {
      if (expirationTimer !== undefined) window.clearTimeout(expirationTimer)
      window.removeEventListener(SESSION_EXPIRED_EVENT, expireSession)
      window.removeEventListener(TOKENS_UPDATED_EVENT, scheduleSessionExpiration)
      window.removeEventListener('storage', handleStorageChange)
    }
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
