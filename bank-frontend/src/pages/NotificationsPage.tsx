import { Bell, CheckCheck, RefreshCw } from 'lucide-react'
import { useMemo, useState } from 'react'
import { useNotifications } from '../context/NotificationContext'

type ReadFilter = 'all' | 'unread' | 'read'
type SortOrder = 'newest' | 'oldest'

const dateFormatter = new Intl.DateTimeFormat('ru-RU', {
  day: 'numeric',
  month: 'long',
  year: 'numeric',
  hour: '2-digit',
  minute: '2-digit',
})

export default function NotificationsPage() {
  const { notifications, unreadCount, loading, error, refresh, markRead, markAllRead } = useNotifications()
  const [filter, setFilter] = useState<ReadFilter>('all')
  const [sortOrder, setSortOrder] = useState<SortOrder>('newest')

  const visibleNotifications = useMemo(() => {
    const filtered = notifications.filter((notification) => {
      if (filter === 'unread') return !notification.readAt
      if (filter === 'read') return Boolean(notification.readAt)
      return true
    })
    return [...filtered].sort((left, right) => {
      const difference = new Date(right.createdAt).getTime() - new Date(left.createdAt).getTime()
      return sortOrder === 'newest' ? difference : -difference
    })
  }, [filter, notifications, sortOrder])

  return (
    <div className="notifications-page py-3">
      <div className="notifications-page__heading">
        <div>
          <h3 className="section-title mb-1">Уведомления</h3>
          <p className="muted mb-0">Новых уведомлений: {unreadCount}</p>
        </div>
        <div className="d-flex flex-wrap gap-2">
          {unreadCount > 0 && (
            <button type="button" className="btn btn-ghost d-flex align-items-center gap-2" onClick={() => void markAllRead()}>
              <CheckCheck size={16} /> Прочитать все
            </button>
          )}
          <button type="button" className="btn btn-ghost d-flex align-items-center gap-2" disabled={loading} onClick={() => void refresh(true)}>
            <RefreshCw size={16} className={loading ? 'spin' : ''} /> Обновить
          </button>
        </div>
      </div>

      <div className="notification-toolbar panel">
        <div className="notification-segmented" aria-label="Фильтр уведомлений">
          <button type="button" className={filter === 'all' ? 'active' : ''} onClick={() => setFilter('all')}>Все</button>
          <button type="button" className={filter === 'unread' ? 'active' : ''} onClick={() => setFilter('unread')}>Новые <span>{unreadCount}</span></button>
          <button type="button" className={filter === 'read' ? 'active' : ''} onClick={() => setFilter('read')}>Прочитанные</button>
        </div>
        <label className="notification-sort">
          <span>Порядок</span>
          <select className="form-select" value={sortOrder} onChange={(event) => setSortOrder(event.target.value as SortOrder)}>
            <option value="newest">Сначала новые</option>
            <option value="oldest">Сначала старые</option>
          </select>
        </label>
      </div>

      {error && <div className="alert alert-soft mt-3" role="alert">{error}</div>}

      <div className="notification-list mt-3">
        {loading && notifications.length === 0 ? (
          <div className="panel notification-empty">Загружаем уведомления…</div>
        ) : visibleNotifications.length === 0 ? (
          <div className="panel notification-empty">
            <Bell size={28} />
            <span>{filter === 'unread' ? 'Новых уведомлений нет' : 'Уведомлений пока нет'}</span>
          </div>
        ) : visibleNotifications.map((notification) => (
          <article className={`notification-card panel ${notification.readAt ? '' : 'is-unread'}`} key={notification.id}>
            <span className="notification-card__dot" aria-hidden="true" />
            <div className="notification-card__content">
              <div className="notification-card__meta">
                <span>{notification.readAt ? 'Прочитано' : 'Новое'}</span>
                <time dateTime={notification.createdAt}>{dateFormatter.format(new Date(notification.createdAt))}</time>
              </div>
              <h4>{notification.title}</h4>
              <p>{notification.body}</p>
            </div>
            {!notification.readAt && (
              <button type="button" className="btn btn-ghost notification-card__action" onClick={() => void markRead(notification.id)}>
                Прочитать
              </button>
            )}
          </article>
        ))}
      </div>
    </div>
  )
}
