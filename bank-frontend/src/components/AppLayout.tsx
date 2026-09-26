import { BadgeRussianRuble, CreditCard, Landmark, LayoutGrid, LogOut, Send, UserRoundCheck } from 'lucide-react'
import { NavLink, Outlet } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import SakuraBackground from './SakuraBackground'

const links = [
  { to: '/app', label: 'Главная', icon: LayoutGrid, end: true },
  { to: '/app/cards', label: 'Карты', icon: CreditCard, end: false },
  { to: '/app/credits', label: 'Кредиты', icon: BadgeRussianRuble, end: false },
  { to: '/app/accounts', label: 'Счета', icon: Landmark, end: false },
  { to: '/app/transfer', label: 'Переводы', icon: Send, end: false },
  { to: '/app/profile', label: 'Профиль', icon: UserRoundCheck, end: false },
]

export default function AppLayout() {
  const { user, logout } = useAuth()

  return (
    <div className="dashboard-shell">
      <SakuraBackground variant="silver" density={22} />
      <div className="container-fluid">
        <div className="row">
          <aside className="col-lg-auto p-0">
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
                      {link.label}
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
          </aside>
          <main className="col px-3 px-lg-4 pb-5">
            <div className="topbar">
              <div>
                <div className="muted small">Добрый вечер</div>
                <h2 className="mb-0 fw-bold">
                  {user?.firstName} {user?.lastName}
                </h2>
              </div>
              <div className="text-end">
                <div className="muted small">{user?.email}</div>
              </div>
            </div>
            <Outlet />
          </main>
        </div>
      </div>
    </div>
  )
}
