import { Client, type IMessage } from '@stomp/stompjs'
import { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState, type ReactNode } from 'react'
import {
  fetchNotifications,
  fetchUnreadNotificationCount,
  markAllNotificationsRead,
  markNotificationRead,
} from '../api/notifications'
import type { NotificationItem } from '../types/bank'
import { tokenStore } from '../api/client'
import { useAuth } from './AuthContext'

interface NotificationContextValue {
  notifications: NotificationItem[]
  unreadCount: number
  loading: boolean
  error: string
  liveNotifications: NotificationItem[]
  refresh: (showLoader?: boolean) => Promise<void>
  markRead: (id: string) => Promise<void>
  markAllRead: () => Promise<void>
  dismissLiveNotification: (id: string) => void
}

const NotificationContext = createContext<NotificationContextValue | undefined>(undefined)
const REFRESH_INTERVAL_MS = 15_000
const TOAST_LIFETIME_MS = 7_000
const MAX_VISIBLE_TOASTS = 3

function notificationSocketUrl() {
  const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
  return `${protocol}//${window.location.host}/ws/notifications`
}

function parseNotification(message: IMessage): NotificationItem | null {
  try {
    const notification = JSON.parse(message.body) as Partial<NotificationItem>
    if (
      typeof notification.id !== 'string'
      || typeof notification.type !== 'string'
      || typeof notification.title !== 'string'
      || typeof notification.body !== 'string'
      || typeof notification.createdAt !== 'string'
    ) return null

    return {
      id: notification.id,
      type: notification.type,
      title: notification.title,
      body: notification.body,
      data: notification.data ?? {},
      readAt: notification.readAt ?? null,
      createdAt: notification.createdAt,
    }
  } catch {
    return null
  }
}

export function NotificationProvider({ children }: { children: ReactNode }) {
  const { isAuthenticated } = useAuth()
  const [notifications, setNotifications] = useState<NotificationItem[]>([])
  const [unreadCount, setUnreadCount] = useState(0)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const [liveNotifications, setLiveNotifications] = useState<NotificationItem[]>([])
  const notificationIds = useRef(new Set<string>())
  const liveNotificationVersion = useRef(0)
  const toastTimers = useRef(new Map<string, number>())

  const dismissLiveNotification = useCallback((id: string) => {
    const timer = toastTimers.current.get(id)
    if (timer !== undefined) window.clearTimeout(timer)
    toastTimers.current.delete(id)
    setLiveNotifications((current) => current.filter((item) => item.id !== id))
  }, [])

  const showLiveNotification = useCallback((notification: NotificationItem) => {
    setLiveNotifications((current) => [notification, ...current.filter((item) => item.id !== notification.id)]
      .slice(0, MAX_VISIBLE_TOASTS))

    const oldTimer = toastTimers.current.get(notification.id)
    if (oldTimer !== undefined) window.clearTimeout(oldTimer)
    toastTimers.current.set(notification.id, window.setTimeout(
      () => dismissLiveNotification(notification.id),
      TOAST_LIFETIME_MS,
    ))
  }, [dismissLiveNotification])

  const receiveNotification = useCallback((notification: NotificationItem) => {
    if (notificationIds.current.has(notification.id)) return
    notificationIds.current.add(notification.id)
    liveNotificationVersion.current += 1
    setNotifications((current) => [notification, ...current].slice(0, 100))
    if (!notification.readAt) setUnreadCount((current) => current + 1)
    showLiveNotification(notification)
  }, [showLiveNotification])

  const refresh = useCallback(async (showLoader = false) => {
    if (!isAuthenticated) return
    const versionBeforeRequest = liveNotificationVersion.current
    if (showLoader) setLoading(true)
    try {
      const [page, count] = await Promise.all([
        fetchNotifications(0, 100),
        fetchUnreadNotificationCount(),
      ])
      page.content.forEach((item) => notificationIds.current.add(item.id))
      setNotifications((current) => {
        const merged = new Map(current.map((item) => [item.id, item]))
        page.content.forEach((item) => merged.set(item.id, item))
        const items = [...merged.values()]
          .sort((left, right) => Date.parse(right.createdAt) - Date.parse(left.createdAt))
          .slice(0, 100)
        return items
      })
      if (liveNotificationVersion.current === versionBeforeRequest) setUnreadCount(count)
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
        setLiveNotifications([])
        notificationIds.current.clear()
        liveNotificationVersion.current = 0
        toastTimers.current.forEach((timer) => window.clearTimeout(timer))
        toastTimers.current.clear()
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

  useEffect(() => {
    if (!isAuthenticated) return

    const client = new Client({
      brokerURL: notificationSocketUrl(),
      reconnectDelay: 5_000,
      heartbeatIncoming: 10_000,
      heartbeatOutgoing: 10_000,
      beforeConnect: () => {
        const token = tokenStore.getAccess()
        client.connectHeaders = token ? { Authorization: `Bearer ${token}` } : {}
      },
      onConnect: () => {
        client.subscribe('/user/queue/notifications', (message) => {
          const notification = parseNotification(message)
          if (notification) receiveNotification(notification)
        })
      },
    })

    client.activate()
    return () => { void client.deactivate() }
  }, [isAuthenticated, receiveNotification])

  useEffect(() => () => {
    toastTimers.current.forEach((timer) => window.clearTimeout(timer))
    toastTimers.current.clear()
  }, [])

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
    liveNotifications,
    refresh,
    markRead,
    markAllRead,
    dismissLiveNotification,
  }), [dismissLiveNotification, error, liveNotifications, loading, markAllRead, markRead, notifications, refresh, unreadCount])

  return <NotificationContext.Provider value={value}>{children}</NotificationContext.Provider>
}

// oxlint-disable-next-line react/only-export-components -- context hook intentionally shares its provider module
export function useNotifications() {
  const context = useContext(NotificationContext)
  if (!context) throw new Error('useNotifications must be used inside NotificationProvider')
  return context
}
