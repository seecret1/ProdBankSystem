import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react'
import {
  fetchNotifications,
  fetchUnreadNotificationCount,
  markAllNotificationsRead,
  markNotificationRead,
} from '../api/notifications'
import type { NotificationItem } from '../types/bank'
import { useAuth } from './AuthContext'

interface NotificationContextValue {
  notifications: NotificationItem[]
  unreadCount: number
  loading: boolean
  error: string
  refresh: (showLoader?: boolean) => Promise<void>
  markRead: (id: string) => Promise<void>
  markAllRead: () => Promise<void>
}

const NotificationContext = createContext<NotificationContextValue | undefined>(undefined)
const REFRESH_INTERVAL_MS = 15_000

export function NotificationProvider({ children }: { children: ReactNode }) {
  const { isAuthenticated } = useAuth()
  const [notifications, setNotifications] = useState<NotificationItem[]>([])
  const [unreadCount, setUnreadCount] = useState(0)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')

  const refresh = useCallback(async (showLoader = false) => {
    if (!isAuthenticated) return
    if (showLoader) setLoading(true)
    try {
      const [page, count] = await Promise.all([
        fetchNotifications(0, 100),
        fetchUnreadNotificationCount(),
      ])
      setNotifications(page.content)
      setUnreadCount(count)
      setError('')
    } catch {
      setError('Не удалось загрузить уведомления.')
    } finally {
      if (showLoader) setLoading(false)
    }
  }, [isAuthenticated])

  useEffect(() => {
    if (!isAuthenticated) {
      const resetTimer = window.setTimeout(() => {
        setNotifications([])
        setUnreadCount(0)
        setError('')
      }, 0)
      return () => window.clearTimeout(resetTimer)
    }

    const initialTimer = window.setTimeout(() => void refresh(true), 0)
    const interval = window.setInterval(() => void refresh(), REFRESH_INTERVAL_MS)
    const refreshWhenVisible = () => {
      if (document.visibilityState === 'visible') void refresh()
    }
    document.addEventListener('visibilitychange', refreshWhenVisible)

    return () => {
      window.clearTimeout(initialTimer)
      window.clearInterval(interval)
      document.removeEventListener('visibilitychange', refreshWhenVisible)
    }
  }, [isAuthenticated, refresh])

  const markRead = useCallback(async (id: string) => {
    const existing = notifications.find((item) => item.id === id)
    if (!existing || existing.readAt) return

    try {
      const updated = await markNotificationRead(id)
      setNotifications((current) => current.map((item) => item.id === id ? updated : item))
      setUnreadCount((current) => Math.max(0, current - 1))
      setError('')
    } catch {
      setError('Не удалось отметить уведомление прочитанным.')
    }
  }, [notifications])

  const markAllRead = useCallback(async () => {
    if (unreadCount === 0) return
    try {
      await markAllNotificationsRead()
      const readAt = new Date().toISOString()
      setNotifications((current) => current.map((item) => item.readAt ? item : { ...item, readAt }))
      setUnreadCount(0)
      setError('')
    } catch {
      setError('Не удалось отметить уведомления прочитанными.')
    }
  }, [unreadCount])

  const value = useMemo<NotificationContextValue>(() => ({
    notifications,
    unreadCount,
    loading,
    error,
    refresh,
    markRead,
    markAllRead,
  }), [error, loading, markAllRead, markRead, notifications, refresh, unreadCount])

  return <NotificationContext.Provider value={value}>{children}</NotificationContext.Provider>
}

// oxlint-disable-next-line react/only-export-components -- context hook intentionally shares its provider module
export function useNotifications() {
  const context = useContext(NotificationContext)
  if (!context) throw new Error('useNotifications must be used inside NotificationProvider')
  return context
}
