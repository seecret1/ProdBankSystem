import { useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import SakuraBackground from '../components/SakuraBackground'
import SakuraTree from '../components/SakuraTree'
import { useAuth } from '../context/AuthContext'
import { getApiErrorMessage } from '../api/client'

export default function Register() {
  const navigate = useNavigate()
  const { register } = useAuth()
  const [error, setError] = useState('')
  const [pending, setPending] = useState(false)
  const [form, setForm] = useState({
    username: '',
    email: '',
    password: '',
    confirmPassword: '',
    firstName: '',
    lastName: '',
    middleName: '',
    birthDate: '',
  })

  const update = (key: keyof typeof form) => (value: string) => {
    setForm((prev) => ({ ...prev, [key]: value }))
  }

  const onSubmit = async (event: FormEvent) => {
    event.preventDefault()
    setError('')
    if (form.password !== form.confirmPassword) {
      setError('Пароли не совпадают')
      return
    }
    setPending(true)
    try {
      await register({
        ...form,
        middleName: form.middleName || undefined,
      })
      navigate('/app')
    } catch (requestError) {
      setError(getApiErrorMessage(requestError, 'Не удалось создать аккаунт'))
    } finally {
      setPending(false)
    }
  }

  return (
    <div className="auth-shell auth-shell-register">
      <SakuraBackground variant="silver" density={24} />
      <main className="register-layout">
        <section className="register-art" aria-label="Добро пожаловать в ProdBank">
          <div className="register-art__copy">
            <span className="register-art__eyebrow">ProdBank</span>
            <h1>Начните новую финансовую историю</h1>
            <p>Один аккаунт для карт, счетов, переводов и кредитов.</p>
          </div>
          <SakuraTree />
        </section>
        <div className="glass-card register-card">
        <div className="d-flex align-items-center gap-3 mb-4">
          <div className="brand-mark">P</div>
          <div>
            <div className="fw-bold">ProdBank</div>
            <div className="muted small">открытие счёта онлайн</div>
          </div>
        </div>
        <h2 className="h3 mb-1">Регистрация</h2>
        <p className="muted mb-4">Создайте аккаунт, чтобы пользоваться сервисами банка</p>
        {error && <div className="alert alert-soft py-2 mb-3">{error}</div>}
        <form onSubmit={(e) => void onSubmit(e)}>
          <div className="row g-3">
            <div className="col-md-6">
              <label className="form-label" htmlFor="lastName">
                Фамилия
              </label>
              <input
                id="lastName"
                className="form-control"
                value={form.lastName}
                onChange={(e) => update('lastName')(e.target.value)}
                required
              />
            </div>
            <div className="col-md-6">
              <label className="form-label" htmlFor="firstName">
                Имя
              </label>
              <input
                id="firstName"
                className="form-control"
                value={form.firstName}
                onChange={(e) => update('firstName')(e.target.value)}
                required
              />
            </div>
            <div className="col-md-6">
              <label className="form-label" htmlFor="middleName">
                Отчество
              </label>
              <input
                id="middleName"
                className="form-control"
                value={form.middleName}
                onChange={(e) => update('middleName')(e.target.value)}
              />
            </div>
            <div className="col-md-6">
              <label className="form-label" htmlFor="birthDate">
                Дата рождения
              </label>
              <input
                id="birthDate"
                type="date"
                className="form-control"
                value={form.birthDate}
                onChange={(e) => update('birthDate')(e.target.value)}
                required
              />
            </div>
            <div className="col-md-6">
              <label className="form-label" htmlFor="username">
                Логин
              </label>
              <input
                id="username"
                className="form-control"
                minLength={8}
                placeholder="от 8 символов"
                value={form.username}
                onChange={(e) => update('username')(e.target.value)}
                required
              />
            </div>
            <div className="col-md-6">
              <label className="form-label" htmlFor="email">
                Email
              </label>
              <input
                id="email"
                type="email"
                className="form-control"
                value={form.email}
                onChange={(e) => update('email')(e.target.value)}
                required
              />
            </div>
            <div className="col-md-6">
              <label className="form-label" htmlFor="password">
                Пароль
              </label>
              <input
                id="password"
                type="password"
                className="form-control"
                minLength={8}
                value={form.password}
                onChange={(e) => update('password')(e.target.value)}
                required
              />
            </div>
            <div className="col-md-6">
              <label className="form-label" htmlFor="confirmPassword">
                Повтор пароля
              </label>
              <input
                id="confirmPassword"
                type="password"
                className="form-control"
                minLength={8}
                value={form.confirmPassword}
                onChange={(e) => update('confirmPassword')(e.target.value)}
                required
              />
            </div>
          </div>
          <button className="btn btn-sakura w-100 mt-4" type="submit" disabled={pending}>
            {pending ? 'Создаём…' : 'Создать аккаунт'}
          </button>
        </form>
        <p className="text-center muted mt-4 mb-0">
          Уже есть аккаунт? <Link to="/login">Войти</Link>
        </p>
        </div>
      </main>
    </div>
  )
}
