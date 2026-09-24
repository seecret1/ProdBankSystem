import { useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import SakuraBackground from '../components/SakuraBackground'
import { useAuth } from '../context/AuthContext'
import { getApiErrorMessage } from '../api/client'

export default function Login() {
  const navigate = useNavigate()
  const { login } = useAuth()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [pending, setPending] = useState(false)

  const onSubmit = async (event: FormEvent) => {
    event.preventDefault()
    setError('')
    setPending(true)
    try {
      await login({ email, password })
      navigate('/app')
    } catch (requestError) {
      setError(getApiErrorMessage(requestError, 'Не удалось войти. Проверьте данные.'))
    } finally {
      setPending(false)
    }
  }

  return (
    <div className="auth-shell">
      <SakuraBackground variant="purple" density={34} />
      <div className="glass-card">
        <div className="d-flex align-items-center gap-3 mb-4">
          <div className="brand-mark">P</div>
          <div>
            <div className="fw-bold">ProdBank</div>
            <div className="muted small">вход в интернет-банк</div>
          </div>
        </div>
        <h1 className="h3 mb-1">С возвращением</h1>
        <p className="muted mb-4">Войдите, чтобы увидеть карты и счета</p>
        {error && <div className="alert alert-soft py-2 mb-3">{error}</div>}
        <form onSubmit={(e) => void onSubmit(e)}>
          <div className="mb-3">
            <label className="form-label" htmlFor="email">
              Email
            </label>
            <input
              id="email"
              type="email"
              className="form-control"
              placeholder="you@email.com"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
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
