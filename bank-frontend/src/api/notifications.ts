import { api } from './client'
import type { NotificationItem, SpringPage } from '../types/bank'

export async function fetchNotifications(page = 0, size = 100): Promise<SpringPage<NotificationItem>> {
  const { data } = await api.get<SpringPage<NotificationItem>>('/public/notifications', {
    params: { page, size },
  })
  return data
}

export async function fetchUnreadNotificationCount(): Promise<number> {
  const { data } = await api.get<{ count: number }>('/public/notifications/unread-count')
  return data.count
}

export async function markNotificationRead(id: string): Promise<NotificationItem> {
  const { data } = await api.patch<NotificationItem>(`/public/notifications/${encodeURIComponent(id)}/read`)
  return data
}

export async function markAllNotificationsRead(): Promise<void> {
  await api.post('/public/notifications/read-all')
}
