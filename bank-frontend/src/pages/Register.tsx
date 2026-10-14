import { useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import SakuraBackground from '../components/SakuraBackground'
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
    setForm((previous) => ({ ...previous, [key]: value }))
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
      navigate('/login', {
        replace: true,
        state: { registered: true },
      })
    } catch (requestError) {
      setError(getApiErrorMessage(requestError, 'Не удалось создать аккаунт.'))
    } finally {
      setPending(false)
    }
  }

  return (
    <div className="auth-shell auth-shell-register">
      <SakuraBackground variant="purple" density={24} />
      <img
        className="auth-sakura-art"
        src="/aster-finance-sakura.png"
        alt=""
        aria-hidden="true"
      />
      <Link className="auth-home-link" to="/" aria-label="Вернуться на главную страницу">
        <span aria-hidden="true">←</span> На главную
      </Link>
      <main className="register-layout register-layout--account">
        <section className="register-art" aria-label="Добро пожаловать в Aster Bank">
          <div className="register-art__copy">
            <span className="register-art__eyebrow">Aster Bank</span>
            <h1>Начните новую финансовую историю</h1>
            <p>Сначала создайте аккаунт. Персональные данные можно безопасно заполнить после входа.</p>
          </div>
        </section>

        <div className="glass-card register-card register-card--account">
          <div className="d-flex align-items-center gap-3 mb-4">
            <div className="brand-mark">A</div>
            <div>
              <div className="fw-bold">Aster Bank</div>
              <div className="muted small">создание учётной записи</div>
            </div>
          </div>
          <h2 className="h3 mb-1">Регистрация</h2>
          <p className="muted mb-4">На этом шаге нужны только данные для входа</p>
          {error && <div className="alert alert-soft py-2 mb-3">{error}</div>}

          <form onSubmit={(event) => void onSubmit(event)}>
            <div className="row g-3">
              <div className="col-md-6">
                <label className="form-label" htmlFor="lastName">Фамилия</label>
                <input id="lastName" className="form-control" value={form.lastName} onChange={(event) => update('lastName')(event.target.value)} required />
              </div>
              <div className="col-md-6">
                <label className="form-label" htmlFor="firstName">Имя</label>
                <input id="firstName" className="form-control" value={form.firstName} onChange={(event) => update('firstName')(event.target.value)} required />
              </div>
              <div className="col-md-6">
                <label className="form-label" htmlFor="middleName">Отчество</label>
                <input id="middleName" className="form-control" value={form.middleName} onChange={(event) => update('middleName')(event.target.value)} />
              </div>
              <div className="col-md-6">
                <label className="form-label" htmlFor="birthDate">Дата рождения</label>
                <input id="birthDate" type="date" className="form-control" value={form.birthDate} onChange={(event) => update('birthDate')(event.target.value)} required />
              </div>
              <div className="col-12">
                <label className="form-label" htmlFor="username">Логин</label>
                <input id="username" className="form-control" minLength={8} placeholder="от 8 символов" value={form.username} onChange={(event) => update('username')(event.target.value)} required />
              </div>
              <div className="col-12">
                <label className="form-label" htmlFor="email">Email</label>
                <input id="email" type="email" className="form-control" value={form.email} onChange={(event) => update('email')(event.target.value)} required />
              </div>
              <div className="col-md-6">
                <label className="form-label" htmlFor="password">Пароль</label>
                <input id="password" type="password" className="form-control" minLength={8} autoComplete="new-password" value={form.password} onChange={(event) => update('password')(event.target.value)} required />
              </div>
              <div className="col-md-6">
                <label className="form-label" htmlFor="confirmPassword">Повтор пароля</label>
                <input id="confirmPassword" type="password" className="form-control" minLength={8} autoComplete="new-password" value={form.confirmPassword} onChange={(event) => update('confirmPassword')(event.target.value)} required />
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
