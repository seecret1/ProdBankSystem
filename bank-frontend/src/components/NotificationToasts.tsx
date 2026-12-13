import { Bell, X } from 'lucide-react'
import { Link } from 'react-router-dom'
import { useNotifications } from '../context/NotificationContext'

export default function NotificationToasts() {
  const { liveNotifications, dismissLiveNotification, markRead } = useNotifications()

  if (liveNotifications.length === 0) return null

  return (
    <div className="live-notification-toasts" aria-label="Новые уведомления" aria-live="polite">
      {liveNotifications.map((notification) => (
        <article className="live-notification-toast" role="status" key={notification.id}>
          <span className="live-notification-toast__icon" aria-hidden="true"><Bell size={19} /></span>
          <div className="live-notification-toast__body">
            <span>Новое уведомление</span>
            <strong>{notification.title}</strong>
            <p>{notification.body}</p>
            <Link
              to="/app/notifications"
              onClick={() => {
                dismissLiveNotification(notification.id)
                void markRead(notification.id)
              }}
            >
              Открыть уведомления
            </Link>
          </div>
          <button
            type="button"
            className="live-notification-toast__close"
            aria-label="Закрыть уведомление"
            onClick={() => dismissLiveNotification(notification.id)}
          >
            <X size={18} />
          </button>
        </article>
      ))}
    </div>
  )
}
