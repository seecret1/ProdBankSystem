import { BadgeRussianRuble, Bell, CreditCard, LayoutGrid, LogOut, Send, ShieldCheck, UserRoundCheck } from 'lucide-react'
import { useEffect, useRef, useState, type CSSProperties, type KeyboardEvent as ReactKeyboardEvent, type PointerEvent as ReactPointerEvent } from 'react'
import { NavLink, Outlet } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import { useNotifications } from '../context/NotificationContext'
import NotificationBell from './NotificationBell'

const DEFAULT_SIDEBAR_WIDTH = 272
const MIN_SIDEBAR_WIDTH = 224
const MAX_SIDEBAR_WIDTH = 380

function clampSidebarWidth(value: number) {
  return Math.min(MAX_SIDEBAR_WIDTH, Math.max(MIN_SIDEBAR_WIDTH, value))
}

const links = [
  { to: '/app', label: 'Главная', icon: LayoutGrid, end: true },
  { to: '/app/cards', label: 'Карты', icon: CreditCard, end: false },
  { to: '/app/credits', label: 'Кредиты', icon: BadgeRussianRuble, end: false },
  { to: '/app/transfer', label: 'Переводы', icon: Send, end: false },
  { to: '/app/security', label: 'Безопасность', icon: ShieldCheck, end: false },
  { to: '/app/profile', label: 'Профиль', icon: UserRoundCheck, end: false },
  { to: '/app/notifications', label: 'Уведомления', icon: Bell, end: false },
]

export default function AppLayout() {
  const { user, logout } = useAuth()
  const { unreadCount } = useNotifications()
  const [sidebarWidth, setSidebarWidth] = useState(() => {
    try {
      const saved = Number(localStorage.getItem('aster-bank:sidebar-width'))
      return Number.isFinite(saved) && saved > 0 ? clampSidebarWidth(saved) : DEFAULT_SIDEBAR_WIDTH
    } catch {
      return DEFAULT_SIDEBAR_WIDTH
    }
  })
  const resizingRef = useRef(false)
  const sidebarOriginRef = useRef(0)
  const sidebarWidthRef = useRef(sidebarWidth)

  useEffect(() => {
    const stopResizing = () => {
      if (!resizingRef.current) return
      resizingRef.current = false
      document.body.classList.remove('sidebar-is-resizing')
      try { localStorage.setItem('aster-bank:sidebar-width', String(sidebarWidthRef.current)) } catch { /* Resizing works without storage. */ }
    }
    const resize = (event: PointerEvent) => {
      if (!resizingRef.current) return
      const nextWidth = clampSidebarWidth(event.clientX - sidebarOriginRef.current)
      sidebarWidthRef.current = nextWidth
      setSidebarWidth(nextWidth)
    }

    window.addEventListener('pointermove', resize)
    window.addEventListener('pointerup', stopResizing)
    window.addEventListener('pointercancel', stopResizing)
    return () => {
      window.removeEventListener('pointermove', resize)
      window.removeEventListener('pointerup', stopResizing)
      window.removeEventListener('pointercancel', stopResizing)
      document.body.classList.remove('sidebar-is-resizing')
    }
  }, [])

  const startResizing = (event: ReactPointerEvent<HTMLDivElement>) => {
    if (window.matchMedia('(max-width: 991.98px)').matches) return
    sidebarOriginRef.current = event.currentTarget.parentElement?.getBoundingClientRect().left ?? 0
    resizingRef.current = true
    document.body.classList.add('sidebar-is-resizing')
    event.currentTarget.setPointerCapture(event.pointerId)
    event.preventDefault()
  }

  const resizeWithKeyboard = (event: ReactKeyboardEvent<HTMLDivElement>) => {
    let nextWidth = sidebarWidthRef.current
    if (event.key === 'ArrowLeft') nextWidth -= 12
    else if (event.key === 'ArrowRight') nextWidth += 12
    else if (event.key === 'Home') nextWidth = MIN_SIDEBAR_WIDTH
    else if (event.key === 'End') nextWidth = MAX_SIDEBAR_WIDTH
    else return

    event.preventDefault()
    nextWidth = clampSidebarWidth(nextWidth)
    sidebarWidthRef.current = nextWidth
    setSidebarWidth(nextWidth)
    try { localStorage.setItem('aster-bank:sidebar-width', String(nextWidth)) } catch { /* Resizing works without storage. */ }
  }

  const resetSidebarWidth = () => {
    sidebarWidthRef.current = DEFAULT_SIDEBAR_WIDTH
    setSidebarWidth(DEFAULT_SIDEBAR_WIDTH)
    try { localStorage.setItem('aster-bank:sidebar-width', String(DEFAULT_SIDEBAR_WIDTH)) } catch { /* Resizing works without storage. */ }
  }

  return (
    <div className="dashboard-shell" style={{ '--sidebar-width': `${sidebarWidth}px` } as CSSProperties}>
      <div className="container-fluid">
        <div className="row">
          <aside className="dashboard-sidebar col-lg-auto p-0">
            <div className="sidebar">
              <div className="d-flex align-items-center gap-2 px-2 mb-4">
                <div className="brand-mark">A</div>
                <div>
                  <div className="fw-bold">Aster Bank</div>
                  <div className="muted small">личный кабинет</div>
                </div>
              </div>
              <nav className="d-flex flex-lg-column gap-1">
                {links.map((link) => {
                  const Icon = link.icon
                  return (
                    <NavLink
                      key={link.to}
                      to={link.to}
                      end={link.end}
                      className={({ isActive }) =>
                        `nav-link-bank ${isActive ? 'active' : ''}`
                      }
                    >
                      <Icon size={18} />
                      <span>{link.label}</span>
                      {link.to === '/app/notifications' && unreadCount > 0 && (
                        <span className="nav-notification-count">{unreadCount > 99 ? '99+' : unreadCount}</span>
                      )}
                    </NavLink>
                  )
                })}
              </nav>
              <button
                type="button"
                className="btn btn-ghost w-100 mt-lg-auto mt-3 d-flex align-items-center justify-content-center gap-2"
                onClick={() => void logout()}
              >
                <LogOut size={16} />
                Выйти
              </button>
            </div>
            <div
              className="sidebar-resizer"
              role="separator"
              aria-label="Изменить ширину боковой панели"
              aria-orientation="vertical"
              aria-valuemin={MIN_SIDEBAR_WIDTH}
              aria-valuemax={MAX_SIDEBAR_WIDTH}
              aria-valuenow={Math.round(sidebarWidth)}
              tabIndex={0}
              onPointerDown={startResizing}
              onKeyDown={resizeWithKeyboard}
              onDoubleClick={resetSidebarWidth}
            />
          </aside>
          <main className="col px-3 px-lg-4 pb-5">
            <div className="topbar">
              <div>
                <div className="muted small">Добрый вечер</div>
                <h2 className="mb-0 fw-bold">
                  {user?.firstName} {user?.lastName}
                </h2>
              </div>
              <div className="topbar__actions">
                <NotificationBell />
                <div className="text-end topbar__user">
                  <div className="muted small">{user?.email}</div>
                </div>
              </div>
            </div>
            <Outlet />
          </main>
        </div>
      </div>
    </div>
  )
}
