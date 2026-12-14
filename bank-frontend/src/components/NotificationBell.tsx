import { Bell, CheckCheck, X } from 'lucide-react'
import { useEffect, useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import { useNotifications } from '../context/NotificationContext'

const dateFormatter = new Intl.DateTimeFormat('ru-RU', {
  day: '2-digit',
  month: 'short',
  hour: '2-digit',
  minute: '2-digit',
})

export default function NotificationBell() {
  const { notifications, unreadCount, markRead, markAllRead } = useNotifications()
  const [open, setOpen] = useState(false)
  const rootRef = useRef<HTMLDivElement>(null)

  useEffect(() => {
    if (!open) return
    const closeOutside = (event: MouseEvent) => {
      if (!rootRef.current?.contains(event.target as Node)) setOpen(false)
    }
    const closeWithEscape = (event: KeyboardEvent) => {
      if (event.key === 'Escape') setOpen(false)
    }
    document.addEventListener('mousedown', closeOutside)
    document.addEventListener('keydown', closeWithEscape)
    return () => {
      document.removeEventListener('mousedown', closeOutside)
      document.removeEventListener('keydown', closeWithEscape)
    }
  }, [open])

  return (
    <div className="notification-bell" ref={rootRef}>
      <button
        type="button"
        className="notification-bell__trigger"
        aria-label={`Уведомления${unreadCount ? `: ${unreadCount} новых` : ''}`}
        aria-expanded={open}
        onClick={() => setOpen((current) => !current)}
      >
        <Bell size={20} />
        {unreadCount > 0 && <span className="notification-count">{unreadCount > 99 ? '99+' : unreadCount}</span>}
      </button>

      {open && (
        <div className="notification-popover" role="dialog" aria-label="Последние уведомления">
          <div className="notification-popover__header">
            <div>
              <div className="fw-bold">Уведомления</div>
              <div className="muted small">Новых: {unreadCount}</div>
            </div>
            <button type="button" className="notification-icon-button" aria-label="Закрыть" onClick={() => setOpen(false)}><X size={18} /></button>
          </div>
          {unreadCount > 0 && (
            <button type="button" className="notification-mark-all" onClick={() => void markAllRead()}>
              <CheckCheck size={16} /> Отметить все прочитанными
            </button>
          )}
          <div className="notification-popover__list">
            {notifications.length === 0 ? (
              <div className="notification-empty">Уведомлений пока нет</div>
            ) : notifications.slice(0, 5).map((notification) => (
              <button
                type="button"
                className={`notification-preview ${notification.readAt ? '' : 'is-unread'}`}
                key={notification.id}
                onClick={() => void markRead(notification.id)}
              >
                <span className="notification-preview__dot" aria-hidden="true" />
                <span className="notification-preview__content">
                  <span className="notification-preview__title">{notification.title}</span>
                  <span className="notification-preview__body">{notification.body}</span>
                  <time dateTime={notification.createdAt}>{dateFormatter.format(new Date(notification.createdAt))}</time>
                </span>
              </button>
            ))}
          </div>
          <Link className="notification-popover__all" to="/app/notifications" onClick={() => setOpen(false)}>Показать все уведомления</Link>
        </div>
      )}
    </div>
  )
}
