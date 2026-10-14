import { useState, type FormEvent } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import SakuraBackground from '../components/SakuraBackground'
import { useAuth } from '../context/AuthContext'
import { getApiErrorMessage } from '../api/client'

export default function Login() {
  const navigate = useNavigate()
  const location = useLocation()
  const { loginByEmail, loginByUsername } = useAuth()
  const [method, setMethod] = useState<'email' | 'username'>('email')
  const [identifier, setIdentifier] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [pending, setPending] = useState(false)
  const registered = Boolean((location.state as { registered?: boolean } | null)?.registered)

  const onSubmit = async (event: FormEvent) => {
    event.preventDefault()
    setError('')
    setPending(true)
    try {
      if (method === 'email') {
        await loginByEmail({ email: identifier, password })
      } else {
        await loginByUsername({ username: identifier, password })
      }
      navigate('/app')
    } catch (requestError) {
      setError(getApiErrorMessage(requestError, 'Не удалось войти. Проверьте данные.'))
    } finally {
      setPending(false)
    }
  }

  return (
    <div className="auth-shell auth-shell-login">
      <SakuraBackground variant="silver" density={28} />
      <img
        className="auth-sakura-art"
        src="/aster-finance-sakura.png"
        alt=""
        aria-hidden="true"
      />
      <Link className="auth-home-link" to="/" aria-label="Вернуться на главную страницу">
        <span aria-hidden="true">←</span> На главную
      </Link>
      <div className="glass-card login-card">
        <div className="d-flex align-items-center gap-3 mb-4">
          <div className="brand-mark">A</div>
          <div>
            <div className="fw-bold">Aster Bank</div>
            <div className="muted small">вход в интернет-банк</div>
          </div>
        </div>
        <h1 className="h3 mb-1">С возвращением</h1>
        <p className="muted mb-4">Войдите, чтобы увидеть карты и счета</p>
        {registered && (
          <div className="alert alert-success-soft py-2 mb-3">
            Аккаунт создан. Войдите, чтобы завершить профиль.
          </div>
        )}
        {error && <div className="alert alert-soft py-2 mb-3">{error}</div>}
        <div className="login-method" role="tablist" aria-label="Способ входа">
          <button
            className={method === 'email' ? 'active' : ''}
            type="button"
            role="tab"
            aria-selected={method === 'email'}
            onClick={() => {
              setMethod('email')
              setIdentifier('')
              setError('')
            }}
          >
            По email
          </button>
          <button
            className={method === 'username' ? 'active' : ''}
            type="button"
            role="tab"
            aria-selected={method === 'username'}
            onClick={() => {
              setMethod('username')
              setIdentifier('')
              setError('')
            }}
          >
            По логину
          </button>
        </div>
        <form onSubmit={(e) => void onSubmit(e)}>
          <div className="mb-3">
            <label className="form-label" htmlFor="login-identifier">
              {method === 'email' ? 'Email' : 'Логин'}
            </label>
            <input
              key={method}
              id="login-identifier"
              type={method === 'email' ? 'email' : 'text'}
              className="form-control"
              placeholder={method === 'email' ? 'you@email.com' : 'минимум 8 символов'}
              minLength={method === 'username' ? 8 : undefined}
              autoComplete={method === 'email' ? 'email' : 'username'}
              value={identifier}
              onChange={(e) => setIdentifier(e.target.value)}
              required
            />
          </div>
          <div className="mb-4">
            <label className="form-label" htmlFor="password">
              Пароль
            </label>
            <input
              id="password"
              type="password"
              className="form-control"
              placeholder="минимум 8 символов"
              minLength={8}
              autoComplete="current-password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              required
            />
          </div>
          <button className="btn btn-sakura w-100" type="submit" disabled={pending}>
            {pending ? 'Входим…' : 'Войти'}
          </button>
        </form>
        <p className="text-center muted mt-4 mb-0">
          Нет аккаунта? <Link to="/register">Зарегистрироваться</Link>
        </p>
      </div>
    </div>
  )
}
