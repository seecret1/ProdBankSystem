import { useState, type FormEvent } from 'react'
import { useNavigate } from 'react-router-dom'
import { completeIndividualProfile } from '../api/profile'
import { getApiErrorMessage } from '../api/client'
import { useAuth } from '../context/AuthContext'
import type { IndividualRequest } from '../types/bank'

const initialProfile: IndividualRequest = {
  passportNumber: '',
  phoneNumber: '',
  address: { address: '', zipCode: '', city: '', countryCode: 'RUS' },
}

export default function ProfilePage() {
  const navigate = useNavigate()
  const { user, markProfileComplete } = useAuth()
  const [form, setForm] = useState(initialProfile)
  const [pending, setPending] = useState(false)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')

  const submit = async (event: FormEvent) => {
    event.preventDefault()
    setPending(true)
    setError('')
    setSuccess('')
    try {
      await completeIndividualProfile({
        ...form,
        passportNumber: form.passportNumber.toUpperCase(),
        address: { ...form.address, countryCode: form.address.countryCode.toUpperCase() },
      })
      markProfileComplete()
      navigate('/app', { replace: true })
    } catch (requestError) {
      setError(getApiErrorMessage(requestError, 'Не удалось сохранить профиль. Возможно, он уже заполнен.'))
    } finally {
      setPending(false)
    }
  }

  return (
    <div className="py-3">
      <div className="panel profile-panel">
        {user?.status === 'PENDING_PROFILE' && (
          <div className="profile-required mb-4">
            <span>Последний шаг</span>
            <strong>Заполните данны, чтобы открыть доступ к картам, счетам и кредитам.</strong>
          </div>
        )}
        <h3 className="section-title mb-1">Профиль клиента</h3>
        <p className="muted mb-4">Эти данные обязательны для обработки заказов карт и кредитов.</p>
        {error && <div className="alert alert-soft">{error}</div>}
        {success && <div className="alert alert-success-soft">{success}</div>}
        <form onSubmit={(event) => void submit(event)}>
          <div className="row g-3">
            <div className="col-md-6">
              <label className="form-label" htmlFor="profilePassport">Номер паспорта</label>
              <input id="profilePassport" className="form-control" pattern="[A-Za-z0-9]{10}" minLength={10} maxLength={10} value={form.passportNumber} onChange={(event) => setForm({ ...form, passportNumber: event.target.value.replace(/[^a-zA-Z0-9]/g, '').slice(0, 10).toUpperCase() })} required />
            </div>
            <div className="col-md-6">
              <label className="form-label" htmlFor="profilePhone">Телефон</label>
              <input id="profilePhone" type="tel" className="form-control" pattern="\+?[0-9]{10,15}" placeholder="+79991234567" value={form.phoneNumber} onChange={(event) => setForm({ ...form, phoneNumber: event.target.value.replace(/(?!^\+)[^0-9]/g, '') })} required />
            </div>
            <div className="col-md-6">
              <label className="form-label" htmlFor="profileAddress">Адрес</label>
              <input id="profileAddress" className="form-control" value={form.address.address} onChange={(event) => setForm({ ...form, address: { ...form.address, address: event.target.value } })} required />
            </div>
            <div className="col-md-3">
              <label className="form-label" htmlFor="profileCity">Город</label>
              <input id="profileCity" className="form-control" value={form.address.city} onChange={(event) => setForm({ ...form, address: { ...form.address, city: event.target.value } })} required />
            </div>
            <div className="col-md-3">
              <label className="form-label" htmlFor="profileZip">Индекс</label>
              <input id="profileZip" className="form-control" value={form.address.zipCode} onChange={(event) => setForm({ ...form, address: { ...form.address, zipCode: event.target.value } })} required />
            </div>
            <div className="col-md-4">
              <label className="form-label" htmlFor="profileCountry">Код страны</label>
              <input id="profileCountry" className="form-control" minLength={3} maxLength={3} value={form.address.countryCode} onChange={(event) => setForm({ ...form, address: { ...form.address, countryCode: event.target.value.replace(/[^a-zA-Z]/g, '').toUpperCase() } })} required />
            </div>
          </div>
          <button className="btn btn-sakura mt-4" type="submit" disabled={pending}>{pending ? 'Сохраняем…' : 'Завершить профиль'}</button>
        </form>
      </div>
    </div>
  )
}
